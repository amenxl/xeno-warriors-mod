package com.xenowarriors.shop;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.economy.Money;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.ShopPacket;
import com.xenowarriors.npc.HumanNpcEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * The Aurora Trader: Aurora City's shops for people out in the Overworld. In a village that has a Shopkeeper, another of
 * the townsfolk comes from Aurora (a light purple name). Right-click them:
 * <ul>
 *   <li><b>Aurora Motors</b> - the vehicle dealer's catalogue (buying works next to them, as at the dealer).</li>
 *   <li><b>Government Supplies</b> - the Supply Terminal's shop, C2 Procedures too (they count as a terminal: the
 *   same rules - wanted, hostile or an unmasked Mikiko are refused).</li>
 *   <li><b>Recarnet Pass</b> - for Money: the way to Recarnet without crafting one (it takes a Sky Crystal, which
 *   is found there) or creative.</li>
 * </ul>
 * Now and then Recruiter 3602 comes by the village too.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class AuroraTraders {
    private AuroraTraders() {}

    public static final String TAG = "xw_aurora_trader";
    public static final long PASS_PRICE = 800;
    /** (Tests) traders made, passes sold, recruiters sent. */
    public static int made, passes, recruiters;

    public static boolean is(HumanNpcEntity h) { return h.getPersistentData().getBoolean(TAG); }

    /** Their own look (tools/xw/npcs/aurora_trader.py): Aurora's travelling merchant - one of two, by who they are. */
    static void dress(HumanNpcEntity h) {
        if (!h.look().startsWith("aurora_trader")) h.setLook((h.getUUID().getLeastSignificantBits() & 1) == 0 ? "aurora_trader" : "aurora_trader_f");
    }

    public static void make(HumanNpcEntity h) {
        h.getPersistentData().putBoolean(TAG, true);
        dress(h);
        h.setCustomName(Component.literal("Aurora Trader").withStyle(ChatFormatting.LIGHT_PURPLE));
        h.setCustomNameVisible(true);
        h.setPersistenceRequired();
        if (h.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) h.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(com.xenowarriors.item.ModItems.RECARNET_PASS.get()));
        h.setDropChance(EquipmentSlot.MAINHAND, 0F);
        h.restrictTo(h.blockPosition(), 10);
        made++;
    }

    /** Every 10 seconds near an Overworld village with a Shopkeeper and no Aurora Trader: one of the townsfolk is one. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 200 != 91 || !(p.level() instanceof ServerLevel l)) return;
        if (l.dimension() != Level.OVERWORLD) return;                                   // (Aurora's own shops are in Aurora)
        List<HumanNpcEntity> shops = l.getEntitiesOfClass(HumanNpcEntity.class, p.getBoundingBox().inflate(48), Shopkeepers::is);
        if (shops.isEmpty()) return;
        HumanNpcEntity shop = shops.get(0);
        List<HumanNpcEntity> traders = l.getEntitiesOfClass(HumanNpcEntity.class, shop.getBoundingBox().inflate(80), AuroraTraders::is);
        if (traders.isEmpty()) { settle(l, shop); return; }
        for (HumanNpcEntity t : traders) dress(t);                                       // (ones from before they had their own look)
        // now and then the Government's recruiter comes by (just the one about)
        if (l.random.nextFloat() < 0.08F && l.getEntitiesOfClass(com.xenowarriors.gov.GovAgentEntity.class, p.getBoundingBox().inflate(96),
                a -> a.getTags().contains(com.xenowarriors.you.YouPaths.RECRUITER)).isEmpty()) {
            if (com.xenowarriors.you.YouPaths.spawnRecruiter(l, traders.get(0).blockPosition()) != null) recruiters++;
        }
    }

    /** A village (its Shopkeeper) with no Aurora Trader: the nearest of its townsfolk becomes one (null: too few folk). */
    public static HumanNpcEntity settle(ServerLevel l, HumanNpcEntity shop) {
        List<HumanNpcEntity> folk = l.getEntitiesOfClass(HumanNpcEntity.class, shop.getBoundingBox().inflate(48), h -> Shopkeepers.townsfolk(h) && !is(h)
                && !com.xenowarriors.npc.PetDealers.is(h));
        if (folk.size() < 2) return null;                                               // (leave the village some ordinary folk)
        HumanNpcEntity t = folk.stream().min((a, b) -> Double.compare(a.distanceToSqr(shop), b.distanceToSqr(shop))).orElse(folk.get(0));
        make(t);
        return t;
    }

    // ------------------------------------------------------------------ their menu (the shop screen's Buy list)

    static List<ShopPacket.Line> lines() {
        List<ShopPacket.Line> l = new ArrayList<>();
        l.add(new ShopPacket.Line(new ItemStack(Items.MINECART).setHoverName(Component.literal("Aurora Motors - see the vehicles")), "", 0, 0, 0, false));
        l.add(new ShopPacket.Line(new ItemStack(com.xenowarriors.gov.GovItems.TERMINAL_ITEM.get()).setHoverName(Component.literal("Government Supplies - open the terminal")), "", 0, 0, 0, false));
        l.add(new ShopPacket.Line(new ItemStack(com.xenowarriors.item.ModItems.RECARNET_PASS.get()), "", PASS_PRICE, 0, 0, false));
        return l;
    }

    public static void open(ServerPlayer p, HumanNpcEntity t) {
        ModNetwork.sendToPlayer(new ShopPacket(t.getId(), Money.get(p), lines(), List.of()), p);
    }

    /** From the shop screen's Buy list: 0 the vehicles, 1 the Government's shop, 2 a Recarnet Pass. */
    public static void act(ServerPlayer p, HumanNpcEntity t, int i) {
        switch (i) {
            case 0 -> com.xenowarriors.vehicle.Dealer.open(p);
            case 1 -> com.xenowarriors.gov.GovShop.openAtTrader(p, t);
            case 2 -> {
                if (!p.isCreative() && !Money.take(p, PASS_PRICE)) { p.displayClientMessage(Component.literal("Not enough Money (" + Money.fmt(PASS_PRICE) + ").").withStyle(ChatFormatting.RED), true); return; }
                ItemStack it = new ItemStack(com.xenowarriors.item.ModItems.RECARNET_PASS.get());
                if (!p.getInventory().add(it)) p.drop(it, false);
                passes++;
                p.level().playSound(null, t.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8F, 1.1F);
                p.displayClientMessage(Component.literal("Bought a Recarnet Pass (-" + Money.fmt(PASS_PRICE) + " Money) - hold right-click with it to travel to Recarnet").withStyle(ChatFormatting.GREEN), false);
                open(p, t);
            }
            default -> {}
        }
    }
}
