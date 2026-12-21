package com.xenowarriors.defense;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Defense mode's maps: walls make the lanes the enemies come down (from their gates at the edge to the crystal in the
 * middle), like Dungeon Defenders' maps. Five layouts, each in its own look:
 * <ol>
 *   <li><b>Crossroads</b> - four straight lanes through stone-brick hedges.</li>
 *   <li><b>Serpent Canyon</b> - two long zigzag lanes between sandstone cliffs.</li>
 *   <li><b>Sky Bridges</b> - bridges over the void to the crystal's island (fall off and you're gone).</li>
 *   <li><b>Fortress</b> - an open field from four corner gates, to the crystal inside a ring wall with four gaps.</li>
 *   <li><b>Old Village</b> - houses in the way, three winding roads in.</li>
 * </ol>
 * A map is a 61 x 61 grid (R = 30 each way from the crystal). Built in the Defense dimension at a run's slot.
 */
public final class DefenseMaps {
    private DefenseMaps() {}

    public static final int R = 30, SIZE = R * 2 + 1, WALL = 4, CLEAR = 14;

    /** A point on the grid (x, z from the crystal). */
    public record P(int x, int z) {}

    public static final class Map {
        public final String name, blurb;
        /** walkable floor */
        public final boolean[][] open = new boolean[SIZE][SIZE];
        /** a wall stands here (else, not open: void) */
        public final boolean[][] wall = new boolean[SIZE][SIZE];
        public final List<List<P>> lanes = new ArrayList<>();
        final Block floor, path, wallBlock, wallTop, plaza;
        final boolean voidOutside;

        Map(String name, String blurb, Block floor, Block path, Block wallBlock, Block wallTop, Block plaza, boolean voidOutside) {
            this.name = name; this.blurb = blurb; this.floor = floor; this.path = path; this.wallBlock = wallBlock; this.wallTop = wallTop; this.plaza = plaza; this.voidOutside = voidOutside;
        }

        public int gates() { return lanes.size(); }
        /** Lane i's gate (where its enemies come in). */
        public P gate(int i) { return lanes.get(i).get(0); }

        boolean in(int x, int z) { return x >= -R && x <= R && z >= -R && z <= R; }
        boolean isOpen(int x, int z) { return in(x, z) && open[x + R][z + R]; }
        void setOpen(int x, int z, boolean o) { if (in(x, z)) { open[x + R][z + R] = o; if (o) wall[x + R][z + R] = false; } }
        void setWall(int x, int z) { if (in(x, z)) { wall[x + R][z + R] = true; open[x + R][z + R] = false; } }
        boolean isWall(int x, int z) { return in(x, z) && wall[x + R][z + R]; }

        /** Carves a lane of this width along its points (and remembers it for the arrows). */
        void lane(int width, P... pts) {
            List<P> l = List.of(pts);
            lanes.add(l);
            for (int i = 0; i + 1 < pts.length; i++) carve(pts[i], pts[i + 1], width);
        }

        void carve(P a, P b, int width) {
            double half = width / 2.0;
            int x0 = Math.min(a.x, b.x) - width, x1 = Math.max(a.x, b.x) + width, z0 = Math.min(a.z, b.z) - width, z1 = Math.max(a.z, b.z) + width;
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (dist(x, z, a, b) <= half) setOpen(x, z, true);
        }

        void plaza(int r) { for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (x * x + z * z <= r * r) setOpen(x, z, true); }

