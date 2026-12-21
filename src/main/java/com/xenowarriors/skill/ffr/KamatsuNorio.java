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
    /** Teaming up: who's near enough to be asked (or a bot of yours to join), how long the ask lasts, how far round you two the enemies are hit. */
    public static final double TEAM_RANGE = 12, TEAM_AROUND = 10;
    public static final int INVITE_TICKS = 20 * 8;
    /** At most this many dancing together (you and five more). */
    public static final int MAX_TEAM = 6;
    /** (Tests) whether a bot or player has it regardless of the season being unlocked. */
    public static boolean testAnySeason;
    /** How long a dance pose is sent for (it's sent again whenever it changes). */
    static final int DANCE_TICKS = 20 * 120;

    @Override public String getId() { return ID; }
    @Override public int getCooldownTicks() { return 45 * 20; }
    @Override public int getKarmaCost() { return 35; }

    static final class Dance {
        final UUID player; Integer target; int hits, notes, score; boolean over; long started, lastSkull = -1000;
        /** its dance (anim.Poses.DANCES), walking over to them, when to put the dance back on after a move (0 none) */
        int dance; boolean walking; long repose;
        /** teamed up, back to back: who joined you (players, or bots of yours - in turn order, the first is turn 1), whose turns are yours (0 the leader's, -1 not teamed), the leader (for one who joined); whose bot hits next */
        final List<UUID> team = new ArrayList<>(); UUID leader; int idx = -1; int lv = 1; String song; int botTurn;
        /** good notes in a row; the dance floor's down (DanceFloor) */
        int streak; boolean floored;
        /** how many times its song goes round (the skill's tier); round the floor's edge gathering them in (a lap: when it ends; when the next comes); seconds with no one to fight about */
        int loops = 1; long lapUntil = -1, nextLap = -1; double lapAngle; int noFoes;
        /** where they were last tick (a big jump - another place, another world - ends the dance) */
        Vec3 lastAt; net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> lastDim;
        /** the attacks waiting on skull notes (oldest first): hit the note and that one lands */
        final ArrayDeque<Object[]> skulls = new ArrayDeque<>();
        /** the ultimate (Endless Style of Life): song after song till the Karma's gone, it's stopped or no one's left; songs danced; when the next Karma note comes */
        boolean ult; int songs = 1; long nextKarma = -1;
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
    /** (Tests) how the last skull note that was hit went. */
    public static String lastSkull = "-";
    /** Teleporting in to land a hit: at most this far, and this much higher or lower. */
    public static final double DASH_MAX = 16, DASH_DY = 3;
    /** Moved further than this in a tick by something else (a mission's next place, a teleport, another world): the dance ends. */
    public static final double JUMP = 24;
    /** How far from its floor's centre a lap still goes round it; how far off (and how far above or below) it still dances over to its target. */
    public static final double LAP_FROM = DanceFloor.RADIUS + 6, WALK_MAX = 24, WALK_DY = 6;
    /** (Tests) dances ended by being moved away; steps not taken because there was no ground ahead. */
    public static int movedStops, edgeStops;

    /** The dance's own teleports (a dash in, back to back): not a move away. */
    static void settle(LivingEntity e) {
        if (e instanceof ServerPlayer sp) { Dance d = DANCING.get(sp.getUUID()); if (d != null) { d.lastAt = sp.position(); d.lastDim = sp.level().dimension(); } }
    }

    /** (Tests) dashes refused because the way there went through the ground (a cave or hole below, a ledge in the way). */
    public static int pitDashes;

    /** A straight way there - at the feet and at the eyes - with nothing solid in it: you could have run it. */
    static boolean clearPath(ServerPlayer p, Vec3 at) {
        net.minecraft.world.level.Level l = p.level();
        double eye = p.getEyeHeight();
        for (double h : new double[]{0.3, eye}) {
            Vec3 from = p.position().add(0, h, 0), to = at.add(0, h, 0);
            if (l.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType()
                    != net.minecraft.world.phys.HitResult.Type.MISS) return false;
        }
        return true;
    }

    /** Ground within a few blocks under this spot (no dancing off an edge into the void). */
    static boolean groundAhead(ServerPlayer p, Vec3 at) {
        net.minecraft.world.level.Level l = p.level();
        net.minecraft.core.BlockPos.MutableBlockPos b = net.minecraft.core.BlockPos.containing(at.x, p.getY() + 0.5, at.z).mutable();
        if (!l.isLoaded(b)) return false;
        for (int i = 0; i < 5; i++) { b.move(0, -1, 0); if (!l.getBlockState(b).getCollisionShape(l, b).isEmpty()) return true; }
        return false;
    }
    /** (Tests) teleports in to land a note, Karma Blasts instead, ticks spent dancing over. */
    public static int dashes, karmaBlasts, walkTicks;
    /** (Tests) teamed up with a player, with a bot; a partner's hits. */
    public static int teamUps, botTeamUps, partnerHits;
    /** Asked to join someone's: invitee -> {leader, until}. */
    private static final Map<UUID, Object[]> INVITES = new HashMap<>();

    public static boolean dancing(Player p) { return DANCING.containsKey(p.getUUID()); }

    /** Someone who joined this player back to back is still dancing. */
    public static boolean teamDancing(Player p) {
        for (Dance d : DANCING.values()) if (p.getUUID().equals(d.leader)) return true;
        return false;
    }

    @Override
    public boolean use(ServerPlayer p) { return start(p, false); }

    /** Starts the dance - the plain one, or the ultimate (song after song, a wider reach, Karma draining). */
    static boolean start(ServerPlayer p, boolean ult) {
        if (DANCING.containsKey(p.getUUID()) || com.xenowarriors.game.Rhythm.busy(p)) return false;
        LivingEntity t = target(p);
        Dance d = new Dance(p.getUUID());
        d.ult = ult && !(p instanceof net.minecraftforge.common.util.FakePlayer);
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
            d.song = song; d.lv = lv;
            d.loops = d.ult ? 1 : loopsFor(p);                                    // (the ultimate: one time through, then the next song)
            ok = com.xenowarriors.game.Rhythm.startFight(p, lv, p.getRandom().nextLong(), song, d.loops, k -> note(p, d, k), r -> end(p, d, r));
        }
        if (!ok) return false;
        d.dance = com.xenowarriors.anim.Poses.DANCES[p.getRandom().nextInt(com.xenowarriors.anim.Poses.DANCES.length)];
        com.xenowarriors.anim.Poses.play(p, d.dance, DANCE_TICKS);              // (one of the dances, all the way through)
        DANCING.put(p.getUUID(), d);
        dances++;
        if (d.ult) { ultStarts++; d.nextKarma = p.level().getGameTime() + karmaGap(p); }
        say(p, d.ult ? "Kamatsu Norio... Style of Life - it never stops!" : "Kamatsu Norio... Style of Life!");
        p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.PLAYERS, 1F, 1F);
        if (!(p instanceof net.minecraftforge.common.util.FakePlayer)) invite(p, d);   // (someone else with it can join in)
        return true;
    }

    // ---------------------------------------------------------------- teaming up: back to back, turns about

    /** This player has it (it's their character's, its season open). */
    public static boolean hasSkill(ServerPlayer p) { return poolHas(p.server, com.xenowarriors.skill.SkillPool.of(p)); }
    static boolean hasSkill(net.minecraft.server.MinecraftServer s, com.xenowarriors.character.CharacterType t) { return poolHas(s, com.xenowarriors.skill.SkillPool.of(t)); }
    private static boolean poolHas(net.minecraft.server.MinecraftServer s, List<com.xenowarriors.skill.SkillPool.Entry> pool) {
        for (var e : pool) if (e.skill().getId().equals(ID) && (testAnySeason || com.xenowarriors.character.Seasons.unlocked(s, e.season()))) return true;
        return false;
    }

    /** Your party members near you who have it are asked to join; nobody to ask: a bot of yours that has it joins. */
    static void invite(ServerPlayer p, Dance d) {
        long now = p.level().getGameTime();
        int asked = 0;
        for (ServerPlayer m : com.xenowarriors.party.Parties.members(p)) {
            if (m == p || m.level() != p.level() || m.distanceTo(p) > TEAM_RANGE || !m.isAlive() || DANCING.containsKey(m.getUUID())
                    || com.xenowarriors.game.Rhythm.busy(m) || !hasSkill(m)) continue;
            INVITES.put(m.getUUID(), new Object[]{p.getUUID(), now + INVITE_TICKS});
            com.xenowarriors.bot.BotRequests.send(m, new com.xenowarriors.network.RequestPopupPacket(p.getName().getString() + " started Kamatsu Norio Style of Life!",
                    "Join in back to back - you take turns hitting the notes.", "/xenostyle join", "/xenostyle no", INVITE_TICKS, 0xFFE060E0));
            asked++;
        }
        if (asked > 0) return;
        for (com.xenowarriors.bot.PartyBotEntity b : com.xenowarriors.bot.PartyBots.bots(p))
            if (d.team.size() < MAX_TEAM - 1 && b.level() == p.level() && b.isAlive() && !b.downed() && b.distanceTo(p) <= TEAM_RANGE && hasSkill(p.server, b.character())) teamBot(p, d, b);
        if (!d.team.isEmpty()) tellTeam(p, d);
    }

    /** Everyone dancing in it (players) is told who's in and whose turn is whose - turns go round all of them. */
    static void tellTeam(ServerPlayer lead, Dance ld) {
        List<String> names = new ArrayList<>();
        names.add(lead.getName().getString());
        List<ServerPlayer> players = new ArrayList<>();
        players.add(lead);
        for (UUID u : ld.team) {
            ServerPlayer mp = lead.server.getPlayerList().getPlayer(u);
            if (mp != null) { names.add(mp.getName().getString()); players.add(mp); }
            else names.add(lead.serverLevel().getEntity(u) instanceof com.xenowarriors.bot.PartyBotEntity b ? b.character().getDisplayName().getString() : "?");
        }
        int size = names.size();
        for (ServerPlayer mp : players) {
            Dance md = DANCING.get(mp.getUUID());
            int id = com.xenowarriors.game.Rhythm.fightId(mp);
            if (md == null || md.over || id < 0) continue;
            com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.RhythmTeamPacket(id, names, md.idx, size), mp);
        }
    }

    /** You said yes: in, back to back with them, your own song - turns about with theirs. */
    static int join(ServerPlayer m) {
        Object[] inv = INVITES.remove(m.getUUID());
        com.xenowarriors.network.RequestPopupPacket.dismiss(m, "/xenostyle join");
        long now = m.level().getGameTime();
        if (inv == null || (Long) inv[1] < now) { m.displayClientMessage(Component.literal("There's no Style of Life to join right now").withStyle(ChatFormatting.RED), true); return 0; }
        ServerPlayer lp = m.server.getPlayerList().getPlayer((UUID) inv[0]);
        Dance ld = lp == null ? null : DANCING.get(lp.getUUID());
        if (ld == null || ld.over) { m.displayClientMessage(Component.literal("Too late - the dance has moved on").withStyle(ChatFormatting.RED), true); return 0; }
        if (ld.team.size() >= MAX_TEAM - 1) { m.displayClientMessage(Component.literal("It's full - " + MAX_TEAM + " are dancing already").withStyle(ChatFormatting.RED), true); return 0; }
        if (DANCING.containsKey(m.getUUID()) || com.xenowarriors.game.Rhythm.busy(m)) return 0;
        if (m.level() != lp.level() || m.distanceTo(lp) > TEAM_RANGE) {               // (gone off since the invite: no warping over to them)
            m.displayClientMessage(Component.literal("You're too far from " + lp.getName().getString() + " to join in").withStyle(ChatFormatting.RED), true);
            return 0;
        }
        Dance md = new Dance(m.getUUID());
        md.leader = lp.getUUID(); md.idx = ld.team.size() + 1; md.started = now; md.lv = ld.lv; md.song = ld.song;
        String leadChar = com.xenowarriors.character.ModCapabilities.getType(lp).getId();
        md.loops = ld.loops;
        if (!com.xenowarriors.game.Rhythm.startTeamFight(m, ld.lv, m.getRandom().nextLong(), ld.song, ld.loops, md.idx, md.idx + 1, lp.getName().getString(), leadChar, k -> note(m, md, k), r -> end(m, md, r))) return 0;
        md.dance = com.xenowarriors.anim.Poses.DANCES[m.getRandom().nextInt(com.xenowarriors.anim.Poses.DANCES.length)];
        DANCING.put(m.getUUID(), md);
        ld.team.add(m.getUUID()); ld.idx = 0;
        backToBack(lp, m, md.idx);
        com.xenowarriors.anim.Poses.play(m, md.dance, DANCE_TICKS);
        tellTeam(lp, ld);                                                         // (everyone's turns go round one more now)
        teamUps++;
        say(m, "Back to back - let's go!");
        return 1;
    }

    static int decline(ServerPlayer m) {
        INVITES.remove(m.getUUID());
        com.xenowarriors.network.RequestPopupPacket.dismiss(m, "/xenostyle join");
        return 1;
    }

    /** A bot of yours joins: back to back, its turns played as yours come round (your screen shows them). */
    static void teamBot(ServerPlayer p, Dance d, com.xenowarriors.bot.PartyBotEntity b) {
        d.team.add(b.getUUID()); d.idx = 0;
        backToBack(p, b, d.team.size());
        com.xenowarriors.anim.Poses.play(b, com.xenowarriors.anim.Poses.DANCES[b.getRandom().nextInt(com.xenowarriors.anim.Poses.DANCES.length)], DANCE_TICKS);
        botTeamUps++;
        p.displayClientMessage(Component.empty().append(b.label()).append(Component.literal(" joins your Style of Life - back to back!").withStyle(ChatFormatting.LIGHT_PURPLE)), false);
    }

    /** Round the leader, each facing out (turned this much from the leader): the first right behind, then either side, then the back corners. */
    static final float[] SLOT_TURN = {180F, 90F, 270F, 135F, 225F};

    /** How far a teammate is turned from the leader (they face out, back to back). */
    static float slotYaw(ServerPlayer lead, int slot) { return lead.getYRot() + SLOT_TURN[Math.max(0, Math.min(SLOT_TURN.length - 1, slot - 1))]; }

    /** Where teammate {@code slot} (1-5) stands: the first right behind the leader, the rest round them. */
    static Vec3 slotAt(ServerPlayer lead, int slot) {
        return lead.position().add(Vec3.directionFromRotation(0, slotYaw(lead, slot)).scale(slot <= 1 ? 0.75 : 1.0));
    }

    /** (Tests) moves refused because the spot wasn't safe (inside blocks, nothing underfoot, out of sight, another world). */
    public static int unsafeMoves;

    // (A turn only: ServerGamePacketListenerImpl.teleport takes where they ARE even with the X / Y / Z flags set - the
    //  flags only shape the packet. Passing 0, 0, 0 there put them at the world's 0, 0, 0: the "random place" Style of
    //  Life sent you to.)

    /** Somewhere this one can stand: no blocks in the way of its body, and ground under its feet. */
    static boolean safeSpot(LivingEntity e, net.minecraft.world.level.Level l, Vec3 at) {
        var box = e.getBoundingBox().move(at.subtract(e.position()));
        if (!l.noCollision(e, box)) return false;                                   // (in a wall, the floor, the ground)
        if (l.noCollision(e, new net.minecraft.world.phys.AABB(box.minX, box.minY - 1.0, box.minZ, box.maxX, box.minY, box.maxZ))) return false;   // (nothing underfoot: over a drop)
        return l.isLoaded(net.minecraft.core.BlockPos.containing(at));
    }

    static void backToBack(ServerPlayer lead, LivingEntity other, int slot) {
        Vec3 at = slotAt(lead, slot);
        float yaw = slotYaw(lead, slot);
        if (other.level() != lead.level() || !safeSpot(other, lead.level(), at)) {   // (a wall or a drop behind them: you stay where you are, just turned)
            unsafeMoves++;
            if (other.level() != lead.level()) return;
            if (other instanceof ServerPlayer op) op.connection.teleport(op.getX(), op.getY(), op.getZ(), yaw, 0F, java.util.EnumSet.of(net.minecraft.world.entity.RelativeMovement.X, net.minecraft.world.entity.RelativeMovement.Y, net.minecraft.world.entity.RelativeMovement.Z));
            else { other.setYRot(yaw); other.setYHeadRot(yaw); other.yBodyRot = yaw; }
            return;
        }
        if (other instanceof ServerPlayer op) { op.connection.teleport(at.x, at.y, at.z, yaw, 0F); settle(op); }
        else {
            other.moveTo(at.x, at.y, at.z, yaw, 0F);
            other.setYHeadRot(yaw); other.yBodyRot = yaw;
            if (other instanceof Mob mob) mob.getNavigation().stop();
        }
        ((ServerLevel) lead.level()).sendParticles(ParticleTypes.NOTE, at.x, at.y + 2, at.z, 6, 0.4, 0.3, 0.4, 0.5);
    }

    /** Teamed up: the enemy round you two to hit - the nearest on your side (in front of you), else the nearest at all. */
    static LivingEntity teamTarget(LivingEntity who, ServerPlayer owner) {
        Vec3 look = Vec3.directionFromRotation(0, who.getYRot());
        LivingEntity front = null, any = null;
        double fd = Double.MAX_VALUE, ad = Double.MAX_VALUE;
        Dance od = DANCING.get(owner.getUUID());
        double around = TEAM_AROUND * (od != null && od.ult ? 1.5 : 1);           // (the ultimate reaches further)
        for (LivingEntity e : com.xenowarriors.skill.SkillTargeting.around(owner, who.position(), around, 4, 16)) {
            if (e == owner || e == who || e instanceof com.xenowarriors.bot.PartyBotEntity pb && owner.getUUID().equals(pb.ownerId()) || !com.xenowarriors.skill.SkillTargeting.canTarget(owner, e)) continue;
            if (!(e instanceof net.minecraft.world.entity.monster.Enemy || e instanceof Mob m && (m.getTarget() == owner || m.getTarget() == who) || e instanceof Player)) continue;
            if (e instanceof Player tp && dancing(tp)) continue;
            double d = e.distanceToSqr(who);
            if (d < ad) { ad = d; any = e; }
            if (look.dot(e.position().subtract(who.position())) > 0 && d < fd) { fd = d; front = e; }
        }
        return front != null ? front : any;
    }

    /** Your partner bots' note came round (your screen played it on their turn): one of them (in turn) lands a hit on an enemy round you. */
    static void partnerBeat(ServerPlayer p, Dance d) {
        List<com.xenowarriors.bot.PartyBotEntity> bots = new ArrayList<>();
        for (UUID u : d.team) if (p.serverLevel().getEntity(u) instanceof com.xenowarriors.bot.PartyBotEntity pb && pb.isAlive() && !pb.downed()) bots.add(pb);
        if (bots.isEmpty()) return;
        com.xenowarriors.bot.PartyBotEntity b = bots.get(Math.floorMod(d.botTurn++, bots.size()));
        if (p.getRandom().nextFloat() > 0.85F) return;                              // (it misses one now and then)
        LivingEntity e = teamTarget(b, p);
        if (e == null) return;
        float dmg = NOTE_HIT * 1.25F * damageMult(p);
        partnerHits++;
        e.invulnerableTime = 0;
        e.hurt(b.damageSources().mobAttack(b), e.distanceTo(b) <= REACH + e.getBbWidth() / 2 ? dmg : dmg * KARMA_MULT);
        b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        ServerLevel l = p.serverLevel();
        if (e.distanceTo(b) > REACH + e.getBbWidth() / 2) {                         // (out of reach: a Karma Blast)
            Vec3 from = b.getEyePosition(), to = e.position().add(0, e.getBbHeight() / 2, 0);
            for (int i = 0; i <= 12; i++) { Vec3 q = from.lerp(to, i / 12.0); l.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, 0, 0, 0, 0); }
        }
        l.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(), 6, 0.3, 0.3, 0.3, 0.2);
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

    /** Enemies all round you: two or more within reach (twice as far in the ultimate). */
    static List<LivingEntity> surrounding(ServerPlayer p) {
        Dance d = DANCING.get(p.getUUID());
        return surrounding(p, d != null && d.ult ? SURROUND * ULT_AOE : SURROUND);
    }

    static List<LivingEntity> surrounding(ServerPlayer p, double reach) {
        List<LivingEntity> l = new ArrayList<>();
        for (LivingEntity e : com.xenowarriors.skill.SkillTargeting.around(p, p.position(), reach, 3, 12))
            if (e != p && com.xenowarriors.skill.SkillTargeting.canTarget(p, e) && (e instanceof net.minecraft.world.entity.monster.Enemy || e instanceof Mob m && m.getTarget() == p || e instanceof Player)) l.add(e);
        return l;
    }

    /** A note: every hit lands one on who you're locked on to - or everyone round you (a spin every fourth); a miss hurts you. A skull note hit: the attack it stands for lands. */
    static void note(ServerPlayer p, Dance d, int kind) {
        if (d.over || !p.isAlive()) return;
        if (kind == 6) { partnerBeat(p, d); return; }
        if (kind == 10 || kind == 11) { karmaNote(p, d, kind == 10); return; }
        if (kind >= 4) { skull(p, d, kind == 4); return; }
        ServerLevel l = p.serverLevel();
        d.notes++;
        if (kind == 0) {
            d.streak = 0;
            missed++;
            selfHurt = true;
            try { p.hurt(p.damageSources().magic(), MISS_HURT); } finally { selfHurt = false; }
            l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.7F, 1.2F);
            return;
        }
        d.hits++;
        d.score += kind == 3 ? 350 : kind == 2 ? 200 : 50;
        d.streak = kind >= 2 ? d.streak + 1 : 0;
        if (!d.floored && d.streak >= DanceFloor.STREAK && d.hits >= DanceFloor.ACCURACY * d.notes && !(p instanceof net.minecraftforge.common.util.FakePlayer)) {
            ServerPlayer lead = d.leader == null ? null : p.server.getPlayerList().getPlayer(d.leader);   // (a team's: round its leader)
            ServerPlayer at = lead != null && (dancing(lead)) ? lead : p;
            d.floored = DanceFloor.active(at) || DanceFloor.lay(at);
        }
        l.sendParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 2.1, p.getZ(), 1, 0.3, 0.1, 0.3, (kind / 3.0));
        float dmg = NOTE_HIT * (kind == 3 ? 1.5F : kind == 2 ? 1F : 0.5F) * damageMult(p);
        List<LivingEntity> round = surrounding(p);
        round.removeIf(e -> e instanceof Player tp && dancing(tp));               // (a dancer dodges: it's settled at the end)
        LivingEntity t = targetOf(p, d);
        if (t instanceof Player tp && dancing(tp)) t = null;
        if (d.idx >= 0) {                                                          // (back to back: the enemy round you two, on your side first - no teleporting off)
            ServerPlayer lead = d.leader == null ? null : p.server.getPlayerList().getPlayer(d.leader);
            LivingEntity e = teamTarget(p, lead != null ? lead : p);
            if (e == null) return;
            noteHits++;
            if (e.distanceTo(p) <= REACH + e.getBbWidth() / 2) hit(p, e, dmg);
            else { karmaBlasts++; com.xenowarriors.skill.sp.DojoSkills.blast(p, e, dmg * KARMA_MULT, KARMA_RGB, source(p)); }
            return;
        }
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
            if (!p.hasLineOfSight(t)) return;                                       // (out of sight: this note's hit doesn't reach them)
            karmaBlasts++;
            com.xenowarriors.skill.sp.DojoSkills.blast(p, t, dmg * KARMA_MULT, KARMA_RGB, source(p));
            return;
        }
        hit(p, t, dmg);
    }

    /** Teleported in front of them (facing them), if there's room there. */
    static boolean dashTo(ServerPlayer p, LivingEntity t) {
        // (never through walls or floors: someone in a cave under you, behind a wall, far above or below - no teleport)
        if (t.level() != p.level() || !p.hasLineOfSight(t) || Math.abs(t.getY() - p.getY()) > DASH_DY || t.distanceTo(p) > DASH_MAX) { unsafeMoves++; return false; }
        Vec3 away = p.position().subtract(t.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1e-4) away = new Vec3(0, 0, 1);
        away = away.normalize().scale(t.getBbWidth() / 2 + 1.1);
        for (double dy : new double[]{0, 1, -1}) {
            Vec3 at = t.position().add(away).add(0, dy, 0);
            if (!safeSpot(p, p.level(), at)) continue;
            if (!clearPath(p, at)) { pitDashes++; continue; }                     // (no dashing through the ground - into a cave, a hole, under a floor)
            ServerLevel l = p.serverLevel();
            l.sendParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 1, p.getZ(), 4, 0.3, 0.5, 0.3, 0.5);
            float yaw = (float) Math.toDegrees(Math.atan2(-(t.getX() - at.x), t.getZ() - at.z));
            p.connection.teleport(at.x, at.y, at.z, yaw, p.getXRot());
            settle(p);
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
        float h0 = p.getHealth();
        skullTrace = "";
        if (traceListeners) { traceListeners = false; skullTrace = "by " + whoCancels(p, src, dmg) + " | "; }
        boolean took;
        try { p.invulnerableTime = 0; took = p.hurt(src, dmg); } finally { selfHurt = false; }
        lastSkull = "took " + took + " dmg " + dmg + " " + src.getMsgId() + " hp " + h0 + "->" + p.getHealth() + " abs " + p.getAbsorptionAmount() + " invTo " + p.isInvulnerableTo(src)
                + " creative " + p.getAbilities().invulnerable + " dead " + p.isDeadOrDying() + " trace [" + skullTrace + "]";
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.9F, 0.8F);
        p.displayClientMessage(Component.literal("You hit the skull note - the attack lands!").withStyle(ChatFormatting.RED), true);
    }

    static float damageMult(ServerPlayer p) { return com.xenowarriors.skill.SkillLevels.damageMult(com.xenowarriors.skill.SkillLevels.tier(p, ID)); }

    /** A note's hit: its own damage (not a punch - DragonMineZ's melee rules only let its own punches through), scaled with your strike damage. */
    static net.minecraft.world.damagesource.DamageSource source(ServerPlayer p) {
        return com.xenowarriors.damage.ModDamageTypes.source(p.level(), com.xenowarriors.damage.ModDamageTypes.STYLE_OF_LIFE, p, p);
    }

    /** (Tests) how the last note's hit went. */
    public static String lastHit = "-";

    static void hit(ServerPlayer p, LivingEntity t, float dmg) {
        t.invulnerableTime = 0;
        float h0 = t.getHealth();
        var src = source(p);
        boolean ok = t.hurt(src, dmg);
        lastHit = "hurt " + ok + " dmg " + String.format("%.1f", dmg) + " hp " + String.format("%.1f", h0) + "->" + String.format("%.1f", t.getHealth())
                + " stag " + com.xenowarriors.combat.Stagger.staggered(p) + " stun " + com.xenowarriors.bot.ReviveAftermath.stunned(p)
                + " invT " + com.xenowarriors.bot.ReviveAftermath.invulnerable(t) + " frozen " + com.xenowarriors.combat.Frozen.is(p)
                + " ally " + com.xenowarriors.combat.Allies.isAlly(p, t) + " call " + com.xenowarriors.item.PhoneItem.onCall(p) + " invTo " + t.isInvulnerableTo(src);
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
        if (!r.quit() && p.isAlive() && (d.ult ? nextSong(p, d, r) : rejoinNext(p, d))) return;   // (the ultimate: on to the next song)
        d.over = true;
        DANCING.remove(p.getUUID());
        com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.CHEER, 1);   // (the dance stops)
        for (UUID u : d.team) if (p.serverLevel().getEntity(u) instanceof com.xenowarriors.bot.PartyBotEntity b) com.xenowarriors.anim.Poses.play(b, com.xenowarriors.anim.Poses.CHEER, 12);   // (its partner bots cheer)
        leftTeam(p, d);
        if (!p.isAlive() || r.quit() && d.notes == 0) return;
        int score = Math.max(r.score(), d.score);
        float acc = d.ult && r.quit() ? (d.notes == 0 ? 0F : d.hits / (float) d.notes) : r.accuracy() / 1000F;   // (the ultimate stopped: how it went all through)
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
        List<LivingEntity> round = surrounding(p, d.ult ? SURROUND * ULT_AOE : SURROUND);
        float big = d.ult ? ULT_FINISHER : 1F;
        if (round.size() >= 2) { spin(p, round, FINISHER * big * pow * damageMult(p)); finishers++; return; }
        if (t != null) finisher(p, t, score, pow * big);
    }

    // ---------------------------------------------------------------- the ultimate: Endless Style of Life

    /** Twice the reach round you; its last finisher this much harder; Karma drained a second, a Karma note's refund. */
    public static final double ULT_AOE = 2.0;
    public static final float ULT_FINISHER = 2.5F, ULT_DRAIN = 2.5F, KARMA_NOTE = 9F;
    /** (Tests) ultimates started, songs changed to, Karma notes sent / hit, ended for want of Karma. */
    public static int ultStarts, songChanges, karmaNotesSent, karmaNotesHit, karmaOuts;

    /** How often a Karma note comes up (ticks): every 7 seconds, a quarter second sooner for each tier of the skill - down to 2.5 seconds. */
    static int karmaGap(ServerPlayer p) {
        return Math.max(50, 140 - com.xenowarriors.skill.SkillLevels.tier(p, Ultimate.ID) * 5);
    }

    /** A song's done in the ultimate: its finisher on them, then (Karma left, someone to fight) straight into another song. */
    static boolean nextSong(ServerPlayer p, Dance d, com.xenowarriors.game.Rhythm.Result r) {
        float pow = (float) Math.pow(Math.max(0F, r.accuracy() / 1000F), 1.2);
        if (pow > 0.05F) {                                                      // (each song's end: a spin round them, or a finisher on who it's on)
            List<LivingEntity> round = surrounding(p, SURROUND * ULT_AOE);
            if (round.size() >= 2) spin(p, round, FINISHER * pow * damageMult(p));
            else { LivingEntity on = targetOf(p, d); if (on != null) finisher(p, on, r.score(), pow); }
        }
        if (com.xenowarriors.karma.Karma.get(p) < ULT_DRAIN || !foesNear(p, d)) return false;   // (out of Karma / nobody left: it ends)
        String next = SONGS.isEmpty() ? null : SONGS.get(p.getRandom().nextInt(SONGS.size()));
        for (int i = 0; i < 4 && next != null && next.equals(d.song) && SONGS.size() > 1; i++) next = SONGS.get(p.getRandom().nextInt(SONGS.size()));
        d.song = next; d.songs++;
        LivingEntity t = targetOf(p, d);
        if (t != null) d.lv = level(t);
        if (!com.xenowarriors.game.Rhythm.startFight(p, d.lv, p.getRandom().nextLong(), next, 1, k -> note(p, d, k), r2 -> end(p, d, r2))) return false;
        songChanges++;
        d.skulls.clear();
        d.dance = com.xenowarriors.anim.Poses.DANCES[p.getRandom().nextInt(com.xenowarriors.anim.Poses.DANCES.length)];
        com.xenowarriors.anim.Poses.play(p, d.dance, DANCE_TICKS);
        p.displayClientMessage(Component.literal("Next song: " + songName(next) + "!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), true);
        invite(p, d);                                                           // (anyone near who knows Style of Life can join this one too)
        if (!d.team.isEmpty()) tellTeam(p, d);
        return true;
    }

    /** One who joined an ultimate: their song's done, the leader's still going - in again to the leader's song. */
    static boolean rejoinNext(ServerPlayer m, Dance md) {
        if (md.leader == null) return false;
        ServerPlayer lp = m.server.getPlayerList().getPlayer(md.leader);
        Dance ld = lp == null ? null : DANCING.get(lp.getUUID());
        if (ld == null || !ld.ult || ld.over || m.level() != lp.level() || m.distanceTo(lp) > TEAM_RANGE * 2) return false;
        String leadChar = com.xenowarriors.character.ModCapabilities.getType(lp).getId();
        md.song = ld.song; md.lv = ld.lv;
        return com.xenowarriors.game.Rhythm.startTeamFight(m, ld.lv, m.getRandom().nextLong(), ld.song, 1, md.idx, ld.team.size() + 1, lp.getName().getString(), leadChar,
                k -> note(m, md, k), r2 -> end(m, md, r2));
    }

    /** A Karma note: hit, and it gives Karma back - the longer you keep hitting them, the longer it lasts. */
    static void karmaNote(ServerPlayer p, Dance d, boolean hit) {
        if (!hit) return;
        karmaNotesHit++;
        com.xenowarriors.karma.Karma.add(p, KARMA_NOTE);
        p.serverLevel().sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1F, 0.85F, 0.25F), 1.4F), p.getX(), p.getY() + 1.2, p.getZ(), 12, 0.4, 0.6, 0.4, 0.02);
        p.level().playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    /** Every second of the ultimate: Karma drains (no regen meanwhile), and now and then a Karma note comes up. False: it's out of Karma. */
    static boolean ultTick(ServerPlayer p, Dance d, long now) {
        if (now % 20 == 0) {
            com.xenowarriors.karma.Karma.lockRegen(p, 30);
            if (!com.xenowarriors.karma.Karma.trySpend(p, ULT_DRAIN)) return false;
        }
        if (d.nextKarma >= 0 && now >= d.nextKarma) {
            d.nextKarma = now + karmaGap(p);
            int id = com.xenowarriors.game.Rhythm.fightId(p);
            if (id >= 0) { karmaNotesSent++; com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.RhythmSkullPacket(id, 1), p); }
        }
        return true;
    }

    /** (Tests) a Karma note now, as the timer would. */
    public static boolean karmaNoteForTest(ServerPlayer p) {
        Dance d = DANCING.get(p.getUUID());
        if (d == null || !d.ult) return false;
        d.nextKarma = p.level().getGameTime();
        return true;
    }

    /** (Tests) whether this one's dance is the ultimate, and how many songs it's had. */
    public static String ultForTest(ServerPlayer p) { Dance d = DANCING.get(p.getUUID()); return d == null ? "not dancing" : "ult " + d.ult + " songs " + d.songs + " song " + d.song; }

    /**
     * Endless Style of Life (an ultimate): Kamatsu Norio's Style of Life that doesn't stop - when a song's done another
     * starts, till your Karma runs out, you stop it (Esc) or there's no one left to fight. Twice the reach round you.
     * Karma drains all the while; gold Karma notes come up now and then - hit them for Karma back (more often the
     * higher the skill's level). Anyone near who knows the plain Style of Life can join in back to back, as with that.
     * A character you made learns it at max bond with Mikiko, Stevie and Garry; the Freedom Fighters at Lv 500.
     */
    public static class Ultimate implements Skill {
        public static final String ID = "kamatsu_norio_ult";
        public static final int FF_LEVEL = 500;
        @Override public String getId() { return ID; }
        @Override public Component getName() { return Component.literal("Endless Style of Life"); }
        @Override public int getCooldownTicks() { return 120 * 20; }
        @Override public int getKarmaCost() { return 40; }
        @Override public boolean use(ServerPlayer p) { return start(p, true); }
    }

    /** One who joined stops (quit, or their song's done) while the leader's still dancing: out of the turns - the rest move up one. */
    static void leftTeam(ServerPlayer p, Dance d) {
        if (d.leader == null) return;
        ServerPlayer lead = p.server.getPlayerList().getPlayer(d.leader);
        Dance ld = lead == null ? null : DANCING.get(lead.getUUID());
        if (ld == null || ld.over || !ld.team.remove(p.getUUID())) return;
        for (int i = 0; i < ld.team.size(); i++) {
            Dance md = DANCING.get(ld.team.get(i));
            if (md != null) md.idx = i + 1;
        }
        if (ld.team.isEmpty()) ld.idx = -1;
        tellTeam(lead, ld);
    }

    static void finisher(ServerPlayer p, LivingEntity t, int score, float pow) {
        finishers++;
        if (t.distanceTo(p) > REACH + t.getBbWidth() / 2) dashTo(p, t);           // (in close for it)
        hit(p, t, FINISHER * pow * damageMult(p));
        com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_THRUST, 8);
        p.level().playSound(null, t.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1F, 0.9F);
    }

    // ---------------------------------------------------------------- dancing: no damage, no knockback; a player you face can't get away

    /** (Tests) find which listener cancels a skull note's blow (runs them one by one, once, before the real hit). */
    public static boolean traceListeners;
    private static String whoCancels(ServerPlayer p, net.minecraft.world.damagesource.DamageSource src, float dmg) {
        try {
            java.lang.reflect.Field f = net.minecraftforge.eventbus.EventBus.class.getDeclaredField("busID");
            f.setAccessible(true);
            int bus = f.getInt(net.minecraftforge.common.MinecraftForge.EVENT_BUS);
            LivingAttackEvent ev = new LivingAttackEvent(p, src, dmg);
            for (net.minecraftforge.eventbus.api.IEventListener li : ev.getListenerList().getListeners(bus)) {
                if (li instanceof net.minecraftforge.eventbus.api.EventPriority) continue;
                li.invoke(ev);
                if (ev.isCanceled()) return String.valueOf(li);
            }
            return "nobody";
        } catch (Throwable t) {
            return "? " + t;
        }
    }

    /** (Tests) where a skull note's own blow got stopped: the priorities it went through, and canceled or not at each. */
    public static String skullTrace = "";
    private static void trace(LivingAttackEvent e, String at) { if (selfHurt && e.getEntity() instanceof ServerPlayer) skullTrace += at + (e.isCanceled() ? "x " : " "); }
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true) public static void t1(LivingAttackEvent e) { trace(e, "H+"); }
    @SubscribeEvent(priority = EventPriority.NORMAL, receiveCanceled = true) public static void t3(LivingAttackEvent e) { trace(e, "N"); }
    @SubscribeEvent(priority = EventPriority.LOW, receiveCanceled = true) public static void t4(LivingAttackEvent e) { trace(e, "L"); }
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true) public static void t5(LivingAttackEvent e) { trace(e, "L-"); }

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

    /** How many times the song goes round: once, and once more every 3 tiers of the skill (up to 4) - the better at it, the longer it lasts. */
    public static int loopsFor(ServerPlayer p) {
        return Math.max(1, Math.min(4, 1 + com.xenowarriors.skill.SkillLevels.tier(p, ID) / 3));
    }

    /** No one to fight within this far for {@link #ALONE_SECONDS}: the dance stops by itself. */
    public static final double FOES_NEAR = 24;
    public static final int ALONE_SECONDS = 4;
    /** (Tests) dances stopped for want of anyone to fight; laps round the floor; enemies gathered in. */
    public static int aloneStops, laps, gathered;
    /** A lap round the floor every so often (ticks), lasting this long. */
    static final int LAP_EVERY = 20 * 9, LAP_TICKS = 20 * 4;

    /** Anyone to fight round here: an enemy, or who it's on. */
    static boolean foesNear(ServerPlayer p, Dance d) {
        LivingEntity t = targetOf(p, d);
        if (t != null && t.isAlive() && t.distanceTo(p) <= FOES_NEAR                    // (who it's on - if they're someone to fight: an enemy, a player, or anything after you)
                && (t instanceof net.minecraft.world.entity.monster.Enemy || t instanceof Player || t instanceof net.minecraft.world.entity.Mob m && m.getTarget() == p)) return true;
        return !p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(FOES_NEAR, 8, FOES_NEAR),
                x -> x.isAlive() && x != p && x instanceof net.minecraft.world.entity.monster.Enemy && com.xenowarriors.skill.SkillTargeting.canTarget(p, x)).isEmpty();
    }

    /** Going round the floor's edge right now (DanceFloor gathers the enemies in meanwhile). */
    public static boolean circling(ServerPlayer p) {
        Dance d = DANCING.get(p.getUUID());
        return d != null && d.lapUntil > p.level().getGameTime();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        Dance d = DANCING.get(p.getUUID());
        if (d == null) return;
        if (!p.isAlive()) { DANCING.remove(p.getUUID()); return; }
        if (!(p instanceof net.minecraftforge.common.util.FakePlayer)) {
            Vec3 here = p.position();
            boolean moved = d.lastAt != null && (p.level().dimension() != d.lastDim || here.distanceToSqr(d.lastAt) > JUMP * JUMP);
            d.lastAt = here; d.lastDim = p.level().dimension();
            if (moved) {                                                          // (taken somewhere else - the mission's next place, a teleport: its floor and foes are back there)
                movedStops++;
                p.displayClientMessage(Component.literal("Moved away from the dance - the Style of Life ends").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                com.xenowarriors.game.Rhythm.cancel(p);
                if (DANCING.get(p.getUUID()) == d) end(p, d, new com.xenowarriors.game.Rhythm.Result(false, 0, 0, true));
                return;
            }
        }
        long now0 = p.level().getGameTime();
        if (d.ult && !d.over && !ultTick(p, d, now0)) {                           // (out of Karma: the ultimate's done)
            karmaOuts++;
            p.displayClientMessage(Component.literal("Out of Karma - the Endless Style of Life ends").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            com.xenowarriors.game.Rhythm.cancel(p);
            return;
        }
        if (now0 % 20 == 0 && now0 - d.started > 60 && !(p instanceof net.minecraftforge.common.util.FakePlayer)) {   // (nobody left about to fight: it stops)
            d.noFoes = foesNear(p, d) ? 0 : d.noFoes + 1;
            if (d.noFoes >= ALONE_SECONDS) {
                aloneStops++;
                p.displayClientMessage(Component.literal("No one left to dance on - the Style of Life ends").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                com.xenowarriors.game.Rhythm.cancel(p);
                return;
            }
        }
        LivingEntity t = targetOf(p, d);
        if (!(p instanceof net.minecraftforge.common.util.FakePlayer)) walk(p, d, t);
        for (int i = 0; i < d.team.size(); i++) {                                 // (partner bots stay back to back with you, each in its place - one down keeps its place)
            if (!(p.serverLevel().getEntity(d.team.get(i)) instanceof com.xenowarriors.bot.PartyBotEntity b) || !b.isAlive() || b.downed()) continue;
            b.getNavigation().stop();
            Vec3 at = slotAt(p, i + 1);
            float yaw = slotYaw(p, i + 1);
            if (b.position().distanceToSqr(at) > 0.2 && b.level() == p.level() && safeSpot(b, p.level(), at)) b.moveTo(at.x, at.y, at.z, yaw, 0F);
            b.setYRot(yaw); b.yBodyRot = yaw; b.setYHeadRot(yaw);
            b.setDeltaMovement(0, Math.min(0, b.getDeltaMovement().y), 0);
        }
        if (t instanceof ServerPlayer tp && tp != p) {                            // (held in: no flying off, no running away)
            if (tp.getAbilities().flying && !tp.isCreative()) { tp.getAbilities().flying = false; tp.onUpdateAbilities(); }
            double dist = tp.distanceTo(p);
            if (dist > HOLD) {
                Vec3 to = p.position().add(tp.position().subtract(p.position()).normalize().scale(HOLD - 0.5));
                to = new Vec3(to.x, Math.max(to.y, p.getY()), to.z);
                if (tp.level() != p.level() || !safeSpot(tp, p.level(), to)) to = p.position();   // (no spot there to stand: next to the dancer)
                tp.connection.teleport(to.x, to.y, to.z, tp.getYRot(), tp.getXRot());
                settle(tp);
                tp.displayClientMessage(Component.literal(p.getName().getString() + "'s Style of Life holds you in - it's not over yet!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        }
    }

    /** Dancing over to who you're locked on to (a dance-walk), when they're not close; the dance again when you get there. */
    static void walk(ServerPlayer p, Dance d, LivingEntity t) {
        long now = p.level().getGameTime();
        Vec3 fc = d.idx < 0 ? DanceFloor.centre(p) : null;
        if (fc != null && (Math.hypot(fc.x - p.getX(), fc.z - p.getZ()) > LAP_FROM || Math.abs(fc.y - p.getY()) > 4)) fc = null;   // (nowhere near its floor: no lap back to it)
        if (fc != null) {                                                         // (on their floor: now and then a lap round its edge, gathering everyone in)
            if (d.nextLap < 0) d.nextLap = now + LAP_EVERY / 2;
            if (d.lapUntil < now && now >= d.nextLap) {
                d.lapUntil = now + LAP_TICKS; d.nextLap = now + LAP_EVERY;
                d.lapAngle = Math.atan2(p.getZ() - fc.z, p.getX() - fc.x);
                laps++;
                com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.DANCE_WALK, LAP_TICKS);
                p.displayClientMessage(Component.literal("Round the floor - gathering them in!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            if (d.lapUntil >= now) {
                if (d.lapUntil == now) { d.repose = now; }                        // (the lap's done: back to the dance)
                double r = Math.max(2.5, DanceFloor.RADIUS - 1.5);
                d.lapAngle += (2 * Math.PI) / LAP_TICKS;                          // (once round in a lap)
                Vec3 to = new Vec3(fc.x + Math.cos(d.lapAngle) * r, p.getY(), fc.z + Math.sin(d.lapAngle) * r);
                Vec3 dir = to.subtract(p.position()).multiply(1, 0, 1);
                double len = dir.length();
                if (len > 1e-3 && !groundAhead(p, p.position().add(dir.scale(Math.min(len, 1.5) / len)))) { edgeStops++; p.setDeltaMovement(0, p.getDeltaMovement().y, 0); p.hurtMarked = true; len = 0; }   // (an edge: no stepping off it)
                if (len > 1e-3) {
                    dir = dir.scale(Math.min(len, 0.5) / len);
                    double vy = p.horizontalCollision && p.onGround() ? 0.42 : p.getDeltaMovement().y;
                    p.setDeltaMovement(dir.x, vy, dir.z);
                    p.hurtMarked = true;
                    float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
                    if (Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw - p.getYRot())) > 8F)
                        p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, p.getXRot(), java.util.EnumSet.of(net.minecraft.world.entity.RelativeMovement.X, net.minecraft.world.entity.RelativeMovement.Y, net.minecraft.world.entity.RelativeMovement.Z));
                }
                if (d.lapUntil > now) { d.walking = true; return; }
            }
        }
        boolean go = d.idx < 0 && t != null && t.isAlive() && t.level() == p.level() && !(t instanceof Player tp && dancing(tp)) && t.distanceTo(p) > WALK_FROM + t.getBbWidth() / 2
                && t.distanceTo(p) <= WALK_MAX && Math.abs(t.getY() - p.getY()) <= WALK_DY && surrounding(p).size() < 2;   // (too far off, or well above or below: it doesn't wander off after them)
        if (go) {
            Vec3 ahead = t.position().subtract(p.position()).multiply(1, 0, 1);
            if (ahead.lengthSqr() > 1e-4 && !groundAhead(p, p.position().add(ahead.normalize().scale(1.5)))) { go = false; edgeStops++; }   // (an edge between you: no dancing off it)
        }
        if (go) {
            Vec3 dir = t.position().subtract(p.position()).multiply(1, 0, 1);
            if (dir.lengthSqr() > 1e-4) {
                dir = dir.normalize().scale(WALK_SPEED);
                double vy = p.horizontalCollision && p.onGround() ? 0.42 : p.getDeltaMovement().y;   // (a block in the way: hop up it)
                p.setDeltaMovement(dir.x, vy, dir.z);
                p.hurtMarked = true;
                float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
                if (Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw - p.getYRot())) > 8F)   // (turned to face them: a turn only - where you are and how you're moving stay)
                    p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, p.getXRot(), java.util.EnumSet.of(net.minecraft.world.entity.RelativeMovement.X, net.minecraft.world.entity.RelativeMovement.Y, net.minecraft.world.entity.RelativeMovement.Z));
                walkTicks++;
            }
        }
        if (go != d.walking || (d.repose > 0 && now >= d.repose)) {
            d.walking = go; d.repose = 0;
            com.xenowarriors.anim.Poses.play(p, go ? com.xenowarriors.anim.Poses.DANCE_WALK : d.dance, DANCE_TICKS);
        }
    }

    /** (Tests) a note's teleport in to this one: true if it went. */
    public static boolean dashForTest(ServerPlayer p, LivingEntity t) { return dashTo(p, t); }

    /** (Tests) who the dance is on, and who's round you. */
    public static String targetsForTest(ServerPlayer p) {
        Dance d = DANCING.get(p.getUUID());
        if (d == null) return "not dancing";
        LivingEntity t = targetOf(p, d);
        return "target " + d.target + " -> " + (t == null ? "none" : t.getType().toShortString() + " at " + String.format("%.1f", t.distanceTo(p))) + ", round " + surrounding(p).size() + ", over " + d.over + ", notes " + d.notes + " | last hit: " + lastHit;
    }

    @SubscribeEvent
    public static void onCommands(net.minecraftforge.event.RegisterCommandsEvent e) {
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("xenostyle")
                .then(net.minecraft.commands.Commands.literal("join").executes(c -> join(c.getSource().getPlayerOrException())))
                .then(net.minecraft.commands.Commands.literal("no").executes(c -> decline(c.getSource().getPlayerOrException()))));
    }

    /** (Tests) teamed up: partner, partner bot, my turns. */
    public static String teamForTest(ServerPlayer p) { Dance d = DANCING.get(p.getUUID()); return d == null ? "not dancing" : "team " + (d.team.size() + 1) + " idx " + d.idx; }

    /** (Tests) how many joined this one's dance. */
    public static int teamSizeForTest(ServerPlayer p) { Dance d = DANCING.get(p.getUUID()); return d == null ? -1 : d.team.size(); }

    public static void serverReset() { DANCING.clear(); WAITING.clear(); INVITES.clear(); }
}
