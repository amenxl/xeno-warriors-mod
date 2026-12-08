package com.xenowarriors.home;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A base in a box (bought at the shop): use it on the ground and the whole base goes up there - its buildings and its
 * Home Chest (yours: the base is claimed, HomeBases), some with things already in the chest.
 */
public class BaseKitItem extends Item {
    public final BaseKits.Kind kind;

    public BaseKitItem(BaseKits.Kind kind, Properties p) { super(p); this.kind = kind; }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (c.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (!(c.getPlayer() instanceof ServerPlayer p) || !(c.getLevel() instanceof ServerLevel l)) return InteractionResult.PASS;
        BlockPos ground = c.getClickedFace() == Direction.UP ? c.getClickedPos() : c.getClickedPos().below();
        String why = BaseKits.why(l, p, ground, kind);
        if (why != null) { p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true); return InteractionResult.FAIL; }
        if (!BaseKits.build(l, p, ground, kind)) { p.displayClientMessage(Component.literal("The base couldn't go up here").withStyle(ChatFormatting.RED), true); return InteractionResult.FAIL; }
        if (!p.isCreative()) c.getItemInHand().shrink(1);
        p.displayClientMessage(Component.literal(kind.title + " built - your base! Nobody else can build or break within " + HomeBases.R + " blocks.").withStyle(ChatFormatting.GOLD), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal(kind.blurb).withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Use it on open ground: builds the base and its Home Chest (claims " + HomeBases.R + " blocks round it).").withStyle(ChatFormatting.DARK_GRAY));
        if (kind.loot) tip.add(Component.literal("Comes with supplies in the chest.").withStyle(ChatFormatting.GOLD));
    }
}
