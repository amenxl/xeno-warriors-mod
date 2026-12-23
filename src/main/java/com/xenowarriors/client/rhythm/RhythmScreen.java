package com.xenowarriors.client.rhythm;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.RhythmResultPacket;
import com.xenowarriors.network.RhythmStartPacket;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The rhythm game's screen (game.Rhythm): Friday Night Funkin' / Quaver style. First the setup - pick the four keys
 * (click a lane, press a key; remembered in config/xenowarriors_rhythm.json), then a count-in, then the song: arrows
 * scroll up to the receptors at the top - press that lane's key as one gets there. The opponent's turns play on the
 * left by themselves; yours are on the right. Sick / Good / Bad hits fill your health, misses drain it; run out and you
 * lose. While the screen is up every other key and button does nothing (Escape included) until the game's over.
 */
public class RhythmScreen extends Screen {
    static final String[] LANE = {"Left", "Down", "Up", "Right"};
    static final int[] LANE_COLOR = {0xFFC24B99, 0xFF00E6F0, 0xFF12E005, 0xFFF9393F};
    static final int[] DEFAULT_KEYS = {InputConstants.KEY_LEFT, InputConstants.KEY_DOWN, InputConstants.KEY_UP, InputConstants.KEY_RIGHT};
    /** Hit windows (ms): Sick, Good, Bad. */
    static final int SICK = 45, GOOD = 90, BAD = 140;
    static final int SETUP = 0, COUNT = 1, PLAY = 2, DONE = 3;

    final RhythmStartPacket m;
    int phase = SETUP, assigning = -1;
    final int[] keys = load();
    final boolean[] down = new boolean[4];
    final long[] litUntil = new long[8];                       // (0-3 opponent, 4-7 you)
    final List<Note> notes = new ArrayList<>();
    long start, end;
    int bpm;
    float health = 50F;
    int score, combo, maxCombo, sick, good, bad, miss, hitsJudged;
    String judge = ""; long judgeAt;
    boolean failed, sent, won;
    int nextBeat;
    /** (Tests) the last game shown, and its result. */
    public static RhythmScreen last;
    public static int lastScore = -1;

    static final class Note {
        final long t; final int lane; boolean you;
        boolean hit, missed, played;
        /** a skull note (Kamatsu Norio: you were attacked) - hit it and the attack lands; let it pass to dodge */
        boolean skull;
        /** a gold Karma note (Endless Style of Life) - hit it for Karma back; letting it by costs nothing */
        boolean karma;
        Note(long t, int lane, boolean you) { this.t = t; this.lane = lane; this.you = you; }
    }

    public RhythmScreen(RhythmStartPacket m) {
        super(Component.literal(m.mode().startsWith("practice:") ? "Disco Dojo practice: " + com.xenowarriors.skill.ffr.KamatsuNorio.songName(m.mode().substring(9))
                : m.mode().startsWith("fight") ? "Kamatsu Norio Style of Life" : m.mode().startsWith("dance") ? "Dance-off" : "Rap battle"));
        this.m = m;
        last = this;
    }

    public static void received(RhythmStartPacket m) {
        Minecraft mc = Minecraft.getInstance();
        if (m.id() < 0) {
            if (RhythmQuiet.parked != null && RhythmQuiet.parked.m.id() == -m.id()) { RhythmQuiet.parked.sent = true; RhythmQuiet.parked.stopMusic(); RhythmQuiet.parked = null; }
            if (mc.screen instanceof RhythmScreen s && s.m.id() == -m.id()) { s.sent = true; mc.setScreen(null); }
            return;
        }
        if (RhythmQuiet.parked != null) { RhythmQuiet.parked.parked = false; RhythmQuiet.parked.stopMusic(); RhythmQuiet.parked.forfeit(); RhythmQuiet.parked = null; }
        mc.setScreen(new RhythmScreen(m));
    }

    /** The server: you were attacked mid-fight - a skull note comes up (none can: it counts as dodged). */
    public static void skull(int id) { special(id, 0); }

    /** The server: a skull note (kind 0), or a gold Karma note (kind 1) - one that can't come up counts as let by. */
    public static void special(int id, int kind) {
        if (Minecraft.getInstance().screen instanceof RhythmScreen s && s.m.id() == id && s.addSpecial(kind == 1)) return;
        ModNetwork.sendToServer(new com.xenowarriors.network.RhythmNotePacket(id, kind == 1 ? 11 : 5));
    }

    /** (Tests) Karma notes shown, hit. */
    public static int karmaShown, karmaHit;

    /** A skull note coming up from the bottom, in a lane clear of your notes about then. False if there's no time left for one. */
    boolean addSkull() { return addSpecial(false); }

