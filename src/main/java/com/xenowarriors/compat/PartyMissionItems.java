package com.xenowarriors.compat;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.RequestPopupPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

/**
 * Party members help with each other's DragonMineZ item missions. When your mission still needs something (a Bucket of
 * Milk...) and someone in your party carries it, they're asked: hand it to you, or put just what you're short into the
 * party's Mission Bag (which counts for your mission). Or they can have it done automatically from then on
 * (/xenomission auto on|off). Only the amount you're short moves, never more; worn armor stays put. DragonMineZ only.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PartyMissionItems {
    private PartyMissionItems() {}

    public static final String AUTO = "xw_mission_autogive";
    static final int ASK_TICKS = 30 * 20, ASK_AGAIN = 90 * 20, CHECK = 40;
    private record Ask(int id, UUID from, UUID helper, String item, int need, long until) {}
    private static final Map<Integer, Ask> ASKS = new HashMap<>();
    /** (needy player + helper + item) -> when they may be asked again */
    private static final Map<String, Long> NEXT = new HashMap<>();
    private static int nextId = 1;
    /** (Tests) asks sent, items moved automatically, items given by hand / into the bag. */
    public static int asked, autoMoved, handed, bagged;

    public static boolean auto(Player p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(AUTO); }

    public static void setAuto(ServerPlayer p, boolean on) {
        var per = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        per.putBoolean(AUTO, on);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, per);
        p.displayClientMessage(Component.literal(on ? "Your party's missions now get what they need from you automatically (into the Mission Bag)"
                : "You'll be asked before your things go to a party member's mission").withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY), false);
    }

    private static Item item(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        Item it = rl == null ? null : ForgeRegistries.ITEMS.getValue(rl);
        return it == null || it == Items.AIR ? null : it;
    }

    /** How many of it they carry (main inventory and off hand - not worn armor). */
    public static int carried(ServerPlayer p, Item it) {
        Inventory inv = p.getInventory();
        int n = 0;
        for (ItemStack s : inv.items) if (s.is(it)) n += s.getCount();
        for (ItemStack s : inv.offhand) if (s.is(it)) n += s.getCount();
        return n;
    }

    /** Takes up to {@code n} of it out of their inventory (main, then off hand); the stacks taken. */
    static List<ItemStack> take(ServerPlayer p, Item it, int n) {
        List<ItemStack> out = new ArrayList<>();
        Inventory inv = p.getInventory();
        List<List<ItemStack>> parts = List.of(inv.items, inv.offhand);
        for (List<ItemStack> part : parts)
            for (int i = 0; i < part.size() && n > 0; i++) {
                ItemStack s = part.get(i);
                if (!s.is(it)) continue;
                int k = Math.min(n, s.getCount());
                out.add(s.split(k));
                n -= k;
            }
        inv.setChanged();
        return out;
    }

    private static String name(Item it, int n) { return n + " " + new ItemStack(it).getHoverName().getString(); }

    /**
     * Moves up to {@code need} of the item from the helper: into the needy player's hands ({@code toHand}) or the party's
     * Mission Bag. Returns how many moved.
     */
    public static int give(ServerPlayer helper, ServerPlayer needy, String itemId, int need, boolean toHand) {
        Item it = item(itemId);
        if (it == null || need <= 0) return 0;
        int moved = 0;
        for (ItemStack s : take(helper, it, need)) {
            int c = s.getCount();
            if (toHand) {
                if (!needy.getInventory().add(s) && !s.isEmpty()) needy.drop(s, false);
            } else {
                ItemStack left = MissionBag.add(needy, s);
                if (!left.isEmpty() && !helper.getInventory().add(left)) helper.drop(left, false);   // (bag full: it stays theirs)
                c -= left.getCount();
            }
            moved += c;
        }
        if (moved > 0) {
            String what = name(it, moved);
            String hn = helper.getGameProfile().getName(), nn = needy.getGameProfile().getName();
            helper.displayClientMessage(Component.literal(toHand ? "Gave " + nn + " " + what : "Put " + what + " in the Mission Bag for " + nn).withStyle(ChatFormatting.GOLD), true);
            needy.displayClientMessage(Component.literal(hn + (toHand ? " gave you " : " put in the Mission Bag: ") + what + " (for your mission)").withStyle(ChatFormatting.GOLD), false);
            needy.level().playSound(null, needy.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.2F);
        }
        return moved;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % CHECK != 11) return;
        if (!MissionBag.on() || !com.xenowarriors.party.Parties.inParty(p)) return;
        long now = p.server.getTickCount();
        ASKS.values().removeIf(a -> a.until < now);                               // (unanswered: gone)
        NEXT.values().removeIf(t -> t < now);
        try { check(p); } catch (Throwable t) { XenoWarriors.LOGGER.warn("Party mission items", t); }
    }

    /** Their missions are short of something a party member carries: auto-give, or ask. */
    static void check(ServerPlayer p) {
        Map<String, Integer> short_ = DmzBotQuests.shortfall(p);
        if (short_.isEmpty()) return;
        long now = p.server.getTickCount();
        for (var en : short_.entrySet()) {
            Item it = item(en.getKey());
            if (it == null) continue;
            int need = en.getValue();
            for (ServerPlayer m : com.xenowarriors.party.Parties.members(p)) {
                if (m == p || need <= 0 || !m.isAlive()) continue;
                int have = carried(m, it);
                if (have <= 0) continue;
                String k = p.getUUID() + "|" + m.getUUID() + "|" + en.getKey();
                if (NEXT.getOrDefault(k, 0L) > now) continue;
                if (auto(m)) {
                    int moved = give(m, p, en.getKey(), need, false);
                    autoMoved += moved;
                    need -= moved;
                    NEXT.put(k, now + 60);                                       // (DragonMineZ recounts each second: no double moves)
                    continue;
                }
                NEXT.put(k, now + ASK_AGAIN);
                ask(p, m, en.getKey(), it, Math.min(need, have));
                need -= Math.min(need, have);                                      // (the next member is asked for the rest)
            }
        }
    }

    private static void ask(ServerPlayer needy, ServerPlayer helper, String itemId, Item it, int n) {
        int id = nextId++;
        ASKS.put(id, new Ask(id, needy.getUUID(), helper.getUUID(), itemId, n, helper.server.getTickCount() + ASK_TICKS));
        asked++;
        String nn = needy.getGameProfile().getName(), what = name(it, n);
        com.xenowarriors.bot.BotRequests.send(helper, new RequestPopupPacket(nn + "'s mission needs " + what,
                "You have it. Accept: it goes in the party's Mission Bag (it counts for their mission). More choices in chat.",
                "/xenomission bag " + id, "/xenomission no " + id, ASK_TICKS, 0xFFFFC040));
        MutableComponent line = Component.literal(nn + "'s mission needs " + what + ": ").withStyle(ChatFormatting.GOLD)
                .append(button("[Give to " + nn + "]", "/xenomission hand " + id, "Hand it to them", ChatFormatting.GREEN)).append(" ")
                .append(button("[Mission Bag]", "/xenomission bag " + id, "Put it in the party's Mission Bag", ChatFormatting.AQUA)).append(" ")
                .append(button("[Always automatically]", "/xenomission auto on", "From now on, what your party's missions need goes into the Mission Bag by itself", ChatFormatting.LIGHT_PURPLE)).append(" ")
                .append(button("[No]", "/xenomission no " + id, "Not now", ChatFormatting.GRAY));
        helper.sendSystemMessage(line);
    }

    private static MutableComponent button(String text, String cmd, String hover, ChatFormatting c) {
        return Component.literal(text).withStyle(Style.EMPTY.withColor(c).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hover))));
    }

    /** The helper answered: hand it over, put it in the bag, or not now. */
    static int answer(ServerPlayer helper, int id, int how) {
        Ask a = ASKS.remove(id);
        RequestPopupPacket.dismiss(helper, "/xenomission bag " + id);
        if (a == null || !a.helper.equals(helper.getUUID())) return 0;
        if (how == 0) return 1;
        ServerPlayer needy = helper.server.getPlayerList().getPlayer(a.from);
        if (needy == null) { helper.displayClientMessage(Component.literal("They've gone offline").withStyle(ChatFormatting.GRAY), true); return 0; }
        int still = DmzBotQuests.shortfall(needy).getOrDefault(a.item, 0);   // (only what they're still short of)
        if (still <= 0) { helper.displayClientMessage(Component.literal("Their mission has what it needs now").withStyle(ChatFormatting.GRAY), true); return 1; }
        int moved = give(helper, needy, a.item, Math.min(still, a.need), how == 1);
        if (how == 1) handed += moved; else bagged += moved;
        return 1;
    }

    /** (Tests) asks this helper now, without waiting for the check. */
    public static int askForTest(ServerPlayer needy, ServerPlayer helper, String itemId, int n) {
        Item it = item(itemId);
        if (it == null) return -1;
        ask(needy, helper, itemId, it, n);
        return nextId - 1;
    }

    public static int answerForTest(ServerPlayer helper, int id, int how) { return answer(helper, id, how); }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("xenomission")
                .then(Commands.literal("hand").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(c -> answer(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "id"), 1))))
                .then(Commands.literal("bag").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(c -> answer(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "id"), 2))))
                .then(Commands.literal("no").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(c -> answer(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "id"), 0))))
                .then(Commands.literal("auto")
                        .then(Commands.literal("on").executes(c -> { setAuto(c.getSource().getPlayerOrException(), true); return 1; }))
                        .then(Commands.literal("off").executes(c -> { setAuto(c.getSource().getPlayerOrException(), false); return 1; }))));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID u = e.getEntity().getUUID();
        ASKS.values().removeIf(a -> a.from.equals(u) || a.helper.equals(u));
    }

    public static void serverReset() { ASKS.clear(); NEXT.clear(); }
}
