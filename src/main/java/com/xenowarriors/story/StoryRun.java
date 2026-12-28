package com.xenowarriors.story;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.StoryDialoguePacket;
import com.xenowarriors.tower.Tower;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

/**
 * A story mission being played: the party (up to 4; the host's story is the one followed) is taken to the mission's
 * places, goes through its steps - scenes of dialogue (with choices), fights in waves (bosses that flee, allies fighting
 * beside you), surviving for a while - and comes back home at the end. Also the hub visits, where the characters you've
 * met stand around to talk to (and give side missions).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StoryRun {
    private StoryRun() {}

    public static final String NPC_TAG = "xw_story_npc", BOT_TAG = "xw_story_bot", FOE_TAG = "xw_story_foe", BACK = "xw_story_back";
    static final int SCENE = 0, FIGHT = 1, SURVIVE = 2, TALKING = 3, DONE = 4, HUB = 5, RUN = 6;
    private static final UUID HP = UUID.fromString("3a7f2c11-5b6e-4c1d-9e0f-1a2b3c4d5e01"), DMG = UUID.fromString("3a7f2c11-5b6e-4c1d-9e0f-1a2b3c4d5e02");
    private static final UUID DIFF_HP = UUID.fromString("3a7f2c11-5b6e-4c1d-9e0f-1a2b3c4d5e05"), DIFF_DMG = UUID.fromString("3a7f2c11-5b6e-4c1d-9e0f-1a2b3c4d5e06"),
            DIFF_SPD = UUID.fromString("3a7f2c11-5b6e-4c1d-9e0f-1a2b3c4d5e07");
    private static final UUID HARD_HP = UUID.fromString("3a7f2c11-5b6e-4c1d-9e0f-1a2b3c4d5e03"), HARD_DMG = UUID.fromString("3a7f2c11-5b6e-4c1d-9e0f-1a2b3c4d5e04");
    /** With DragonMineZ installed the story is a lot harder (the user's call): every foe has this much more health and damage,
     *  one more of each kind turns up, and they keep up with your DragonMineZ power fully. */
    public static final double DMZ_HARD_HP = 2.5, DMZ_HARD_DMG = 1.75;
    /** Each extra player in the party (and each of the party's bots, half as much): more health and damage on every foe -
     *  plus one more of each kind per extra player and per two bots (spawnWave). */
    public static final double PARTY_HP = 0.6, PARTY_DMG = 0.12, BOT_HP = 0.3, BOT_DMG = 0.06;

    public static boolean dmzHard() { return net.minecraftforge.fml.ModList.get() != null && net.minecraftforge.fml.ModList.get().isLoaded("dragonminez"); }

    public static final class Run {
        public final UUID host;
        final String path;
        final StoryDefs.Mission mission;
        final int slot;
        final List<UUID> members = new ArrayList<>();
        public final boolean hub;
        int step = -1, phase = SCENE, wave, deaths, endAt = -1;
        /** The story's difficulty (Story.DIFFS), from the host when it began. */
        int diff;
        /** The host began it in creative: anyone can be played in it (as on Hard) - no one's switched to its protagonist. */
        boolean anyone;
        long surviveUntil;
        String place;
        boolean sky;
        final List<UUID> foes = new ArrayList<>(), allies = new ArrayList<>(), npcs = new ArrayList<>();
        final Map<UUID, Float> escapes = new HashMap<>();
        /** Who reads the dialogue on and picks its choice: the host - or, at a choice, the one playing their own character. */
        UUID controller;
        /** The dialogue waiting on the host: what comes after the choice being shown, and that choice. */
        List<StoryDefs.Line> rest = new ArrayList<>();
        StoryDefs.Line asking;
        String ctx = "";
        boolean escaping;
        /** The lines last shown (to show the host again if they closed them). */
        CompoundTag last;

        /** The party's been named at a scene already (once a mission). */
        boolean greeted;
        /** A mission played as its protagonist (Mission.as): told the party yet. */
        boolean asTold;
        /** A namesake Easter egg's been shown (once a mission: StoryNamesakes). */
        boolean egged;
        /** Someone has already remarked on a Distortion in the party this mission (StoryDistortion). */
        boolean distTold;

        Run(UUID host, String path, StoryDefs.Mission m, int slot, boolean hub) { this.host = host; this.path = path; this.mission = m; this.slot = slot; this.hub = hub; }

        StoryDefs.Step cur() { return mission == null || step < 0 || step >= mission.steps().size() ? null : mission.steps().get(step); }
        int size() { return Math.max(1, members.size()); }
        /** The party's own bots fighting along (not the story's allies), counted at each wave: they make it harder too. */
        int bots;
        /** The last time anyone fought (a hit by or on a foe or one of the party): a minute without and the next wave comes. */
        long lastCombat;
        /** A split fight (StoryDefs.Step.split): who's in the other room, which room each foe's in, the bars between and what they replaced. */
        boolean split, barsOpen;
        final Set<UUID> roomB = new HashSet<>();
        final Map<UUID, Integer> foeRoom = new HashMap<>();
        final List<BlockPos> wallAt = new ArrayList<>();
        /** Blocks of the places' buildings broken in this run (put back when it's over). */
        final Map<BlockPos, net.minecraft.world.level.block.state.BlockState> broken = new LinkedHashMap<>();
        final List<net.minecraft.world.level.block.state.BlockState> wallWas = new ArrayList<>();

        public String objective() {
            if (hub) return "Visiting " + StoryScenes.title(place) + " - talk to people (right-click), or leave from the Story menu";
            StoryDefs.Step s = cur();
            if (s == null) return mission == null ? "" : mission.title();
            if (phase == SURVIVE) return (s.obj() == null ? "Survive" : s.obj()) + " (" + Math.max(0, (surviveUntil - now) / 20) + "s)";
            if (phase == FIGHT) return (s.obj() == null ? "Win the fight" : s.obj()) + " - wave " + (wave + 1) + "/" + s.waves().size();
            return mission.title();
        }
        long now;
    }

    private static final Map<UUID, Run> RUNS = new HashMap<>();
    private static final Map<UUID, UUID> MEMBER = new HashMap<>();

    public static Run runOf(Player p) { UUID h = MEMBER.get(p.getUUID()); return h == null ? null : RUNS.get(h); }
    public static boolean inRun(Player p) { return MEMBER.containsKey(p.getUUID()); }

    /** This player is in a story fight where Mikiko goes dark (a step marked "dark"). */
    public static boolean darkFight(Player p) {
        Run r = runOf(p);
        if (r == null || !(r.phase == FIGHT || r.phase == SURVIVE)) return false;
        StoryDefs.Step st = r.cur();
        return st != null && st.dark();
    }

    // ------------------------------------------------------------------ the menu

    public static void openMenu(ServerPlayer p) {
        Story.sync(p);
        ModNetwork.sendToPlayer(new StoryDialoguePacket(menuTag()), p);
    }

    private static CompoundTag menuTag() { CompoundTag t = new CompoundTag(); t.putBoolean("menu", true); return t; }

    private static ServerLevel world(MinecraftServer s) { return s.getLevel(Tower.LEVEL); }
    /** How long a mission's loading screen lasts on their screen (client MissionLoadingScreen.LENGTH, and a little to arrive). */
    public static final int LOADING_TICKS = 150;
    /** (Tests) loading screens sent. */
    public static int loadingsSent;
    /** (Tests) ticks a story fight waited for a title card. */
    public static int cardHolds;

    private static int freeSlot() {
        Set<Integer> used = new HashSet<>();
        for (Run r : RUNS.values()) used.add(r.slot);
        int i = 0;
        while (used.contains(i)) i++;
        return i;
    }

    // ------------------------------------------------------------------ who belongs in a mission

    private static final Map<StoryDefs.Mission, Set<String>> CASTS = new java.util.IdentityHashMap<>();
    /** Bots put away for a mission they don't belong in (back when it's over). */
    static final String STASH = "xw_story_stash";

    /** The characters in this mission: its people, allies and speakers (bodies and souls). */
    static Set<String> cast(StoryDefs.Mission m) {
        return CASTS.computeIfAbsent(m, mm -> {
            Set<String> out = new HashSet<>();
            java.util.function.Consumer<String> add = tok -> {
                if (tok == null) return;
                String t = tok.startsWith("npc:") ? null : tok.endsWith(SIT_MARK) ? tok.substring(0, tok.length() - SIT_MARK.length()) : tok;
                if (t == null) return;
                for (String id : new String[]{bodyOf(t), soulOf(t)}) if (CharacterType.byId(id) != CharacterType.NONE) out.add(id);
            };
            for (StoryDefs.Step st : mm.steps()) {
                st.npcs().forEach(add); st.allies().forEach(add); st.meet().forEach(add);
                for (StoryDefs.Line l : st.lines()) { add.accept(l.s()); for (StoryDefs.Choice c : l.choice()) for (StoryDefs.Line r : c.reply()) add.accept(r.s()); }
                for (StoryDefs.Line l : st.escapeLines()) add.accept(l.s());
            }
            out.remove(CharacterType.YOU.getId());
            return out;
        });
    }

    private static final Map<String, Set<String>> VILLAINS = new HashMap<>();

    /** A storyline's villains: the characters you fight in it ("sr:kill", "sr:ava@kyrie" - Ava, not Kyrie; Ultima's prototype and VR self are him too). */
    static Set<String> villains(String path) {
        if (path == null || path.equals(StoryDefs.EPISODES)) return Set.of();       // (episodes are separate stories: one's villain can be another's hero)
        return VILLAINS.computeIfAbsent(path, pp -> {
            Set<String> out = new HashSet<>();
            StoryDefs.Path pd = StoryDefs.path(pp);
            if (pd == null) return out;
            for (StoryDefs.Mission m : pd.missions()) for (StoryDefs.Step st : m.steps()) for (List<StoryDefs.Spawn> w : st.waves()) for (StoryDefs.Spawn sp : w) {
                String e = sp.e();
                if (e == null) continue;
                if (e.startsWith("sr:")) e = e.substring(3);
                else if (e.startsWith("look:")) e = e.substring(5);
                int at = e.indexOf('@');
                if (at >= 0) e = e.substring(0, at);
                if (e.equals("ultima_proto") || e.equals("vr_ultima")) e = "ultima";
                if (e.startsWith("char_") && FOE_LOOKS.contains(pp)) e = e.substring(5);   // (Freedom Fighters Recarnet: Zack, Kate, Chase fought in their own looks)
                CharacterType t = CharacterType.byId(e);
                if (t != CharacterType.NONE && t != CharacterType.YOU) out.add(t.getId());
            }
            out.removeAll(NOT_VILLAINS.getOrDefault(pp, Set.of()));
            return out;
        });
    }

    /** Storylines whose "look:char_<who>" foes are those characters themselves (elsewhere it's a spar - Fox Girl, Rhalix). */
    static final Set<String> FOE_LOOKS = Set.of("s2_ffr");
    /** Characters fought in a storyline who aren't its villains: Ultima spars with Mikiko and tests him in Freedom Fighters Recarnet - he's on their side. */
    static final Map<String, Set<String>> NOT_VILLAINS = Map.of("s2_ffr", Set.of("ultima"));

    /** Hard is where you can play a story's villain in it (the Hard difficulty or harder). */
    static final int VILLAIN_DIFF = 2;
    /** From Hard up there's no one you have to be for a mission: anyone can play it (no switching to its protagonist, no "only them", no "only its cast"). */
    static final int FREE_DIFF = 2;
    static boolean free(int diff) { return diff >= FREE_DIFF; }
    /** Anyone can be played in this run: Hard or harder, or begun in creative. */
    static boolean free(Run r) { return r != null && (free(r.diff) || r.anyone); }

    /** A protagonist's mission really played as them (below Hard always; from Hard, only if the host chose them). */
    static boolean asPlayed(MinecraftServer s, Run r) {
        if (r == null || r.mission == null || r.mission.as() == null) return false;
        if (!free(r)) return true;
        ServerPlayer h = s.getPlayerList().getPlayer(r.host);
        return h != null && com.xenowarriors.character.ModCapabilities.getType(h).getId().equals(r.mission.as());
    }

    /** Why this character can't be played in this storyline on this difficulty - they're its villain - or null. */
    static String villainReason(String path, int diff, CharacterType t) { return villainReason(path, null, diff, t); }

    /** ...in this mission: a mission played as someone (its "as" / "solo") is theirs, villain of the storyline or not (Zack's mission in Freedom Fighters Recarnet). */
    static String villainReason(String path, StoryDefs.Mission m, int diff, CharacterType t) {
        if (t != null && m != null && (t.getId().equals(m.as()) || t.getId().equals(m.solo()))) return null;
        if (t == null || diff >= VILLAIN_DIFF || !villains(path).contains(t.getId())) return null;
        StoryDefs.Path pd = StoryDefs.path(path);
        return t.getDisplayName().getString() + " is the villain of " + (pd == null ? "this story" : "\"" + pd.title() + "\"") + " - you can play them in it on Hard (or harder)";
    }

    /** (Tests) */
    public static Set<String> villainsForTest(String path) { return villains(path); }
    public static String villainReasonForTest(String path, int diff, String id) { return villainReason(path, diff, CharacterType.byId(id)); }
    public static String villainReasonForMissionTest(String path, String mission, int diff, String id) {
        StoryDefs.Path pd = StoryDefs.path(path);
        StoryDefs.Mission m = null;
        if (pd != null) for (StoryDefs.Mission x : pd.missions()) if (x.id().equals(mission)) m = x;
        return villainReason(path, m, diff, CharacterType.byId(id));
    }

    /** Can this character be on your side in this run's mission? Your own characters always; the story's people only if they're in it (and its villains only on Hard). */
    static boolean allowed(Run r, CharacterType t) {
        if (r != null && !r.hub && r.mission != null && free(r)) return true;   // (Hard or harder - or creative: anyone)
        if (r != null && !r.hub && r.mission != null && villainReason(r.path, r.mission, r.diff, t) != null) return false;
        if (r != null && !r.hub && r.mission != null && r.mission.solo() != null && t != null) return t.getId().equals(r.mission.solo());   // (a solo mission: only them)
        if (r != null && !r.hub && r.mission != null && r.mission.as() != null && t != null && t.getId().equals(r.mission.as())) return true;   // (its protagonist)
        if (r == null || r.hub || r.mission == null || t == null || t == CharacterType.YOU || t == CharacterType.NONE) return true;
        return cast(r.mission).contains(t.getId());
    }

    /** (Story.lockReason, bots) why this character can't join the mission you're on now, or null. */
    public static String notInMission(Player p, CharacterType t) {
        Run r = runOf(p);
        if (r == null || allowed(r, t)) return null;
        String v = r.hub || r.mission == null ? null : villainReason(r.path, r.mission, r.diff, t);
        return v != null ? v : t.getDisplayName().getString() + " isn't in \"" + r.mission.title() + "\"";
    }

    /** A protagonist's mission ("play as" someone): that character can be in the party only as a player - never a bot. */
    static boolean protagonist(Run r, CharacterType t) {
        return r != null && !r.hub && r.mission != null && r.mission.as() != null && !free(r) && t != null && t.getId().equals(r.mission.as());
    }

    /** (Story.botAllowed) why this character can't come as a bot on the mission you're on, or null. */
    public static String notAsBot(Player p, CharacterType t) {
        Run r = runOf(p);
        if (protagonist(r, t)) return t.getDisplayName().getString() + " is played in \"" + r.mission.title() + "\" - only as a player, not a bot";
        return notInMission(p, t);
    }

    /** The party's bots that don't belong in this mission wait at home till it's over (and a protagonist's own bot too: they're played). */
    private static void sendAwayBots(Run r, ServerPlayer p) {
        for (PartyBotEntity b : new ArrayList<>(com.xenowarriors.bot.PartyBots.bots(p))) {
            boolean lead = protagonist(r, b.character());
            if (b.getTags().contains(BOT_TAG) || (allowed(r, b.character()) && !lead)) continue;
            String name = b.character().getDisplayName().getString();
            com.xenowarriors.bot.PartyBots.stashOne(p, b, STASH);
            p.sendSystemMessage(Component.literal(lead ? name + " waits at home - \"" + r.mission.title() + "\" is played as " + name + ", so they can't come as a bot. They're back when it's over."
                    : name + " waits at home - they aren't in \"" + r.mission.title() + "\". They're back when it's over.").withStyle(ChatFormatting.GRAY));
            sentAway++;
        }
    }

    /** A hub visit: your bot teammates wait at home (the people there are who you visit) - they're back when you leave. */
    private static void hubBotsHome(ServerPlayer p) {
        int n = 0;
        for (PartyBotEntity b : new ArrayList<>(com.xenowarriors.bot.PartyBots.bots(p))) {
            if (b.getTags().contains(BOT_TAG)) continue;
            com.xenowarriors.bot.PartyBots.stashOne(p, b, STASH);
            n++;
        }
        if (n > 0) { p.sendSystemMessage(Component.literal("Your bot teammates wait at home while you visit - they're back when you leave.").withStyle(ChatFormatting.GRAY)); hubDisbanded += n; }
    }

    /** (Tests) bots sent home for a hub visit; hub people who got up to fight, and who went back to their spot. */
    public static int hubDisbanded, hubFights, hubReturns;
    /** How far a hub's people see trouble coming (blocks). */
    static final double HUB_GUARD = 20;

    /**
     * Something hostile at a hub: the people there (characters, not the townsfolk) step in and fight it with you, then
     * walk back to where they were standing (a bit too long getting there and they're just back).
     */
    static void hubDefend(ServerLevel l, Run r) {
        if (r.place == null || r.npcs.isEmpty()) return;
        BlockPos c = StoryScenes.center(r.slot, r.place);
        AABB box = new AABB(c).inflate(edge(r) + 8, ISLAND_CEILING + 8, edge(r) + 8);
        List<Mob> foes = l.getEntitiesOfClass(Mob.class, box, m -> m.isAlive() && m instanceof net.minecraft.world.entity.monster.Enemy
                && !(m instanceof PartyBotEntity) && !m.getTags().contains(NPC_TAG));
        for (UUID id : r.npcs) {
            if (!(l.getEntity(id) instanceof PartyBotEntity b) || !b.isAlive()) continue;
            CompoundTag d = b.getPersistentData();
            if (!d.contains("xw_hub_x")) { d.putDouble("xw_hub_x", b.getX()); d.putDouble("xw_hub_y", b.getY()); d.putDouble("xw_hub_z", b.getZ()); }
            Mob near = null;
            double best = HUB_GUARD * HUB_GUARD;
            for (Mob m : foes) { double dd = m.distanceToSqr(b); if (dd < best) { best = dd; near = m; } }
            if (near != null) {
                if (!d.getBoolean("xw_hub_fighting")) { d.putBoolean("xw_hub_fighting", true); hubFights++; }
                d.putInt("xw_hub_back", 0);
                b.setNoAi(false);
                b.storyHold = false;
                if (b.getTarget() == null || !b.getTarget().isAlive()) b.setTarget(near);
            } else if (d.getBoolean("xw_hub_fighting")) {
                Vec3 home = new Vec3(d.getDouble("xw_hub_x"), d.getDouble("xw_hub_y"), d.getDouble("xw_hub_z"));
                b.setTarget(null);
                int back = d.getInt("xw_hub_back") + 1;
                d.putInt("xw_hub_back", back);
                if (b.position().distanceToSqr(home) < 1.5 * 1.5 || back > 30) {            // (there - or 15 seconds and they're just back)
                    b.getNavigation().stop();
                    b.setDeltaMovement(Vec3.ZERO);
                    b.moveTo(home.x, home.y, home.z, 0F, 0F);
                    b.setYRot(0F); b.setYHeadRot(0F); b.yBodyRot = 0F;
                    b.setNoAi(true);
                    d.remove("xw_hub_fighting"); d.remove("xw_hub_back");
                    hubReturns++;
                } else b.getNavigation().moveTo(home.x, home.y, home.z, 1.0);
            }
        }
    }

    /**
     * Who can play this mission, for the Story menu: "mode" solo (only them), as (you're switched to them for it) or
     * cast (anyone in it - and your own characters); "list" of {id, why ("" = you can pick them now), on (playing them)}.
     */
    public static CompoundTag whoCanPlay(ServerPlayer p, StoryDefs.Mission m) {
        CompoundTag t = new CompoundTag();
        ListTag l = new ListTag();
        CharacterType now = com.xenowarriors.character.ModCapabilities.getType(p);
        List<CharacterType> who = new ArrayList<>();
        boolean any = free(Story.difficulty(p)) || com.xenowarriors.character.CharacterLock.freePick(p);   // (creative: anyone too)
        if (any) {                                                                 // (Hard or harder: anyone - its people shown first)
            t.putString("mode", "any");
            for (String id : new String[]{m.as(), m.solo()}) if (id != null && !who.contains(CharacterType.byId(id))) who.add(CharacterType.byId(id));
            Set<String> cast = cast(m);
            for (CharacterType ct : CharacterType.PLAYABLE) if (cast.contains(ct.getId()) && !who.contains(ct)) who.add(ct);
        }
        else if (m.solo() != null) { t.putString("mode", "solo"); who.add(CharacterType.byId(m.solo())); }
        else if (m.as() != null) { t.putString("mode", "as"); who.add(CharacterType.byId(m.as())); }
        else {
            t.putString("mode", "cast");
            Set<String> cast = cast(m);
            for (CharacterType ct : CharacterType.PLAYABLE) if (cast.contains(ct.getId())) who.add(ct);
        }
        for (CharacterType ct : who) {
            if (ct == null || ct == CharacterType.NONE) continue;
            CompoundTag c = new CompoundTag();
            c.putString("id", ct.getId());
            c.putBoolean("on", now == ct);
            String v = com.xenowarriors.character.CharacterLock.freePick(p) ? null : villainReason(Story.current(p), m, Story.difficulty(p), ct);
            boolean switched = m.as() != null && !any;                              // (a protagonist's mission switches you itself - below Hard)
            c.putString("why", v != null ? v : switched ? "" : pickReason(p, ct));
            if (v == null && !switched && com.xenowarriors.bot.SwitchQueue.busy(p, ct))
                c.putString("busy", com.xenowarriors.bot.OffDuty.status(p, ct));     // (busy: you can still take them for the mission - they go back to it after)
            l.add(c);
        }
        t.put("list", l);
        t.putBoolean("you", any || m.solo() == null);                              // (your own characters can play it)
        t.putBoolean("onYou", now == CharacterType.YOU);
        return t;
    }

    /** Why you can't switch to them right now from the Story menu ("" = you can). */
    static String pickReason(ServerPlayer p, CharacterType t) {
        if (com.xenowarriors.character.ModCapabilities.getType(p) == t) return "";
        if (!com.xenowarriors.character.Seasons.unlocked(p.server, t.season())) return "Season " + t.season() + " content is locked";
        String story = Story.lockReason(p, t);
        if (story != null) return story.replace("Story mode: ", "");
        for (var b : com.xenowarriors.bot.PartyBots.bots(p)) if (b.character() == t) return t.getDisplayName().getString() + " is your bot teammate right now - dismiss them first";
        ServerPlayer other = com.xenowarriors.character.CharacterLock.takenBy(p, t);
        if (other != null && com.xenowarriors.character.CharacterLock.anyFree(p)) return other.getGameProfile().getName() + " is playing them";
        return "";
    }

    /** From the Story menu: play this character for the next mission (the usual switch, with all its checks). */
    public static void pickForMission(ServerPlayer p, String id) {
        CharacterType t = CharacterType.byId(id);
        StoryDefs.Mission m = Story.mission(p);
        if (t == null || m == null || inRun(p)) return;
        CompoundTag who = whoCanPlay(p, m);
        boolean listed = false;
        for (net.minecraft.nbt.Tag x : who.getList("list", 10)) if (((CompoundTag) x).getString("id").equals(id)) listed = true;
        boolean creative = com.xenowarriors.character.CharacterLock.freePick(p);   // (creative: anyone - its villain too)
        if (!listed && !free(Story.difficulty(p)) && !creative) { p.displayClientMessage(Component.literal(t.getDisplayName().getString() + " isn't in \"" + m.title() + "\"").withStyle(ChatFormatting.RED), true); return; }
        String v = creative ? null : villainReason(Story.current(p), m, Story.difficulty(p), t);
        if (v != null) { p.displayClientMessage(Component.literal(v).withStyle(ChatFormatting.RED), true); return; }
        boolean busy = com.xenowarriors.character.ModCapabilities.getType(p) != CharacterType.NONE && com.xenowarriors.bot.SwitchQueue.busy(p, t);
        String doing = busy ? com.xenowarriors.bot.OffDuty.verbOf(com.xenowarriors.bot.OffDuty.act(p, t)) : null;
        CompoundTag back = busy ? backOf(p) : null;                                // (busy: borrowed for the mission - who you were is remembered, to switch back after)
        com.xenowarriors.network.SelectCharacterPacket.select(p, t, busy);
        if (com.xenowarriors.character.ModCapabilities.getType(p) == t) {
            if (busy) {
                if (com.xenowarriors.bot.SwitchQueue.queued(p) == t) com.xenowarriors.bot.SwitchQueue.clear(p);
                CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
                if (!pers.contains(AS_BACK)) { pers.put(AS_BACK, back); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers); }
                p.sendSystemMessage(Component.literal(t.getDisplayName().getString() + " puts " + doing + " on hold for \"" + m.title() + "\" - after the mission you're back to who you were, and they go back to it.").withStyle(ChatFormatting.LIGHT_PURPLE));
                borrowed++;
            }
            p.displayClientMessage(Component.literal("Playing " + t.getDisplayName().getString() + " for \"" + m.title() + "\"").withStyle(ChatFormatting.GREEN), true);
            picked++;
        }
        Story.sync(p);
    }

    /** (Tests) characters picked from the Story menu; busy ones borrowed for a mission. */
    public static int picked, borrowed;

    /** (Tests) the cast of a storyline's mission. */
    public static Set<String> castForTest(String path, int mission) { StoryDefs.Path pd = StoryDefs.path(path); return pd == null ? Set.of() : cast(pd.missions().get(mission)); }

    /** (Tests) a line as a party of this size sees it, with these names. */
    public static String textForTest(String path, int mission, String speaker, String startsWith, int size, String names) {
        StoryDefs.Path pd = StoryDefs.path(path);
        if (pd == null) return null;
        for (StoryDefs.Step st : pd.missions().get(mission).steps()) for (StoryDefs.Line l : st.lines())
            if (speaker.equals(l.s()) && l.t() != null && l.t().startsWith(startsWith)) return lineTag(l, size, false, names, names).getString("t");
        return null;
    }

    /** (Tests) bots sent home for a mission they're not in. */
    public static int sentAway;

    private static final String[][] PARTY_LINES = {
        {"{names} head in together - the two of them, side by side.", "Two of them this time: {names}.", "{names} - a duo. Whatever's waiting, it has to face both of them."},
        {"Three of them: {names}.", "{names} - a team of three, heading in.", "Three sets of footsteps: {names}."},
        {"All four of them - {names}.", "A full squad: {names}.", "{names}. Four strong, and ready."}};

    /** The narrator naming the party at the start of a mission (different for two, three and four). */
    static StoryDefs.Line partyLine(Run r) {
        int k = r.mission == null ? 0 : Math.floorMod(r.mission.id().hashCode(), 3);
        Map<String, String> v = new HashMap<>();
        v.put("duo", PARTY_LINES[0][k]); v.put("trio", PARTY_LINES[1][k]); v.put("full", PARTY_LINES[2][k]);
        return new StoryDefs.Line("narrator", null, "", v, null, null, List.of());
    }

    /** Who comes along: the host and their party members who are online and free. */
    private static List<ServerPlayer> party(ServerPlayer host) {
        List<ServerPlayer> l = new ArrayList<>();
        l.add(host);
        for (ServerPlayer m : com.xenowarriors.party.Parties.members(host)) {
            if (m == host || l.size() >= 4 || inRun(m) || com.xenowarriors.journey.Journey.inLobbyOrRun(m) || !m.isAlive()) continue;
            l.add(m);
        }
        return l;
    }

    private static String blocked(ServerPlayer p) {
        if (!p.isAlive()) return "You're down";
        if (inRun(p)) return "You're already on a story mission";
        if (com.xenowarriors.journey.Journey.inLobbyOrRun(p)) return "You're on a Journey";
        String away = com.xenowarriors.modes.Travel.why(p);                  // (Aurora City, a Room, the Tower, VR... - modes.Travel)
        if (away != null) return away;
        if (com.xenowarriors.party.Parties.inParty(p) && !com.xenowarriors.party.Parties.isLeader(p)) return "Only your party's leader can start story missions (you follow their story)";
        return null;
    }

    /** Starts the host's current mission. */
    public static void begin(ServerPlayer host) {
        Run in = runOf(host);
        if (in != null) {                        // (already on one: show the scene's lines again, if it's waiting on them)
            if ((in.host.equals(host.getUUID()) || host.getUUID().equals(in.controller)) && in.last != null && (in.phase == SCENE || in.escaping)) {
                CompoundTag t = in.last.copy(); t.putBoolean("host", host.getUUID().equals(controller(host.server, in)));
                ModNetwork.sendToPlayer(new StoryDialoguePacket(t), host);
            }
            return;
        }
        if (!Story.active(host)) { host.displayClientMessage(Component.literal("Story mode is off (/xeno story start)").withStyle(ChatFormatting.RED), true); return; }
        String why = blocked(host);
        if (why != null) { host.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true); return; }
        StoryDefs.Mission m = Story.mission(host);
        if (m == null) { host.displayClientMessage(Component.literal("Pick a storyline first").withStyle(ChatFormatting.RED), true); return; }
        begin(host, Story.current(host), m);
    }

    /** Starts a character's episode (story.Episodes) - story mode on or off. */
    static void beginEpisode(ServerPlayer host, StoryDefs.Mission m) {
        if (runOf(host) != null) { host.displayClientMessage(Component.literal("You're already on a story mission").withStyle(ChatFormatting.RED), true); return; }
        String why = blocked(host);
        if (why != null) { host.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true); return; }
        StoryLevels.raise(host, m.as(), StoryLevels.floor(m));                 // (before they're played: up to their episode's level)
        begin(host, StoryDefs.EPISODES, m);
    }

    private static void begin(ServerPlayer host, String path, StoryDefs.Mission m) {
        long kl = com.xenowarriors.karma.KarmaLevel.of(host);
        int need = Story.karmaFor(host, m);                                    // (more on the harder difficulties)
        if (kl < need && !host.isCreative()) {
            host.displayClientMessage(Component.literal("\"" + m.title() + "\" needs Karma Level " + com.xenowarriors.karma.KarmaLevel.fmt(need) + " (yours: " + com.xenowarriors.karma.KarmaLevel.fmt(kl) + ")").withStyle(ChatFormatting.RED), false);
            return;
        }
        Run r = new Run(host.getUUID(), path, m, freeSlot(), false);
        r.diff = Story.difficulty(host);
        r.anyone = com.xenowarriors.character.CharacterLock.freePick(host);     // (creative: they play whoever they picked)
        playAs(host, m, r);                                                    // (a protagonist's mission: the host plays them for it - below Hard)
        CharacterType ht = com.xenowarriors.character.ModCapabilities.getType(host);
        if (!allowed(r, ht)) {
            String v = villainReason(r.path, m, r.diff, ht);
            host.displayClientMessage(Component.literal(v != null ? v + " - play someone else to start it" : m.solo() != null ? "\"" + m.title() + "\" is " + CharacterType.byId(m.solo()).getDisplayName().getString() + "'s alone - play as " + CharacterType.byId(m.solo()).getDisplayName().getString() + " to start it"
                    : ht.getDisplayName().getString() + " isn't in \"" + m.title() + "\" - play your own character (or someone who's in it) to start it").withStyle(ChatFormatting.RED), false);
            return;
        }
        r.sky = com.xenowarriors.character.Race.of(host).skylanderKind();
        r.diff = Story.difficulty(host);
        enter(host, r);
        for (ServerPlayer p : party(host)) {
            if (p == host) continue;
            CharacterType pt = com.xenowarriors.character.ModCapabilities.getType(p);
            if (!allowed(r, pt) && !com.xenowarriors.character.CharacterLock.freePick(p)) {   // (playing someone who isn't in this mission - or its villain: not brought along)
                boolean villain = villainReason(r.path, m, r.diff, pt) != null;
                p.sendSystemMessage(Component.literal(host.getGameProfile().getName() + " started \"" + m.title() + "\" - but " + pt.getDisplayName().getString()
                        + (villain ? " is its villain (playable in it on Hard)" : " isn't in it") + ". Switch to your own character and ask them to start it again to come along.").withStyle(ChatFormatting.GOLD));
                host.sendSystemMessage(Component.literal(p.getGameProfile().getName() + " is playing " + pt.getDisplayName().getString() + (villain ? ", this story's villain" : ", who isn't in this mission") + " - they stay behind.").withStyle(ChatFormatting.GOLD));
                continue;
            }
            String away = com.xenowarriors.modes.Travel.why(p);
            if (away != null && !inRun(p)) {                                      // (somewhere that holds them - Aurora City, a Room...: not pulled out of it)
                p.sendSystemMessage(Component.literal(host.getGameProfile().getName() + " started \"" + m.title() + "\" - you can't come along from where you are (" + away.toLowerCase(java.util.Locale.ROOT) + ").").withStyle(ChatFormatting.GOLD));
                continue;
            }
            enter(p, r);
            p.sendSystemMessage(Component.literal(host.getGameProfile().getName() + " started \"" + m.title() + "\" - you're in their story.").withStyle(ChatFormatting.AQUA));
        }
        RUNS.put(r.host, r);
        if ("mikiko".equals(r.path) && "m1".equals(m.id()))                       // (Mikiko's handing out flyers for the farm: everyone gets one)
            for (ServerPlayer p : players(host.server, r))
                if (p.getInventory().countItem(com.xenowarriors.item.ModItems.FARM_FLYER.get()) == 0) p.getInventory().add(new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.FARM_FLYER.get()));
        String logo = StoryCards.logoFor(r.path);                                    // (a storyline's own logo: the first time you start one)
        if (logo != null) for (ServerPlayer p : players(host.server, r)) StoryCards.show(p, logo);
        StoryAwards.start(r.host);                                              // (MVP and the other awards: counted from now)
        for (ServerPlayer p : players(host.server, r)) {                       // (the mission's loading screen - Now Conceptualizing: the fight waits for it)
            ModNetwork.sendToPlayer(new com.xenowarriors.network.MissionLoadPacket(m.title(), StoryDefs.path(r.path) == null ? "" : StoryDefs.path(r.path).title()), p);
            StoryCards.hold(p, LOADING_TICKS);
            loadingsSent++;
        }
        next(host.server, r);
    }

    // ------------------------------------------------------------------ protagonist missions (Mission.as)

    static final String AS_BACK = "xw_story_as_back";
    /** (Tests) */
    public static int playedAs, restoredAs;

    /** A protagonist's mission: the host becomes them for it (who they were is remembered, to switch back after). */
    static void playAs(ServerPlayer host, StoryDefs.Mission m, Run r) {
        if (m == null || m.as() == null || free(r)) return;                       // (Hard or harder - or creative: you play whoever you like)
        if (com.xenowarriors.distortion.Possession.active(host)) return;          // (a Corrupted Soul in someone's body: it brings them along as they are)
        lendAs(host, CharacterType.byId(m.as()), "This part of the story is theirs");
        String key = missionOutfit(m.id(), m.as());                                // (as they looked then: Kaeru at 13, Dylan in Year 90)
        int k = key == null ? -1 : java.util.Arrays.asList(CharacterType.byId(m.as()).outfitKeys()).indexOf(key);
        if (k > 0 && com.xenowarriors.character.ModCapabilities.getType(host) == CharacterType.byId(m.as())) {
            host.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.outfit = k);
            com.xenowarriors.character.CharacterManager.syncToTrackingAndSelf(host);
        }
    }

    /** Switches this player to a character for a while (they're put back with restoreAs). */
    public static void lendAs(ServerPlayer host, CharacterType t, String why) {
        if (t == CharacterType.NONE) return;
        CharacterType cur = com.xenowarriors.character.ModCapabilities.getType(host);
        if (cur == t) return;
        CompoundTag pers = host.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!pers.contains(AS_BACK)) {                                         // (already lent someone: keep the real one)
            pers.put(AS_BACK, backOf(host));
            host.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
        }
        com.xenowarriors.character.CharacterManager.storyLend = true;          // (never played them: their DragonMineZ character is made, no race picker mid-cutscene)
        try { com.xenowarriors.character.CharacterManager.setCharacter(host, t); }
        finally { com.xenowarriors.character.CharacterManager.storyLend = false; }
        host.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.outfit = 0);   // (their own look - not the last character's outfit number)
        com.xenowarriors.character.CharacterManager.syncToTrackingAndSelf(host);
        playedAs++;
        title(host, "You're " + t.getDisplayName().getString(), why);
    }

    /** Who this player is now (character, You slot, outfit): what restoreAs puts them back to. */
    static CompoundTag backOf(ServerPlayer p) {
        CompoundTag back = new CompoundTag();
        back.putString("type", com.xenowarriors.character.ModCapabilities.getType(p).getId());
        p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> { back.putInt("slot", d.youSlot); back.putInt("outfit", d.outfit); });
        return back;
    }

    /** Back to who they were playing before a protagonist's mission (on its end, or when they log back in). */
    public static void restoreAs(ServerPlayer p) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!pers.contains(AS_BACK)) return;
        CompoundTag back = pers.getCompound(AS_BACK);
        pers.remove(AS_BACK);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
        CharacterType t = CharacterType.byId(back.getString("type"));
        if (t == CharacterType.YOU) { if (!com.xenowarriors.character.CharacterManager.setYou(p, back.getInt("slot"))) return; }
        else if (t != com.xenowarriors.character.ModCapabilities.getType(p)) com.xenowarriors.character.CharacterManager.setCharacter(p, t);
        int o = back.getInt("outfit");                                         // (and the outfit they had on)
        p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.outfit = Math.max(0, Math.min(t.outfitKeys().length - 1, o)));
        com.xenowarriors.character.CharacterManager.syncToTrackingAndSelf(p);
        restoredAs++;
        p.displayClientMessage(Component.literal("You're " + com.xenowarriors.you.You.name(p) + " again.").withStyle(ChatFormatting.AQUA), true);
    }

    @SubscribeEvent
    public static void onLoginAs(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            unspectate(p);                                                     // (left during a cutscene they weren't in)
            com.xenowarriors.skill.ServerScheduler.later(40, () -> { if (!p.hasDisconnected() && !inRun(p) && !StorySides.forcedAs(p)) restoreAs(p); });
        }
    }

    private static void rhythmStep(MinecraftServer s, Run r, String opp, int level, String mode) {
        List<ServerPlayer> ps = players(s, r);
        if (ps.isEmpty()) return;
        String name = opp.startsWith("npc:") ? STORY_PEOPLE.getOrDefault(opp.substring(4), opp.substring(4)) : CharacterType.byId(opp).getDisplayName().getString();   // (Komatsu Norio: a story person)
        long seed = s.overworld().getRandom().nextLong();
        int[] left = {0}; boolean[] anyWon = {false};
        for (ServerPlayer p : ps) {
            if (com.xenowarriors.game.Rhythm.start(p, mode, level, name, opp, seed, res -> {
                if (res.won()) anyWon[0] = true;
                if (--left[0] > 0 || RUNS.get(r.host) != r) return;
                if (anyWon[0]) { rhythmWins++; next(s, r); return; }
                for (ServerPlayer q : players(s, r)) q.displayClientMessage(Component.literal(name + " won that one. Again!").withStyle(ChatFormatting.YELLOW), true);
                com.xenowarriors.skill.ServerScheduler.later(60, () -> { if (RUNS.get(r.host) == r && r.cur() != null && "rhythm".equals(r.cur().type())) rhythmStep(s, r, opp, level, mode); });
            })) left[0]++;
        }
        if (left[0] == 0) next(s, r);                                            // (nobody could play it: on with the story)
    }

    /** (Tests) story rhythm steps won. */
    public static int rhythmWins;

    private static void raceStep(MinecraftServer s, Run r, ServerLevel l, ParkourCourse.Course c, String racer, int tier) {
        StoryRaces.storyRace(r, players(s, r), c, l, racer, tier, won -> {
            if (RUNS.get(r.host) != r) return;
            if (won) { next(s, r); return; }
            for (ServerPlayer p : players(s, r)) p.displayClientMessage(Component.literal("Again! Back to the start line.").withStyle(ChatFormatting.YELLOW), true);
            com.xenowarriors.skill.ServerScheduler.later(40, () -> { if (RUNS.get(r.host) == r) raceStep(s, r, l, c, racer, tier); });
        });
    }

    /** (Tests) starts this storyline's mission at this step (0-based), straight into it. */
    /** (Tests) testStep's difficulty (-1: the host's own). */
    public static int testDiff = -1;

    public static boolean testStep(ServerPlayer host, String path, String missionId, int stepIndex) {
        StoryDefs.Path pd = StoryDefs.path(path);
        if (pd == null || pd.indexOf(missionId) < 0) return false;
        if (inRun(host)) quit(host, null);
        StoryDefs.Mission m = pd.missions().get(pd.indexOf(missionId));
        Run r = new Run(host.getUUID(), path, m, freeSlot(), false);
        r.diff = testDiff >= 0 ? testDiff : Story.difficulty(host);
        r.anyone = com.xenowarriors.character.CharacterLock.freePick(host);
        playAs(host, m, r);
        enter(host, r);
        RUNS.put(r.host, r);
        StoryAwards.start(r.host);
        r.step = stepIndex - 1;
        next(host.server, r);
        return true;
    }

    /** (Tests) beats every foe in one room of a split fight (0: yours, 1: the other). */
    public static void killRoomForTest(ServerPlayer p, int room) {
        Run r = runOf(p);
        ServerLevel l = world(p.server);
        if (r == null || l == null) return;
        for (UUID id : new ArrayList<>(r.foes)) if (r.foeRoom.getOrDefault(id, -1) == room && l.getEntity(id) instanceof Mob m) m.hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
    }

    /** (Tests) the step this player's run is on, and its downs (and the limit). */
    public static String stepForTest(ServerPlayer p) { Run r = runOf(p); return r == null || r.cur() == null ? "-" : r.cur().type() + "@" + r.cur().place() + " step " + r.step + " wave " + r.wave + " downs " + r.deaths + "/" + downLimit(r); }

    /** Visits the current storyline's hub: the people you've met, to talk to. */
    public static void visitHub(ServerPlayer host) { visitHub(host, null); }

    /** Visits a storyline's hub: the one asked for if it's yours now or finished (side missions go on after the story), else the current one. */
    public static void visitHub(ServerPlayer host, String want) {
        String why = blocked(host);
        if (why != null) { host.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true); return; }
        String path = want != null && !want.isEmpty() && (want.equals(Story.current(host)) || Story.pathDone(host, want)) ? want : Story.current(host);
        if (path == null) { List<String> d = new ArrayList<>(Story.done(host)); path = d.isEmpty() ? null : d.get(d.size() - 1); }
        StoryDefs.Path pd = StoryDefs.path(path);
        if (pd == null || pd.hub() == null) { host.displayClientMessage(Component.literal("No place to visit yet - start a storyline").withStyle(ChatFormatting.RED), true); return; }
        Run r = new Run(host.getUUID(), path, null, freeSlot(), true);
        r.phase = HUB;
        for (ServerPlayer p : party(host)) enter(p, r);
        RUNS.put(r.host, r);
        goTo(host.server, r, pd.hub());
        List<String> who = new ArrayList<>();
        for (String c : pd.npcs()) if (Story.met(host, c) && !botted(host.server, r, c)) who.add(c);
        spawnNpcs(host.server, r, who);
        for (ServerPlayer p : players(host.server, r)) { title(p, StoryScenes.title(pd.hub()), "Right-click someone to talk"); Story.sync(p); }
    }

    /** (Tests, videos) stands this player in a story place with these people around, like a hub visit. */
    public static void testPlace(ServerPlayer p, String place, List<String> who) {
        if (inRun(p)) quit(p, null);
        Run r = new Run(p.getUUID(), "rhalix", null, freeSlot(), true);
        r.phase = HUB;
        enter(p, r);
        RUNS.put(r.host, r);
        goTo(p.server, r, place);
        spawnNpcs(p.server, r, who);
        Story.sync(p);
    }

    /** (Tests) the enemies of this player's story fight right now. */
    public static List<Mob> testFoes(ServerPlayer p) {
        Run r = runOf(p);
        List<Mob> l = new ArrayList<>();
        ServerLevel w = world(p.server);
        if (r == null || w == null) return l;
        for (UUID id : r.foes) if (w.getEntity(id) instanceof Mob m && m.isAlive()) l.add(m);
        return l;
    }

    /** (Tests) this step's done: on to the next (a rap battle, say). */
    public static void skipStepForTest(ServerPlayer p) { Run r = runOf(p); if (r != null && !r.hub) next(p.server, r); }

    /** (Tests) the people standing around in this player's story place. */
    public static List<PartyBotEntity> testNpcs(ServerPlayer p) {
        Run r = runOf(p);
        List<PartyBotEntity> l = new ArrayList<>();
        ServerLevel w = world(p.server);
        if (r == null || w == null) return l;
        for (UUID id : r.npcs) if (w.getEntity(id) instanceof PartyBotEntity b) l.add(b);
        return l;
    }

    private static void enter(ServerPlayer p, Run r) {
        if (!r.hub && r.mission != null) sendAwayBots(r, p);
        else if (r.hub) hubBotsHome(p);
        r.members.add(p.getUUID());
        MEMBER.put(p.getUUID(), r.host);
        CompoundTag b = new CompoundTag();
        b.putString("dim", p.level().dimension().location().toString());
        b.putDouble("x", p.getX()); b.putDouble("y", p.getY()); b.putDouble("z", p.getZ()); b.putFloat("yaw", p.getYRot());
        p.getPersistentData().put(BACK, b);
    }

    static List<ServerPlayer> players(MinecraftServer s, Run r) {
        List<ServerPlayer> l = new ArrayList<>();
        for (UUID id : r.members) { ServerPlayer p = s.getPlayerList().getPlayer(id); if (p != null) l.add(p); }
        return l;
    }

    static void title(ServerPlayer p, String a, String b) {
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(8, 50, 12));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(a).withStyle(ChatFormatting.GOLD)));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal(b).withStyle(ChatFormatting.GRAY)));
    }

    /** Takes the party to a place (built the first time). */
    private static void goTo(MinecraftServer s, Run r, String place) {
        if (place == null || place.equals(r.place)) return;
        ServerLevel l = world(s);
        if (l == null) return;
        clearNpcs(s, r);
        StoryScenes.ensure(l, r.slot, place);
        StoryScenes.stockBarrels(l, r.slot, place);                                     // (healing potions in some of its barrels)
        r.place = place;
        int k = 0;
        for (ServerPlayer p : players(s, r)) {
            Vec3 at = StoryScenes.entry(r.slot, place, k++);
            p.teleportTo(l, at.x, at.y, at.z, 180F, 0F);
            p.fallDistance = 0;
        }
        for (UUID a : r.allies) {
            Entity e = l.getEntity(a);
            if (e != null) { Vec3 at = StoryScenes.entry(r.slot, place, k++); e.teleportTo(at.x, at.y, at.z); }
        }
    }

    // ------------------------------------------------------------------ the steps

    private static boolean ok(Run r, MinecraftServer s, String ifFlag) {
        if (ifFlag == null) return true;
        ServerPlayer h = s.getPlayerList().getPlayer(r.host);
        return h != null && Story.flag(h, ifFlag);
    }

    private static void next(MinecraftServer s, Run r) {
        clearFoes(s, r);
        unsplit(s, r);
        r.step++;
        StoryDefs.Step st = r.cur();
        while (st != null && !ok(r, s, st.ifFlag())) { r.step++; st = r.cur(); }
        if (st == null) { complete(s, r); return; }
        boolean seg = st.type().equals("drive") || st.type().equals("flight");   // (a vehicle segment: its own track, not a place)
        if (!seg) goTo(s, r, st.place());
        r.wave = 0; r.escaping = false;
        switch (st.type()) {
            case "fight", "survive" -> {
                clearNpcs(s, r);
                spawnAllies(s, r, st.allies());
                r.phase = st.type().equals("survive") ? SURVIVE : FIGHT;
                if (st.split()) splitUp(s, r);
                ServerLevel l = world(s);
                r.surviveUntil = (l == null ? 0 : l.getGameTime()) + st.seconds() * 20L;
                spawnWave(s, r);
                for (ServerPlayer p : players(s, r)) p.displayClientMessage(Component.literal(r.objective()).withStyle(ChatFormatting.YELLOW), true);
                if (st.dark()) for (ServerPlayer p : players(s, r)) com.xenowarriors.mikiko.DarkMode.story(p);   // (Mikiko goes dark for it)
            }
            case "drive", "flight" -> {                                               // a vehicle segment (StoryVehicles): drive away from the chasers / fly the rings
                clearNpcs(s, r);
                r.phase = RUN;
                ServerLevel l = world(s);
                if (l == null || !VehicleTrack.is(st.place())) { next(s, r); return; }
                r.place = null;                                                     // (off the places: the next step takes everyone back to one)
                StoryVehicles.start(r, players(s, r), l, st, won -> { if (RUNS.get(r.host) == r && won) next(s, r); });
            }
            case "rhythm" -> {                                                       // a rap battle / dance-off (the rhythm game): everyone plays; anyone winning wins it, else again
                r.phase = RUN;
                String opp = st.npcs() == null || st.npcs().isEmpty() ? null : st.npcs().get(0);
                if (opp == null) { next(s, r); return; }
                rhythmStep(s, r, opp, Math.max(1, Math.min(5, st.seconds() <= 0 ? 2 : st.seconds())), st.obj() != null && st.obj().toLowerCase(java.util.Locale.ROOT).contains("dance") ? "dance" : "rap");
            }
            case "race" -> {                                                         // a race against someone on the step's course: lose and it's raced again
                clearNpcs(s, r);
                r.phase = RUN;
                ServerLevel l = world(s);
                ParkourCourse.Course c = l == null ? null : StoryScenes.course(l, r.slot, st.place());
                String racer = st.npcs() == null || st.npcs().isEmpty() ? null : st.npcs().get(0);
                if (c == null || racer == null || !StoryRaces.racer(racer)) { next(s, r); return; }
                int tier = Math.max(1, st.seconds() <= 0 ? 5 : st.seconds());          // (its "seconds": the racer's level, 1-10)
                raceStep(s, r, l, c, racer, tier);
            }
            case "run" -> {                                                          // a timed run: start line to the finish arch before the time's up
                clearNpcs(s, r);
                r.phase = RUN;
                ServerLevel l = world(s);
                ParkourCourse.Course c = l == null ? null : StoryScenes.course(l, r.slot, st.place());
                if (c == null) { next(s, r); return; }
                StoryRaces.timed(r, players(s, r), c, l, st.seconds(), won -> {
                    if (RUNS.get(r.host) != r) return;
                    if (won) next(s, r);
                    else close(s, r, "Out of time - the mission failed. Start it again from the Story menu.");
                });
            }
            default -> {
                r.phase = SCENE;
                List<String> who = new ArrayList<>();
                Set<String> sitters = new HashSet<>();
                for (String c0 : st.npcs()) {
                    String c = c0;
                    if (c.endsWith(SIT_MARK)) { c = c.substring(0, c.length() - SIT_MARK.length()); sitters.add(c); }   // ("max+sit": sits for the scene)
                    if (c.startsWith("npc:") || CharacterType.byId(bodyOf(c)) != CharacterType.NONE) who.add(c);
                }
                clearNpcs(s, r);                            // (this scene's people only)
                spawnNpcs(s, r, who);
                if (!sitters.isEmpty()) seat(s, r, sitters);
                List<StoryDefs.Line> lines = new ArrayList<>();
                if (!r.greeted && r.size() > 1) { r.greeted = true; lines.add(partyLine(r)); }   // (a party: who's here, by name, at the mission's first scene)
                if (asPlayed(s, r) && !r.asTold) {                                  // (a protagonist's mission: said once, at its first scene)
                    r.asTold = true;
                    String nm = CharacterType.byId(r.mission.as()).getDisplayName().getString();
                    lines.add(new StoryDefs.Line("narrator", null, "This part of the story is " + nm + "'s - you play as " + nm + ".",
                            Map.of("group", "This part of the story is " + nm + "'s - the host plays as " + nm + ", and everyone else comes along as themselves."), null, null, List.of()));
                }
                lines.addAll(st.lines());
                if (!r.egged) {                                                     // Easter egg: someone reacts to a player named like a story character
                    StoryDefs.Line egg = StoryNamesakes.line(s, r, st.lines());
                    if (egg != null) {
                        r.egged = true;
                        int at = lines.size() - st.lines().size();                    // (after the scene's opening line, if it's a plain one)
                        if (!st.lines().isEmpty() && st.lines().get(0).choice().isEmpty()) at++;
                        lines.add(Math.min(at, lines.size()), egg);
                    }
                }
                if (!r.distTold) {                                                  // a Distortion in the party: someone remarks on it, once a mission
                    StoryDefs.Line dl = StoryDistortion.line(s, r, st.lines());
                    if (dl != null) {
                        r.distTold = true;
                        int at = lines.size() - st.lines().size();
                        if (!st.lines().isEmpty() && st.lines().get(0).choice().isEmpty()) at++;
                        lines.add(Math.min(at, lines.size()), dl);
                    }
                }
                dialogue(s, r, filter(s, r, lines), "step");
            }
        }
        for (ServerPlayer p : players(s, r)) Story.sync(p);
    }

    private static List<StoryDefs.Line> filter(MinecraftServer s, Run r, List<StoryDefs.Line> in) {
        List<StoryDefs.Line> out = new ArrayList<>();
        for (StoryDefs.Line l : in) {
            if (l.choice().isEmpty() && l.text(r.size(), r.sky).isEmpty()) continue;     // (a line only for parties - or only for playing alone)
            if (l.ifFlag() != null && !ok(r, s, l.ifFlag())) continue;
            if (l.unlessFlag() != null && ok(r, s, l.unlessFlag())) continue;
            if (asPlayed(s, r) && r.size() == 1 && "you".equals(l.s()) && l.choice().isEmpty()) continue;   // (played as its protagonist, alone: nobody else is "you")
            out.add(l);
        }
        return out;
    }

    /**
     * Who picks the story's choices: a player playing their own character (one of yours - not a story character) - the
     * host if they are, else the first one in the party who is. Null: everyone's playing story characters - no choices.
     */
    static ServerPlayer chooser(MinecraftServer s, Run r) {
        ServerPlayer h = s.getPlayerList().getPlayer(r.host);
        if (h != null && StoryDefs.EPISODES.equals(r.path)) return h;              // (a character's episode: whoever plays them decides for them)
        if (h != null && com.xenowarriors.character.ModCapabilities.getType(h) == CharacterType.YOU) return h;
        for (ServerPlayer p : players(s, r)) if (com.xenowarriors.character.ModCapabilities.getType(p) == CharacterType.YOU) return p;
        return null;
    }

    /** Who reads the dialogue on now: the one picking its choice - or the host, if they've gone (or there's no choice). */
    static UUID controller(MinecraftServer s, Run r) {
        if (r.controller == null || r.controller.equals(r.host)) return r.host;
        ServerPlayer c = s.getPlayerList().getPlayer(r.controller);
        return c != null && players(s, r).contains(c) ? r.controller : r.host;
    }

    /** (Tests) a scene with a choice in it, for this player's run: true if it went its first way without asking (nobody playing their own character). */
    public static boolean autoChoiceForTest(ServerPlayer p) {
        Run r = runOf(p);
        if (r == null) return false;
        int a = autoChoices;
        StoryDefs.Line after = new StoryDefs.Line("narrator", null, "(test) after the choice", Map.of(), null, null, List.of());
        StoryDefs.Line q = new StoryDefs.Line("narrator", null, "(test) which way?", Map.of(), null, null,
                List.of(new StoryDefs.Choice("First", "xw_test_autochoice", List.of(after)), new StoryDefs.Choice("Second", null, List.of())));
        dialogue(p.server, r, List.of(q, after), "test");
        return r.asking == null && autoChoices == a + 1 && Story.flag(p, "xw_test_autochoice");
    }

    /** (Tests) choices made for a party with nobody playing their own character. */
    public static int autoChoices;

    /** Sends lines up to (and including) the next choice to everyone; the rest waits for the host (or, at a choice, whoever picks it). */
    private static void dialogue(MinecraftServer s, Run r, List<StoryDefs.Line> lines, String ctx) {
        quiet(s, r);
        List<StoryDefs.Line> chunk = new ArrayList<>();
        r.asking = null;
        ServerPlayer picker = chooser(s, r);
        lines = new ArrayList<>(lines);
        int i = 0;
        for (; i < lines.size(); i++) {
            StoryDefs.Line l = lines.get(i);
            if (!l.choice().isEmpty() && picker == null) {                        // (nobody playing their own character: no choice - the story goes its first way)
                StoryDefs.Choice c = l.choice().get(0);
                if (c.set() != null) for (ServerPlayer m : players(s, r)) Story.setFlag(m, c.set());
                List<StoryDefs.Line> after = new ArrayList<>(c.reply());
                after.addAll(lines.subList(i + 1, lines.size()));
                List<StoryDefs.Line> head = new ArrayList<>(lines.subList(0, i));
                head.addAll(filter(s, r, after));
                lines = head;
                autoChoices++;
                i--;
                continue;
            }
            chunk.add(l);
            if (!l.choice().isEmpty()) { r.asking = l; i++; break; }
        }
        r.controller = r.asking != null && picker != null ? picker.getUUID() : r.host;
        if (chunk.isEmpty() && i >= lines.size()) { r.rest = new ArrayList<>(); r.ctx = ctx; finishDialogue(s, r, ctx); return; }
        r.rest = new ArrayList<>(lines.subList(Math.min(i, lines.size()), lines.size()));
        r.ctx = ctx;
        CompoundTag t = lineTag(s, r, chunk);
        t.putString("ctx", ctx);
        t.putString("place", r.place == null ? "" : StoryScenes.title(r.place));
        StoryDefs.Step cs = r.cur();
        if (cs != null && (cs.cine() || testCine) && (ctx.equals("step") || ctx.equals("escape"))) t.putBoolean("cine", true);   // (a big moment: a cutscene)
        boolean sceneCut = cs != null && t.getBoolean("cine") && ctx.equals("step");
        for (ServerPlayer p : players(s, r)) {                                    // (a cutscene you're not in: you watch it, unseen - spectating)
            if (sceneCut && !inScene(cs, com.xenowarriors.character.ModCapabilities.getType(p))) spectate(p); else unspectate(p);
        }
        r.last = t.copy();
        for (ServerPlayer p : players(s, r)) {
            CompoundTag mine = t.copy();
            mine.putBoolean("host", p.getUUID().equals(controller(s, r)));
            ModNetwork.sendToPlayer(new StoryDialoguePacket(mine), p);
        }
    }

    // ------------------------------------------------------------------ cutscenes you're not in

    static final String SPEC_BACK = "xw_story_spec";
    /** (Tests) */
    public static int spectated, unspectated;

    /** Is this character in this scene: someone in it (there, talking, met) - or anyone, if "you" have lines in it? */
    static boolean inScene(StoryDefs.Step st, CharacterType t) {
        Set<String> in = new HashSet<>();
        java.util.function.Consumer<String> add = tok -> {
            if (tok == null || tok.startsWith("npc:")) return;
            String k = tok.endsWith(SIT_MARK) ? tok.substring(0, tok.length() - SIT_MARK.length()) : tok;
            in.add(bodyOf(k)); in.add(soulOf(k));
        };
        st.npcs().forEach(add); st.allies().forEach(add); st.meet().forEach(add);
        for (StoryDefs.Line l : st.lines()) { add.accept(l.s()); for (StoryDefs.Choice c : l.choice()) for (StoryDefs.Line r : c.reply()) add.accept(r.s()); }
        return in.contains("you") || in.contains(t.getId());
    }

    /** Out of sight for a cutscene they're not in: spectator mode (body, armour and weapons unseen) - their own game mode kept, for after. */
    static void spectate(ServerPlayer p) {
        if (p instanceof net.minecraftforge.common.util.FakePlayer || p.isSpectator()) return;
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        pers.putString(SPEC_BACK, p.gameMode.getGameModeForPlayer().getName());
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
        p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        spectated++;
    }

    /** Back in their own game mode after a cutscene they weren't in. */
    public static void unspectate(ServerPlayer p) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!pers.contains(SPEC_BACK)) return;
        net.minecraft.world.level.GameType g = net.minecraft.world.level.GameType.byName(pers.getString(SPEC_BACK), net.minecraft.world.level.GameType.SURVIVAL);
        pers.remove(SPEC_BACK);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
        if (p.isSpectator()) p.setGameMode(g);
        unspectated++;
    }

    /** (Tests) whether this character is in this mission step's scene. */
    public static boolean inSceneForTest(String path, String mission, int step, String id) {
        StoryDefs.Path pd = StoryDefs.path(path);
        return pd != null && inScene(pd.missions().get(pd.indexOf(mission)).steps().get(step), CharacterType.byId(id));
    }

    /** (Tests) every scene a cutscene. */
    public static boolean testCine;

    /** The lines as the clients show them (variants picked for this party). */
    static CompoundTag lineTag(MinecraftServer s, Run r, List<StoryDefs.Line> chunk) {
        CompoundTag t = new CompoundTag();
        ListTag ls = new ListTag();
        String names = names(s, r);
        String you = r.size() > 1 ? names : names.isEmpty() ? "you" : names;
        for (StoryDefs.Line l : chunk) ls.add(lineTag(l, r.size(), r.sky, you, names));
        t.put("lines", ls);
        return t;
    }

    /** What the story calls one of its players: their own character's name (a You), else their player name. */
    static String nameOf(ServerPlayer p) {
        return com.xenowarriors.character.ModCapabilities.getType(p) == CharacterType.YOU ? com.xenowarriors.you.You.name(p) : p.getGameProfile().getName();
    }

    /** Everyone on the mission by name, the host first: "Ana", "Ana and Ben", "Ana, Ben and Cal". */
    static String names(MinecraftServer s, Run r) {
        List<String> n = new ArrayList<>();
        ServerPlayer h = s.getPlayerList().getPlayer(r.host);
        if (h != null) n.add(nameOf(h));
        for (ServerPlayer p : players(s, r)) if (!p.getUUID().equals(r.host)) n.add(nameOf(p));
        return join(n);
    }

    static String join(List<String> n) {
        if (n.isEmpty()) return "";
        if (n.size() == 1) return n.get(0);
        return String.join(", ", n.subList(0, n.size() - 1)) + " and " + n.get(n.size() - 1);
    }

    private static final String[] COUNT = {"", "one", "two", "three", "four"};

    static CompoundTag lineTag(StoryDefs.Line l, int size, boolean sky, String you) { return lineTag(l, size, sky, you, you); }

    /** A line as the clients show it: {you} / {You} (your name - everyone's in a party), {names} (everyone's), {count} ("two", "three"...). */
    static CompoundTag lineTag(StoryDefs.Line l, int size, boolean sky, String you, String names) {
        CompoundTag c = new CompoundTag();
        c.putString("s", l.s() == null ? "narrator" : l.s());
        if (l.n() != null) c.putString("n", l.n());
        String text = l.text(size, sky).replace("{you}", you).replace("{You}", you.isEmpty() ? you : Character.toUpperCase(you.charAt(0)) + you.substring(1))
                .replace("{names}", names).replace("{count}", COUNT[Math.max(0, Math.min(4, size))]);
        c.putString("t", text);
        if (l.variants().containsKey("shot")) c.putString("shot", l.variants().get("shot"));   // (a cutscene's camera for this line)
        if (l.variants().containsKey("fx")) c.putString("fx", l.variants().get("fx"));
        if (l.variants().containsKey("anim")) c.putString("anim", l.variants().get("anim"));   // (a cutscene line's own gesture)
        if (!l.choice().isEmpty()) {
            ListTag ch = new ListTag();
            for (StoryDefs.Choice o : l.choice()) ch.add(net.minecraft.nbt.StringTag.valueOf(o.text()));
            c.put("choice", ch);
        }
        return c;
    }

    /** The host finished reading (and picked a choice, if there was one). */
    /** (Tests) lines the host moved on that the others followed. */
    public static int linesRelayed;

    /** The host (whoever moves the story on) went to line {@code i} of the scene: everyone else's dialogue follows - all on the same line. */
    public static void hostLine(ServerPlayer p, String ctx, int i) {
        Run r = runOf(p);
        if (r == null || !p.getUUID().equals(controller(p.server, r)) || !ctx.equals(r.ctx) || i < 0) return;
        if (r.last != null) r.last.putInt("at", i);                              // (a scene brought back - Resume scene - opens where they were)
        CompoundTag t = new CompoundTag();
        t.putBoolean("follow", true); t.putString("ctx", ctx); t.putInt("i", i);
        for (ServerPlayer m : players(p.server, r)) if (m != p) ModNetwork.sendToPlayer(new StoryDialoguePacket(t), m);
        linesRelayed++;
    }

    public static void dialogueDone(ServerPlayer p, String ctx, int choice) {
        if (ctx.startsWith("side:")) { StorySides.dialogueDone(p, ctx, choice); return; }
        if (ctx.startsWith("rerace:")) { StorySides.rematchDone(p, ctx, choice); return; }   // (after a race: the next level right away)
        if (ctx.startsWith("seg:")) { StoryVehicles.choice(p, choice); return; }   // (a flight segment: helicopter or run)
        Run r = runOf(p);
        if (r == null || !p.getUUID().equals(controller(p.server, r)) || !ctx.equals(r.ctx)) return;
        MinecraftServer s = p.server;
        List<StoryDefs.Line> more = new ArrayList<>();
        if (r.asking != null) {
            int i = Math.max(0, Math.min(r.asking.choice().size() - 1, choice));
            StoryDefs.Choice c = r.asking.choice().get(i);
            if (c.set() != null) for (ServerPlayer m : players(s, r)) Story.setFlag(m, c.set());
            more.addAll(c.reply());
        }
        more.addAll(r.rest);
        more = filter(s, r, more);
        if (!more.isEmpty()) { dialogue(s, r, more, ctx); return; }
        finishDialogue(s, r, ctx);
    }

    /** The dialogue's over: the step goes on (or the boss's escape). */
    private static void finishDialogue(MinecraftServer s, Run r, String ctx) {
        r.asking = null; r.rest = new ArrayList<>(); r.controller = r.host;
        for (ServerPlayer p : players(s, r)) unspectate(p);
        if (ctx.equals("escape")) { r.escaping = false; advanceWave(s, r); return; }
        if (ctx.equals("step")) {
            StoryDefs.Step st = r.cur();
            if (st != null) for (ServerPlayer m : players(s, r)) {
                for (String c : st.meet()) { Story.meet(m, c); StoryLevels.raise(m, c, StoryLevels.floor(r.mission)); }   // (met now: up to this mission's level)
                boolean msky = com.xenowarriors.character.Race.of(m).skylanderKind();
                if (msky) for (var e : st.skyBond().entrySet())
                    if (com.xenowarriors.party.Bonds.level(m, e.getKey()) < e.getValue()) com.xenowarriors.party.Bonds.set(m, e.getKey(), e.getValue(), 0);
            }
            next(s, r);
        }
    }

    // ------------------------------------------------------------------ fights

    private static void spawnAllies(MinecraftServer s, Run r, List<String> who) {
        ServerPlayer h = s.getPlayerList().getPlayer(r.host);
        ServerLevel l = world(s);
        if (h == null || l == null) return;
        Set<String> have = present(s, r);                                              // (no doubles: anyone's bot, a played character, an ally)
        int k = 4;
        for (String c : who) {
            CharacterType t = CharacterType.byId(bodyOf(c));
            if (t == CharacterType.NONE || taken(have, c)) continue;
            String card = StoryCards.cardFor(c, r.path, r.mission == null ? null : r.mission.id());
            if (card != null) for (ServerPlayer pl : players(s, r)) StoryCards.show(pl, card);
            StoryLevels.raise(h, t.getId(), StoryLevels.floor(r.mission));          // (up to this mission's level first)
            PartyBotEntity b = com.xenowarriors.bot.PartyBots.spawn(h, t, new CompoundTag());
            if (b == null) continue;
            possess(b, c);
            pastLook(b, r, c);
            b.addTag(BOT_TAG);
            b.getPersistentData().putBoolean("xw_journey_bot", true);
            com.xenowarriors.bot.PartyBots.storyAlly(b, h);                       // (as strong as when they're in your party - their gear too; revivable)
            Vec3 at = StoryScenes.entry(r.slot, r.place, k++);
            b.teleportTo(at.x, at.y, at.z);
            r.allies.add(b.getUUID());
            have.add(c); have.add(bodyOf(c)); have.add(soulOf(c));
        }
    }

    private static void spawnWave(MinecraftServer s, Run r) {
        StoryDefs.Step st = r.cur();
        ServerLevel l = world(s);
        if (st == null || l == null || st.waves().isEmpty()) return;
        if (r.wave == 0 && !r.hub) for (ServerPlayer p : players(s, r)) StoryLevels.missionStarted(p, r.mission);   // (everyone you've met: up to this mission's level)
        List<StoryDefs.Spawn> w = st.waves().get(Math.min(r.wave, st.waves().size() - 1));
        for (StoryDefs.Spawn sp : w) { String card = StoryCards.cardForEntity(sp.e(), r.path); if (card != null) for (ServerPlayer pl : players(s, r)) StoryCards.show(pl, card); }   // (a foe with a title card: shown the first time)
        for (StoryDefs.Spawn sp : w) if (corrupted(sp.e())) { nightFor(s); break; }       // (C-souls: it's night first)
        List<ServerPlayer> ps = players(s, r);
        float dmz = com.xenowarriors.compat.DmzScaling.partyScale(ps);
        if (!dmzHard()) dmz = 1F + (dmz - 1F) * 0.8F;                                  // (with DragonMineZ: all of it)
        r.lastCombat = l.getGameTime();
        r.bots = 0;                                                                      // (a bigger party: a harder fight)
        for (ServerPlayer p : ps) for (PartyBotEntity b : com.xenowarriors.bot.PartyBots.bots(p)) if (b.isAlive() && !b.getTags().contains(BOT_TAG)) r.bots++;
        List<LivingEntity> teamA = new ArrayList<>(), teamB = new ArrayList<>();
        if (r.split) teams(s, r, teamA, teamB);
        float shareB = teamA.isEmpty() || teamB.isEmpty() ? 0F : Math.max(0.3F, Math.min(0.7F, teamB.size() / (float) (teamA.size() + teamB.size())));   // (each side's foes by how many hold it)
        int made = 0;
        List<BlockPos> seeds = new ArrayList<>();                                        // (only where you can get to them: not inside a shut building or a wall)
        for (ServerPlayer p : ps) if (p.level() == l) seeds.add(p.blockPosition());
        for (LivingEntity e : teamA) if (e.level() == l) seeds.add(e.blockPosition());          // (a split fight: both rooms)
        for (LivingEntity e : teamB) if (e.level() == l) seeds.add(e.blockPosition());
        for (ServerPlayer p : ps) for (PartyBotEntity b : com.xenowarriors.bot.PartyBots.bots(p)) if (b.level() == l && StoryScenes.inArea(b)) seeds.add(b.blockPosition());
        Set<BlockPos> reach = StoryScenes.reachable(l, r.slot, r.place, seeds);
        for (StoryDefs.Spawn sp : w) {
            int n = sp.boss() ? 1 : sp.n() + (r.size() - 1) + r.bots / 2 + (dmzHard() && !"dummy".equals(sp.e()) ? 1 : 0)
                    + ("dummy".equals(sp.e()) ? 0 : Story.DIFF_EXTRA[r.diff]);
            for (int i = 0; i < n; i++) {
                Mob m = create(l, sp, StoryScenes.center(r.slot, r.place), i == 0);
                if (m == null) continue;
                // a split fight: some of each wave come into the other room (never the boss)
                int room = shareB > 0 && !sp.boss() && (made++ * shareB) % 1F + shareB >= 1F ? 1 : 0;
                Vec3 at = null;
                boolean clear = false;
                for (int t = 0; t < 10 && !clear; t++) {                           // (somewhere it can stand, not inside a wall or a pillar)
                    at = StoryScenes.fit(r.split && shareB > 0 ? roomSpot(r, room, l.getRandom()) : StoryScenes.spawnSpot(r.slot, r.place, l.getRandom()), reach);
                    m.moveTo(at.x, at.y, at.z, l.getRandom().nextFloat() * 360F, 0F);
                    clear = l.noCollision(m);
                }
                if (!clear && reach != null && !reach.isEmpty()) {                 // (all ten tried were blocked: any open spot you can get to)
                    List<BlockPos> open = new ArrayList<>(reach);
                    for (int t = 0; t < 24 && !clear; t++) {
                        BlockPos o = open.get(l.getRandom().nextInt(open.size()));
                        m.moveTo(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, l.getRandom().nextFloat() * 360F, 0F);
                        clear = l.noCollision(m);
                    }
                }
                if (reach != null && !reach.isEmpty()) { spawnedAll++; BlockPos f = m.blockPosition(); if (reach.contains(f) || reach.contains(f.below())) spawnedReach++; }
                prepare(m, sp, r, dmz);
                l.addFreshEntity(m);
                l.sendParticles(ParticleTypes.PORTAL, m.getX(), m.getY() + 1, m.getZ(), 20, .4, .6, .4, .3);
                if (shareB > 0) {
                    r.foeRoom.put(m.getUUID(), room);
                    List<LivingEntity> team = room == 1 ? teamB : teamA;
                    m.setTarget(team.get(l.getRandom().nextInt(team.size())));
                } else if (!ps.isEmpty()) m.setTarget(ps.get(l.getRandom().nextInt(ps.size())));
                r.foes.add(m.getUUID());
                if (sp.boss() && sp.escape() > 0) r.escapes.put(m.getUUID(), sp.escape());
            }
        }
    }

    /** A C-soul or other corrupted foe (they fade, sink or are cleansed in daylight). */
    public static boolean corrupted(String e) {
        return e != null && (e.contains("soul") || e.contains("corrupted"));
    }

    /**
     * Before a mission's C-souls show up it turns night (the world's clock - the story's places and the overworld
     * share it), so they don't fade in the sun. Missions' C-souls also stand daylight now (MISSION, see CorruptedSoulEntity).
     */
    public static void nightFor(MinecraftServer s) {
        ServerLevel ow = s.overworld();
        long t = ow.getDayTime(), day = Math.floorMod(t, 24000L);
        if (day >= 13000L && day < 23000L) return;                                     // (night already)
        ow.setDayTime(t - day + (day >= 23000L ? 24000L : 0L) + 13500L);               // (tonight - or the next one, past dawn)
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (Story.active(p))
            p.displayClientMessage(Component.literal("Night falls...").withStyle(ChatFormatting.DARK_PURPLE), true);
    }

    /** One of the story's enemies (a side mission's too), by its code (see the story JSON files). */
    public static Mob makeFoe(ServerLevel l, StoryDefs.Spawn sp, BlockPos at) { return create(l, sp, at, true); }

    private static Mob create(ServerLevel l, StoryDefs.Spawn sp, BlockPos c, boolean first) {
        String e = sp.e() == null ? "sky_hater" : sp.e();
        Entity en = null;
        try {
            if (e.startsWith("look:")) {                                                  // a person with their own look (Doctor Sku, Natturo, Kiara...): "look:<key>"
                var h = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(l);
                if (h != null) {
                    String key = e.substring(5);
                    h.moveTo(c.getX(), c.getY() + 1, c.getZ());
                    try { h.finalizeSpawn(l, l.getCurrentDifficultyAt(c), MobSpawnType.EVENT, null, null); } catch (Throwable ignored) {}
                    h.makeStoryFighter(sp.boss() ? 60F : 36F, sp.boss() ? 6F : 4.5F);
                    h.setLook(PEOPLE_LOOK.getOrDefault(key, key));
                    if (sp.name() == null) h.setCustomName(Component.literal(STORY_PEOPLE.getOrDefault(key, key)).withStyle(ChatFormatting.RED));
                    var w = PEOPLE_WEAPON.get(key);
                    if (w != null) h.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(w.get()));
                }
                en = h;
            } else if (e.startsWith("elementalist@")) {                                // a spell caster who looks like someone ("elementalist@char_zane": Chipped Zane)
                var m = com.xenowarriors.foes.Foes.ELEMENTALIST.get().create(l);
                if (m != null) { m.moveTo(c.getX(), c.getY() + 1, c.getZ()); m.setLookKey(e.substring(e.indexOf('@') + 1)); }
                en = m;
            } else if (e.startsWith("sr:")) {
                var m = com.xenowarriors.sr.SrEntities.SR_MEMBER.get().create(l);
                String who = e.substring(3), host = "";                                    // "sr:ava@kyrie": Ava, in Kyrie's body
                if (who.contains("@")) { host = who.substring(who.indexOf('@') + 1); who = who.substring(0, who.indexOf('@')); }
                int idx = Arrays.asList(com.xenowarriors.sr.SrMemberEntity.NAMED).indexOf(who);
                if (m != null) { m.moveTo(c.getX(), c.getY() + 1, c.getZ()); m.setup(idx < 0 ? 0 : 2 + idx, c); m.setHost(host); }
                en = m;
            } else switch (e) {
                case "sky_hater", "gang" -> {
                    var h = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(l);
                    if (h != null) {
                        h.moveTo(c.getX(), c.getY() + 1, c.getZ());
                        try { h.finalizeSpawn(l, l.getCurrentDifficultyAt(c), MobSpawnType.EVENT, null, null); } catch (Throwable ignored) {}
                        h.makeRaider(sp.captain() && first);
                        if (e.equals("gang")) { h.setCustomName(Component.literal(sp.captain() && first ? "Gang Boss" : "Gang Member").withStyle(ChatFormatting.RED)); h.setGang(true); }   // (their own clothes)
                    }
                    en = h;
                }
                case "sr" -> { var m = com.xenowarriors.sr.SrEntities.SR_MEMBER.get().create(l); if (m != null) { m.moveTo(c.getX(), c.getY() + 1, c.getZ()); m.setup(l.getRandom().nextInt(2), c); } en = m; }
                case "gov", "gov_elite" -> { var g = com.xenowarriors.gov.GovEntities.GOV_AGENT.get().create(l); if (g != null) { g.moveTo(c.getX(), c.getY() + 1, c.getZ()); g.setup(true, e.equals("gov_elite") ? 2 : 1, c); } en = g; }
                case "knight", "skylander" -> en = byId(l, "xenowarriors:royal_guard");
                case "csoul_boss" -> en = com.xenowarriors.corrupted.ModCorrupted.C_SOUL.get().create(l);
                case "dark_mikiko" -> {                                                  // Mikiko gone dark (his C-soul form): a fighter with his look
                    var h = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(l);
                    if (h != null) {
                        h.moveTo(c.getX(), c.getY() + 1, c.getZ());
                        try { h.finalizeSpawn(l, l.getCurrentDifficultyAt(c), MobSpawnType.EVENT, null, null); } catch (Throwable ignored) {}
                        h.makeStoryFighter(60F, 6F);
                        h.setLook("dark_mikiko");
                        h.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.DARK_BLADE.get()));   // (his dark blade)
                        h.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0F);
                        h.addTag(DARK_BLADE_TAG);
                    }
                    en = h;
                }
                case "kyle_clone" -> {                                                   // one of Kyle's clones (Clone Clone): his look - and they split when beaten
                    var h = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(l);
                    if (h != null) {
                        h.moveTo(c.getX(), c.getY() + 1, c.getZ());
                        try { h.finalizeSpawn(l, l.getCurrentDifficultyAt(c), MobSpawnType.EVENT, null, null); } catch (Throwable ignored) {}
                        h.makeStoryFighter(30F, 4F);
                        h.setLook("kyle_clone");
                        h.addTag(CLONE_TAG);
                    }
                    en = h;
                }
                case "ultima", "ultima_proto" -> en = byId(l, "xenowarriors:ultima_prototype");
                case "wolf" -> en = EntityType.WOLF.create(l);
                case "bear" -> en = EntityType.POLAR_BEAR.create(l);
                case "dummy" -> {
                    var h = EntityType.HUSK.create(l);
                    if (h != null) { h.setNoAi(true); h.setCustomName(Component.literal("Target")); h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(12); h.setHealth(12); }
                    en = h;
                }
                default -> en = byId(l, e.contains(":") ? e : "xenowarriors:" + e);
            }
        } catch (Throwable x) {
            XenoWarriors.LOGGER.warn("Story: couldn't make {}", e, x);
        }
        if (!(en instanceof Mob m)) { if (en != null) en.discard(); return null; }
        m.getPersistentData().putBoolean(com.xenowarriors.corrupted.CorruptedSoulEntity.MISSION, true);   // (a mission's: daylight doesn't send it away)
        return m;
    }

    private static Entity byId(ServerLevel l, String id) {
        EntityType<?> t = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));
        if (t == null) return null;
        Entity e = t.create(l);
        if (e instanceof Mob m) try { m.finalizeSpawn(l, l.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.EVENT, null, null); } catch (Throwable ignored) {}
        return e;
    }

    /** A story enemy's set level (EnemyScaling uses it instead of pulling toward the nearest player's): from the Karma Level the mission needs. */
    public static final String FOE_LEVEL = "xw_story_lvl";
    /** Its level makes it stronger, as an ordinary enemy's does (Normal and up). */
    public static final String FOE_LEVEL_COUNTS = "xw_story_lvl_counts";
    /** Karma Level per enemy level, and a boss's extra levels. */
    public static final int KL_PER_LEVEL = 400, BOSS_LEVELS = 5;

    static int foeLevel(Run r, StoryDefs.Spawn sp) { return foeLevel(r, sp, 0); }

    /**
     * The level, by difficulty (the user: on Very Hard they were far too low - each mode harder the higher you go): Story
     * keeps the mission's own; from Normal up they're at least as strong as the party (its average Character Level),
     * more so the higher the mode, and the mission's own level is raised too. Bosses get more extra levels the harder it is.
     */
    static int foeLevel(Run r, StoryDefs.Spawn sp, int party) { return foeLevel(r.mission == null ? 0 : r.mission.karma(), r.diff, sp.boss(), party); }

    /** (The rule, on its own: the mission's Karma Level, the difficulty, a boss or not, the party's level.) */
    public static int foeLevel(int karma, int diff, boolean boss, int party) {
        int base = Math.max(1, karma / KL_PER_LEVEL + 1);
        int d = Math.max(0, Math.min(Story.DIFFS.length - 1, diff));
        int lvl = switch (d) {
            case 0 -> base;
            case 1 -> Math.max(base, Math.round(party * 0.75F));
            case 2 -> Math.max(Math.round(base * 1.4F) + 2, Math.round(party * 0.95F) + 2);
            case 3 -> Math.max(Math.round(base * 1.8F) + 5, Math.round(party * 1.1F) + 5);
            default -> Math.max(Math.round(base * 2.5F) + 10, Math.round(party * 1.3F) + 10);
        };
        return lvl + (boss ? BOSS_DIFF_LEVELS[d] : 0);
    }
    /** A boss's extra levels, by difficulty. */
    static final int[] BOSS_DIFF_LEVELS = {BOSS_LEVELS, 6, 8, 10, 15};

    /** The party's average Character Level (the players in the run). */
    static int partyLevel(MinecraftServer s, Run r) {
        int n = 0, sum = 0;
        if (s != null) for (ServerPlayer p : players(s, r)) { sum += com.xenowarriors.stats.Stats.characterLevel(p); n++; }
        return n == 0 ? 1 : sum / n;
    }

    /** Stronger with the mission's level and the party's size; bosses get a name and a boss-sized health pool. The enemies' level is set by the mission (not the party's power). */
    private static void prepare(Mob m, StoryDefs.Spawn sp, Run r, float dmz) {
        m.addTag(FOE_TAG);
        m.addTag("xw_pack");
        m.setPersistenceRequired();
        m.getPersistentData().putString("xw_story_run", r.host.toString());
        if (!"dummy".equals(sp.e())) {
            m.getPersistentData().putInt(FOE_LEVEL, foeLevel(r, sp, partyLevel(m.getServer(), r)));   // (a set level for the mission and its difficulty)
            if (r.diff > 0) m.getPersistentData().putBoolean(FOE_LEVEL_COUNTS, true);              // (from Normal up the level counts: more health, harder hits - EnemyScaling)
        }
        int lvl = r.mission == null ? 1 : r.mission.lvl();
        var mh = m.getAttribute(Attributes.MAX_HEALTH);
        if (mh != null && !"dummy".equals(sp.e())) {
            if (sp.boss()) mh.setBaseValue(Math.min(mh.getBaseValue(), 60 + 25 * lvl) * ("ultima".equals(sp.e()) ? 2.0 : 1.0));
            mh.addPermanentModifier(new AttributeModifier(HP, "Story", (0.15 * lvl) + PARTY_HP * (r.size() - 1) + BOT_HP * r.bots, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        var md = m.getAttribute(Attributes.ATTACK_DAMAGE);
        if (md != null && !"dummy".equals(sp.e())) md.addPermanentModifier(new AttributeModifier(DMG, "Story", 0.1 * lvl + PARTY_DMG * (r.size() - 1) + BOT_DMG * r.bots, AttributeModifier.Operation.MULTIPLY_TOTAL));
        if ("gov_elite".equals(sp.e()) && mh != null) mh.setBaseValue(mh.getBaseValue() * 1.6);
        if (r.diff > 0 && !"dummy".equals(sp.e())) {                              // (Normal, Hard, Very Hard, Xeno)
            if (mh != null) mh.addPermanentModifier(new AttributeModifier(DIFF_HP, "Story difficulty", Story.DIFF_HP[r.diff] - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
            if (md != null) md.addPermanentModifier(new AttributeModifier(DIFF_DMG, "Story difficulty", Story.DIFF_DMG[r.diff] - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
            var sp2 = m.getAttribute(Attributes.MOVEMENT_SPEED);
            if (sp2 != null && r.diff == Story.DIFFS.length - 1) sp2.addPermanentModifier(new AttributeModifier(DIFF_SPD, "Story difficulty (Xeno)", 0.2, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        hard(m, sp.e());
        m.setHealth(m.getMaxHealth());
        if (sp.name() != null) { m.setCustomName(Component.literal(sp.name()).withStyle(sp.boss() ? ChatFormatting.DARK_RED : ChatFormatting.WHITE)); m.setCustomNameVisible(true); }
        if (m instanceof net.minecraft.world.entity.animal.Wolf w) w.setRemainingPersistentAngerTime(20 * 120);
        if (m instanceof net.minecraft.world.entity.animal.PolarBear b) b.setRemainingPersistentAngerTime(20 * 120);
        if (m instanceof PathfinderMob pm && (m instanceof com.xenowarriors.npc.SkylanderEntity))
            pm.goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(pm, 1.25, true));
    }

    /** DragonMineZ installed: the story's harder (more health and damage; see DMZ_HARD_HP). Side missions' foes too. */
    public static void hard(Mob m, String e) {
        if (!dmzHard() || "dummy".equals(e)) return;
        var mh = m.getAttribute(Attributes.MAX_HEALTH);
        if (mh != null && mh.getModifier(HARD_HP) == null) mh.addPermanentModifier(new AttributeModifier(HARD_HP, "Story (DragonMineZ)", DMZ_HARD_HP - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
        var md = m.getAttribute(Attributes.ATTACK_DAMAGE);
        if (md != null && md.getModifier(HARD_DMG) == null) md.addPermanentModifier(new AttributeModifier(HARD_DMG, "Story (DragonMineZ)", DMZ_HARD_DMG - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
        m.setHealth(m.getMaxHealth());
    }

    private static void clearFoes(MinecraftServer s, Run r) {
        ServerLevel l = world(s);
        if (l != null) for (UUID id : r.foes) { Entity e = l.getEntity(id); if (e != null) e.discard(); }
        r.foes.clear(); r.escapes.clear(); r.foeRoom.clear();
    }

    private static void advanceWave(MinecraftServer s, Run r) {
        StoryDefs.Step st = r.cur();
        if (st == null) return;
        clearFoes(s, r);
        r.wave++;
        if (r.phase == FIGHT && r.wave >= st.waves().size()) { next(s, r); return; }
        if (r.phase == SURVIVE) r.wave = Math.min(r.wave, st.waves().size() - 1);
        if (r.split) { closeBars(s, r); placeTeams(s, r); }                        // (a split fight: back to your rooms for the next wave)
        spawnWave(s, r);
        for (ServerPlayer p : players(s, r)) p.displayClientMessage(Component.literal(r.objective()).withStyle(ChatFormatting.YELLOW), true);
    }

    // ------------------------------------------------------------------ people standing around

    /**
     * Someone in another's body is written "body:soul" in the story files ("lexy:persephone": Persephone, in Lexy's body;
     * "kyrie:ava": Ava, in Kyrie's). They're drawn as the body with red eyes and named "Body (Soul)".
     */
    /** People in the story who aren't characters, drawn with their own look ("npc:henery" in the files): their names. */
    static final Map<String, String> STORY_PEOPLE = Map.ofEntries(Map.entry("henery", "Henery"), Map.entry("hannah", "Hannah (3523)"),
            Map.entry("mimicry", "Mimicry"), Map.entry("minta", "Minta Tenjo"), Map.entry("gracie", "Gracie"), Map.entry("euphoria", "Euphoria"),
            Map.entry("examiner", "Examiner 3062"), Map.entry("council", "Royal Council"), Map.entry("koixea", "Queen Koixea"), Map.entry("sainea", "Queen Sainea"),
            Map.entry("barry", "Barry"), Map.entry("seedling", "Seedling King"), Map.entry("tree_demon", "Tree Demon"), Map.entry("old_fox_king", "The Old Fox King"),
            Map.entry("maddie", "Maddie"), Map.entry("skylander_guy", "Skylander"), Map.entry("xylan", "Xylan the Warlord"),
            Map.entry("dark_mikiko", "Corrupted Mikiko"), Map.entry("teacher", "Teacher"), Map.entry("lovery", "Queen Lovery"), Map.entry("moon_goddess", "Khonsu"),
            // (Sky Patrol Recarnet and the extra Season 2 episodes)
            Map.entry("news_girl", "News Girl"), Map.entry("sku", "Doctor Sku"), Map.entry("genezer", "Doctor Genezer"), Map.entry("lead_chef", "Lead Chef"),
            Map.entry("ongaku", "Ongaku"), Map.entry("student1", "Student 1"), Map.entry("student2", "Student 2"), Map.entry("tatsu", "Tatsu"), Map.entry("peri", "Peri"),
            Map.entry("natturo", "Natturo"), Map.entry("luma", "Luma"), Map.entry("kiara", "Kiara"), Map.entry("injuri", "Injuri"), Map.entry("notad", "Notad"),
            Map.entry("cindy", "Cindy"), Map.entry("arling", "King Arling"), Map.entry("maddie_guard", "Maddie"), Map.entry("recruiter", "3602"),
            Map.entry("village_girl", "Village Girl"), Map.entry("char_rhalix", "Rhalix"), Map.entry("char_fox_girl", "Fox Girl"),
            Map.entry("brinta", "Brinta Williams"),
            // (Freedom Fighters Recarnet)
            Map.entry("komatsu", "Komatsu Norio"), Map.entry("gale", "Gale Manchester Aurora"), Map.entry("jacob", "Jacob Matador"), Map.entry("gov_guy", "Gov Guy 2306"),
            Map.entry("char_zack", "Zack"), Map.entry("char_kaitlyn", "Kaitlyn"), Map.entry("char_chase", "Chase"), Map.entry("char_aioni", "Ai Oni"));
    /** Their looks (one of NpcLooks's, or their own from the user's pictures - tools/xw/npcs/npcs.py and story_people.py). */
    static final Map<String, String> PEOPLE_LOOK = Map.ofEntries(Map.entry("hannah", "hannah"), Map.entry("mimicry", "mimicry"), Map.entry("minta", "minta"),
            Map.entry("gracie", "redhair"), Map.entry("euphoria", "girl"), Map.entry("examiner", "briefcase"), Map.entry("council", "briefcase"),
            Map.entry("koixea", "koixea"), Map.entry("sainea", "sainea"), Map.entry("barry", "barry"), Map.entry("seedling", "seedling"), Map.entry("tree_demon", "tree_demon"),
            Map.entry("old_fox_king", "old_fox_king"), Map.entry("maddie", "maddie"), Map.entry("skylander_guy", "messy"),
            Map.entry("xylan", "xylan"), Map.entry("dark_mikiko", "dark_mikiko"), Map.entry("teacher", "teacher"), Map.entry("lovery", "lovery"), Map.entry("moon_goddess", "moon_goddess"),
            Map.entry("news_girl", "news_girl"), Map.entry("sku", "briefcase"), Map.entry("genezer", "messy"), Map.entry("lead_chef", "woman"),
            Map.entry("ongaku", "ongaku"), Map.entry("student1", "student1"), Map.entry("student2", "student2"), Map.entry("tatsu", "tatsu"), Map.entry("peri", "peri"),
            Map.entry("natturo", "natturo"), Map.entry("luma", "woman"), Map.entry("kiara", "redhair"), Map.entry("injuri", "woman"), Map.entry("notad", "capboy"),
            Map.entry("cindy", "cindy"), Map.entry("arling", "arling"), Map.entry("maddie_guard", "maddie_guard"), Map.entry("recruiter", "recruiter"),
            Map.entry("village_girl", "girl"), Map.entry("char_rhalix", "char_rhalix"), Map.entry("char_fox_girl", "char_fox_girl"),
            Map.entry("brinta", "woman"),
            Map.entry("komatsu", "komatsu"), Map.entry("gale", "gale"), Map.entry("jacob", "jacob"), Map.entry("gov_guy", "gov_guy"),
            Map.entry("char_zack", "char_zack"), Map.entry("char_kaitlyn", "char_kaitlyn"), Map.entry("char_chase", "char_chase"), Map.entry("char_aioni", "char_aioni"));

    /** A story person's weapon, when they fight ("look:<key>" foes). */
    static final Map<String, java.util.function.Supplier<net.minecraft.world.item.Item>> PEOPLE_WEAPON = Map.of(
            "tatsu", () -> net.minecraft.world.item.Items.IRON_SWORD, "genezer", () -> net.minecraft.world.item.Items.STICK,
            "logan_guard", () -> net.minecraft.world.item.Items.IRON_SWORD, "char_chase", () -> net.minecraft.world.item.Items.IRON_SWORD,
            "char_zack", () -> net.minecraft.world.item.Items.IRON_SWORD);

    static String bodyOf(String token) { int i = token.indexOf(':'); return i < 0 ? token : token.substring(0, i); }
    static String soulOf(String token) { int i = token.indexOf(':'); return i < 0 ? token : token.substring(i + 1); }
    private static boolean taken(Set<String> have, String token) { return have.contains(token) || have.contains(bodyOf(token)) || have.contains(soulOf(token)); }

    /** Draws a story person as a possessed body, if they are one. */
    private static void possess(PartyBotEntity b, String token) {
        b.getPersistentData().putString("xw_story_char", token);
        if (!token.contains(":")) return;
        b.setPossessed(true);
        if (bodyOf(token).equals("lexy") && b.getServer() != null && com.xenowarriors.character.Seasons.unlocked(b.getServer(), 2))
            b.setOutfit(1);                                                    // (Lexy with the Sky Rebellion: her Season 2 SR outfit, once Season 2's unlocked)
        CharacterType body = CharacterType.byId(bodyOf(token)), soul = CharacterType.byId(soulOf(token));
        b.setCustomName(Component.literal(body.getDisplayName().getString() + " (" + soul.getDisplayName().getString() + ")"));
    }

    /** Missions where people wear the outfit they had then: mission -> character -> outfit key (bots, and the host played as them). */
    static final Map<String, Map<String, String>> MISSION_OUTFITS = Map.of(
            "h5a", Map.of("kaeru", "young", "fox_girl", "landing"),
            "k12", Map.of("sam", "y90", "max", "y90", "logan", "guard"),
            "q2x", Map.of("senju", "keeper"),
            "q3", Map.of("senju", "keeper"));

    static String missionOutfit(String mission, String ch) {
        Map<String, String> m = MISSION_OUTFITS.get(mission);
        return m == null ? null : m.get(ch);
    }

    /** Royal Capital places: where Max and Sam go about in their disguises on their first trip there (Rhalix's "Kyrie's Questions"). */
    /** Freedom Fighters Recarnet's missions once Mikiko has his new outfit. */
    static final Set<String> FFR_NEW_LOOK = Set.of("f6", "f7", "f8", "f9", "f10");
    static final Set<String> CAPITAL_PLACES = Set.of("royal_capital", "capital_arcade", "royal_palace", "palace_balcony");

    /**
     * The outfit a story person wears in this storyline (its index; 0 = their usual look): Kyrie's Season 2 dress in Season 2,
     * Lexy's Sky Rebellion outfit while the SR has her, Sintrie in her Government clothes, Technica in hers in the
     * Government's own story (and as Kyle's Skylander while he's controlling her), Max and Sam's Royal Capital disguises. (Flashbacks and single missions: pastLook.)
     */
    static int storyOutfit(Run r, String ch) {
        String key = null, path = r.path == null ? "" : r.path, mid = r.mission == null ? "" : r.mission.id();
        if (ch.equals("kyrie") && path.startsWith("s2")) key = "s2";
        else if (ch.equals("lexy") && (path.equals("s2_royals") || path.equals("s2_spr"))) key = "s2";
        else if (ch.equals("max") && path.equals("s2_sp")) key = "gov";
        else if (ch.equals("mikiko") && path.equals("s2_ffr") && FFR_NEW_LOOK.contains(mid)) key = "s3";   // (his new outfit - overalls, the shoulder pad, a hoodie round his waist: from "The Ultimate Sparring Match" on)
        else if (ch.equals("technica") && mid.equals("p4")) key = "s2kyle";              // (Kyle's project: Tech under his control)
        else if (ch.equals("technica") && path.equals("gov")) key = "gov";
        else if ((ch.equals("max") || ch.equals("sam")) && mid.equals("r4") && CAPITAL_PLACES.contains(r.place)) key = "royal";
        if (key == null) return 0;
        int k = java.util.Arrays.asList(CharacterType.byId(ch).outfitKeys()).indexOf(key);
        return Math.max(0, k);
    }

    /** (Tests) the outfit key a story person wears here. */
    public static String storyOutfitForTest(String path, String mission, String place, String ch) {
        StoryDefs.Path pa = StoryDefs.path(path);
        StoryDefs.Mission m = pa == null ? null : pa.missions().stream().filter(x -> x.id().equals(mission)).findFirst().orElse(null);
        Run r = new Run(UUID.randomUUID(), path, m, -1, false);
        r.place = place;
        return CharacterType.byId(ch).outfitKeys()[storyOutfit(r, ch)];
    }

    /** Flashback missions where Ultima is still Aniri Tenjo: he wears his Aniri outfit. */
    static final Set<String> ANIRI_MISSIONS = Set.of("h2");

    /** In the flashbacks, people as they were then (Ultima as Aniri). */
    private static void pastLook(PartyBotEntity b, Run r, String token) {
        if (!token.contains(":")) b.setOutfit(storyOutfit(r, bodyOf(token)));     // (as they look at this point in the story - not the outfit you picked for them)
        if ("school".equals(r.place) && (bodyOf(token).equals("mikiko") || bodyOf(token).equals("zane"))) {   // (at the Elementalist School: their school uniforms)
            int k = java.util.Arrays.asList(CharacterType.byId(bodyOf(token)).outfitKeys()).indexOf("school");
            if (k > 0) b.setOutfit(k);
        }
        if (r.mission != null) {                                                 // flashbacks with their own outfits (Year 90, Kaeru at 13...)
            String key = missionOutfit(r.mission.id(), bodyOf(token));
            int k = key == null ? -1 : java.util.Arrays.asList(CharacterType.byId(bodyOf(token)).outfitKeys()).indexOf(key);
            if (k > 0) b.setOutfit(k);
        }
        if (!"past".equals(r.path) || r.mission == null) return;
        if (bodyOf(token).equals("ultima") && ANIRI_MISSIONS.contains(r.mission.id())) {
            int k = java.util.Arrays.asList(CharacterType.ULTIMA.outfitKeys()).indexOf("aniri");
            if (k > 0) b.setOutfit(k);
        }
    }

    /** Who a story bot stands for: its token ("lexy:persephone"), or its character. */
    private static void addWho(Set<String> out, PartyBotEntity b) {
        out.add(b.character().getId());
        String tk = b.getPersistentData().getString("xw_story_char");
        if (!tk.isEmpty()) { out.add(tk); out.add(bodyOf(tk)); out.add(soulOf(tk)); }
    }

    private static boolean botted(MinecraftServer s, Run r, String c) {
        for (ServerPlayer p : players(s, r)) for (PartyBotEntity b : com.xenowarriors.bot.PartyBots.bots(p)) if (b.character().getId().equals(c) && !b.getTags().contains(BOT_TAG)) return true;
        return false;
    }

    /**
     * Everyone already there as someone (no doubles): the characters the run's players are playing, their own bots, the
     * story's allies still standing (they stay from a fight into the next scene) and its people standing around.
     */
    private static Set<String> present(MinecraftServer s, Run r) {
        Set<String> out = new HashSet<>();
        for (ServerPlayer p : players(s, r)) {
            CharacterType t = com.xenowarriors.character.ModCapabilities.getType(p);
            if (t != CharacterType.NONE && t != CharacterType.YOU) out.add(t.getId());
            for (PartyBotEntity b : com.xenowarriors.bot.PartyBots.bots(p)) if (b.isAlive()) out.add(b.character().getId());
        }
        ServerLevel l = world(s);
        if (l != null) {
            for (UUID a : r.allies) if (l.getEntity(a) instanceof PartyBotEntity b && b.isAlive()) addWho(out, b);
            for (UUID a : r.npcs) if (l.getEntity(a) instanceof PartyBotEntity b && b.isAlive()) addWho(out, b);
        }
        out.remove(CharacterType.YOU.getId());
        return out;
    }

    private static void spawnNpcs(MinecraftServer s, Run r, List<String> who) {
        ServerLevel l = world(s);
        if (l == null) return;
        if (r.hub && "farm".equals(r.place) && !who.contains("fox_girl")) { who = new ArrayList<>(who); who.add("fox_girl"); }   // (Kusini's Farm: Fox Girl's always in her store - any season's visit)
        Set<String> there = new HashSet<>();
        int standing = 0;
        for (UUID id : r.npcs) {
            Entity en = l.getEntity(id);
            if (en instanceof PartyBotEntity b) { addWho(there, b); standing++; }
            else if (en != null && en.isAlive()) { there.add(en.getPersistentData().getString("xw_story_char")); standing++; }
        }
        List<String> add = new ArrayList<>();
        Set<String> here = present(s, r);                                              // (no doubles: a played character, a bot, an ally)
        for (String c : who) if (!taken(there, c) && !taken(here, c) && !botted(s, r, bodyOf(c)) && !botted(s, r, soulOf(c)) && !add.contains(c)) add.add(c);
        int n = standing + add.size(), i = standing;
        List<BlockPos> hubSeeds = new ArrayList<>();
        for (ServerPlayer p : players(s, r)) if (p.level() == l) hubSeeds.add(p.blockPosition());
        Set<BlockPos> reach = add.isEmpty() ? null : StoryScenes.reachable(l, r.slot, r.place, hubSeeds);   // (people you can walk up to - not in a wall)
        for (String c : add) {
            String card = StoryCards.cardFor(c, r.path, r.mission == null ? null : r.mission.id());
            if (card != null) for (ServerPlayer pl : players(s, r)) StoryCards.show(pl, card);   // (first time they show up: their title card)
            if (c.startsWith("npc:")) {                                            // someone who isn't a character: a person with their own look (Henery)
                var h = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(l);
                if (h == null) continue;
                String key = c.substring(4);
                h.setLook(PEOPLE_LOOK.getOrDefault(key, key));
                h.setCustomName(Component.literal(STORY_PEOPLE.getOrDefault(key, key)));
                Vec3 at = StoryScenes.fit(StoryScenes.npcSpot(r.slot, r.place, i++, Math.max(n, 1)), reach);
                h.moveTo(at.x, at.y, at.z, 0F, 0F);
                h.setYRot(0F); h.setYHeadRot(0F); h.yBodyRot = 0F;
                h.setNoAi(true); h.setInvulnerable(true); h.setPersistenceRequired();
                h.addTag(NPC_TAG);
                if (key.equals("news_girl")) h.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.MICROPHONE.get()));   // (her mic)
                if (key.equals("teacher")) h.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOOK));   // (his book)
                if (key.equals("sainea")) h.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.SAINEA_PARASOL.get()));   // (her parasol: her weapon, in her hand)
                h.getPersistentData().putString("xw_story_char", c);
                h.getPersistentData().putString("xw_story_run", r.host.toString());
                l.addFreshEntity(h);
                r.npcs.add(h.getUUID());
                continue;
            }
            CharacterType ct = CharacterType.byId(bodyOf(c));
            if (ct == CharacterType.NONE) continue;
            // the same as your own bot of them (the user, Dec 2026): their level, stats, skills, DragonMineZ character, outfit
            // and a copy of their armour and gear - as a story ally is (yours stay in your save; nothing of it drops)
            ServerPlayer host = s.getPlayerList().getPlayer(r.host);
            PartyBotEntity b = null;
            if (host != null && host.level() == l) {
                b = com.xenowarriors.bot.PartyBots.spawn(host, ct, new CompoundTag());
                if (b != null) {
                    b.addTag(BOT_TAG);
                    b.getPersistentData().putBoolean("xw_journey_bot", true);
                    com.xenowarriors.bot.PartyBots.storyAlly(b, host);
                    sceneAsOwn++;
                }
            }
            boolean fresh = b == null;
            if (fresh) {                                                             // (nobody to copy from: a plain one)
                b = com.xenowarriors.bot.BotEntities.BOT.get().create(l);
                if (b == null) continue;
                b.setCharacter(ct);
            }
            Vec3 at = StoryScenes.fit(StoryScenes.npcSpot(r.slot, r.place, i++, Math.max(n, 1)), reach);
            if (r.hub && "farm".equals(r.place) && "fox_girl".equals(c)) at = foxGirlAtCounter(r.slot);   // (behind the counter in her store - go in and talk to her)
            b.moveTo(at.x, at.y, at.z, 0F, 0F);
            b.setYRot(0F); b.setYHeadRot(0F); b.yBodyRot = 0F;
            b.setNoAi(true);
            b.setInvulnerable(true);
            b.setPersistenceRequired();
            b.addTag(NPC_TAG);
            possess(b, c);
            pastLook(b, r, c);
            b.getPersistentData().putString("xw_story_run", r.host.toString());
            if (fresh) l.addFreshEntity(b);
            r.npcs.add(b.getUUID());
        }
    }

    /** (Tests) which slot this player's story places are built in. */
    public static int slotForTest(ServerPlayer p) { Run r = runOf(p); return r == null ? 0 : r.slot; }

    /** Fox Girl's place at a farm visit: behind the counter of Kitsune's Farm Store, facing the door. */
    public static Vec3 foxGirlAtCounter(int slot) {
        net.minecraft.core.BlockPos c = StoryScenes.center(slot, "farm");
        return new Vec3(c.getX() + 11.5, c.getY() + 1, c.getZ() - 14.5);
    }

    /** (Tests) story people who came as copies of your own bots of them. */
    public static int sceneAsOwn;

    /** A scene's "name+sit": that person sits for the scene. */
    public static final String SIT_MARK = "+sit";
    /** (Tests) people seated, and how many of them on a chair. */
    public static int seated, seatedOnChairs;

    /** Sits these people down: on the nearest chair (a stair a few blocks away, facing out of it), or where they stand. */
    private static void seat(MinecraftServer s, Run r, Set<String> who) {
        ServerLevel l = world(s);
        if (l == null) return;
        Set<BlockPos> used = new HashSet<>();
        for (UUID id : r.npcs) {
            if (!(l.getEntity(id) instanceof LivingEntity e)) continue;
            String key = e instanceof PartyBotEntity b ? b.charKey() : e.getPersistentData().getString("xw_story_char");
            if (!who.contains(key) && !(e instanceof PartyBotEntity b2 && who.contains(b2.character().getId()))) continue;
            BlockPos chair = null; double best = 81;
            BlockPos at = e.blockPosition();
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-8, -1, -8), at.offset(8, 1, 8))) {
                var stt = l.getBlockState(p);
                if (!(stt.getBlock() instanceof net.minecraft.world.level.block.StairBlock) || stt.getValue(net.minecraft.world.level.block.StairBlock.HALF) != net.minecraft.world.level.block.state.properties.Half.BOTTOM) continue;
                if (!l.getBlockState(p.above()).isAir() || !l.getBlockState(p.above(2)).isAir() || used.contains(p)) continue;
                double d = p.distSqr(at);
                if (d < best) { best = d; chair = p.immutable(); }
            }
            float yaw = e.getYRot();
            if (chair != null) {
                used.add(chair);
                net.minecraft.core.Direction f = l.getBlockState(chair).getValue(net.minecraft.world.level.block.StairBlock.FACING);
                yaw = f.getOpposite().toYRot();                                    // (back to the chair's back)
                e.setNoGravity(true);
                e.moveTo(chair.getX() + 0.5 + f.getStepX() * 0.12, chair.getY() + 0.5, chair.getZ() + 0.5 + f.getStepZ() * 0.12, yaw, 0F);
                seatedOnChairs++;
            }
            e.setYRot(yaw); e.setYHeadRot(yaw); e.yBodyRot = yaw;
            seated++;
            final LivingEntity who0 = e;
            for (int delay : new int[]{5, 30, 100, 300}) com.xenowarriors.skill.ServerScheduler.later(delay, () -> {
                if (who0.isAlive() && !who0.isRemoved()) com.xenowarriors.anim.Poses.play(who0, com.xenowarriors.anim.Poses.SIT, 20 * 60 * 10);
            });
        }
    }

    private static void clearNpcs(MinecraftServer s, Run r) {
        ServerLevel l = world(s);
        if (l != null) for (UUID id : r.npcs) { Entity e = l.getEntity(id); if (e instanceof PartyBotEntity) com.xenowarriors.bot.PartyBots.forgetFake(id); if (e != null) e.discard(); }
        r.npcs.clear();
    }

    // ------------------------------------------------------------------ ending

    private static void complete(MinecraftServer s, Run r) {
        r.phase = DONE;
        r.endAt = 60;
        clearFoes(s, r);
        StoryAwards.award(s, r);                                                // (MVP / MVB, most damage taken, best healer: bonus XP)
        StoryDefs.Mission m = r.mission;
        for (ServerPlayer p : players(s, r)) {
            title(p, "MISSION COMPLETE", m.title());
            if (m.money() > 0) com.xenowarriors.economy.Money.add(p, Math.round(m.money() * Story.DIFF_PAY[r.diff]), true);
            for (var e : m.bond().entrySet()) {
                int lv = com.xenowarriors.party.Bonds.level(p, e.getKey());
                com.xenowarriors.party.Bonds.set(p, e.getKey(), lv + e.getValue(), 0);
            }
            if (!m.bond().isEmpty()) p.sendSystemMessage(Component.literal("Bonds: " + String.join(", ", m.bond().entrySet().stream()
                    .map(e -> CharacterType.byId(e.getKey()).getDisplayName().getString() + " +" + e.getValue()).toList())).withStyle(ChatFormatting.LIGHT_PURPLE));
            if (StoryDefs.EPISODES.equals(r.path)) { Episodes.finished(p, m); continue; }
            Story.completeMission(p, r.path, m.id());              // (the host's own; a member on the same mission moves on too)
        }
    }

    /** Leaves (or ends, for the host) the run this player is in. */
    public static void quit(ServerPlayer p, String why) {
        Run r = runOf(p);
        if (r == null) { StorySides.cancel(p); return; }
        if (r.host.equals(p.getUUID())) close(p.server, r, why);
        else {
            r.members.remove(p.getUUID()); MEMBER.remove(p.getUUID()); unspectate(p); sendHome(p);
            com.xenowarriors.skill.ServerScheduler.later(5, () -> { if (!p.hasDisconnected() && !inRun(p) && !StorySides.forcedAs(p)) restoreAs(p); }); if (why != null) p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.GRAY), true); Story.sync(p); }
    }

    static void close(MinecraftServer s, Run r, String why) {
        unsplit(s, r);
        ServerLevel bl = world(s);
        if (bl != null) for (var en : r.broken.entrySet()) bl.setBlock(en.getKey(), en.getValue(), 2);   // (the buildings put back as they were)
        for (ServerPlayer p : players(s, r)) unspectate(p);
        for (ServerPlayer back : players(s, r))                                 // (back to who they were playing - a protagonist's, or a busy character borrowed for it)
            com.xenowarriors.skill.ServerScheduler.later(5, () -> { if (!back.hasDisconnected() && !inRun(back) && !StorySides.forcedAs(back)) restoreAs(back); });
        r.broken.clear();
        clearFoes(s, r);
        clearNpcs(s, r);
        ServerLevel l = world(s);
        if (l != null) for (UUID a : r.allies) { Entity e = l.getEntity(a); if (e != null) e.discard(); }
        r.allies.clear();
        for (ServerPlayer p : players(s, r)) {
            if (why != null && why.toLowerCase(java.util.Locale.ROOT).contains("failed")) com.xenowarriors.distortion.Possession.storyFailed(p);   // (a Corrupted Soul: thrown out of the body it took)
            sendHome(p);
            if (why != null) p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.GRAY), true);
            ModNetwork.sendToPlayer(new StoryDialoguePacket(closeTag()), p);
        }
        for (UUID id : r.members) MEMBER.remove(id);
        RUNS.remove(r.host);
        StoryRaces.cancel(r.host);
        for (ServerPlayer p : players(s, r)) if (com.xenowarriors.game.Rhythm.busy(p)) com.xenowarriors.game.Rhythm.cancel(p);
        StoryVehicles.cancel(r.host);
        StoryAwards.drop(r.host);
        for (ServerPlayer p : players(s, r)) Story.sync(p);
        for (UUID id : new ArrayList<>(r.members)) { ServerPlayer p = s.getPlayerList().getPlayer(id); if (p != null) Story.sync(p); }
    }

    private static CompoundTag closeTag() { CompoundTag t = new CompoundTag(); t.putBoolean("close", true); return t; }

    /** (Tests) players who drifted off a mission's world into the void around it, sent home. */
    public static int strandedHome;

    static void sendHome(ServerPlayer p) {
        com.xenowarriors.skill.ServerScheduler.later(10, () -> { if (!p.hasDisconnected() && !inRun(p)) com.xenowarriors.bot.PartyBots.unstash(p, STASH, "Your bot teammates are back."); });
        CompoundTag b = p.getPersistentData().getCompound(BACK);
        p.getPersistentData().remove(BACK);
        ServerLevel dest = null;
        if (b.contains("dim")) dest = p.server.getLevel(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, new ResourceLocation(b.getString("dim"))));
        if (dest == null || dest.dimension() == Tower.LEVEL) {
            dest = p.server.overworld();
            BlockPos sp = dest.getSharedSpawnPos();
            p.teleportTo(dest, sp.getX() + .5, sp.getY() + 1, sp.getZ() + .5, p.getYRot(), 0F);
        } else p.teleportTo(dest, b.getDouble("x"), b.getDouble("y"), b.getDouble("z"), b.getFloat("yaw"), 0F);
        p.fallDistance = 0;
    }

    public static void onLogin(ServerPlayer p) {
        if (!inRun(p)) com.xenowarriors.skill.ServerScheduler.later(20, () -> { if (!p.hasDisconnected() && !inRun(p)) com.xenowarriors.bot.PartyBots.unstash(p, STASH, "Your bot teammates are back."); });
        if (!inRun(p) && p.getPersistentData().contains(BACK)) {
            com.xenowarriors.skill.ServerScheduler.later(5, () -> { if (!p.hasDisconnected() && !inRun(p)) sendHome(p); });
        }
    }

    // ------------------------------------------------------------------ ticking

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || RUNS.isEmpty()) return;
        MinecraftServer s = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        ServerLevel l = s == null ? null : world(s);
        if (l == null) return;
        for (Run r : new ArrayList<>(RUNS.values())) {
            r.now = l.getGameTime();
            if (r.hub && r.phase == HUB && r.now % 10 == 3) hubDefend(l, r);
            // who's still here
            for (UUID id : new ArrayList<>(r.members)) {
                ServerPlayer p = s.getPlayerList().getPlayer(id);
                if (p == null || !StoryScenes.inArea(p)) {
                    if (p != null && r.place != null && r.now % 20 == 0) {
                        r.members.remove(id); MEMBER.remove(id);
                        if (p.level().dimension() == Tower.LEVEL && com.xenowarriors.tower.Tower.floorOf(p) == 0) { strandedHome++; unspectate(p); sendHome(p); }   // (wandered off the mission's world but still out in its void: home, not left there)
                        else { p.getPersistentData().remove(BACK); com.xenowarriors.bot.PartyBots.unstash(p, STASH, "Your bot teammates are back."); }
                        Story.sync(p); }
                    else if (p == null) { r.members.remove(id); MEMBER.remove(id); }
                    continue;
                }
                if (p.getY() < StoryScenes.Y - 12) { Vec3 at = StoryScenes.entry(r.slot, r.place, 0); p.teleportTo(at.x, at.y, at.z); p.fallDistance = 0; }
                else if (r.place != null && offIsland(r, p)) {                                 // (no flying off the mission's island)
                    Vec3 at = backOn(r, p);
                    p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot());
                    p.setDeltaMovement(Vec3.ZERO); p.fallDistance = 0;
                    if (r.now % 40 == 0) p.displayClientMessage(Component.literal("Stay on the island - the mission's here.").withStyle(ChatFormatting.GOLD), true);
                }
            }
            if (!r.members.contains(r.host)) { close(s, r, "The host left - the mission ended"); continue; }
            if (r.phase == DONE) { if (--r.endAt <= 0) close(s, r, null); continue; }
            if (r.phase == HUB) {
                if (r.now % 40 == 0) for (UUID id : new ArrayList<>(r.npcs)) {
                    if (l.getEntity(id) instanceof PartyBotEntity b && botted(s, r, b.character().getId())) { b.discard(); r.npcs.remove(id); }
                }
                continue;
            }
            if ((r.phase == FIGHT || r.phase == SURVIVE) && !r.escaping) tickFight(s, l, r);
            else if (r.now % 10 == 0) quiet(s, r);                                            // (talking: nobody attacks anybody)
            if (r.now % 20 == 0) for (ServerPlayer p : players(s, r)) if (r.phase == FIGHT || r.phase == SURVIVE) p.displayClientMessage(Component.literal(r.objective()).withStyle(ChatFormatting.YELLOW), true);
        }
    }

    /**
     * While people talk, nobody fights: anything hostile left on the island (a straggler, something a boss summoned, a
     * monster that wandered in) is gone, and the party's bots drop their targets (see PartyBotEntity.storyHold).
     */
    static void quiet(MinecraftServer s, Run r) {
        ServerLevel l = world(s);
        if (l == null || r.place == null) return;
        BlockPos c = StoryScenes.center(r.slot, r.place);
        AABB box = new AABB(c).inflate(edge(r) + 12, ISLAND_CEILING + 12, edge(r) + 12);
        for (Mob m : l.getEntitiesOfClass(Mob.class, box, x -> x.isAlive() && !(x instanceof PartyBotEntity)
                && !x.getTags().contains(NPC_TAG) && (x instanceof net.minecraft.world.entity.monster.Enemy || r.foes.contains(x.getUUID())
                || x.getTarget() instanceof Player || x.getTarget() instanceof PartyBotEntity))) {
            l.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 6, .3, .5, .3, .02);
            m.discard();
        }
        r.foes.clear(); r.escapes.clear();
        for (ServerPlayer p : players(s, r)) for (PartyBotEntity b : com.xenowarriors.bot.PartyBots.bots(p)) { b.setTarget(null); }
        for (UUID a : r.allies) if (l.getEntity(a) instanceof PartyBotEntity b) b.setTarget(null);
    }

    /** True while a story run this bot belongs to (as a party bot or the story's ally) is talking - it holds its attacks. */
    public static boolean holding(PartyBotEntity b) {
        if (RUNS.isEmpty()) return false;
        for (Run r : RUNS.values()) {
            boolean talking = r.phase == SCENE || r.phase == TALKING || r.phase == HUB || r.phase == DONE || r.escaping;
            if (!talking) continue;
            if (r.phase == HUB && r.npcs.contains(b.getUUID()) && b.getPersistentData().getBoolean("xw_hub_fighting")) return false;   // (trouble at the hub: they're fighting it)
            if (r.allies.contains(b.getUUID()) || r.npcs.contains(b.getUUID())) return true;
            UUID o = b.ownerId();
            if (o != null && r.members.contains(o)) return true;
        }
        return false;
    }

    /** How far from the island's middle (sideways) and above its floor anyone may go during a mission. */
    static final int ISLAND_EDGE = StoryScenes.R + 3, ISLAND_CEILING = 22;

    /** How far from the middle this run's place lets anyone go (its own size: StoryScenes.radius). */
    static int edge(Run r) { return StoryScenes.radius(r.place) + 3; }
    /** A minute without a hit either way and the next wave comes (nobody gets stuck on a foe they can't reach). */
    static final int NO_COMBAT_TICKS = 60 * 20;

    static boolean offIsland(Run r, Entity e) {
        BlockPos c = StoryScenes.center(r.slot, r.place);
        double dx = e.getX() - (c.getX() + 0.5), dz = e.getZ() - (c.getZ() + 0.5);
        int ed = edge(r);
        return dx * dx + dz * dz > ed * ed || e.getY() > StoryScenes.Y + ISLAND_CEILING;
    }

    /** The nearest spot back on the island (just inside the edge, no higher than the ceiling). */
    static Vec3 backOn(Run r, Entity e) {
        BlockPos c = StoryScenes.center(r.slot, r.place);
        double cx = c.getX() + 0.5, cz = c.getZ() + 0.5, dx = e.getX() - cx, dz = e.getZ() - cz, d = Math.sqrt(dx * dx + dz * dz);
        int rad = StoryScenes.radius(r.place);
        double k = d > rad - 2 ? (rad - 2) / d : 1;
        return new Vec3(cx + dx * k, Math.max(StoryScenes.Y + 1, Math.min(e.getY(), StoryScenes.Y + ISLAND_CEILING - 4)), cz + dz * k);
    }

    /** The run's player (or one of the party's bots) nearest to this foe - who it goes for. */
    private static LivingEntity nearestOf(MinecraftServer s, Run r, Mob m) {
        LivingEntity best = null; double bd = Double.MAX_VALUE;
        for (ServerPlayer p : players(s, r)) {
            if (p.isSpectator() || p.isCreative() || !p.isAlive()) continue;
            double d = p.distanceToSqr(m); if (d < bd) { bd = d; best = p; }
        }
        return best;
    }

    private static void tickFight(MinecraftServer s, ServerLevel l, Run r) {
        List<ServerPlayer> ps = players(s, r);
        int alive = 0;
        boolean card = false;
        for (ServerPlayer p : ps) card |= StoryCards.showing(p);
        if (card) {                                                                   // (a title card's up: nothing starts till it's gone - foes held, the clock stopped)
            for (UUID id : r.foes) if (l.getEntity(id) instanceof Mob m && m.isAlive()) com.xenowarriors.combat.Frozen.freeze(m, 3);
            if (r.phase == SURVIVE) r.surviveUntil++;
            if (r.lastCombat > 0) r.lastCombat++;
            cardHolds++;
            return;
        }
        if (r.lastCombat > 0 && r.now - r.lastCombat > NO_COMBAT_TICKS && !r.foes.isEmpty()) {        // (no soft-locks)
            for (ServerPlayer p : ps) p.displayClientMessage(Component.literal("No fighting for a minute - on to the next wave.").withStyle(ChatFormatting.GOLD), false);
            if (r.phase == SURVIVE && r.now + NO_COMBAT_TICKS >= r.surviveUntil) { next(s, r); return; }
            advanceWave(s, r);
            return;
        }
        for (UUID id : new ArrayList<>(r.foes)) {
            Entity e = l.getEntity(id);
            if (!(e instanceof Mob m) || !m.isAlive() || com.xenowarriors.you.YouCapture.ownerOf(m) != null) { r.foes.remove(id); continue; }   // (captured: as good as beaten)
            alive++;
            if (m.getY() < StoryScenes.Y - 12) { m.discard(); r.foes.remove(id); continue; }
            if (r.place != null && offIsland(r, m)) {                                         // (enemies don't fly off the island either)
                Vec3 at = backOn(r, m); m.teleportTo(at.x, at.y, at.z); m.setDeltaMovement(Vec3.ZERO); m.fallDistance = 0;
            }
            Float esc = r.escapes.get(id);
            if (esc != null && m.getHealth() < m.getMaxHealth() * esc && r.foes.size() > 1) {   // (the rest of the wave first: no getting away
                m.setHealth(m.getMaxHealth() * esc + 1F);                                      //  - and no talking - while they still fight)
                if (r.now % 60 == 0) for (ServerPlayer p : ps)
                    p.displayClientMessage(Component.literal("Take out the rest of them first!").withStyle(ChatFormatting.GOLD), true);
                continue;
            }
            if (esc != null && m.getHealth() < m.getMaxHealth() * esc) {     // the boss gets away through a portal
                l.sendParticles(ParticleTypes.PORTAL, m.getX(), m.getY() + 1, m.getZ(), 60, .5, 1, .5, .4);
                StoryDefs.Step st = r.cur();
                r.escaping = true;
                clearFoes(s, r);
                if (st != null && !st.escapeLines().isEmpty()) dialogue(s, r, filter(s, r, st.escapeLines()), "escape");
                else { r.escaping = false; advanceWave(s, r); }
                return;
            }
            if (r.now % 20 == 0 && !m.isNoAi()) {                                              // (they lock on to you and come for you)
                LivingEntity t = m.getTarget();
                boolean ours = t instanceof ServerPlayer tp && r.members.contains(tp.getUUID()) && tp.isAlive()
                        || t instanceof PartyBotEntity tb && tb.isAlive() && !tb.downed();
                if (!ours) { LivingEntity n = nearestOf(s, r, m); if (n != null) m.setTarget(n); }
                else if (r.split && !r.barsOpen && r.foeRoom.containsKey(id)) {     // (a split fight: each room's foes stay on that room's people)
                    boolean inB = r.foeRoom.get(id) == 1, tB = r.roomB.contains(t.getUUID());
                    if (inB != tB) { List<LivingEntity> a = new ArrayList<>(), b = new ArrayList<>(); teams(s, r, a, b); List<LivingEntity> team = inB ? b : a; if (!team.isEmpty()) m.setTarget(team.get(0)); }
                }
            }
        }
        for (UUID id : r.foes) if ((r.now + id.hashCode()) % 10 == 0 && l.getEntity(id) instanceof Mob m && m.isAlive() && !m.isNoAi()) breakThrough(r, l, m);   // (a building in the way: they break through it)
        if (r.split && !r.barsOpen && !r.wallAt.isEmpty()) keepSides(s, r, l);        // (nobody gets past the wall - dashes, teleports - but someone in Creative)
        if (r.split && !r.barsOpen && !r.foeRoom.isEmpty()) {                       // your room's cleared: the bars open, go help the others
            boolean aLeft = false, bLeft = false;
            for (UUID id : r.foes) { Integer rm = r.foeRoom.get(id); if (rm == null) continue; if (rm == 0) aLeft = true; else bLeft = true; }
            if (!aLeft && bLeft) {
                openBars(s, r);
                for (ServerPlayer p : ps) title(p, "", r.roomB.contains(p.getUUID()) ? "The bars are open - help is coming!" : "The bars are open - go help the others!");
            } else if (aLeft && !bLeft) {                                            // the other side's cleared first: the bars open and they come to help you
                openBars(s, r);
                for (ServerPlayer p : ps) title(p, "", r.roomB.contains(p.getUUID()) ? "The bars are open - go help the others!" : "The bars are open - help is coming!");
            }
        }
        if (r.phase == SURVIVE) {
            if (r.now >= r.surviveUntil) { next(s, r); return; }
            if (alive == 0) advanceWave(s, r);
            return;
        }
        if (alive == 0) advanceWave(s, r);
    }

    /** Any hit by or on a story foe (or on one of a run's players) counts as fighting (see NO_COMBAT_TICKS). */
    @SubscribeEvent
    public static void onHurt(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
        LivingEntity v = e.getEntity();
        if (v.level().isClientSide) return;
        Run r = null;
        if (v.getTags().contains(FOE_TAG)) r = runByFoe(v);
        else if (v instanceof ServerPlayer p) r = runOf(p);
        Entity a = e.getSource().getEntity();
        if (r == null && a != null) {
            if (a.getTags().contains(FOE_TAG) && a instanceof LivingEntity la) r = runByFoe(la);
            else if (a instanceof ServerPlayer ap) r = runOf(ap);
        }
        if (r != null) r.lastCombat = v.level().getGameTime();
    }

    private static Run runByFoe(LivingEntity m) {
        String h = m.getPersistentData().getString("xw_story_run");
        if (h.isEmpty()) return null;
        try { return RUNS.get(UUID.fromString(h)); } catch (IllegalArgumentException x) { return null; }
    }

    /** Kyle's clones (Clone Clone): beat one and it splits into two smaller ones - once (theirs don't split again). */
    public static final String CLONE_TAG = "xw_kyle_clone";
    /** Corrupted Mikiko carries his dark blade; beating him leaves it for you this often. */
    public static final String DARK_BLADE_TAG = "xw_dark_blade";
    public static final float DARK_BLADE_DROP = 0.2F;
    /** (Tests) dark blades handed out. */
    public static int darkBlades;
    public static final int CLONE_SPLIT = 2;
    /** (Tests) clones that split. */
    public static int clonesSplit;

    private static void cloneSplit(Mob dead) {
        if (!(dead.level() instanceof ServerLevel l) || dead.getPersistentData().getBoolean("xw_clone_split")) return;
        Run r = null;
        String h = dead.getPersistentData().getString("xw_story_run");
        try { if (!h.isEmpty()) r = RUNS.get(UUID.fromString(h)); } catch (IllegalArgumentException ignored) {}
        if (r == null || !r.foes.contains(dead.getUUID())) return;
        StoryDefs.Spawn sp = new StoryDefs.Spawn("kyle_clone", 1, false, "Kyle Clone", 0F, false);
        List<ServerPlayer> ps = players(l.getServer(), r);
        l.sendParticles(ParticleTypes.CLOUD, dead.getX(), dead.getY() + 1, dead.getZ(), 30, .5, .8, .5, .08);
        l.sendParticles(ParticleTypes.END_ROD, dead.getX(), dead.getY() + 1, dead.getZ(), 16, .4, .6, .4, .1);
        l.playSound(null, dead.blockPosition(), net.minecraft.sounds.SoundEvents.ILLUSIONER_MIRROR_MOVE, net.minecraft.sounds.SoundSource.HOSTILE, 1F, 1.3F);
        for (int i = 0; i < CLONE_SPLIT; i++) {
            Mob m = create(l, sp, dead.blockPosition(), false);
            if (m == null) continue;
            double a = i * Math.PI + l.getRandom().nextDouble();
            m.moveTo(dead.getX() + Math.cos(a) * 1.2, dead.getY(), dead.getZ() + Math.sin(a) * 1.2, l.getRandom().nextFloat() * 360F, 0F);
            if (!l.noCollision(m)) m.moveTo(dead.getX(), dead.getY(), dead.getZ());
            prepare(m, sp, r, 1F);
            var mh = m.getAttribute(Attributes.MAX_HEALTH);
            if (mh != null) { mh.setBaseValue(mh.getBaseValue() * 0.5); m.setHealth(m.getMaxHealth()); }   // (a split clone: half as tough)
            m.getPersistentData().putBoolean("xw_clone_split", true);
            l.addFreshEntity(m);
            if (!ps.isEmpty()) m.setTarget(ps.get(l.getRandom().nextInt(ps.size())));
            r.foes.add(m.getUUID());
        }
        clonesSplit++;
        for (ServerPlayer p : ps) p.displayClientMessage(Component.literal("The clone splits in two!").withStyle(ChatFormatting.GRAY), true);
    }

    /** Falling in a story fight isn't death: you're back at the start of the place. Too many falls and the mission fails. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof Mob mob && mob.getTags().contains(CLONE_TAG) && !e.isCanceled()) { cloneSplit(mob); return; }
        if (e.getEntity() instanceof Mob mob && mob.getTags().contains(DARK_BLADE_TAG) && !e.isCanceled() && mob.getRandom().nextFloat() < DARK_BLADE_DROP) {
            ServerPlayer by = com.xenowarriors.collection.Collection.credit(e.getSource().getEntity());   // (beat Corrupted Mikiko: now and then his dark blade is left for you)
            if (by != null) {
                net.minecraft.world.item.ItemStack blade = new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.DARK_BLADE.get());
                if (!by.getInventory().add(blade)) by.drop(blade, false);
                by.displayClientMessage(Component.literal("Mikiko's Dark Blade is left behind - it's yours.").withStyle(ChatFormatting.DARK_PURPLE), false);
                darkBlades++;
            }
            return;
        }
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Run r = runOf(p);
        if (r == null || !StoryScenes.inArea(p)) return;
        e.setCanceled(true);
        p.setHealth(p.getMaxHealth());
        p.removeAllEffects();
        p.clearFire();
        Vec3 at = StoryScenes.entry(r.slot, r.place, 0);
        p.teleportTo(at.x, at.y, at.z);
        p.fallDistance = 0;
        r.deaths++;
        int limit = downLimit(r);
        if (r.deaths >= limit && !r.hub) {
            for (ServerPlayer m : players(p.server, r)) title(m, "MISSION FAILED", "Train up and try again (Main Menu > Story)");
            close(p.server, r, "Mission failed");
        } else for (ServerPlayer m : players(p.server, r)) m.displayClientMessage(Component.literal(p.getGameProfile().getName() + " went down (" + r.deaths + "/" + limit + " before the mission fails)").withStyle(ChatFormatting.RED), false);
    }

    /** How many times the party can go down before the mission fails: 3 a player, and 1 more for every 2 bots fighting along. */
    static int downLimit(Run r) { return 3 * r.size() + (r.bots + r.allies.size()) / 2; }

    /** One of the party's bots (or a story ally) went down in a story fight: it counts toward the mission's limit too. */
    public static void botDown(PartyBotEntity b) {
        if (RUNS.isEmpty() || b.getServer() == null) return;
        for (Run r : new ArrayList<>(RUNS.values())) {
            if (r.hub || !(r.phase == FIGHT || r.phase == SURVIVE)) continue;
            UUID o = b.ownerId();
            if (!r.allies.contains(b.getUUID()) && (o == null || !r.members.contains(o))) continue;
            r.deaths++;
            int limit = downLimit(r);
            if (r.deaths >= limit) {
                for (ServerPlayer m : players(b.getServer(), r)) title(m, "MISSION FAILED", "Train up and try again (Main Menu > Story)");
                close(b.getServer(), r, "Mission failed");
            } else for (ServerPlayer m : players(b.getServer(), r))
                m.displayClientMessage(Component.empty().append(b.label()).append(" went down (" + r.deaths + "/" + limit + " before the mission fails)").withStyle(ChatFormatting.RED), false);
            return;
        }
    }

    // ------------------------------------------------------------------ split fights: two rooms with bars between

    /** Who fights in which room: you (the host) and every other player in the first; your bots, the story's allies and every second other player in the second. */
    private static void teams(MinecraftServer s, Run r, List<LivingEntity> a, List<LivingEntity> b) {
        ServerLevel l = world(s);
        for (ServerPlayer p : players(s, r)) if (p.isAlive() && !p.isSpectator()) (r.roomB.contains(p.getUUID()) ? b : a).add(p);
        if (l == null) return;
        for (ServerPlayer p : players(s, r)) for (PartyBotEntity pb : com.xenowarriors.bot.PartyBots.bots(p))   // (bots that stayed with you: your room)
            if (pb.isAlive() && !pb.downed() && !r.roomB.contains(pb.getUUID())) a.add(pb);
        for (UUID id : r.allies) if (!r.roomB.contains(id) && l.getEntity(id) instanceof LivingEntity le && le.isAlive()) a.add(le);   // (an ally on your side)
        for (UUID id : r.roomB) {
            Entity e = l.getEntity(id);
            if (e instanceof PartyBotEntity pb) { if (pb.isAlive() && !pb.downed()) b.add(pb); }
            else if (e instanceof LivingEntity le && !(e instanceof ServerPlayer) && le.isAlive()) b.add(le);   // (the story's allies hold that room too - Rhalix behind the bars)
        }
        if (b.isEmpty() && !a.isEmpty()) b.addAll(a);                              // (everyone in the other room's down: its foes come for anyone)
        if (a.isEmpty() && !b.isEmpty()) a.addAll(b);
    }

    /** Splits the party up for this fight (no split if there's nobody for the other room). */
    private static void splitUp(MinecraftServer s, Run r) {
        ServerLevel l = world(s);
        r.roomB.clear(); r.foeRoom.clear();
        if (l == null) return;
        List<ServerPlayer> ps = players(s, r);
        int k = 0;
        for (ServerPlayer p : ps) if (!p.getUUID().equals(r.host) && k++ % 2 == 1) r.roomB.add(p.getUUID());   // (more than two of you: some go the other way)
        if (ps.size() == 2) for (ServerPlayer p : ps) if (!p.getUUID().equals(r.host)) r.roomB.add(p.getUUID());
        // the bots: shared out so nobody's left alone - every other one stays with you (one bot alone goes to the other room)
        List<PartyBotEntity> bots = new ArrayList<>();
        for (ServerPlayer p : ps) for (PartyBotEntity b : com.xenowarriors.bot.PartyBots.bots(p)) if (b.isAlive() && !b.downed()) bots.add(b);
        int inB = 0, inA = 0;
        for (ServerPlayer p : ps) if (r.roomB.contains(p.getUUID())) inB++; else inA++;
        // your bots, then the story's allies (they're bots too - each counted once)
        java.util.LinkedHashSet<UUID> helpers = new java.util.LinkedHashSet<>();
        for (PartyBotEntity b : bots) if (!r.allies.contains(b.getUUID())) helpers.add(b.getUUID());
        helpers.addAll(r.allies);
        boolean alone = inB == 0;   // (just you on your side: every other one stays with you, the first goes over)
        int nb = 0;
        for (UUID id : helpers) { if (alone ? nb++ % 2 == 0 : inB <= inA) { r.roomB.add(id); inB++; } else inA++; }
        boolean anyA = false;
        for (ServerPlayer p : ps) if (!r.roomB.contains(p.getUUID())) anyA = true;
        if (r.roomB.isEmpty() || !anyA) { r.roomB.clear(); return; }
        r.split = true;
        closeBars(s, r);
        placeTeams(s, r);
        for (ServerPlayer p : ps) p.displayClientMessage(Component.literal(r.roomB.contains(p.getUUID())
                ? "You and the bots take the other side - hold them off!" : "They're coming from both sides - your bots take the other room. Clear yours and the bars open!").withStyle(ChatFormatting.GOLD), false);
    }

    /** Everyone to their room's side of the bars. */
    private static void placeTeams(MinecraftServer s, Run r) {
        ServerLevel l = world(s);
        if (l == null) return;
        BlockPos c = StoryScenes.center(r.slot, r.place);
        int ka = 0, kb = 0;
        for (ServerPlayer p : players(s, r)) {
            boolean b = r.roomB.contains(p.getUUID());
            int k = b ? kb++ : ka++;
            p.teleportTo(l, c.getX() + 0.5 + (b ? 6 + k * 1.5 : -6 - k * 1.5), StoryScenes.Y + 1, c.getZ() + 8.5, 180F, 0F);
            p.fallDistance = 0;
        }
        for (UUID id : r.roomB) if (l.getEntity(id) instanceof PartyBotEntity pb) {
            pb.teleportTo(c.getX() + 0.5 + 6 + kb++ * 1.5, StoryScenes.Y + 1, c.getZ() + 8.5);
            pb.getNavigation().stop();
        }
        for (ServerPlayer p : players(s, r)) for (PartyBotEntity pb : com.xenowarriors.bot.PartyBots.bots(p))   // (the bots that stay with you: your side)
            if (pb.isAlive() && !r.roomB.contains(pb.getUUID())) { pb.teleportTo(c.getX() + 0.5 - 6 - ka++ * 1.5, StoryScenes.Y + 1, c.getZ() + 8.5); pb.getNavigation().stop(); }
    }

    /** A spot in a room for a foe to come in: the far side of that room. */
    private static Vec3 roomSpot(Run r, int room, net.minecraft.util.RandomSource rnd) {
        BlockPos c = StoryScenes.center(r.slot, r.place);
        int rad = StoryScenes.radius(r.place);
        double x = 3 + rnd.nextDouble() * (rad - 8), z = -(4 + rnd.nextDouble() * (rad - 10));
        return new Vec3(c.getX() + 0.5 + (room == 1 ? x : -x), StoryScenes.Y + 1, c.getZ() + 0.5 + z);
    }

    /** The Karma wall's height (blocks): see-through energy up to here, barrier above it (nobody flies over). */
    static final int WALL_H = 8;

    /** The wall between the rooms, right down the middle: Karma energy in the storyline's colour (barrier above it, so nobody flies over). */
    private static void closeBars(MinecraftServer s, Run r) {
        ServerLevel l = world(s);
        if (l == null || !r.wallAt.isEmpty()) { r.barsOpen = false; return; }
        BlockPos c = StoryScenes.center(r.slot, r.place);
        int rad = StoryScenes.radius(r.place) + 2;
        var wall = com.xenowarriors.sky.ModBlocks.KARMA_WALL.get().defaultBlockState().setValue(KarmaWallBlock.TINT, KarmaWallBlock.tintFor(r.path));
        for (int z = -rad; z <= rad; z++) for (int y = 1; y <= ISLAND_CEILING; y++) {
            BlockPos p = c.offset(0, y, z);
            r.wallAt.add(p);
            r.wallWas.add(l.getBlockState(p));
            l.setBlock(p, y <= WALL_H ? wall : net.minecraft.world.level.block.Blocks.BARRIER.defaultBlockState(), 2);
        }
        r.barsOpen = false;
        l.playSound(null, c, net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, net.minecraft.sounds.SoundSource.BLOCKS, 1.4F, 1.2F);
    }

    /** (Tests) a block of the split fight's wall (null: no wall up). */
    public static BlockPos wallForTest(ServerPlayer p) { Run r = runOf(p); return r == null || r.wallAt.isEmpty() ? null : r.wallAt.get(0); }

    /** (Tests) someone put back on their own side of the Karma wall. */
    public static int wallKeptBack;

    /** Everyone stays on their side of the Karma wall while it's up: players, bots and allies by their room, foes by theirs. */
    private static void keepSides(MinecraftServer s, Run r, ServerLevel l) {
        BlockPos c = StoryScenes.center(r.slot, r.place);
        double mid = c.getX() + 0.5;
        for (ServerPlayer p : players(s, r)) {
            if (p.isCreative() || p.isSpectator()) continue;
            boolean b = r.roomB.contains(p.getUUID());
            if (b ? p.getX() < mid + 0.2 : p.getX() > mid - 0.2) {
                p.connection.teleport(mid + (b ? 1.3 : -1.3), Math.min(p.getY(), StoryScenes.Y + WALL_H), p.getZ(), p.getYRot(), p.getXRot());
                p.setDeltaMovement(Vec3.ZERO);
                wallKeptBack++;
            }
        }
        List<Entity> others = new ArrayList<>();
        for (UUID id : r.roomB) { Entity e = l.getEntity(id); if (e != null && !(e instanceof ServerPlayer)) others.add(e); }
        for (ServerPlayer p : players(s, r)) for (PartyBotEntity pb : com.xenowarriors.bot.PartyBots.bots(p)) if (!r.roomB.contains(pb.getUUID())) others.add(pb);
        for (UUID id : r.allies) { Entity e = l.getEntity(id); if (e != null && !r.roomB.contains(id)) others.add(e); }
        for (var en : r.foeRoom.entrySet()) { Entity e = l.getEntity(en.getKey()); if (e != null) others.add(e); }
        for (Entity e : others) {
            if (!e.isAlive() || e.level() != l) continue;
            boolean b = r.foeRoom.containsKey(e.getUUID()) ? r.foeRoom.get(e.getUUID()) == 1 : r.roomB.contains(e.getUUID());
            if (b ? e.getX() < mid + 0.2 : e.getX() > mid - 0.2) {
                e.teleportTo(mid + (b ? 1.3 : -1.3), Math.min(e.getY(), StoryScenes.Y + WALL_H), e.getZ());
                e.setDeltaMovement(Vec3.ZERO);
                wallKeptBack++;
            }
        }
    }

    /** The bars go (what was there comes back). */
    private static void openBars(MinecraftServer s, Run r) {
        ServerLevel l = world(s);
        r.barsOpen = true;
        if (l == null) { r.wallAt.clear(); r.wallWas.clear(); return; }
        for (int i = 0; i < r.wallAt.size(); i++) l.setBlock(r.wallAt.get(i), r.wallWas.get(i), 2);
        if (!r.wallAt.isEmpty()) l.playSound(null, r.wallAt.get(0), net.minecraft.sounds.SoundEvents.BEACON_DEACTIVATE, net.minecraft.sounds.SoundSource.BLOCKS, 1.4F, 1.2F);
        r.wallAt.clear(); r.wallWas.clear();
        splitBarsOpened++;
    }

    /** The fight's over: no more rooms. */
    private static void unsplit(MinecraftServer s, Run r) {
        if (!r.wallAt.isEmpty()) openBars(s, r);
        r.split = false; r.barsOpen = false; r.roomB.clear(); r.foeRoom.clear();
    }

    /**
     * A bot holding the other room of a split fight while the bars are shut, away from its owner: it doesn't try to
     * follow them (it can't get through) - it fights the foes on its own side.
     */
    public static boolean holdsRoom(PartyBotEntity b) {
        if (RUNS.isEmpty()) return false;
        for (Run r : RUNS.values()) {
            if (!r.split || r.barsOpen || !r.roomB.contains(b.getUUID())) continue;
            ServerPlayer o = b.owner();
            return o == null || !r.roomB.contains(o.getUUID());
        }
        return false;
    }

    /** The nearest foe on that bot's side of the bars (null: none left there). */
    public static Mob roomFoe(PartyBotEntity b) {
        if (!(b.level() instanceof ServerLevel l)) return null;
        for (Run r : RUNS.values()) {
            if (!r.split || r.barsOpen || !r.roomB.contains(b.getUUID())) continue;
            Mob best = null; double bd = Double.MAX_VALUE;
            for (UUID id : r.foes) {
                Integer rm = r.foeRoom.get(id);
                if (rm == null || rm != 1 || !(l.getEntity(id) instanceof Mob m) || !m.isAlive()) continue;
                double d = m.distanceToSqr(b) + com.xenowarriors.bot.PartyBots.onIt(b, m) * 100;   // (spread out over them)
                if (d < bd) { bd = d; best = m; }
            }
            if (best != null) roomTargets++;
            return best;
        }
        return null;
    }
    /** (Tests) foes picked by bots holding their room. */
    public static int roomTargets;

    /** A story foe in a split fight with the bars still shut (it stays on its own room's people). */
    public static boolean inSplit(Mob m) { Run r = runByFoe(m); return r != null && r.split && !r.barsOpen; }

    /** (Tests) split fights' bars opened; whether this player's run is split now, and its bars shut. */
    public static int splitBarsOpened;
    public static boolean splitForTest(ServerPlayer p) { Run r = runOf(p); return r != null && r.split; }
    public static boolean barsShutForTest(ServerPlayer p) { Run r = runOf(p); return r != null && r.split && !r.barsOpen; }
    public static java.util.Set<UUID> roomBForTest(ServerPlayer p) { Run r = runOf(p); return r == null ? java.util.Set.of() : r.roomB; }

    /**
     * In a story mission, buildings can be broken (walls, roofs, furniture - anything above the ground) but never the
     * ground, the bars between split rooms or the place's edge. True if this block may go; broken ones are put back
     * when the run is over (BlockBreak in ModeRules calls {@link #breakBuilding}).
     */
    public static boolean breakable(Player p, BlockPos pos) {
        Run r = runOf(p);
        if (r == null || r.place == null || !StoryScenes.inArea(p) || !(p.level() instanceof ServerLevel l)) return false;
        BlockPos c = StoryScenes.center(r.slot, r.place);
        int rad = StoryScenes.radius(r.place);
        int dx = pos.getX() - c.getX(), dz = pos.getZ() - c.getZ();
        if (pos.getY() <= StoryScenes.Y || dx * dx + dz * dz > (rad - 1) * (rad - 1)) return false;   // (the ground, the edge)
        if (r.wallAt.contains(pos)) return false;                                                       // (a split fight's bars)
        var st = l.getBlockState(pos);
        return !st.isAir() && st.getDestroySpeed(l, pos) >= 0 && !st.is(net.minecraft.world.level.block.Blocks.BARRIER) && !st.is(net.minecraft.world.level.block.Blocks.BEDROCK);
    }

    /** (Tests) building blocks story foes broke to get at you. */
    public static int foeBlocksBroken;

    /**
     * A story foe with a building in its way (a wall, a door, furniture - stuck against it, or no path round): it breaks
     * through like you can - a block every half second, the one in front of it toward its target (feet height up to its
     * head; above it when the target's higher). Never the ground, the place's edge or a split fight's wall; everything
     * broken is put back when the mission's over.
     */
    static void breakThrough(Run r, ServerLevel l, Mob m) {
        if (r.place == null) return;
        LivingEntity t = m.getTarget();
        if (t == null || !t.isAlive() || t.level() != l || m.distanceToSqr(t) < 2.5 * 2.5) return;
        var nav = m.getNavigation();
        boolean stuck = m.horizontalCollision || nav.isDone() || nav.getPath() == null || !nav.getPath().canReach();
        if (!stuck) return;
        double dx = t.getX() - m.getX(), dz = t.getZ() - m.getZ();
        net.minecraft.core.Direction dir = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? net.minecraft.core.Direction.EAST : net.minecraft.core.Direction.WEST)
                : (dz > 0 ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.NORTH);
        BlockPos feet = m.blockPosition();
        int h = Math.max(1, (int) Math.ceil(m.getBbHeight()));
        List<BlockPos> tries = new ArrayList<>();
        for (int y = 0; y < h; y++) tries.add(feet.relative(dir).above(y));
        if (t.getY() > m.getY() + 1.5) tries.add(feet.above(h));                       // (the target's above: through the ceiling)
        for (BlockPos pos : tries) if (foeMayBreak(r, l, pos)) {
            var st = l.getBlockState(pos);
            r.broken.putIfAbsent(pos.immutable(), st);
            l.destroyBlock(pos, false, m);
            foeBlocksBroken++;
            m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            return;
        }
    }

    /** A building block a foe may break: above the ground, inside the place, not the split wall, nothing unbreakable (or near it). */
    static boolean foeMayBreak(Run r, ServerLevel l, BlockPos pos) {
        BlockPos c = StoryScenes.center(r.slot, r.place);
        int rad = StoryScenes.radius(r.place);
        int dx = pos.getX() - c.getX(), dz = pos.getZ() - c.getZ();
        if (pos.getY() <= StoryScenes.Y || dx * dx + dz * dz > (rad - 1) * (rad - 1) || r.wallAt.contains(pos)) return false;
        var st = l.getBlockState(pos);
        if (st.isAir() || st.getCollisionShape(l, pos).isEmpty()) return false;
        float hard = st.getDestroySpeed(l, pos);
        return hard >= 0 && hard < 50 && !st.is(net.minecraft.world.level.block.Blocks.BARRIER) && !st.is(com.xenowarriors.sky.ModBlocks.KARMA_WALL.get());
    }

    /** Breaks a building block in a mission (no drops - it's put back afterwards). */
    public static void breakBuilding(ServerPlayer p, BlockPos pos) {
        Run r = runOf(p);
        if (r == null) return;
        ServerLevel l = p.serverLevel();
        var st = l.getBlockState(pos);
        r.broken.putIfAbsent(pos.immutable(), st);
        l.destroyBlock(pos, false, p);
        buildingBlocksBroken++;
    }
    /** (Tests) */
    public static int buildingBlocksBroken;

    /** (Tests) how many of this run's foes stand where you can get to them, of how many; and whether a building block / the ground may be broken. */
    /** (Tests) story foes placed, and of those where you can get to them, when they appeared. */
    public static int spawnedAll, spawnedReach;

    public static int[] reachForTest(ServerPlayer p) {
        Run r = runOf(p);
        ServerLevel l = p.serverLevel();
        if (r == null || r.place == null) return new int[]{-1, -1, 0, 0};
        List<BlockPos> seeds = new ArrayList<>();
        for (ServerPlayer m : players(p.server, r)) { seeds.add(m.blockPosition()); for (PartyBotEntity b : com.xenowarriors.bot.PartyBots.bots(m)) if (b.level() == l && StoryScenes.inArea(b)) seeds.add(b.blockPosition()); }
        if (r.split) {                                                                   // (as when they're made: both rooms of a split fight)
            List<LivingEntity> ta = new ArrayList<>(), tb = new ArrayList<>();
            teams(p.server, r, ta, tb);
            for (LivingEntity e : ta) if (e.level() == l) seeds.add(e.blockPosition());
            for (LivingEntity e : tb) if (e.level() == l) seeds.add(e.blockPosition());
        }
        Set<BlockPos> ok = StoryScenes.reachable(l, r.slot, r.place, seeds);
        int in = 0, all = 0;
        for (UUID id : r.foes) if (l.getEntity(id) instanceof Mob m && m.isAlive()) {
            all++;
            BlockPos f = m.blockPosition();
            if (ok.contains(f) || ok.contains(f.below()) || ok.contains(f.above())) in++;
        }
        BlockPos c = StoryScenes.center(r.slot, r.place);
        int bld = 0;
        int rad = StoryScenes.radius(r.place) - 2;
        outer:
        for (int x = -rad; x <= rad; x++) for (int z = -rad; z <= rad; z++) for (int y = StoryScenes.Y + 1; y < StoryScenes.Y + 8; y++) {
            BlockPos b = c.atY(y).offset(x, 0, z);
            if (!l.getBlockState(b).isAir() && breakable(p, b)) { bld = 1; break outer; }
        }
        int ground = breakable(p, c.atY(StoryScenes.Y)) ? 1 : 0;
        return new int[]{in, all, bld, ground};
    }

    /** Talking to someone at a hub (or in a scene). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract e) {
        if (!e.getTarget().getTags().contains(NPC_TAG)) return;
        e.setCanceled(true);
        e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        if (e.getLevel().isClientSide || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer p)) return;
        Run r = runOf(p);
        if (r == null || r.phase != HUB) return;
        StorySides.talk(p, soulOf(e.getTarget().getPersistentData().getString("xw_story_char")));
    }

    // ------------------------------------------------------------------ Rhalix drops in

    /** During his storyline Rhalix sometimes turns up beside you in a fight (out in the world) for a few minutes - and
     *  doesn't leave while he or you are still fighting. */
    static void rhalixDropIn(ServerPlayer p) {
        long now = p.level().getGameTime();
        for (PartyBotEntity b : new ArrayList<>(com.xenowarriors.bot.PartyBots.bots(p))) {
            long until = b.getPersistentData().getLong("xw_story_dropin");
            if (until > 0 && now > until) {
                // (not in the middle of a fight - his or yours: he stays until it's over, then goes)
                boolean fighting = b.getTarget() != null && b.getTarget().isAlive()
                        || !p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16), m -> m.isAlive() && (m.getTarget() == p || m.getTarget() == b)).isEmpty()
                        || p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 100
                        || b.getLastHurtByMob() != null && b.tickCount - b.getLastHurtByMobTimestamp() < 100;
                if (fighting) continue;
                p.displayClientMessage(Component.literal("Rhalix: Gotta go - SP business. Later!").withStyle(ChatFormatting.LIGHT_PURPLE), false);
                b.discard();
            }
        }
        if (!Story.active(p) || !"rhalix".equals(Story.current(p)) || inRun(p) || Tower.is(p.level())) return;
        if (p.getPersistentData().getLong("xw_story_rhalix_cd") > now) return;
        for (PartyBotEntity b : com.xenowarriors.bot.PartyBots.bots(p)) if (b.character() == CharacterType.RHALIX) return;
        boolean danger = !p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16), m -> m.getTarget() == p).isEmpty();
        if (!danger || p.getRandom().nextFloat() > 0.35F) return;
        p.getPersistentData().putLong("xw_story_rhalix_cd", now + 20 * 60 * 8);
        PartyBotEntity b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.RHALIX, new CompoundTag());
        if (b == null) return;
        b.getPersistentData().putLong("xw_story_dropin", now + 20 * 150);
        b.getPersistentData().putBoolean("xw_journey_bot", true);
        com.xenowarriors.bot.PartyBots.storyAlly(b, p);
        p.displayClientMessage(Component.literal("Rhalix: Need a hand? I got you!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), false);
    }

    @SuppressWarnings("unused")
    private static boolean inWorld(Player p, ResourceKey<Level> k) { return p.level().dimension() == k; }
    @SuppressWarnings("unused")
    private static AABB box(BlockPos c) { return new AABB(c).inflate(34 + 6, 30, 34 + 6); }

    /** The world closed (back to the title screen / another world): nothing of this one carries over. (ServerReset) */
    public static void serverReset() { RUNS.clear(); MEMBER.clear(); }
}
