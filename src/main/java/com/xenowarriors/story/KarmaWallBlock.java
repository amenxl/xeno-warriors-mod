package com.xenowarriors.story;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * The wall of a split story fight (StoryRun.closeBars): glowing, see-through Karma energy in the storyline's colour
 * (its character's - the Story menu's card colour). Nobody gets through it or breaks it (only someone in Creative can
 * break it); it comes down when a side's cleared.
 */
public class KarmaWallBlock extends Block {
    /** Which storyline's colour (an index into PATHS / COLORS). */
    public static final IntegerProperty TINT = IntegerProperty.create("tint", 0, 15);
    public static final List<String> PATHS = List.of("mikiko", "rhalix", "sr", "gov", "finale", "past", "s2_xeno", "s2_sp", "s2_fall", "s2_royals", "s2_blade", "s2_demons", "s2_finale", "s2_spr", "s2_ffr");
    /** The storylines' colours (as on the Story menu's cards); the last one for anything else (Karma gold). */
    public static final int[] COLORS = {0xE8801A, 0xA02CD2, 0xC03030, 0x6A3AC8, 0x1FE07A, 0x40B060, 0xE8801A, 0x5AA0E0, 0x30C070, 0xD040A0, 0xF0A040, 0x8040C0, 0xA02CD2,
            0x4FA8F0, 0xE04A2A, 0xE8B030};

    public KarmaWallBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(TINT, 15));
    }

    public static int tintFor(String path) { int i = path == null ? -1 : PATHS.indexOf(path); return i < 0 ? 15 : i; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(TINT); }

    // see-through, like glass: no faces between two of them, light passes, no shadow
    @Override public boolean skipRendering(BlockState s, BlockState next, Direction d) { return next.is(this) || super.skipRendering(s, next, d); }
    @Override public VoxelShape getVisualShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
    @Override public float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1.0F; }
    @Override public boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
}
