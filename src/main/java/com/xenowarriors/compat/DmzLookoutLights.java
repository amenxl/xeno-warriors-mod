package com.xenowarriors.compat;

import com.xenowarriors.XenoWarriors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;

/**
 * DragonMineZ's Korin Tower and Kami's Lookout (its "kamilookout" structure): lit up underneath and inside (the user:
 * enemies kept spawning in the shade under it). The first time a player comes near one, every dark floor in it - the
 * ground under the Lookout, the tower's floors - gets an invisible light (Minecraft's light block, full brightness)
 * every few blocks, so nothing hostile spawns there. Done once per structure (kept with the world).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DmzLookoutLights {
    private DmzLookoutLights() {}

    public static final ResourceLocation LOOKOUT = new ResourceLocation("dragonminez", "kamilookout");
    private static final int STEP = 7;
    /** (Tests) lights placed, structures lit. */
    public static int placed, lit;
    private static int missed;

    static final class Done extends SavedData {
        final Set<Long> starts = new HashSet<>();
        static Done load(CompoundTag t) { Done d = new Done(); for (long l : t.getLongArray("starts")) d.starts.add(l); return d; }
        @Override public CompoundTag save(CompoundTag t) { t.put("starts", new LongArrayTag(starts.stream().mapToLong(Long::longValue).toArray())); return t; }
        static Done get(ServerLevel l) { return l.getDataStorage().computeIfAbsent(Done::load, Done::new, "xenowarriors_lookout_lights"); }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 100 != 41 || !(p.level() instanceof ServerLevel l)) return;
        if (l.dimension() != Level.OVERWORLD || !ModList.get().isLoaded("dragonminez")) return;
        var reg = l.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var structure = reg.get(LOOKOUT);
        if (structure == null) return;
        var start = l.structureManager().getStructureAt(p.blockPosition(), structure);
        if (start == null || !start.isValid()) return;
        Done done = Done.get(l);
        long key = start.getChunkPos().toLong();
        if (done.starts.contains(key)) return;
        light(l, start.getBoundingBox());
        if (missed > 0) return;                                  // (part of it not loaded yet: again next time; lit floors are skipped then)
        done.starts.add(key);
        done.setDirty();
        lit++;
    }

    /** Every dark floor in the box: an invisible full-brightness light every few blocks. */
    public static int light(ServerLevel l, BoundingBox box) {
        BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15);
        int n = 0;
        missed = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = box.minX(); x <= box.maxX(); x += STEP) for (int z = box.minZ(); z <= box.maxZ(); z += STEP) {
            if (!l.hasChunkAt(at.set(x, box.minY(), z))) { missed++; continue; }
            for (int y = Math.max(l.getMinBuildHeight() + 1, box.minY() - 8); y <= Math.min(l.getMaxBuildHeight() - 2, box.maxY()); y++) {
                at.set(x, y, z);
                if (!l.getBlockState(at).isAir()) continue;
                BlockPos below = at.below();
                if (!l.getBlockState(below).isFaceSturdy(l, below, net.minecraft.core.Direction.UP)) continue;   // (a floor something could spawn on)
                if (y >= l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z)) continue;   // (open sky above: the daylight's business. The heightmap, not the light - that lags behind new blocks)
                l.setBlock(at, light, 2);
                n++;
                y += 2;                                                                                   // (not the floor right above it)
            }
        }
        placed += n;
        return n;
    }
}
