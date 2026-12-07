package com.xenowarriors.story;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A straight parkour course (races and timed runs): a lane 9 wide running north from a start line to a finish arch, with
 * an obstacle every 10 blocks - hurdles to hop, gaps to jump, steps to climb, a narrow beam and stepping stones over a
 * pit, a wall to clamber over, pillars to weave round. Falling into a pit puts you back at the last checkpoint. Themed:
 * the farm (hay, fences, crops), rooftops (brick, chimneys, gaps between roofs), the facility (concrete and iron), the
 * sky (white and quartz), the nether (Akuma's), the palace (quartz and gold), the forest (moss and spruce). Newer
 * obstacles: pillars to hop, a zigzag path over a pit, a ladder wall, an ice stretch, a roofed tunnel. 100 to 300 long.
 * Also works out the line a racer runs: down the middle, hopping each obstacle.
 */
public final class ParkourCourse {
    private ParkourCourse() {}

    public static final int LENGTH = 100, HALF = 4;
    /** A zip line: its tower stands at the side of the lane (x = ZIP_X), its line runs ZIP_LEN blocks on at ZIP_Y up. */
    public static final int ZIP_X = 3, ZIP_Y = 10, ZIP_LEN = 30, ZIP_TOP = 8;
    /** How fast a zip line carries you (blocks a tick: about three times a sprint). */
    public static final double ZIP_SPEED = 0.85;
    /** Obstacle kinds, in the order a course cycles through them (shuffled by its seed). */
    static final String[] KINDS = {"hurdle", "gap", "steps", "beam", "stones", "wall", "slalom", "hurdle", "gap",
            "towers", "zigzag", "climb", "ice", "tunnel"};

    /** A built course: where it is, its checkpoints (z offsets), and the racer's line (absolute positions, 4 a block). */
    public record Course(BlockPos origin, int length, List<Integer> checkpoints, List<Vec3> line, List<Integer> zips) {
        public Vec3 start(int lane, int lanes) {
            double x = lanes <= 1 ? 0 : -3 + 6.0 * lane / (lanes - 1);
            return new Vec3(origin.getX() + 0.5 + x, origin.getY() + 1, origin.getZ() + 1.5);
        }
        public double finishZ() { return origin.getZ() + length; }
        public boolean finished(net.minecraft.world.entity.Entity e) {
            return e.getZ() >= finishZ() && Math.abs(e.getX() - (origin.getX() + 0.5)) < HALF + 1.5 && e.getY() > origin.getY() - 1;
        }
        /** Fell into a pit (or off the course). */
        public boolean fell(net.minecraft.world.entity.Entity e) { return e.getY() < origin.getY() - 1.5; }
        /** The last checkpoint behind this entity (where a fall puts it back). */
        public Vec3 checkpoint(net.minecraft.world.entity.Entity e) {
            int best = 0;
            for (int cp : checkpoints) if (origin.getZ() + cp <= e.getZ()) best = Math.max(best, cp);
            return new Vec3(origin.getX() + 0.5, origin.getY() + 1, origin.getZ() + best + 0.5);
        }
        /** How far along (0-1). */
        public double progress(net.minecraft.world.entity.Entity e) { return Math.max(0, Math.min(1, (e.getZ() - origin.getZ()) / length)); }
    }

    static BlockState b(Block k) { return k.defaultBlockState(); }

    /** Builds one (clearing the space first). {@code origin} is the start line's middle, at floor level. */
    public static Course build(ServerLevel l, BlockPos o, String theme, long seed) { return build(l, o, theme, seed, LENGTH); }

    /** The same, this long (100 to 300 blocks: an obstacle every 10). */
    public static Course build(ServerLevel l, BlockPos o, String theme, long seed, int length) {
        int L = Math.max(60, Math.min(300, length));
        RandomSource rnd = RandomSource.create(seed);
        for (int cx = (o.getX() - 12) >> 4; cx <= (o.getX() + 12) >> 4; cx++)
            for (int cz = (o.getZ() - 8) >> 4; cz <= (o.getZ() + L + 12) >> 4; cz++) l.getChunk(cx, cz);
        BlockState floor, floor2, under, rail, low, tall, beam, deco;
        switch (theme) {
            case "rooftops" -> { floor = b(Blocks.BRICKS); floor2 = b(Blocks.GRAY_TERRACOTTA); under = b(Blocks.STONE_BRICKS); rail = b(Blocks.STONE_BRICK_WALL);
                low = b(Blocks.STONE_BRICKS); tall = b(Blocks.BRICKS); beam = b(Blocks.SPRUCE_PLANKS); deco = b(Blocks.LANTERN); }
            case "facility" -> { floor = b(Blocks.LIGHT_GRAY_CONCRETE); floor2 = b(Blocks.GRAY_CONCRETE); under = b(Blocks.IRON_BLOCK); rail = b(Blocks.IRON_BARS);
                low = b(Blocks.SMOOTH_STONE); tall = b(Blocks.POLISHED_ANDESITE); beam = b(Blocks.IRON_BLOCK); deco = b(Blocks.SEA_LANTERN); }
            case "sky" -> { floor = b(Blocks.WHITE_CONCRETE); floor2 = b(Blocks.SNOW_BLOCK); under = b(Blocks.CALCITE); rail = b(Blocks.WHITE_STAINED_GLASS_PANE);
                low = b(Blocks.QUARTZ_BLOCK); tall = b(Blocks.QUARTZ_PILLAR); beam = b(Blocks.LIGHT_BLUE_CONCRETE); deco = b(Blocks.SEA_LANTERN); }
            case "nether" -> { floor = b(Blocks.NETHER_BRICKS); floor2 = b(Blocks.RED_NETHER_BRICKS); under = b(Blocks.BLACKSTONE); rail = b(Blocks.NETHER_BRICK_FENCE);
                low = b(Blocks.CRIMSON_PLANKS); tall = b(Blocks.POLISHED_BLACKSTONE_BRICKS); beam = b(Blocks.CRIMSON_STEM); deco = b(Blocks.SHROOMLIGHT); }
            case "palace" -> { floor = b(Blocks.SMOOTH_QUARTZ); floor2 = b(Blocks.GOLD_BLOCK); under = b(Blocks.QUARTZ_BLOCK); rail = b(Blocks.QUARTZ_SLAB);
                low = b(Blocks.PURPUR_BLOCK); tall = b(Blocks.QUARTZ_PILLAR); beam = b(Blocks.GOLD_BLOCK); deco = b(Blocks.LANTERN); }
            case "vr" -> { floor = b(Blocks.CYAN_CONCRETE); floor2 = b(Blocks.WHITE_CONCRETE); under = b(Blocks.LIGHT_BLUE_CONCRETE); rail = b(Blocks.LIGHT_BLUE_STAINED_GLASS_PANE);
                low = b(Blocks.LIGHT_BLUE_CONCRETE); tall = b(Blocks.WHITE_CONCRETE); beam = b(Blocks.CYAN_CONCRETE); deco = b(Blocks.SEA_LANTERN); }   // (Yuri's VR room)
            case "forest" -> { floor = b(Blocks.MOSS_BLOCK); floor2 = b(Blocks.COARSE_DIRT); under = b(Blocks.ROOTED_DIRT); rail = b(Blocks.SPRUCE_FENCE);
                low = b(Blocks.MOSSY_COBBLESTONE); tall = b(Blocks.SPRUCE_LOG); beam = b(Blocks.SPRUCE_LOG); deco = b(Blocks.TORCH); }
            default -> { floor = b(Blocks.GRASS_BLOCK); floor2 = b(Blocks.DIRT_PATH); under = b(Blocks.DIRT); rail = b(Blocks.OAK_FENCE);
                low = b(Blocks.HAY_BLOCK); tall = b(Blocks.OAK_LOG); beam = b(Blocks.OAK_LOG); deco = b(Blocks.SUNFLOWER); }
        }
        BlockState air = b(Blocks.AIR), barrier = b(Blocks.BARRIER);
        if (ParcoolZip.on()) for (int z = -5; z <= L + 7; z++) for (int y = 1; y <= 10; y++) ParcoolZip.unhook(l, o.offset(ZIP_X, y, z));   // (an earlier course's ParCool hooks: let go of their ropes first)
        // clear and lay the lane
        for (int x = -8; x <= 8; x++) for (int z = -5; z <= L + 7; z++) for (int y = -7; y <= 10; y++) l.setBlock(o.offset(x, y, z), air, 2);
        for (int z = -3; z <= L + 5; z++) for (int x = -HALF; x <= HALF; x++) {
            l.setBlock(o.offset(x, 0, z), Math.abs(x) <= 1 && !theme.equals("facility") && !theme.equals("palace") ? floor2 : (rnd.nextInt(6) == 0 ? floor2 : floor), 2);
            l.setBlock(o.offset(x, -1, z), under, 2);
        }
        // the sides: a low rail, and walls of light so nobody leaves the course
        for (int z = -4; z <= L + 6; z++) for (int s : new int[]{-HALF - 1, HALF + 1}) {
            l.setBlock(o.offset(s, 0, z), under, 2);
            l.setBlock(o.offset(s, 1, z), rail, 3);
            for (int y = 2; y <= 8; y++) l.setBlock(o.offset(s, y, z), barrier, 2);
            if (z % 8 == 0 && !theme.equals("facility")) l.setBlock(o.offset(s + (s > 0 ? 1 : -1), 1, z), deco, 3);
        }
        for (int x = -HALF - 1; x <= HALF + 1; x++) for (int y = 1; y <= 8; y++) { l.setBlock(o.offset(x, y, -4), barrier, 2); l.setBlock(o.offset(x, y, L + 6), barrier, 2); }
        // start line and finish arch
        for (int x = -HALF; x <= HALF; x++) {
            l.setBlock(o.offset(x, 0, 0), b((x & 1) == 0 ? Blocks.WHITE_CONCRETE : Blocks.BLACK_CONCRETE), 2);
            l.setBlock(o.offset(x, 0, L), b((x & 1) == 0 ? Blocks.GOLD_BLOCK : Blocks.BLACK_CONCRETE), 2);
            l.setBlock(o.offset(x, 0, L + 1), b((x & 1) == 1 ? Blocks.GOLD_BLOCK : Blocks.BLACK_CONCRETE), 2);
            l.setBlock(o.offset(x, 6, L), b(Blocks.GOLD_BLOCK), 2);
        }
        for (int y = 1; y <= 5; y++) { l.setBlock(o.offset(-HALF, y, L), b(Blocks.GOLD_BLOCK), 2); l.setBlock(o.offset(HALF, y, L), b(Blocks.GOLD_BLOCK), 2); }
        // the obstacles
        List<String> kinds = new ArrayList<>(List.of(KINDS));
        for (int i = kinds.size() - 1; i > 0; i--) { int j = rnd.nextInt(i + 1); String t = kinds.get(i); kinds.set(i, kinds.get(j)); kinds.set(j, t); }
        List<Integer> cps = new ArrayList<>();
        cps.add(0);
        int k = 0;
        for (int z = 10; z <= L - 12; z += 10) {
            cps.add(z - 2);
            String kind = kinds.get(k++ % kinds.size());
            obstacle(l, o, z, kind, low, tall, beam, air);
        }
        // zip lines: optional shortcuts over three obstacles - climb the ladder tower at the side, ride the line down
        List<Integer> zips = new ArrayList<>();
        for (int zs = 19; zs + ZIP_LEN <= L - 11; zs += 60) { zipLine(l, o, zs, theme, tall); zips.add(zs); }
        Course built = new Course(o, L, cps, line(l, o, L), zips);
        com.xenowarriors.world.Connect.region(l, o.offset(-16, -8, -6), o.offset(16, 16, L + 8));   // fences, panes and walls join up
        return built;
    }

    private static void pit(ServerLevel l, BlockPos o, int z0, int z1, BlockState air) {
        for (int z = z0; z <= z1; z++) for (int x = -HALF; x <= HALF; x++) for (int y = -1; y <= 0; y++) l.setBlock(o.offset(x, y, z), air, 2);
    }

    private static void obstacle(ServerLevel l, BlockPos o, int z, String kind, BlockState low, BlockState tall, BlockState beam, BlockState air) {
        switch (kind) {
            case "hurdle" -> { for (int x = -HALF; x <= HALF; x++) l.setBlock(o.offset(x, 1, z), low, 2); }
            case "gap" -> pit(l, o, z, z + 1, air);                                 // (two wide: a running jump)
            case "steps" -> {                                                       // up one block at a time, along the top, a drop
                for (int x = -HALF; x <= HALF; x++) {
                    l.setBlock(o.offset(x, 1, z), low, 2);
                    for (int y = 1; y <= 2; y++) l.setBlock(o.offset(x, y, z + 1), low, 2);
                    for (int dz = 2; dz <= 4; dz++) for (int y = 1; y <= 3; y++) l.setBlock(o.offset(x, y, z + dz), dz == 2 && y < 3 ? low : tall, 2);
                }
            }
            case "beam" -> { pit(l, o, z, z + 5, air); for (int dz = 0; dz <= 5; dz++) l.setBlock(o.offset(0, 0, z + dz), beam, 2); }
            case "stones" -> {
                pit(l, o, z, z + 6, air);
                int[] xs = {-2, 1, -1, 2};
                for (int i = 0; i < 4; i++) l.setBlock(o.offset(xs[i], 0, z + 1 + i * 2 - (i == 3 ? 1 : 0)), low, 2);
            }
            case "wall" -> {                                                        // a step, then a two-high wall to climb over
                for (int x = -HALF; x <= HALF; x++) { l.setBlock(o.offset(x, 1, z), low, 2); for (int y = 1; y <= 2; y++) l.setBlock(o.offset(x, y, z + 1), tall, 2); }
            }
            case "towers" -> {                                                      // pillar to pillar over a pit, up a step and back down
                pit(l, o, z, z + 6, air);
                int[][] ps = {{0, 0, 1}, {0, 1, 3}, {0, 1, 5}};
                for (int[] q : ps) for (int y = -1; y <= q[1]; y++) l.setBlock(o.offset(q[0], y, z + q[2]), y == q[1] ? low : tall, 2);
            }
            case "zigzag" -> {                                                      // a one-wide path over a pit, left, across, right, across, left
                pit(l, o, z, z + 8, air);
                for (int dz = 0; dz <= 2; dz++) l.setBlock(o.offset(-2, 0, z + dz), beam, 2);
                for (int x = -2; x <= 2; x++) l.setBlock(o.offset(x, 0, z + 3), beam, 2);
                for (int dz = 4; dz <= 5; dz++) l.setBlock(o.offset(2, 0, z + dz), beam, 2);
                for (int x = -2; x <= 2; x++) l.setBlock(o.offset(x, 0, z + 6), beam, 2);
                for (int dz = 7; dz <= 8; dz++) l.setBlock(o.offset(-2, 0, z + dz), beam, 2);
            }
            case "climb" -> {                                                       // a tall wall with ladders up, a ledge along the top, then down
                BlockState ladder = b(Blocks.LADDER).setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.NORTH);
                for (int x = -HALF; x <= HALF; x++) for (int dz = 1; dz <= 3; dz++) for (int y = 1; y <= 4; y++) l.setBlock(o.offset(x, y, z + dz), tall, 2);
                for (int x = -1; x <= 1; x++) for (int y = 1; y <= 4; y++) l.setBlock(o.offset(x, y, z), ladder, 2);
                for (int x = -HALF; x <= HALF; x += HALF) l.setBlock(o.offset(x, 1, z + 4), low, 2);   // (a step or two down the far side)
            }
            case "ice" -> {                                                         // a slippery stretch with a hurdle in it and a gap at the end
                for (int dz = 0; dz <= 5; dz++) for (int x = -HALF; x <= HALF; x++) l.setBlock(o.offset(x, 0, z + dz), b(Blocks.PACKED_ICE), 2);
                for (int x = -HALF; x <= HALF; x++) l.setBlock(o.offset(x, 1, z + 3), low, 2);
                pit(l, o, z + 6, z + 7, air);
            }
            case "tunnel" -> {                                                      // under a roof, with hurdles inside
                for (int dz = 0; dz <= 6; dz++) for (int x = -HALF; x <= HALF; x++) l.setBlock(o.offset(x, 4, z + dz), tall, 2);
                for (int x = -HALF; x <= HALF; x++) { l.setBlock(o.offset(x, 1, z + 2), low, 2); l.setBlock(o.offset(x, 1, z + 5), low, 2); }
            }
            case "slalom" -> {
                for (int i = 0; i < 3; i++) {
                    int zz = z + i * 3, from = (i & 1) == 0 ? -HALF : 1, to = (i & 1) == 0 ? -1 : HALF;
                    for (int x = from; x <= to; x++) for (int y = 1; y <= 3; y++) l.setBlock(o.offset(x, y, zz), tall, 2);
                }
            }
            default -> {}
        }
    }

    /** The racer's line: down the middle (round the slalom pillars), on top of whatever's there, hopping the gaps. */
    private static List<Vec3> line(ServerLevel l, BlockPos o, int L) {
        int n = L + 3;
        double[] top = new double[n];
        double[] xs = new double[n];
        for (int z = 0; z < n; z++) {
            double x = 0;
            // the slalom's pillars stand on one side or the other: go round
            boolean leftBlocked = solid(l, o.offset(-2, 1, z)), rightBlocked = solid(l, o.offset(2, 1, z));
            if (leftBlocked && !rightBlocked && solid(l, o.offset(-1, 3, z))) x = 2.5;
            else if (rightBlocked && !leftBlocked && solid(l, o.offset(1, 3, z))) x = -2.5;
            xs[z] = x;
            int xi = (int) Math.round(x);
            double t = Double.NaN;
            for (int y = 6; y >= -1; y--) { double sf = surface(l, o.offset(xi, y, z)); if (!Double.isNaN(sf)) { t = y + sf; break; } }
            top[z] = t;                                                             // (the height of what's underfoot: a dirt path's a little lower than grass)
        }
        // across a pit: a jump from one edge to the other
        for (int z = 0; z < n; z++) if (Double.isNaN(top[z])) {
            int a = z - 1, b2 = z;
            while (b2 < n && Double.isNaN(top[b2])) b2++;
            double ya = a >= 0 ? top[a] : 1, yb = b2 < n ? top[b2] : 1;
            for (int zz = z; zz < b2; zz++) {
                double f = (zz - a) / (double) (b2 - a);
                top[zz] = ya + (yb - ya) * f + Math.sin(Math.PI * f) * 1.2;
            }
            z = b2;
        }
        List<Vec3> out = new ArrayList<>();
        for (int i = 0; i <= (n - 1) * 4; i++) {
            double z = i / 4.0;
            int zi = (int) Math.floor(z);
            // look a little ahead so it hops up a step before reaching it
            double h = top[Math.min(n - 1, zi)];
            if (zi + 1 < n) h = Math.max(h, top[zi + 1] - (1 - (z - zi)) * 0.9);
            double x = xs[Math.min(n - 1, zi)];
            out.add(new Vec3(o.getX() + 0.5 + x, o.getY() + h, o.getZ() + z + 0.5));
        }
        // smooth the sideways weaving
        for (int pass = 0; pass < 4; pass++) for (int i = 1; i + 1 < out.size(); i++) {
            Vec3 a = out.get(i - 1), m = out.get(i), c = out.get(i + 1);
            out.set(i, new Vec3((a.x + m.x * 2 + c.x) / 4, m.y, m.z));
        }
        return out;
    }

    /**
     * How high the top of this block's collision is (0-1, a dirt path 0.94, a slab 0.5), or NaN if you can't stand on it.
     * (The racer's line used to count only full blocks: on the farm course's dirt path down the middle it ran a block
     * down, inside the floor.)
     */
    private static double surface(ServerLevel l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        if (s.isAir() || s.is(Blocks.BARRIER) || s.is(Blocks.LADDER)) return Double.NaN;
        var shape = s.getCollisionShape(l, p);
        if (shape.isEmpty()) return Double.NaN;
        return shape.max(net.minecraft.core.Direction.Axis.Y);
    }

    // ------------------------------------------------------------------ zip lines

    /** A ladder tower at the lane's side and the line from its top, high over the next three obstacles, down to the lane. */
    private static void zipLine(ServerLevel l, BlockPos o, int zs, String theme, BlockState tall) {
        BlockState ladder = b(Blocks.LADDER).setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.WEST);
        for (int y = 1; y <= ZIP_TOP - 1; y++) { l.setBlock(o.offset(ZIP_X + 1, y, zs), tall, 2); l.setBlock(o.offset(ZIP_X, y, zs), ladder, 2); }
        l.setBlock(o.offset(ZIP_X + 1, ZIP_TOP, zs), b(Blocks.GOLD_BLOCK), 2);                 // (the top: where you grab on)
        l.setBlock(o.offset(ZIP_X + 1, ZIP_TOP + 1, zs), b(Blocks.LANTERN), 2);
        for (int y = 1; y <= 4; y++) l.setBlock(o.offset(ZIP_X + 1, y, zs + ZIP_LEN + 2), tall, 2);   // (the post at the bottom end)
        if (ParcoolZip.on()) {                                                     // ParCool installed: its hooks, and its rope between them
            int top = ZIP_Y, mid = zs + ZIP_LEN - (int) DESCENT, end = zs + ZIP_LEN + 2;
            l.setBlock(o.offset(ZIP_X + 1, top, zs), tall, 2);                     // (the tower reaches up to hold the first hook)
            for (int y = 1; y <= top; y++) l.setBlock(o.offset(ZIP_X + 1, y, mid), tall, 2);   // (a post where the line starts down)
            BlockPos a = o.offset(ZIP_X, top, zs), m = o.offset(ZIP_X, top, mid), e = o.offset(ZIP_X, 4, end);
            ParcoolZip.hook(l, a, net.minecraft.core.Direction.EAST);
            ParcoolZip.hook(l, m, net.minecraft.core.Direction.EAST);
            ParcoolZip.hook(l, e, net.minecraft.core.Direction.EAST);
            if (ParcoolZip.connect(l, a, m) && ParcoolZip.connect(l, m, e)) return;
        }
        BlockState chain = b(Blocks.CHAIN).setValue(net.minecraft.world.level.block.ChainBlock.AXIS, net.minecraft.core.Direction.Axis.Z);
        for (int dz = 1; dz <= ZIP_LEN + 1; dz++) {
            int y = (int) Math.floor(zipY(dz) + 0.75);                         // (a little above the ride line: never low enough to catch a rider's head)
            l.setBlock(o.offset(ZIP_X, y, zs + dz), chain, 2);
        }
        l.setBlock(o.offset(ZIP_X, 4, zs + ZIP_LEN + 2), b(Blocks.CHAIN), 2);
    }

    /**
     * The line's height (above the floor) this far along it: level across the top, then down to the lane at the end.
     * (It used to drop 6 blocks in the last 3 - steep enough that the rider's head caught on the chain below the line,
     * the ride fell behind and snapped them on ahead, low enough to land inside the floor: the user got stuck in it.
     * Now riders hang lower under it (HANG), its chain sits just above the ride line, and it stops at 4 up. It still comes
     * down over its last 3 blocks only, so riders clear a tunnel's roof under it.)
     */
    static double zipY(double dz) {
        double flat = ZIP_LEN - DESCENT;
        if (dz <= flat) return ZIP_Y;
        return Math.max(4, ZIP_Y - (dz - flat) / DESCENT * (ZIP_Y - 4));
    }
    /** How long the line takes to come down at its end (blocks), and how far under it a rider's feet hang. */
    static final double DESCENT = 3, HANG = 3.4;

    private static final class Ride { Course c; int zs; double at; }
    private static final java.util.Map<java.util.UUID, Ride> RIDING = new java.util.HashMap<>();
    /** (Tests) rides taken. */
    public static int zipRides;

    /** Riding a zip line now. */
    public static boolean zipping(net.minecraft.world.entity.player.Player p) { return RIDING.containsKey(p.getUUID()); }

    /** Each tick for a player on a course: grabs a zip line at the top of its tower, carries them along it, lets go at the end. */
    public static void zipTick(net.minecraft.server.level.ServerPlayer p, Course c) {
        Ride r = RIDING.get(p.getUUID());
        if (r == null) {
            if (c.zips().isEmpty() || p.isPassenger()) return;
            for (int zs : c.zips()) {
                double gx = c.origin().getX() + ZIP_X + 0.5, gz = c.origin().getZ() + zs + 0.5, gy = c.origin().getY() + ZIP_TOP - 1;
                double dx = p.getX() - gx, dz = p.getZ() - gz;
                if (dx * dx + dz * dz < 1.6 && p.getY() >= gy - 0.2 && p.getY() < gy + 3) {
                    r = new Ride(); r.c = c; r.zs = zs; r.at = 0;
                    RIDING.put(p.getUUID(), r);
                    zipRides++;
                    p.setNoGravity(true);
                    com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_RAISE, 60);
                    p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.CHAIN_PLACE, net.minecraft.sounds.SoundSource.PLAYERS, 1F, 1.2F);
                    break;
                }
            }
            if (r == null) return;
        }
        if (r.c != c || p.isShiftKeyDown() && r.at > 3) { letGo(p); return; }         // (sneak to drop off)
        r.at += ZIP_SPEED;
        if (r.at >= ZIP_LEN) { letGo(p); return; }
        BlockPos o = c.origin();
        // (never below the lane's floor: the feet stay at least a little over it)
        Vec3 want = new Vec3(o.getX() + ZIP_X + 0.5, Math.max(o.getY() + 1.05, o.getY() + zipY(r.at) - HANG), o.getZ() + r.zs + 0.5 + r.at);
        Vec3 v = want.subtract(p.position());
        if (v.length() > 3) {                                                      // (fallen behind - caught on something)
            if (!p.level().noCollision(p, p.getBoundingBox().move(v))) { caught++; letGo(p); return; }   // (only snapped on ahead into open air, never into blocks)
            p.connection.teleport(want.x, want.y, want.z, p.getYRot(), p.getXRot()); v = Vec3.ZERO;
        }
        p.setDeltaMovement(v.x, v.y, Math.max(v.z, ZIP_SPEED * 0.8));
        p.hurtMarked = true;
        p.fallDistance = 0;
        if (((int) r.at) % 3 == 0) p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, want.x, want.y + 2.2, want.z, 2, 0.1, 0.05, 0.1, 0.05);
    }

    /** Off the line (its end, sneaking, the race over). */
    public static void letGo(net.minecraft.server.level.ServerPlayer p) {
        if (RIDING.remove(p.getUUID()) == null) return;
        p.setNoGravity(false);
        p.fallDistance = 0;
        unstick(p);
        com.xenowarriors.anim.Poses.clearState(p);
    }

    /** Inside a block (the floor, a post)? Lifted up out of it - up to 4 blocks - so nobody's left stuck. */
    public static boolean unstick(net.minecraft.server.level.ServerPlayer p) {
        if (p.level().noCollision(p, p.getBoundingBox())) return false;
        for (double up = 0.25; up <= 4; up += 0.25)
            if (p.level().noCollision(p, p.getBoundingBox().move(0, up, 0))) {
                p.connection.teleport(p.getX(), p.getY() + up, p.getZ(), p.getYRot(), p.getXRot());
                unstuck++;
                return true;
            }
        return false;
    }
    /** (Tests) riders lifted out of a block when they let go. */
    public static int unstuck;
    /** (Tests) rides cut short: the rider caught on something and couldn't be carried on into open air. */
    public static int caught;

    private static boolean solid(ServerLevel l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        return !s.isAir() && !s.is(Blocks.BARRIER) && s.isCollisionShapeFullBlock(l, p) || s.is(Blocks.OAK_LOG) || s.is(Blocks.HAY_BLOCK);
    }
}
