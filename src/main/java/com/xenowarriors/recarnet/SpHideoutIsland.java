package com.xenowarriors.recarnet;

import com.xenowarriors.XenoWarriors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Sky Patrol's new hideout in the Royal Capital (after Season 2 - Sam bought it): its own little island north of the
 * palace, a quartz bridge over to it, and the hideout on it - the same room as the story's (StoryPlaces2.spHideoutS2,
 * from the user's picture). Built the first time someone comes up near it with Season 2 unlocked, so worlds whose
 * capital is already there get it too.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpHideoutIsland extends SavedData {
    private static final String NAME = "xenowarriors_sp_hideout";
    /** The island's middle (the hideout's floor is at TOP); the palace island is at 0, 0 (its top 252). */
    public static final int X = 0, Z = -104, TOP = 252, R = 24;
    /** How near (blocks, flat) you come before it's built. */
    static final int NEAR = 120;
    boolean built;
    /** (Tests) times built. */
    public static int builds;

    public static SpHideoutIsland get(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(SpHideoutIsland::load, SpHideoutIsland::new, NAME);
    }

    private static SpHideoutIsland load(CompoundTag t) { SpHideoutIsland d = new SpHideoutIsland(); d.built = t.getBoolean("built"); return d; }

    @Override
    public CompoundTag save(CompoundTag t) { t.putBoolean("built", built); return t; }

    public static BlockPos center() { return new BlockPos(X, TOP, Z); }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 40 != 17) return;
        if (!Recarnet.is(p.level()) || p.getY() < RoyalCapitalFeature.FLOOR_Y - 40) return;
        double dx = p.getX() - X, dz = p.getZ() - Z;
        if (dx * dx + dz * dz > NEAR * NEAR) return;
        if (!com.xenowarriors.character.Seasons.unlocked(p.server, 2)) return;
        ensure(p.serverLevel());
    }

    /** Builds it if it isn't yet. True if it was built now. */
    public static boolean ensure(ServerLevel l) {
        SpHideoutIsland d = get(l);
        if (d.built) return false;
        build(l);
        d.built = true;
        d.setDirty();
        builds++;
        return true;
    }

    /** (Tests) build it again. */
    public static void forgetForTest(ServerLevel l) { SpHideoutIsland d = get(l); d.built = false; d.setDirty(); }

    private static void set(ServerLevel l, int x, int y, int z, BlockState s) { l.setBlock(new BlockPos(x, y, z), s, 2); }

    private static int hash(int a, int b, int c) {
        int h = a * 73856093 ^ b * 19349663 ^ c * 83492791;
        h ^= h >>> 13; h *= 0x5bd1e995; h ^= h >>> 15;
        return h & 0x7fffffff;
    }

    static void build(ServerLevel l) {
        // the island: grass round a quartz yard, stone under it, the glowing sky crystal at its bottom
        for (int x = X - R - 2; x <= X + R + 2; x++) for (int z = Z - R - 2; z <= Z + R + 2; z++) {
            double dx = x - X, dz = z - Z, d = Math.sqrt(dx * dx + dz * dz), ang = Math.atan2(dz, dx);
            double e = R * (1 + 0.06 * Math.sin(ang * 3 + 6) + 0.04 * Math.sin(ang * 7 + 13.8));
            if (d > e) continue;
            int depth = 3 + (int) (Math.pow(1 - d / e, 0.7) * R * 0.95) + hash(x, z, 6) % 3;
            for (int k = 0; k <= depth; k++) {
                int y = TOP - k, h = hash(x, y, z);
                BlockState s;
                if (k == 0) s = (Math.abs(dx) <= 16 && dz >= -16 && dz <= 16 ? Blocks.SMOOTH_QUARTZ : Blocks.GRASS_BLOCK).defaultBlockState();
                else if (k < 3) s = Blocks.DIRT.defaultBlockState();
                else s = (h % 5 == 0 ? Blocks.CALCITE : Blocks.STONE).defaultBlockState();
                set(l, x, y, z, s);
            }
            for (int y = TOP + 1; y <= TOP + 16; y++) if (!l.getBlockState(new BlockPos(x, y, z)).isAir()) set(l, x, y, z, Blocks.AIR.defaultBlockState());
            if (d < R * 0.12) {
                int bottom = TOP - depth;
                set(l, x, bottom - 1, z, (d < R * 0.06 ? Blocks.SEA_LANTERN : Blocks.LIGHT_BLUE_STAINED_GLASS).defaultBlockState());
            }
            if (d > e - 5 && d <= e - 1 && hash(x, 7, z) % 9 == 0) set(l, x, TOP + 1, z, (hash(x, 3, z) % 2 == 0 ? Blocks.CORNFLOWER : Blocks.GRASS).defaultBlockState());
        }
        // the hideout itself (its door faces south, toward the palace)
        BlockPos c = center();
        com.xenowarriors.story.StoryScenes.buildSpHideoutS2(l, c);
        // a sign by the door, lanterns either side
        BlockPos sp = c.offset(2, 2, 13);
        l.setBlock(sp, Blocks.DARK_OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH), 2);
        if (l.getBlockEntity(sp) instanceof SignBlockEntity s) {
            SignText t = new SignText().setMessage(1, Component.literal("Sky Patrol")).setMessage(2, Component.literal("~ hideout ~"));
            s.setText(t, true);
            s.setWaxed(true);
        }
        for (int x : new int[]{-3, 3}) {
            set(l, X + x, TOP + 1, Z + 13, Blocks.POLISHED_DIORITE_WALL.defaultBlockState());
            set(l, X + x, TOP + 2, Z + 13, Blocks.LANTERN.defaultBlockState());
        }
        // the quartz bridge over from the palace island
        for (int z = -50; z >= Z + R - 3; z--) {
            for (int x = -1; x <= 1; x++) { set(l, X + x, TOP, z, Blocks.SMOOTH_QUARTZ.defaultBlockState()); set(l, X + x, TOP - 1, z, Blocks.QUARTZ_BRICKS.defaultBlockState()); }
            for (int x : new int[]{-2, 2}) {
                set(l, X + x, TOP, z, Blocks.QUARTZ_BRICKS.defaultBlockState());
                if (z <= -51 && z >= Z + R + 1) set(l, X + x, TOP + 1, z, ((z + 50) % 8 == 0 ? Blocks.QUARTZ_PILLAR : Blocks.POLISHED_DIORITE_WALL).defaultBlockState());
                if (z <= -51 && z >= Z + R + 1 && (z + 50) % 8 == 0) set(l, X + x, TOP + 2, z, Blocks.LANTERN.defaultBlockState());
            }
            for (int x = -1; x <= 1; x++) for (int y = TOP + 1; y <= TOP + 3; y++) set(l, X + x, y, z, Blocks.AIR.defaultBlockState());
        }
        com.xenowarriors.world.Connect.region(l, new BlockPos(X - R - 4, TOP - 2, Z - R - 4), new BlockPos(X + R + 4, TOP + 16, -48));
    }
}
