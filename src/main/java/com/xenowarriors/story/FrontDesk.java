package com.xenowarriors.story;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Kusini's Farm's front desk (Mikiko's storyline hub - ask Fox Girl): a Diner Dash-style rush for up to 4 players.
 * Customers come in and sit at the six tables. Take their order (click the table), the kitchen cooks it, pick it up
 * from the pass and bring it to them before they run out of patience; when they've eaten, clear the table. Everyone
 * in the hub plays together, each with their own hands (one dish at a time). Tips are pay; Fox Girl's bond grows
 * with how well the shift went.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FrontDesk {
    private FrontDesk() {}

    public static final String[] DISHES = {"Fox Burger", "Carrot Soup", "Egg Bowl", "Fresh Milk", "Berry Pie"};
    public static final String[] GUESTS = {"natturo", "student1", "student2", "news_girl", "cindy", "tatsu", "peri", "ongaku"};
    public static final int TABLES = 6, PASS = 4, LENGTH = 20 * 120, PATIENCE = 20 * 26, COOK = 20 * 3, EAT = 20 * 4;
    /** customer states */
    public static final int EMPTY = 0, ORDER = 1, WAITING = 2, EATING = 3, DIRTY = 4;

    static final class Table { int state, dish = -1, patience, timer, guest; }
    static final class Session {
        final UUID host; final List<UUID> players = new ArrayList<>();
        final Table[] tables = new Table[TABLES];
        final int[] pass = new int[PASS];                                          // ready dishes (-1 none)
        final List<int[]> cooking = new ArrayList<>();                            // {dish, ready at}
        final Map<UUID, Integer> hands = new HashMap<>(), tips = new HashMap<>();
        long started, ends, nextGuest;
        int served, lost;
        Session(UUID host) { this.host = host; for (int i = 0; i < TABLES; i++) tables[i] = new Table(); Arrays.fill(pass, -1); }
    }
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();   // by host
    private static final Map<UUID, UUID> MEMBER = new HashMap<>();        // player -> host
    /** (Tests) shifts played, guests served. */
    public static int shifts, servedTotal;

    private static long now(MinecraftServer s) { return s.overworld().getGameTime(); }

    /** Fox Girl asked: everyone in your hub with you (up to 4) works the shift. */
    public static void start(ServerPlayer p) {
        if (MEMBER.containsKey(p.getUUID())) { send(p.server, SESSIONS.get(MEMBER.get(p.getUUID()))); return; }
        StoryRun.Run r = StoryRun.runOf(p);
        List<ServerPlayer> who = new ArrayList<>();
        if (r != null) for (ServerPlayer m : StoryRun.players(p.server, r)) if (who.size() < 4 && !MEMBER.containsKey(m.getUUID())) who.add(m);
        if (!who.contains(p)) { who.add(0, p); while (who.size() > 4) who.remove(who.size() - 1); }
        Session s = new Session(p.getUUID());
        long t = now(p.server);
        s.started = t; s.ends = t + LENGTH + 60; s.nextGuest = t + 60;
        for (ServerPlayer m : who) { s.players.add(m.getUUID()); MEMBER.put(m.getUUID(), s.host); s.hands.put(m.getUUID(), -1); s.tips.put(m.getUUID(), 0); }
        SESSIONS.put(s.host, s);
        shifts++;
        for (ServerPlayer m : players(p.server, s))
            m.sendSystemMessage(Component.literal("Fox Girl: ").withStyle(ChatFormatting.GOLD).append(Component.literal("Front desk's yours! Take their orders, bring the food, clear the tables. Don't keep anyone waiting!").withStyle(ChatFormatting.WHITE)));
        send(p.server, s);
    }

    static List<ServerPlayer> players(MinecraftServer server, Session s) {
        List<ServerPlayer> l = new ArrayList<>();
        for (UUID u : s.players) { ServerPlayer p = server.getPlayerList().getPlayer(u); if (p != null) l.add(p); }
        return l;
    }

    public static boolean busy(ServerPlayer p) { return MEMBER.containsKey(p.getUUID()); }

    /** A click: a table (take the order / serve / clear) or a dish on the pass (pick it up); -1 quits. */
    public static void act(ServerPlayer p, int kind, int i) {
        UUID h = MEMBER.get(p.getUUID());
        Session s = h == null ? null : SESSIONS.get(h);
        if (s == null) return;
        long t = now(p.server);
        if (kind < 0) { leave(p, s); return; }
        if (t < s.started + 60 || t >= s.ends - 60) return;                         // (the count-in / it's over)
        int hand = s.hands.getOrDefault(p.getUUID(), -1);
        if (kind == 0 && i >= 0 && i < TABLES) {
            Table tb = s.tables[i];
            switch (tb.state) {
                case ORDER -> { tb.state = WAITING; tb.patience = Math.max(tb.patience, PATIENCE * 3 / 4); s.cooking.add(new int[]{tb.dish, (int) (t + COOK + p.getRandom().nextInt(30))}); }
                case WAITING -> {
                    if (hand != tb.dish) return;
                    s.hands.put(p.getUUID(), -1);
                    tb.state = EATING; tb.timer = EAT;
                    int tip = 10 + tb.patience * 30 / PATIENCE;                    // (the sooner, the better the tip)
                    s.tips.merge(p.getUUID(), tip, Integer::sum);
                    s.served++; servedTotal++;
                }
                case DIRTY -> { tb.state = EMPTY; s.tips.merge(p.getUUID(), 2, Integer::sum); }
                default -> {}
            }
        } else if (kind == 1 && i >= 0 && i < PASS && s.pass[i] >= 0 && hand < 0) {
            s.hands.put(p.getUUID(), s.pass[i]);
            s.pass[i] = -1;
        } else if (kind == 2 && hand >= 0) s.hands.put(p.getUUID(), -1);           // (put it back down: binned)
        send(p.server, s);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || SESSIONS.isEmpty()) return;
        MinecraftServer server = e.getServer();
        long t = now(server);
        for (Session s : new ArrayList<>(SESSIONS.values())) {
            if (players(server, s).isEmpty()) { end(server, s); continue; }
            if (t >= s.ends) { end(server, s); continue; }
            if (t >= s.started + 60 && t < s.ends - 60) step(server, s, t);
            if (t % 4 == 0) send(server, s);
        }
    }

    private static void step(MinecraftServer server, Session s, long t) {
        var rnd = server.overworld().random;
        int n = Math.max(1, s.players.size());
        if (t >= s.nextGuest) {                                                     // a new guest (faster as the shift goes on, more with more of you)
            List<Integer> free = new ArrayList<>();
            for (int i = 0; i < TABLES; i++) if (s.tables[i].state == EMPTY) free.add(i);
            if (!free.isEmpty()) {
                Table tb = s.tables[free.get(rnd.nextInt(free.size()))];
                tb.state = ORDER; tb.dish = rnd.nextInt(DISHES.length); tb.patience = PATIENCE; tb.guest = rnd.nextInt(GUESTS.length);
            }
            float k = 1F - (t - s.started) / (float) LENGTH * 0.45F;
            s.nextGuest = t + (long) ((110 + rnd.nextInt(80)) * k / (0.6F + 0.4F * n));
        }
        for (Table tb : s.tables) {
            if (tb.state == ORDER || tb.state == WAITING) {
                if (--tb.patience <= 0) { tb.state = DIRTY; tb.dish = -1; s.lost++; }   // (they stormed out - a mess left behind)
            } else if (tb.state == EATING && --tb.timer <= 0) { tb.state = DIRTY; tb.dish = -1; }
        }
        for (Iterator<int[]> it = s.cooking.iterator(); it.hasNext(); ) {
            int[] c = it.next();
            if (t < c[1]) continue;
            for (int i = 0; i < PASS; i++) if (s.pass[i] < 0) { s.pass[i] = c[0]; it.remove(); break; }
        }
    }

    private static void leave(ServerPlayer p, Session s) {
        s.players.remove(p.getUUID());
        MEMBER.remove(p.getUUID());
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.DeskStatePacket(new CompoundTag()), p);   // (its screen closes)
        if (s.players.isEmpty()) end(p.server, s);
    }

    private static void end(MinecraftServer server, Session s) {
        SESSIONS.remove(s.host);
        int total = 0; for (int v : s.tips.values()) total += v;
        float rating = s.served + s.lost == 0 ? 0F : s.served / (float) (s.served + s.lost);
        for (UUID u : s.players) {
            MEMBER.remove(u);
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p == null) continue;
            int tips = s.tips.getOrDefault(u, 0);
            com.xenowarriors.economy.Money.add(p, tips * 2L, true);
            com.xenowarriors.party.Bonds.addXp(p, "fox_girl", 6F + 30F * rating * Math.min(1F, s.served / 8F));
            CompoundTag done = new CompoundTag();
            done.putBoolean("over", true); done.putInt("served", s.served); done.putInt("lost", s.lost); done.putInt("tips", tips); done.putInt("total", total);
            com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.DeskStatePacket(done), p);
            p.sendSystemMessage(Component.literal("Fox Girl: ").withStyle(ChatFormatting.GOLD).append(Component.literal(
                    rating >= 0.85F ? "Wow - what a shift! The customers loved you." : rating >= 0.5F ? "Not bad! A few grumpy ones, but we made it." : "...We'll work on it. Thanks for the help anyway.").withStyle(ChatFormatting.WHITE)));
            p.sendSystemMessage(Component.literal("Front desk: " + s.served + " served, " + s.lost + " walked out. Your tips: " + tips + " (+" + tips * 2 + " Money)").withStyle(ChatFormatting.GOLD));
        }
    }

    static void send(MinecraftServer server, Session s) {
        if (s == null) return;
        long t = now(server);
        CompoundTag c = new CompoundTag();
        c.putInt("left", (int) Math.max(0, (s.ends - 60 - t) / 20));
        c.putInt("countIn", (int) Math.max(0, (s.started + 60 - t) / 20));
        ListTag tables = new ListTag();
        for (Table tb : s.tables) { CompoundTag x = new CompoundTag(); x.putInt("s", tb.state); x.putInt("d", tb.dish); x.putFloat("p", tb.patience / (float) PATIENCE); x.putInt("g", tb.guest); tables.add(x); }
        c.put("tables", tables);
        c.putIntArray("pass", s.pass.clone());
        c.putInt("cooking", s.cooking.size());
        c.putInt("served", s.served); c.putInt("lost", s.lost);
        ListTag ps = new ListTag();
        for (UUID u : s.players) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            CompoundTag x = new CompoundTag();
            x.putString("n", p == null ? "?" : p.getGameProfile().getName()); x.putUUID("u", u);
            x.putInt("hand", s.hands.getOrDefault(u, -1)); x.putInt("tips", s.tips.getOrDefault(u, 0));
            ps.add(x);
        }
        c.put("players", ps);
        for (ServerPlayer p : players(server, s)) com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.DeskStatePacket(c), p);
    }

    public static void serverReset() { SESSIONS.clear(); MEMBER.clear(); }

    /** (Tests) a shift's state for this player: {served, lost, my hand} or null. */
    public static int[] stateForTest(ServerPlayer p) {
        UUID h = MEMBER.get(p.getUUID());
        Session s = h == null ? null : SESSIONS.get(h);
        return s == null ? null : new int[]{s.served, s.lost, s.hands.getOrDefault(p.getUUID(), -1)};
    }

    /** (Tests) skips the count-in, sets a table's guest wanting a dish, and that dish ready on the pass. */
    public static void setupForTest(ServerPlayer p, int table, int dish) {
        Session s = SESSIONS.get(MEMBER.get(p.getUUID()));
        if (s == null) return;
        s.started = now(p.server) - 61;
        s.tables[table].state = ORDER; s.tables[table].dish = dish; s.tables[table].patience = PATIENCE;
        s.pass[0] = dish;
        s.nextGuest = Long.MAX_VALUE;
    }

    public static void endForTest(ServerPlayer p) { UUID h = MEMBER.get(p.getUUID()); if (h != null && SESSIONS.get(h) != null) end(p.server, SESSIONS.get(h)); }
}
