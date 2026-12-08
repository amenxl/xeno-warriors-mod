package com.xenowarriors.home;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** The Home Key (HomeKeys): use it to see your bases, go to one, or name them. */
public class HomeKeyItem extends Item {
    public HomeKeyItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (l.isClientSide) net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> com.xenowarriors.client.HomeKeyScreen.open());
        else if (p instanceof ServerPlayer sp) HomeKeys.sync(sp);
        return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("Use it: see all your bases, go to one, or give them names.").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Every Base Kit comes with one; the shop sells spares.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
