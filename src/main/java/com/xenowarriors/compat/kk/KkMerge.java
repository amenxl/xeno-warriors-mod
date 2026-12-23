package com.xenowarriors.compat.kk;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.economy.Money;
import com.xenowarriors.karma.Karma;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Kingdom Keys and Xeno Warriors as one game (the server side, every tick):
 * <ul>
 *   <li><b>Munny is Money</b>: Munny picked up is added to Money, Munny spent (Moogle shops, synthesis) comes off it,
 *   and Kingdom Keys always shows your Money as your Munny.</li>
 *   <li><b>MP is Karma</b>: a spell's MP comes off your Karma - more for the ones that can be cast again quickly
 *   ({@link #spamMult}); MP orbs and Ethers give Karma; Kingdom Keys' MP bar always reads your Karma. The max MP
 *   Kingdom Keys levels would give you is added to your max Karma ({@link #karmaBonus}).</li>
 *   <li><b>Focus is Karma</b> too: Shotlocks spend Karma (a full Focus bar's worth is a full Karma bar).</li>
 *   <li><b>One at a time</b>: going into a Drive Form ends your Xeno Warriors transformation (and transforming ends
 *   your Drive Form: network/FoxKingTogglePacket, toggle/Toggles).</li>
 *   <li><b>No Glide</b> while you can fly.</li>
 *   <li><b>Xeno Warriors levels enemies</b>: Kingdom Keys' own mob levels (their names' "Lv", their extra health and
 *   attack) are off, so an enemy has one level - its Xeno Warriors one.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KkMerge {
    private KkMerge() {}

    static final String MUNNY = "xw_kk_munny", MP = "xw_kk_mp", MP_SET = "xw_kk_mpmax", MP_GAIN = "xw_kk_mpgain", FOCUS = "xw_kk_focus";
    /** Set while this ends transformations for a Drive Form (so ending them doesn't end the Drive Form back). */
    public static boolean ending;
    private static final Map<UUID, Boolean> WAS_DRIVE = new HashMap<>();
    private static final Map<UUID, Double> SYNCED_MP = new HashMap<>();
    /** (Tests) Karma taken for MP / Focus, Karma given by MP gains, Money moved from Munny, transformations ended, glides stopped. */
    public static float karmaForMp, karmaForFocus, karmaFromMp;
    public static long moneyFromMunny;
    public static int transformsEnded, glidesStopped;

    private static CompoundTag keep(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** The max Karma Kingdom Keys' levels add (the max MP they'd have given). */
    public static float karmaBonus(Player p) { return Kk.loaded() ? keep(p).getFloat(MP_GAIN) : 0F; }

    private static final Map<String, Float> LEVEL_MP = new HashMap<>();

    /**
     * The max MP this character's Kingdom Keys level gives (its start, every level's on their path, and Re:Mind's MP
     * Boost) - from Kingdom Keys' own level tables. It used to be added up from changes to the max MP, and switching
     * from a weaker character to a stronger one (or putting MP Boost on again) counted as levelling up each time: the
     * max Karma grew for good. -1: not known (Re:Mind's Prestige adds its own; no table) - then changes are counted.
     */
    static float levelMp(Player p) {
        Object c = Kk.cap(p);
        if (c == null) return -1F;
        if (Kk.i(Kk.call(Kk.remind(p), "getPrestigeLvl", new Class<?>[0])) > 0) return -1F;
        String path = KkPaths.name(Kk.call(c, "getSoAState", new Class<?>[0])).equals("COMPLETE") ? KkPaths.name(Kk.call(c, "getChosen", new Class<?>[0])) : "";
        int level = Math.max(1, Kk.level(p));
        Float v = LEVEL_MP.get(path + level);
        if (v == null) {
            v = -1F;
            try {
                float sum = (float) KkPerCharacter.starting().getDouble("mp");
                if (!path.isEmpty()) {
                    var reg = ((java.util.function.Supplier<net.minecraftforge.registries.IForgeRegistry<?>>) Class.forName("online.kingdomkeys.kingdomkeys.leveling.ModLevels").getField("registry").get(null)).get();
                    Object table = reg.getValue(new net.minecraft.resources.ResourceLocation(Kk.MOD, path.toLowerCase(java.util.Locale.ROOT)));
                    if (table == null) return -1F;
                    var m = table.getClass().getMethod("getMaxMp", int.class);
                    for (int l = 1; l <= level; l++) sum += Math.max(0, (Integer) m.invoke(table, l));
                }
                v = sum;
            } catch (Throwable x) { com.xenowarriors.XenoWarriors.LOGGER.debug("Kingdom Keys level tables", x); }
            LEVEL_MP.put(path + level, v);
        }
        return v < 0F ? v : v + 12.5F * Kk.i(Kk.call(c, "getNumberOfAbilitiesEquipped", new Class<?>[]{String.class}, Kk.REMIND + ":ability_mp_boost"));
    }

    /** Another character's Kingdom Hearts stats were just put in: nothing they brought counts as MP spent or gained. */
    static void switched(ServerPlayer p) {
        CompoundTag t = keep(p);
        t.remove(MP);
        t.remove(FOCUS);
        t.putDouble(MP_SET, Kk.maxMp(p));
        SYNCED_MP.remove(p.getUUID());
    }

    /**
     * How much Karma a spell's MP costs: the ones that can be cast again quickly (a short cooldown, like Fire and
     * Magnet) cost twice their MP, the middle ones a bit more, the slow ones what they say.
     */
    public static float spamMult(int cooldownTicks) { return cooldownTicks <= 10 ? 2F : cooldownTicks <= 25 ? 1.4F : 1F; }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !Kk.loaded() || Kk.cap(p) == null) return;
        if (p.tickCount % 600 == 1) offMobLevels();
        CompoundTag t = keep(p);
        boolean sync = false;

        // ---- Munny is Money
        int m = Kk.munny(p);
        if (t.contains(MUNNY)) {
            int last = t.getInt(MUNNY);
            if (m != last) { Money.add(p, (long) m - last, false); moneyFromMunny += (long) m - last; }
        } else if (m > 0) { Money.add(p, m, false); moneyFromMunny += m; }       // (Munny from before: kept, as Money)
        int target = (int) Math.min(Integer.MAX_VALUE, Money.get(p));
        if (m != target) { Kk.setMunny(p, target); sync = true; }
        t.putInt(MUNNY, target);

        // ---- MP and Focus are Karma (once they're playing a character: Karma is theirs from then)
        if (com.xenowarriors.character.ModCapabilities.getType(p) != CharacterType.NONE && p.isAlive()) {
            double mx = Kk.maxMp(p);
            float gain = t.getFloat(MP_GAIN), due = levelMp(p);
            if (due >= 0F) gain = due;                                                      // (worked out afresh from their level: it can't creep up)
            else if (t.contains(MP_SET)) { double set = t.getDouble(MP_SET); if (mx > set + 0.01) gain += (float) (mx - set); }   // (a Kingdom Keys level up gave max MP)
            else gain = (float) Math.max(0, mx);                                           // (the first time: the max MP they had)
            t.putFloat(MP_GAIN, gain);
            boolean rc = Kk.recharge(p);
            double mp = Kk.mp(p);
            if (t.contains(MP)) {
                double d = mp - t.getDouble(MP);
                if (d < -0.001) {
                    if (!p.isCreative()) {
                        float cost = (float) (-d) * spamMult(Kk.magicCooldown(p));
                        cost = Math.min(cost, Karma.get(p));
                        Karma.add(p, -cost);
                        karmaForMp += cost;
                    }
                } else if (d > 0.001 && !rc) {                                            // (an MP orb, an Ether, MP Rage...)
                    float g = (float) Math.min(d, Karma.max(p) - Karma.get(p));
                    if (g > 0) { Karma.add(p, g); karmaFromMp += g; }
                }
            }
            if (rc) { Kk.setRecharge(p, false); sync = true; }                          // (no MP recharge: Karma comes back its own way)
            double maxFocus = Kk.maxFocus(p), focus = Kk.focus(p);
            float kmax = Math.max(1F, Karma.max(p));
            if (t.contains(FOCUS) && maxFocus > 0) {
                double d = focus - t.getDouble(FOCUS);
                if (d < -0.001 && !p.isCreative()) {
                    float cost = Math.min((float) (-d * kmax / maxFocus), Karma.get(p));
                    Karma.add(p, -cost);
                    karmaForFocus += cost;
                }
            }
            float k = Karma.get(p);
            if (Math.abs(mx - kmax) > 0.01) { Kk.setMaxMp(p, kmax); sync = true; }
            t.putDouble(MP_SET, kmax);
            if (Math.abs(Kk.mp(p) - k) > 0.01) Kk.setMp(p, k);
            t.putDouble(MP, k);
            if (maxFocus > 0) {
                double f = maxFocus * k / kmax;
                if (Math.abs(focus - f) > 0.01) Kk.setFocus(p, f);
                t.putDouble(FOCUS, f);
            }
            Double shown = SYNCED_MP.get(p.getUUID());
            if (shown == null || Math.abs(shown - k) >= 1 || (p.tickCount % 20 == 0 && Math.abs(shown - k) > 0.01)) sync = true;
        }

        // ---- AP is APL
        if (p.tickCount % 20 == 7 && KkAp.update(p)) sync = true;

        // ---- no Glide while they can fly
        if (p.getAbilities().mayfly && Kk.gliding(p)) { Kk.setGliding(p, false); glidesStopped++; sync = true; }

        // ---- a Drive Form ends their transformation
        boolean drive = Kk.inDrive(p), was = Boolean.TRUE.equals(WAS_DRIVE.put(p.getUUID(), drive));
        if (drive && !was && endTransforms(p) > 0)
            p.displayClientMessage(Component.literal("Drive Form: your transformation ended").withStyle(ChatFormatting.GOLD), true);

        if (sync) {
            Kk.sync(p);
            SYNCED_MP.put(p.getUUID(), Kk.mp(p));
        }
    }

    /** Ends every Xeno Warriors transformation they're in (for a Drive Form). Returns how many. */
    public static int endTransforms(ServerPlayer p) {
        int n = 0;
        ending = true;
        try {
            for (var en : com.xenowarriors.toggle.Toggles.of(p)) {
                if (en.kind != com.xenowarriors.toggle.Toggles.Kind.TRANSFORM || !com.xenowarriors.toggle.Toggles.active(p, en)) continue;
                com.xenowarriors.toggle.Toggles.use(p, en);                          // (the same as switching it off themselves)
                if (!com.xenowarriors.toggle.Toggles.active(p, en)) { n++; transformsEnded++; }
            }
        } finally { ending = false; }
        return n;
    }

    /** A spell cast through a Xeno Warriors skill slot: its Karma cost was paid there, so the MP it took isn't taken from Karma again. */
    public static void paid(ServerPlayer p) {
        float k = Karma.get(p);
        Kk.setMp(p, k);
        keep(p).putDouble(MP, k);
        Kk.setRecharge(p, false);
        Kk.sync(p);
        SYNCED_MP.put(p.getUUID(), (double) k);
    }

    /** Transforming: their Drive Form ends first (one at a time). */
    public static void beforeTransform(ServerPlayer p) {
        if (ending || !Kk.loaded() || !Kk.inDrive(p)) return;
        Kk.endDrive(p);
        p.displayClientMessage(Component.literal("Transformation: your Drive Form ended").withStyle(ChatFormatting.GOLD), true);
    }

    /** Kingdom Keys' own mob levels off: Xeno Warriors levels enemies (scaling/EnemyScaling). */
    static void offMobLevels() {
        Kk.config("hostileMobsLevel", false);
        Kk.config("mobLevelName", false);
        Kk.config("mobLevelStats", 0);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        WAS_DRIVE.remove(e.getEntity().getUUID());
        SYNCED_MP.remove(e.getEntity().getUUID());
    }
}
