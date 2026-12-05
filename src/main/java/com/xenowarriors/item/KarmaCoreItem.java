package com.xenowarriors.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

/**
 * The Karma Core: super rare (a few percent in the best treasure chests - ancient cities, end cities, bastions,
 * mansions - and a sliver in dungeons and temples). Use it and your Max Karma goes up by {@link #PER} for good: every
 * character you play, forever. Up to {@link #MAX} of them ({@code +250}); after that they can't be used.
 */
public class KarmaCoreItem extends Item {
    public static final String TAG = "xw_karma_cores";
    public static final int PER = 50, MAX = 5;

    public KarmaCoreItem(Properties p) { super(p.stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()); }

    public static int used(Player p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(TAG); }

    /** The Max Karma it adds (Karma's tick reads this). */
    public static float bonus(Player p) { return Math.min(MAX, used(p)) * PER; }

    /** (Tests) */
    public static void setForTest(Player p, int n) {
        var pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        pers.putInt(TAG, Math.max(0, Math.min(MAX, n)));
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
    }

    @Override public boolean isFoil(ItemStack s) { return true; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        int n = used(p);
        if (n >= MAX) {
            if (!level.isClientSide) p.displayClientMessage(Component.literal("Your Karma can't hold any more - " + MAX + "/" + MAX + " Karma Cores used.").withStyle(ChatFormatting.AQUA), true);
            return InteractionResultHolder.fail(s);
        }
        if (p instanceof ServerPlayer sp) {
            setForTest(sp, n + 1);
            ServerLevel l = sp.serverLevel();
            l.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1, sp.getZ(), 40, .5, .9, .5, .08);
            l.sendParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + 1, sp.getZ(), 60, .6, 1, .6, .5);
            l.playSound(null, sp.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1F, 1.3F);
            sp.sendSystemMessage(Component.literal("The Karma Core sinks into you - Max Karma +" + PER + " for good (" + (n + 1) + "/" + MAX + ", +" + (n + 1) * PER + " in all).")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            if (!sp.getAbilities().instabuild) s.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Super rare. Use it: Max Karma +" + PER + ", forever.").withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("Every character you play. Up to " + MAX + " (+" + MAX * PER + ").").withStyle(ChatFormatting.GRAY));
    }
}
