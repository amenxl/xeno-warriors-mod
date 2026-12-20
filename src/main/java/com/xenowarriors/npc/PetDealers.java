package com.xenowarriors.npc;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * The Pet Dealer: one of a village's townsfolk (a village that has a shopkeeper and a few more people) deals in the
 * mod's own pets - foxes for Mikiko and the Fox Kin (at a level; a rare one already grown strong, for more) and winged
 * companions for Rhalix (bats, parrots, chickens, bees; a rare one in a rare colour). They keep a few about them,
 * replace the ones they sell now and then, and right-clicking them lists the lot with Buy buttons (a pet goes only to
 * someone with room for it in their Pets menu - HumanPets.cantKeep). An aqua "Pet Dealer" name over them; like the
 * Shopkeeper's gold one, a glint over their head now and then so they're easy to pick out.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class PetDealers {
    private PetDealers() {}

    public static final String TAG = "xw_pet_dealer";
    /** How many pets they keep about; how long till a sold one is replaced (ticks). */
    public static final int STOCK = 3, RESTOCK = 20 * 60 * 5;
    /** (Tests) dealers made, pets stocked. */
    public static int made, stocked;

    public static boolean is(HumanNpcEntity h) { return h.getPersistentData().getBoolean(TAG); }

    @SuppressWarnings("unchecked")
    private static final net.minecraft.world.entity.EntityType<? extends Mob>[] WINGED = new net.minecraft.world.entity.EntityType[]{
            net.minecraft.world.entity.EntityType.BAT, net.minecraft.world.entity.EntityType.BAT, net.minecraft.world.entity.EntityType.PARROT,
            net.minecraft.world.entity.EntityType.CHICKEN, net.minecraft.world.entity.EntityType.BEE};

    public static void make(HumanNpcEntity h) {
        h.getPersistentData().putBoolean(TAG, true);
        h.setCustomName(Component.literal("Pet Dealer").withStyle(ChatFormatting.AQUA));
        h.setCustomNameVisible(true);
        h.setPersistenceRequired();
        if (h.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) h.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.LEAD));
        h.setDropChance(EquipmentSlot.MAINHAND, 0F);
        h.restrictTo(h.blockPosition(), 8);
        made++;
    }

    /** Their pets (the ones still for sale, near them). */
    public static List<Mob> stock(HumanNpcEntity h) {
        List<Mob> out = new ArrayList<>();
        if (!(h.level() instanceof ServerLevel)) return out;
        for (Mob m : h.level().getEntitiesOfClass(Mob.class, h.getBoundingBox().inflate(32), m -> m.getPersistentData().hasUUID(HumanPets.OWNER)
                && m.getPersistentData().getUUID(HumanPets.OWNER).equals(h.getUUID()) && HumanPets.forSale(m))) out.add(m);
        return out;
    }

    /** Every second (from HumanPets.tick): pets kept close, the stock topped up now and then. */
    static void tick(HumanNpcEntity h) {
        List<Mob> have = stock(h);
        long now = h.level().getGameTime();
        long next = h.getPersistentData().getLong("xw_pet_dealer_next");
        if (have.size() < STOCK && (have.isEmpty() && next == 0 || now >= next)) {
            boolean fox = have.stream().noneMatch(m -> m instanceof net.minecraft.world.entity.animal.Fox);
            boolean wing = have.stream().noneMatch(com.xenowarriors.wing.WingPets::winged);
            net.minecraft.world.entity.EntityType<? extends Mob> type = fox ? net.minecraft.world.entity.EntityType.FOX      // (a fox and a winged one first, then anything)
                    : wing ? WINGED[h.getRandom().nextInt(WINGED.length)] : HumanPets.pick(h.getRandom(), true);
            if (HumanPets.give(h, type, true, -1) != null) stocked++;
            h.getPersistentData().putLong("xw_pet_dealer_next", have.size() + 1 < STOCK ? now + 40 : now + RESTOCK);
        }
        for (Mob m : have) HumanPets.heel(h, m, 16, 6);
        if (h.tickCount % 60 == 5 && h.level() instanceof ServerLevel s)       // (a glint over their head: easy to spot)
            s.sendParticles(ParticleTypes.HAPPY_VILLAGER, h.getX(), h.getY() + h.getBbHeight() + 0.5, h.getZ(), 3, 0.25, 0.15, 0.25, 0);
    }

    /** Right-click: everything they've got, each with a Buy button. */
    static void talk(HumanNpcEntity h, ServerPlayer pl) {
        h.getLookControl().setLookAt(pl);
        List<Mob> have = stock(h);
        if (have.isEmpty()) {
            pl.sendSystemMessage(Component.literal("\"Sold out for now - come back in a bit, I'll have more.\"").withStyle(ChatFormatting.GRAY));
            return;
        }
        pl.sendSystemMessage(Component.literal("\"Foxes for the Fox Kin, winged ones for the Sky - all good with people. Have a look:\"").withStyle(ChatFormatting.GRAY));
        for (Mob m : have)
            pl.sendSystemMessage(Component.literal("  " + HumanPets.describe(m) + "  ").withStyle(HumanPets.rare(m) ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.WHITE)
                    .append(HumanPets.buyButton(m, h.getId(), pl)));
    }

    /** Near a village with a shopkeeper and a few more townsfolk but no Pet Dealer: one of them starts dealing. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 200 != 91 || !(p.level() instanceof ServerLevel l)) return;
        if (l.dimension() == com.xenowarriors.tower.Tower.LEVEL) return;
        List<HumanNpcEntity> near = l.getEntitiesOfClass(HumanNpcEntity.class, p.getBoundingBox().inflate(48), x -> x.isAlive());
        if (near.stream().noneMatch(com.xenowarriors.shop.Shopkeepers::is)) return;
        List<HumanNpcEntity> folk = new ArrayList<>();
        for (HumanNpcEntity x : near) if (dealerMaterial(x)) folk.add(x);
        if (folk.size() < 3) return;
        if (!l.getEntitiesOfClass(HumanNpcEntity.class, p.getBoundingBox().inflate(96), PetDealers::is).isEmpty()) return;
        HumanNpcEntity pick = folk.stream().min((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p))).orElse(folk.get(0));
        make(pick);
    }

    /** A plain townsperson, without a pet of their own (that one keeps it). */
    static boolean dealerMaterial(HumanNpcEntity h) {
        return h.isAlive() && !h.fighter() && !h.raider() && !h.skyHater() && !h.carriesSoul() && !h.isBaby() && !h.defender()
                && !com.xenowarriors.journey.JourneyGuide.is(h) && !com.xenowarriors.shop.Shopkeepers.is(h) && !com.xenowarriors.shop.AuroraTraders.is(h) && !is(h)
                && !h.getTags().contains("xw_story_npc") && !h.getPersistentData().hasUUID(HumanPets.PET);
    }
}
