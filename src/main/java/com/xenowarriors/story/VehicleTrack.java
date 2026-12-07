package com.xenowarriors.story;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The story's vehicle segments' tracks (StoryVehicles), built far out past the story places (still inside the story
 * area), one row of them per story slot:
 * <ul>
 *   <li>Drive tracks ("drive_..."): a walled road 15 wide and 640 long running north, barricades with one gap, parked
 *   cars, chicanes and bollards to weave through, a checkpoint line every 80 blocks, the finish arch at the end. The
 *   chasers start 30 blocks behind the start line.</li>
 *   <li>Flight courses ("fly_..."): rings floating 18-26 blocks up every 40 blocks (fly through them for a burst of
 *   speed), a big gold ring at the end - and under it all a wide ground track for whoever can't fly, with speed pads
 *   (light blue) every 30 blocks.</li>
 * </ul>
 * A glass wall across the start holds everyone until GO (StoryVehicles takes it down).
 */
public final class VehicleTrack {
    private VehicleTrack() {}

    /** Every track, in a fixed order (its row out past the story places: new ones go at the END). */
    public static final List<String> TRACKS = List.of("drive_facility", "drive_aurora", "drive_gov", "fly_vr", "fly_capital", "fly_portal");
    public static final int Z_BASE = 80000, Z_GAP = 1200, Y = StoryScenes.Y;
    public static final int DRIVE_LENGTH = 640, DRIVE_HALF = 7, FLY_LENGTH = 480, FLY_HALF = 14;
    /** Where the start wall stands (z offset), and where the chasers start. */
    public static final int GATE_Z = 6, CHASER_Z = -30;
    public static final Block PAD = Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA;

    /** A built track: its start line's middle at floor level, how long, checkpoints (z offsets), the rings' middles (flight). */
    public record Track(String id, BlockPos origin, int length, boolean flight, List<Integer> checkpoints, List<Vec3> rings) {
        public int half() { return flight ? FLY_HALF : DRIVE_HALF; }
        public double finishZ() { return origin.getZ() + length; }
        public boolean finished(net.minecraft.world.entity.Entity e) {
            return e.getZ() >= finishZ() && Math.abs(e.getX() - (origin.getX() + 0.5)) < half() + 6 && e.getY() > origin.getY() - 1;
        }
        /** Off the track: fallen off it, or somewhere else entirely. */
        public boolean off(net.minecraft.world.entity.Entity e) {
            return e.getY() < origin.getY() - 3 || Math.abs(e.getX() - (origin.getX() + 0.5)) > half() + 40
                    || e.getZ() < origin.getZ() - 60 || e.getZ() > finishZ() + 60;
        }
        /** The last checkpoint at or behind this z (offset). */
        public int checkpointAt(double z) {
            int best = 0;
            for (int cp : checkpoints) if (origin.getZ() + cp <= z) best = Math.max(best, cp);
            return best;
        }
        /** Where someone starts (lane k of n), facing north. */
        public Vec3 start(int k, int n) {
            double x = n <= 1 ? 0 : -(half() - 3) + 2.0 * (half() - 3) * k / (n - 1);
            return new Vec3(origin.getX() + 0.5 + x, origin.getY() + 1, origin.getZ() + 2.5);
        }
        /** Back at a checkpoint (z offset), lane k of n. */
        public Vec3 at(int cp, int k, int n) {
            Vec3 s = start(k, n);
            return new Vec3(s.x, s.y, origin.getZ() + cp + 2.5);
        }
    }

    private static final Set<String> BUILT = new HashSet<>();
    private static final Map<String, Track> MADE = new HashMap<>();

    public static boolean flight(String id) { return id != null && id.startsWith("fly_"); }
    public static boolean is(String id) { return id != null && TRACKS.contains(id); }

    /** The start line's middle for this slot's track. */
    public static BlockPos origin(int slot, String id) {
        return new BlockPos(slot * StoryScenes.SPACING + StoryScenes.SPACING / 2, Y, Z_BASE + Math.max(0, TRACKS.indexOf(id)) * Z_GAP);
    }

    /** This slot's track (built the first time - and its start wall put back up every time). */
    public static Track get(ServerLevel l, int slot, String id) {
        String key = slot + "|" + id;
        if (BUILT.add(key)) MADE.put(key, flight(id) ? buildFlight(l, origin(slot, id), id) : buildDrive(l, origin(slot, id), id));
        Track t = MADE.get(key);
        gate(l, t, true);
        return t;
    }

    public static void serverReset() { BUILT.clear(); MADE.clear(); }

