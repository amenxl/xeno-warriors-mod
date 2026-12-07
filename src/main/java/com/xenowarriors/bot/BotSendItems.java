package com.xenowarriors.bot;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.compat.MissionBag;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;
import java.util.function.Predicate;

/**
 * Your characters chip in. When a phone request (a bot's, a faction's) or a DragonMineZ mission of yours is still short
 * of something, a character that has a decent amount of it sends some into the party's Mission Bag, which counts as
 * yours for both: your bot teammates, and the characters not on the team (their saved things). They keep a reserve
 * of anything that stacks (a quarter of it, at least 4), and only ever send what you're still short of. Checked every
 * 10 seconds. (A bot teammate's things already count for your missions, so for those only the others send.)
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BotSendItems {
    private BotSendItems() {}

    public static final int CHECK = 200;
    /** (Tests) items sent, and the last line about it. */
    public static int sent;
    public static String last = "";

    private record Need(Predicate<ItemStack> match, Item item, int n, String what, boolean mission) {}

    /** How many of {@code have} a character spares: what's short, keeping a reserve of a stackable thing. */
    public static int spare(int have, int need, Item it) {
        if (have <= 0 || need <= 0) return 0;
        int reserve = it.getMaxStackSize() > 1 ? Math.max(4, have / 4) : 0;
        return Math.max(0, Math.min(need, have - reserve));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % CHECK != 37) return;
        try { check(p); } catch (Throwable t) { XenoWarriors.LOGGER.warn("Bots sending items", t); }
    }

    static List<Need> needs(ServerPlayer p) {
        List<Need> out = new ArrayList<>();
        List<Object[]> req = new ArrayList<>(BotItemRequests.shortfalls(p));
        req.addAll(com.xenowarriors.faction.FactionRequests.shortfalls(p));
        for (Object[] r : req) {
            Item i = (Item) r[0];
            var el = (com.xenowarriors.ka.Element) r[1];
            out.add(new Need(s -> BotItemRequests.plain(s, i, el), i, (Integer) r[2], (String) r[3], false));
        }
        if (MissionBag.on())
            for (var e : com.xenowarriors.compat.DmzBotQuests.shortfall(p).entrySet()) {
                Item i = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(net.minecraft.resources.ResourceLocation.tryParse(e.getKey()));
                if (i == null || i == net.minecraft.world.item.Items.AIR) continue;
                out.add(new Need(s -> s.is(i), i, e.getValue(), "your mission", true));
            }
        return out;
    }

    /** Anyone with plenty of what you're short of sends some to the Mission Bag. */
    public static void check(ServerPlayer p) {
        if (com.xenowarriors.journey.Journey.inLobbyOrRun(p)) return;
        for (Need need : needs(p)) {
            int left = need.n;
            if (!need.mission)                                                       // (bot teammates: their things already count for missions)
                for (PartyBotEntity b : PartyBots.bots(p)) {
                    if (left <= 0) break;
                    if (b.journey() || b.downed()) continue;
                    int k = spare(b.inventory.total(need.item) > 0 ? count(b.inventory, need.match) : 0, left, need.item);
                    if (k <= 0) continue;
                    List<ItemStack> got = new ArrayList<>();
                    int l2 = k;
                    for (int i = 0; i < b.inventory.getContainerSize() && l2 > 0; i++) {
                        ItemStack s = b.inventory.getItem(i);
                        if (s.isEmpty() || !need.match.test(s)) continue;
                        int c = Math.min(l2, s.getCount());
                        got.add(s.split(c));
                        l2 -= c;
                    }
                    b.inventory.setChanged();
                    left -= bag(p, got, b.character(), need);
                }
            for (CharacterType t : CharacterType.values()) {                        // the characters not on the team
                if (left <= 0) break;
                if (!OffDuty.resting(p, t)) continue;
                int k = spare(OffDuty.countSaved(p, t, need.match), left, need.item);
                if (k <= 0) continue;
                left -= bag(p, OffDuty.takeSaved(p, t, need.match, k), t, need);
            }
        }
    }

    private static int count(net.minecraft.world.Container c, Predicate<ItemStack> f) {
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) { ItemStack s = c.getItem(i); if (!s.isEmpty() && f.test(s)) n += s.getCount(); }
        return n;
    }

    /** Into the bag (what doesn't fit goes to the player); how many arrived. */
    private static int bag(ServerPlayer p, List<ItemStack> got, CharacterType from, Need need) {
        int n = 0;
        for (ItemStack s : got) {
            if (s.isEmpty()) continue;
            n += s.getCount();
            ItemStack left = MissionBag.add(p, s);
            if (!left.isEmpty() && !p.getInventory().add(left)) p.drop(left, false);
        }
        if (n > 0) {
            sent += n;
            last = from.getDisplayName().getString() + " sent " + n + " " + new ItemStack(need.item).getHoverName().getString() + " to the Mission Bag (for " + need.what + ")";
            p.displayClientMessage(Component.literal(last).withStyle(ChatFormatting.GOLD), false);
        }
        return n;
    }
}
