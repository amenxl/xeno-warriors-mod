package com.xenowarriors.compat.kk;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.economy.Money;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.ShopPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Kingdom Keys' synthesis materials in Xeno Warriors (the user: "unique village NPCs and Skylander NPCs that sell
 * Kingdom Hearts material, including really rare material, for really high prices"; "story missions give Kingdom
 * Hearts material, the higher the difficulty the better"):
 * <ul>
 *   <li>Their tiers: Shards (1), Stones (2), Gems (3), Crystals (4) - Mythril one tier up - then Orichalcum (5) and
 *   Orichalcum+ (6), with a price each ({@link #PRICE}).</li>
 *   <li>The <b>Keyblade Merchant</b>: in a village with a Shopkeeper, another of its townsfolk sells them (gold-blue
 *   name). Its stock changes every day: shards and stones, a gem, a crystal, and a rare slot (now and then Orichalcum,
 *   very rarely Orichalcum+).</li>
 *   <li>The <b>Sky Keyblade Merchant</b>: one of the Skylanders who live on a sky island sells them too - dearer
 *   stock (more gems and crystals, the rare slot more often).</li>
 *   <li>A story mission won gives everyone on it materials: more and better on a harder difficulty.</li>
 * </ul>
 * Only with Kingdom Keys installed.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KhMaterials {
    private KhMaterials() {}

    public static final String TAG = "xw_kh_merchant", SKY = "xw_kh_sky";
    /** Price by tier (Money). */
    public static final long[] PRICE = {0, 600, 2_000, 6_000, 15_000, 60_000, 200_000};
    /** (Tests) merchants made, materials sold, story rewards given. */
    public static int made, sold, rewarded;
    private static List<List<Item>> tiers;

    /** Every material by tier (index 1-6). */
    public static List<List<Item>> tiers() {
        if (tiers != null) return tiers;
        List<List<Item>> t = new ArrayList<>();
        for (int i = 0; i <= 6; i++) t.add(new ArrayList<>());
        for (Item it : ForgeRegistries.ITEMS.getValues()) {
            var id = ForgeRegistries.ITEMS.getKey(it);
            if (id == null || !(id.getNamespace().equals(Kk.MOD) || id.getNamespace().equals(Kk.REMIND))) continue;
            int tier = tierOf(id.getPath());
            if (tier > 0) t.get(tier).add(it);
        }
        for (var l : t) l.sort((a, b) -> String.valueOf(ForgeRegistries.ITEMS.getKey(a)).compareTo(String.valueOf(ForgeRegistries.ITEMS.getKey(b))));
        tiers = t;
        return t;
    }

    /** A material's tier by its name (0: not one). */
    public static int tierOf(String path) {
        if (path.equals("orichalcumplus")) return 6;
        if (path.equals("orichalcum")) return 5;
        int t = path.endsWith("_shard") ? 1 : path.endsWith("_stone") ? 2 : path.endsWith("_gem") ? 3 : path.endsWith("_crystal") ? 4 : 0;
        if (t > 0 && path.startsWith("mythril_")) t = Math.min(5, t + 1);
        return t;
    }

    public static int tierOf(ItemStack s) {
        var id = ForgeRegistries.ITEMS.getKey(s.getItem());
        return id == null || !(id.getNamespace().equals(Kk.MOD) || id.getNamespace().equals(Kk.REMIND)) ? 0 : tierOf(id.getPath());
    }

    /** (Other rewards: Defense mode) a random material of this tier, or the nearest lower one. */
    public static Item pickPublic(int tier, RandomSource r) { return pick(tier, r); }

    /** A random material of this tier (the nearest lower tier that has any); null if none. */
    static Item pick(int tier, RandomSource r) {
        for (int t = tier; t >= 1; t--) {
            List<Item> l = tiers().get(t);
            if (!l.isEmpty()) return l.get(r.nextInt(l.size()));
        }
        return null;
    }

    public static boolean is(Entity e) { return e != null && e.getPersistentData().getBoolean(TAG); }

    // ------------------------------------------------------------------ the merchants

    /** One of that tier that isn't on the list yet (the same shard used to be listed twice). */
    private static Item fresh(int tier, RandomSource r, List<ItemStack> have) {
        for (int k = 0; k < 12; k++) {
            Item it = pick(tier, r);
            if (it == null || have.stream().noneMatch(s -> s.is(it))) return it;
        }
        return null;
    }

    /** Today's stock at this merchant: {tier, item} per line. */
    public static List<ItemStack> stock(Entity m) {
        long day = m.level().getDayTime() / 24000L;
        RandomSource r = RandomSource.create(m.getUUID().getMostSignificantBits() ^ day * 1_000_003L);
        boolean sky = m.getPersistentData().getBoolean(SKY);
        int[] plan = sky ? new int[]{1, 2, 2, 3, 3, 4, 4} : new int[]{1, 1, 1, 2, 2, 3, 4};
        List<ItemStack> l = new ArrayList<>();
        for (int t : plan) { Item it = fresh(t, r, l); if (it != null) l.add(new ItemStack(it)); }
        float roll = r.nextFloat();                                                       // the rare slot
        int rare = roll < (sky ? 0.10F : 0.04F) ? 6 : roll < (sky ? 0.45F : 0.25F) ? 5 : 4;
        Item it = fresh(rare, r, l);
        if (it != null) l.add(new ItemStack(it));
        l.add(KhCrystals.crystal(KhCrystals.KINDS[r.nextInt(KhCrystals.KINDS.length)]));   // (a Spell Crystal: one a day, any element)
        return l;
    }

    public static final long CRYSTAL_PRICE = 6000;
    public static long price(ItemStack s) { return KhCrystals.kindOfItem(s) != null ? CRYSTAL_PRICE : PRICE[Math.max(0, Math.min(PRICE.length - 1, tierOf(s)))]; }

    public static void open(ServerPlayer p, Entity m) {
        List<ShopPacket.Line> buy = new ArrayList<>();
        for (ItemStack s : stock(m)) buy.add(new ShopPacket.Line(s, "", price(s), 0, 0, false));
        ModNetwork.sendToPlayer(new ShopPacket(m.getId(), Money.get(p), buy, List.of()), p);
    }

    /** From the shop screen (shop/Shopkeepers.act): true if this was a merchant's. */
    public static boolean act(ServerPlayer p, int entityId, int action, int i) {
        Entity m = p.level().getEntity(entityId);
        if (!is(m)) return false;
        if (action != 0 || m.distanceToSqr(p) > 10 * 10) return true;
        List<ItemStack> st = stock(m);
        if (i < 0 || i >= st.size()) return true;
        ItemStack s = st.get(i).copy();
        long cost = price(s);
        if (!p.isCreative() && !Money.take(p, cost)) { p.displayClientMessage(Component.literal("Not enough Money (" + Money.fmt(cost) + ").").withStyle(ChatFormatting.RED), true); return true; }
        p.displayClientMessage(Component.literal("Bought " + s.getHoverName().getString() + " (-" + Money.fmt(cost) + " Money)").withStyle(ChatFormatting.GREEN), true);
        if (!p.getInventory().add(s)) p.drop(s, false);
        sold++;
        p.level().playSound(null, m.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.8F, 1.2F);
        open(p, m);
        return true;
    }

    public static void make(Mob m, boolean sky) {
        m.getPersistentData().putBoolean(TAG, true);
        if (sky) m.getPersistentData().putBoolean(SKY, true);
        m.setCustomName(Component.literal(sky ? "Sky Keyblade Merchant" : "Keyblade Merchant").withStyle(ChatFormatting.AQUA));
        m.setCustomNameVisible(true);
        m.setPersistenceRequired();
        Item show = pick(sky ? 4 : 3, m.getRandom());
        if (show != null && m.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(show));
        m.setDropChance(EquipmentSlot.MAINHAND, 0F);
        made++;
    }

    /** Every 10 seconds: a village with a Shopkeeper and no Keyblade Merchant gets one; a sky island's Skylanders, one now and then. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 200 != 133 || !(p.level() instanceof ServerLevel l) || !Kk.loaded()) return;
        if (l.dimension() != Level.OVERWORLD) return;
        var shops = l.getEntitiesOfClass(com.xenowarriors.npc.HumanNpcEntity.class, p.getBoundingBox().inflate(48), com.xenowarriors.shop.Shopkeepers::is);
        if (!shops.isEmpty() && l.getEntitiesOfClass(com.xenowarriors.npc.HumanNpcEntity.class, shops.get(0).getBoundingBox().inflate(80), KhMaterials::is).isEmpty()) {
            var folk = l.getEntitiesOfClass(com.xenowarriors.npc.HumanNpcEntity.class, shops.get(0).getBoundingBox().inflate(48),
                    h -> com.xenowarriors.shop.Shopkeepers.townsfolkForTrade(h) && !com.xenowarriors.npc.PetDealers.is(h));
            if (folk.size() >= 2) make(folk.stream().min((a, b) -> Double.compare(a.distanceToSqr(shops.get(0)), b.distanceToSqr(shops.get(0)))).orElse(folk.get(0)), false);
        }
        var sky = l.getEntitiesOfClass(com.xenowarriors.npc.SkylanderEntity.class, p.getBoundingBox().inflate(64),
                s -> s.isAlive() && s.islandHome() != null && !s.wingless() && !s.guardian() && !is(s));
        if (!sky.isEmpty() && l.random.nextFloat() < 0.2F
                && l.getEntitiesOfClass(com.xenowarriors.npc.SkylanderEntity.class, sky.get(0).getBoundingBox().inflate(128), KhMaterials::is).isEmpty())
            make(sky.get(0), true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract e) {
        if (!is(e.getTarget()) || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getEntity() instanceof ServerPlayer sp && Kk.loaded()) {
            if (e.getTarget() instanceof Mob mob) mob.getLookControl().setLookAt(sp);
            open(sp, e.getTarget());
        }
    }

    // ------------------------------------------------------------------ story rewards

    /** A story mission won on this difficulty (0 Easy .. 4 the hardest): materials for this player. */
    public static void storyReward(ServerPlayer p, int diff) {
        if (!Kk.loaded()) return;
        RandomSource r = p.getRandom();
        int d = Math.max(0, Math.min(4, diff));
        int n = 2 + d;
        List<String> got = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int tier = switch (d) {
                case 0 -> 1;
                case 1 -> r.nextFloat() < 0.6F ? 1 : 2;
                case 2 -> r.nextFloat() < 0.5F ? 2 : 3;
                case 3 -> r.nextFloat() < 0.5F ? 3 : 4;
                default -> r.nextFloat() < 0.03F ? 6 : r.nextFloat() < 0.15F ? 5 : 4;
            };
            Item it = pick(tier, r);
            if (it == null) continue;
            ItemStack s = new ItemStack(it);
            got.add(s.getHoverName().getString());
            if (!p.getInventory().add(s)) p.drop(s, false);
        }
        if (got.isEmpty()) return;
        rewarded++;
        p.sendSystemMessage(Component.literal("Kingdom Hearts materials: " + String.join(", ", got)).withStyle(ChatFormatting.AQUA));
    }
}
