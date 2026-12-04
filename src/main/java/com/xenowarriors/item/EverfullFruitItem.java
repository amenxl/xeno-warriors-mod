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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Everfull Fruit: super rare (a few percent in the best treasure chests - ancient cities, end cities, bastions,
 * mansions - and a sliver in dungeons and temples). Eat it and your hunger goes down {@link #KEEP}x as slowly forever:
 * every character you play, for good. One is all it takes - a second can't be eaten.
 */
public class EverfullFruitItem extends Item {
    public static final String TAG = "xw_everfull";
    /** The share of the usual hunger drain left after eating it. */
    public static final float KEEP = 0.25F;

    public EverfullFruitItem(Properties p) { super(p.stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()); }

    public static boolean has(Player p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(TAG); }

    /** (Player.causeFoodExhaustion, PlayerHungerMixin) how much of the hunger cost is left. */
    public static float scale(Player p) { return p != null && has(p) ? KEEP : 1F; }

    /** (Tests) */
    public static void setForTest(Player p, boolean on) {
        var pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        pers.putBoolean(TAG, on);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
    }

    @Override public boolean isFoil(ItemStack s) { return true; }
    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.EAT; }
    @Override public int getUseDuration(ItemStack s) { return 40; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (has(p)) {
            if (!level.isClientSide) p.displayClientMessage(Component.literal("You've already eaten one - your hunger can't go any slower.").withStyle(ChatFormatting.GOLD), true);
            return InteractionResultHolder.fail(s);
        }
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity e) {
        if (!(e instanceof ServerPlayer p) || has(p)) return s;
        setForTest(p, true);
        p.getFoodData().eat(20, 20F);
        ServerLevel l = p.serverLevel();
        l.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 30, .5, .8, .5, .05);
        l.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 20, .4, .7, .4, .05);
        l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1F, 1.4F);
        p.sendSystemMessage(Component.literal("The Everfull Fruit settles in your stomach - from now on your hunger goes down " + Math.round(1 / KEEP) + "x slower, for good.")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        if (!p.getAbilities().instabuild) s.shrink(1);
        return s;
    }

    @Override
    public void appendHoverText(ItemStack s, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Super rare. Eat it once: your hunger goes down " + Math.round(1 / KEEP) + "x slower - forever.").withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Every character you play. One is all you'll ever need.").withStyle(ChatFormatting.GRAY));
    }
}
