package com.xenowarriors.karma;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.item.HoodieItem;
import com.xenowarriors.network.KarmaSensedPacket;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Karma Sensing (default K), which Fox Girl taught Mikiko and Rhalix: reach out and feel every
 * living thing's Karma nearby - they glow through walls for you for a few seconds. People wearing a
 * Karma-reducing hoodie can't be sensed, and characters you sense feel someone tracing their Karma.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = com.xenowarriors.XenoWarriors.MOD_ID, bus = net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.FORGE)
public final class KarmaSensing {
    public static final float COST = 15F;
    public static final int COOLDOWN = 20 * 20;
    public static final int DURATION = 10 * 20;
    public static final double RADIUS = 48;
    /** Practice: after this many uses Karma Sensing is fully mastered (range 120 blocks, 30 seconds). */
    public static final int MASTERY = 100;
    public static final double MAX_RADIUS = 120;
    public static final int MAX_DURATION = 30 * 20;

    /** At this much practice Karma Sensing also reads how strong (what level) everything is. */
    public static final int READ_LEVELS = 50;

    /**
     * How strong something is, on the same 1-150 scale as Character Level: a player's Character Level, or for
     * anything else a rating from its health, attack and armor (a zombie is about 9, an iron golem 40, the Warden 150).
     */
    public static int power(LivingEntity e) {
        if (e instanceof ServerPlayer p) return Math.max(1, com.xenowarriors.stats.Stats.characterLevel(p));
        double atk = e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) != null
                ? e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) : 0;
        double score = (e.getMaxHealth() + atk * 4 + e.getArmorValue() * 2) / 4.0;
        return (int) Math.max(1, Math.min(150, Math.round(score)));
    }

    /** A boss: tagged forge:bosses, one of the game's own bosses, or one of ours (mini/tower bosses, Zombie Saiyans, Corrupted Soul boss, SR). */
    public static boolean boss(LivingEntity e) {
        return e.getType().is(net.minecraftforge.common.Tags.EntityTypes.BOSSES)
                || e instanceof net.minecraft.world.entity.boss.wither.WitherBoss || e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon
                || e instanceof net.minecraft.world.entity.monster.warden.Warden || e instanceof net.minecraft.world.entity.monster.ElderGuardian
                || e instanceof com.xenowarriors.corrupted.CSoulBossEntity || e instanceof com.xenowarriors.boss.ZombieSaiyanEntity || e instanceof com.xenowarriors.boss.EnderSaiyanEntity || e instanceof com.xenowarriors.boss.XenoDragonEntity
                || e instanceof com.xenowarriors.sr.SrMemberEntity
                || com.xenowarriors.boss.MiniBosses.is(e) || com.xenowarriors.tower.TowerBosses.isBoss(e);
    }

    /**
     * How strong something really is, uncapped (for the size of its aura): the larger of its Xeno Warriors level
     * (Character Level / a bot's level) and a rating from max health, attack and armor; times the square root of its
     * DragonMineZ damage multiplier when that's installed (players and bots); bosses count 2.5x and at least 120.
     * A fresh player is about 6, a zombie 9, an iron golem 40, the Wither ~210, the Warden ~390.
     */
    public static float strength(LivingEntity e) {
        double atk = e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) != null
                ? e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) : 0;
        double s = (e.getMaxHealth() + atk * 4 + e.getArmorValue() * 2) / 4.0;
        net.minecraft.world.entity.player.Player dmzOf = null;
        if (e instanceof ServerPlayer p) {
            if (!(p instanceof net.minecraftforge.common.util.FakePlayer)) s = Math.max(s, com.xenowarriors.stats.Stats.characterLevel(p));
            dmzOf = p;
        } else if (e instanceof com.xenowarriors.bot.PartyBotEntity b) {
            s = Math.max(s, b.botLevel());
            try { dmzOf = com.xenowarriors.bot.PartyBots.standIn(b); } catch (Throwable ignored) {}
        }
        if (dmzOf != null) {
            double m = Math.max(com.xenowarriors.compat.DmzScaling.multiplier(dmzOf, true), com.xenowarriors.compat.DmzScaling.multiplier(dmzOf, false));
            if (Double.isFinite(m) && m > 1) s *= Math.sqrt(Math.min(m, 400));
        }
        if (boss(e)) s = Math.max(120, s * 2.5);
        return (float) Math.max(1, Math.min(100000, s));
    }

    public static int uses(ServerPlayer p) {
        return p.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.senseUses).orElse(0);
    }

    public static double radius(int uses) {
        return RADIUS + (MAX_RADIUS - RADIUS) * Math.min(uses, MASTERY) / MASTERY;
    }

    public static int duration(int uses) {
        return DURATION + (MAX_DURATION - DURATION) * Math.min(uses, MASTERY) / MASTERY;
    }
    private static final Map<UUID, Long> READY_AT = new HashMap<>();

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) {
        HOLDING.remove(e.getEntity().getUUID());
        READY_AT.remove(e.getEntity().getUUID());
    }

    private KarmaSensing() {}

    public static void use(ServerPlayer player) {
        use(player, true);
    }

    /** A threat: something hostile, or anything that's hunting you. */
    /** A corrupted soul, or something with one inside it (showing or hidden). */
    public static boolean corrupted(LivingEntity e) {
        return e instanceof com.xenowarriors.corrupted.CorruptedSoulEntity || e instanceof com.xenowarriors.corrupted.CSoulBossEntity
                || e instanceof com.xenowarriors.npc.DarkPossessedEntity
                || com.xenowarriors.mikiko.SoulExtract.hasSoul(e)
                || com.xenowarriors.sky.CorruptedArmorItem.wearingAny(e);      // corrupted armor reads like a corrupted soul
    }

    /** A faction's backup that came for this player or their party: on their side - friendly, never a threat. */
    static boolean ourBackup(LivingEntity e, ServerPlayer player) {
        UUID o = com.xenowarriors.faction.FactionBackup.ownerOf(e);
        return o != null && com.xenowarriors.combat.Allies.sameSide(o, player.getUUID());
    }

    private static boolean threat(LivingEntity e, ServerPlayer player) {
        if (ourBackup(e, player)) return false;
        return e instanceof net.minecraft.world.entity.monster.Enemy
                || (e instanceof net.minecraft.world.entity.Mob m && m.getTarget() == player);
    }

    // ------------------------------------------------------------------ holding the key: focusing

    /** Holding it: drains Focus (Karma) while the reach widens; the longer you hold, the more you practice. */
    public static final float HOLD_DRAIN = 10F;            // Karma per second
    public static final float MAX_GROW = 2.5F;             // up to 2.5x the range
    private static final Map<UUID, Object[]> HOLDING = new HashMap<>();   // {start tick, friendly}

    /**
     * Pressed the key: one sense right away (as before). Keep holding to focus - the range keeps widening and it
     * keeps sensing until you let go or run out of Focus.
     * @param friendly false = the "players and threats only" setting: skip animals, villagers and other harmless life
     */
    public static void use(ServerPlayer player, boolean friendly) {
        if (ModCapabilities.getType(player) == CharacterType.NONE || player.isSpectator()) return;
        if (com.xenowarriors.ultima.DataSense.is(player)) { com.xenowarriors.ultima.DataSense.use(player); return; }   // Ultima scans instead
        long now = player.level().getGameTime();
        long ready = READY_AT.getOrDefault(player.getUUID(), 0L);
        if (now < ready) {
            player.displayClientMessage(Component.translatable("message.xenowarriors.karma_sense.cooldown", (ready - now + 19) / 20), true);
            return;
        }
        if (now < BROKEN.getOrDefault(player.getUUID(), 0L)) {               // (Technica's sensor, fried by a corrupted soul)
            player.displayClientMessage(Component.literal("Sensor offline - rebooting (" + (BROKEN.get(player.getUUID()) - now + 19) / 20 + "s)").withStyle(net.minecraft.ChatFormatting.RED), true);
            return;
        }
        if (!tech(player) && !Karma.trySpend(player, COST)) return;           // (Yuri and Technica sense with technology: no Karma)
        READY_AT.put(player.getUUID(), now + COOLDOWN);
        practice(player);
        int uses = uses(player);
        scan(player, radius(uses), duration(uses), friendly, true);
        if (now < BROKEN.getOrDefault(player.getUUID(), 0L)) return;         // (her visor just crashed on a corrupted soul: no focusing)
        HOLDING.put(player.getUUID(), new Object[]{(int) player.level().getGameTime(), friendly});
        ModNetwork.sendToTrackingAndSelf(new com.xenowarriors.network.KarmaFocusPacket(player.getId(), true), player);
    }

    /** Let go of the key (or out of Focus). */
    public static void release(ServerPlayer player) {
        if (HOLDING.remove(player.getUUID()) == null) return;
        READY_AT.put(player.getUUID(), player.level().getGameTime() + COOLDOWN);     // cooldown counts from letting go
        ModNetwork.sendToTrackingAndSelf(new com.xenowarriors.network.KarmaFocusPacket(player.getId(), false), player);
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onTick(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        Object[] h = HOLDING.get(p.getUUID());
        if (h == null) return;
        if (!p.isAlive() || p.isSpectator()) { release(p); return; }
        int held = (int) p.level().getGameTime() - (Integer) h[0];
        if (held <= 0) { if (held < -5) release(p); return; }
        if (held % 10 == 0) {
            if (!tech(p) && !Karma.trySpend(p, HOLD_DRAIN / 2F)) {
                p.displayClientMessage(Component.literal("Out of focus...").withStyle(net.minecraft.ChatFormatting.GRAY), true);
                release(p);
                return;
            }
        }
        if (held % 40 == 0) practice(p);                                   // holding it is practice too
        if (held % 20 == 0) {
            int uses = uses(p);
            float grow = Math.min(MAX_GROW, 1F + held / 20F * 0.2F);         // +20% range a second
            scan(p, radius(uses) * grow, duration(uses), (Boolean) h[1], false);
        }
    }

    /** Yuri and Technica sense with technology (her laptop, her visor): it costs no Karma - but corrupted souls glitch it. */
    public static boolean tech(ServerPlayer p) {
        CharacterType t = ModCapabilities.getType(p);
        return t == CharacterType.YURI || t == CharacterType.TECHNICA;
    }

    /** How long a corrupted soul knocks Technica's sensing out. */
    public static final int TECH_BROKEN = 30 * 20;
    private static final Map<UUID, Long> BROKEN = new HashMap<>();
    /** (Tests) */
    public static boolean brokenForTest(ServerPlayer p) { return p.level().getGameTime() < BROKEN.getOrDefault(p.getUUID(), 0L); }
    public static void unbreakForTest(ServerPlayer p) { BROKEN.remove(p.getUUID()); READY_AT.remove(p.getUUID()); }

    public static boolean holding(ServerPlayer p) {
        return HOLDING.containsKey(p.getUUID());
    }

    /** Sky Ore nearby glows for you too (up to 64 blocks away), outlined through the rock. */
    private static void traceSkyOre(ServerPlayer p, double radius, int duration) {
        var ore = com.xenowarriors.sky.ModBlocks.SKY_ORE.get();
        var dark = com.xenowarriors.sky.ModBlocks.CORRUPTED_ORE.get();
        java.util.List<Long> darkFound = new java.util.ArrayList<>();
        var level = p.serverLevel();
        java.util.List<Long> found = new java.util.ArrayList<>();
        int r = (int) radius, cx = p.blockPosition().getX() >> 4, cz = p.blockPosition().getZ() >> 4, cr = (r >> 4) + 1;
        int px = p.blockPosition().getX(), py = p.blockPosition().getY(), pz = p.blockPosition().getZ();
        double r2 = radius * radius;
        for (int dx = -cr; dx <= cr && found.size() < 96; dx++) for (int dz = -cr; dz <= cr && found.size() < 96; dz++) {
            // (a chunk column wholly out of reach: nothing in it could count - skip it before looking at its blocks)
            int x0 = (cx + dx) << 4, z0 = (cz + dz) << 4;
            long hx = Math.max(0, Math.max(x0 - px, px - (x0 + 15))), hz = Math.max(0, Math.max(z0 - pz, pz - (z0 + 15)));
            if (hx * hx + hz * hz > r2) continue;
            var chunk = level.getChunkSource().getChunkNow(cx + dx, cz + dz);
            if (chunk == null) continue;
            var sections = chunk.getSections();
            for (int i = 0; i < sections.length && found.size() < 96; i++) {
                var sec = sections[i];
                int baseY = level.getSectionYFromSectionIndex(i) << 4;
                long hy = Math.max(0, Math.max(baseY - py, py - (baseY + 15)));
                if (hx * hx + hy * hy + hz * hz > r2) continue;                  // (same for a section above or below the reach)
                if (sec == null || sec.hasOnlyAir() || !sec.maybeHas(s -> s.is(ore) || s.is(dark))) continue;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    var st = sec.getBlockState(x, y, z);
                    boolean sky = st.is(ore), corrupt = st.is(dark);
                    if (!sky && !corrupt) continue;
                    var pos = new net.minecraft.core.BlockPos(((cx + dx) << 4) + x, baseY + y, ((cz + dz) << 4) + z);
                    if (pos.distSqr(p.blockPosition()) > radius * radius) continue;
                    if (sky && found.size() < 96) found.add(pos.asLong());
                    if (corrupt && darkFound.size() < 96) darkFound.add(pos.asLong());
                }
            }
        }
        var orePacket = (new com.xenowarriors.network.SkyOreSensedPacket(found.stream().mapToLong(Long::longValue).toArray(),
                darkFound.stream().mapToLong(Long::longValue).toArray(), duration));
        ModNetwork.sendToPlayer(orePacket, p);
        for (ServerPlayer m : partyNearby(p)) ModNetwork.sendToPlayer(orePacket, m);
    }

    /** One more use's worth of practice (with the milestone messages). */
    private static void practice(ServerPlayer player) {
        int uses = uses(player);
        player.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> {
            if (d.senseUses < 1_000_000) d.senseUses++;
        });
        com.xenowarriors.compat.DmzKiTraining.practiced(player);         // (DragonMineZ: trains max Ki too)
        int after = uses + 1;
        if (after == READ_LEVELS) {
            player.sendSystemMessage(Component.literal("Your Karma Sensing is sharp enough to read levels now - sensed players and enemies show theirs.")
                    .withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
        }
        if (after <= MASTERY && after % 10 == 0) {
            player.sendSystemMessage(Component.literal(after == MASTERY
                    ? "Karma Sensing mastered! Range " + Math.round(radius(after)) + " blocks, " + duration(after) / 20 + " seconds."
                    : "Your Karma Sensing grows stronger: range " + Math.round(radius(after)) + " blocks, " + duration(after) / 20 + " seconds.")
                    .withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** Each player's own render distance (chunks), sent with the key press. */
    public static final Map<UUID, Integer> CLIENT_VIEW = new HashMap<>();

    /** Party members within 64 blocks (not you). */
    static java.util.List<ServerPlayer> partyNearby(ServerPlayer p) {
        java.util.List<ServerPlayer> out = new java.util.ArrayList<>();
        for (ServerPlayer m : com.xenowarriors.party.Parties.members(p))
            if (m != p && m.level() == p.level() && m.distanceTo(p) <= 64) out.add(m);
        return out;
    }

    /** As far as you can see: your render distance (in blocks). */
    private static double viewLimit(ServerPlayer p) {
        int chunks = Math.min(p.server.getPlayerList().getViewDistance(), Math.max(2, CLIENT_VIEW.getOrDefault(p.getUUID(), 32)));
        return chunks * 16.0;
    }

    // ------------------------------------------------------------------ being noticed

    /** The chance an enemy feels your sense, untrained and mastered (it falls with practice). */
    public static final float NOTICE_UNTRAINED = 0.5F, NOTICE_MASTERED = 0.03F;
    /** How long a noticing enemy keeps coming (it runs to you - it never teleports). */
    public static final int NOTICE_TICKS = 30 * 20;
    public static final double NOTICE_SPEED = 1.3;
    /** Holding it to focus: each second's widening is a quarter as likely to be felt. */
    public static final float FOCUS_NOTICE = 0.25F;
    private static final java.util.UUID NOTICE_RANGE_ID = java.util.UUID.fromString("5d1c9e2a-7b44-4c21-9a0e-3f6b2d8c4e71");
    private static final String NOTICED_BY = "xw_noticed_by", NOTICED_UNTIL = "xw_noticed_until";
    /** (Tests) enemies that noticed; set to force the roll (0-1), NaN for the real chance. */
    public static int noticedCount;
    public static float testNoticeChance = Float.NaN;

    /** How likely an enemy is to feel your sense: your practice (uses) against mastery. */
    public static float noticeChance(int uses) {
        if (!Float.isNaN(testNoticeChance)) return testNoticeChance;
        float m = Math.min(uses, MASTERY) / (float) MASTERY;
        return NOTICE_UNTRAINED + (NOTICE_MASTERED - NOTICE_UNTRAINED) * m;
    }

    /** Each enemy in reach (not already after you) rolls to feel your sense; those that do come running, their aura flashing. */
    private static void noticed(ServerPlayer player, List<LivingEntity> found, boolean first) {
        if (player.isCreative()) return;
        float chance = noticeChance(uses(player)) * (first ? 1F : FOCUS_NOTICE);
        long now = player.level().getGameTime();
        java.util.List<Integer> ids = new java.util.ArrayList<>();
        for (LivingEntity e : found) {
            if (!(e instanceof net.minecraft.world.entity.PathfinderMob mob) || !(e instanceof net.minecraft.world.entity.monster.Enemy)) continue;
            if (mob.isNoAi() || mob.getTarget() == player || mob.getPersistentData().getLong(NOTICED_UNTIL) > now) continue;
            if (e instanceof com.xenowarriors.bot.PartyBotEntity || corrupted(e) && e.getPersistentData().getBoolean("xw_hidden_soul")) continue;
            if (com.xenowarriors.faction.FactionBackup.ownerOf(e) != null) continue;   // (a faction's backup: friendly - it never comes for you)
            if (player.getRandom().nextFloat() >= chance) continue;
            mob.getPersistentData().putUUID(NOTICED_BY, player.getUUID());
            mob.getPersistentData().putLong(NOTICED_UNTIL, now + NOTICE_TICKS);
            var range = mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE);   // (far off: it doesn't lose you on the way)
            if (range != null && range.getModifier(NOTICE_RANGE_ID) == null)
                range.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(NOTICE_RANGE_ID, "xw karma noticed", 160, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
            mob.setTarget(player);
            mob.getNavigation().moveTo(player, NOTICE_SPEED);
            NOTICING.add(mob.getUUID());
            ids.add(mob.getId());
            noticedCount++;
        }
        if (ids.isEmpty()) return;
        int[] arr = ids.stream().mapToInt(Integer::intValue).toArray();
        ModNetwork.sendToPlayer(new com.xenowarriors.network.KarmaNoticedPacket(arr, NOTICE_TICKS), player);
        for (ServerPlayer m : partyNearby(player)) ModNetwork.sendToPlayer(new com.xenowarriors.network.KarmaNoticedPacket(arr, NOTICE_TICKS), m);
        player.displayClientMessage(Component.literal(arr.length == 1 ? "Something felt you sensing it - it's coming!" : arr.length + " enemies felt you sensing them - they're coming!")
                .withStyle(net.minecraft.ChatFormatting.RED), false);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_NEARBY_CLOSER, SoundSource.HOSTILE, 0.6F, 1.4F);
    }

    private static final java.util.Set<UUID> NOTICING = new java.util.HashSet<>();

    /** The ones coming for you: they keep running to you (never teleporting) until they reach you or it wears off. */
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onServerTick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || NOTICING.isEmpty()) return;
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getTickCount() % 10 != 0) return;
        java.util.Iterator<UUID> it = NOTICING.iterator();
        while (it.hasNext()) {
            UUID id = it.next();
            net.minecraft.world.entity.Mob mob = null;
            for (var l : server.getAllLevels()) if (l.getEntity(id) instanceof net.minecraft.world.entity.Mob m) { mob = m; break; }
            if (mob == null || !mob.isAlive()) { it.remove(); continue; }
            long now = mob.level().getGameTime();
            var tag = mob.getPersistentData();
            ServerPlayer p = tag.hasUUID(NOTICED_BY) ? server.getPlayerList().getPlayer(tag.getUUID(NOTICED_BY)) : null;
            if (p == null || !p.isAlive() || p.level() != mob.level() || p.isCreative() || p.isSpectator() || now > tag.getLong(NOTICED_UNTIL)) {
                forget(mob); it.remove(); continue;
            }
            if (mob.getTarget() == null || !mob.getTarget().isAlive()) mob.setTarget(p);
            if (mob.getTarget() == p && mob.distanceToSqr(p) > 3.5 * 3.5 && (mob.getNavigation().isDone() || mob.tickCount % 40 == 0))
                mob.getNavigation().moveTo(p, NOTICE_SPEED);
        }
    }

    private static void forget(net.minecraft.world.entity.Mob mob) {
        mob.getPersistentData().remove(NOTICED_BY); mob.getPersistentData().remove(NOTICED_UNTIL);
        var range = mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE);
        if (range != null) range.removeModifier(NOTICE_RANGE_ID);
    }

    /** (Tests) as if these were just sensed (first press). */
    public static void noticedForTest(ServerPlayer p, List<LivingEntity> found) { noticed(p, found, true); }

    /** (Tests) is this mob coming for this player because it felt their sense? */
    public static boolean noticedBy(net.minecraft.world.entity.Mob mob, ServerPlayer p) {
        var t = mob.getPersistentData();
        return t.hasUUID(NOTICED_BY) && t.getUUID(NOTICED_BY).equals(p.getUUID()) && t.getLong(NOTICED_UNTIL) > mob.level().getGameTime();
    }

    private static void scan(ServerPlayer player, double wanted, int DURATION, boolean friendly, boolean first) {
        int uses = uses(player);
        // never further than you can see; reaching past that, your sense is strong enough to read everyone's stats
        double limit = viewLimit(player);
        boolean overflow = wanted > limit;
        final double RADIUS = Math.min(wanted, limit);
        List<LivingEntity> found = player.level().getEntitiesOfClass(LivingEntity.class, new AABB(player.blockPosition()).inflate(RADIUS),
                e -> e != player && e.isAlive() && !(e instanceof ArmorStand) && e.distanceToSqr(player) <= RADIUS * RADIUS
                        && !(e instanceof Player p && (p.isSpectator() || (HoodieItem.wearing(p) && uses < MASTERY))) && !com.xenowarriors.you.YouDevil.masked(e)   // (a Devil's Karma Mask: not even a mastered sense finds them)
                        && (friendly || e instanceof Player || threat(e, player) || corrupted(e)));
        int[] ids = found.stream().mapToInt(LivingEntity::getId).toArray();
        // a fully mastered sense can feel people through a Karma-reducing hoodie - but only faintly, no level (-1)
        int[] levels = found.stream().mapToInt(e -> e instanceof Player p && HoodieItem.wearing(p) ? -1 : power(e)).toArray();
        // anything with a corrupted soul in it (hidden ones too) feels like the soul itself
        int[] souls = found.stream().filter(KarmaSensing::corrupted).mapToInt(LivingEntity::getId).toArray();
        if (souls.length > 0 && ModCapabilities.getType(player) == CharacterType.TECHNICA) {   // a corrupted soul: her visor can't read it - it crashes
            long now = player.level().getGameTime();
            BROKEN.put(player.getUUID(), now + TECH_BROKEN);
            READY_AT.put(player.getUUID(), now + TECH_BROKEN);
            HOLDING.remove(player.getUUID());
            ModNetwork.sendToTrackingAndSelf(new com.xenowarriors.network.KarmaFocusPacket(player.getId(), false), player);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1F, 0.6F);
            player.displayClientMessage(Component.literal("ERROR - signal can't be read! Visor crashed - sensing offline " + TECH_BROKEN / 20 + "s").withStyle(net.minecraft.ChatFormatting.RED), false);
            return;
        }
        if (souls.length > 0 && ModCapabilities.getType(player) == CharacterType.YURI && first)   // Yuri's laptop: an error, but she keeps sensing
            player.displayClientMessage(Component.literal("ERROR: unknown entity detected (" + souls.length + ")").withStyle(net.minecraft.ChatFormatting.RED), false);
        // their stats (shown to you if you're the stronger one): attack damage x10, defense
        int[] damage = found.stream().mapToInt(e -> e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) != null
                ? (int) Math.round(e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 10) : 0).toArray();
        int[] armor = found.stream().mapToInt(LivingEntity::getArmorValue).toArray();
        // how strong each one really is (x10) and which are bosses: their aura's size, next to each viewer's own strength
        int[] might = found.stream().mapToInt(e -> e instanceof Player p && HoodieItem.wearing(p) ? -1 : Math.round(strength(e) * 10)).toArray();
        int[] bosses = found.stream().filter(KarmaSensing::boss).mapToInt(LivingEntity::getId).toArray();
        int[] friends = found.stream().filter(e -> ourBackup(e, player)).mapToInt(LivingEntity::getId).toArray();   // (your backup: shown friendly)
        ModNetwork.sendToPlayer(new KarmaSensedPacket(ids, levels, DURATION, uses >= READ_LEVELS || overflow, souls, damage, armor, first, (float) RADIUS, overflow,
                might, bosses, strength(player), friends), player);
        // party members close by (64 blocks) see what you sense too
        for (ServerPlayer m : partyNearby(player)) {
            ModNetwork.sendToPlayer(new KarmaSensedPacket(ids, levels, DURATION, uses >= READ_LEVELS || overflow, souls, damage, armor, first, (float) RADIUS, overflow,
                    might, bosses, strength(m), friends), m);
            if (first) m.displayClientMessage(Component.literal(player.getName().getString() + " is sharing their Karma Sensing with you")
                    .withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), true);
        }
        if (first) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8F, 1.6F);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.8F);
        }
        player.displayClientMessage(Component.literal(first ? "" : "Focusing: " + Math.round(RADIUS) + " blocks - ")
                .append(Component.translatable("message.xenowarriors.karma_sense.found", ids.length)), true);
        traceSkyOre(player, Math.min(RADIUS, 64), DURATION);
        noticed(player, found, first);                                     // (a weak sense: enemies may feel it, and come for you)
        if (!first) return;
        // "I think someone is trying to trace my karma"
        for (LivingEntity e : found) {
            if (e instanceof ServerPlayer other && ModCapabilities.getType(other) != CharacterType.NONE) {
                other.displayClientMessage(Component.translatable("message.xenowarriors.karma_sense.traced"), true);
                ModNetwork.sendToPlayer(new com.xenowarriors.network.KarmaTracerPacket(player.getId(), Math.min(DURATION, 10 * 20)), other);   // (and they see who: your silhouette)
            }
        }
    }
}
