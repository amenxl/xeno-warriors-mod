package com.xenowarriors.shop;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.economy.Money;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.ShopPacket;
import com.xenowarriors.npc.HumanNpcEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Village shopkeepers: one of a village's townsfolk keeps a shop (a gold name over them). Right-click them:
 * <ul>
 *   <li><b>Buy</b> - things for Money: Battery Packs, food, potions, phones, a Karma Altar, a few things you can't craft.</li>
 *   <li><b>Tasks</b> - three jobs a day (bring them some things, or beat some monsters) - each pays with something you
 *   can't craft: Stat Boosts, gems, music discs, Name Tags...</li>
 * </ul>
 * A village with three or more townsfolk and no shopkeeper gets one when you come by.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class Shopkeepers {
    private Shopkeepers() {}

    public static final String TAG = "xw_shopkeeper", KILLS = "xw_shop_kills", ROOT = "xw_shops";
    /** (Tests) */
    public static int made, bought, tasksDone;

    public static boolean is(HumanNpcEntity h) { return h.getPersistentData().getBoolean(TAG); }

    public static void make(HumanNpcEntity h) {
        h.getPersistentData().putBoolean(TAG, true);
        h.setCustomName(Component.literal("Shopkeeper").withStyle(ChatFormatting.GOLD));
        h.setCustomNameVisible(true);
        h.setPersistenceRequired();
        if (h.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) h.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.EMERALD));
        h.setDropChance(EquipmentSlot.MAINHAND, 0F);
        h.restrictTo(h.blockPosition(), 10);
        made++;
    }

    /** A plain townsperson (not a fighter, raider, Sky Hater, possessed, a guide or already a shopkeeper). */
    static boolean townsfolk(HumanNpcEntity h) {
        return h.isAlive() && !h.fighter() && !h.raider() && !h.skyHater() && !h.carriesSoul() && !h.isBaby()
                && !com.xenowarriors.journey.JourneyGuide.is(h) && !is(h) && !AuroraTraders.is(h) && !com.xenowarriors.compat.kk.KhMaterials.is(h) && !h.getTags().contains("xw_story_npc")
                && !com.xenowarriors.npc.Seedlings.is(h);                                   // (a Seedling never takes up a trade: they all ended up in the Seedling King's look)
    }

    /** (Other traders: the Keyblade Merchant) a plain townsperson who could take up a trade. */
    public static boolean townsfolkForTrade(HumanNpcEntity h) { return townsfolk(h); }

    /** Every 10 seconds near a village: no shopkeeper there yet - one of the townsfolk opens a shop. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 200 != 37 || !(p.level() instanceof ServerLevel l)) return;
        if (l.dimension() == com.xenowarriors.tower.Tower.LEVEL) return;                // (not the story's places, the tower)
        List<HumanNpcEntity> folk = l.getEntitiesOfClass(HumanNpcEntity.class, p.getBoundingBox().inflate(48), Shopkeepers::townsfolk);
        if (folk.size() < 3) return;
        HumanNpcEntity first = folk.get(0);
        if (!l.getEntitiesOfClass(HumanNpcEntity.class, first.getBoundingBox().inflate(80), Shopkeepers::is).isEmpty()) return;
        HumanNpcEntity pick = folk.stream().min((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p))).orElse(first);
        make(pick);
    }

    // ------------------------------------------------------------------ the shop

    public static final long KARMA_ALTAR_PRICE = 2_500;

    /** Something for sale: what, and its price in Money. */
    public record Offer(Supplier<ItemStack> item, long price) {}

    public static List<Offer> offers() {
        List<Offer> l = new ArrayList<>();
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.BATTERY_PACK.get()), 120));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.HAMBURGER.get(), 2), 60));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.KARMA_POTION.get()), 150));
        l.add(new Offer(() -> net.minecraft.world.item.alchemy.PotionUtils.setPotion(new ItemStack(Items.POTION), net.minecraft.world.item.alchemy.Potions.HEALING), 120));
        l.add(new Offer(() -> new ItemStack(Items.BREAD, 6), 30));
        l.add(new Offer(() -> new ItemStack(Items.NAME_TAG), 250));
        l.add(new Offer(() -> new ItemStack(Items.SADDLE), 300));
        l.add(new Offer(() -> com.xenowarriors.item.PhoneItem.make(com.xenowarriors.item.ModItems.PHONE.get(), 2, com.xenowarriors.item.PhoneItem.COLORS[2]), 300));
        l.add(new Offer(() -> com.xenowarriors.item.PhoneItem.make(com.xenowarriors.item.ModItems.PHONE.get(), 1, com.xenowarriors.item.PhoneItem.COLORS[4]), 650));
        l.add(new Offer(() -> com.xenowarriors.item.PhoneItem.make(com.xenowarriors.item.ModItems.PHONE.get(), 0, com.xenowarriors.item.PhoneItem.COLORS[0]), 1200));
        // bases in a box (expensive): each builds a whole base round a Home Chest
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.BASE_KIT_CABIN.get()), com.xenowarriors.home.BaseKits.Kind.CABIN.price));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.BASE_KIT_SKY_ISLAND.get()), com.xenowarriors.home.BaseKits.Kind.SKY_ISLAND.price));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.BASE_KIT_VILLAGE.get()), com.xenowarriors.home.BaseKits.Kind.VILLAGE.price));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.BASE_KIT_CASTLE.get()), com.xenowarriors.home.BaseKits.Kind.CASTLE.price));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.BASE_KIT_TREEHOUSE.get()), com.xenowarriors.home.BaseKits.Kind.TREEHOUSE.price));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.BASE_KIT_BUNKER.get()), com.xenowarriors.home.BaseKits.Kind.BUNKER.price));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.BASE_KIT_LAKE_HOUSE.get()), com.xenowarriors.home.BaseKits.Kind.LAKE_HOUSE.price));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.BASE_KIT_DOME_LAB.get()), com.xenowarriors.home.BaseKits.Kind.DOME_LAB.price));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.BASE_KIT_TRAINING_GROUNDS.get()), com.xenowarriors.home.BaseKits.Kind.TRAINING_GROUNDS.price));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.BASE_KIT_MOUNTAIN_DOJO.get()), com.xenowarriors.home.BaseKits.Kind.MOUNTAIN_DOJO.price));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.BASE_KIT_DESERT_OASIS.get()), com.xenowarriors.home.BaseKits.Kind.DESERT_OASIS.price));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.HOME_KEY.get()), com.xenowarriors.home.HomeKeys.PRICE));
        l.add(new Offer(() -> new ItemStack(com.xenowarriors.item.ModItems.KARMA_ALTAR.get()), KARMA_ALTAR_PRICE));   // (or find one at a village's Karma Shrine)
        return l;
    }

    /** A task: bring {@code n} of an item, or beat {@code n} monsters (item null) - and its reward. */
    public record Task(Item item, int n, ItemStack reward) {
        public String what() { return item == null ? "Beat " + n + " monsters" : "Bring " + n + " " + new ItemStack(item).getHoverName().getString(); }
    }

    static final Item[] BRING = {Items.WHEAT, Items.IRON_INGOT, Items.LEATHER, Items.COOKED_BEEF, Items.OAK_LOG, Items.COAL, Items.BONE, Items.STRING,
            Items.GOLD_INGOT, Items.COPPER_INGOT, Items.CARROT, Items.POTATO, Items.WHITE_WOOL, Items.FEATHER, Items.ROTTEN_FLESH};
    static final int[] BRING_N = {32, 8, 10, 12, 32, 24, 16, 12, 6, 16, 24, 24, 12, 16, 24};

    /** Uncraftable rewards: Stat Boosts, gems, a music disc, Name Tags... */
    static ItemStack reward(RandomSource r) {
        int k = r.nextInt(10);
        var stats = com.xenowarriors.statboost.BoostStat.values();
        return switch (k) {
            case 0, 1 -> com.xenowarriors.statboost.StatBoosts.stack(stats[r.nextInt(stats.length)], com.xenowarriors.statboost.BoostTier.TWO);
            case 2 -> com.xenowarriors.statboost.StatBoosts.stack(stats[r.nextInt(stats.length)], com.xenowarriors.statboost.BoostTier.FIVE);
            case 3 -> new ItemStack(com.xenowarriors.item.ModItems.MOONSTONE.get(), 3);
            case 4 -> new ItemStack(com.xenowarriors.item.ModItems.AURORA_GEM.get(), 3);
            case 5 -> new ItemStack(com.xenowarriors.item.ModItems.KARMA_CRYSTAL.get(), 2);
            case 6 -> new ItemStack(Items.NAME_TAG, 2);
            case 7 -> { var discs = new ArrayList<Item>();
                for (var en : com.xenowarriors.item.ModItems.ITEMS.getEntries()) if (en.get() instanceof net.minecraft.world.item.RecordItem && !com.xenowarriors.item.ModItems.discLocked(en.get())) discs.add(en.get());
                yield discs.isEmpty() ? new ItemStack(Items.MUSIC_DISC_CAT) : new ItemStack(discs.get(r.nextInt(discs.size()))); }
            case 8 -> com.xenowarriors.bot.EventItems.random(r);                 // (a Party Popper or a Picnic Basket: an event with your bots, right now)
            default -> new ItemStack(Items.EXPERIENCE_BOTTLE, 8);
        };
    }

    /** Today's three tasks at this shop (new ones every Minecraft day). */
    public static List<Task> tasks(HumanNpcEntity shop) {
        long day = shop.level().getDayTime() / 24000L;
        RandomSource r = RandomSource.create(shop.getUUID().getLeastSignificantBits() ^ day * 31L);
        List<Task> l = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            if (i == 2) { l.add(new Task(null, 10 + 5 * r.nextInt(4), reward(r))); continue; }
            int b = r.nextInt(BRING.length);
            if (i == 1 && BRING[b] == l.get(0).item()) b = (b + 1) % BRING.length;
            l.add(new Task(BRING[b], BRING_N[b], reward(r)));
        }
        return l;
    }

    /** This player's record at this shop today: done tasks, and the monster count when they first saw them. */
    static CompoundTag record(ServerPlayer p, HumanNpcEntity shop) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag all = pers.getCompound(ROOT);
        String key = shop.getStringUUID() + ":" + shop.level().getDayTime() / 24000L;
        if (!all.contains(key)) {
            if (all.size() > 40) all = new CompoundTag();                                     // (old days: forgotten)
            CompoundTag t = new CompoundTag();
            t.putInt("base", pers.getInt(KILLS));
            all.put(key, t);
        }
        pers.put(ROOT, all);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
        return all.getCompound(key);
    }

    static int kills(ServerPlayer p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(KILLS); }

    static int have(ServerPlayer p, Item it) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (s.is(it)) n += s.getCount();
        return n;
    }

    /** Where this task stands for them: {have, need}. */
    static int[] progress(ServerPlayer p, HumanNpcEntity shop, Task t) {
        if (t.item() == null) return new int[]{Math.min(t.n(), kills(p) - record(p, shop).getInt("base")), t.n()};
        return new int[]{Math.min(t.n(), have(p, t.item())), t.n()};
    }

    /** Right-clicked: the shop opens. */
    public static void open(ServerPlayer p, HumanNpcEntity shop) {
        List<ShopPacket.Line> buy = new ArrayList<>();
        for (Offer o : offers()) buy.add(new ShopPacket.Line(o.item().get(), "", o.price(), 0, 0, false));
        List<ShopPacket.Line> jobs = new ArrayList<>();
        List<Task> ts = tasks(shop);
        CompoundTag rec = record(p, shop);
        for (int i = 0; i < ts.size(); i++) {
            Task t = ts.get(i);
            int[] pr = progress(p, shop, t);
            jobs.add(new ShopPacket.Line(t.reward(), t.what(), 0, pr[0], pr[1], rec.getBoolean("done" + i)));
        }
        ModNetwork.sendToPlayer(new ShopPacket(shop.getId(), Money.get(p), buy, jobs), p);
    }

    /** From the shop screen: 0 = buy offer i, 1 = hand in task i. */
    public static void act(ServerPlayer p, int entityId, int action, int i) {
        if (com.xenowarriors.compat.kk.KhMaterials.act(p, entityId, action, i)) return;   // (a Keyblade Merchant's stock)
        if (p.level().getEntity(entityId) instanceof HumanNpcEntity t && AuroraTraders.is(t) && t.distanceToSqr(p) <= 10 * 10) { if (action == 0) AuroraTraders.act(p, t, i); return; }   // (the Aurora Trader's menu)
        if (!(p.level().getEntity(entityId) instanceof HumanNpcEntity shop) || !is(shop) || shop.distanceToSqr(p) > 10 * 10) return;
        if (action == 0) {
            List<Offer> os = offers();
            if (i < 0 || i >= os.size()) return;
            Offer o = os.get(i);
            if (!p.isCreative() && !Money.take(p, o.price())) { p.displayClientMessage(Component.literal("Not enough Money (" + Money.fmt(o.price()) + ").").withStyle(ChatFormatting.RED), true); return; }
            ItemStack it = o.item().get();
            p.displayClientMessage(Component.literal("Bought " + it.getCount() + "x " + it.getHoverName().getString() + " (-" + Money.fmt(o.price()) + " Money)").withStyle(ChatFormatting.GREEN), true);
            if (!p.getInventory().add(it)) p.drop(it, false);
            bought++;
            p.level().playSound(null, shop.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8F, 1.1F);
        } else if (action == 1) {
            List<Task> ts = tasks(shop);
            if (i < 0 || i >= ts.size()) return;
            Task t = ts.get(i);
            CompoundTag rec = record(p, shop);
            if (rec.getBoolean("done" + i)) return;
            int[] pr = progress(p, shop, t);
            if (pr[0] < pr[1]) { p.displayClientMessage(Component.literal("Not done yet: " + pr[0] + "/" + pr[1]).withStyle(ChatFormatting.RED), true); return; }
            if (t.item() != null) {                                                     // (the items go to them)
                int left = t.n();
                for (ItemStack s : p.getInventory().items) if (left > 0 && s.is(t.item())) { int k = Math.min(left, s.getCount()); s.shrink(k); left -= k; }
            }
            rec.putBoolean("done" + i, true);
            ItemStack rw = t.reward().copy();
            if (!p.getInventory().add(rw)) p.drop(rw, false);
            tasksDone++;
            p.level().playSound(null, shop.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.7F, 1.3F);
            p.displayClientMessage(Component.literal("Task done! You got " + t.reward().getCount() + "x " + t.reward().getHoverName().getString()).withStyle(ChatFormatting.GOLD), false);
        }
        open(p, shop);                                                                    // (the screen refreshed)
    }

    /** Monsters beaten (for the "beat monsters" tasks): by you, or one of your bots. */
    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) || e.getEntity().level().isClientSide) return;
        ServerPlayer p = e.getSource().getEntity() instanceof ServerPlayer sp ? sp
                : e.getSource().getEntity() instanceof com.xenowarriors.bot.PartyBotEntity b ? b.owner() : null;
        if (p == null) return;
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        pers.putInt(KILLS, pers.getInt(KILLS) + 1);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
    }

    /** (Tests) forget this player's records at shops. */
    public static void resetForTest(ServerPlayer p) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        pers.remove(ROOT);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
    }
}
