package com.xenowarriors.bot;

import com.xenowarriors.home.HomeChestBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * The things bots use (a phone, battery packs, a Saiyan Space Pod, Potara earrings, a Dragon Radar, a Flying Nimbus, a
 * vehicle): what a bot has more of than it needs goes in the Home Chest (when it's at one - or with its loot when
 * that's sent home), and a bot without one it'd use takes one from the Home Chest - so they're shared between your bots.
 */
public final class BotSpares {
    private BotSpares() {}

    /** A kind of item a bot has a use for: how many it keeps, and whether one it's missing is worth fetching. */
    record Kind(String name, Predicate<ItemStack> is, int keep, Predicate<PartyBotEntity> wants) {}

    static final Kind[] KINDS = {
            new Kind("phone", s -> s.getItem() instanceof com.xenowarriors.item.PhoneItem, 1, b -> false),
            new Kind("battery pack", s -> s.getItem() instanceof com.xenowarriors.item.BatteryPackItem, 1, b -> false),
            new Kind("Space Pod", OffDuty::isPod, 1, b -> true),
            new Kind("Potara earring", com.xenowarriors.compat.DmzFusion::isEarring, 2, b -> com.xenowarriors.compat.DmzFusion.available()),
            new Kind("Dragon Radar", com.xenowarriors.compat.DmzBotRadar::isRadar, 1, b -> true),
            new Kind("Flying Nimbus", com.xenowarriors.compat.DmzBotNimbus::isNimbus, 1, b -> !b.naturalFlier()),
            new Kind("vehicle", s -> s.getItem() instanceof com.xenowarriors.vehicle.VehicleItem, 1, b -> false)};

    /** (Tests) spares put away, and things taken out. */
    public static int stored, fetched;

    static Kind kindOf(ItemStack s) {
        if (s.isEmpty()) return null;
        for (Kind k : KINDS) if (k.is.test(s)) return k;
        return null;
    }

    static int count(PartyBotEntity b, Kind k) {
        int n = 0;
        for (int i = 0; i < b.inventory.getContainerSize(); i++) { ItemStack s = b.inventory.getItem(i); if (k.is.test(s)) n += s.getCount(); }
        return n;
    }

    /** Has more of something it uses than it needs. */
    static boolean hasSpares(PartyBotEntity b) {
        for (Kind k : KINDS) if (count(b, k) > k.keep) return true;
        return false;
    }

    /** Its spares into the chest (what doesn't fit stays). What it put away, for the message ("" none). */
    static String store(PartyBotEntity b, HomeChestBlockEntity chest) {
        StringBuilder said = new StringBuilder();
        for (Kind k : KINDS) {
            int extra = count(b, k) - k.keep;
            if (extra <= 0) continue;
            int moved = 0;
            for (int i = b.inventory.getContainerSize() - 1; i >= 0 && extra > 0; i--) {       // (the last ones in its bag go first)
                ItemStack s = b.inventory.getItem(i);
                if (!k.is.test(s)) continue;
                int n = Math.min(extra, s.getCount());
                ItemStack out = s.copyWithCount(n);
                ItemStack rest = chest.insert(out);
                int in = n - rest.getCount();
                if (in <= 0) break;                                                               // (the chest is full)
                s.shrink(in);
                if (s.isEmpty()) b.inventory.setItem(i, ItemStack.EMPTY);
                extra -= in; moved += in;
            }
            if (moved > 0) { stored += moved; said.append(said.length() == 0 ? "" : ", ").append(moved).append(' ').append(k.name).append(moved > 1 ? "s" : ""); }
        }
        return said.toString();
    }

    /** One of each thing it uses and hasn't got, from the chest. What it took ("" none). */
    static String fetch(PartyBotEntity b, HomeChestBlockEntity chest) {
        StringBuilder said = new StringBuilder();
        for (Kind k : KINDS) {
            if (!k.wants.test(b)) continue;
            int want = k.keep - count(b, k);
            if (want <= 0 || BotCrafting.freeSlots(b.inventory) == 0) continue;
            int got = 0;
            for (int i = 0; i < chest.getContainerSize() && want > 0; i++) {
                ItemStack s = chest.getItem(i);
                if (!k.is.test(s)) continue;
                int n = Math.min(want, s.getCount());
                ItemStack take = chest.removeItem(i, n);
                ItemStack left = b.inventory.addItem(take);
                if (!left.isEmpty()) { chest.insert(left); n -= left.getCount(); }
                want -= n; got += n;
            }
            if (got > 0) { fetched += got; said.append(said.length() == 0 ? "" : ", ").append(got == 1 ? "a" : String.valueOf(got)).append(' ').append(k.name).append(got > 1 ? "s" : ""); }
        }
        return said.toString();
    }

    /** At (or near) a Home Chest: spares in, what it's missing out. */
    static void atChest(PartyBotEntity b, ServerPlayer o, HomeChestBlockEntity chest) {
        String in = store(b, chest), out = fetch(b, chest);
        if (!in.isEmpty() || !out.isEmpty())
            BotHome.tellPublic(o, b, (in.isEmpty() ? "" : "put its spare " + in + " in the Home Chest") + (in.isEmpty() || out.isEmpty() ? "" : " and ") + (out.isEmpty() ? "" : "took " + out + " from it"));
    }

    /** (Tests) */
    public static void atChestForTest(PartyBotEntity b, ServerPlayer o, HomeChestBlockEntity chest) { atChest(b, o, chest); }
}
