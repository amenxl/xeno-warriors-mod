package com.xenowarriors.home;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The phone's Delivery app: order supplies from a catalogue with Money, and a courier drops them in your Home Chest a
 * little later (the nearest one to you - in your own world first). Up to a few orders on the way at once; whatever
 * doesn't fit in the chest stays with the courier, who tries again every half-minute. You need a Home Chest to order.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class Deliveries {
    private Deliveries() {}

    /** One thing on the catalogue: what, how many, its price in Money. */
    public record Offer(Item item, int count, long price) {}

    public static final Offer[] CATALOGUE = {
            new Offer(Items.BREAD, 16, 80), new Offer(Items.COOKED_BEEF, 16, 160), new Offer(Items.GOLDEN_CARROT, 16, 260),
            new Offer(Items.GOLDEN_APPLE, 4, 800), new Offer(Items.TORCH, 64, 60), new Offer(Items.OAK_LOG, 64, 150),
            new Offer(Items.COBBLESTONE, 64, 50), new Offer(Items.STONE_BRICKS, 64, 120), new Offer(Items.GLASS, 64, 200),
            new Offer(Items.WHITE_BED, 1, 100), new Offer(Items.IRON_INGOT, 16, 400), new Offer(Items.GOLD_INGOT, 16, 600),
            new Offer(Items.DIAMOND, 4, 1200), new Offer(Items.COAL, 32, 120), new Offer(Items.ARROW, 64, 120),
            new Offer(Items.ENDER_PEARL, 4, 320), new Offer(Items.EXPERIENCE_BOTTLE, 16, 500), new Offer(Items.SADDLE, 1, 300),
            new Offer(Items.NAME_TAG, 1, 250), new Offer(Items.BOOKSHELF, 8, 240), new Offer(Items.LANTERN, 16, 200),
            new Offer(Items.WHEAT_SEEDS, 32, 40), new Offer(Items.BONE_MEAL, 32, 120), new Offer(Items.LEATHER, 16, 160)};

    /** How long a delivery takes (ticks), and how many can be on the way at once. */
    public static final int TAKES = 900, MAX_PENDING = 5;
    private static final String KEY = "xw_deliveries";

    /** (Tests) delivered so far. */
    public static int delivered;
    /** (Tests) everything on its way arrives now. */
    public static void dueForTest(ServerPlayer p) { ListTag l = pending(p); for (int k = 0; k < l.size(); k++) l.getCompound(k).putLong("at", 0); save(p, l); }
    public static int pendingForTest(ServerPlayer p) { return pending(p).size(); }

    private static CompoundTag root(Player p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG); }
    private static ListTag pending(Player p) { return root(p).getList(KEY, 10); }
    private static void save(Player p, ListTag l) { CompoundTag r = root(p); r.put(KEY, l); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, r); }
    private static long now(ServerPlayer p) { return p.server.overworld().getGameTime(); }

    /** Your Home Chest a courier would take it to: the nearest in your world, else any you have (null: none). */
    public static HomeChestBlockEntity chest(ServerPlayer p) {
        ListTag l = com.xenowarriors.bot.BotHome.chests(p);
        HomeChestBlockEntity best = null; double bd = Double.MAX_VALUE;
        for (int i = 0; i < l.size(); i++) {
            CompoundTag c = l.getCompound(i);
            ServerLevel lv = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(c.getString("d"))));
            if (lv == null) continue;
            BlockPos pos = BlockPos.of(c.getLong("p"));
            if (!lv.isInWorldBounds(pos)) continue;
            lv.getChunk(pos);                                                    // (the courier goes there: its chunk loads)
            if (!(lv.getBlockEntity(pos) instanceof HomeChestBlockEntity be) || !p.getUUID().equals(be.owner())) continue;
            double d = (lv == p.level() ? 0 : 1e12) + pos.distSqr(p.blockPosition());
            if (d < bd) { bd = d; best = be; }
        }
        return best;
    }

    /** You have a Home Chest (one you've placed: whether it's still there is seen when the courier arrives). */
    public static boolean hasChest(ServerPlayer p) { return !com.xenowarriors.bot.BotHome.chests(p).isEmpty(); }

    public static void order(ServerPlayer p, String arg) {
        int i;
        try { i = Integer.parseInt(arg.trim()); } catch (NumberFormatException e) { return; }
        if (i < 0 || i >= CATALOGUE.length) return;
        Offer o = CATALOGUE[i];
        ListTag l = pending(p);
        if (l.size() >= MAX_PENDING) { tell(p, "You've got " + MAX_PENDING + " deliveries on the way already.", ChatFormatting.GRAY); sync(p); return; }
        if (!hasChest(p)) { tell(p, "You need a Home Chest for deliveries.", ChatFormatting.RED); sync(p); return; }
        if (!com.xenowarriors.item.PhoneBattery.use(p, com.xenowarriors.item.PhoneBattery.OPEN)) { tell(p, "Your phone's battery is dead.", ChatFormatting.RED); return; }
        if (!p.isCreative() && !com.xenowarriors.economy.Money.take(p, o.price)) { tell(p, "You need " + com.xenowarriors.economy.Money.fmt(o.price) + " Money for that.", ChatFormatting.RED); sync(p); return; }
        CompoundTag t = new CompoundTag();
        t.putString("item", net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(o.item).toString());
        t.putInt("n", o.count);
        long last = 0;
        for (int k = 0; k < l.size(); k++) last = Math.max(last, l.getCompound(k).getLong("at"));
        t.putLong("at", Math.max(now(p), last) + TAKES);                        // (one after another)
        l.add(t);
        save(p, l);
        tell(p, "Ordered " + o.count + " " + o.item.getDescription().getString() + " - it'll be in your Home Chest in about " + (Math.max(now(p), last) + TAKES - now(p)) / 20 + "s.", ChatFormatting.GREEN);
        sync(p);
    }

    private static void tell(ServerPlayer p, String s, ChatFormatting c) { p.displayClientMessage(Component.literal(s).withStyle(c), true); }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 11 || p instanceof net.minecraftforge.common.util.FakePlayer) return;
        ListTag l = pending(p);
        if (l.isEmpty()) return;
        long now = now(p);
        boolean changed = false;
        for (int k = l.size() - 1; k >= 0; k--) {
            CompoundTag t = l.getCompound(k);
            if (t.getLong("at") > now) continue;
            HomeChestBlockEntity c = chest(p);
            Item it = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation(t.getString("item")));
            if (it == null || it == Items.AIR) { l.remove(k); changed = true; continue; }
            if (c == null) { t.putLong("at", now + 600); changed = true; continue; }   // (no chest right now: the courier comes back later)
            int left = t.getInt("n");
            while (left > 0) {
                ItemStack s = new ItemStack(it, Math.min(left, it.getMaxStackSize()));
                int n = s.getCount();
                ItemStack rest = c.insert(s);
                left -= n - rest.getCount();
                if (!rest.isEmpty()) break;
            }
            if (left > 0) { t.putInt("n", left); t.putLong("at", now + 600); tell(p, "Your Home Chest is full - the courier will try again.", ChatFormatting.GOLD); changed = true; continue; }
            l.remove(k);
            changed = true;
            delivered++;
            p.displayClientMessage(Component.literal("⌂ Delivered to your Home Chest: " + new ItemStack(it).getHoverName().getString()).withStyle(ChatFormatting.GREEN), false);
            p.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.4F);
        }
        if (changed) { save(p, l); sync(p); }
    }

    public static void sync(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        t.putLong("money", com.xenowarriors.economy.Money.get(p));
        ListTag items = new ListTag();
        for (Offer o : CATALOGUE) { CompoundTag x = new CompoundTag(); x.putString("name", o.item.getDescription().getString()); x.putInt("n", o.count); x.putLong("price", o.price); items.add(x); }
        t.put("items", items);
        ListTag l = pending(p);
        t.putInt("pending", l.size());
        t.putInt("maxPending", MAX_PENDING);
        long next = Long.MAX_VALUE;
        for (int k = 0; k < l.size(); k++) next = Math.min(next, l.getCompound(k).getLong("at"));
        t.putInt("next", l.isEmpty() ? 0 : (int) Math.max(0, (next - now(p)) / 20));
        t.putBoolean("chest", hasChest(p));
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.PhoneDataPacket("delivery", t), p);
    }
}
