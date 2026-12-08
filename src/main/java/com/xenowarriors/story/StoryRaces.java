package com.xenowarriors.story;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.stats.Stat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Races and timed runs on a parkour course (ParkourCourse).
 * <ul>
 *   <li>Races (Mikiko's storyline, from the hub: talk to Zane, Kaeru, Fox Girl or Mikiko - slowest to fastest): on a farm
 *       course in the side missions' map. A 3-2-1 countdown, then they run the course at their own speed (faster on a
 *       harder difficulty). Beat them to the finish arch: the first win against each of them on each difficulty gives
 *       Speed levels (Zane 1, Kaeru 2, Fox Girl 3, Mikiko 4); a rematch win, a big chunk of Speed XP. Bond grows too.</li>
 *   <li>Timed runs (story missions' "run" steps): get from the start line to the finish arch before the time runs out
 *       - less time on a harder difficulty. Everyone has to make it; out of time, the mission's failed (try again).</li>
 * </ul>
 * Fall into a pit and you're back at the last checkpoint.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StoryRaces {
    private StoryRaces() {}

    /** Mikiko's storyline's racers, slowest to fastest, and their running speed (blocks a second; you sprint at ~5.6). */
    public static final List<String> RACERS = List.of("zane", "kaeru", "fox_girl", "mikiko");
    public static final double[] SPEED = {4.3, 5.0, 5.7, 6.4};
    /** Everyone who races, and how fast they run (blocks a second). */
    public static final Map<String, Double> RACER_SPEED = Map.ofEntries(
            Map.entry("zane", 4.3), Map.entry("kaeru", 5.0), Map.entry("fox_girl", 5.7), Map.entry("mikiko", 6.4),
            Map.entry("yuri", 4.2), Map.entry("sam", 4.4), Map.entry("technica", 4.6), Map.entry("max", 4.7), Map.entry("persephone", 4.8),
            Map.entry("zack", 5.0), Map.entry("ranrea", 5.2), Map.entry("kyle", 5.3), Map.entry("kyrie", 5.4), Map.entry("kaitlyn", 5.4),
            Map.entry("keita", 5.5), Map.entry("athrea", 5.5), Map.entry("lexy", 5.6), Map.entry("logan", 5.8), Map.entry("aioni", 5.9),
            Map.entry("garry", 5.1), Map.entry("stevie", 5.2), Map.entry("kill", 6.1), Map.entry("rhalix", 6.2), Map.entry("senju", 6.5), Map.entry("ultima", 6.6));
    /** Each storyline's racers (from its hub) and its course's look. */
    public static final Map<String, List<String>> PATH_RACERS = Map.ofEntries(
            Map.entry("mikiko", RACERS), Map.entry("rhalix", List.of("sam", "max", "kyrie", "lexy", "rhalix")),
            Map.entry("sr", List.of("persephone", "keita", "logan", "kill", "senju")), Map.entry("gov", List.of("yuri", "technica", "max", "kyle")),
            Map.entry("past", List.of("yuri", "technica", "kyle")), Map.entry("s2_blade", List.of("fox_girl", "kaeru", "mikiko")),
            Map.entry("s2_demons", List.of("zack", "kaitlyn", "aioni")), Map.entry("s2_fall", List.of("zane", "yuri", "rhalix", "mikiko")),
            Map.entry("s2_xeno", List.of("yuri", "rhalix", "mikiko")), Map.entry("s2_royals", List.of("ranrea", "athrea", "kyrie")),
            Map.entry("s2_sp", List.of("sam", "max", "kyle")), Map.entry("s2_finale", List.of("yuri", "rhalix", "mikiko", "ultima")),
            Map.entry("s2_spr", List.of("sam", "max", "technica", "kyrie", "rhalix")), Map.entry("s2_ffr", List.of("yuri", "garry", "stevie", "kaeru", "mikiko", "ultima")));
    public static final Map<String, String> PATH_THEME = Map.ofEntries(
            Map.entry("mikiko", "farm"), Map.entry("rhalix", "rooftops"), Map.entry("sr", "sky"), Map.entry("gov", "facility"), Map.entry("past", "forest"),
            Map.entry("s2_blade", "farm"), Map.entry("s2_demons", "nether"), Map.entry("s2_fall", "facility"), Map.entry("s2_xeno", "facility"),
            Map.entry("s2_royals", "palace"), Map.entry("s2_sp", "rooftops"), Map.entry("s2_finale", "sky"), Map.entry("s2_spr", "sky"), Map.entry("s2_ffr", "farm"));

    public static double speedOf(String ch) { return RACER_SPEED.getOrDefault(ch, 5.0); }
    /** Speed levels the first win against them gives: the faster they are, the more (1 to 5). */
    public static int levelsFor(String ch) { return Math.max(1, Math.min(5, (int) Math.round((speedOf(ch) - 3.6) / 0.7))); }
    /** The course is longer against a faster racer: 100 blocks, 160, then 220 for the fastest. */
    public static int lengthFor(String ch) { double v = speedOf(ch); return v < 5.0 ? 100 : v < 5.85 ? 160 : 220; }
    /** How much faster racers run (and how much less time a timed run gives) on each difficulty: Story, Normal, Hard, Very Hard, Xeno. */
    // (stronger since 0.316: was +7/+15/+25/+40% and 0.9/0.8/0.72/0.62 of the time - the user wanted harder difficulties faster)
    public static final double[] DIFF_SPEED = {1.0, 1.1, 1.25, 1.45, 1.7};
    public static final double[] DIFF_TIME = {1.0, 0.88, 0.76, 0.66, 0.58};
    public static final int COUNTDOWN = 60, RACE_LIMIT = 20 * 120, END_WAIT = 60;

    // ------------------------------------------------------------------ race levels

    /**
     * Each racer has 10 levels, faster each time (level 1 at 80% of their speed, up 5% a level to 125% at 10). You race the
     * next one you haven't beaten; a beaten level can't be raced again - except the last: level 10 can be raced again,
     * but only every 10 minutes (so Speed can't be farmed). Beating a new level: half a Speed level's XP; beating level 10
     * the first time: Speed levels by how fast they are (1-5); again: half a level's XP.
     */
    public static final int LEVELS = 10, TOP_COOLDOWN = 10 * 60 * 20;
    public static double levelMult(int lv) { return 0.80 + 0.05 * (Math.max(1, Math.min(LEVELS, lv)) - 1); }
    private static final String BEATEN = "xw_race_lv", TOP_READY = "xw_race_top";

    /** The highest level of this racer you've beaten (0-10). */
    public static int beaten(net.minecraft.world.entity.player.Player p, String ch) {
        return p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getCompound(BEATEN).getInt(ch);
    }
    static void setBeaten(net.minecraft.world.entity.player.Player p, String ch, int lv) {
        var pers = p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        var t = pers.getCompound(BEATEN); t.putInt(ch, Math.max(0, Math.min(LEVELS, lv))); pers.put(BEATEN, t);
        p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, pers);
    }
    /** The level you'd race them at next. */
    public static int nextLevel(net.minecraft.world.entity.player.Player p, String ch) { return Math.min(LEVELS, beaten(p, ch) + 1); }
    /** Ticks until level 10 can be raced again (0: now). */
    public static long topWait(ServerPlayer p, String ch) {
        if (beaten(p, ch) < LEVELS) return 0;
        long at = p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getCompound(TOP_READY).getLong(ch);
        return Math.max(0, at - p.server.overworld().getGameTime());
    }
    static void topCooldown(ServerPlayer p, String ch) {
        var pers = p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        var t = pers.getCompound(TOP_READY); t.putLong(ch, p.server.overworld().getGameTime() + TOP_COOLDOWN); pers.put(TOP_READY, t);
        p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, pers);
    }
    /** (Tests) */
    public static void setBeatenForTest(ServerPlayer p, String ch, int lv) { setBeaten(p, ch, lv); topCooldownClear(p, ch); }
    static void topCooldownClear(ServerPlayer p, String ch) {
        var pers = p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        var t = pers.getCompound(TOP_READY); t.remove(ch); pers.put(TOP_READY, t);
        p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, pers);
    }

    /** Who flies now and then mid-race for a burst of speed (Rhalix). */
    public static final java.util.Set<String> FLIERS = java.util.Set.of("rhalix");
    /** A flight: every this many ticks, this long, this much faster, this high. */
    public static final int FLY_EVERY = 160, FLY_FOR = 50;
    public static final double FLY_BOOST = 1.6, FLY_HEIGHT = 2.4;
    /** (Tests) flights taken by racers. */
    public static int racerFlights;

    static final class Session {
        final UUID host; final List<UUID> players = new ArrayList<>(); final ParkourCourse.Course course; final ServerLevel level;
        final String racer; final int tier, diff; final long limitTicks;
        final Set<UUID> finished = new LinkedHashSet<>();
        PartyBotEntity bot; int lineAt; double racerPos;
        long start, endAt = -1; boolean racerDone, won, timed, over;
        int slot = -1;
        /** A hub race: the storyline it's from (its course look) - so the racer can offer the next level after. */
        String path;
        /** A story mission's race (a "race" step): no levels, no rematch, nobody sent anywhere after - the mission goes on. */
        boolean story;
        /** Your bot teammates racing too: a stand-in for each, running its own lane at its Speed. */
        final List<Mate> mates = new ArrayList<>();
        /** The first of the team over the line when it was a bot (its owner, its character key), else null. */
        Mate firstMate;
        int lanes() { return players.size() + mates.size() + (racer != null ? 1 : 0); }
        java.util.function.BiConsumer<Session, Boolean> onEnd;
        Session(UUID host, ParkourCourse.Course c, ServerLevel l, String racer, int tier, int diff, long limit) {
            this.host = host; this.course = c; this.level = l; this.racer = racer; this.tier = tier; this.diff = diff; this.limitTicks = limit;
        }
    }

    /** A bot teammate in the race. */
    static final class Mate {
        final UUID owner; final String key; final PartyBotEntity body; final double speed; double pos; boolean done;
        Mate(UUID owner, String key, PartyBotEntity body, double speed) { this.owner = owner; this.key = key; this.body = body; this.speed = speed; }
    }

    /** A bot's running speed (blocks a second) from its Speed level - about 4 to 6.8. */
    public static double mateSpeed(int speedLevel) { return 3.6 + Math.min(3.2, 0.55 * Math.log(1 + Math.max(0, speedLevel) / 10.0)); }

    /** (Tests) races your bots ran with you; races a teammate won for the team. */
    public static int mateRaces, teamWins;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, UUID> OF = new HashMap<>();
    /** (Tests) */
    public static int racesWon, racesLost, runsDone, runsFailed, falls;
    public static double testRacerSpeed = Double.NaN;

    public static boolean busy(ServerPlayer p) { return OF.containsKey(p.getUUID()); }
    private static Session of(ServerPlayer p) { UUID h = OF.get(p.getUUID()); return h == null ? null : SESSIONS.get(h); }

    public static boolean racer(String ch) { return RACER_SPEED.containsKey(ch); }
    /** Races this storyline's hub can offer against this character. */
    public static boolean racesIn(String path, String ch) { List<String> l = path == null ? null : PATH_RACERS.get(path); return l != null && l.contains(ch); }

    // ------------------------------------------------------------------ races

    /** Race this character (from the hub): the party goes to a course in the side missions' map. */
    public static void race(ServerPlayer host, String ch, List<ServerPlayer> party) { race(host, ch, party, "mikiko"); }

    /** Race this character from that storyline's hub: its own course look, and longer against faster racers. */
    public static void race(ServerPlayer host, String ch, List<ServerPlayer> party, String path) {
        ServerLevel l = SideArenas.level(host.server);
        if (!racer(ch) || l == null) return;
        int tier = nextLevel(host, ch);                                            // (the race's level: the next one not beaten yet)
        int slot = SideArenas.take();
        int len = lengthFor(ch);
        String theme = ch.equals("yuri") ? "vr" : PATH_THEME.getOrDefault(path, "farm");   // (Yuri's races: her VR room - she controls the floor)
        ParkourCourse.Course c = ParkourCourse.build(l, SideArenas.center(slot).offset(0, 0, -60), theme, slot * 131L + 7 + host.getRandom().nextInt(1000), len);
        int diff = Story.difficulty(host);
        Session s = new Session(host.getUUID(), c, l, ch, tier, diff, RACE_LIMIT * (long) len / 100);
        s.slot = slot;
        s.path = path;
        s.onEnd = (ss, won) -> raceOver(ss);
        for (ServerPlayer m : party) { s.players.add(m.getUUID()); OF.put(m.getUUID(), s.host); }
        // your bot teammates race too (a stand-in each, in its own lane)
        for (ServerPlayer m : party)
            for (PartyBotEntity real : com.xenowarriors.bot.PartyBots.bots(m)) {
                if (real.downed() || real.character().getId().equals(ch) || s.mates.size() >= 6) continue;
                PartyBotEntity sb = com.xenowarriors.bot.BotEntities.BOT.get().create(l);
                if (sb == null) continue;
                sb.setCharacter(real.character());
                sb.setNoAi(true); sb.setInvulnerable(true);
                sb.addTag(StoryRun.NPC_TAG); sb.addTag("xw_racer");
                sb.setCustomName(real.label());
                double sp = mateSpeed(com.xenowarriors.bot.PartyBots.statLevel(real, Stat.SPEED)) * (0.95 + host.getRandom().nextDouble() * 0.1);
                s.mates.add(new Mate(m.getUUID(), real.charKey(), sb, sp));
            }
        int lanes = s.lanes();
        for (int i = 0; i < party.size(); i++) SideArenas.enterAt(party.get(i), c.start(i + 1, lanes), 0F);
        for (int i = 0; i < s.mates.size(); i++) {
            Mate mt = s.mates.get(i);
            Vec3 at = c.start(1 + party.size() + i, lanes);
            mt.body.moveTo(at.x, at.y, at.z, 0F, 0F);
            l.addFreshEntity(mt.body);
        }
        if (!s.mates.isEmpty()) mateRaces++;
        // the racer, in the first lane
        PartyBotEntity b = com.xenowarriors.bot.BotEntities.BOT.get().create(l);
        if (b != null) {
            b.setCharacter(CharacterType.byId(ch));
            Vec3 at = c.start(0, lanes);
            b.moveTo(at.x, at.y, at.z, 0F, 0F);
            b.setYRot(0F); b.setYHeadRot(0F); b.yBodyRot = 0F;
            b.setNoAi(true); b.setInvulnerable(true);
            b.addTag(StoryRun.NPC_TAG); b.addTag("xw_racer");
            l.addFreshEntity(b);
            s.bot = b;
        }
        s.start = l.getGameTime();
        SESSIONS.put(s.host, s);
        String name = CharacterType.byId(ch).getDisplayName().getString();
        for (ServerPlayer m : players(s)) m.sendSystemMessage(Component.literal("Race against " + name + " - Level " + tier + "/" + LEVELS + "! First to the golden arch wins (" + len + " blocks). Climb a ladder tower to ride its zip line - a shortcut. "
                + (Story.difficulty(host) > 0 ? "(" + Story.DIFFS[diff] + ": they run faster)" : "")).withStyle(ChatFormatting.AQUA));
    }

    private static void raceOver(Session s) {
        MinecraftServer server = s.level.getServer();
        String name = CharacterType.byId(s.racer).getDisplayName().getString();
        boolean anyPlayerWon = false;
        for (ServerPlayer p : players(s)) if (s.won && s.finished.contains(p.getUUID()) && (!s.racerDone || firstOf(s) == p.getUUID())) anyPlayerWon = true;
        for (ServerPlayer p : players(s)) {
            boolean won = s.finished.contains(p.getUUID()) && (!s.racerDone || firstOf(s) == p.getUUID());
            boolean beat = s.won && won;
            if (s.won && !beat) {                                                  // (a teammate won it - a player or one of your bots: you split the Speed XP)
                int slv = com.xenowarriors.stats.Stats.level(p, Stat.SPEED);
                float xp = Stat.SPEED.needed(slv) * 0.5F;
                com.xenowarriors.stats.Stats.addXp(p, Stat.SPEED, xp / 2F);
                String who = !anyPlayerWon && s.firstMate != null ? s.firstMate.body.getName().getString() : "Your teammate";
                p.sendSystemMessage(Component.literal(who + " beat " + name + " for the team - you split the Speed XP (+" + Math.round(xp / 2F) + ")").withStyle(ChatFormatting.AQUA));
                teamWins++;
                continue;
            }
            if (beat) {
                racesWon++;
                int lv = s.tier, had = beaten(p, s.racer);
                if (lv > had) {                                                     // a new level beaten
                    setBeaten(p, s.racer, lv);
                    if (lv >= LEVELS) {
                        int levels = levelsFor(s.racer);
                        giveSpeedLevels(p, levels);
                        topCooldown(p, s.racer);
                        p.sendSystemMessage(Component.literal("You beat " + name + " at the top level! +" + levels + " Speed level" + (levels > 1 ? "s" : "") + "! (A rematch in 10 minutes.)").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    } else {
                        int slv = com.xenowarriors.stats.Stats.level(p, Stat.SPEED);
                        com.xenowarriors.stats.Stats.addXp(p, Stat.SPEED, Stat.SPEED.needed(slv) * 0.5F);
                        p.sendSystemMessage(Component.literal("You beat " + name + " - Level " + lv + "! Speed XP up. Next: Level " + (lv + 1) + " (they'll be faster).").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    }
                } else {                                                            // the top level again (every 10 minutes)
                    int slv = com.xenowarriors.stats.Stats.level(p, Stat.SPEED);
                    float xp = Stat.SPEED.needed(slv) * 0.5F;
                    com.xenowarriors.stats.Stats.addXp(p, Stat.SPEED, xp);
                    topCooldown(p, s.racer);
                    p.sendSystemMessage(Component.literal("You beat " + name + " again! +" + Math.round(xp) + " Speed XP (next rematch in 10 minutes)").withStyle(ChatFormatting.GOLD));
                }
                int bl = com.xenowarriors.party.Bonds.level(p, s.racer);
                com.xenowarriors.party.Bonds.set(p, s.racer, bl + 2, 0);
            } else {
                racesLost++;
                p.sendSystemMessage(Component.literal(name + " won the race. Train your speed and try again!").withStyle(ChatFormatting.GRAY));
            }
        }
        if (s.won && !anyPlayerWon && s.firstMate != null && server != null) {     // (the bot that won: its half of the Speed XP)
            ServerPlayer o = server.getPlayerList().getPlayer(s.firstMate.owner);
            if (o != null) for (PartyBotEntity b : com.xenowarriors.bot.PartyBots.bots(o)) if (b.charKey().equals(s.firstMate.key)) {
                int lv = com.xenowarriors.bot.PartyBots.statLevel(b, Stat.SPEED);
                com.xenowarriors.bot.PartyBots.addXp(b, Stat.SPEED, Stat.SPEED.needed(lv) * 0.25F);
            }
        }
        if (server != null && s.slot >= 0) SideArenas.free(s.slot);
    }

    private static UUID firstOf(Session s) { return s.finished.isEmpty() ? null : s.finished.iterator().next(); }

    /** Enough Speed XP for this many whole levels. */
    static void giveSpeedLevels(ServerPlayer p, int levels) {
        int lv = com.xenowarriors.stats.Stats.level(p, Stat.SPEED);
        float have = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).map(d -> d.statXp[Stat.SPEED.ordinal()]).orElse(0F);
        float need = -have;
        for (int i = 0; i < levels; i++) need += Stat.SPEED.needed(lv + i);
        float mult = com.xenowarriors.race.RacePassives.expMult(p) * com.xenowarriors.story.StoryAwards.diffXp(p);
        com.xenowarriors.stats.Stats.addXp(p, Stat.SPEED, Math.max(1F, need / Math.max(0.01F, mult)) + 0.01F);
    }

    // ------------------------------------------------------------------ timed runs (story missions)

    /** A story mission's timed run: everyone from the start line to the finish arch in time. */
    static void timed(StoryRun.Run r, List<ServerPlayer> ps, ParkourCourse.Course c, ServerLevel l, int seconds, java.util.function.Consumer<Boolean> done) {
        int diff = r.diff;
        long limit = Math.round(seconds * 20 * DIFF_TIME[Math.max(0, Math.min(DIFF_TIME.length - 1, diff))]);
        Session s = new Session(r.host, c, l, null, -1, diff, limit);
        s.timed = true;
        s.onEnd = (ss, won) -> done.accept(won);
        for (int i = 0; i < ps.size(); i++) {
            ServerPlayer m = ps.get(i);
            s.players.add(m.getUUID()); OF.put(m.getUUID(), s.host);
            Vec3 at = c.start(i, ps.size());
            m.teleportTo(l, at.x, at.y, at.z, 0F, 0F);
            m.fallDistance = 0;
        }
        s.start = l.getGameTime();
        SESSIONS.put(s.host, s);
        for (ServerPlayer m : ps) m.sendSystemMessage(Component.literal("Timed run: reach the golden arch in " + limit / 20 + " seconds! Fall in a pit and you're back at the last checkpoint.")
                .withStyle(ChatFormatting.AQUA));
    }

    /** A story mission's race: beat the racer (at this level, 1-10) to the arch - the step's course in the story's world. */
    static void storyRace(StoryRun.Run r, List<ServerPlayer> ps, ParkourCourse.Course c, ServerLevel l, String racer, int tier, java.util.function.Consumer<Boolean> done) {
        Session s = new Session(r.host, c, l, racer, Math.max(1, Math.min(LEVELS, tier)), r.diff, RACE_LIMIT * (long) Math.max(100, c.length()) / 100);
        s.story = true;
        s.onEnd = (ss, won) -> done.accept(won);
        for (int i = 0; i < ps.size(); i++) {
            ServerPlayer m = ps.get(i);
            s.players.add(m.getUUID()); OF.put(m.getUUID(), s.host);
            Vec3 at = c.start(i + 1, ps.size() + 1);
            m.teleportTo(l, at.x, at.y, at.z, 0F, 0F);
            m.fallDistance = 0;
        }
        PartyBotEntity b = com.xenowarriors.bot.BotEntities.BOT.get().create(l);
        if (b != null) {
            b.setCharacter(CharacterType.byId(racer));
            Vec3 at = c.start(0, ps.size() + 1);
            b.moveTo(at.x, at.y, at.z, 0F, 0F);
            b.setYRot(0F); b.setYHeadRot(0F); b.yBodyRot = 0F;
            b.setNoAi(true); b.setInvulnerable(true);
            b.addTag(StoryRun.NPC_TAG); b.addTag("xw_racer");
            l.addFreshEntity(b);
            s.bot = b;
        }
        s.start = l.getGameTime();
        SESSIONS.put(s.host, s);
        storyRaces++;
        String name = CharacterType.byId(racer).getDisplayName().getString();
        for (ServerPlayer m : ps) m.sendSystemMessage(Component.literal("Race " + name + " to the golden arch! Lose and you race again.").withStyle(ChatFormatting.AQUA));
    }

    /** (Tests) story races started. */
    public static int storyRaces;

    /** (Story) the run's over early (the mission ended). */
    static void cancel(UUID host) {
        Session s = SESSIONS.remove(host);
        if (s == null) return;
        for (ServerPlayer p : players(s)) ParkourCourse.letGo(p);
        for (UUID id : s.players) OF.remove(id);
        if (s.bot != null) s.bot.discard();
        for (Mate mt : s.mates) mt.body.discard();
        if (s.slot >= 0) SideArenas.free(s.slot);
    }

    // ------------------------------------------------------------------ ticking

    private static List<ServerPlayer> players(Session s) {
        MinecraftServer server = s.level.getServer();
        List<ServerPlayer> out = new ArrayList<>();
        if (server != null) for (UUID id : s.players) { ServerPlayer p = server.getPlayerList().getPlayer(id); if (p != null) out.add(p); }
        return out;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || SESSIONS.isEmpty()) return;
        for (Session s : new ArrayList<>(SESSIONS.values())) tick(s);
    }

    private static void tick(Session s) {
        long now = s.level.getGameTime(), t = now - s.start;
        List<ServerPlayer> ps = players(s);
        ps.removeIf(p -> p.level() != s.level || !p.isAlive());
        if (s.endAt >= 0) {
            for (ServerPlayer p : ps) ParkourCourse.letGo(p);                      // (the race is over: nobody left hanging off a zip line)
            if (now >= s.endAt) end(s);
            return;
        }
        if (ps.isEmpty()) { s.won = false; finish(s, now); return; }
        if (t < COUNTDOWN) {                                                       // 3, 2, 1...
            for (int i = 0; i < ps.size(); i++) {
                ServerPlayer p = ps.get(i);
                Vec3 st = s.course.start(i + (s.racer != null ? 1 : 0), Math.max(s.lanes(), ps.size() + (s.racer != null ? 1 : 0)));
                if (p.position().distanceToSqr(st) > 0.6) { p.connection.teleport(st.x, st.y, st.z, 0F, p.getXRot()); p.setDeltaMovement(Vec3.ZERO); }
                if (t % 20 == 0) {
                    title(p, String.valueOf(3 - t / 20), s.racer != null ? "Race!" : "Timed run");
                    s.level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.NOTE_BLOCK_HAT.get(), SoundSource.PLAYERS, 1F, 1F);
                }
            }
            return;
        }
        if (t == COUNTDOWN) for (ServerPlayer p : ps) {
            title(p, "GO!", "");
            s.level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.NOTE_BLOCK_BELL.get(), SoundSource.PLAYERS, 1F, 1.5F);
        }
        // the racer runs its line
        if (s.bot != null && s.bot.isAlive() && !s.racerDone) {
            double sp = (Double.isNaN(testRacerSpeed) ? speedOf(s.racer) * levelMult(s.tier) : testRacerSpeed) * DIFF_SPEED[Math.max(0, Math.min(DIFF_SPEED.length - 1, s.diff))];
            // a flier takes off now and then: faster, a couple of blocks up, then back down to run
            long ft = t - COUNTDOWN - FLY_EVERY / 2;
            double lift = 0;
            boolean flying = FLIERS.contains(s.racer) && ft >= 0 && ft % FLY_EVERY < FLY_FOR;
            if (flying) {
                double f = (ft % FLY_EVERY) / (double) FLY_FOR;
                lift = FLY_HEIGHT * Math.min(1, Math.min(f, 1 - f) * 5);
                sp *= FLY_BOOST;
                if (ft % FLY_EVERY == 0) { racerFlights++; s.level.playSound(null, s.bot.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.NEUTRAL, 1F, 1.2F); }
                if (t % 3 == 0) s.level.sendParticles(ParticleTypes.CLOUD, s.bot.getX(), s.bot.getY() + 0.2, s.bot.getZ(), 2, 0.2, 0.05, 0.2, 0.01);
            }
            sp *= RacerTricks.tick(s, t, ps);                                     // (their own abilities now and then: Netsu, Kishi, Yuri's floor...)
            if (s.bot.isNoGravity() != flying) s.bot.setNoGravity(flying);           // (drawn flying while it's up)
            s.racerPos += sp / 20.0 * 4;                                          // (the line has 4 points a block)
            int i = (int) Math.min(s.course.line().size() - 1, Math.floor(s.racerPos));
            Vec3 at = s.course.line().get(i).add(0, lift, 0), was = s.bot.position();
            Vec3 step = at.subtract(was);
            float yaw = step.horizontalDistanceSqr() > 1e-4 ? (float) Math.toDegrees(Math.atan2(-step.x, step.z)) : 0F;
            s.bot.moveTo(at.x, at.y, at.z, yaw, 0F);
            s.bot.setYHeadRot(yaw); s.bot.yBodyRot = yaw;
            s.bot.setDeltaMovement(step);                                         // (so it's drawn running)
            s.bot.setSprinting(true);
            if (i >= s.course.line().size() - 1 || s.course.finished(s.bot)) s.racerDone = true;
        }
        // your bots, each on its own line along the course
        for (Mate mt : s.mates) {
            if (mt.done || !mt.body.isAlive()) continue;
            mt.pos += mt.speed / 20.0 * 4;
            int i = (int) Math.min(s.course.line().size() - 1, Math.floor(mt.pos));
            Vec3 at = s.course.line().get(i).add(0.8 * ((s.mates.indexOf(mt) % 2) * 2 - 1), 0, 0), was = mt.body.position();
            Vec3 step = at.subtract(was);
            float yaw = step.horizontalDistanceSqr() > 1e-4 ? (float) Math.toDegrees(Math.atan2(-step.x, step.z)) : 0F;
            mt.body.moveTo(at.x, at.y, at.z, yaw, 0F);
            mt.body.setYHeadRot(yaw); mt.body.yBodyRot = yaw;
            mt.body.setDeltaMovement(step);
            mt.body.setSprinting(true);
            if (i >= s.course.line().size() - 1) {
                mt.done = true;
                if (s.finished.isEmpty() && s.firstMate == null && !s.racerDone) s.firstMate = mt;   // (first of the team over the line)
                s.level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, at.x, at.y + 1, at.z, 20, .4, .6, .4, .3);
            }
        }
        // the players: falls, the finish, the clock
        for (ServerPlayer p : ps) {
            if (s.finished.contains(p.getUUID())) { ParkourCourse.letGo(p); continue; }
            ParkourCourse.zipTick(p, s.course);                                     // (a zip line: grab it at the top of its tower)
            if (s.course.fell(p)) {
                Vec3 cp = s.course.checkpoint(p);
                p.connection.teleport(cp.x, cp.y, cp.z, 0F, p.getXRot());
                p.setDeltaMovement(Vec3.ZERO); p.fallDistance = 0;
                falls++;
                p.displayClientMessage(Component.literal("Back to the checkpoint!").withStyle(ChatFormatting.RED), true);
                continue;
            }
            if (s.course.finished(p)) {
                s.finished.add(p.getUUID());
                s.level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 30, .4, .6, .4, .3);
                s.level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1F, 1.2F);
                p.displayClientMessage(Component.literal("Finished in " + String.format(Locale.ROOT, "%.1f", (t - COUNTDOWN) / 20.0) + "s!").withStyle(ChatFormatting.GOLD), false);
            }
        }
        if (s.racer != null) {
            boolean someoneFirst = !s.finished.isEmpty() || s.firstMate != null;
            if (someoneFirst && !s.racerDone) { s.won = true; finish(s, now); return; }
            if (s.racerDone) { s.won = someoneFirst; finish(s, now); return; }
            if (t > s.limitTicks) { s.won = false; finish(s, now); return; }
            if (t % 10 == 0) for (ServerPlayer p : ps) p.displayClientMessage(Component.literal(String.format(Locale.ROOT, "You %d%%  -  %s %d%%",
                    Math.round(s.course.progress(p) * 100), CharacterType.byId(s.racer).getDisplayName().getString(), Math.round(s.bot == null ? 0 : s.course.progress(s.bot) * 100))).withStyle(ChatFormatting.YELLOW), true);
        } else {
            long left = s.limitTicks - (t - COUNTDOWN);
            boolean all = true;
            for (ServerPlayer p : ps) if (!s.finished.contains(p.getUUID())) all = false;
            if (all) { s.won = true; finish(s, now); return; }
            if (left <= 0) { s.won = false; finish(s, now); return; }
            if (t % 10 == 0) for (ServerPlayer p : ps) if (!s.finished.contains(p.getUUID()))
                p.displayClientMessage(Component.literal("Time: " + (left + 19) / 20 + "s").withStyle(left < 200 ? ChatFormatting.RED : ChatFormatting.YELLOW), true);
        }
    }

    private static void finish(Session s, long now) {
        if (s.over) return;
        s.over = true;
        s.endAt = now + END_WAIT;
        for (ServerPlayer p : players(s)) {
            if (s.racer != null) title(p, s.won && s.finished.contains(p.getUUID()) ? "YOU WIN!" : s.won ? "TEAM WIN!" : "YOU LOSE",
                    s.won ? (s.finished.contains(p.getUUID()) ? "" : "A teammate beat them - you split the Speed XP") : CharacterType.byId(s.racer).getDisplayName().getString() + " was faster");
            else title(p, s.won ? "MADE IT!" : "OUT OF TIME", s.won ? "" : "The mission's failed - try again");
        }
        if (s.timed) { if (s.won) runsDone++; else runsFailed++; }
    }

    private static void end(Session s) {
        RacerTricks.restore(s);                                                     // (Yuri's floor back as it was)
        SESSIONS.remove(s.host);
        for (ServerPlayer p : players(s)) ParkourCourse.letGo(p);
        for (UUID id : s.players) OF.remove(id);
        if (s.bot != null) s.bot.discard();
        for (Mate mt : s.mates) mt.body.discard();
        try { if (s.onEnd != null) s.onEnd.accept(s, s.won); }
        catch (Throwable x) { XenoWarriors.LOGGER.error("Story race end", x); }
        if (s.racer != null && !s.story) {
            List<ServerPlayer> back = players(s);
            for (ServerPlayer p : back) SideArenas.leave(p);   // (a race: back where they were)
            // then the racer asks the host: the next level, right away? (no warping back to the hub for it)
            ServerPlayer host = s.level.getServer().getPlayerList().getPlayer(s.host);
            List<UUID> party = new ArrayList<>(s.players);
            String racer = s.racer, path = s.path == null ? "mikiko" : s.path;
            boolean won = s.won && host != null && s.finished.contains(host.getUUID());
            if (host != null) com.xenowarriors.skill.ServerScheduler.later(30, () -> { if (!host.hasDisconnected()) StorySides.offerRematch(host, racer, path, won, party); });
        }
    }

    private static void title(ServerPlayer p, String a, String b) {
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(2, 18, 6));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(a).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal(b).withStyle(ChatFormatting.GRAY)));
    }

    public static void serverReset() { SESSIONS.clear(); OF.clear(); }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) ParkourCourse.letGo(p);       // (never left floating off a zip line)
    }

    /** (Tests) racers' abilities used (RacerTricks). */
    public static int tricksUsed() { return RacerTricks.used; }

    /** (Tests) this race's level. */
    public static int levelForTest(ServerPlayer p) { Session s = of(p); return s == null ? -1 : s.tier; }

    /** (Tests) the course this player is on (null: none) and whether they've finished. */
    public static ParkourCourse.Course courseForTest(ServerPlayer p) { Session s = of(p); return s == null ? null : s.course; }
    public static boolean finishedForTest(ServerPlayer p) { Session s = of(p); return s != null && s.finished.contains(p.getUUID()); }
    /** (Tests) the clock runs out now. */
    public static void expireForTest(ServerPlayer p) { Session s = of(p); if (s != null) s.start = s.level.getGameTime() - s.limitTicks - COUNTDOWN - 1; }
    public static PartyBotEntity racerForTest(ServerPlayer p) { Session s = of(p); return s == null ? null : s.bot; }
    /** (Tests) your bots racing with you. */
    public static int matesForTest(ServerPlayer p) { Session s = of(p); return s == null ? -1 : s.mates.size(); }
}
