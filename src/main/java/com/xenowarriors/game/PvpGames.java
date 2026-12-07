package com.xenowarriors.game;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.PvpArmPacket;
import com.xenowarriors.network.PvpMenuPacket;
import com.xenowarriors.network.RequestPopupPacket;
import com.xenowarriors.stats.Stat;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Party games between players: while a party's on (BotPartyTime) - yours, or one you're at - right-click another player
 * to ask them to arm wrestle, have a rap battle or a dance-off. They get a request card; yes starts it for both of you.
 * Once you've asked someone, 20 seconds before you can ask anyone again. Arm wrestling: you both mash left click - the
 * stronger (Attack) pushes a little harder per click. Rap battles and dance-offs: the same song for both (the rhythm
 * game), the higher score wins. Nobody else (bots, other players) can ask someone who's already in a game.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class PvpGames {
    private PvpGames() {}

    public static final int COOLDOWN = 20 * 20, ASK_TICKS = 20 * 20, ARM_TICKS = 20 * 22, NEAR = 32;
    public static final String[] KINDS = {"", "arm wrestle", "have a rap battle", "have a dance-off"};

    record Request(int id, UUID from, UUID to, int kind, long until) {}
    static final class Arm { final int id; final UUID a, b; float bar = 0.5F; long start, endAt = -1; int outcome = -1; Arm(int id, UUID a, UUID b) { this.id = id; this.a = a; this.b = b; } }
    static final class Duel { final UUID a, b; final String mode; Rhythm.Result ra, rb; Duel(UUID a, UUID b, String mode) { this.a = a; this.b = b; this.mode = mode; } }

    private static final Map<Integer, Request> REQUESTS = new HashMap<>();
    private static final Map<UUID, Long> COOL = new HashMap<>();
    private static final Map<Integer, Arm> ARMS = new HashMap<>();
    private static final Map<UUID, Integer> IN_ARM = new HashMap<>();
    private static final Set<UUID> IN_DUEL = new HashSet<>();
    private static int nextId = 1;
    /** (Tests) */
    public static int asked, accepted, armsDone, duelsDone, menus;

    /** In a game right now: a rhythm game, an arm wrestle, a duel, or a party game with a bot. */
    public static boolean inGame(ServerPlayer p) {
        return Rhythm.busy(p) || IN_ARM.containsKey(p.getUUID()) || IN_DUEL.contains(p.getUUID()) || com.xenowarriors.bot.BotPartyGames.busyWithYou(p);
    }

    /** At a party: their own, or near someone else's (within 32 blocks). */
    public static boolean atParty(ServerPlayer p) {
        if (com.xenowarriors.bot.BotPartyTime.active(p)) return true;
        for (ServerPlayer o : p.server.getPlayerList().getPlayers())
            if (o != p && o.level() == p.level() && o.distanceToSqr(p) < NEAR * NEAR && com.xenowarriors.bot.BotPartyTime.active(o)) return true;
        return false;
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getTarget() instanceof ServerPlayer t) || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (!(atParty(p) || atParty(t))) return;                                   // (only while a party's on)
        e.setCanceled(true);
        e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        long now = p.level().getGameTime(), cd = COOL.getOrDefault(p.getUUID(), 0L) - now;
        if (cd > 0) { p.displayClientMessage(Component.literal("Wait " + (cd / 20 + 1) + "s before asking someone again.").withStyle(ChatFormatting.GRAY), true); return; }
        if (inGame(p)) { p.displayClientMessage(Component.literal("Finish your game first.").withStyle(ChatFormatting.GRAY), true); return; }
        if (inGame(t)) { p.displayClientMessage(Component.literal(t.getGameProfile().getName() + " is in the middle of a game.").withStyle(ChatFormatting.GRAY), true); return; }
        menus++;
        ModNetwork.sendToPlayer(new PvpMenuPacket(t.getId(), t.getGameProfile().getName()), p);
    }

    /** They picked a game for that player on the menu. */
    public static void choose(ServerPlayer p, int targetId, int kind) {
        if (kind < 1 || kind >= KINDS.length || !(p.level().getEntity(targetId) instanceof ServerPlayer t) || t == p) return;
        long now = p.level().getGameTime();
        if (COOL.getOrDefault(p.getUUID(), 0L) > now || inGame(p) || inGame(t) || !(atParty(p) || atParty(t)) || p.distanceToSqr(t) > 16 * 16) return;
        COOL.put(p.getUUID(), now + COOLDOWN);
        int id = nextId++;
        REQUESTS.put(id, new Request(id, p.getUUID(), t.getUUID(), kind, now + ASK_TICKS));
        asked++;
        String n = p.getGameProfile().getName();
        com.xenowarriors.bot.BotRequests.send(t, new RequestPopupPacket(n + " wants to " + KINDS[kind] + "!",
                kind == 1 ? "Mash left click to push their arm down." : "The same song for both of you - the higher score wins.",
                "/xenopvp yes " + id, "/xenopvp no " + id, ASK_TICKS, kind == 1 ? 0xFFFFB040 : 0xFFE060E0));
        p.displayClientMessage(Component.literal("Asked " + t.getGameProfile().getName() + " to " + KINDS[kind] + ".").withStyle(ChatFormatting.AQUA), true);
    }

    private static int answer(ServerPlayer t, int id, boolean yes) {
        Request r = REQUESTS.remove(id);
        RequestPopupPacket.dismiss(t, "/xenopvp yes " + id);
        if (r == null || !r.to.equals(t.getUUID())) return 0;
        ServerPlayer p = t.server.getPlayerList().getPlayer(r.from);
        if (p == null) return 0;
        if (!yes) { p.displayClientMessage(Component.literal(t.getGameProfile().getName() + " said no.").withStyle(ChatFormatting.GRAY), true); return 1; }
        if (inGame(p) || inGame(t)) { t.displayClientMessage(Component.literal("One of you is in another game now.").withStyle(ChatFormatting.GRAY), true); return 1; }
        accepted++;
        if (r.kind == 1) startArm(p, t);
        else startDuel(p, t, r.kind == 2 ? "rap" : "dance");
        return 1;
    }

    // ------------------------------------------------------------------ arm wrestling

    static void startArm(ServerPlayer a, ServerPlayer b) {
        Arm g = new Arm(nextId++, a.getUUID(), b.getUUID());
        g.start = a.level().getGameTime() + 40;                                    // (Ready... Set... GO!)
        ARMS.put(g.id, g); IN_ARM.put(a.getUUID(), g.id); IN_ARM.put(b.getUUID(), g.id);
        send(a.server, g);
    }

    /** One push from this player (a left click on their arm wrestling screen). */
    public static void push(ServerPlayer p, int id) {
        Arm g = ARMS.get(id);
        if (g == null || g.outcome >= 0 || p.level().getGameTime() < g.start) return;
        ServerPlayer a = p.server.getPlayerList().getPlayer(g.a), b = p.server.getPlayerList().getPlayer(g.b);
        if (a == null || b == null) return;
        float sa = Math.max(1, com.xenowarriors.stats.Stats.level(a, Stat.ATTACK)), sb = Math.max(1, com.xenowarriors.stats.Stats.level(b, Stat.ATTACK));
        float step = 0.03F;
        if (p.getUUID().equals(g.a)) g.bar -= step * Mth.clamp((float) Math.sqrt(sa / sb), 0.75F, 1.35F);
        else if (p.getUUID().equals(g.b)) g.bar += step * Mth.clamp((float) Math.sqrt(sb / sa), 0.75F, 1.35F);
        if (g.bar <= 0F || g.bar >= 1F) end(p.server, g);
    }

    static void end(MinecraftServer s, Arm g) {
        if (g.outcome >= 0) return;
        g.bar = Mth.clamp(g.bar, 0F, 1F);
        g.outcome = g.bar < 0.5F ? 0 : 1;                                          // 0: a won, 1: b won
        g.endAt = s.overworld().getGameTime() + 50;
        armsDone++;
        ServerPlayer a = s.getPlayerList().getPlayer(g.a), b = s.getPlayerList().getPlayer(g.b);
        ServerPlayer w = g.outcome == 0 ? a : b, lo = g.outcome == 0 ? b : a;
        if (w != null) {
            w.sendSystemMessage(Component.literal("You win the arm wrestle" + (lo == null ? "!" : " against " + lo.getGameProfile().getName() + "!")).withStyle(ChatFormatting.GOLD));
            com.xenowarriors.stats.Stats.addXp(w, Stat.ATTACK, Stat.ATTACK.needed(com.xenowarriors.stats.Stats.level(w, Stat.ATTACK)) * 0.15F);
        }
        if (lo != null) lo.sendSystemMessage(Component.literal((w == null ? "They" : w.getGameProfile().getName()) + " wins the arm wrestle.").withStyle(ChatFormatting.YELLOW));
        send(s, g);
    }

    static void send(MinecraftServer s, Arm g) {
        ServerPlayer a = s.getPlayerList().getPlayer(g.a), b = s.getPlayerList().getPlayer(g.b);
        if (a != null) ModNetwork.sendToPlayer(new PvpArmPacket(g.id, b == null ? "?" : b.getGameProfile().getName(), g.bar, g.outcome < 0 ? -1 : g.outcome == 0 ? 1 : 0, (int) Math.max(0, g.start - s.overworld().getGameTime())), a);
        if (b != null) ModNetwork.sendToPlayer(new PvpArmPacket(g.id, a == null ? "?" : a.getGameProfile().getName(), 1F - g.bar, g.outcome < 0 ? -1 : g.outcome == 1 ? 1 : 0, (int) Math.max(0, g.start - s.overworld().getGameTime())), b);
    }

    // ------------------------------------------------------------------ rap battles and dance-offs

    static void startDuel(ServerPlayer a, ServerPlayer b, String mode) {
        Duel d = new Duel(a.getUUID(), b.getUUID(), mode);
        long seed = a.getRandom().nextLong();
        IN_DUEL.add(a.getUUID()); IN_DUEL.add(b.getUUID());
        Rhythm.start(a, mode, 3, b.getGameProfile().getName(), "", seed, r -> { d.ra = r; duelDone(a.server, d); });
        Rhythm.start(b, mode, 3, a.getGameProfile().getName(), "", seed, r -> { d.rb = r; duelDone(a.server, d); });
    }

    static void duelDone(MinecraftServer s, Duel d) {
        if (d.ra == null || d.rb == null) return;
        IN_DUEL.remove(d.a); IN_DUEL.remove(d.b);
        duelsDone++;
        ServerPlayer a = s.getPlayerList().getPlayer(d.a), b = s.getPlayerList().getPlayer(d.b);
        int sa = d.ra.quit() ? -1 : d.ra.score(), sb = d.rb.quit() ? -1 : d.rb.score();
        String what = d.mode.equals("rap") ? "rap battle" : "dance-off";
        String na = a == null ? "?" : a.getGameProfile().getName(), nb = b == null ? "?" : b.getGameProfile().getName();
        Component msg = sa == sb ? Component.literal("The " + what + " is a draw! (" + Math.max(0, sa) + " each)").withStyle(ChatFormatting.GRAY)
                : Component.literal((sa > sb ? na : nb) + " wins the " + what + "! (" + Math.max(0, sa) + " to " + Math.max(0, sb) + ")").withStyle(ChatFormatting.GOLD);
        if (a != null) a.sendSystemMessage(msg);
        if (b != null) b.sendSystemMessage(msg);
        ServerPlayer w = sa > sb ? a : sb > sa ? b : null;
        if (w != null) com.xenowarriors.stats.Stats.addXp(w, Stat.SPEED, Stat.SPEED.needed(com.xenowarriors.stats.Stats.level(w, Stat.SPEED)) * 0.15F);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer s = e.getServer();
        long now = s.overworld().getGameTime();
        REQUESTS.values().removeIf(r -> r.until < now);
        for (Arm g : ARMS.values().toArray(new Arm[0])) {
            ServerPlayer a = s.getPlayerList().getPlayer(g.a), b = s.getPlayerList().getPlayer(g.b);
            if (g.outcome < 0 && (a == null || b == null)) { if (a == null) g.bar = 1F; else g.bar = 0F; end(s, g); }
            else if (g.outcome < 0 && now > g.start + ARM_TICKS) end(s, g);            // (time's up: whoever's ahead)
            if (g.outcome >= 0 && now > g.endAt) { ARMS.remove(g.id); IN_ARM.remove(g.a); IN_ARM.remove(g.b); continue; }
            if (now % 2 == 0) send(s, g);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) { COOL.remove(e.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("xenopvp")
                .then(Commands.literal("yes").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(c -> answer(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "id"), true))))
                .then(Commands.literal("no").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(c -> answer(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "id"), false)))));
    }

    /** (Tests) */
    public static void cooldownForTest(ServerPlayer p) { COOL.remove(p.getUUID()); }
    public static long cooldownLeft(ServerPlayer p) { return Math.max(0, COOL.getOrDefault(p.getUUID(), 0L) - p.level().getGameTime()); }

    public static void serverReset() { REQUESTS.clear(); COOL.clear(); ARMS.clear(); IN_ARM.clear(); IN_DUEL.clear(); }
}
