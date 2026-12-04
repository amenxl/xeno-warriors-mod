package com.xenowarriors.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Queen Sainea's parasol, her weapon: hits like an iron sword, and held in the off hand (or swung) it's a parasol -
 * holding it while falling lets you float down slowly.
 */
public class SaineaParasolItem extends SwordItem {
    public SaineaParasolItem(Properties p) { super(Tiers.IRON, 3, -2.4F, p.stacksTo(1)); }

    @Override
    public void inventoryTick(ItemStack s, Level level, net.minecraft.world.entity.Entity e, int slot, boolean selected) {
        if (level.isClientSide || !(e instanceof LivingEntity le)) return;
        boolean held = le.getMainHandItem() == s || le.getOffhandItem() == s;
        if (held && !le.onGround() && le.getDeltaMovement().y < -0.25 && !le.isFallFlying())
            le.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10, 0, false, false, false));   // (a parasol: float down)
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("Queen Sainea's weapon").withStyle(ChatFormatting.DARK_RED));
        tip.add(Component.literal("Held while falling: you float down").withStyle(ChatFormatting.GRAY));
    }
}
