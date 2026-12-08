package com.xenowarriors.skill;

import com.xenowarriors.XenoWarriors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Blocks a skill changes for a while (an ice floor, crystal spikes): nothing breaks them while they last, then every one
 * is put back as it was. What they replaced is kept in the world's save too, so a crash in the middle still gets it all
 * back next time.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TempTerrain {
    private TempTerrain() {}

    private record Patch(ResourceKey<Level> dim, Map<BlockPos, BlockState> was, long until) {}

    private static final List<Patch> PATCHES = new ArrayList<>();
    /** (Tests) blocks changed, patches put back. */
    public static int placed, restored;

    /** One of a patch's blocks (nothing breaks it). */
    public static boolean protects(LevelAccessor level, BlockPos pos) {
        if (PATCHES.isEmpty() || !(level instanceof Level l)) return false;
        for (Patch p : PATCHES) if (p.dim == l.dimension() && p.was.containsKey(pos)) return true;
        return false;
    }

    /** A plain solid ground block with room above (a tile for a floor): not a container, not unbreakable, not someone else's base, not already changed. */
    public static boolean ground(ServerLevel l, BlockPos q, net.minecraft.server.level.ServerPlayer by) {
        BlockState s = l.getBlockState(q);
        if (s.isAir() || s.hasBlockEntity() || !s.getFluidState().isEmpty() || s.getDestroySpeed(l, q) < 0 || !s.isCollisionShapeFullBlock(l, q)) return false;
        if (l.getBlockState(q.above()).isCollisionShapeFullBlock(l, q.above())) return false;
        if (protects(l, q) || com.xenowarriors.skill.ffr.DanceFloor.protects(l, q)) return false;
        var base = com.xenowarriors.home.HomeBases.at(l, q);
        return base == null || by != null && base.owner().equals(by.getUUID());
    }

    /** Changes these blocks for {@code ticks}, then puts them back. */
    public static void place(ServerLevel l, Map<BlockPos, BlockState> to, int ticks) {
        Map<BlockPos, BlockState> was = new LinkedHashMap<>();
        for (var en : to.entrySet()) {
            if (protects(l, en.getKey())) continue;
            was.put(en.getKey().immutable(), l.getBlockState(en.getKey()));
            l.setBlock(en.getKey(), en.getValue(), 2 | 16);
            placed++;
        }
        if (was.isEmpty()) return;
        PATCHES.add(new Patch(l.dimension(), was, l.getGameTime() + ticks));
        save(l.getServer());
    }

    private static void restore(MinecraftServer s, Patch p) {
        ServerLevel l = s.getLevel(p.dim);
        if (l == null) return;
        for (var en : p.was.entrySet()) l.setBlock(en.getKey(), en.getValue(), 2 | 16);
        restored++;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || PATCHES.isEmpty() || e.getServer().getTickCount() % 5 != 0) return;
        MinecraftServer s = e.getServer();
        boolean changed = false;
        for (Patch p : new ArrayList<>(PATCHES)) {
            ServerLevel l = s.getLevel(p.dim);
            if (l == null || l.getGameTime() >= p.until) { PATCHES.remove(p); restore(s, p); changed = true; }
        }
        if (changed) save(s);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent e) { if (protects(e.getLevel(), e.getPos())) e.setCanceled(true); }

    @SubscribeEvent
    public static void onExplode(ExplosionEvent.Detonate e) { if (!PATCHES.isEmpty()) e.getAffectedBlocks().removeIf(q -> protects(e.getLevel(), q)); }

    @SubscribeEvent
    public static void onLivingDestroy(LivingDestroyBlockEvent e) { if (protects(e.getEntity().level(), e.getPos())) e.setCanceled(true); }

    // ---------------------------------------------------------------- kept in the save

    static final class Saved extends SavedData {
        final ListTag patches = new ListTag();
        @Override public CompoundTag save(CompoundTag t) { t.put("patches", patches.copy()); return t; }
        static Saved load(CompoundTag t) { Saved s = new Saved(); s.patches.addAll(t.getList("patches", 10)); return s; }
    }

    private static Saved data(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(Saved::load, Saved::new, "xenowarriors_temp_terrain"); }

    private static void save(MinecraftServer s) {
        if (s == null) return;
        Saved d = data(s);
        d.patches.clear();
        for (Patch p : PATCHES) {
            CompoundTag c = new CompoundTag();
            c.putString("dim", p.dim.location().toString());
            ListTag b = new ListTag();
            for (var en : p.was.entrySet()) { CompoundTag x = new CompoundTag(); x.putLong("p", en.getKey().asLong()); x.put("s", NbtUtils.writeBlockState(en.getValue())); b.add(x); }
            c.put("blocks", b);
            d.patches.add(c);
        }
        d.setDirty();
    }

    @SubscribeEvent
    public static void onStarted(net.minecraftforge.event.server.ServerStartedEvent e) {
        MinecraftServer s = e.getServer();
        Saved d = data(s);
        if (d.patches.isEmpty()) return;
        for (var t : d.patches) {
            CompoundTag c = (CompoundTag) t;
            ResourceLocation dim = ResourceLocation.tryParse(c.getString("dim"));
            ServerLevel l = dim == null ? null : s.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
            if (l == null) continue;
            for (var x : c.getList("blocks", 10)) {
                CompoundTag b = (CompoundTag) x;
                l.setBlock(BlockPos.of(b.getLong("p")), NbtUtils.readBlockState(l.holderLookup(Registries.BLOCK), b.getCompound("s")), 2 | 16);
            }
        }
        d.patches.clear();
        d.setDirty();
    }

    @SubscribeEvent
    public static void onStopping(net.minecraftforge.event.server.ServerStoppingEvent e) {
        for (Patch p : PATCHES) restore(e.getServer(), p);
        PATCHES.clear();
        save(e.getServer());
    }
}
