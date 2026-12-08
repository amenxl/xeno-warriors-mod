package com.xenowarriors.skill.ffr;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.skill.Skill;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Kamatsu Norio Style of Life (the Freedom Fighters, Season 3 - everyone but Fox Girl): a short rhythm game, right in
 * the fight. While you dance you can't be hurt or knocked back - you're dodging; but now and then an attack comes up
 * as a skull note instead: hit it and that attack lands, let it pass and it's dodged. Every note you hit lands a hit on
 * who you're locked on to (or everyone round you - a breakdance spin every fourth); every miss, you take a hit. Then the finisher, as strong as your accuracy, on who you were locked on to - or, with
 * enemies all round you, a breakdance spin that hits every one of them. Another player you're locked on to can't fly
 * or get away until it's over; if they answer with their own, the higher score lands the attack.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class KamatsuNorio implements Skill {
    public static final String ID = "kamatsu_norio";
    /** The songs it can be danced to once Season 7 is unlocked (sounds/rhythm_<id>.ogg, rhythm/<id>.json - tools/xw/rhythm/song_chart.py). */
    public static final String[][] SONG_NAMES = {
            {"jigg_in_ya_boots", "Jigg In Ya Boots"}, {"tonight_its_goin_down", "Tonight It's Goin Down"}, {"athrea_beat", "Athrea Beat"},
            {"fox_king", "Fox King"}, {"angel_of_death_showcase", "Angel of Death Showcase"}, {"bounce", "Bounce"},
            {"holy_matrimony_battle", "Holy Matrimony Battle"}, {"rap_note", "Rap Note"}, {"ranrea_ada", "Ranrea Ada"},
            {"ranrea_eyecatcher_jingle", "Ranrea Eye Catcher (Ada Jingle)"}, {"skybreak_pursuit", "Skybreak Pursuit"}, {"immortal_sin", "Immortal Sin"},
            {"the_blade_within", "The Blade Within"}, {"untitled_song", "Untitled Song"}, {"updated_demon", "Updated Demon"},
            {"fighting_ultima", "Fighting Ultima"},
            // (only ever for Style of Life - no discs of these)
            {"head_bang", "Head Bang"}, {"hippidi_hop", "Hippidi Hop"}, {"light_it_up_boy", "Light It Up Boy"}, {"non_stop", "Non Stop"},
            {"party_robot", "Party Robot"}, {"siren_song", "Siren Song"}, {"too_hot", "Too Hot"}, {"what_what_wowow", "What What Wowow"},
            {"lets_get_it_started", "Let's Get It Started"}};
    public static final List<String> SONGS = Arrays.stream(SONG_NAMES).map(a -> a[0]).toList();

    public static String songName(String id) { for (String[] a : SONG_NAMES) if (a[0].equals(id)) return a[1]; return id; }
    public static final double SURROUND = 4.5, HOLD = 4.0;
    public static final float NOTE_HIT = 2.5F, MISS_HURT = 1.5F, FINISHER = 26F;
    /** Attacked while dancing: the chance a skull note comes up (hit it and the attack lands), at most one this often (ticks), this many waiting. */
    public static final float SKULL_CHANCE = 0.4F;
    public static final int SKULL_GAP = 20, SKULL_MAX = 3;
    /** A note's hit lands from this close; further, you dance over (WALK_SPEED a tick) - and a hit there teleports you in, or (KARMA_CHANCE) is a Karma Blast from where you are. */
    public static final double REACH = 3.2, WALK_FROM = 2.4, WALK_SPEED = 0.24;
    public static final float KARMA_CHANCE = 0.35F, KARMA_MULT = 1.3F;
    public static final int KARMA_RGB = 0xFF5AD2;
    /** How long a dance pose is sent for (it's sent again whenever it changes). */
    static final int DANCE_TICKS = 20 * 120;

    @Override public String getId() { return ID; }
    @Override public int getCooldownTicks() { return 45 * 20; }
    @Override public int getKarmaCost() { return 35; }

    static final class Dance {
        final UUID player; Integer target; int hits, notes, score; boolean over; long started, lastSkull = -1000;
        /** its dance (anim.Poses.DANCES), walking over to them, when to put the dance back on after a move (0 none) */
        int dance; boolean walking; long repose;
        /** the attacks waiting on skull notes (oldest first): hit the note and that one lands */
        final ArrayDeque<Object[]> skulls = new ArrayDeque<>();
        Dance(UUID player) { this.player = player; }
    }
    private static final Map<UUID, Dance> DANCING = new HashMap<>();
    /** A dancer's finished result waiting for the one they faced to finish theirs (player vs player). */
    private static final Map<UUID, Integer> WAITING = new HashMap<>();
    private static boolean selfHurt;
    /** (Tests) dances, spins, finishers landed, notes missed, duels decided. */
    public static int dances, spins, finishers, missed, duels;
    /** (Tests) skull notes sent, hit (the attack landed), dodged; enemies hit by notes. */
    public static int skullsSent, skullsHit, skullsDodged, noteHits;
    /** (Tests) teleports in to land a note, Karma Blasts instead, ticks spent dancing over. */
    public static int dashes, karmaBlasts, walkTicks;

    public static boolean dancing(Player p) { return DANCING.containsKey(p.getUUID()); }

    @Override
    public boolean use(ServerPlayer p) {
        if (DANCING.containsKey(p.getUUID()) || com.xenowarriors.game.Rhythm.busy(p)) return false;
        LivingEntity t = target(p);
        Dance d = new Dance(p.getUUID());
        d.target = t == null ? null : t.getId();
        d.started = p.level().getGameTime();
        int lv = level(t);                                                        // (the stronger they are, the harder and faster the notes)
        boolean ok;
        if (p instanceof net.minecraftforge.common.util.FakePlayer) {             // (a bot: it dances it out by itself - mostly on the beat)
            int n = 10 + lv * 2;
            float skill = 0.85F - lv * 0.05F;
            int[] hits = {0};
            for (int i = 0; i < n; i++) {
                int k = p.getRandom().nextFloat() < skill ? (p.getRandom().nextBoolean() ? 3 : 2) : 0;
                if (k > 0) hits[0]++;
                com.xenowarriors.skill.ServerScheduler.later(10 + i * 8, () -> note(p, d, k));
            }
            com.xenowarriors.skill.ServerScheduler.later(14 + n * 8, () -> end(p, d, new com.xenowarriors.game.Rhythm.Result(true, hits[0] * 300, Math.round(1000F * hits[0] / n), false)));
            ok = true;
        } else {
            String song = SONGS.isEmpty() ? null : SONGS.get(p.getRandom().nextInt(SONGS.size()));   // (always one of its songs - no longer waiting for Season 7)
            ok = com.xenowarriors.game.Rhythm.startFight(p, lv, p.getRandom().nextLong(), song, k -> note(p, d, k), r -> end(p, d, r));
        }
        if (!ok) return false;
        d.dance = com.xenowarriors.anim.Poses.DANCES[p.getRandom().nextInt(com.xenowarriors.anim.Poses.DANCES.length)];
        com.xenowarriors.anim.Poses.play(p, d.dance, DANCE_TICKS);              // (one of the dances, all the way through)
        DANCING.put(p.getUUID(), d);
        dances++;
        say(p, "Kamatsu Norio... Style of Life!");
        p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.PLAYERS, 1F, 1F);
        return true;
    }

    /** How hard the song is (1-5): by how strong who you face is - their health and their hit. */
    public static int level(LivingEntity t) {
        if (t == null) return 1;
        double hp = t.getMaxHealth();
        var atk = t.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        double power = hp + (atk == null ? 0 : atk.getValue() * 6);
        return power < 40 ? 1 : power < 80 ? 2 : power < 160 ? 3 : power < 320 ? 4 : 5;
    }

    private static void say(ServerPlayer p, String line) {
        Component c = Component.literal(p.getName().getString() + ": ").withStyle(ChatFormatting.WHITE).append(Component.literal(line).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        for (ServerPlayer o : p.serverLevel().players()) if (o.distanceToSqr(p) < 40 * 40) o.displayClientMessage(c, true);
    }

    /** Who you're locked on to (else what you're aiming at). */
    static LivingEntity target(ServerPlayer p) {
        LivingEntity t = com.xenowarriors.toggle.Passives.locked(p, 16);
        if (t == null) t = com.xenowarriors.skill.SkillTargeting.homing(p, 14);
        return t;
    }

    private static LivingEntity targetOf(ServerPlayer p, Dance d) {
        return d.target != null && p.level().getEntity(d.target) instanceof LivingEntity t && t.isAlive() && t.distanceTo(p) < 24 ? t : null;
    }

    /** Enemies all round you: two or more within reach. */
    static List<LivingEntity> surrounding(ServerPlayer p) {
        List<LivingEntity> l = new ArrayList<>();
        for (LivingEntity e : com.xenowarriors.skill.SkillTargeting.around(p, p.position(), SURROUND, 3, 12))
            if (e != p && com.xenowarriors.skill.SkillTargeting.canTarget(p, e) && (e instanceof net.minecraft.world.entity.monster.Enemy || e instanceof Mob m && m.getTarget() == p || e instanceof Player)) l.add(e);
        return l;
    }

    /** A note: every hit lands one on who you're locked on to - or everyone round you (a spin every fourth); a miss hurts you. A skull note hit: the attack it stands for lands. */
    static void note(ServerPlayer p, Dance d, int kind) {
        if (d.over || !p.isAlive()) return;
        if (kind >= 4) { skull(p, d, kind == 4); return; }
        ServerLevel l = p.serverLevel();
        d.notes++;
        if (kind == 0) {
            missed++;
            selfHurt = true;
            try { p.hurt(p.damageSources().magic(), MISS_HURT); } finally { selfHurt = false; }
            l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.7F, 1.2F);
            return;
        }
        d.hits++;
        d.score += kind == 3 ? 350 : kind == 2 ? 200 : 50;
        l.sendParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 2.1, p.getZ(), 1, 0.3, 0.1, 0.3, (kind / 3.0));
        float dmg = NOTE_HIT * (kind == 3 ? 1.5F : kind == 2 ? 1F : 0.5F) * damageMult(p);
        List<LivingEntity> round = surrounding(p);
        round.removeIf(e -> e instanceof Player tp && dancing(tp));               // (a dancer dodges: it's settled at the end)
        LivingEntity t = targetOf(p, d);
        if (t instanceof Player tp && dancing(tp)) t = null;
        if (round.size() >= 2) {
            if (d.hits % 4 == 0) { spin(p, round, dmg); d.repose = l.getGameTime() + 10; }   // (every fourth: the breakdance, with a push - then back to the dance)
            else for (LivingEntity e : round) hit(p, e, dmg);
            noteHits += round.size();
        } else if (t != null) land(p, d, t, dmg);
        else if (round.size() == 1) land(p, d, round.get(0), dmg);
    }

    /** A note's hit on one of them: close, it lands; further, you're teleported in to land it - or now and then it's a Karma Blast from where you are. */
    static void land(ServerPlayer p, Dance d, LivingEntity t, float dmg) {
        noteHits++;
        if (t.distanceTo(p) <= REACH + t.getBbWidth() / 2) { hit(p, t, dmg); return; }
        if (p.getRandom().nextFloat() < KARMA_CHANCE || !dashTo(p, t)) {
            karmaBlasts++;
            com.xenowarriors.skill.sp.DojoSkills.blast(p, t, dmg * KARMA_MULT, KARMA_RGB);
            return;
        }
        hit(p, t, dmg);
    }

    /** Teleported in front of them (facing them), if there's room there. */
    static boolean dashTo(ServerPlayer p, LivingEntity t) {
        Vec3 away = p.position().subtract(t.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1e-4) away = new Vec3(0, 0, 1);
        away = away.normalize().scale(t.getBbWidth() / 2 + 1.1);
        for (double dy : new double[]{0, 1, -1}) {
            Vec3 at = t.position().add(away).add(0, dy, 0);
            if (!p.level().noCollision(p, p.getBoundingBox().move(at.subtract(p.position())))) continue;
            ServerLevel l = p.serverLevel();
            l.sendParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 1, p.getZ(), 4, 0.3, 0.5, 0.3, 0.5);
            float yaw = (float) Math.toDegrees(Math.atan2(-(t.getX() - at.x), t.getZ() - at.z));
            p.connection.teleport(at.x, at.y, at.z, yaw, p.getXRot());
            p.setYHeadRot(yaw);
            p.fallDistance = 0;
            l.sendParticles(ParticleTypes.NOTE, at.x, at.y + 1, at.z, 4, 0.3, 0.5, 0.3, 0.5);
            l.playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.4F, 1.6F);
            dashes++;
            return true;
        }
        return false;
    }

    /** A skull note came and went: hit, and the attack it stood for lands; dodged, and it's gone. */
    static void skull(ServerPlayer p, Dance d, boolean hit) {
        Object[] a = d.skulls.poll();
        if (!hit) { skullsDodged++; return; }
        skullsHit++;
        float dmg = a == null ? MISS_HURT : (Float) a[1];
        net.minecraft.world.damagesource.DamageSource src = a == null ? p.damageSources().magic() : (net.minecraft.world.damagesource.DamageSource) a[0];
        selfHurt = true;
        try { p.invulnerableTime = 0; p.hurt(src, dmg); } finally { selfHurt = false; }
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.9F, 0.8F);
        p.displayClientMessage(Component.literal("You hit the skull note - the attack lands!").withStyle(ChatFormatting.RED), true);
    }

    static float damageMult(ServerPlayer p) { return com.xenowarriors.skill.SkillLevels.damageMult(com.xenowarriors.skill.SkillLevels.tier(p, ID)); }

    static void hit(ServerPlayer p, LivingEntity t, float dmg) {
        t.invulnerableTime = 0;
        t.hurt(p.damageSources().playerAttack(p), dmg);
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.CRIT, t.getX(), t.getY() + t.getBbHeight() * 0.6, t.getZ(), 8, 0.3, 0.3, 0.3, 0.2);
    }

    /** The breakdance: legs spinning round, a flip - everyone round you is hit. */
    static void spin(ServerPlayer p, List<LivingEntity> round, float dmg) {
        ServerLevel l = p.serverLevel();
        spins++;
        com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.SHAPE, 10);
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            l.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX() + Math.cos(a) * 1.6, p.getY() + 0.4, p.getZ() + Math.sin(a) * 1.6, 1, 0, 0, 0, 0);
        }
        l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1F, 1.3F);
        for (LivingEntity e : round) {
            hit(p, e, dmg);
            Vec3 out = e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(0.6);
            e.push(out.x, 0.25, out.z); e.hurtMarked = true;
        }
    }

    /** The song's over: the finisher, as strong as your accuracy. */
    static void end(ServerPlayer p, Dance d, com.xenowarriors.game.Rhythm.Result r) {
        d.over = true;
        DANCING.remove(p.getUUID());
        com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.CHEER, 1);   // (the dance stops)
        if (!p.isAlive() || r.quit() && d.notes == 0) return;
        int score = Math.max(r.score(), d.score);
        float acc = r.accuracy() / 1000F;
        LivingEntity t = targetOf(p, d);
        // facing another player who answered with their own: the higher score lands it
        if (t instanceof ServerPlayer tp) {
            Dance their = DANCING.get(tp.getUUID());
            if (their != null && their.target != null && their.target == p.getId()) { WAITING.put(p.getUUID(), score); return; }   // (wait for theirs)
            Integer theirs = WAITING.remove(tp.getUUID());
            if (theirs != null) {
                duels++;
                if (theirs > score) { finisher(tp, p, theirs, 1F); say(tp, "Higher score - the attack lands!"); return; }
                say(p, "Higher score - the attack lands!");
            }
        }
        float pow = (float) Math.pow(Math.max(0F, acc), 1.2);
        if (pow <= 0.05F) { p.displayClientMessage(Component.literal("Off the beat - the finisher misses").withStyle(ChatFormatting.GRAY), true); return; }
        List<LivingEntity> round = surrounding(p);
        if (round.size() >= 2) { spin(p, round, FINISHER * pow * damageMult(p)); finishers++; return; }
        if (t != null) finisher(p, t, score, pow);
    }

    static void finisher(ServerPlayer p, LivingEntity t, int score, float pow) {
        finishers++;
        if (t.distanceTo(p) > REACH + t.getBbWidth() / 2) dashTo(p, t);           // (in close for it)
        hit(p, t, FINISHER * pow * damageMult(p));
        com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_THRUST, 8);
        p.level().playSound(null, t.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1F, 0.9F);
    }

    // ---------------------------------------------------------------- dancing: no damage, no knockback; a player you face can't get away

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttacked(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || selfHurt) return;
        Dance d = DANCING.get(p.getUUID());
        if (d == null) return;
        e.setCanceled(true);                                                      // (dancing: dodged...)
        // ...but now and then an attack comes up as a skull note - hit it and that attack lands
        if (p instanceof net.minecraftforge.common.util.FakePlayer || e.getSource().getEntity() == null || e.getAmount() <= 0) return;
        long now = p.level().getGameTime();
        if (now - d.lastSkull < SKULL_GAP || d.skulls.size() >= SKULL_MAX || p.getRandom().nextFloat() >= SKULL_CHANCE) return;
        int id = com.xenowarriors.game.Rhythm.fightId(p);
        if (id < 0) return;
        d.lastSkull = now;
        d.skulls.add(new Object[]{e.getSource(), e.getAmount()});
        skullsSent++;
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.RhythmSkullPacket(id), p);
    }

    /** (Tests) an attack while dancing, as if it came up as a skull note (no chance roll). */
    public static boolean skullForTest(ServerPlayer p, net.minecraft.world.damagesource.DamageSource src, float amount) {
        Dance d = DANCING.get(p.getUUID());
        int id = com.xenowarriors.game.Rhythm.fightId(p);
        if (d == null || id < 0) return false;
        d.skulls.add(new Object[]{src, amount});
        skullsSent++;
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.RhythmSkullPacket(id), p);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onKnockback(LivingKnockBackEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && DANCING.containsKey(p.getUUID())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        Dance d = DANCING.get(p.getUUID());
        if (d == null) return;
        if (!p.isAlive()) { DANCING.remove(p.getUUID()); return; }
        LivingEntity t = targetOf(p, d);
        if (!(p instanceof net.minecraftforge.common.util.FakePlayer)) walk(p, d, t);
        if (t instanceof ServerPlayer tp && tp != p) {                            // (held in: no flying off, no running away)
            if (tp.getAbilities().flying && !tp.isCreative()) { tp.getAbilities().flying = false; tp.onUpdateAbilities(); }
            double dist = tp.distanceTo(p);
            if (dist > HOLD) {
                Vec3 to = p.position().add(tp.position().subtract(p.position()).normalize().scale(HOLD - 0.5));
                tp.connection.teleport(to.x, Math.max(to.y, p.getY()), to.z, tp.getYRot(), tp.getXRot());
                tp.displayClientMessage(Component.literal(p.getName().getString() + "'s Style of Life holds you in - it's not over yet!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        }
    }

    /** Dancing over to who you're locked on to (a dance-walk), when they're not close; the dance again when you get there. */
    static void walk(ServerPlayer p, Dance d, LivingEntity t) {
        long now = p.level().getGameTime();
        boolean go = t != null && !(t instanceof Player tp && dancing(tp)) && t.distanceTo(p) > WALK_FROM + t.getBbWidth() / 2 && surrounding(p).size() < 2;
        if (go) {
            Vec3 dir = t.position().subtract(p.position()).multiply(1, 0, 1);
            if (dir.lengthSqr() > 1e-4) {
                dir = dir.normalize().scale(WALK_SPEED);
                double vy = p.horizontalCollision && p.onGround() ? 0.42 : p.getDeltaMovement().y;   // (a block in the way: hop up it)
                p.setDeltaMovement(dir.x, vy, dir.z);
                p.hurtMarked = true;
                float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
                if (Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw - p.getYRot())) > 8F)   // (turned to face them: a turn only - where you are and how you're moving stay)
                    p.connection.teleport(0, 0, 0, yaw, p.getXRot(), java.util.EnumSet.of(net.minecraft.world.entity.RelativeMovement.X, net.minecraft.world.entity.RelativeMovement.Y, net.minecraft.world.entity.RelativeMovement.Z));
                walkTicks++;
            }
        }
        if (go != d.walking || (d.repose > 0 && now >= d.repose)) {
            d.walking = go; d.repose = 0;
            com.xenowarriors.anim.Poses.play(p, go ? com.xenowarriors.anim.Poses.DANCE_WALK : d.dance, DANCE_TICKS);
        }
    }

    /** (Tests) who the dance is on, and who's round you. */
    public static String targetsForTest(ServerPlayer p) {
        Dance d = DANCING.get(p.getUUID());
        if (d == null) return "not dancing";
        LivingEntity t = targetOf(p, d);
        return "target " + d.target + " -> " + (t == null ? "none" : t.getType().toShortString() + " at " + String.format("%.1f", t.distanceTo(p))) + ", round " + surrounding(p).size() + ", over " + d.over + ", notes " + d.notes;
    }

    public static void serverReset() { DANCING.clear(); WAITING.clear(); }
}
