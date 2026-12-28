package com.xenowarriors.story;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.StoryDialoguePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Side missions: talk to someone you've met at a story hub and they ask for a hand. Out in your own world, their kind of
 * trouble shows up around you (more for a bigger party); beat it all and your bond with them grows - the way a full
 * party of 4 (no room for bots) grows bonds. Each one once: done, it's marked completed (the phone ticks it off) and
 * isn't offered again. Some characters have more than one: their own mission (played as them), or - Garry and Stevie -
 * rap battle practice (the rhythm game: win its rounds).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StorySides {
    private StorySides() {}

    public static final String TAG = "xw_story_side";
    static final long COOLDOWN = 24000L, TIME_LIMIT = 20L * 60 * 10;

    static final class Side {
        final UUID host; final StoryDefs.Side def; final List<UUID> members = new ArrayList<>(); final Set<UUID> alive = new HashSet<>();
        int total, killed, spawned; long until;
        /** Its arena in the side missions' own map (-1: none). */
        int slot = -1;
        Side(UUID host, StoryDefs.Side def) { this.host = host; this.def = def; }
    }

    private static final Map<UUID, Side> SIDES = new HashMap<>();
    private static final Map<UUID, UUID> MEMBER = new HashMap<>();

    private static Side sideOf(Player p) { UUID h = MEMBER.get(p.getUUID()); return h == null ? null : SIDES.get(h); }

    /** On a side mission right now. */
    public static boolean inSide(Player p) { return sideOf(p) != null; }

    /** On a side mission that's played as its character: they're switched to them, and stay them until it's over. */
    public static boolean forcedAs(Player p) { Side s = sideOf(p); return s != null && s.def.as(); }

    /** (Tests) players switched to a side mission's character. */
    public static int asLent;

    /** Game ticks until this character's side mission can be taken again (0: now). */
    public static long readyIn(Player p, String ch) {
        long t = Story.root(p).getCompound("sideCd").getLong(ch) - p.level().getGameTime();
        return Math.max(0, t);
    }

    public static String objective(Player p) {
        Side s = sideOf(p);
        return s == null ? null : s.def.rap() ? "Rap practice - " + s.def.title() + ": rounds won " + s.killed + "/" + s.total : "Side mission - " + s.def.title() + ": " + s.killed + "/" + s.total;
    }

    /** A character's side missions (their usual one, their own - played as them - and rap practice), in that order. */
    static List<StoryDefs.Side> sidesOf(String ch) {
        List<StoryDefs.Side> l = new ArrayList<>();
        for (String id : new String[]{ch, ch + ":as", ch + ":rap"}) { StoryDefs.Side d = StoryDefs.SIDES.get(id); if (d != null) l.add(d); }
        return l;
    }

    /** What a side mission is, in a line. */
    static String describe(StoryDefs.Side d) {
        String name = CharacterType.byId(d.ch()).getDisplayName().getString();
        if (d.rap()) return "Rap practice: " + d.title() + " - win " + d.n() + " rap battles against " + name + " (the rhythm game).";
        if (d.as()) return "Their own mission: " + d.title() + " - you (and everyone with you) play as " + name + ".";
        return "Side mission: " + d.title() + " - beat " + d.n() + " " + what(d.e()) + " in " + place(d.e()) + ".";
    }

    private static void send(ServerPlayer p, List<StoryDefs.Line> lines, String ctx, List<String> choices) {
        CompoundTag t = new CompoundTag();
        ListTag ls = new ListTag();
        boolean sky = com.xenowarriors.character.Race.of(p).skylanderKind();
        for (int i = 0; i < lines.size(); i++) {
            CompoundTag c = StoryRun.lineTag(lines.get(i), 1, sky, com.xenowarriors.you.You.name(p));
            if (i == lines.size() - 1 && choices != null) {
                ListTag ch = new ListTag();
                for (String o : choices) ch.add(net.minecraft.nbt.StringTag.valueOf(o));
                c.put("choice", ch);
            }
            ls.add(c);
        }
        t.put("lines", ls);
        t.putString("ctx", ctx);
        t.putBoolean("host", true);
        ModNetwork.sendToPlayer(new StoryDialoguePacket(t), p);
    }

    private static StoryDefs.Line line(String s, String t) { return new StoryDefs.Line(s, null, t, Map.of(), null, null, List.of()); }

    /** (Tests) as if they right-clicked this person at the hub. */
    public static void talkForTest(ServerPlayer p, String ch) { talk(p, ch); }

    /** Asked from a bot's menu: your bot gives you its next side mission, like at a hub (story or not, finished or not). */
    public static void askBot(ServerPlayer p, com.xenowarriors.bot.PartyBotEntity b) {
        String ch = b.character().getId();
        if (StoryDefs.SIDES.get(ch) == null) {
            p.displayClientMessage(Component.empty().append(b.label()).append(" has no side missions to give.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (StoryRun.inRun(p)) { p.displayClientMessage(Component.literal("Finish your story mission first.").withStyle(ChatFormatting.GRAY), true); return; }
        talk(p, ch);
    }

    /** Talked to at home in the Recarnet (recarnet.Residents): what they've got for you, as at a hub - else just something they say. */
    public static void talkAtHome(ServerPlayer p, String ch, String says) {
        boolean known = !Story.active(p) || Story.finished(p) || Story.met(p, ch) || Story.unlocked(p).contains(ch);
        boolean more = false;
        for (StoryDefs.Side x : sidesOf(ch)) if (!doneOnce(p, x.id())) more = true;
        if (known && !StoryRun.inRun(p) && sideOf(p) == null && (more || Episodes.offer(p, ch) != null)) { p.displayClientMessage(Component.literal("\"" + says + "\""), true); talk(p, ch); }
        else send(p, List.of(line(ch, says)), "side:end", null);
    }

    /** Right-clicked someone at a hub. */
    static void talk(ServerPlayer p, String ch) {
        if (ch.equals("fox_girl") && FoxGirlFarm.here(p) && !FARM_USUAL.remove(p.getUUID())) {   // (Kusini's Farm, at Mikiko's hub: her farm first)
            List<String> kinds = new ArrayList<>(List.of("kf_usual")), labels = new ArrayList<>(List.of("Something else"));
            List<StoryDefs.Line> l = new ArrayList<>();
            FoxGirlFarm.talk(p, kinds, labels, l);
            labels.add("Not now");
            offer(p, ch, l, kinds, labels);
            return;
        }
        List<StoryDefs.Side> all = sidesOf(ch), open = new ArrayList<>();
        for (StoryDefs.Side x : all) if (!doneOnce(p, x.id())) open.add(x);
        CharacterType t = CharacterType.byId(ch);
        String name = t.getDisplayName().getString();
        int bond = Story.bond(p, t), need = Story.need(t);
        String status = Story.playable(p, t) ? name + " is playable." : "Bond " + bond + "/" + need + " to play " + name + ".";
        boolean race = canRace(p, ch);
        long topWait = StoryRaces.racer(ch) ? StoryRaces.topWait(p, ch) : 0;
        if (topWait > 0) status += " (Race rematch in " + (topWait / 1200 + 1) + " min.)";
        String epi = Episodes.offer(p, ch);                                       // (their episode's open: ask them about it)
        if (epi != null && sideOf(p) == null && (all.isEmpty() || open.isEmpty()) && !race) {
            offer(p, ch, List.of(line(ch, "Hey. You got a minute? There's something I want to do."), line("narrator", epi + " " + status)), List.of("ep"), List.of("Play their episode", "Not now"));
            return;
        }
        if (all.isEmpty()) {
            if (race) { offer(p, ch, List.of(line(ch, "Hey. ...You look fast. Wanna race?"), line("narrator", status)), List.of("race"), List.of(raceLabel(p, ch, name), "Not now")); return; }
            send(p, List.of(line(ch, "Hey."), line("narrator", status)), "side:" + ch, null); return;
        }
        if (sideOf(p) != null) { send(p, List.of(line(ch, "You're already helping someone. Finish that first."), line("narrator", status)), "side:" + ch, null); return; }
        if (open.isEmpty()) {                                                      // (every one of theirs done: completed - none come round again)
            if (race) { offer(p, ch, List.of(line(ch, "Thanks for everything. Nothing else I need... but I'll race you."), line("narrator", status + " (their side missions: all done)")),
                    List.of("race"), List.of(raceLabel(p, ch, name), "Not now")); return; }
            send(p, List.of(line(ch, "Thanks for everything you did for me."), line("narrator", status + " (their side missions: all done)")), "side:" + ch, null); return;
        }
        StoryDefs.Side d = open.get(0);
        List<StoryDefs.Line> l = new ArrayList<>(d.start());
        l.add(line("narrator", describe(d) + " " + status));
        List<String> kinds = new ArrayList<>(List.of("go:" + d.id())), labels = new ArrayList<>(List.of((d.rap() ? "Practise (" : d.as() ? "Play as " + name + " (" : "Accept (") + d.title() + ")"));
        for (StoryDefs.Side x : open.subList(1, open.size())) {                   // (the others they have for you)
            l.add(line("narrator", "Or - " + describe(x)));
            kinds.add("go:" + x.id()); labels.add((x.rap() ? "Practise (" : x.as() ? "Play as " + name + " (" : "Accept (") + x.title() + ")");
        }
        if (race) { kinds.add("race"); labels.add(raceLabel(p, ch, name)); }
        if (epi != null) { l.add(line("narrator", "Or - " + epi)); kinds.add("ep"); labels.add("Play their episode"); }
        labels.add("Not now");
        offer(p, ch, l, kinds, labels);
    }

    /** "Race Rhalix (Level 3/10)". */
    static String raceLabel(ServerPlayer p, String ch, String name) {
        int lv = StoryRaces.nextLevel(p, ch);
        return "Race " + name + " (Level " + lv + "/" + StoryRaces.LEVELS + (StoryRaces.beaten(p, ch) >= StoryRaces.LEVELS ? ", rematch" : "") + ")";
    }

    /** Picked "Something else" from Fox Girl's farm choices: her usual talk next. */
    private static final Set<UUID> FARM_USUAL = new HashSet<>();

    /** What each choice they were offered does ("side", "race"; the last is always "not now"). */
    private static final Map<UUID, List<String>> OFFERED = new HashMap<>();

    private static void offer(ServerPlayer p, String ch, List<StoryDefs.Line> l, List<String> kinds, List<String> choices) {
        OFFERED.put(p.getUUID(), kinds);
        send(p, l, "side:" + ch, choices);
    }

    /** Every storyline's racers can be raced from its hub (once you've met them, and not as yourself). */
    static boolean canRace(ServerPlayer p, String ch) {
        if (!StoryRaces.racer(ch) || StoryRaces.busy(p)) return false;
        StoryRun.Run r = StoryRun.runOf(p);
        if (r == null || !r.hub || !StoryRaces.racesIn(r.path, ch)) return false;
        if (com.xenowarriors.character.ModCapabilities.getType(p).getId().equals(ch)) return false;
        if (StoryRaces.topWait(p, ch) > 0) return false;                         // (the top level: a rematch only every 10 minutes)
        return Story.met(p, ch);
    }

    /** (Tests) rematches offered, and taken. */
    public static int rematchOffers, rematches, rematchWaits;
    private static final Map<UUID, List<UUID>> REMATCH_PARTY = new HashMap<>();

    /**
     * After a hub race: the racer asks if you want to go again - the next level after a win (the same one after a loss)
     * - straight away, so there's no warping back to the hub for every level. The top level's rematch wait: they just say when.
     */
    public static void offerRematch(ServerPlayer p, String ch, String path, boolean won, List<UUID> party) {
        if (!StoryRaces.racer(ch) || StoryRaces.busy(p) || StoryRun.inRun(p) || sideOf(p) != null) return;
        String name = CharacterType.byId(ch).getDisplayName().getString();
        long wait = StoryRaces.topWait(p, ch);
        int lv = StoryRaces.nextLevel(p, ch);
        if (wait > 0) {
            rematchWaits++;
            send(p, List.of(line(ch, (won ? "You got me at my best! " : "") + "Rematch at my top level? Give me " + Math.max(1, (wait + 1199) / 1200) + " minute" + (wait > 1200 ? "s" : "") + " - then find me again.")), "rerace:end", null);
            return;
        }
        rematchOffers++;
        REMATCH_PARTY.put(p.getUUID(), party);
        String say = won ? "Nice race! Ready for Level " + lv + "? I'll be faster this time."
                : "Want a rematch? Level " + lv + " - right now, if you're up for it.";
        send(p, List.of(line(ch, say)), "rerace:" + ch + "|" + path, List.of("Race " + name + " (Level " + lv + "/" + StoryRaces.LEVELS + ")", "Not now"));
    }

    /** The answer to a rematch (StoryRun.dialogueDone with a "rerace:" context). */
    public static void rematchDone(ServerPlayer p, String ctx, int choice) {
        List<UUID> party = REMATCH_PARTY.remove(p.getUUID());
        String rest = ctx.substring(7);
        if (choice != 0 || rest.equals("end") || !rest.contains("|")) return;
        String ch = rest.substring(0, rest.indexOf('|')), path = rest.substring(rest.indexOf('|') + 1);
        if (!StoryRaces.racer(ch) || StoryRaces.busy(p) || StoryRun.inRun(p) || sideOf(p) != null || StoryRaces.topWait(p, ch) > 0) return;
        if (com.xenowarriors.character.ModCapabilities.getType(p).getId().equals(ch)) return;
        List<ServerPlayer> ps = new ArrayList<>();
        ps.add(p);
        if (party != null) for (UUID id : party) {                                   // (who raced last time and is still free and close by)
            ServerPlayer m = p.server.getPlayerList().getPlayer(id);
            if (m != null && m != p && !StoryRaces.busy(m) && !StoryRun.inRun(m) && sideOf(m) == null && m.level() == p.level() && m.distanceTo(p) < 64) ps.add(m);
        }
        rematches++;
        StoryRaces.race(p, ch, ps, path);
    }

    /** Where the side mission's arena is (its own map, themed for the trouble). */
    static String place(String e) {
        return switch (SideArenas.theme(e)) {
            case "street" -> "a city street"; case "facility" -> "a Government facility"; case "forest" -> "a dark forest";
            case "sky" -> "a floating sky island"; case "ruins" -> "the ruins"; case "crystal" -> "a crystal cave"; default -> "a training yard";
        };
    }

    static String what(String e) {
        return switch (e) {
            case "sky_hater" -> "Sky Haters"; case "gang" -> "gang members"; case "corrupted_soul" -> "Corrupted Souls"; case "gov" -> "Government agents";
            case "gov_elite" -> "Government elites"; case "sr" -> "SR members"; case "knight", "skylander" -> "knights"; case "dummy" -> "targets";
            case "dark_possessed" -> "possessed"; case "elementalist" -> "Elementalists"; case "vessel" -> "Vessels"; default -> e;
        };
    }

    static void dialogueDone(ServerPlayer p, String ctx, int choice) {
        String ch = ctx.substring(5);
        if (ch.equals("end")) return;
        List<String> kinds = OFFERED.remove(p.getUUID());
        String kind = kinds == null ? (choice == 0 ? "side" : "no") : choice >= 0 && choice < kinds.size() ? kinds.get(choice) : "no";
        if ((kind.equals("race") || kind.equals("side") || kind.startsWith("go:")) && com.xenowarriors.modes.Travel.why(p) != null) {   // (somewhere that holds you - Aurora City, a Room...)
            p.displayClientMessage(net.minecraft.network.chat.Component.literal(com.xenowarriors.modes.Travel.why(p)).withStyle(net.minecraft.ChatFormatting.RED), true);
            return;
        }
        if (kind.equals("ep")) {
            StoryRun.Run hub = StoryRun.runOf(p);
            if (hub != null) StoryRun.close(p.server, hub, null);                  // (out of the hub first)
            Episodes.start(p, ch);
            return;
        }
        if (kind.equals("race")) {
            if (!canRace(p, ch) || sideOf(p) != null) return;
            StoryRun.Run hub = StoryRun.runOf(p);
            String path = hub == null ? "mikiko" : hub.path;
            List<ServerPlayer> ps = new ArrayList<>();
            if (hub != null) { ps.addAll(StoryRun.players(p.server, hub)); StoryRun.close(p.server, hub, null); }
            if (!ps.contains(p)) ps.add(p);
            StoryRaces.race(p, ch, ps, path);
            return;
        }
        if (kind.startsWith("kf_")) {                                              // (Kusini's Farm)
            if (kind.equals("kf_usual")) { FARM_USUAL.add(p.getUUID()); talk(p, ch); }
            else FoxGirlFarm.choose(p, kind);
            return;
        }
        if (kind.startsWith("go:")) {
            String id = kind.substring(3);
            StoryDefs.Side x = StoryDefs.SIDES.get(id);
            List<StoryDefs.Side> open = new ArrayList<>();
            for (StoryDefs.Side y : sidesOf(ch)) if (!doneOnce(p, y.id())) open.add(y);
            boolean first = !open.isEmpty() && open.get(0).id().equals(id);           // (its own lines were the ones they just heard)
            if (x != null && start(p, id) && !first && !x.rap()) send(p, x.start(), "side:end", null);
            return;
        }
        if (!kind.equals("side")) return;
        start(p, ch);
    }

    /** Starts this character's side mission for the player (and whoever's in their hub with them). */
    static boolean start(ServerPlayer p, String id) {
        StoryDefs.Side d = StoryDefs.SIDES.get(id);
        if (d == null || sideOf(p) != null || doneOnce(p, id)) return false;
        if (d.rap()) return startRap(p, d);
        String ch = d.ch();
        // the whole party comes along: out of the hub, back into the world
        StoryRun.Run r = StoryRun.runOf(p);
        List<ServerPlayer> ps = new ArrayList<>();
        if (r != null) { ps.addAll(StoryRun.players(p.server, r)); StoryRun.close(p.server, r, null); }
        if (!ps.contains(p)) ps.add(p);
        Side s = new Side(p.getUUID(), d);
        for (ServerPlayer m : ps) { s.members.add(m.getUUID()); MEMBER.put(m.getUUID(), s.host); }
        if (d.as()) {                                                              // their own mission: everyone plays them for it
            CharacterType t = CharacterType.byId(ch);
            for (ServerPlayer m : ps) { StoryRun.lendAs(m, t, "This side mission is theirs"); asLent++; }
        }
        s.total = d.n() + 2 * (ps.size() - 1);
        s.until = p.level().getGameTime() + TIME_LIMIT;
        SIDES.put(s.host, s);
        // its own map: a themed arena, the party taken there (their bots follow), back where they were after
        ServerLevel arena = SideArenas.level(p.server);
        if (arena != null) {
            s.slot = SideArenas.take();
            SideArenas.build(arena, s.slot, SideArenas.theme(d.e()));
            for (int i = 0; i < ps.size(); i++) SideArenas.enter(ps.get(i), s.slot, i);
        }
        for (ServerPlayer m : ps) {
            m.sendSystemMessage(Component.literal("Side mission: " + d.title() + " (" + CharacterType.byId(ch).getDisplayName().getString() + ") - " + s.total + " " + what(d.e()) + " in " + place(d.e()) + ". 10 minutes.").withStyle(ChatFormatting.AQUA));
            Story.sync(m);
        }
        return true;
    }

    // ------------------------------------------------------------------ rap battle practice (Garry, Stevie)

    /** (Tests) rap practice rounds played, won. */
    public static int rapRounds, rapWins;
    /** (Tests) every round of rap practice won at once (no rhythm game shown). */
    public static boolean testRapWin;

    /** Rap practice: you, right where you are, round after round against them - win them all and it's done; lose one and try again later. */
    static boolean startRap(ServerPlayer p, StoryDefs.Side d) {
        if (com.xenowarriors.game.Rhythm.busy(p)) { p.displayClientMessage(Component.literal("You're already in a rhythm game").withStyle(ChatFormatting.RED), true); return false; }
        Side s = new Side(p.getUUID(), d);
        s.members.add(p.getUUID());
        MEMBER.put(p.getUUID(), s.host);
        s.total = d.n();
        s.until = p.level().getGameTime() + TIME_LIMIT;
        SIDES.put(s.host, s);
        p.sendSystemMessage(Component.literal("Rap practice: " + d.title() + " (" + CharacterType.byId(d.ch()).getDisplayName().getString() + ") - win " + s.total + " rap battles.").withStyle(ChatFormatting.AQUA));
        Story.sync(p);
        rapRound(p, s);
        return true;
    }

    private static void rapRound(ServerPlayer p, Side s) {
        if (SIDES.get(s.host) != s) return;
        rapRounds++;
        if (testRapWin) { rapDone(p, s, true); return; }
        CharacterType t = CharacterType.byId(s.def.ch());
        int lv = net.minecraft.util.Mth.clamp(2 + s.killed, 1, 5);                // (each round a little harder)
        boolean ok = com.xenowarriors.game.Rhythm.start(p, "rap", lv, t.getDisplayName().getString(), s.def.ch(), p.getRandom().nextLong(), r -> rapDone(p, s, r.won()));
        if (!ok) end(p.server, s, false);
    }

    private static void rapDone(ServerPlayer p, Side s, boolean won) {
        if (SIDES.get(s.host) != s) return;
        String name = CharacterType.byId(s.def.ch()).getDisplayName().getString();
        if (!won) {
            p.sendSystemMessage(Component.literal(name + " takes that round - practise again any time.").withStyle(ChatFormatting.GRAY));
            end(p.server, s, false);
            return;
        }
        rapWins++;
        s.killed++;
        if (s.killed >= s.total) { end(p.server, s, true); return; }
        p.sendSystemMessage(Component.literal("Round " + s.killed + " to you! Next round - " + name + "'s turning it up...").withStyle(ChatFormatting.AQUA));
        if (testRapWin) { rapRound(p, s); return; }
        com.xenowarriors.skill.ServerScheduler.later(40, () -> { if (!p.hasDisconnected()) rapRound(p, s); });
    }

    // ------------------------------------------------------------------ the phone's Side Missions app

    /** Done at least once (it was on its cooldown once - older saves - or marked done). */
    public static boolean doneOnce(Player p, String ch) {
        return Story.root(p).getCompound("sideDone").getBoolean(ch) || Story.root(p).getCompound("sideCd").contains(ch);
    }

    /** How many of the side missions you've done at least once, of how many. */
    public static int[] progress(Player p) {
        int done = 0;
        for (String ch : StoryDefs.SIDES.keySet()) if (doneOnce(p, ch)) done++;
        return new int[]{done, StoryDefs.SIDES.size()};
    }

    /** The app's list: each side mission, whose, and where it stands (0 ready, 1 waiting, 2 not met yet, 4 done - completed). */
    public static com.xenowarriors.network.PhoneSidesPacket phoneList(ServerPlayer p) {
        List<com.xenowarriors.network.PhoneSidesPacket.Entry> l = new ArrayList<>();
        for (StoryDefs.Side d : StoryDefs.SIDES.values()) {
            boolean met = Story.met(p, d.ch()), done = doneOnce(p, d.id());
            int st = !met ? 2 : done ? 4 : 0;
            String nm = CharacterType.byId(d.ch()).getDisplayName().getString();
            String what = !met ? "Meet them in the story first" : d.rap() ? "Rap practice: win " + d.n() + " rap battles against " + nm
                    : (d.as() ? "As " + nm + ": " : "") + what(d.e()) + " (" + d.n() + ") in " + place(d.e());
            l.add(new com.xenowarriors.network.PhoneSidesPacket.Entry(d.ch(), met ? d.title() : "???", nm, st, 0, done, done ? "Done - completed" : what));
        }
        l.addAll(com.xenowarriors.faction.FactionRequests.sides(p));               // (the factions' jobs, after the story's)
        return new com.xenowarriors.network.PhoneSidesPacket(l, inSide(p) ? "On a side mission: " + objective(p) : "");
    }

    /** (Tests) side missions started from the phone. */
    public static int phoneStarts;

    /** Start a side mission from the phone. Null: started; else why not. */
    public static String phoneStart(ServerPlayer p, String id) {
        StoryDefs.Side d = StoryDefs.SIDES.get(id);
        if (d == null) return "No such side mission.";
        String away = com.xenowarriors.modes.Travel.why(p);                      // (Aurora City, a Room... - modes.Travel)
        if (away != null && !(StoryRun.runOf(p) != null && StoryRun.runOf(p).hub && com.xenowarriors.tower.Tower.is(p.level()) && away.startsWith("Not in the Tower"))) return away + ".";
        String ch = d.ch();
        if (!Story.met(p, ch)) return "Meet " + CharacterType.byId(ch).getDisplayName().getString() + " in the story first.";
        if (sideOf(p) != null) return "You're already on a side mission - finish it first.";
        StoryRun.Run r = StoryRun.runOf(p);
        if (r != null && !r.hub) return "Finish your story mission first.";
        if (StoryRaces.busy(p) || com.xenowarriors.story.StoryVehicles.busy(p)) return "Not in the middle of a race.";
        if (doneOnce(p, id)) return "Done already - " + d.title() + " is completed.";
        if (!com.xenowarriors.item.PhoneBattery.use(p, com.xenowarriors.item.PhoneBattery.SIDE)) return "Your phone's battery is dead.";
        if (d.rap()) send(p, d.start(), "side:end", null);                                // (rap practice: they say what's up first - the game opens after)
        if (!start(p, id)) return "Couldn't start it.";
        phoneStarts++;
        if (!d.rap()) send(p, d.start(), "side:end", null);                               // (they tell you what's up, on the phone)
        return null;
    }

    /** (Tests) the side mission's enemies out right now. */
    public static List<Mob> testFoes(ServerPlayer p) {
        Side s = sideOf(p);
        List<Mob> l = new ArrayList<>();
        if (s != null) for (UUID id : s.alive) if (p.serverLevel().getEntity(id) instanceof Mob m && m.isAlive()) l.add(m);
        return l;
    }

    public static boolean testActive(ServerPlayer p) { return sideOf(p) != null; }
    /** (Tests) starts this side mission (its id) now. */
    public static boolean startForTest(ServerPlayer p, String id) { return start(p, id); }
    /** (Tests) this character's side mission can be taken again now. */
    public static void readyNowForTest(ServerPlayer p, String ch) {
        CompoundTag cd = Story.root(p).getCompound("sideCd"); cd.remove(ch); Story.root(p).put("sideCd", cd);
        CompoundTag dn = Story.root(p).getCompound("sideDone"); dn.remove(ch); Story.root(p).put("sideDone", dn);
    }

    /** (Tests) the side mission's counts, and where its foes are. */
    public static String debugForTest(ServerPlayer p) {
        Side s = sideOf(p);
        if (s == null) return "none";
        StringBuilder b = new StringBuilder("alive " + s.alive.size() + " spawned " + s.spawned + " killed " + s.killed + "/" + s.total + " made " + made + " at");
        for (UUID id : s.alive) { Entity en = p.serverLevel().getEntity(id); b.append(' ').append(en == null ? "gone" : en.blockPosition().toShortString() + (en.isAlive() ? "" : "(dead)")); }
        return b.toString();
    }
    /** A side mission's foe whose mission is over (a restart): it can go. */
    public static boolean stray(Entity e) {
        if (!e.getTags().contains(TAG)) return false;
        try { return !SIDES.containsKey(UUID.fromString(e.getPersistentData().getString("xw_story_side"))); }
        catch (IllegalArgumentException x) { return true; }
    }

    /** (Tests) foes made for side missions. */
    public static int made;

    public static void cancel(ServerPlayer p) {
        Side s = sideOf(p);
        if (s == null) return;
        end(p.server, s, false);
    }

    private static void end(MinecraftServer server, Side s, boolean won) {
        for (UUID id : s.alive) for (ServerLevel l : server.getAllLevels()) { Entity e = l.getEntity(id); if (e != null) e.discard(); }
        SIDES.remove(s.host);
        if (s.slot >= 0) SideArenas.free(s.slot);
        for (UUID id : s.members) {
            MEMBER.remove(id);
            ServerPlayer m = server.getPlayerList().getPlayer(id);
            if (m == null) continue;
            SideArenas.leave(m);                                                   // (back where they were)
            if (s.def.as()) StoryRun.restoreAs(m);                                 // (and back to who they were playing)
            if (won) {
                CharacterType t = CharacterType.byId(s.def.ch());
                int lv = com.xenowarriors.party.Bonds.level(m, s.def.ch());
                com.xenowarriors.party.Bonds.set(m, s.def.ch(), lv + s.def.bond(), 0);
                CompoundTag dn = Story.root(m).getCompound("sideDone");            // (done once: the phone's progress bar)
                dn.putBoolean(s.def.id(), true);
                Story.root(m).put("sideDone", dn);
                m.sendSystemMessage(Component.literal("Side mission completed! Bond with " + t.getDisplayName().getString() + " +" + s.def.bond() + " (now " + Story.bond(m, t) + ")").withStyle(ChatFormatting.GOLD));
                SideRewards.completed(m, s.def);                                     // (some teach a custom character something)
                send(m, s.def.end(), "side:end", null);
            } else m.displayClientMessage(Component.literal("Side mission over: " + s.def.title()).withStyle(ChatFormatting.GRAY), false);
            Story.sync(m);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || SIDES.isEmpty()) return;
        MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getTickCount() % 40 != 0) return;
        for (Side s : new ArrayList<>(SIDES.values())) {
            List<ServerPlayer> ps = new ArrayList<>();
            for (UUID id : s.members) { ServerPlayer m = server.getPlayerList().getPlayer(id); if (m != null && m.isAlive()) ps.add(m); }
            ServerPlayer host = server.getPlayerList().getPlayer(s.host);
            if (ps.isEmpty() || host == null || host.level().getGameTime() > s.until) { end(server, s, false); continue; }
            // foes that are gone without being beaten (despawned, burned away by day, wandered off out of the loaded
            // world) or that strayed far from everyone come back near you - so there's always enough left to finish it
            s.alive.removeIf(id -> {
                Entity en = ((ServerLevel) host.level()).getEntity(id);
                boolean far = en != null && en.isAlive() && ps.stream().noneMatch(m -> m.level() == en.level() && m.distanceToSqr(en) < 48 * 48);
                if (far) en.discard();
                if (en == null || !en.isAlive() || far) { s.spawned = Math.max(0, s.spawned - 1); respawned++; return true; }
                return false;
            });
            if (s.def.rap()) continue;                                              // (rap practice: rounds, no foes)
            if (s.killed >= s.total) { end(server, s, true); continue; }
            while (s.alive.size() < 4 && s.spawned < s.total) {
                ServerPlayer m = ps.get(host.getRandom().nextInt(ps.size()));
                Mob mob = spawnNear(m, s);
                s.spawned++;
                if (mob == null) { s.killed++; continue; }     // (couldn't be made: counts as done, so it can't get stuck)
                s.alive.add(mob.getUUID());
            }
            for (ServerPlayer m : ps) m.displayClientMessage(Component.literal(objective(m)).withStyle(ChatFormatting.YELLOW), true);
        }
    }

    /** (Tests) foes brought back because they were gone without being beaten. */
    public static int respawned;

    /** (Tests) the side mission's foes vanish without being beaten (as if they'd despawned). */
    public static void vanishForTest(ServerPlayer p) {
        Side s = sideOf(p);
        if (s == null) return;
        for (UUID id : s.alive) { Entity en = p.serverLevel().getEntity(id); if (en != null) en.discard(); }
    }

    private static Mob spawnNear(ServerPlayer p, Side s) {
        ServerLevel l = p.serverLevel();
        int x = p.getBlockX(), y = p.getBlockY(), z = p.getBlockZ();
        if (s.slot >= 0 && SideArenas.is(l)) {                                         // (in its arena: on the arena floor)
            var at = SideArenas.spot(l, s.slot, p.getRandom());
            x = (int) Math.floor(at.x); y = (int) Math.floor(at.y); z = (int) Math.floor(at.z);
        } else for (int t = 0; t < 16; t++) {                                                  // (on ground near you - never in mid-air past a ledge, where it'd just fall)
            double a = p.getRandom().nextDouble() * Math.PI * 2, d = (t < 10 ? 10 : 4) + p.getRandom().nextDouble() * (t < 10 ? 8 : 4);
            int tx = (int) Math.floor(p.getX() + Math.cos(a) * d), tz = (int) Math.floor(p.getZ() + Math.sin(a) * d);
            int ty = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz);
            if (Math.abs(ty - p.getY()) > 12 || !l.getBlockState(new BlockPos(tx, ty - 1, tz)).isSolid()) continue;
            x = tx; y = ty; z = tz; break;
        }
        StoryDefs.Spawn sp = new StoryDefs.Spawn(s.def.e(), 1, false, null, 0F, false);
        if (StoryRun.corrupted(s.def.e())) StoryRun.nightFor(p.server);                    // (C-souls: it's night first)
        Mob m = StoryRun.makeFoe(l, sp, new BlockPos(x, y, z));
        if (m == null) return null;
        m.moveTo(x + 0.5, y, z + 0.5, p.getRandom().nextFloat() * 360F, 0F);
        m.addTag(TAG);
        m.getPersistentData().putString("xw_story_side", s.host.toString());
        m.setPersistenceRequired();
        if ("dummy".equals(s.def.e())) m.setNoAi(true);
        else {
            float dmz = com.xenowarriors.compat.DmzScaling.partyScale(List.of(p));
            StoryRun.hard(m, s.def.e());                                              // (DragonMineZ: harder)
            if (dmz > 1F) com.xenowarriors.journey.JourneyWorld.scale(m, StoryRun.dmzHard() ? dmz : 1F + (dmz - 1F) * 0.8F);
        }
        if (!l.addFreshEntity(m)) return null;
        made++;
        l.sendParticles(ParticleTypes.PORTAL, m.getX(), m.getY() + 1, m.getZ(), 20, .4, .6, .4, .3);
        if (!"dummy".equals(s.def.e())) m.setTarget(p);
        return m;
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (!e.getEntity().getTags().contains(TAG) || e.getEntity().level().isClientSide) return;
        try {
            UUID h = UUID.fromString(e.getEntity().getPersistentData().getString("xw_story_side"));
            Side s = SIDES.get(h);
            if (s != null && s.alive.remove(e.getEntity().getUUID())) s.killed++;
        } catch (IllegalArgumentException x) {
            XenoWarriors.LOGGER.debug("Story side: bad tag", x);
        }
    }

    /** The world closed (back to the title screen / another world): nothing of this one carries over. (ServerReset) */
    public static void serverReset() { SIDES.clear(); MEMBER.clear(); SideArenas.serverReset(); }

    /** Died on a side mission: back into its arena (it isn't over). */
    @SubscribeEvent
    public static void onRespawn(net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.isEndConquered()) return;
        Side s = sideOf(p);
        if (s == null || s.slot < 0 || SideArenas.is(p.level())) return;
        com.xenowarriors.skill.ServerScheduler.later(2, () -> { if (!p.hasDisconnected() && sideOf(p) == s) SideArenas.enter(p, s.slot, 0); });
    }

    /** (Tests) the side mission's arena slot (-1: none). */
    public static int slotForTest(ServerPlayer p) { Side s = sideOf(p); return s == null ? -1 : s.slot; }
}
