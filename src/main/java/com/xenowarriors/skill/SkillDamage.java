package com.xenowarriors.skill;

import com.xenowarriors.XenoWarriors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * How much damage your skills and ultimates really do: every hit a skill lands (while it runs, and its later steps) is
 * added up for that use; 15 seconds after it's used (or when it's used again) that total is kept - the last one, and a
 * running average of the uses that hit something. Per character, in your save; the skills menu shows it with the DPS
 * (damage per use / cooldown). Everything is counted: tiers, DragonMineZ scaling, race bonuses, armor.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SkillDamage {
    private SkillDamage() {}

    public static final int WINDOW = 15 * 20;
    private static final String ROOT = "xw_skill_dmg";

    private static final class Open { float dmg; int hits; int serial; }
    private static final Map<UUID, Map<String, Open>> OPEN = new HashMap<>();
    private static int serials;

    /** A skill is being used: a new tally for it (the last one's is kept first). */
    public static void cast(ServerPlayer p, String id) {
        if (p instanceof net.minecraftforge.common.util.FakePlayer || id == null) return;
        Map<String, Open> m = OPEN.computeIfAbsent(p.getUUID(), u -> new HashMap<>());
        Open was = m.remove(id);
        if (was != null) fold(p, id, was);
        Open o = new Open();
        o.serial = ++serials;
        m.put(id, o);
        ServerScheduler.later(WINDOW, () -> {
            Map<String, Open> mm = OPEN.get(p.getUUID());
            if (mm == null) return;
            Open cur = mm.get(id);
            if (cur == null || cur.serial != o.serial) return;
            mm.remove(id);
            fold(p, id, cur);
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent e) {
        if (e.isCanceled() || e.getAmount() <= 0 || !com.xenowarriors.combat.SkillContext.active()) return;
        if (!(com.xenowarriors.combat.SkillContext.caster() instanceof ServerPlayer p) || e.getEntity() == p) return;
        String id = com.xenowarriors.combat.SkillContext.skill();
        Map<String, Open> m = id == null ? null : OPEN.get(p.getUUID());
        Open o = m == null ? null : m.get(id);
        if (o == null) return;
        o.dmg += Math.min(e.getAmount(), e.getEntity().getHealth() + e.getAmount());   // (no more than it had left... roughly)
        o.hits++;
    }

    private static CompoundTag data(Player p, boolean create) {
        String key = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).map(d -> d.key()).orElse("");
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = pers.getCompound(ROOT);
        CompoundTag me = root.getCompound(key);
        if (create) { root.put(key, me); pers.put(ROOT, root); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers); }
        return me;
    }

    /** A use is over: its total becomes the last, and goes into the average (uses that hit nothing don't). */
    private static void fold(ServerPlayer p, String id, Open o) {
        if (o.hits == 0) return;
        CompoundTag d = data(p, true);
        CompoundTag s = d.getCompound(id);
        float avg = s.getFloat("avg"); int n = s.getInt("n");
        avg = n == 0 ? o.dmg : avg * 0.7F + o.dmg * 0.3F;
        s.putFloat("avg", avg); s.putFloat("last", o.dmg); s.putFloat("best", Math.max(s.getFloat("best"), o.dmg)); s.putInt("n", n + 1);
        s.putFloat("total", s.getFloat("total") + o.dmg);                      // (everything it's ever done, for the menu's Total)
        d.put(id, s);
        folded++;
        sync(p);
    }

    /** What the client shows: skill id -> {last, average, best, uses, total ever}. */
    public static void sync(ServerPlayer p) {
        CompoundTag d = data(p, false);
        Map<String, float[]> out = new HashMap<>();
        for (String id : d.getAllKeys()) { CompoundTag s = d.getCompound(id); out.put(id, new float[]{s.getFloat("last"), s.getFloat("avg"), s.getFloat("best"), s.getInt("n"), s.getFloat("total")}); }
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.SkillDamagePacket(out), p);
    }

    /** The average damage a use of this skill (0: not measured yet). */
    public static float avgFor(ServerPlayer p, String id) { return data(p, false).getCompound(id).getFloat("avg"); }

    /** (Client) the local player's, from the last sync. */
    public static final Map<String, float[]> CLIENT = new HashMap<>();

    /** (Tests) uses tallied. */
    public static int folded;
    /** (Tests) the last tally of a skill for this player, -1 none. */
    public static float lastForTest(ServerPlayer p, String id) { CompoundTag s = data(p, false).getCompound(id); return s.contains("last") ? s.getFloat("last") : -1; }
    /** (Tests) ends the open tallies now. */
    public static void flushForTest(ServerPlayer p) {
        Map<String, Open> m = OPEN.remove(p.getUUID());
        if (m != null) m.forEach((id, o) -> fold(p, id, o));
    }

    public static void forget(UUID id) { OPEN.remove(id); }
}
