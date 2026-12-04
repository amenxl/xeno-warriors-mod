package com.xenowarriors.cake;

import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.stats.Stat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One party cake: eaten a bite at a time (right-click), from the side, through every tier. */
public class PartyCakeBlock extends Block {
    public static final IntegerProperty BITES = IntegerProperty.create("bites", 0, 14);

    /** Each tier: x/z from, x/z to, y from, y to (pixels). */
    static final int[][][] TIERS = {
            {{1, 15, 0, 8}},
            {{0, 16, 0, 8}, {3, 13, 8, 14}},
            {{0, 16, 0, 8}, {2, 14, 8, 14}, {4, 12, 14, 20}}};

    public final PartyCakes.Flavor flavor;
    public final PartyCakes.Size size;
    private final VoxelShape[] shapes;

    public PartyCakeBlock(PartyCakes.Flavor flavor, PartyCakes.Size size, Properties p) {
        super(p);
        this.flavor = flavor; this.size = size;
        registerDefaultState(stateDefinition.any().setValue(BITES, 0));
        shapes = new VoxelShape[size.bites];
        for (int b = 0; b < size.bites; b++) shapes[b] = shapeFor(size, b);
    }

    /** Where it's been eaten to (pixels from the west side). */
    public static float cut(PartyCakes.Size s, int bites) {
        int[][] t = TIERS[s.ordinal()];
        float from = t[0][0], to = t[0][1];
        return from + (to - from) * bites / s.bites;
    }

    static VoxelShape shapeFor(PartyCakes.Size s, int bites) {
        VoxelShape v = Shapes.empty();
        float cut = cut(s, bites);
        for (int[] t : TIERS[s.ordinal()]) {
            float x0 = Math.max(t[0], cut);
            if (x0 >= t[1]) continue;
            v = Shapes.or(v, Block.box(x0, t[2], t[0], t[1], t[3], t[1]));
        }
        return v.isEmpty() ? Block.box(7, 0, 7, 9, 1, 9) : v;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BITES); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes[Math.min(shapes.length - 1, state.getValue(BITES))];
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        eat(level, pos, player);
        return InteractionResult.CONSUME;
    }

    /** True for any cake someone could take a bite of (a party cake or a plain one). */
    public static boolean isCake(BlockState s) { return s.getBlock() instanceof PartyCakeBlock || s.getBlock() instanceof CakeBlock; }

    /**
     * A bite of this cake (party cake or plain): food, and for a party cake its buff and stat XP. A player, or a bot.
     * Returns true if a bite was taken.
     */
    public static boolean eat(Level level, BlockPos pos, LivingEntity who) {
        BlockState s = level.getBlockState(pos);
        if (!isCake(s) || level.isClientSide) return false;
        int bites, max;
        if (s.getBlock() instanceof PartyCakeBlock pc) { bites = s.getValue(BITES); max = pc.size.bites; }
        else { bites = s.getValue(CakeBlock.BITES); max = 7; }
        if (who instanceof Player p) p.getFoodData().eat(2, 0.1F);
        else who.heal(2F);
        if (s.getBlock() instanceof PartyCakeBlock pc) {
            PartyCakes.Flavor f = pc.flavor;
            int ticks = Math.round(f.seconds * 20 * pc.size.buff);
            MobEffectInstance cur = who.getEffect(f.effect.get());
            int keep = cur != null && cur.getAmplifier() == f.amp ? cur.getDuration() : 0;
            who.addEffect(new MobEffectInstance(f.effect.get(), Math.min(20 * 60 * 10, keep + ticks), f.amp));   // (bites add up, to 10 minutes)
            for (Stat st : Stat.values()) {
                if (f.stat != null && st != f.stat) continue;
                float xp = f.stat == null ? PartyCakes.XP_PER_BITE / 3F : PartyCakes.XP_PER_BITE;
                if (who instanceof ServerPlayer sp) com.xenowarriors.stats.Stats.addXp(sp, st, xp);
                else if (who instanceof PartyBotEntity b) com.xenowarriors.bot.PartyBots.addXp(b, st, xp);
            }
        }
        bitesTaken++;
        level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8F, 0.9F + level.random.nextFloat() * 0.2F);
        if (level instanceof ServerLevel l)
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.25, 0.2, 0.25, 0.05);
        level.gameEvent(who, GameEvent.EAT, pos);
        if (bites + 1 >= max) { level.removeBlock(pos, false); level.gameEvent(who, GameEvent.BLOCK_DESTROY, pos); }
        else if (s.getBlock() instanceof PartyCakeBlock) level.setBlock(pos, s.setValue(BITES, bites + 1), 3);
        else level.setBlock(pos, s.setValue(CakeBlock.BITES, bites + 1), 3);
        return true;
    }

    /** (Tests) bites taken, by anyone. */
    public static int bitesTaken;

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) { return level.getBlockState(pos.below()).isSolid(); }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) { return false; }
}
