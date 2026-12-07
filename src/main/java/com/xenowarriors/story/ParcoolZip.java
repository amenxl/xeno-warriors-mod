package com.xenowarriors.story;

import com.xenowarriors.XenoWarriors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The race courses' zip lines with ParCool's own look when ParCool is installed: its iron zip line hooks on the posts
 * and its rope strung between them (through ParCool's own hook block entities - everything by reflection, so the mod
 * works without it). Without ParCool (or if it's changed) the courses keep their chain lines.
 */
public final class ParcoolZip {
    private ParcoolZip() {}

    private static Boolean on;
    private static Block hook;
    private static Class<?> teClass, infoClass, typeClass;
    /** (Tests) ropes strung. */
    public static int strung;

    public static boolean on() {
        if (on != null) return on;
        on = false;
        try {
            if (!net.minecraftforge.fml.ModList.get().isLoaded("parcool")) return false;
            hook = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("parcool", "iron_zipline_hook"));
            if (hook == null || hook == net.minecraft.world.level.block.Blocks.AIR) return false;
            teClass = Class.forName("com.alrex.parcool.common.block.zipline.ZiplineHookTileEntity");
            infoClass = Class.forName("com.alrex.parcool.common.block.zipline.ZiplineInfo");
            typeClass = Class.forName("com.alrex.parcool.common.zipline.ZiplineType");
            on = true;
        } catch (Throwable t) {
            XenoWarriors.LOGGER.warn("XW: ParCool's zip lines not usable - the race courses keep chain lines", t);
        }
        return on;
    }

    /** A hook at {@code pos}, hanging off the block on its {@code support} side. */
    public static void hook(ServerLevel l, BlockPos pos, Direction support) {
        BlockState s = hook.defaultBlockState();
        if (s.hasProperty(DirectionalBlock.FACING)) s = s.setValue(DirectionalBlock.FACING, support.getOpposite());
        l.setBlock(pos, s, 3);
    }

    /** ParCool's rope between two hooks (straight, its own colour). False if it couldn't be done. */
    public static boolean connect(ServerLevel l, BlockPos a, BlockPos b) {
        try {
            Object ta = l.getBlockEntity(a), tb = l.getBlockEntity(b);
            if (!teClass.isInstance(ta) || !teClass.isInstance(tb)) return false;
            Object straight = typeClass.getField("STRAIGHT").get(null);
            int color = 0xFFFFFF;
            try { color = Class.forName("com.alrex.parcool.common.item.zipline.ZiplineRopeItem").getField("DEFAULT_COLOR").getInt(null); } catch (Throwable ignored) {}
            Object info = infoClass.getConstructor(typeClass, int.class).newInstance(straight, color);
            boolean ok = (boolean) teClass.getMethod("connectTo", teClass, infoClass).invoke(ta, tb, info);
            if (ok) strung++;
            return ok;
        } catch (Throwable t) {
            XenoWarriors.LOGGER.warn("XW: couldn't string a ParCool zip line", t);
            return false;
        }
    }

    /** Before a course is cleared: its hooks let go of their ropes first (so clearing them drops no rope items). */
    public static void unhook(ServerLevel l, BlockPos pos) {
        if (!on()) return;
        if (!l.getBlockState(pos).is(hook)) return;
        try {
            Object te = l.getBlockEntity(pos);
            if (teClass.isInstance(te)) teClass.getMethod("removeAllConnection").invoke(te);
        } catch (Throwable ignored) {}
        l.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
    }
}
