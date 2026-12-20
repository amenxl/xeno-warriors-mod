package com.xenowarriors.game;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.RhythmStartPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The rhythm minigame (like Friday Night Funkin' / Quaver): arrows scroll up to four receptors and you hit each one's key
 * as it gets there. A rap battle or a dance-off: the opponent sings their bars (their arrows play by themselves), then
 * it's your turn - back and forth. Hit enough (and don't let your health run out) to win. The screen
 * (client/rhythm/RhythmScreen) lets you pick the four keys first (remembered for next time), and while it's up every
 * other key and button does nothing.
 * Used by the story (rhythm steps: the Farmland Rap Battle), party games (a bot asks you to rap or dance) and player
 * duels at parties (game.PvpGames).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class Rhythm {
    private Rhythm() {}

    /** What came back: did they win, their score and accuracy (0-1000). */
    public record Result(boolean won, int score, int accuracy, boolean quit) {}

    static final class Session {
        final int id; final UUID player; final long until; final Consumer<Result> done;
        /** each note as it's judged (a fighting game): 0 miss .. 3 sick; 4 a skull note hit, 5 one dodged; 6 a teammate's note played (their turn) */
        java.util.function.IntConsumer onNote;
        /** "rap..." / "dance..." (a battle: whose turn it is shows on them); who they're up against, if it's a body here (a bot) */
        String mode = "";
        UUID opp;
        /** whose turn it was last (1 theirs, 2 yours), and the moves they've done on theirs */
        int turn, moves;
        Session(int id, UUID player, long until, Consumer<Result> done) { this.id = id; this.player = player; this.until = until; this.done = done; }
    }

    /** A fighting game (Kamatsu Norio): short, no opponent's turns, every note judged live. */
    public static boolean startFight(ServerPlayer p, int level, long seed, java.util.function.IntConsumer onNote, Consumer<Result> done) { return startFight(p, level, seed, null, onNote, done); }

    /** ... to a real song (Season 7 - its chart on its beat), or none (a made-up beat). */
    public static boolean startFight(ServerPlayer p, int level, long seed, String song, java.util.function.IntConsumer onNote, Consumer<Result> done) {
        return startFight(p, level, seed, song, 1, onNote, done);
    }

    /** ...the song gone round {@code loops} times (Kamatsu Norio's tier: the better at it, the longer it lasts). */
    public static boolean startFight(ServerPlayer p, int level, long seed, String song, int loops, java.util.function.IntConsumer onNote, Consumer<Result> done) {
        return fightGame(p, level, seed, (song == null ? "fight" : "fight:" + song) + loopTag(song, loops), onNote, done, "", "");
    }

    /** "#x<loops>" on a song's mode when it goes round more than once. */
    static String loopTag(String song, int loops) { return song == null || loops <= 1 ? "" : "#x" + Math.min(9, loops); }

    /** How many times the song in this mode goes round. */
    public static int loops(String mode) {
        int h = mode.indexOf("#x");
        if (h < 0 || h + 2 >= mode.length()) return 1;
        return Math.max(1, Math.min(9, Character.digit(mode.charAt(h + 2), 10)));
    }

    /** ...teamed up, back to back (Kamatsu Norio): turns go round the {@code size} of you - {@code idx} (0 the first) says which are yours. */
    public static boolean startTeamFight(ServerPlayer p, int level, long seed, String song, int idx, int size, String partner, String partnerChar, java.util.function.IntConsumer onNote, Consumer<Result> done) {
        return startTeamFight(p, level, seed, song, 1, idx, size, partner, partnerChar, onNote, done);
    }

    public static boolean startTeamFight(ServerPlayer p, int level, long seed, String song, int loops, int idx, int size, String partner, String partnerChar, java.util.function.IntConsumer onNote, Consumer<Result> done) {
        return fightGame(p, level, seed, (song == null ? "fight" : "fight:" + song) + loopTag(song, loops) + "#t" + idx + "/" + size, onNote, done, partner, partnerChar);
    }

    /** Practice at the Disco Dojo: a Style of Life song on its own, nothing hit (the notes go nowhere). */
    public static boolean startPractice(ServerPlayer p, int level, long seed, String song, Consumer<Result> done) {
        return fightGame(p, level, seed, "practice:" + song, k -> {}, done, "", "");
    }

    private static boolean fightGame(ServerPlayer p, int level, long seed, String mode, java.util.function.IntConsumer onNote, Consumer<Result> done, String opponent, String opponentChar) {
        if (busy(p)) return false;
        int id = nextId++;
        int lv = Math.max(1, Math.min(5, level));
        long until = p.level().getGameTime() + 20L * (Math.max(RhythmStartPacket.fightSeconds(lv), 26) * loops(mode) + 20);
        Session s = new Session(id, p.getUUID(), until, done);
        s.onNote = onNote;
        SESSIONS.put(p.getUUID(), s);
        ModNetwork.sendToPlayer(new RhythmStartPacket(id, mode, lv, opponent, opponentChar, seed), p);
        started++;
        return true;
    }

    /** Who a rap battle / dance-off is against, when it's someone standing here (a bot): they show their turns too. */
    public static void opponent(ServerPlayer p, net.minecraft.world.entity.LivingEntity e) {
        Session s = SESSIONS.get(p.getUUID());
        if (s != null && e != null) s.opp = e.getUUID();
    }

    /** (Tests) turns shown on someone in a rap battle / dance-off. */
    public static int turnsShown;

    /**
     * A rap battle / dance-off's turns, from the player's screen (7 yours start, 8 theirs, 9 it's over): yours, you rap
     * your bars (a mic up, pointing them out, hyping) or dance; theirs, you stand arms crossed nodding along - and a bot
     * you're up against the other way round.
     */
    static void turn(ServerPlayer p, Session s, int kind) {
        boolean dance = s.mode.startsWith("dance");
        net.minecraft.world.entity.LivingEntity o = s.opp != null && p.serverLevel().getEntity(s.opp) instanceof net.minecraft.world.entity.LivingEntity le && le.isAlive() ? le : null;
        if (kind == 9) {
            com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.CLEAR, 0);
            if (o != null) com.xenowarriors.anim.Poses.play(o, com.xenowarriors.anim.Poses.CLEAR, 0);
            s.turn = 0;
            return;
        }
        int t = kind == 7 ? 2 : 1;
        if (t == s.turn) return;
        s.turn = t;
        s.moves++;
        int[] act = dance ? com.xenowarriors.anim.Poses.DANCES : com.xenowarriors.anim.Poses.RAPS;
        int go = act[Math.floorMod(s.moves * 7 + p.getId(), act.length)];
        int ticks = 20 * 14;                                                       // (till the next turn says otherwise)
        com.xenowarriors.anim.Poses.play(p, t == 2 ? go : com.xenowarriors.anim.Poses.RAP_LISTEN, ticks);
        if (o != null) com.xenowarriors.anim.Poses.play(o, t == 2 ? com.xenowarriors.anim.Poses.RAP_LISTEN : go, ticks);
        turnsShown++;
    }

    /** A note judged (a fighting game). */
    public static void note(ServerPlayer p, int id, int kind) {
        Session s = SESSIONS.get(p.getUUID());
        if (s != null && s.id == id && kind >= 7 && kind <= 9 && s.onNote == null) { turn(p, s, kind); return; }
        if (s == null || s.id != id || s.onNote == null) return;
        try { s.onNote.accept(Math.max(0, Math.min(11, kind))); }   // (10/11: a Karma note hit / let by - Endless Style of Life) catch (Throwable x) { XenoWarriors.LOGGER.error("Rhythm note", x); }
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static int nextId = 1;
    /** (Tests) games started, results back, won. */
    public static int started, results, wins;

    /** The fight game this player is in (its id), or -1. */
    public static int fightId(ServerPlayer p) { Session s = SESSIONS.get(p.getUUID()); return s == null || s.onNote == null ? -1 : s.id; }

    /** Playing one right now (other games and requests leave them alone). */
    public static boolean busy(ServerPlayer p) { return SESSIONS.containsKey(p.getUUID()); }

    /**
     * Starts a game on this player's screen. mode "rap" or "dance"; level 1-5 (faster, busier charts); the opponent's name
     * and character id (for their portrait; "" none); the same seed gives the same song (both players of a duel).
     */
    public static boolean start(ServerPlayer p, String mode, int level, String opponent, String opponentChar, long seed, Consumer<Result> done) {
        if (busy(p)) return false;
        mode = withSong(mode, seed);
        int id = nextId++;
        int lv = Math.max(1, Math.min(5, level));
        long until = p.level().getGameTime() + 20L * (RhythmStartPacket.songSeconds(lv) + 150);   // (the setup screen, the song, and some)
        Session ns = new Session(id, p.getUUID(), until, done);
        ns.mode = mode;
        SESSIONS.put(p.getUUID(), ns);
        ModNetwork.sendToPlayer(new RhythmStartPacket(id, mode, lv, opponent, opponentChar == null ? "" : opponentChar, seed), p);
        started++;
        return true;
    }

    /**
     * A rap battle or dance-off gets a backing song (one of the Style of Life songs) - picked from the seed, so both
     * sides of a duel hear the same one: "rap" -> "rap:<song>".
     */
    public static String withSong(String mode, long seed) {
        if (!(mode.equals("rap") || mode.equals("dance"))) return mode;
        java.util.List<String> songs = com.xenowarriors.skill.ffr.KamatsuNorio.SONGS;
        return songs.isEmpty() ? mode : mode + ":" + songs.get(Math.floorMod(new java.util.Random(seed).nextInt(), songs.size()));
    }

    /** The player's screen sent the result. */
    public static void result(ServerPlayer p, int id, boolean won, int score, int accuracy, boolean quit) {
        Session s = SESSIONS.get(p.getUUID());
        if (s == null || s.id != id) return;
        if (s.onNote == null && s.turn != 0) turn(p, s, 9);                      // (a rap battle / dance-off: everyone stops)
        SESSIONS.remove(p.getUUID());
        results++;
        if (won) wins++;
        try { s.done.accept(new Result(won, Math.max(0, score), Math.max(0, Math.min(1000, accuracy)), quit)); }
        catch (Throwable x) { XenoWarriors.LOGGER.error("Rhythm game end", x); }
    }

    /** Ends it now (the story mission closed, the party broke up): a loss, and the screen closes. */
    public static void cancel(ServerPlayer p) {
        Session s = SESSIONS.remove(p.getUUID());
        if (s == null) return;
        if (s.onNote == null && s.turn != 0) turn(p, s, 9);
        ModNetwork.sendToPlayer(new RhythmStartPacket(-s.id, "", 0, "", "", 0), p);
        try { s.done.accept(new Result(false, 0, 0, true)); } catch (Throwable x) { XenoWarriors.LOGGER.error("Rhythm game cancel", x); }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || SESSIONS.isEmpty() || e.getServer().getTickCount() % 20 != 0) return;
        for (Session s : SESSIONS.values().toArray(new Session[0])) {
            ServerPlayer p = e.getServer().getPlayerList().getPlayer(s.player);
            if (p == null) { SESSIONS.remove(s.player); continue; }
            if (p.level().getGameTime() > s.until) cancel(p);                       // (never came back: a loss)
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Session s = SESSIONS.remove(p.getUUID());
            if (s != null) try { s.done.accept(new Result(false, 0, 0, true)); } catch (Throwable ignored) {}
        }
    }

    public static void serverReset() { SESSIONS.clear(); }
}