    boolean addSpecial(boolean karma) {
        if (!fight() || (phase != PLAY && phase != COUNT) || bpm <= 0) return false;
        double speed = 0.32 + 0.04 * m.level();
        long at = Math.max(0, now()) + Math.max(900, (long) ((height - 36) / speed));   // (it scrolls in from the bottom, like the rest)
        if (at > end - 300) return false;
        int lane = -1, first = new Random().nextInt(4);
        for (int k = 0; k < 4 && lane < 0; k++) {
            int ln = (first + k) % 4;
            boolean clear = true;
            for (Note n : notes) if (n.you && n.lane == ln && Math.abs(n.t - at) < 250) { clear = false; break; }
            if (clear) lane = ln;
        }
        if (lane < 0) { lane = first; at += 260; }
        Note sk = new Note(at, lane, true);
        if (karma) { sk.karma = true; karmaShown++; } else sk.skull = true;
        int i = 0;
        while (i < notes.size() && notes.get(i).t <= at) i++;
        notes.add(i, sk);                                       // (kept in time order)
        return true;
    }

    /** A Karma note judged: hit (Karma back, a little health) or let by (nothing lost). */
    void judgeKarma(Note n, boolean hit) {
        if (n.hit || n.missed) return;
        if (hit) {
            n.hit = true; judge = "+KARMA!"; judgeAt = now(); karmaHit++;
            health = Math.min(100, health + 3F);
            ours(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.3F, 0.9F));
            tellNote(10);
        } else {
            n.missed = true;
            tellNote(11);
        }
    }

    /** A skull note judged: hit (the attack lands, it hurts your health and combo) or dodged. */
    void judgeSkull(Note n, boolean hit) {
        if (n.hit || n.missed) return;
        if (hit) {
            n.hit = true; combo = 0; judge = "OUCH!"; judgeAt = now();
            health -= 6F;
            ours(SimpleSoundInstance.forUI(SoundEvents.PLAYER_HURT, 1F, 0.8F));
            tellNote(4);
            if (health <= 0) { health = 0; failed = true; finish(false); }
        } else {
            n.missed = true; judge = "Dodged!"; judgeAt = now();
            tellNote(5);
        }
    }

    // ------------------------------------------------------------------ keys (remembered)

    static Path file() { return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("xenowarriors_rhythm.json"); }

    static int[] load() {
        int[] k = DEFAULT_KEYS.clone();
        try {
            Path f = file();
            if (Files.exists(f)) {
                JsonArray a = JsonParser.parseString(Files.readString(f)).getAsJsonObject().getAsJsonArray("keys");
                for (int i = 0; i < 4 && i < a.size(); i++) k[i] = a.get(i).getAsInt();
            }
        } catch (Exception x) { XenoWarriors.LOGGER.warn("Rhythm keys: couldn't read them, using the arrow keys", x); }
        return k;
    }

    static void save(int[] k) {
        try {
            JsonObject o = new JsonObject(); JsonArray a = new JsonArray();
            for (int v : k) a.add(v);
            o.add("keys", a);
            Files.createDirectories(file().getParent());
            Files.writeString(file(), o.toString());
        } catch (Exception x) { XenoWarriors.LOGGER.warn("Rhythm keys: couldn't save them", x); }
    }

    static String keyName(int code) { return InputConstants.Type.KEYSYM.getOrCreate(code).getDisplayName().getString(); }

    // ------------------------------------------------------------------ the song

    void chart() {
        if (fight() && songChart()) return;                     // (a real song: its own chart)
        int lv = m.level();
        bpm = 96 + lv * 12;
        double beat = 60000.0 / bpm;
        long off = 0;
        if (!fight() && songBeat()) { beat = beatMs; off = songOffset; }   // (a rap battle / dance-off: turns on its backing song's beat)
        turnFrom = off + (long) (2 * beat); turnLen = 16 * beat;
        boolean fight = fight();
        long songMs = (fight ? RhythmStartPacket.fightSeconds(lv) : RhythmStartPacket.songSeconds(lv)) * 1000L;
        Random r = new Random(m.seed());
        int beats = (int) (songMs / beat);
        int section = 16;                                       // (four bars each: them, then you)
        int sections = Math.max(2, beats / section);
        if (sections % 2 == 1) sections--;                      // (always ends on your turn)
        double p = 0.24 + 0.09 * lv;
        int lastLane = -1;
        for (int s = 0; s < sections; s++) {
            boolean you = fight || s % 2 == 1;                  // (a fight: every bar's yours - their attacks)
            Random rs = new Random(m.seed() * 31 + s / 2);       // (their bars and yours share a pattern: answer them)
            for (int i = 0; i < section * 2; i++) {             // eighth notes
                if (i >= section * 2 - 2) continue;             // (a breath at the end of each turn)
                boolean onBeat = i % 2 == 0;
                if (!onBeat && lv < 2) continue;
                double chance = onBeat ? p + 0.15 : p - 0.1;
                if (rs.nextDouble() > chance) continue;
                int lane = rs.nextInt(4);
                if (lane == lastLane && lv < 3 && rs.nextBoolean()) lane = (lane + 1 + rs.nextInt(3)) % 4;
                lastLane = lane;
                long t = off + (long) ((2 + s * section) * beat + i * beat / 2);
                notes.add(new Note(t, lane, you));
                if (lv >= 4 && onBeat && rs.nextDouble() < 0.12) notes.add(new Note(t, (lane + 2) % 4, you));   // (a chord)
            }
        }
        long lastT = notes.isEmpty() ? 4000 : notes.get(notes.size() - 1).t;
        end = lastT + 1500;
        r.nextInt();
    }

    long now() { return Util.getMillis() - start; }

    /** Kamatsu Norio Style of Life: a fighting rhythm game - short, every bar yours, each note sent to the server. */
    boolean fight() { return m.mode().startsWith("fight") || m.mode().startsWith("practice:"); }

    /** A real song to fight to ("fight:<id>", Season 7): its chart (notes on its beat) and its music. */
    String song() {
        String md = m.mode();
        int h = md.indexOf('#');
        if (h >= 0) md = md.substring(0, h);                    // (teamed: "#t<turn>" on the end; going round more than once: "#x<times>")
        return md.startsWith("fight:") ? md.substring(6) : md.startsWith("practice:") ? md.substring(9)
                : md.startsWith("rap:") ? md.substring(4) : md.startsWith("dance:") ? md.substring(6) : null;   // (a rap battle / dance-off: its backing song)
    }

    // ---- teamed up (Kamatsu Norio, back to back): turns about - yours on the right, your partner's on the left, played for them

    /** How long each turn lasts (ms). */
    static final long TURN_MS = 4000;
    /** Whose turns are yours (0 the first, 1 the second...), -1 not teamed; how many take turns (2-6); the partner's name; everyone's (in turn order), if known. */
    int teamIdx = -1, teamSize = 2;
    String partner;
    java.util.List<String> teamNames = java.util.List.of();

    /** Whose turn it is at this time (turns go round all of you). */
    int turnOf(long t) { return (int) (Math.max(0, t) / TURN_MS % teamSize); }

    boolean mine(long t) { return turnOf(t) == teamIdx; }

    /** From this time on, the notes are split into turns. */
    void splitTurns(long from) {
        for (Note n : notes) if (!n.skull && !n.karma && !n.hit && !n.missed && n.t >= from) n.you = teamIdx < 0 || mine(n.t);   // (nobody left with you: they're all yours again)
    }

    String oppName() { return partner != null ? partner : m.opponent(); }

    /** Whose turn (not yours) it is at this time - or comes next, if it's yours. */
    String oppName(long t) {
        if (teamIdx < 0 || teamNames.size() != teamSize) return oppName();
        int k = turnOf(t);
        if (k == teamIdx) k = (k + 1) % teamSize;
        return teamNames.get(k);
    }

    /** The server: who's dancing with you (in turn order) - the turns go round all of you from a moment from now. */
    public static void team(int id, java.util.List<String> names, int idx, int size) {
        if (!(Minecraft.getInstance().screen instanceof RhythmScreen s) || s.m.id() != id || !s.fight()) return;
        if (size < 2 || idx < 0 || idx >= size) {                              // (the rest stopped: dancing alone again)
            if (s.teamIdx < 0) return;
            s.teamIdx = -1; s.teamSize = 2; s.partner = null; s.teamNames = java.util.List.of();
            s.splitTurns(Math.max(0, s.now()) + 700);
            return;
        }
        s.teamIdx = idx; s.teamSize = size;
        s.teamNames = java.util.List.copyOf(names);
        s.partner = names.size() == size ? names.get((idx + 1) % size) : s.partner;
        s.splitTurns(Math.max(0, s.now()) + 700);
    }
    net.minecraft.client.resources.sounds.SoundInstance music;
    boolean musicOn;
    /** The song's beat (ms, exact - not rounded like bpm), its first beat in the clip, and when the clip should start over (a long rap battle: on a beat, so the beat never slips; -1 never). */
    double beatMs;
    long songOffset, loopMs = -1;
    /** When the song (this play of it) started, on the game's clock; when it starts (again) next - -1 not to. */
    long musicT, nextMusicAt;
    /** (Tests) times the song was started again (it stopped by itself, or a long battle went round). */
    public static int musicRestarts;
    /** (Tests) straight in (as if START were pressed); its song; whether its song was started. */
    public void testBegin() { if (phase == SETUP) begin(); }
    public String songForTest() { return song(); }
    public boolean musicTriedForTest() { return musicOn; }
    /** (Tests) Style of Lifes stopped with Esc. */
    public static int stopped;

    /** A rap battle / dance-off's backing song: its beat, first beat and length (for going round). False if it can't be read. */
    boolean songBeat() {
        String id = song();
        if (id == null || minecraft == null) return false;
        try {
            var res = minecraft.getResourceManager().getResource(XenoWarriors.id("rhythm/" + id + ".json"));
            if (res.isEmpty()) return false;
            JsonObject o;
            try (var r = res.get().openAsReader()) { o = JsonParser.parseReader(r).getAsJsonObject(); }
            double b = o.get("bpm").getAsDouble();
            if (b < 40 || b > 260) return false;
            beatMs = 60000.0 / b;
            bpm = (int) Math.round(b);
            songOffset = o.has("offset") ? o.get("offset").getAsLong() : 0;
            long len = o.get("length").getAsLong();
            loopMs = (long) (Math.floor((len - 300) / beatMs) * beatMs);   // (goes round a whole number of beats in: the beat carries on)
            if (loopMs < beatMs * 8) loopMs = -1;
            return true;
        } catch (Exception x) { XenoWarriors.LOGGER.warn("Rhythm song beat " + id, x); return false; }
    }

    /** The song plays (again), on the game's clock {@code at}. */
    void playSong(long at) {
        if (minecraft == null || song() == null) return;
        if (music != null) minecraft.getSoundManager().stop(music);
        music = new SimpleSoundInstance(XenoWarriors.id("rhythm." + song()), net.minecraft.sounds.SoundSource.MASTER, 1F, 1F,   // (Master: heard whatever the Jukebox / Music sliders are on)
                net.minecraft.util.RandomSource.create(), false, 0, net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        ours(music);
        musicT = at;
        nextMusicAt = loopMs > 0 ? at + loopMs : -1;
    }

    /** The song's chart: notes kept by how hard it is (the stronger the enemy, the more of them). False if it can't be read. */
    boolean songChart() {
        String id = song();
        if (id == null || minecraft == null) return false;
        try {
            var res = minecraft.getResourceManager().getResource(XenoWarriors.id("rhythm/" + id + ".json"));
            if (res.isEmpty()) return false;
            JsonObject o;
            try (var r = res.get().openAsReader()) { o = JsonParser.parseReader(r).getAsJsonObject(); }
            bpm = (int) Math.round(o.get("bpm").getAsDouble());
            beatMs = 60000.0 / o.get("bpm").getAsDouble();
            float keep = new float[]{0.55F, 0.4F, 0.28F, 0.15F, 0F}[Math.max(0, Math.min(4, m.level() - 1))];
            long lastT = -1;
            for (var el : o.getAsJsonArray("notes")) {
                var a = el.getAsJsonArray();
                long t = a.get(0).getAsLong();
                if (a.get(2).getAsFloat() < keep || t - lastT < 120) continue;   // (never two closer than a blink)
                notes.add(new Note(t, a.get(1).getAsInt(), true));
                lastT = t;
            }
            end = o.get("length").getAsLong();
            int loops = com.xenowarriors.game.Rhythm.loops(m.mode());
            if (loops > 1) {                                    // (the skill's tier: the song goes round again - on a beat, so the notes stay on it)
                long loop = (long) (Math.floor((end - 300) / beatMs) * beatMs);
                if (loop >= beatMs * 8) {
                    List<Note> once = new ArrayList<>(notes);
                    notes.clear();
                    for (int k = 0; k < loops; k++) for (Note n : once) if (k == loops - 1 || n.t < loop) notes.add(new Note(n.t + k * loop, n.lane, n.you));   // (the last time round plays out to the end)
                    end += (loops - 1) * loop;
                    loopMs = loop;
                }
            }
            return !notes.isEmpty();
        } catch (Exception x) { XenoWarriors.LOGGER.warn("Rhythm song chart " + id, x); notes.clear(); return false; }
    }

    /** The game's own sounds (its song, your notes): the only ones heard during a Style of Life (RhythmQuiet). */
    static final java.util.Set<net.minecraft.client.resources.sounds.SoundInstance> OURS = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    void ours(net.minecraft.client.resources.sounds.SoundInstance si) {
        if (minecraft == null) return;
        OURS.add(si);
        minecraft.getSoundManager().play(si);
    }

    /** A Style of Life (or its practice) going on: everything but its own sounds is muted. */
    public static boolean quiet() {
        return Minecraft.getInstance().screen instanceof RhythmScreen s && (s.phase == COUNT || s.phase == PLAY);   // (a rap battle / dance-off too: the song's heard)
    }

    void stopMusic() { if (music != null && minecraft != null) minecraft.getSoundManager().stop(music); music = null; }

    void tellNote(int kind) { if (fight()) ModNetwork.sendToServer(new com.xenowarriors.network.RhythmNotePacket(m.id(), kind)); }

    @Override protected void init() {
        clearWidgets();
        if (phase != SETUP) return;
        if (fight()) { begin(); return; }                       // (a fight: your saved keys, straight in)
        int cx = width / 2, y = height / 2 - 10;
        for (int i = 0; i < 4; i++) {
            int lane = i;
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal(LANE[i] + ": " + (assigning == i ? "press a key..." : keyName(keys[i]))), b -> { assigning = lane; init(); })
                    .bounds(cx - 160 + i * 80, y, 76, 20).build());
        }
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Arrow keys"), b -> { System.arraycopy(DEFAULT_KEYS, 0, keys, 0, 4); assigning = -1; init(); }).bounds(cx - 160, y + 26, 100, 20).build());
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("D F J K"), b -> { keys[0] = InputConstants.KEY_D; keys[1] = InputConstants.KEY_F; keys[2] = InputConstants.KEY_J; keys[3] = InputConstants.KEY_K; assigning = -1; init(); }).bounds(cx - 56, y + 26, 100, 20).build());
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("START"), b -> begin()).bounds(cx + 48, y + 26, 112, 20).build());
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Give up"), b -> finish(true)).bounds(cx - 40, y + 60, 80, 16).build());
    }

    void begin() {
        if (minecraft != null) { minecraft.getSoundManager().stop(); minecraft.getMusicManager().stopPlaying(); }   // (just the song and your notes from here)
        save(keys);
        assigning = -1;
        chart();
        int h = m.mode().indexOf("#t");
        if (h >= 0) {                                           // (joined someone's: turns about from the start)
            String tt = m.mode().substring(h + 2);
            int sl = tt.indexOf('/');
            try {
                teamIdx = Integer.parseInt(sl < 0 ? tt : tt.substring(0, sl));
                teamSize = sl < 0 ? 2 : Math.max(2, Math.min(8, Integer.parseInt(tt.substring(sl + 1))));
            } catch (NumberFormatException x) { teamIdx = 1; teamSize = 2; }
            if (teamIdx < 0 || teamIdx >= teamSize) teamIdx = teamSize - 1;
            partner = m.opponent();
            splitTurns(0);
        }
        phase = COUNT;
        start = Util.getMillis() + 2400;                        // (a count-in of 3)
        nextBeat = -4;
        init();
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean shouldCloseOnEsc() { return false; }    // (nothing gets you out mid-song: Give up is on the setup screen)

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (phase == SETUP) {
            if (assigning >= 0 && key != InputConstants.KEY_ESCAPE) {
                for (int i = 0; i < 4; i++) if (i != assigning && keys[i] == key) keys[i] = keys[assigning];   // (swap rather than doubling up)
                keys[assigning] = key; assigning = -1; init();
                return true;
            }
            return super.keyPressed(key, scan, mods) || true;
        }
        if (key == InputConstants.KEY_ESCAPE && fight() && (phase == PLAY || phase == COUNT) && !sent) { stopped++; finish(true); return true; }   // (Esc: the Style of Life stops here)
        if (phase == PLAY) for (int i = 0; i < 4; i++) if (keys[i] == key && !down[i]) { down[i] = true; press(i); }
        return true;                                            // (every other key: nothing)
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        for (int i = 0; i < 4; i++) if (keys[i] == key) down[i] = false;
        return true;
    }

    @Override public boolean mouseClicked(double x, double y, int b) { return phase == SETUP ? super.mouseClicked(x, y, b) : true; }
    @Override public boolean mouseScrolled(double x, double y, double d) { return true; }
    @Override public boolean charTyped(char c, int mods) { return true; }

    void press(int lane) {
        long t = now();
        litUntil[4 + lane] = t + 120;
        Note best = null;
        for (Note n : notes) {
            if (!n.you || n.lane != lane || n.hit || n.missed) continue;
            long dt = Math.abs(n.t - t);
            if (dt <= BAD && (best == null || dt < Math.abs(best.t - t))) best = n;
        }
        if (best == null) return;                               // (ghost tapping: no penalty)
        if (best.skull) { judgeSkull(best, true); return; }    // (a skull: you took the hit)
        if (best.karma) { judgeKarma(best, true); return; }    // (a Karma note: Karma back)
        best.hit = true;
        long dt = Math.abs(best.t - t);
        if (dt <= SICK) { sick++; score += 350; health = Math.min(100, health + 2.5F); judge = "SICK!!"; tellNote(3); }
        else if (dt <= GOOD) { good++; score += 200; health = Math.min(100, health + 1.5F); judge = "Good"; tellNote(2); }
        else { bad++; score += 50; health = Math.min(100, health + 0.3F); judge = "Bad"; tellNote(1); }
        hitsJudged++; combo++; maxCombo = Math.max(maxCombo, combo); judgeAt = t;
        sound(true, lane);
    }

    void sound(boolean you, int lane) {
        if (minecraft == null) return;
        boolean rap = !m.mode().startsWith("dance");
        SoundEvent s = you ? (rap ? SoundEvents.NOTE_BLOCK_BIT.get() : SoundEvents.NOTE_BLOCK_FLUTE.get()) : (rap ? SoundEvents.NOTE_BLOCK_BASS.get() : SoundEvents.NOTE_BLOCK_CHIME.get());
        float[] pitch = {0.7F, 0.84F, 1.06F, 1.26F};
        ours(SimpleSoundInstance.forUI(s, pitch[lane], song() != null ? 0.3F : 0.6F));   // (softer over a song: the music's what you hear)
    }

    @Override
    public void tick() {
        if (phase == COUNT && Util.getMillis() >= start) phase = PLAY;
        if (phase == DONE && closeIn > 0 && --closeIn == 0) onClose();
    }
    int closeIn = -1;

    void update() {
        if (phase != PLAY && phase != COUNT) return;
        long t = now();
        double beat = beatMs > 0 ? beatMs : 60000.0 / bpm;
        if (song() != null && !musicOn && t >= 0 && minecraft != null) {   // (the song starts on the count's last beat: its notes are on its beat)
            musicOn = true;
            playSong(0);
        }
        if (musicOn && !songLost && minecraft != null && t < end - 1000) {
            double bt = beatMs > 0 ? beatMs : beat;
            boolean gone = music == null || t - musicT > 1500 && !minecraft.getSoundManager().isActive(music);
            if (gone) {                                         // (it stopped by itself - something cut it off: back in on the next beat)
                long nb = (long) (Math.ceil((t + 1) / bt) * bt);
                if (nextMusicAt < t || nextMusicAt > nb) nextMusicAt = nb;
            }
            if (nextMusicAt >= 0 && t >= nextMusicAt) {
                if (gone && restartsLeft-- <= 0) { songLost = true; nextMusicAt = -1; }   // (it won't stay on: the beat keeps time instead)
                else { musicRestarts++; playSong(nextMusicAt); }
            }
        }
        while (t >= (nextBeat + 2) * beat) {                    // the beat: a hat every beat, a kick on 1 and 3
            if (minecraft != null && nextBeat >= -2 && (song() == null || t < 0 || songLost)) {
                ours(SimpleSoundInstance.forUI(nextBeat % 2 == 0 ? SoundEvents.NOTE_BLOCK_BASEDRUM.get() : SoundEvents.NOTE_BLOCK_HAT.get(), 1F, 0.45F));
            }
            nextBeat++;
        }
        if (phase != PLAY) return;
        if (!fight() && turnLen > 0 && t >= turnFrom) {                     // (whose turn: shown on you both - a mic up or arms crossed)
            int who = ((long) ((t - turnFrom) / turnLen)) % 2 == 1 ? 7 : 8;
            if (who != toldTurn) { toldTurn = who; ModNetwork.sendToServer(new com.xenowarriors.network.RhythmNotePacket(m.id(), who)); }
        }
        for (Note n : notes) {
            if (!n.you) {
                if (!n.played && t >= n.t) { n.played = true; litUntil[n.lane] = t + 120; sound(false, n.lane); if (teamIdx >= 0) tellNote(6); }   // (teamed: your partner's note - a bot partner hits with it)
                continue;
            }
            if (n.skull) { if (!n.hit && !n.missed && t > n.t + BAD) judgeSkull(n, false); if (phase != PLAY) return; continue; }   // (let it pass: dodged)
            if (n.karma) { if (!n.hit && !n.missed && t > n.t + BAD) judgeKarma(n, false); continue; }                              // (let by: nothing lost)
            if (!n.hit && !n.missed && t > n.t + BAD) {
                n.missed = true; miss++; combo = 0; hitsJudged++; tellNote(0);
                health -= 4F + m.level() * 0.8F; judge = "Miss"; judgeAt = t;
                if (health <= 0) { health = 0; failed = true; finish(false); return; }
            }
        }
        if (t > end) finish(false);
    }

    int accuracy() {
        int n = sick + good + bad + miss;
        return n == 0 ? 0 : Math.round(1000F * (sick + good * 0.66F + bad * 0.33F) / n);
    }

    /** Over: the result goes to the server, the results show for a few seconds, then the screen closes. */
    void finish(boolean quit) {
        if (sent) return;
        sent = true;
        int acc = accuracy();
        won = !quit && !failed && acc >= 550 + m.level() * 30;
        phase = DONE; closeIn = 80;
        lastScore = score;
        ModNetwork.sendToServer(new RhythmResultPacket(m.id(), won, score, acc, quit));
        if (m.mode().startsWith("fight")) {                    // (a Style of Life in a fight: no results screen holding you still - a line says how it went, and you're free)
            if (minecraft != null && minecraft.player != null && !quit)
                minecraft.player.displayClientMessage(Component.literal((won ? "Style of Life - YOU WIN!" : failed ? "Style of Life - out of health" : "Style of Life - you lost")
                        + "  Score " + score + "  -  " + acc / 10 + "." + acc % 10 + "% accuracy").withStyle(won ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.RED), true);
            onClose();
            return;
        }
        init();
        if (quit) onClose();
    }

    @Override
    public void removed() {
        if (parked) { super.removed(); return; }                // (a world change mid-song - a Room, a portal: it comes back after)
        stopMusic();
        forfeit();
        super.removed();
    }

    /** Closed some other way: a loss. */
    void forfeit() { if (!sent) { sent = true; ModNetwork.sendToServer(new RhythmResultPacket(m.id(), false, score, accuracy(), true)); } }

    /** Put aside while the world changed under you (see RhythmQuiet): the song goes on where it was. */
    boolean parked;
    /** The song was cut off by the world change: the beat keeps time instead. */
    boolean songLost;
    /** A rap battle / dance-off: when the first turn starts and how long each lasts (theirs, yours, theirs...); the last told to the server (7 yours, 8 theirs). */
    long turnFrom; double turnLen; int toldTurn;
    /** Times the song may be started again after something cut it off. */
    int restartsLeft = 4;

    /** Mid-song (counting in or playing)? */
    boolean live() { return fight() && !sent && (phase == COUNT || phase == PLAY); }

    void resume() {
        parked = false;
        if (music != null && minecraft != null && !minecraft.getSoundManager().isActive(music)) { minecraft.getSoundManager().stop(music); music = null; }   // (cut off by the world change: back in on the next beat - update())
    }

    // ------------------------------------------------------------------ drawing

    static final String[] ARROW = {"...k...", "..kk...", ".kkkkkk", "kkkkkkk", ".kkkkkk", "..kk...", "...k..."};   // (pointing left)

    /** An arrow (lane 0 left, 1 down, 2 up, 3 right), centred on x, y. */
    static void arrow(GuiGraphics g, int lane, int cx, int cy, int s, int col, int edge) {
        for (int pass = 0; pass < 2; pass++) {
            for (int r = 0; r < 7; r++) for (int c = 0; c < 7; c++) {
                if (ARROW[r].charAt(c) != 'k') continue;
                int x = c - 3, y = r - 3, X, Y;
                switch (lane) { case 0 -> { X = x; Y = y; } case 3 -> { X = -x; Y = y; } case 1 -> { X = y; Y = -x; } default -> { X = y; Y = x; } }
                int px = cx + X * s - s / 2, py = cy + Y * s - s / 2;
                if (pass == 0) g.fill(px - 1, py - 1, px + s + 1, py + s + 1, edge);
                else g.fill(px, py, px + s, py + s, col);
            }
        }
    }

    /** A Karma note: a gold diamond with a white heart of light - hit it. */
    static void karmaIcon(GuiGraphics g, int cx, int cy, int s) {
        int r = s * 3;
        for (int dy = -r; dy <= r; dy++) {
            int w = r - Math.abs(dy);
            g.fill(cx - w - 1, cy + dy, cx + w + 1, cy + dy + 1, 0xFF8A5A00);
            if (w > 0) g.fill(cx - w, cy + dy, cx + w, cy + dy + 1, Math.abs(dy) < r / 3 && w > r / 2 ? 0xFFFFF6C8 : 0xFFFFC830);
        }
    }

    static final String[] SKULL = {".kkkkk.", "kkkkkkk", "k..k..k", "k..k..k", "kkk.kkk", ".kkkkk.", ".k.k.k."};

    /** A skull note: a white skull with a red edge, centred on x, y - don't hit it. */
    static void skullIcon(GuiGraphics g, int cx, int cy, int s) {
        for (int pass = 0; pass < 2; pass++)
            for (int r = 0; r < 7; r++) for (int c = 0; c < 7; c++) {
                if (SKULL[r].charAt(c) != 'k') continue;
                int px = cx + (c - 3) * s - s / 2, py = cy + (r - 3) * s - s / 2;
                if (pass == 0) g.fill(px - 1, py - 1, px + s + 1, py + s + 1, 0xFFB01010);
                else g.fill(px, py, px + s, py + s, 0xFFF2F2F2);
            }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        update();
        g.fill(0, 0, width, height, fight() ? 0x50101018 : 0xE0101018);   // (a fight: you can still see what's going on)
        int s = Math.max(3, Math.min(5, height / 90)), gap = s * 10;
        int recY = 36;
        if (phase == SETUP) {
            g.drawCenteredString(font, (m.mode().startsWith("dance") ? "DANCE-OFF" : "RAP BATTLE") + " vs " + m.opponent(), width / 2, height / 2 - 70, 0xFFE070);
            g.drawCenteredString(font, "Pick your four keys (click a lane, then press a key) - they're remembered for next time.", width / 2, height / 2 - 52, 0xC8C8D0);
            g.drawCenteredString(font, "Hit each arrow as it reaches the top. " + m.opponent() + " raps first - then it's your turn.", width / 2, height / 2 - 40, 0x9AA0B0);
            for (int i = 0; i < 4; i++) arrow(g, i, width / 2 - 122 + i * 80, height / 2 - 22, 2, LANE_COLOR[i], 0xFF000000);
            super.render(g, mx, my, pt);
            return;
        }
        long t = phase == COUNT ? Util.getMillis() - start : now();
        double speed = 0.32 + 0.04 * m.level();                 // (pixels per millisecond)
        int[] cx = {width / 4, width * 3 / 4};
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 4; i++) {                       // the receptors
                int x = cx[side] - gap * 3 / 2 + i * gap;
                boolean lit = litUntil[side * 4 + i] > t || (side == 1 && down[i]);
                arrow(g, i, x, recY, s, lit ? LANE_COLOR[i] : 0xFF55556A, 0xFF000000);
            }
        }
        for (Note n : notes) {                                  // the notes, scrolling up
            if (n.hit || (!n.you && n.played)) continue;
            int y = (int) (recY + (n.t - t) * speed);
            if (y < -20 || y > height + 20) continue;
            int side = n.you ? 1 : 0;
            int x = cx[side] - gap * 3 / 2 + n.lane * gap;
            if (n.skull) { if (!n.missed) skullIcon(g, x, y, s); continue; }
            if (n.karma) { if (!n.missed) karmaIcon(g, x, y, s); continue; }
            arrow(g, n.lane, x, y, s, n.missed ? 0xFF404048 : LANE_COLOR[n.lane], 0xFF000000);
        }
        // names, health, score
        g.drawCenteredString(font, oppName(t), cx[0], height - 30, 0xFFFFFF);
        g.drawCenteredString(font, "You", cx[1], height - 30, 0xFFFFFF);
        int bw = Math.min(300, width / 2), bx = width / 2 - bw / 2, by = height - 16;
        g.fill(bx - 1, by - 1, bx + bw + 1, by + 7, 0xFF000000);
        int split = bx + Math.round(bw * (1 - health / 100F));
        g.fill(bx, by, split, by + 6, 0xFFE04040);
        g.fill(split, by, bx + bw, by + 6, 0xFF40E060);
        g.drawCenteredString(font, "Score " + score + "   Combo " + combo + "   Accuracy " + accuracy() / 10 + "." + accuracy() % 10 + "%   Misses " + miss, width / 2, height - 44, 0xE0E0E8);
        if (fight() && (phase == PLAY || phase == COUNT)) g.drawString(font, "Esc: stop", 6, height - 14, 0x8890A0, false);
        if (phase == COUNT) {
            long left = -t;
            g.drawCenteredString(font, left > 1600 ? "3" : left > 800 ? "2" : "1", width / 2, height / 2, 0xFFE070);
        } else if (phase == PLAY && t - judgeAt < 500 && !judge.isEmpty()) {
            g.drawCenteredString(font, judge + (combo > 2 ? "  x" + combo : ""), cx[1], recY + gap + 20,
                    judge.startsWith("S") ? 0x60FFFF : judge.equals("Good") || judge.startsWith("Dodged") ? 0x60FF60 : judge.equals("Bad") ? 0xFFC040 : 0xFF5050);
        }
        if (phase == PLAY) {                                    // whose turn
            boolean yours = false;
            long at = t;
            for (Note n : notes) if (n.t > t - 200) { yours = n.you; at = n.t; break; }
            g.drawCenteredString(font, yours ? "YOUR TURN!" : oppName(at) + "'s turn...", width / 2, recY + 4, yours ? 0x60FF60 : 0xA0A0B0);
        }
        if (phase == DONE) {
            g.fill(width / 2 - 120, height / 2 - 34, width / 2 + 120, height / 2 + 34, 0xF0141420);
            g.drawCenteredString(font, won ? "YOU WIN!" : failed ? "YOU LOST - out of health" : "YOU LOST", width / 2, height / 2 - 24, won ? 0x60FF60 : 0xFF6060);
            g.drawCenteredString(font, "Score " + score + "  -  " + accuracy() / 10 + "." + accuracy() % 10 + "% accuracy", width / 2, height / 2 - 8, 0xFFFFFF);
            g.drawCenteredString(font, "Sick " + sick + "  Good " + good + "  Bad " + bad + "  Miss " + miss + "  (best combo " + maxCombo + ")", width / 2, height / 2 + 8, 0xC0C0C8);
        }
    }

    /** (Tests) plays the whole song perfectly - every one of your notes hit dead on. */
    public void autoplayForTest() {
        if (phase == SETUP) begin();
        start = Util.getMillis() - 1;
        phase = PLAY;
        for (Note n : notes) if (n.you && !n.skull && !n.karma) { n.hit = true; sick++; score += 350; hitsJudged++; combo++; }
        maxCombo = combo;
        end = 0;
    }
    public int phaseForTest() { return phase; }
    /** (Tests) teamed up: whose turns are yours (-1 not), and how many of the notes are your partner's. */
    public int teamForTest() { return teamIdx; }
    public int teamSizeForTest() { return teamIdx < 0 ? 0 : teamSize; }
    public int partnerNotesForTest() { int k = 0; for (Note n : notes) if (!n.you) k++; return k; }
    /** (Tests) skull notes waiting; hit the next one / let it pass. */
    public int karmaForTest() { int k = 0; for (Note n : notes) if (n.karma && !n.hit && !n.missed) k++; return k; }
    public boolean karmaHitForTest() { for (Note n : notes) if (n.karma && !n.hit && !n.missed) { judgeKarma(n, true); return true; } return false; }
    public int skullsForTest() { int k = 0; for (Note n : notes) if (n.skull && !n.hit && !n.missed) k++; return k; }
    public boolean skullForTest(boolean hit) { for (Note n : notes) if (n.skull && !n.hit && !n.missed) { judgeSkull(n, hit); return true; } return false; }
}