    static BlockState b(Block k) { return k.defaultBlockState(); }
    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }
    static void fill(ServerLevel l, BlockPos o, int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) set(l, o.offset(x, y, z), s);
    }

    /** The glass wall across the start: up (held at the line) or down (GO). */
    public static void gate(ServerLevel l, Track t, boolean up) {
        int h = t.flight() ? 34 : 4;
        BlockState s = up ? b(Blocks.LIGHT_BLUE_STAINED_GLASS) : b(Blocks.AIR);
        fill(l, t.origin(), -t.half(), 1, GATE_Z, t.half(), h, GATE_Z, s);
    }

    // ------------------------------------------------------------------ drive

    static Track buildDrive(ServerLevel l, BlockPos o, String id) {
        BlockState road, line, wall, top;
        switch (id) {
            case "drive_facility" -> { road = b(Blocks.GRAY_CONCRETE); line = b(Blocks.YELLOW_CONCRETE); wall = b(Blocks.POLISHED_ANDESITE); top = b(Blocks.IRON_BARS); }
            case "drive_gov" -> { road = b(Blocks.LIGHT_GRAY_CONCRETE); line = b(Blocks.WHITE_CONCRETE); wall = b(Blocks.SMOOTH_STONE); top = b(Blocks.IRON_BARS); }
            default -> { road = b(Blocks.BLACK_CONCRETE); line = b(Blocks.WHITE_CONCRETE); wall = b(Blocks.STONE_BRICKS); top = b(Blocks.STONE_BRICK_WALL); }
        }
        int len = DRIVE_LENGTH, h = DRIVE_HALF;
        // clear, floor, walls
        fill(l, o, -h - 3, 1, -45, h + 3, 9, len + 16, b(Blocks.AIR));
        fill(l, o, -h - 1, -1, -45, h + 1, -1, len + 16, b(Blocks.STONE));
        fill(l, o, -h, 0, -45, h, 0, len + 16, road);
        for (int side : new int[]{-1, 1}) {
            fill(l, o, side * (h + 1), 0, -45, side * (h + 1), 3, len + 16, wall);
            fill(l, o, side * (h + 1), 4, -45, side * (h + 1), 4, len + 16, top);
        }
        fill(l, o, -h, 1, -45, h, 4, -45, wall);                                  // (behind the chasers)
        fill(l, o, -h, 1, len + 16, h, 4, len + 16, wall);
        for (int z = -44; z < len + 16; z++) {
            if (Math.floorMod(z, 6) < 3) set(l, o.offset(0, 0, z), line);          // the centre line
            if (Math.floorMod(z, 16) == 0) for (int side : new int[]{-1, 1}) set(l, o.offset(side * (h + 1), 5, z), b(Blocks.LANTERN));
        }
        // the start line and the checkpoints (every 80)
        List<Integer> cps = new ArrayList<>();
        cps.add(0);
        fill(l, o, -h, 0, 0, h, 0, 0, b(Blocks.WHITE_CONCRETE));
        for (int z = 80; z < len; z += 80) {
            cps.add(z);
            fill(l, o, -h, 0, z, h, 0, z, b(Blocks.GOLD_BLOCK));
        }
        // obstacles every 36 blocks
        RandomSource r = RandomSource.create(id.hashCode() * 31L + o.getX());
        String[] kinds = {"barricade", "parked", "chicane", "bollards", "barricade", "parked", "chicane", "bollards"};
        int k = r.nextInt(kinds.length);
        BlockState block = b(Blocks.RED_CONCRETE), block2 = b(Blocks.WHITE_CONCRETE);
        for (int z = 40; z < len - 30; z += 36) {
            boolean nearCp = false;
            for (int cp : cps) if (Math.abs(cp - z) < 4) nearCp = true;
            if (nearCp) continue;
            switch (kinds[k++ % kinds.length]) {
                case "barricade" -> {                                                // a wall across with one gap 5 wide
                    int gx = -4 + r.nextInt(9);
                    for (int x = -h; x <= h; x++) if (Math.abs(x - gx) > 2) {
                        set(l, o.offset(x, 1, z), (x & 1) == 0 ? block : block2);
                        set(l, o.offset(x, 2, z), (x & 1) == 0 ? block2 : block);
                    }
                }
                case "parked" -> {                                                   // three parked "cars", staggered left / right
                    for (int i = 0; i < 3; i++) {
                        int cx = (i % 2 == 0 ? -1 : 1) * (2 + r.nextInt(3));
                        BlockState c = b(new Block[]{Blocks.BLUE_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.PURPLE_CONCRETE}[r.nextInt(4)]);
                        fill(l, o, cx - 1, 1, z + i * 9, cx + 1, 1, z + i * 9 + 4, c);
                        fill(l, o, cx - 1, 2, z + i * 9 + 1, cx + 1, 2, z + i * 9 + 3, b(Blocks.GLASS));
                    }
                }
                case "chicane" -> {                                                  // half the road walled off, then the other half
                    boolean left = r.nextBoolean();
                    fill(l, o, left ? -h : -1, 1, z, left ? 1 : h, 2, z, block);
                    fill(l, o, left ? -1 : -h, 1, z + 12, left ? h : 1, 2, z + 12, block);
                }
                default -> {                                                         // bollards to weave round
                    for (int row = 0; row < 3; row++) {
                        int[] xs = row % 2 == 0 ? new int[]{-6, 0, 6} : new int[]{-3, 3};
                        for (int x : xs) { set(l, o.offset(x, 1, z + row * 7), b(Blocks.ORANGE_TERRACOTTA)); set(l, o.offset(x, 2, z + row * 7), b(Blocks.WHITE_TERRACOTTA)); }
                    }
                }
            }
        }
        finishArch(l, o, len, h);
        com.xenowarriors.world.Connect.region(l, o.offset(-22, -4, -40), o.offset(22, 34, len + 12));   // fences, panes and walls join up
        return new Track(id, o, len, false, cps, List.of());
    }

    static void finishArch(ServerLevel l, BlockPos o, int len, int h) {
        for (int x = -h; x <= h; x++) for (int dz = 0; dz < 2; dz++)
            set(l, o.offset(x, 0, len + dz), ((x + dz) & 1) == 0 ? b(Blocks.BLACK_CONCRETE) : b(Blocks.WHITE_CONCRETE));
        for (int side : new int[]{-1, 1}) fill(l, o, side * (h + 1), 1, len, side * (h + 1), 8, len, b(Blocks.GOLD_BLOCK));
        fill(l, o, -h - 1, 8, len, h + 1, 8, len, b(Blocks.GOLD_BLOCK));
    }

    // ------------------------------------------------------------------ flight

    static Track buildFlight(ServerLevel l, BlockPos o, String id) {
        BlockState ground, lane, ring, edge;
        switch (id) {
            case "fly_vr" -> { ground = b(Blocks.CYAN_CONCRETE); lane = b(Blocks.WHITE_CONCRETE); ring = b(Blocks.LIGHT_BLUE_CONCRETE); edge = b(Blocks.SEA_LANTERN); }
            case "fly_capital" -> { ground = b(Blocks.SMOOTH_QUARTZ); lane = b(Blocks.QUARTZ_BRICKS); ring = b(Blocks.GOLD_BLOCK); edge = b(Blocks.QUARTZ_PILLAR); }
            default -> { ground = b(Blocks.WHITE_CONCRETE); lane = b(Blocks.LIGHT_GRAY_CONCRETE); ring = b(Blocks.PURPLE_CONCRETE); edge = b(Blocks.WHITE_WOOL); }
        }
        int len = FLY_LENGTH, h = FLY_HALF;
        fill(l, o, -h - 2, 1, -12, h + 2, 4, len + 14, b(Blocks.AIR));
        fill(l, o, -h, 0, -12, h, 0, len + 14, ground);
        fill(l, o, -3, 0, -12, 3, 0, len + 14, lane);
        for (int side : new int[]{-1, 1}) fill(l, o, side * (h + 1), 0, -12, side * (h + 1), 1, len + 14, edge);
        fill(l, o, -h, 1, -12, h, 3, -12, edge);
        for (int z = -10; z < len + 14; z += 16) for (int side : new int[]{-1, 1}) set(l, o.offset(side * (h + 1), 2, z), b(Blocks.LANTERN));
        // speed pads for runners (3x3, every 30)
        for (int z = 20; z < len - 6; z += 30) fill(l, o, -1, 0, z, 1, 0, z + 2, b(PAD));
        // rings up in the sky, every 40 (the checkpoints too)
        List<Integer> cps = new ArrayList<>();
        cps.add(0);
        List<Vec3> rings = new ArrayList<>();
        int i = 0;
        for (int z = 40; z < len - 10; z += 40, i++) {
            int cx = (int) Math.round(Math.sin(i * 1.1) * 8), cy = 18 + (i % 3) * 4;
            ring(l, o.offset(cx, cy, z), 5, ring);
            rings.add(new Vec3(o.getX() + 0.5 + cx, o.getY() + cy + 0.5, o.getZ() + z + 0.5));
            cps.add(z);
            fill(l, o, -h, 0, z, h, 0, z, b(Blocks.GOLD_BLOCK));                    // (its checkpoint line on the ground)
        }
        ring(l, o.offset(0, 20, len), 8, b(Blocks.GOLD_BLOCK));                    // the finish: a big gold ring up top...
        finishArch(l, o, len, h);                                                   // ...and the arch down below
        com.xenowarriors.world.Connect.region(l, o.offset(-22, -4, -40), o.offset(22, 34, len + 12));
        return new Track(id, o, len, true, cps, rings);
    }

    /** A ring standing across the course (in the x-y plane), this radius. */
    static void ring(ServerLevel l, BlockPos c, int rad, BlockState s) {
        for (int x = -rad - 1; x <= rad + 1; x++) for (int y = -rad - 1; y <= rad + 1; y++) {
            double d = Math.sqrt(x * x + y * y);
            if (Math.abs(d - rad) < 0.55) set(l, c.offset(x, y, 0), s);
        }
    }
}
