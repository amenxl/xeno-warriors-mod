package com.xenowarriors.world;

import com.xenowarriors.XenoWarriors;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Fences, glass panes, iron bars and walls that join up (the user: lots of generated fences and glass weren't
 * connecting). Blocks set while a world generates, or by our builders with no block updates, keep their default
 * look - a lone post, a thin cross of glass. Now:
 * - world generation: each one we place is marked for Minecraft's own post-processing (it's shaped from its
 *   neighbours once the chunk is finished - the way vanilla's villages do it);
 * - story places, races, drives, side arenas: once built, everything in them is shaped;
 * - the Recarnet and the story's dimensions: as each chunk loads (once a session), any of them in it are shaped -
 *   so worlds made before this get fixed too. Never loads a chunk to look at a neighbour.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class Connect {
    private Connect() {}

    /** (Tests) blocks reshaped so far. */
    public static int fixed;

    public static boolean connects(BlockState s) {
        Block b = s.getBlock();
        return b instanceof CrossCollisionBlock || b instanceof WallBlock;           // (fences, panes, iron bars - and walls)
    }

    /** World generation: shape it from its neighbours when its chunk is finished. */
    public static void gen(LevelAccessor l, BlockPos p, BlockState s) {
        if (connects(s)) l.getChunk(p).markPosForPostprocessing(p);
    }

    /** Shape the one at p (if it is one) from its neighbours - only when they're all loaded. True: changed. */
    public static boolean fix(Level l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        if (!connects(s)) return false;
        for (Direction d : Direction.values()) if (!l.isLoaded(p.relative(d))) return false;
        BlockState n = Block.updateFromNeighbourShapes(s, l, p);
        if (n == s) return false;
        l.setBlock(p, n, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        fixed++;
        return true;
    }

    /** Everything in this box (a place just built). */
    public static int region(Level l, BlockPos a, BlockPos b) {
        int n = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int x0 = Math.min(a.getX(), b.getX()), x1 = Math.max(a.getX(), b.getX()), y0 = Math.max(l.getMinBuildHeight(), Math.min(a.getY(), b.getY())),
            y1 = Math.min(l.getMaxBuildHeight() - 1, Math.max(a.getY(), b.getY())), z0 = Math.min(a.getZ(), b.getZ()), z1 = Math.max(a.getZ(), b.getZ());
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (!l.isLoaded(m.set(x, y0, z))) continue;
            for (int y = y0; y <= y1; y++) if (connects(l.getBlockState(m.set(x, y, z))) && fix(l, m.immutable())) n++;
        }
        return n;
    }

    // ------------------------------------------------------------------ chunks as they load

    private static final Map<ResourceKey<Level>, LongOpenHashSet> DONE = new HashMap<>();
    private static final ArrayDeque<Object[]> QUEUE = new ArrayDeque<>();
    private static final int CHUNKS_PER_TICK = 3;

    static boolean ours(ResourceKey<Level> d) {
        return d == com.xenowarriors.recarnet.Recarnet.LEVEL || d == com.xenowarriors.tower.Tower.LEVEL
            || d == com.xenowarriors.story.SideArenas.LEVEL || d == com.xenowarriors.vr.Vr.LEVEL;
    }

    @SubscribeEvent
    public static void onChunk(ChunkEvent.Load e) {
        if (!(e.getLevel() instanceof ServerLevel l) || !ours(l.dimension()) || !(e.getChunk() instanceof LevelChunk)) return;
        long k = e.getChunk().getPos().toLong();
        if (DONE.computeIfAbsent(l.dimension(), x -> new LongOpenHashSet()).add(k) && QUEUE.size() < 20000) QUEUE.add(new Object[]{l, k});
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload e) {
        if (e.getLevel() instanceof ServerLevel l) { DONE.remove(l.dimension()); QUEUE.removeIf(o -> o[0] == l); }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        for (int i = 0; i < CHUNKS_PER_TICK && !QUEUE.isEmpty(); i++) {
            Object[] o = QUEUE.poll();
            ServerLevel l = (ServerLevel) o[0];
            ChunkPos cp = new ChunkPos((long) o[1]);
            if (!l.hasChunk(cp.x, cp.z)) { DONE.getOrDefault(l.dimension(), new LongOpenHashSet()).remove((long) o[1]); continue; }   // (gone: next time it loads)
            chunk(l, l.getChunk(cp.x, cp.z));
        }
    }

    /** Every one in this chunk (only the sections that have any). */
    public static int chunk(ServerLevel l, LevelChunk c) {
        int n = 0;
        LevelChunkSection[] secs = c.getSections();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int bx = c.getPos().getMinBlockX(), bz = c.getPos().getMinBlockZ();
        for (int si = 0; si < secs.length; si++) {
            LevelChunkSection s = secs[si];
            if (s == null || s.hasOnlyAir() || !s.maybeHas(Connect::connects)) continue;
            int by = l.getSectionYFromSectionIndex(si) << 4;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++)
                if (connects(s.getBlockState(x, y, z)) && fix(l, m.set(bx + x, by + y, bz + z).immutable())) n++;
        }
        return n;
    }
}
