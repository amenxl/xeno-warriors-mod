package com.xenowarriors.story;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.character.CharacterType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Bonus missions (like Xenoverse's Parallel Quests): 200 optional missions for grinding Money and XP - not part of the
 * story, playable any time (story mode on or off). Each takes the party to an arena (the side missions' map) where
 * enemies from all over the series turn up at random, wave after wave, and ends with a boss - and in some of them,
 * Parallel versions of characters you've unlocked (Rhalix, Mikiko...) and of your own characters fight you too.
 * Each needs a Karma Level, from 5,000 for the first up to 1,000,000,000 for the 200th; enemies get stronger with it.
 * Played again as often as you like; the first clear pays double. Picked from the Story menu's Bonus Missions.
 * Season 2 and 3 enemies and characters only once those seasons are unlocked.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BonusQuests {
    private BonusQuests() {}

    public static final int COUNT = 200;
    public static final long FIRST_KARMA = 5_000L, LAST_KARMA = 1_000_000_000L;
    /** 15 minutes to clear it; enemies out at once; a Parallel character's health over a plain enemy's. */
    static final long TIME_LIMIT = 20L * 60 * 15;
    static final int AT_ONCE = 5;
    public static final String TAG = "xw_bonus_foe", RIVAL_TAG = "xw_rival";
    private static final String SAVE = "xw_bonus";
    private static final UUID HP = UUID.fromString("7d0f8a52-4c1e-4b8e-9a2a-6d3b1c5e9f01"), DMG = UUID.fromString("7d0f8a52-4c1e-4b8e-9a2a-6d3b1c5e9f02");

    // ------------------------------------------------------------------ the 200 missions (worked out the same everywhere)

    /** One bonus mission: its number (1-200), name, arena look, Karma Level, enemies, how many Parallel characters. */
    public record Quest(int n, String name, String theme, String area, long karma, int foes, int rivals, String[] pool) {
        public long money() { return BonusQuests.money(karma); }
        /** The Karma Level it needs to start ({@code karma} is its strength on the old curve: what its enemies' level and pay go by). */
        public long need() { return com.xenowarriors.karma.KarmaLevel.requirement(karma); }
        /** Levels' worth of XP in each stat for a clear. */
        public float xpLevels() { return 0.4F + n * 0.01F; }
    }

    static final String[] THEMES = {"street", "facility", "forest", "sky", "ruins", "crystal", "yard"};
    static final String[] AREAS = {"Aurora's Back Streets", "a Government Facility", "the Dark Forest", "the Floating Isles", "the SR's Ruins", "the Crystal Caves", "the Old Training Grounds"};
    /** Who turns up where (Season 1 - Season 2's join them once it's unlocked: {@link #S2}). */
    static final String[][] POOLS = {
            {"gang", "sky_hater", "gov", "sr"},
            {"gov", "gov_elite", "ultima_proto", "gang"},
            {"corrupted_soul", "corrupted_villager", "dark_possessed", "wolf", "bear"},
            {"knight", "skylander", "sky_hater", "elementalist"},
            {"sr", "sky_hater", "dark_possessed", "vessel"},
            {"elementalist", "corrupted_soul", "knight", "gov_elite"},
            {"gang", "wolf", "sky_hater", "corrupted_soul", "knight"}};
    /** Season 2's, mixed in once it's unlocked. */
    static final String[] S2 = {"kyle_clone", "sr:maddie", "look:char_zack", "look:char_chase", "look:char_kaitlyn", "elementalist@char_zane"};
    static final String[] BOSSES = {"csoul_boss", "ultima_proto", "sr:kill", "gov_elite"};
    static final String[] S2_BOSSES = {"ultima", "dark_mikiko", "sr:logan", "sr:persephone@lexy"};
    private static final String[] FIRST = {"Chaos", "Trouble", "Invasion", "Ambush", "Rift", "Clash", "Uprising", "Storm", "Showdown", "Mayhem", "Riot", "Echoes"};
    private static final String[][] SECOND = {
            {"in the Streets", "Downtown", "After Dark", "on Every Corner"},
            {"in the Lab", "Behind Locked Doors", "at the Facility", "on the Inside"},
            {"in the Woods", "Under the Canopy", "in the Shadows", "of the Lost"},
            {"Above the Clouds", "in the Sky", "on the Isles", "at the Edge"},
            {"in the Ruins", "Among the Rubble", "of the Rebellion", "in the Dust"},
            {"in the Crystal Caves", "Underground", "in the Glow", "Beneath"},
            {"at the Grounds", "of the Old Masters", "on the Field", "Reborn"}};
    /** With Kingdom Keys: every 10th mission (7, 17, 27...) is a Heartless one - its enemies are Kingdom Keys' Heartless and Nobodies. */
    static final String[] KH_EARLY = {"kingdomkeys:shadow", "kingdomkeys:soldier", "kingdomkeys:red_nocturne", "kingdomkeys:blue_rhapsody", "kingdomkeys:yellow_opera", "kingdomkeys:green_requiem", "kingdomkeys:minute_bomb", "kingdomkeys:large_body"};
    static final String[] KH_LATE = {"kingdomkeys:soldier", "kingdomkeys:large_body", "kingdomkeys:darkball", "kingdomkeys:skater_bomb", "kingdomkeys:storm_bomb", "kingdomkeys:detonator", "kingdomkeys:assassin", "kingdomkeys:dragoon", "kingdomkeys:dusk", "kingdomkeys:mega_shadow"};
    static final String[] KH_BOSSES = {"kingdomkeys:giga_shadow", "kingdomkeys:large_body"}, KH_LATE_BOSSES = {"kingdomkeys:giga_shadow", "kingdomkeys:marluxia"};
    private static final String[] KH_NAMES = {"Heartless Swarm", "Into the Darkness", "Nobodies Gather", "Shadows Rising", "The Heartless Tide", "A Door to Darkness", "Twilight Ambush", "Hearts Lost"};

    /** A Heartless mission (Kingdom Keys). */
    public static boolean heartless(Quest q) { return q.pool().length > 0 && q.pool()[0].startsWith("kingdomkeys:"); }

    private static final String[] ROMAN = {"", " II", " III", " IV", " V", " VI", " VII", " VIII"};

    private static final Quest[] QUESTS = new Quest[COUNT + 1];

    /** Mission n (1-200), or null. */
    public static Quest quest(int n) {
        if (n < 1 || n > COUNT) return null;
        if (QUESTS[n] == null) QUESTS[n] = make(n);
        return QUESTS[n];
    }

    /** The Karma Level mission n needs: 5,000 for the first, climbing to 1,000,000,000 for the 200th (3 figures, rounded). */
    public static long karma(int n) {
        double v = FIRST_KARMA * Math.pow((double) LAST_KARMA / FIRST_KARMA, (n - 1) / (double) (COUNT - 1));
        if (n >= COUNT) return LAST_KARMA;
        long mag = (long) Math.pow(10, Math.max(0, (int) Math.floor(Math.log10(v)) - 2));
        return Math.max(FIRST_KARMA, Math.round(v / mag) * mag);
    }

    /** Money for a clear (the first pays double). */
    public static long money(long karma) { return 300 + karma / 50; }

    private static Quest make(int n) {
        RandomSource r = RandomSource.create(n * 7919L + 17);
        int th = (n - 1) % THEMES.length;
        String name = FIRST[r.nextInt(FIRST.length)] + " " + SECOND[th][r.nextInt(SECOND[th].length)] + ROMAN[Math.min(ROMAN.length - 1, (n - 1) / 28)];
        int foes = Math.min(36, 8 + n / 7);
        int rivals = n % 25 == 0 ? 3 : n % 5 == 0 ? 1 : 0;                       // (every 5th: a Parallel character - every 25th, three)
        if (n % 10 == 7 && com.xenowarriors.compat.kk.Kk.loaded())               // (a Heartless mission)
            return new Quest(n, KH_NAMES[(n / 10) % KH_NAMES.length] + ROMAN[Math.min(ROMAN.length - 1, (n - 1) / 28)], THEMES[th], AREAS[th], karma(n), foes, 0, n < 80 ? KH_EARLY : KH_LATE);
        return new Quest(n, name, THEMES[th], AREAS[th], karma(n), foes, rivals, POOLS[th]);
    }

    // ------------------------------------------------------------------ saved: which are cleared

    private static CompoundTag save(Player p) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!pers.contains(SAVE)) { pers.put(SAVE, new CompoundTag()); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers); }
        return pers.getCompound(SAVE);
    }

    /** Which are cleared, as bits (mission n = bit n). */
    public static long[] doneBits(Player p) {
        long[] b = save(p).getLongArray("done");
        return b.length == 4 ? b : Arrays.copyOf(b, 4);
    }

    public static boolean done(Player p, int n) { long[] b = doneBits(p); return n >= 1 && n <= COUNT && (b[n >> 6] >> (n & 63) & 1L) != 0; }
    public static boolean done(long[] bits, int n) { return bits != null && bits.length == 4 && n >= 1 && n <= COUNT && (bits[n >> 6] >> (n & 63) & 1L) != 0; }

    static void markDone(Player p, int n) {
        long[] b = doneBits(p);
        b[n >> 6] |= 1L << (n & 63);
        save(p).putLongArray("done", b);
    }

    public static int clearedCount(Player p) { int c = 0; for (int i = 1; i <= COUNT; i++) if (done(p, i)) c++; return c; }

    /** (Tests) marks one cleared or not. */
    public static void setDoneForTest(Player p, int n, boolean d) {
        long[] b = doneBits(p);
        if (d) b[n >> 6] |= 1L << (n & 63); else b[n >> 6] &= ~(1L << (n & 63));
        save(p).putLongArray("done", b);
    }

    // ------------------------------------------------------------------ a mission going on

    static final class Run {
        final UUID host; final Quest q; final List<UUID> members = new ArrayList<>(); final Set<UUID> alive = new HashSet<>();
        final Map<String, Integer> got = new LinkedHashMap<>();                      // (what its enemies dropped into the Mission Bag)
        int total, killed, spawned, slot = -1; long until; boolean finale; int finaleLeft;
        Run(UUID host, Quest q) { this.host = host; this.q = q; }
    }

    private static final Map<UUID, Run> RUNS = new HashMap<>();
    private static final Map<UUID, UUID> MEMBER = new HashMap<>();

    private static Run runOf(Player p) { UUID h = MEMBER.get(p.getUUID()); return h == null ? null : RUNS.get(h); }

    /** On a bonus mission right now. */
    public static boolean in(Player p) { return p != null && runOf(p) != null; }

    /** The mission they're on (0: none). */
    public static int current(Player p) { Run r = runOf(p); return r == null ? 0 : r.q.n(); }

    public static String objective(Player p) {
        Run r = runOf(p);
        if (r == null) return null;
        return "Bonus " + r.q.n() + " - " + r.q.name() + ": " + (r.finale ? "the boss" + (r.q.rivals() > 0 ? " and the Parallels" : "") + " - " + r.finaleLeft + " left" : r.killed + "/" + r.total);
    }

    /** (Tests) missions started, cleared; enemies and Parallel characters made. */
    public static int started, cleared, made, rivalsMade;

    /** Why they can't start mission n (null: they can). */
    public static String why(ServerPlayer p, int n) {
        Quest q = quest(n);
        if (q == null) return "No such bonus mission";
        if (!p.isAlive()) return "You're down";
        if (in(p)) return "You're already on a bonus mission";
        if (StoryRun.inRun(p)) return "You're on a story mission";
        if (StorySides.inSide(p)) return "You're on a side mission";
        if (StoryRaces.busy(p) || StoryVehicles.busy(p)) return "Finish what you're doing first";
        String away = com.xenowarriors.modes.Travel.why(p);
        if (away != null) return away;
        if (com.xenowarriors.party.Parties.inParty(p) && !com.xenowarriors.party.Parties.isLeader(p)) return "Only your party's leader can start a bonus mission";
        long kl = com.xenowarriors.karma.KarmaLevel.of(p);
        if (kl < q.need() && !p.isCreative()) return "Bonus " + n + " needs Karma Level " + com.xenowarriors.karma.KarmaLevel.fmt(q.need()) + " (yours: " + com.xenowarriors.karma.KarmaLevel.fmt(kl) + ")";
        return null;
    }

    public static boolean start(ServerPlayer p, int n) {
        String w = why(p, n);
        if (w != null) { p.displayClientMessage(Component.literal(w).withStyle(ChatFormatting.RED), true); return false; }
        Quest q = quest(n);
        ServerLevel arena = SideArenas.level(p.server);
        if (arena == null) { p.displayClientMessage(Component.literal("The bonus missions' map isn't there").withStyle(ChatFormatting.RED), true); return false; }
        List<ServerPlayer> ps = new ArrayList<>();
        ps.add(p);
        if (com.xenowarriors.party.Parties.inParty(p))
            for (ServerPlayer m : com.xenowarriors.party.Parties.members(p))
                if (m != p && m.isAlive() && !in(m) && !StoryRun.inRun(m) && !StorySides.inSide(m) && com.xenowarriors.modes.Travel.why(m) == null) ps.add(m);
        Run r = new Run(p.getUUID(), q);
        for (ServerPlayer m : ps) { r.members.add(m.getUUID()); MEMBER.put(m.getUUID(), r.host); }
        r.total = q.foes() + 2 * (ps.size() - 1);
        r.until = p.level().getGameTime() + TIME_LIMIT;
        RUNS.put(r.host, r);
        r.slot = SideArenas.take();
        SideArenas.build(arena, r.slot, q.theme());
        for (int i = 0; i < ps.size(); i++) SideArenas.enter(ps.get(i), r.slot, i);
        started++;
        for (ServerPlayer m : ps) {
            m.sendSystemMessage(Component.literal("Bonus Mission " + n + ": " + q.name() + " - " + r.total + " enemies in " + q.area() + ", then a boss"
                    + (q.rivals() > 0 ? " and " + (q.rivals() == 1 ? "a Parallel character" : q.rivals() + " Parallel characters") : "") + ". 15 minutes.").withStyle(ChatFormatting.AQUA));
            Story.sync(m);
        }
        return true;
    }

    /** Leaves (the host: ends it for everyone). */
    public static void quit(ServerPlayer p) {
        Run r = runOf(p);
        if (r == null) return;
        if (r.host.equals(p.getUUID())) { end(p.server, r, false); return; }
        r.members.remove(p.getUUID()); MEMBER.remove(p.getUUID());
        SideArenas.leave(p);
        p.displayClientMessage(Component.literal("You left the bonus mission").withStyle(ChatFormatting.GRAY), false);
        Story.sync(p);
    }

    private static void end(MinecraftServer server, Run r, boolean won) {
        for (UUID id : r.alive) for (ServerLevel l : server.getAllLevels()) { Entity e = l.getEntity(id); if (e != null) e.discard(); }
        r.alive.clear();
        RUNS.remove(r.host);
        if (r.slot >= 0) SideArenas.free(r.slot);
        for (UUID id : r.members) {
            MEMBER.remove(id);
            ServerPlayer m = server.getPlayerList().getPlayer(id);
            if (m == null) continue;
            SideArenas.leave(m);
            if (won) reward(m, r);
            else m.displayClientMessage(Component.literal("Bonus mission over: " + r.q.name()).withStyle(ChatFormatting.GRAY), false);
            if (!r.got.isEmpty()) {
                List<String> parts = new ArrayList<>();
                r.got.forEach((name, n) -> parts.add(n + " " + name));
                m.sendSystemMessage(Component.literal("In the Mission Bag: " + String.join(", ", parts)).withStyle(ChatFormatting.YELLOW));
            }
            Story.sync(m);
        }
        if (won) cleared++;
    }

    private static void reward(ServerPlayer m, Run r) {
        Quest q = r.q;
        boolean first = !done(m, q.n());
        long money = q.money() * (first ? 2 : 1);
        com.xenowarriors.economy.Money.add(m, money, true);
        float lv = q.xpLevels() * (first ? 2 : 1);
        for (com.xenowarriors.stats.Stat st : com.xenowarriors.stats.Stat.values())
            com.xenowarriors.stats.Stats.addXp(m, st, st.needed(com.xenowarriors.stats.Stats.level(m, st)) * lv);
        markDone(m, q.n());
        if (m.getRandom().nextFloat() < com.xenowarriors.bot.EventItems.BONUS_CHANCE) {   // (now and then a Party Popper or a Picnic Basket)
            net.minecraft.world.item.ItemStack ev = com.xenowarriors.bot.EventItems.random(m.getRandom());
            ItemStack left = toBag(m, r, ev);
            if (!left.isEmpty() && !m.getInventory().add(left)) m.drop(left, false);
            com.xenowarriors.bot.EventItems.dropped++;
        }
        m.sendSystemMessage(Component.literal("Bonus Mission " + q.n() + " cleared" + (first ? " for the first time (double rewards)" : "") + "! +" + com.xenowarriors.economy.Money.fmt(money)
                + " Money, about " + String.format(Locale.ROOT, "%.1f", lv) + " levels of XP in every stat.").withStyle(ChatFormatting.GOLD));
        StoryRun.title(m, "BONUS MISSION CLEARED", q.name());
    }

    // ------------------------------------------------------------------ ticking: waves, then the finale

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || RUNS.isEmpty()) return;
        MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getTickCount() % 20 != 0) return;
        for (Run r : new ArrayList<>(RUNS.values())) {
            List<ServerPlayer> ps = new ArrayList<>();
            for (UUID id : r.members) { ServerPlayer m = server.getPlayerList().getPlayer(id); if (m != null && m.isAlive() && SideArenas.is(m.level())) ps.add(m); }
            ServerPlayer host = server.getPlayerList().getPlayer(r.host);
            boolean anyone = r.members.stream().anyMatch(id -> server.getPlayerList().getPlayer(id) != null);
            if (!anyone || host == null || host.level().getGameTime() > r.until) { end(server, r, false); continue; }
            if (ps.isEmpty()) continue;                                              // (all down for a moment: waiting for someone back)
            ServerLevel l = (ServerLevel) ps.get(0).level();
            r.alive.removeIf(id -> {                                                 // (gone without being beaten: made again)
                Entity en = l.getEntity(id);
                if (en instanceof com.xenowarriors.bot.PartyBotEntity pb && pb.downed()) { pb.discard(); en = null; }   // (a Parallel character knocked out: beaten - it doesn't get back up)
                if (en == null || !en.isAlive()) { if (r.finale) r.finaleLeft = Math.max(0, r.finaleLeft - 1); else r.spawned = Math.max(0, r.spawned - 1); return true; }
                return false;
            });
            for (UUID id : r.alive) if (l.getEntity(id) instanceof Mob m && (m.getTarget() == null || !m.getTarget().isAlive()))   // (Parallels and all: after the nearest of you)
                m.setTarget(nearest(ps, m));
            if (!r.finale) {
                if (r.killed >= r.total) { finale(l, r, ps); }
                else while (r.alive.size() < AT_ONCE && r.spawned < r.total) {
                    Mob m = foe(l, r, ps, pick(server, r.q, l.getRandom()), false);
                    r.spawned++;
                    if (m == null) { r.killed++; continue; }
                    r.alive.add(m.getUUID());
                }
            } else if (r.alive.isEmpty() && r.finaleLeft <= 0) { end(server, r, true); continue; }
            for (UUID id : r.members) { ServerPlayer m = server.getPlayerList().getPlayer(id); if (m != null) m.displayClientMessage(Component.literal(objective(m)).withStyle(ChatFormatting.YELLOW), true); }
        }
    }

    private static ServerPlayer nearest(List<ServerPlayer> ps, Entity e) {
        ServerPlayer best = null; double d = Double.MAX_VALUE;
        for (ServerPlayer p : ps) if (p.level() == e.level() && !p.isCreative() && !p.isSpectator() && p.distanceToSqr(e) < d) { d = p.distanceToSqr(e); best = p; }
        return best;
    }

    /** A random enemy for this mission (its area's - and from Season 2 once it's unlocked). */
    static String pick(MinecraftServer s, Quest q, RandomSource r) {
        if (!heartless(q) && com.xenowarriors.character.Seasons.unlocked(s, 2) && r.nextInt(4) == 0) return S2[r.nextInt(S2.length)];
        return q.pool()[r.nextInt(q.pool().length)];
    }

    private static void finale(ServerLevel l, Run r, List<ServerPlayer> ps) {
        r.finale = true;
        RandomSource rnd = l.getRandom();
        boolean s2 = com.xenowarriors.character.Seasons.unlocked(l.getServer(), 2);
        String boss = heartless(r.q) ? (r.q.n() < 80 ? KH_BOSSES : KH_LATE_BOSSES)[rnd.nextInt(2)]
                : s2 && rnd.nextBoolean() ? S2_BOSSES[rnd.nextInt(S2_BOSSES.length)] : BOSSES[rnd.nextInt(BOSSES.length)];
        Mob b = foe(l, r, ps, boss, true);
        if (b != null) { r.alive.add(b.getUUID()); r.finaleLeft++; }
        for (int i = 0; i < r.q.rivals(); i++) {
            PartyBotEntity p = rival(l, r, ps.get(rnd.nextInt(ps.size())));
            if (p != null) { r.alive.add(p.getUUID()); r.finaleLeft++; }
        }
        if (r.finaleLeft == 0) { end(l.getServer(), r, true); return; }
        for (ServerPlayer m : ps) m.displayClientMessage(Component.literal(r.q.rivals() > 0 ? "The boss is here - and Parallel versions of familiar faces!" : "The boss is here!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
    }

    /** The enemies' level for this mission (as a story mission's on Normal, with the party's level). */
    static int level(Quest q, boolean boss, List<ServerPlayer> ps) {
        int sum = 0;
        for (ServerPlayer p : ps) sum += com.xenowarriors.stats.Stats.characterLevel(p);
        int party = ps.isEmpty() ? 1 : sum / ps.size();
        long k = Math.min(Integer.MAX_VALUE, q.karma());
        return StoryRun.foeLevel((int) k, 1, boss, party);
    }

    private static Mob foe(ServerLevel l, Run r, List<ServerPlayer> ps, String kind, boolean boss) {
        Vec3 at = SideArenas.spot(l, r.slot, l.getRandom());
        BlockPos bp = BlockPos.containing(at);
        Mob m;
        try { m = StoryRun.makeFoe(l, new StoryDefs.Spawn(kind, 1, boss, null, 0F, boss), bp); }
        catch (Throwable x) { XenoWarriors.LOGGER.warn("Bonus mission: couldn't make {}", kind, x); return null; }
        if (m == null) return null;
        m.moveTo(at.x, at.y, at.z, l.getRandom().nextFloat() * 360F, 0F);
        m.addTag(TAG);
        m.addTag(StorySides.TAG);                                                    // (a mission's own enemy: EnemyScaling, despawning)
        m.getPersistentData().putString(TAG, r.host.toString());
        m.getPersistentData().putInt(StoryRun.FOE_LEVEL, level(r.q, boss, ps));
        m.getPersistentData().putBoolean(StoryRun.FOE_LEVEL_COUNTS, true);
        m.setPersistenceRequired();
        if (boss) {
            var mh = m.getAttribute(Attributes.MAX_HEALTH);
            if (mh != null) mh.addPermanentModifier(new AttributeModifier(HP, "Bonus boss", 3.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
            m.setHealth(m.getMaxHealth());
            if (!m.hasCustomName()) m.setCustomName(Component.literal("Boss: " + m.getType().getDescription().getString()).withStyle(ChatFormatting.DARK_RED));
        }
        if (StoryRun.corrupted(kind)) StoryRun.nightFor(l.getServer());
        if (!l.addFreshEntity(m)) return null;
        made++;
        l.sendParticles(ParticleTypes.PORTAL, m.getX(), m.getY() + 1, m.getZ(), 20, .4, .6, .4, .3);
        ServerPlayer t = nearest(ps, m);
        if (t != null) m.setTarget(t);
        return m;
    }

    /** Who a Parallel can be: the show's characters you've unlocked (in story mode: the ones you can play), and your own characters. */
    static List<Object> rivalChoices(ServerPlayer p) {
        List<Object> l = new ArrayList<>();
        boolean story = Story.active(p);
        for (CharacterType t : CharacterType.PLAYABLE) {
            if (!com.xenowarriors.character.Seasons.unlocked(p.server, t.season())) continue;
            if (story && !Story.playable(p, t)) continue;
            l.add(t);
        }
        var d = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).orElse(null);
        if (d != null) for (int i = 0; i < com.xenowarriors.you.YouSlot.SLOTS; i++) if (d.youSlots[i] != null && d.youSlots[i].exists()) l.add(i);
        return l;
    }

    /** A Parallel version of a character: theirs to look at, nobody's to command - and after you. */
    static PartyBotEntity rival(ServerLevel l, Run r, ServerPlayer from) {
        List<Object> choices = rivalChoices(from);
        if (choices.isEmpty()) return null;
        Object who = choices.get(l.getRandom().nextInt(choices.size()));
        PartyBotEntity b = com.xenowarriors.bot.BotEntities.BOT.get().create(l);
        if (b == null) return null;
        String name;
        if (who instanceof Integer slot) {
            var s = from.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).map(d -> d.youSlots[slot]).orElse(null);
            if (s == null) return null;
            b.setCharacter(CharacterType.YOU);
            b.setRivalLook(slot, s.save());
            name = s.name == null || s.name.isEmpty() ? "You" : s.name;
        } else {
            CharacterType t = (CharacterType) who;
            b.setCharacter(t);
            name = t.getDisplayName().getString();
        }
        Vec3 at = SideArenas.spot(l, r.slot, l.getRandom());
        b.moveTo(at.x, at.y, at.z, l.getRandom().nextFloat() * 360F, 0F);
        b.addTag(RIVAL_TAG);
        b.addTag(TAG);
        b.getPersistentData().putString(TAG, r.host.toString());
        b.setPossessed(true);                                                        // (red eyes: not the one you know)
        b.setCustomName(Component.literal("Parallel " + name).withStyle(ChatFormatting.DARK_RED));
        b.setPersistenceRequired();
        int lvl = level(r.q, true, List.of(from));
        float eff = com.xenowarriors.stats.Stat.effective(lvl);
        var mh = b.getAttribute(Attributes.MAX_HEALTH);
        if (mh != null) mh.addPermanentModifier(new AttributeModifier(HP, "Parallel", 2.0 + eff * 0.10, AttributeModifier.Operation.MULTIPLY_BASE));
        var md = b.getAttribute(Attributes.ATTACK_DAMAGE);
        if (md != null) md.addPermanentModifier(new AttributeModifier(DMG, "Parallel", eff * 0.06, AttributeModifier.Operation.MULTIPLY_BASE));
        b.setHealth(b.getMaxHealth());
        if (!l.addFreshEntity(b)) return null;
        rivalsMade++;
        l.sendParticles(ParticleTypes.REVERSE_PORTAL, b.getX(), b.getY() + 1, b.getZ(), 40, .4, .8, .4, .1);
        b.setTarget(from);
        return b;
    }

    /** A Parallel character: nobody's bot - it fights you, and when it's beaten it's gone. */
    public static boolean rival(Entity e) { return e != null && e.getTags().contains(RIVAL_TAG); }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity d = e.getEntity();
        if (d.level().isClientSide || !d.getTags().contains(TAG)) return;
        try {
            Run r = RUNS.get(UUID.fromString(d.getPersistentData().getString(TAG)));
            if (r == null || !r.alive.remove(d.getUUID())) return;
            if (r.finale) r.finaleLeft = Math.max(0, r.finaleLeft - 1); else r.killed++;
        } catch (IllegalArgumentException x) {
            XenoWarriors.LOGGER.debug("Bonus mission: bad tag", x);
        }
    }

    /** The run this enemy belongs to, still going (null: none). */
    private static Run runOf(LivingEntity foe) {
        if (!foe.getTags().contains(TAG)) return null;
        try { return RUNS.get(UUID.fromString(foe.getPersistentData().getString(TAG))); }
        catch (IllegalArgumentException x) { return null; }
    }

    /** Its drops all go into the Mission Bag (below), needed or not. */
    public static boolean bagged(LivingEntity foe) { return runOf(foe) != null; }

    /** Into that player's party's Mission Bag, and onto the mission's list; returns what didn't fit. */
    private static ItemStack toBag(ServerPlayer p, Run r, ItemStack s) {
        String name = s.getHoverName().getString();
        int had = s.getCount();
        ItemStack left = com.xenowarriors.compat.MissionBag.add(p, s);
        if (left.getCount() < had) r.got.merge(name, had - left.getCount(), Integer::sum);
        return left;
    }

    /** What the mission's enemies drop goes into the Mission Bag, whoever beat them (after everything that adds drops; a full bag: on the ground as usual). */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onDrops(net.minecraftforge.event.entity.living.LivingDropsEvent e) {
        LivingEntity d = e.getEntity();
        if (d.level().isClientSide) return;
        Run r = runOf(d);
        ServerPlayer host = r == null ? null : d.level().getServer().getPlayerList().getPlayer(r.host);
        if (host == null) return;
        var it = e.getDrops().iterator();
        while (it.hasNext()) {
            var drop = it.next();
            if (drop.getItem().isEmpty()) continue;
            ItemStack left = toBag(host, r, drop.getItem());
            if (left.isEmpty()) it.remove(); else drop.setItem(left);
        }
    }

    /** Went down on one: back into its arena (it isn't over). */
    @SubscribeEvent
    public static void onRespawn(net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.isEndConquered()) return;
        Run r = runOf(p);
        if (r == null || r.slot < 0 || SideArenas.is(p.level())) return;
        com.xenowarriors.skill.ServerScheduler.later(2, () -> { if (!p.hasDisconnected() && runOf(p) == r) SideArenas.enter(p, r.slot, 0); });
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && in(p)) quit(p);
    }

    /** The world closed: nothing carries over. (ServerReset) */
    public static void serverReset() { RUNS.clear(); MEMBER.clear(); }

    // ------------------------------------------------------------------ tests

    public static List<Mob> foesForTest(ServerPlayer p) {
        Run r = runOf(p);
        List<Mob> l = new ArrayList<>();
        if (r == null) return l;
        for (UUID id : r.alive) for (ServerLevel lv : p.server.getAllLevels()) if (lv.getEntity(id) instanceof Mob m) l.add(m);
        return l;
    }

    /** (Tests) every boss a finale can have, and one more brought into the mission that's on. */
    public static List<String> bossesForTest() {
        List<String> l = new ArrayList<>();
        for (String[] b : new String[][]{BOSSES, S2_BOSSES, KH_BOSSES, KH_LATE_BOSSES}) for (String k : b) if (!l.contains(k)) l.add(k);
        return l;
    }
    public static Mob bossForTest(ServerPlayer p, String kind) {
        Run r = runOf(p);
        Mob m = r == null ? null : foe(p.serverLevel(), r, List.of(p), kind, true);
        if (m != null) { r.alive.add(m.getUUID()); r.finaleLeft++; }
        return m;
    }

    public static boolean finaleForTest(ServerPlayer p) { Run r = runOf(p); return r != null && r.finale; }

    /** (Tests) every regular enemy counted beaten: straight to the finale. */
    public static void skipToFinaleForTest(ServerPlayer p) {
        Run r = runOf(p);
        if (r == null) return;
        for (UUID id : r.alive) { Entity en = p.serverLevel().getEntity(id); if (en != null) en.discard(); }
        r.alive.clear();
        r.killed = r.total; r.spawned = r.total;
    }
}
