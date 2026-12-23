package com.xenowarriors.game;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.bot.PartyBots;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.UnoStatePacket;
import com.xenowarriors.stats.Stat;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Uno, a party game (BotPartyGames' menu): you, the other players of your party at the party, and the party's bots -
 * two to {@value #MAX_SEATS} at the table. The server deals and keeps the rules; each player sees their own hand
 * (client/party/UnoScreen), the bots play their own turns.
 * <p>
 * 108 cards: in red, yellow, green and blue a 0, two each of 1-9, Skip, Reverse and Draw Two; four Wilds and four Wild
 * Draw Fours. Seven each. On your turn play a card that matches the colour or the number / symbol of the top card, or
 * a Wild (pick the colour); or draw one - if it can go, you may play it, otherwise your turn's over. Skip: the next one
 * misses a turn. Reverse: the other way round (with two, it's a Skip). Draw Two / Wild Draw Four: the next one draws
 * and misses their turn. Down to one card: "UNO!" (called for you). First to play their last card wins - a lot of XP
 * and money, more the more players there were.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class Uno {
    private Uno() {}

    public static final int MAX_SEATS = 6, DEAL = 7, LOBBY_TICKS = 20 * 10, BOT_THINK = 26, TURN_TICKS = 20 * 45, GAME_TICKS = 20 * 60 * 15, NEAR = 24;
    /** Colours (0-3) and the wild "colour" (4); values: 0-9, then these. */
    public static final int WILD = 4, SKIP = 10, REVERSE = 11, DRAW2 = 12, WILD_CARD = 13, WILD4 = 14;
    /** Winning: this much of a level's XP in Speed, Defense and Attack; money, and more for each other player. */
    public static final float WIN_XP = 1.5F, LOSE_XP = 0.1F, BOND = 12F;
    public static final int WIN_MONEY = 800, MONEY_PER_PLAYER = 250;
    /** (Tests) */
    public static int started, played, drawn, wins, botWins;
    public static boolean testFast;

    public static int card(int color, int value) { return color * 16 + value; }
    public static int color(int card) { return card / 16; }
    public static int value(int card) { return card % 16; }

    static final class Seat {
        /** (Bots) ticks in a row it hasn't been there. */
        int gone;
        UUID player; int botId = -1; String name, charId;
        final List<Integer> hand = new ArrayList<>();
        boolean human() { return player != null; }
    }

    static final class Table {
        int id; UUID host; ServerLevel level;
        final List<Seat> seats = new ArrayList<>();
        final Deque<Integer> deck = new ArrayDeque<>();
        final List<Integer> discard = new ArrayList<>();
        final Set<UUID> invited = new HashSet<>(), joined = new HashSet<>();
        int turn, dir = 1, color, drawnCard = -1;
        long lobbyUntil, turnSince, startedAt, nextBot;
        boolean dealt, over;
        String log = "";
        Random rnd;
        int top() { return discard.get(discard.size() - 1); }
        Seat cur() { return seats.get(turn); }
        int next(int from, int steps) { int n = seats.size(); return Math.floorMod(from + dir * steps, n); }
    }

    private static final Map<Integer, Table> TABLES = new HashMap<>();
    private static final Map<UUID, Integer> BY_PLAYER = new HashMap<>();
    private static int nextId = 1;

    /** At an Uno table (or waiting at one to start)? */
    public static boolean inGame(ServerPlayer p) { return BY_PLAYER.containsKey(p.getUUID()); }

    // ---------------------------------------------------------------- setting up

    /** From the party games menu: a table here - your party's players are asked to join, the bots sit in. */
    public static int request(ServerPlayer o) {
        if (!com.xenowarriors.bot.BotPartyGames.partyOn(o)) { o.displayClientMessage(Component.literal("There's no party going on - throw one first").withStyle(ChatFormatting.RED), true); return 0; }
        if (inGame(o)) { show(o); return 0; }
        if (busy(o)) { o.displayClientMessage(Component.literal("You're already in a game - finish that one first").withStyle(ChatFormatting.RED), true); return 0; }
        Table t = new Table();
        t.id = nextId++; t.host = o.getUUID(); t.level = o.serverLevel(); t.rnd = new Random(o.getRandom().nextLong());
        long now = o.level().getGameTime();
        t.joined.add(o.getUUID());
        BY_PLAYER.put(o.getUUID(), t.id);
        TABLES.put(t.id, t);
        for (ServerPlayer m : com.xenowarriors.party.Parties.members(o)) {
            if (m == o || m.level() != o.level() || m.distanceTo(o) > NEAR || busy(m) || inGame(m)) continue;
            t.invited.add(m.getUUID());
            com.xenowarriors.bot.BotRequests.send(m, new com.xenowarriors.network.RequestPopupPacket(o.getGameProfile().getName() + " is dealing Uno!",
                    "Match the colour or the number - first to play their last card wins.", "/xenouno join " + t.id, "/xenouno no " + t.id, LOBBY_TICKS, 0xFFE04040));
        }
        t.lobbyUntil = t.invited.isEmpty() || testFast ? now : now + LOBBY_TICKS;
        o.displayClientMessage(Component.literal(t.invited.isEmpty() ? "Uno! Dealing..." : "Uno! Waiting a moment for your party to sit down...").withStyle(ChatFormatting.GOLD), true);
        return 1;
    }

    private static boolean busy(ServerPlayer p) {
        return com.xenowarriors.game.Rhythm.busy(p) || PvpGames.inGame(p) || com.xenowarriors.bot.BotPartyGames.busyWithYou(p);
    }

    private static int join(ServerPlayer p, int id, boolean yes) {
        Table t = TABLES.get(id);
        com.xenowarriors.network.RequestPopupPacket.dismiss(p, "/xenouno join " + id);
        if (t == null || t.dealt || !t.invited.remove(p.getUUID())) return 0;
        if (!yes || inGame(p) || busy(p)) return 1;
        t.joined.add(p.getUUID());
        BY_PLAYER.put(p.getUUID(), id);
        p.displayClientMessage(Component.literal("You sit down at the Uno table.").withStyle(ChatFormatting.GOLD), true);
        if (t.invited.isEmpty()) t.lobbyUntil = 0;                                // (everyone's answered: deal now)
        return 1;
    }

    private static void deal(MinecraftServer s, Table t) {
        for (UUID id : t.joined) {
            ServerPlayer p = s.getPlayerList().getPlayer(id);
            if (p == null) { BY_PLAYER.remove(id); continue; }
            Seat st = new Seat();
            st.player = id; st.name = p.getGameProfile().getName();
            st.charId = com.xenowarriors.character.ModCapabilities.getType(p).getId();
            t.seats.add(st);
        }
        if (t.seats.isEmpty()) { close(s, t); return; }
        // the party's bots sit in (the free ones, nearest first) - up to six at the table, at least one other player
        ServerPlayer host = s.getPlayerList().getPlayer(t.host);
        List<PartyBotEntity> bots = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (Seat st : new ArrayList<>(t.seats)) {
            ServerPlayer p = s.getPlayerList().getPlayer(st.player);
            if (p == null) continue;
            for (PartyBotEntity b : PartyBots.bots(p))
                if (seen.add(b.getId()) && b.level() == t.level && b.isAlive() && !b.downed() && b.getTarget() == null && host != null && b.distanceTo(host) <= NEAR) bots.add(b);
        }
        if (host != null) bots.sort(Comparator.comparingDouble(b -> b.distanceToSqr(host)));
        int room = MAX_SEATS - t.seats.size();
        int want = Math.max(t.seats.size() == 1 ? 1 : 0, Math.min(room, Math.max(1, 4 - t.seats.size())));   // (a table of about four - the bots fill it)
        for (PartyBotEntity b : bots) {
            if (want <= 0) break;
            Seat st = new Seat();
            st.botId = b.getId(); st.name = b.shownName(); st.charId = b.character().getId();
            t.seats.add(st);
            b.getNavigation().stop();
            want--;
        }
        if (t.seats.size() < 2) {
            if (host != null) host.displayClientMessage(Component.literal("Nobody's free to play Uno with right now").withStyle(ChatFormatting.RED), true);
            close(s, t);
            return;
        }
        // the deck
        List<Integer> cards = new ArrayList<>();
        for (int c = 0; c < 4; c++) {
            cards.add(card(c, 0));
            for (int v = 1; v <= DRAW2; v++) { cards.add(card(c, v)); cards.add(card(c, v)); }
        }
        for (int i = 0; i < 4; i++) { cards.add(card(WILD, WILD_CARD)); cards.add(card(WILD, WILD4)); }
        Collections.shuffle(cards, t.rnd);
        t.deck.addAll(cards);
        for (int i = 0; i < DEAL; i++) for (Seat st : t.seats) st.hand.add(t.deck.pop());
        // the first card: a number (anything else goes back in the deck)
        int first;
        while (true) {
            first = t.deck.pop();
            if (value(first) <= 9) break;
            t.deck.addLast(first);
        }
        t.discard.add(first);
        t.color = color(first);
        t.dealt = true;
        long now = t.level.getGameTime();
        t.startedAt = now; t.turnSince = now; t.nextBot = now + BOT_THINK;
        t.turn = t.rnd.nextInt(t.seats.size());
        t.log = "Dealt! " + t.cur().name + " goes first.";
        started++;
        for (Seat st : t.seats) if (st.human()) { ServerPlayer p = s.getPlayerList().getPlayer(st.player); if (p != null) com.xenowarriors.network.RequestPopupPacket.dismiss(p, "/xenouno join " + t.id); }
        for (UUID id : t.invited) { ServerPlayer p = s.getPlayerList().getPlayer(id); if (p != null) com.xenowarriors.network.RequestPopupPacket.dismiss(p, "/xenouno join " + t.id); }
        t.invited.clear();
        send(s, t, true);
    }

    // ---------------------------------------------------------------- the rules

    public static boolean playable(int card, int top, int color) {
        if (color(card) == WILD) return true;
        return color(card) == color || value(card) == value(top) && color(top) != WILD;
    }

    private static int seatOf(Table t, UUID player) { for (int i = 0; i < t.seats.size(); i++) if (player.equals(t.seats.get(i).player)) return i; return -1; }

    private static int drawOne(Table t) {
        if (t.deck.isEmpty()) {                                                  // (the discards, shuffled, all but the top card)
            int top = t.discard.remove(t.discard.size() - 1);
            Collections.shuffle(t.discard, t.rnd);
            t.deck.addAll(t.discard);
            t.discard.clear();
            t.discard.add(top);
        }
        return t.deck.isEmpty() ? -1 : t.deck.pop();
    }

    /** Seat {@code who} plays the card at {@code idx} of their hand ({@code pick}: the colour for a wild). False if it can't go. */
    static boolean play(MinecraftServer s, Table t, int who, int idx, int pick) {
        if (t.over || !t.dealt || who != t.turn) return false;
        Seat st = t.seats.get(who);
        if (idx < 0 || idx >= st.hand.size()) return false;
        int c = st.hand.get(idx);
        if (t.drawnCard >= 0 && c != t.drawnCard) return false;                  // (after drawing: only the card you drew)
        if (!playable(c, t.top(), t.color)) return false;
        st.hand.remove(idx);
        t.discard.add(c);
        t.drawnCard = -1;
        played++;
        int v = value(c);
        t.color = color(c) == WILD ? (pick >= 0 && pick < 4 ? pick : favourite(st)) : color(c);
        t.log = st.name + " plays " + name(c) + (color(c) == WILD ? " - " + COLOR_NAMES[t.color] : "") + ".";
        sound(s, t, SoundEvents.BOOK_PAGE_TURN, 1.2F);
        if (st.hand.isEmpty()) { win(s, t, who); return true; }
        if (st.hand.size() == 1) { t.log += " " + st.name + ": \"UNO!\""; sound(s, t, SoundEvents.NOTE_BLOCK_BELL.get(), 1.6F); }
        int steps = 1;
        if (v == SKIP) { steps = 2; t.log += " " + t.seats.get(t.next(who, 1)).name + " is skipped."; }
        else if (v == REVERSE) {
            if (t.seats.size() == 2) { steps = 2; t.log += " (a Skip, with two)"; }
            else { t.dir = -t.dir; t.log += " The other way round!"; }
        } else if (v == DRAW2 || v == WILD4) {
            int n = v == DRAW2 ? 2 : 4;
            Seat victim = t.seats.get(t.next(who, 1));
            for (int i = 0; i < n; i++) { int d = drawOne(t); if (d >= 0) victim.hand.add(d); }
            steps = 2;
            t.log += " " + victim.name + " draws " + n + " and misses a turn.";
        }
        advance(t, t.next(who, steps));
        send(s, t, false);
        return true;
    }

    /** Seat {@code who} draws a card (or, having drawn one, passes). */
    static boolean draw(MinecraftServer s, Table t, int who) {
        if (t.over || !t.dealt || who != t.turn) return false;
        Seat st = t.seats.get(who);
        if (t.drawnCard >= 0) { t.log = st.name + " keeps it."; t.drawnCard = -1; advance(t, t.next(who, 1)); send(s, t, false); return true; }
        int d = drawOne(t);
        drawn++;
        if (d < 0) { t.log = st.name + " passes (no cards left to draw)."; advance(t, t.next(who, 1)); send(s, t, false); return true; }
        st.hand.add(d);
        sound(s, t, SoundEvents.BOOK_PAGE_TURN, 0.8F);
        if (playable(d, t.top(), t.color)) {
            t.drawnCard = d;
            t.log = st.name + " draws a card - and it can go!";
            t.turnSince = t.level.getGameTime();
            t.nextBot = t.turnSince + BOT_THINK;
        } else {
            t.log = st.name + " draws a card.";
            advance(t, t.next(who, 1));
        }
        send(s, t, false);
        return true;
    }

    private static void advance(Table t, int to) {
        t.turn = to; t.drawnCard = -1;
        t.turnSince = t.level.getGameTime();
        t.nextBot = t.turnSince + (testFast ? 1 : BOT_THINK);
    }

    /** The colour this hand has most of. */
    private static int favourite(Seat st) {
        int[] n = new int[4];
        for (int c : st.hand) if (color(c) < 4) n[color(c)]++;
        int best = 0;
        for (int i = 1; i < 4; i++) if (n[i] > n[best]) best = i;
        return best;
    }

    /** A bot's turn: a card that goes (an action card when the next one's nearly out, a Wild last of all), or it draws. */
    private static void botTurn(MinecraftServer s, Table t) {
        Seat st = t.cur();
        int nextCards = t.seats.get(t.next(t.turn, 1)).hand.size();
        int best = -1, bestScore = Integer.MIN_VALUE;
        for (int i = 0; i < st.hand.size(); i++) {
            int c = st.hand.get(i);
            if (t.drawnCard >= 0 && c != t.drawnCard) continue;
            if (!playable(c, t.top(), t.color)) continue;
            int v = value(c), score;
            if (color(c) == WILD) score = v == WILD4 ? (nextCards <= 2 ? 60 : -20) : -10;
            else if (v >= SKIP) score = nextCards <= 2 ? 50 : 20 + t.rnd.nextInt(10);
            else score = v + t.rnd.nextInt(6);
            if (score > bestScore) { bestScore = score; best = i; }
        }
        if (best >= 0) { play(s, t, t.turn, best, favourite(st)); return; }
        draw(s, t, t.turn);
    }

    private static void win(MinecraftServer s, Table t, int who) {
        Seat w = t.seats.get(who);
        t.over = true;
        t.log = w.name + " plays their last card - " + w.name + " wins!";
        int players = t.seats.size();
        for (Seat st : t.seats) {
            if (st.human()) {
                ServerPlayer p = s.getPlayerList().getPlayer(st.player);
                if (p == null) continue;
                for (Seat other : t.seats) if (!other.human() && t.level.getEntity(other.botId) instanceof PartyBotEntity b)
                    com.xenowarriors.party.Bonds.addXp(p, b.charKey(), BOND);
                if (st == w) {
                    wins++;
                    int money = WIN_MONEY + MONEY_PER_PLAYER * (players - 1);
                    p.sendSystemMessage(Component.literal("You win Uno against " + (players - 1) + (players == 2 ? " other player!" : " other players!") + " +" + money + " Money").withStyle(ChatFormatting.GOLD));
                    com.xenowarriors.bot.BotPartyGames.reward(p, new Stat[]{Stat.SPEED, Stat.DEFENSE, Stat.ATTACK}, WIN_XP + 0.1F * (players - 2), 1.0F, "Uno");
                    com.xenowarriors.economy.Money.add(p, money, true);
                } else {
                    p.sendSystemMessage(Component.literal(w.name + " wins Uno - you had " + st.hand.size() + (st.hand.size() == 1 ? " card left." : " cards left.")).withStyle(ChatFormatting.YELLOW));
                    for (Stat x : new Stat[]{Stat.SPEED, Stat.DEFENSE}) com.xenowarriors.stats.Stats.addXp(p, x, x.needed(com.xenowarriors.stats.Stats.level(p, x)) * LOSE_XP);
                }
            } else if (st == w && t.level.getEntity(st.botId) instanceof PartyBotEntity b) {
                botWins++;
                com.xenowarriors.bot.BotPartyGames.botWon(b);
            }
        }
        sound(s, t, SoundEvents.PLAYER_LEVELUP, 1.2F);
        send(s, t, false);
        close(s, t);
    }

    private static void close(MinecraftServer s, Table t) {
        t.over = true;
        TABLES.remove(t.id);
        for (Seat st : t.seats) if (st.human()) BY_PLAYER.remove(st.player);
        for (UUID id : t.joined) BY_PLAYER.remove(id);
    }

    /** Someone left the table (logged out, wandered off, gave up): their cards go back into the deck. */
    private static void leave(MinecraftServer s, Table t, int who, String why) {
        Seat st = t.seats.remove(who);
        if (st.human()) BY_PLAYER.remove(st.player);
        t.deck.addAll(st.hand);
        long humans = t.seats.stream().filter(Seat::human).count();
        if (humans == 0 || t.seats.size() < 2) {
            t.log = st.name + " " + why + " - the game's over.";
            for (Seat x : t.seats) if (x.human()) { ServerPlayer p = s.getPlayerList().getPlayer(x.player); if (p != null) p.displayClientMessage(Component.literal(t.log).withStyle(ChatFormatting.GRAY), false); }
            t.over = true;
            send(s, t, false);
            close(s, t);
            return;
        }
        boolean theirTurn = who == t.turn;
        if (who < t.turn) t.turn--;
        else if (theirTurn && t.dir < 0) t.turn = who - 1;                     // (their turn, going the other way round: the one before them is next)
        t.turn = Math.floorMod(t.turn, t.seats.size());
        if (theirTurn) { t.drawnCard = -1; t.turnSince = t.level.getGameTime(); t.nextBot = t.turnSince + BOT_THINK; }
        t.log = st.name + " " + why + ".";
        send(s, t, false);
    }

    // ---------------------------------------------------------------- the clock

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || TABLES.isEmpty()) return;
        MinecraftServer s = e.getServer();
        for (Table t : new ArrayList<>(TABLES.values())) {
            long now = t.level.getGameTime();
            if (!t.dealt) { if (now >= t.lobbyUntil) deal(s, t); continue; }
            // anyone gone (logged out, another world, far off)
            for (int i = t.seats.size() - 1; i >= 0 && !t.over; i--) {
                Seat st = t.seats.get(i);
                if (st.human()) {
                    ServerPlayer p = s.getPlayerList().getPlayer(st.player);
                    if (p == null || p.level() != t.level || !p.isAlive()) leave(s, t, i, "left the table");
                } else if (t.level.getEntity(st.botId) instanceof PartyBotEntity b && b.isAlive()) st.gone = 0;
                else if (++st.gone > 40) leave(s, t, i, "left the table");              // (two seconds: its chunk may only be loading)
            }
            if (t.over) continue;
            if (now - t.startedAt > GAME_TICKS) {
                t.log = "Time's up - nobody wins this one.";
                t.over = true;
                send(s, t, false);
                close(s, t);
                continue;
            }
            Seat cur = t.cur();
            if (!cur.human()) {
                if (t.level.getEntity(cur.botId) instanceof PartyBotEntity b) b.getNavigation().stop();
                if (now >= t.nextBot) botTurn(s, t);
            } else if (now - t.turnSince > TURN_TICKS) {                          // (too long: a card's drawn for you)
                ServerPlayer p = s.getPlayerList().getPlayer(cur.player);
                if (p != null) p.displayClientMessage(Component.literal("Uno: you took too long - a card's drawn for you").withStyle(ChatFormatting.GRAY), true);
                draw(s, t, t.turn);
                if (!t.over && t.drawnCard >= 0 && t.cur() == cur) draw(s, t, t.turn);    // (and kept)
            }
            // the bots at the table keep looking at whoever's turn it is
            if (now % 10 == 0) for (Seat st : t.seats) if (!st.human() && t.level.getEntity(st.botId) instanceof PartyBotEntity b) {
                net.minecraft.world.entity.Entity look = t.cur().human() ? s.getPlayerList().getPlayer(t.cur().player) : t.level.getEntity(t.cur().botId);
                if (look != null && look != b) b.getLookControl().setLookAt(look);
            }
        }
    }

    // ---------------------------------------------------------------- what each player sees

    public static final String[] COLOR_NAMES = {"Red", "Yellow", "Green", "Blue", "Wild"};

    public static String name(int c) {
        int v = value(c);
        String what = v <= 9 ? String.valueOf(v) : v == SKIP ? "Skip" : v == REVERSE ? "Reverse" : v == DRAW2 ? "Draw Two" : v == WILD_CARD ? "Wild" : "Wild Draw Four";
        return color(c) == WILD ? what : COLOR_NAMES[color(c)] + " " + what;
    }

    private static void send(MinecraftServer s, Table t, boolean open) {
        int n = t.seats.size();
        String[] names = new String[n], chars = new String[n];
        int[] counts = new int[n];
        for (int i = 0; i < n; i++) { Seat st = t.seats.get(i); names[i] = st.name; chars[i] = st.charId; counts[i] = st.hand.size(); }
        int winner = -1;
        if (t.over) for (int i = 0; i < n; i++) if (t.seats.get(i).hand.isEmpty()) winner = i;
        for (int i = 0; i < n; i++) {
            Seat st = t.seats.get(i);
            if (!st.human()) continue;
            ServerPlayer p = s.getPlayerList().getPlayer(st.player);
            if (p == null) continue;
            int[] hand = st.hand.stream().mapToInt(Integer::intValue).toArray();
            ModNetwork.sendToPlayer(new UnoStatePacket(t.id, i, hand, t.discard.isEmpty() ? -1 : t.top(), t.color, t.turn, t.dir, names, chars, counts,
                    t.turn == i ? t.drawnCard : -1, t.deck.size(), t.log, t.over, winner, open), p);
        }
    }

    /** Your table on screen again (after closing it). */
    public static void show(ServerPlayer p) {
        Integer id = BY_PLAYER.get(p.getUUID());
        Table t = id == null ? null : TABLES.get(id);
        if (t == null || !t.dealt) { p.displayClientMessage(Component.literal(t == null ? "You're not at an Uno table" : "The cards are being dealt...").withStyle(ChatFormatting.GRAY), true); return; }
        int i = seatOf(t, p.getUUID());
        if (i < 0) return;
        send(p.server, t, true);
    }

    /** A player's click: 0 play the card at {@code idx} ({@code pick}: a wild's colour), 1 draw / keep, 2 leave the table. */
    public static void action(ServerPlayer p, int id, int what, int idx, int pick) {
        Table t = TABLES.get(id);
        if (t == null || !t.dealt || t.over) return;
        int i = seatOf(t, p.getUUID());
        if (i < 0) return;
        switch (what) {
            case 0 -> { if (!play(p.server, t, i, idx, pick)) send(p.server, t, false); }
            case 1 -> draw(p.server, t, i);
            case 2 -> leave(p.server, t, i, "gave up");
            default -> {}
        }
    }

    private static void sound(MinecraftServer s, Table t, net.minecraft.sounds.SoundEvent e, float pitch) {
        for (Seat st : t.seats) if (st.human()) {
            ServerPlayer p = s.getPlayerList().getPlayer(st.player);
            if (p != null) p.playNotifySound(e, SoundSource.PLAYERS, 0.6F, pitch);
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("xenouno")
                .executes(c -> { show(c.getSource().getPlayerOrException()); return 1; })
                .then(Commands.literal("join").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(c -> join(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "id"), true))))
                .then(Commands.literal("no").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(c -> join(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "id"), false)))));
    }

    /** A line in chat to get back to your table (the screen closed). */
    public static Component backLink() {
        return Component.literal("[Back to the Uno table]").withStyle(st -> st.withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/xenouno")));
    }

    // ---------------------------------------------------------------- tests

    /** (Tests) the table you're at: seats, your hand size, whose turn, over. */
    public static String stateForTest(ServerPlayer p) {
        Integer id = BY_PLAYER.get(p.getUUID());
        Table t = id == null ? null : TABLES.get(id);
        if (t == null) return "no table";
        int i = seatOf(t, p.getUUID());
        return "seats " + t.seats.size() + " dealt " + t.dealt + " me " + i + " hand " + (i < 0 ? -1 : t.seats.get(i).hand.size()) + " turn " + t.turn + " top " + (t.discard.isEmpty() ? "-" : name(t.top()));
    }

    /** (Tests) plays your turn for you: a card that goes, or a draw. True if it was your turn. */
    public static boolean autoTurnForTest(ServerPlayer p) {
        Integer id = BY_PLAYER.get(p.getUUID());
        Table t = id == null ? null : TABLES.get(id);
        if (t == null || !t.dealt || t.over) return false;
        int i = seatOf(t, p.getUUID());
        if (i != t.turn) return false;
        Seat st = t.seats.get(i);
        for (int k = 0; k < st.hand.size(); k++) if ((t.drawnCard < 0 || st.hand.get(k) == t.drawnCard) && playable(st.hand.get(k), t.top(), t.color)) { play(p.server, t, i, k, favourite(st)); return true; }
        draw(p.server, t, i);
        return true;
    }

    /** (Tests) your hand becomes one card that goes - the next turn of yours wins. */
    public static void almostWonForTest(ServerPlayer p) {
        Integer id = BY_PLAYER.get(p.getUUID());
        Table t = id == null ? null : TABLES.get(id);
        if (t == null || !t.dealt) return;
        int i = seatOf(t, p.getUUID());
        if (i < 0) return;
        t.seats.get(i).hand.clear();
        t.seats.get(i).hand.add(card(WILD, WILD_CARD));
    }

    public static boolean atTableForTest(ServerPlayer p) { return inGame(p); }

    public static void serverReset() { TABLES.clear(); BY_PLAYER.clear(); }
}
