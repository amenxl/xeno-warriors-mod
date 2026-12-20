package com.xenowarriors.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
 * Full Moon Crystal: use it (day or night) and it's midnight under a full moon - the world jumps ahead to the next
 * full-moon night. Used up. (Sleeping Dogs drop it now and then; it can be crafted too.)
 */
public class FullMoonCrystalItem extends Item {
    /** (Tests) times used. */
    public static int used;

    public FullMoonCrystalItem(Properties p) { super(p); }

    /** The next midnight under a full moon after this time of day (moon phase 0: every 8th day). */
    public static long nextFullMoon(long dayTime) {
        long day = Math.floorDiv(dayTime, 24000L);
        long d = day + Math.floorMod(-day, 8L);                                  // (the first full-moon day from today)
        long t = d * 24000L + 18000L;
        if (t <= dayTime) t += 8 * 24000L;
        return t;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(st);
        if (!sl.dimensionType().hasSkyLight() || sl.dimensionType().hasFixedTime()) {
            p.displayClientMessage(Component.literal("There's no moon here").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(st);
        }
        long t = nextFullMoon(sl.getDayTime());
        for (ServerLevel l : sl.getServer().getAllLevels()) l.setDayTime(t);    // (as /time set does: every world)
        used++;
        if (!p.getAbilities().instabuild) st.shrink(1);
        sl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 0.7F);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, p.getX(), p.getY() + 1.2, p.getZ(), 30, 0.6, 0.8, 0.6, 0.05);
        for (var pl : sl.getServer().getPlayerList().getPlayers())
            pl.displayClientMessage(Component.literal(p.getName().getString() + " called up the full moon").withStyle(ChatFormatting.AQUA), true);
        return InteractionResultHolder.consume(st);
    }

    @Override
    public void appendHoverText(ItemStack st, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Use: midnight under a full moon, day or night").withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("Used up").withStyle(ChatFormatting.GRAY));
    }
}
