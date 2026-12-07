package com.xenowarriors.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** A Battery Pack: right-click and it charges the phone you carry (the flattest one) to full. Crafted, or bought from a shopkeeper. */
public class BatteryPackItem extends Item {
    public BatteryPackItem(Properties p) { super(p); }

    /** (Tests) phones charged. */
    public static int used;

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack pack = p.getItemInHand(hand);
        ItemStack flat = ItemStack.EMPTY;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.getItem() instanceof PhoneItem && PhoneBattery.level(s) < 100F && (flat.isEmpty() || PhoneBattery.level(s) < PhoneBattery.level(flat))) flat = s;
        }
        if (flat.isEmpty()) {
            if (!level.isClientSide) p.displayClientMessage(Component.literal("No phone to charge (or it's already full).").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(pack);
        }
        if (!level.isClientSide) {
            PhoneBattery.set(flat, 100F);
            if (!p.getAbilities().instabuild) pack.shrink(1);
            used++;
            level.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6F, 1.8F);
            p.displayClientMessage(Component.literal("Phone charged to 100%!").withStyle(ChatFormatting.GREEN), true);
        }
        return InteractionResultHolder.sidedSuccess(pack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Right-click: charges your phone to full").withStyle(ChatFormatting.GRAY));
    }
}
