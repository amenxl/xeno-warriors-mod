package com.xenowarriors.item;

import com.xenowarriors.XenoWarriors;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Milk buckets stack (to 16, like empty buckets), and so do Totems of Undying. Drinking one from a stack still gives the empty bucket back (vanilla
 * only hands it over when the last one's gone).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MilkStacks {
    private MilkStacks() {}

    public static final int STACK = 16;

    /** Run once at common setup. */
    public static void setup() {
        ((com.xenowarriors.mixin.ItemStackSizeAccessor) Items.MILK_BUCKET).xenowarriors$setMaxStackSize(STACK);
        ((com.xenowarriors.mixin.ItemStackSizeAccessor) Items.TOTEM_OF_UNDYING).xenowarriors$setMaxStackSize(TOTEMS);   // (a totem saving you uses up one of the stack)
    }

    /** Totems of Undying stack too. */
    public static final int TOTEMS = 16;

    @SubscribeEvent
    public static void onDrunk(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof Player p) || p.level().isClientSide || p.getAbilities().instabuild || !e.getItem().is(Items.MILK_BUCKET)) return;
        if (e.getItem().getCount() <= 1) return;                              // (the last one: vanilla gives the bucket)
        giveBucket(p);
    }

    /** An empty bucket into their bag (dropped if it's full). */
    public static void giveBucket(Player p) {
        ItemStack b = new ItemStack(Items.BUCKET);
        if (!p.getInventory().add(b)) p.drop(b, false);
    }
}