        void fillWalls() { for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) if (!isOpen(x, z)) setWall(x, z); }
        void fillOpen() { for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) setOpen(x, z, true); }
        void box(int x0, int z0, int x1, int z1) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) setWall(x, z); }
        /** The border round the map (so nothing walks off it but by a gate). */
        void border() {
            for (int i = -R; i <= R; i++) { edge(i, -R); edge(i, R); edge(-R, i); edge(R, i); }
            for (List<P> l : lanes) { P g = l.get(0); for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (Math.abs(g.x + dx) >= R - 1 || Math.abs(g.z + dz) >= R - 1) setOpen(g.x + dx, g.z + dz, true); }
        }
        private void edge(int x, int z) { if (!voidOutside || isOpen(x, z)) setWall(x, z); }

        static double dist(int x, int z, P a, P b) {
            double dx = b.x - a.x, dz = b.z - a.z, len = dx * dx + dz * dz;
            double t = len == 0 ? 0 : Math.max(0, Math.min(1, ((x - a.x) * dx + (z - a.z) * dz) / len));
            double px = a.x + t * dx - x, pz = a.z + t * dz - z;
            return Math.sqrt(px * px + pz * pz);
        }

        /** Whether this grid spot is on one of these lanes (its centre line, give or take). */
        boolean onLane(int x, int z, int laneCount) {
            for (int i = 0; i < Math.min(laneCount, lanes.size()); i++) {
                List<P> l = lanes.get(i);
                for (int k = 0; k + 1 < l.size(); k++) if (dist(x, z, l.get(k), l.get(k + 1)) <= 1.2) return true;
            }
            return false;
        }
    }

    private static P p(int x, int z) { return new P(x, z); }

    private static boolean besideFloor(Map m, int x, int z) { return m.isOpen(x + 1, z) || m.isOpen(x - 1, z) || m.isOpen(x, z + 1) || m.isOpen(x, z - 1); }

    public static final List<Map> MAPS = new ArrayList<>();

    static {
        // 1. Crossroads
        Map a = new Map("Crossroads", "Four straight lanes through stone-brick hedges to an open green round the crystal.", Blocks.GRASS_BLOCK, Blocks.DIRT_PATH, Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.POLISHED_ANDESITE, false);
        a.fillOpen();
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++)                  // (hedges out in the four corners; the middle is open ground to build on)
            if (Math.abs(x) > 4 && Math.abs(z) > 4 && x * x + z * z > 17 * 17) a.setWall(x, z);
        a.lane(7, p(0, -29), p(0, 0));
        a.lane(7, p(29, 0), p(0, 0));
        a.lane(7, p(0, 29), p(0, 0));
        a.lane(7, p(-29, 0), p(0, 0));
        a.border();
        MAPS.add(a);
        // 2. Serpent Canyon
        Map b = new Map("Serpent Canyon", "Two long zigzag lanes between sandstone cliffs.", Blocks.SAND, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE, false);
        b.lane(6, p(0, -29), p(-20, -23), p(20, -13), p(0, -6), p(0, 0));
        b.lane(6, p(0, 29), p(20, 23), p(-20, 13), p(0, 6), p(0, 0));
        b.lane(6, p(29, 0), p(22, 0), p(10, 0), p(0, 0));
        b.plaza(13);                                                                // (room to build round the crystal)
        b.fillWalls(); b.border();
        MAPS.add(b);
        // 3. Sky Bridges
        Map c = new Map("Sky Bridges", "Bridges over the void to the crystal's island - fall off and you're gone.", Blocks.QUARTZ_BLOCK, Blocks.SMOOTH_QUARTZ, Blocks.QUARTZ_PILLAR, Blocks.CHISELED_QUARTZ_BLOCK, Blocks.QUARTZ_BRICKS, true);
        c.lane(5, p(-29, 0), p(-15, 0), p(-15, -8), p(0, 0));
        c.lane(5, p(29, 0), p(15, 0), p(15, 8), p(0, 0));
        c.lane(5, p(0, -29), p(0, -12), p(0, 0));
        c.lane(5, p(0, 29), p(-10, 18), p(0, 0));
        c.plaza(10);
        c.border();
        MAPS.add(c);
        // 4. Fortress
        Map d = new Map("Fortress", "An open field from four corner gates, to the crystal inside a ring wall with four gaps.", Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.COBBLESTONE, Blocks.COBBLESTONE_WALL, Blocks.STONE_BRICKS, false);
        d.fillOpen();
        for (int x = -15; x <= 15; x++) for (int z = -15; z <= 15; z++) {
            double r2 = Math.sqrt(x * x + z * z);
            if (r2 >= 12.5 && r2 <= 14.5 && Math.abs(x) > 2 && Math.abs(z) > 2) d.setWall(x, z);
        }
        d.lane(5, p(-27, -27), p(-6, -20), p(0, -16), p(0, 0));
        d.lane(5, p(27, -27), p(20, -6), p(16, 0), p(0, 0));
        d.lane(5, p(27, 27), p(6, 20), p(0, 16), p(0, 0));
        d.lane(5, p(-27, 27), p(-20, 6), p(-16, 0), p(0, 0));
        d.box(-22, -10, -19, -7); d.box(19, 7, 22, 10); d.box(7, -22, 10, -19); d.box(-10, 19, -7, 22);   // (rocks in the field)
        d.border();
        MAPS.add(d);
        // 5. Old Village
        Map e = new Map("Old Village", "Houses in the way, three winding roads in.", Blocks.GRASS_BLOCK, Blocks.DIRT_PATH, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_LOG, Blocks.COBBLESTONE, false);
        e.fillOpen();
        int[][] houses = {{-24, -14}, {-12, -24}, {10, -22}, {20, -10}, {22, 12}, {8, 22}, {-14, 18}, {-24, 6}};
        for (int[] h : houses) e.box(h[0] - 2, h[1] - 2, h[0] + 2, h[1] + 2);
        e.lane(5, p(0, -29), p(-4, -18), p(4, -9), p(0, 0));
        e.lane(5, p(29, 2), p(16, 4), p(8, -2), p(0, 0));
        e.lane(5, p(-26, 26), p(-16, 10), p(-6, 6), p(0, 0));
        for (List<P> l : e.lanes) for (int k = 0; k + 1 < l.size(); k++) e.carve(l.get(k), l.get(k + 1), 5);   // (the houses never sit on a road)
        e.plaza(6);
        e.border();
        MAPS.add(e);
    }

    /** Builds this map round this centre (its floor at y = center.y): clears what was there first. */
    public static void build(ServerLevel l, BlockPos center, Map m, int lanesShown) {
        BlockState air = Blocks.AIR.defaultBlockState();
        int y = center.getY();
        for (int x = -R - 6; x <= R + 6; x++) for (int z = -R - 6; z <= R + 6; z++)   // (and the gatehouses just outside)
            for (int dy = -3; dy <= CLEAR; dy++) l.setBlock(center.offset(x, dy, z), air, 2 | 16);
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
            BlockPos at = center.offset(x, 0, z);
            boolean open = m.isOpen(x, z), w = m.isWall(x, z);
            if (open) {
                boolean plaza = x * x + z * z <= 16, lane = m.onLane(x, z, m.lanes.size());
                l.setBlock(at, (plaza ? m.plaza : lane ? m.path : m.floor).defaultBlockState(), 2 | 16);
                l.setBlock(at.below(), (m.voidOutside ? m.wallBlock : Blocks.DIRT).defaultBlockState(), 2 | 16);
            } else if (w) {
                l.setBlock(at, m.wallBlock.defaultBlockState(), 2 | 16);
                for (int dy = 1; dy <= WALL; dy++) l.setBlock(at.above(dy), (dy == WALL ? m.wallTop : m.wallBlock).defaultBlockState(), 2 | 16);
                if (((x * 7 + z * 13) & 7) == 0 && besideFloor(m, x, z)) l.setBlock(at.above(WALL + 1), Blocks.LANTERN.defaultBlockState(), 2 | 16);   // (a few, along the edges)
            }
        }
        // invisible walls along every edge of the floor over the void: nobody walks, falls or gets knocked off
        BlockState barrier = Blocks.BARRIER.defaultBlockState();
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
            if (!m.isOpen(x, z)) continue;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = x + d[0], nz = z + d[1];
                if (m.isOpen(nx, nz) || m.isWall(nx, nz)) continue;
                for (int dy = 1; dy <= 3; dy++) l.setBlock(center.offset(nx, dy, nz), barrier, 2 | 16);
            }
        }
        // a gatehouse at each lane's start: a big wall with an arch, the way in glowing for the lanes in use, shut for the rest
        for (int i = 0; i < m.lanes.size(); i++) gatehouse(l, center, m, m.gate(i), i < lanesShown);
    }

    /** The gate the enemies come out of: a wall nine wide and seven high just behind the lane's start, an arch in it. */
    static void gatehouse(ServerLevel l, BlockPos center, Map m, P g, boolean open) {
        int dx = Math.abs(g.x) >= Math.abs(g.z) ? Integer.signum(g.x) : 0, dz = dx == 0 ? Integer.signum(g.z) : 0;   // (outwards)
        int px = -dz, pz = dx;                                                       // (along the wall)
        BlockState wall = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), trim = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState(),
                portal = (open ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState(), floor = Blocks.POLISHED_BLACKSTONE.defaultBlockState(),
                top = Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState();
        int ox = g.x + dx * 2, oz = g.z + dz * 2;
        for (int k = -4; k <= 4; k++) {
            // the floor under it and up to it (over the void too)
            for (int t = 0; t <= 2; t++) l.setBlock(center.offset(g.x + dx * t + px * k, 0, g.z + dz * t + pz * k), floor, 2 | 16);
            for (int h = 1; h <= 7; h++) {
                boolean arch = Math.abs(k) <= 2 && h <= (Math.abs(k) == 2 ? 3 : 4);
                BlockState b = arch ? portal : (h == 7 || Math.abs(k) == 4) ? trim : wall;
                l.setBlock(center.offset(ox + px * k, h, oz + pz * k), b, 2 | 16);
            }
            if (k % 2 == 0) l.setBlock(center.offset(ox + px * k, 8, oz + pz * k), top, 2 | 16);   // (battlements)
        }
        // the sides, from the wall in to the lane's start, so nothing is pushed off round it
        for (int t = 0; t <= 2; t++) for (int s : new int[]{-5, 5}) for (int h = 1; h <= 3; h++)
            l.setBlock(center.offset(g.x + dx * t + px * s, h, g.z + dz * t + pz * s), wall, 2 | 16);
        if (open) l.setBlock(center.offset(ox, 5, oz), Blocks.SOUL_LANTERN.defaultBlockState(), 2 | 16);
    }
}
