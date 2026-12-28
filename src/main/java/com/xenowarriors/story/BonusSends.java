package com.xenowarriors.story;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.OffDuty;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.bot.PartyBots;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.character.PlayerCharacter;
import com.xenowarriors.karma.KarmaLevel;
import com.xenowarriors.statboost.BoostStat;
import com.xenowarriors.statboost.BoostTier;
import com.xenowarriors.statboost.StatBoosts;
import com.xenowarriors.stats.Stat;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

/**
 * Sending other characters on a bonus mission (the user's idea): pick one to five of them - the show's or your own - and
 * they're away for a few minutes while you do something else. Their chance of winning is their Karma Levels added up
 * against what the mission needs, a little more for each one that goes along; it's shown before they leave and settled
 * when they're back. A win counts as your own clear: the mission's Money for you, XP for them, and what its enemies dropped in the Mission Bag.
 * A loss: a quarter of the XP, no Money, no drops, and they need five minutes to recover. Kept in your own save.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BonusSends {
    private BonusSends() {}

    /** Characters on one mission at most; missions going on at once at most. */
    public static final int MAX_TEAM = 5, MAX_OUT = 3;
    /** The chance with exactly the Karma Level it needs; each extra character's bonus (share of the chance). */
    public static final int EVEN_CHANCE = 80;
    public static final double TEAMWORK = 0.10;
    /** The XP they still get when they lose. */
    public static final float LOSS_XP = 0.25F;
    private static final String SAVE = "xw_bonus_sent";
    private static final long MINUTE = OffDuty.MINUTE;

    /** (Tests) the next results' roll (0-99; null: random); teams sent, won, lost; stacks that went into the bag. */
    public static Integer testRoll;
    public static int sent, won, lost, bagged;

    // ------------------------------------------------------------------ the chance

    /**
     * Their chance of winning, in percent: {@value #EVEN_CHANCE} when their Karma Levels add up to what it needs, 100 from
     * one and a half times that, quickly less below it - and a tenth more for each one after the first. 0: no chance.
     */
    public static int chance(long karma, int count, long need) {
        if (count <= 0) return 0;
        double r = karma / (double) Math.max(1, need);
        double c = r >= 1 ? EVEN_CHANCE + (100 - EVEN_CHANCE) * (r - 1) * 2 : EVEN_CHANCE * Math.pow(Math.max(0, r), 1.2);
        c *= 1 + TEAMWORK * (count - 1);
        return (int) Math.max(0, Math.min(100, Math.floor(c + 1e-6)));
    }

    // ------------------------------------------------------------------ who each place suits

    /** A character on a mission in their kind of place: their Karma Level counts this many times. */
    public static final double SUITED = 1.5;
    /** Who each place suits (as BonusQuests.THEMES), in words. */
    private static final String[] SUITS = {"street fighters: Garry, Stevie, Sam, Zack, Kaitlyn, Chase", "tech and Government people: Yuri, Technica, Ultima, Kyle, Max - and Modified Humans",
            "the farm's people and demons: Fox Girl, Mikiko, Kaeru, Ai-oni - and Fox Kin and Demons", "Skylanders - and Angels", "the Sky Rebellion: Senju, Logan, Kill, Keita, Ava, Persephone - and Lexy",
            "mages and royals: Zane, Kyrie, Athrea, Ranrea, the Queens - and Seedlings", "all-round fighters: Rhalix, Mikiko, Logan, Demon Barry - and your own characters"};
    private static final List<Set<String>> SUITED_CHARS = List.of(Set.of("garry", "stevie", "sam", "zack", "kaitlyn", "chase"), Set.of("yuri", "technica", "ultima", "kyle", "max"),
            Set.of("fox_girl", "mikiko", "kaeru", "aioni"), Set.of(), Set.of("senju", "logan", "kill", "keita", "ava", "persephone", "lexy"),
            Set.of("zane", "kyrie", "athrea", "ranrea", "sainea", "koixea"), Set.of("rhalix", "mikiko", "logan", "demon_barry", "kid_goku", "kid_krillin"));

    private static int theme(BonusQuests.Quest q) { return Math.max(0, Arrays.asList(BonusQuests.THEMES).indexOf(q.theme())); }

    /** Who does better on this mission, in words. */
    public static String suitsText(BonusQuests.Quest q) { return SUITS[theme(q)]; }

    /** The places that suit a character: a bit for each of BonusQuests.THEMES. */
    static int suitBits(ServerPlayer p, String key) {
        CharacterType t = PlayerCharacter.typeOfKey(key);
        var own = t == CharacterType.YOU ? PartyBots.ownSlot(p, key) : null;
        com.xenowarriors.character.Race race = own != null ? own.shown() : com.xenowarriors.character.Race.of(t);
        int bits = 0;
        for (int i = 0; i < SUITED_CHARS.size(); i++) if (SUITED_CHARS.get(i).contains(key)) bits |= 1 << i;
        if (race.skylanderKind() || race == com.xenowarriors.character.Race.ANGEL) bits |= 1 << 3;
        if (t == CharacterType.YOU) {
            bits |= 1 << 6;
            switch (race) {
                case MODIFIED_HUMAN -> bits |= 1 << 1;
                case FOX_KIN, DEMON, DEVIL, ARTIFICIAL_DEMON -> bits |= 1 << 2;
                case SEEDLING -> bits |= 1 << 5;
                default -> {}
            }
        }
        return bits;
    }

    /** Whether this mission suits someone with these bits. */
    public static boolean suits(BonusQuests.Quest q, int bits) { return (bits >> theme(q) & 1) != 0; }

    /** What their Karma Level counts for on this mission. */
    public static long counts(BonusQuests.Quest q, long karma, int bits) { return suits(q, bits) ? Math.round(karma * SUITED) : karma; }

    // ------------------------------------------------------------------ what they brought back (the last few teams)

    private static final String LOG = "xw_bonus_log";
    private static final int LOG_MAX = 12;

    private static ListTag log(Player p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getList(LOG, Tag.TAG_COMPOUND); }

    /** Kept for the Mission Board, the newest first. */
    private static void logged(ServerPlayer p, CompoundTag team, BonusQuests.Quest q, String how, String got) {
        CompoundTag e = new CompoundTag();
        e.putInt("n", q.n()); e.putString("how", how); e.putString("who", team.getString("who")); e.putString("names", names(p, keys(team)));
        e.putInt("ch", team.getInt("ch")); e.putString("got", got); e.putLong("at", System.currentTimeMillis());
        ListTag l = log(p);
        l.add(0, e);
        while (l.size() > LOG_MAX) l.remove(l.size() - 1);
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        pers.put(LOG, l);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
    }

    /** Minutes it takes them. */
    public static int minutes(BonusQuests.Quest q) { return 5 + q.n() / 20; }

    /** That character's Karma Level (as their bot reads on a scanner). */
    public static long karma(ServerPlayer p, String key) { return Math.max(1, Math.round(KarmaLevel.curve(PartyBots.levelFor(p, key)))); }

    // ------------------------------------------------------------------ who's away (saved)

    private static ListTag teams(Player p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getList(SAVE, Tag.TAG_COMPOUND); }

    private static void save(Player p, ListTag l) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (l.isEmpty()) pers.remove(SAVE); else pers.put(SAVE, l);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
    }

    private static List<String> keys(CompoundTag team) {
        List<String> l = new ArrayList<>();
        for (String s : team.getString("who").split(",")) if (!s.isEmpty()) l.add(s);
        return l;
    }

    private static CompoundTag teamOf(Player p, String key) {
        for (Tag t : teams(p)) if (keys((CompoundTag) t).contains(key)) return (CompoundTag) t;
        return null;
    }

    private static CompoundTag teamOn(Player p, int n) {
        for (Tag t : teams(p)) if (((CompoundTag) t).getInt("n") == n) return (CompoundTag) t;
        return null;
    }

    /** Away on a bonus mission you sent them on (save key: "mikiko", "you3")? */
    public static boolean away(Player p, String key) { return teamOf(p, key) != null; }

    /** What they're doing, for the pick screens ("Bonus mission 12"). */
    public static String label(Player p, String key) { CompoundTag t = teamOf(p, key); return t == null ? "" : "On bonus mission " + t.getInt("n"); }

    static String name(ServerPlayer p, String key) {
        CharacterType t = PlayerCharacter.typeOfKey(key);
        if (t != CharacterType.YOU) return t.getDisplayName().getString();
        var s = PartyBots.ownSlot(p, key);
        return s == null || s.name == null || s.name.isEmpty() ? "Your character" : s.name;
    }

    private static String names(ServerPlayer p, List<String> keys) {
        List<String> n = new ArrayList<>();
        for (String k : keys) n.add(name(p, k));
        if (n.size() <= 1) return String.join("", n);
        return String.join(", ", n.subList(0, n.size() - 1)) + " and " + n.get(n.size() - 1);
    }

    /** Why this character can't be sent right now (null: they can). */
    public static String why(ServerPlayer p, String key) {
        CharacterType t = PlayerCharacter.typeOfKey(key);
        if (t == CharacterType.NONE) return "No such character";
        if (PartyBots.myKey(p).equals(key)) return "You're playing them";
        if (away(p, key)) return label(p, key);
        if (PartyBots.recovering(p, key)) return "Recovering";
        if (t == CharacterType.YOU) { if (!PartyBots.ownExists(p, key)) return "No such character"; }
        else {
            if (!Arrays.asList(CharacterType.PLAYABLE).contains(t)) return "No such character";
            if (!com.xenowarriors.character.Seasons.unlocked(p.server, t.season())) return "Season " + t.season();
            if (!Story.botAllowed(p, t)) return "Not met yet";
        }
        for (PartyBotEntity b : PartyBots.bots(p)) if (b.charKey().equals(key))   // (on your team: they can go if they're free to)
            return b.journey() || b.downed() || b.getTarget() != null || b.getPersistentData().getBoolean(PartyBotEntity.STORY_ALLY) ? "Busy fighting" : null;
        return t == CharacterType.YOU ? PartyBots.elsewhere(p, key) ? "Busy" : null : OffDuty.whyNotSend(p, t);
    }

    // ------------------------------------------------------------------ sending, calling back

    /** Sends them on bonus mission n; says why when it can't. */
    public static boolean send(ServerPlayer p, int n, List<String> who) {
        String no = send0(p, n, new ArrayList<>(new LinkedHashSet<>(who)));
        if (no != null) p.sendSystemMessage(Component.literal(no).withStyle(ChatFormatting.RED));
        return no == null;
    }

    private static String send0(ServerPlayer p, int n, List<String> who) {
        BonusQuests.Quest q = BonusQuests.quest(n);
        if (q == null) return "No such bonus mission.";
        if (!p.isAlive()) return "You're down.";
        if (!OffDuty.enabled()) return "Off-duty time is turned off in this world - nobody can be sent on missions.";
        if (StoryRun.inRun(p) || BonusQuests.in(p) || StorySides.inSide(p) || com.xenowarriors.journey.Journey.inLobbyOrRun(p) || com.xenowarriors.vr.Vr.is(p.level())) return "Finish what you're doing first, then send them.";
        if (who.isEmpty()) return "Pick someone to send.";
        if (who.size() > MAX_TEAM) return "At most " + MAX_TEAM + " characters on one mission.";
        if (teamOn(p, n) != null) return "You already have a team on bonus mission " + n + ".";
        if (teams(p).size() >= MAX_OUT) return "You already have " + MAX_OUT + " teams out - wait for one to come back.";
        long karma = 0;
        for (String k : who) {
            String w = why(p, k);
            if (w != null) return name(p, k) + " can't go: " + w + ".";
            karma += counts(q, karma(p, k), suitBits(p, k));
        }
        if (who.contains(CharacterType.AIONI.getId()) && who.contains(CharacterType.RHALIX.getId())) return "Ai-oni and Rhalix can never be on the same team.";
        int ch = chance(karma, who.size(), q.need());
        if (ch < 1) return "They'd have no chance on bonus mission " + n + " - send stronger characters, or more of them.";
        long until = p.server.overworld().getGameTime() + minutes(q) * MINUTE;
        List<String> team = new ArrayList<>();                                       // (who was with you: they come back to you after)
        for (String k : who) {
            for (PartyBotEntity b : PartyBots.bots(p)) if (b.charKey().equals(k)) {
                if (b.level() instanceof net.minecraft.server.level.ServerLevel l)
                    l.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, b.getX(), b.getY() + 1, b.getZ(), 15, 0.3, 0.5, 0.3, 0.03);
                PartyBots.checkIn(b, p);
                b.discard();
                team.add(k);
                break;
            }
            if (PlayerCharacter.typeOfKey(k) != CharacterType.YOU) OffDuty.bonusSent(p, CharacterType.byId(k), until);
        }
        CompoundTag t = new CompoundTag();
        t.putInt("n", n);
        t.putLong("until", until);
        t.putInt("ch", ch);
        t.putLong("len", minutes(q) * MINUTE);
        t.putString("who", String.join(",", who));
        t.putString("team", String.join(",", team));
        ListTag l = teams(p);
        l.add(t);
        save(p, l);
        sent++;
        p.sendSystemMessage(Component.literal(names(p, who) + (who.size() == 1 ? " heads" : " head") + " off on Bonus Mission " + n + " (" + q.name() + "): " + ch + "% chance to win, back in about " + minutes(q) + " minutes.").withStyle(ChatFormatting.AQUA));
        return null;
    }

    /** Calls the team on mission n back: it's given up, with nothing earned. */
    public static void recall(ServerPlayer p, int n) {
        CompoundTag t = teamOn(p, n);
        if (t == null) return;
        remove(p, t);
        List<String> who = keys(t);
        BonusQuests.Quest q = BonusQuests.quest(n);
        if (q != null) logged(p, t, q, "back", "Called back early");
        p.sendSystemMessage(Component.literal(names(p, who) + (who.size() == 1 ? " gives" : " give") + " up Bonus Mission " + n + " and " + (who.size() == 1 ? "comes" : "come") + " back.").withStyle(ChatFormatting.GRAY));
        back(p, t, false);
    }

    private static void remove(ServerPlayer p, CompoundTag t) { ListTag l = teams(p); l.remove(t); save(p, l); }

    /** They're back: free again - and with you again if they were (a beaten one has to recover first). */
    private static void back(ServerPlayer p, CompoundTag t, boolean beaten) {
        Set<String> team = new HashSet<>(Arrays.asList(t.getString("team").split(",")));
        for (String k : keys(t)) {
            if (beaten) PartyBots.recover(p, k);
            boolean join = !beaten && team.contains(k);
            CharacterType c = PlayerCharacter.typeOfKey(k);
            if (c == CharacterType.NONE) continue;
            if (c != CharacterType.YOU) OffDuty.bonusBack(p, c, join);
            else if (join && !PartyBots.myKey(p).equals(k) && PartyBots.room(p) > 0) PartyBots.add(p, new String[]{k});
        }
    }

    // ------------------------------------------------------------------ how it went

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 20 != 7 || !p.isAlive()) return;
        ListTag l = teams(p);
        if (l.isEmpty()) return;
        long now = p.server.overworld().getGameTime();
        for (Tag x : new ArrayList<>(l)) if (now >= ((CompoundTag) x).getLong("until")) done(p, (CompoundTag) x);
    }

    private static void done(ServerPlayer p, CompoundTag t) {
        remove(p, t);                                                                // (first: whatever happens below, it's settled once)
        BonusQuests.Quest q = BonusQuests.quest(t.getInt("n"));
        List<String> who = keys(t);
        if (q == null) { back(p, t, false); return; }
        RandomSource r = p.getRandom();
        boolean win = (testRoll != null ? testRoll : r.nextInt(100)) < t.getInt("ch");
        String names = names(p, who);
        String title = "Bonus Mission " + q.n() + " (" + q.name() + ")";
        boolean first = win && !BonusQuests.done(p, q.n());                          // (their win is your clear - the user's choice: the first one pays double, as if you had been there)
        long money = q.money() * (first ? 2 : 1);
        float lv = q.xpLevels() * (win ? first ? 2F : 1F : LOSS_XP);
        for (String k : who) for (Stat st : Stat.values()) PartyBots.addXpKey(p, k, st, st.needed(PartyBots.statLevel(p, k, st)) * lv);
        String xp = String.format(Locale.ROOT, "%.1f", lv);
        if (win) {
            won++;
            BonusQuests.markDone(p, q.n());
            com.xenowarriors.economy.Money.add(p, money, true);
            Map<String, Integer> got = new LinkedHashMap<>();
            int over = 0;
            for (ItemStack s : loot(p, q, r)) {
                got.merge(s.getHoverName().getString(), s.getCount(), Integer::sum);
                ItemStack left = com.xenowarriors.compat.MissionBag.add(p, s);
                if (left.getCount() < s.getCount()) bagged++;
                if (left.isEmpty()) continue;
                over += left.getCount();                                             // (the bag's full: to you instead)
                if (!p.getInventory().add(left)) p.drop(left, false);
            }
            p.sendSystemMessage(Component.literal(names + " cleared " + title + (first ? " for the first time (double rewards)" : "") + "! +" + com.xenowarriors.economy.Money.fmt(money) + " Money for you, about " + xp + " levels of XP in every stat for them.").withStyle(ChatFormatting.GOLD));
            List<String> parts = new ArrayList<>();
            for (var g : got.entrySet()) parts.add(g.getValue() + " " + g.getKey());
            if (!parts.isEmpty()) p.sendSystemMessage(Component.literal("In the Mission Bag: " + String.join(", ", parts) + (over > 0 ? " (the bag's full - " + over + " went to you instead)" : "")).withStyle(ChatFormatting.GREEN));
            logged(p, t, q, "win", com.xenowarriors.economy.Money.fmt(money) + " Money" + (first ? " (first clear)" : "") + (parts.isEmpty() ? "" : ", " + String.join(", ", parts)));
            p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        } else {
            lost++;
            p.sendSystemMessage(Component.literal(names + (who.size() == 1 ? " was" : " were") + " beaten on " + title + " (they had a " + t.getInt("ch") + "% chance). No Money or drops, and they need 5 minutes to recover - but about " + xp + " levels of XP in every stat for trying.").withStyle(ChatFormatting.RED));
            logged(p, t, q, "loss", "Beaten - about " + xp + " levels of XP for trying");
            p.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.8F, 0.6F);
        }
        back(p, t, !win);
        Story.sync(p);
    }

    /** What enemies leave behind in each kind of place (as BonusQuests.THEMES). */
    private static final Item[][] FINDS = {
            {Items.IRON_NUGGET, Items.GOLD_NUGGET, Items.BREAD, Items.LEATHER},
            {Items.IRON_INGOT, Items.REDSTONE, Items.COPPER_INGOT, Items.GLASS_PANE},
            {Items.BONE, Items.ROTTEN_FLESH, Items.LEATHER, Items.STRING},
            {Items.FEATHER, Items.GOLD_NUGGET, Items.ARROW, Items.GLOWSTONE_DUST},
            {Items.GUNPOWDER, Items.IRON_NUGGET, Items.COAL, Items.ARROW},
            {Items.AMETHYST_SHARD, Items.QUARTZ, Items.LAPIS_LAZULI, Items.GLOWSTONE_DUST},
            {Items.ARROW, Items.LEATHER, Items.IRON_NUGGET, Items.BREAD}};

    /** The drops: every enemy's roll (potions, Stat Boosts and what's found there, at the rates a kill of yours has), then the boss's. */
    static List<ItemStack> loot(ServerPlayer p, BonusQuests.Quest q, RandomSource r) {
        List<ItemStack> l = new ArrayList<>();
        boolean kh = BonusQuests.heartless(q);
        Item[] finds = FINDS[Math.max(0, Arrays.asList(BonusQuests.THEMES).indexOf(q.theme())) % FINDS.length];
        int tier = Math.min(6, 1 + q.n() / 40);
        for (int i = 0; i < q.foes(); i++) {
            if (r.nextFloat() < 0.4F) {
                Item it = kh ? com.xenowarriors.compat.kk.KhMaterials.pickPublic(Math.max(1, tier - r.nextInt(2)), r) : null;
                l.add(it != null && it != Items.AIR ? new ItemStack(it) : new ItemStack(finds[r.nextInt(finds.length)], 1 + r.nextInt(2)));
            }
            if (r.nextFloat() < com.xenowarriors.item.KarmaPotionDrops.KARMA) l.add(new ItemStack(com.xenowarriors.item.ModItems.KARMA_POTION.get()));
            if (r.nextFloat() < com.xenowarriors.item.KarmaPotionDrops.REGEN) l.add(new ItemStack(com.xenowarriors.item.ModItems.KARMA_REGEN_POTION.get()));
            boost(l, p, StatBoosts.NORMAL, r);
        }
        for (int i = 0; i <= q.rivals(); i++) boost(l, p, StatBoosts.BOSS, r);       // (the boss, and the Parallel characters)
        l.add(new ItemStack(Items.EMERALD, 3 + r.nextInt(5) + tier));
        l.add(new ItemStack(Items.GOLD_INGOT, 1 + r.nextInt(3) + tier / 2));
        if (r.nextFloat() < 0.10F * tier) l.add(new ItemStack(Items.DIAMOND, 1 + r.nextInt(2)));
        if (r.nextFloat() < 0.4F) { Item d = ForgeRegistries.ITEMS.getValue(XenoWarriors.id("data_shard")); if (d != null && d != Items.AIR) l.add(new ItemStack(d, 1 + r.nextInt(2))); }
        if (r.nextFloat() < com.xenowarriors.kaioken.KaiokenGuard.BOSS_CHANCE) l.add(new ItemStack(com.xenowarriors.item.ModItems.CRIMSON_HEART_SEED.get()));
        if (r.nextFloat() < com.xenowarriors.bot.EventItems.BONUS_CHANCE) l.add(com.xenowarriors.bot.EventItems.random(r));
        List<ItemStack> out = new ArrayList<>();                                     // (the same things together)
        for (ItemStack s : l) {
            if (s.isEmpty()) continue;
            for (ItemStack o : out) if (ItemStack.isSameItemSameTags(o, s) && !s.isEmpty()) { int k = Math.min(s.getCount(), o.getMaxStackSize() - o.getCount()); o.grow(k); s.shrink(k); }
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    private static void boost(List<ItemStack> l, ServerPlayer p, float[] table, RandomSource r) {
        BoostTier t = StatBoosts.pick(table, r.nextFloat());
        if (t == null) return;
        List<BoostStat> pool = StatBoosts.pool(p);
        l.add(StatBoosts.stack(pool.get(r.nextInt(pool.size())), t));
    }

    // ------------------------------------------------------------------ to the screen

    /** Into the Story menu's state: who could go (level, Karma Level, why not), and the teams that are out. */
    static void state(ServerPlayer p, CompoundTag t) {
        t.putBoolean("sendOn", OffDuty.enabled());
        ListTag who = new ListTag();
        List<String> all = new ArrayList<>();
        for (int i = 0; i < com.xenowarriors.you.YouSlot.SLOTS; i++) { String k = PlayerCharacter.key(CharacterType.YOU, i); if (PartyBots.ownExists(p, k)) all.add(k); }
        for (CharacterType c : CharacterType.PLAYABLE) if (com.xenowarriors.character.Seasons.unlocked(p.server, c.season())) all.add(c.getId());
        Set<String> with = new HashSet<>();
        for (PartyBotEntity b : PartyBots.bots(p)) with.add(b.charKey());
        for (String k : all) {
            CompoundTag c = new CompoundTag();
            String why = why(p, k);
            if ("Not met yet".equals(why) || PartyBots.myKey(p).equals(k)) continue;  // (not listed at all)
            c.putString("k", k);
            c.putString("name", name(p, k));
            c.putInt("lv", PartyBots.levelFor(p, k));
            c.putLong("kl", karma(p, k));
            c.putString("why", why == null ? "" : why);
            c.putBoolean("with", with.contains(k));
            c.putInt("suit", suitBits(p, k));
            who.add(c);
            if (PlayerCharacter.typeOfKey(k) == CharacterType.YOU) { var s = PartyBots.ownSlot(p, k); if (s != null) c.put("you", s.save()); }
        }
        t.put("sendWho", who);
        ListTag out = new ListTag();
        for (Tag x : teams(p)) {
            CompoundTag a = (CompoundTag) x, c = new CompoundTag();
            c.putInt("n", a.getInt("n")); c.putLong("until", a.getLong("until")); c.putInt("ch", a.getInt("ch"));
            c.putString("names", names(p, keys(a)));
            c.putString("who", a.getString("who")); c.putLong("len", a.contains("len") ? a.getLong("len") : 5 * MINUTE);
            out.add(c);
        }
        t.put("sendOut", out);
        t.put("sendLog", log(p).copy());
        t.putLong("sendNow", System.currentTimeMillis());
    }

    // ------------------------------------------------------------------ tests

    /** (Tests) the team on mission n is back now. */
    public static void finishForTest(ServerPlayer p, int n) { CompoundTag t = teamOn(p, n); if (t != null) done(p, t); }
    /** (Tests) a mission's drops, rolled once. */
    public static List<ItemStack> lootForTest(ServerPlayer p, int n) { return loot(p, BonusQuests.quest(n), p.getRandom()); }
}
