package com.xenowarriors.story;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import static com.xenowarriors.story.StoryScenes.*;

/**
 * Sky Patrol Recarnet's places, from the user's pictures (Dec 2026): the Royal training grounds, Sam's room, Ongaku's
 * room at night, Max and Technica's house by the sea, Natturo's hideout, Lexy's mom's kitchen and Doctor Sku's office.
 * Each is built around the place's centre (y 0 is the floor), the way StoryPlaces2's are.
 */
final class StoryPlaces3 {
    private StoryPlaces3() {}

    private static BlockState stair(Block k, Direction d, boolean top) { return k.defaultBlockState().setValue(StairBlock.FACING, d).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM); }
    private static BlockState slab(Block k, boolean top) { return k.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM); }
    private static BlockState hanging(Block k) { return k.defaultBlockState().setValue(LanternBlock.HANGING, true); }
    private static BlockState leaves(Block k) { return k.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true); }
    private static BlockState facing(Block k, Direction d) { return k.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, d); }

    /** A bed: its head at (x, z), its foot one block the other way from `head` (the way its head points). */
    private static void bed(ServerLevel l, BlockPos c, int x, int z, Block k, Direction head) {
        BlockState s = k.defaultBlockState().setValue(BedBlock.FACING, head);
        set(l, c.offset(x, 1, z), s.setValue(BedBlock.PART, BedPart.HEAD));
        set(l, c.offset(x - head.getStepX(), 1, z - head.getStepZ()), s.setValue(BedBlock.PART, BedPart.FOOT));
    }

    /** A plain box room: floor, walls, ceiling (y 0 to h + 1), a doorway in the middle of the front wall. */
    private static void room(ServerLevel l, BlockPos c, int x0, int x1, int zb, int zf, int h, BlockState floor, BlockState wall, BlockState low, BlockState ceiling) {
        for (int x = x0; x <= x1; x++) for (int z = zb; z <= zf; z++) {
            set(l, c.offset(x, 0, z), floor);
            set(l, c.offset(x, h + 1, z), ceiling);
            if (x == x0 || x == x1 || z == zb || z == zf) for (int y = 1; y <= h; y++) set(l, c.offset(x, y, z), y == 1 && low != null ? low : wall);
            else for (int y = 1; y <= h; y++) set(l, c.offset(x, y, z), b(Blocks.AIR));
        }
        fill(l, c, -1, 1, zf, 1, 3, zf, b(Blocks.AIR));
    }

    // ------------------------------------------------------------------ the training grounds

    /**
     * The Royal Knights' training grounds: a round stone arena open to a sunset sky - a sand floor, stone walls with a
     * gallery of arches running round above, two iron portcullis gates either side, red banners hanging from the gallery,
     * fire bowls on the walls, and the great stone tower at the back with red curtains and the Knights' sword banner.
     */
    static void trainingGrounds(ServerLevel l, BlockPos c, RandomSource r) {
        int R = 22;
        for (int x = -R - 2; x <= R + 2; x++) for (int z = -R - 2; z <= R + 2; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > R + 2) continue;
            set(l, c.offset(x, -1, z), b(Blocks.SANDSTONE));
            if (d <= R) {
                int k = r.nextInt(10);
                set(l, c.offset(x, 0, z), b(d < 9 && k < 7 ? Blocks.SAND : k == 0 ? Blocks.SMOOTH_SANDSTONE : k < 3 ? Blocks.SANDSTONE : Blocks.SAND));
                for (int y = 1; y <= 20; y++) set(l, c.offset(x, y, z), b(Blocks.AIR));
            }
            if (d > R - 0.5) {                                                       // the wall, the gallery over it
                for (int y = 0; y <= 9; y++) {
                    double a = Math.atan2(z, x);
                    boolean arch = y >= 4 && y <= 7 && Math.floorMod((int) Math.round(a * 16 / Math.PI), 2) == 0 && d < R + 1.2;
                    set(l, c.offset(x, y, z), b(arch ? Blocks.POLISHED_BLACKSTONE_BRICKS : (x * 7 + z * 3 + y) % 5 == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS));
                }
                set(l, c.offset(x, 10, z), b(Blocks.STONE_BRICK_WALL));
                for (int y = 11; y <= 14; y++) set(l, c.offset(x, y, z), b(Blocks.BARRIER));                // (nobody climbs out)
            }
        }
        // the gallery's floor, a ring round the top of the wall
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > R - 2.5 && d <= R - 0.5) { set(l, c.offset(x, 8, z), slab(Blocks.STONE_BRICK_SLAB, true)); set(l, c.offset(x, 9, z), b(Blocks.STONE_BRICK_WALL)); }
        }
        // the two portcullis gates, left and right, in stone arches
        for (int s : new int[]{-1, 1}) {
            int gx = s * (R - 1);
            for (int z = -3; z <= 3; z++) for (int y = 1; y <= 6; y++) {
                boolean frame = Math.abs(z) == 3 || y == 6 || (y == 5 && Math.abs(z) == 2);
                set(l, c.offset(gx, y, z), frame ? b(Blocks.STONE) : y == 5 && Math.abs(z) < 2 || y < 5 ? b(Blocks.IRON_BARS) : b(Blocks.STONE));
                set(l, c.offset(gx + s, y, z), b(Blocks.BLACK_CONCRETE));
            }
            for (int z : new int[]{-5, 5}) {                                         // the fire bowls either side of it
                set(l, c.offset(gx - s, 3, z), b(Blocks.STONE_BRICK_WALL));
                set(l, c.offset(gx - s, 4, z), b(Blocks.CAMPFIRE));
            }
        }
        // the red banners hanging from the gallery (gold trim)
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * (0.18 + i * 0.09) + (i >= 4 ? Math.PI * 0.28 : 0);
            int bx = (int) Math.round(Math.cos(a) * (R - 1.5)), bz = (int) Math.round(-Math.sin(a) * (R - 1.5));
            for (int y = 3; y <= 7; y++) set(l, c.offset(bx, y, bz), b(y == 3 ? Blocks.ORANGE_WOOL : Blocks.RED_WOOL));
        }
        // the great tower at the back: stone, red curtains up top, the Knights' banner with its gold sword
        int tz = -R + 1;
        for (int x = -4; x <= 4; x++) for (int z = tz - 2; z <= tz + 1; z++) for (int y = 1; y <= 18; y++) {
            boolean edge = Math.abs(x) == 4 || z == tz + 1 && y > 16;
            set(l, c.offset(x, y, z), b(edge ? Blocks.STONE_BRICKS : (x + y) % 4 == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS));
        }
        for (int x = -3; x <= 3; x++) for (int y = 13; y <= 17; y++) set(l, c.offset(x, y, tz + 1), b(Math.abs(x) >= 2 ? Blocks.RED_WOOL : Blocks.BLACK_CONCRETE));
        for (int x = -1; x <= 1; x++) for (int y = 14; y <= 16; y++) if (x != 0) set(l, c.offset(x, y, tz + 1), b(Blocks.RED_STAINED_GLASS));
        String[] banner = {".OOOOO.", ".RRYRR.", ".RRYRR.", ".RRYRR.", ".RRYRR.", ".RYYYR.", ".RRYRR.", "..RRR..", "...R..."};
        for (int row = 0; row < banner.length; row++) for (int i = 0; i < 7; i++) {
            char ch = banner[row].charAt(i);
            if (ch == '.') continue;
            set(l, c.offset(i - 3, 12 - row, tz + 2), b(ch == 'Y' ? Blocks.GOLD_BLOCK : ch == 'O' ? Blocks.ORANGE_WOOL : Blocks.RED_WOOL));
        }
        fill(l, c, -4, 1, tz + 2, 4, 1, tz + 3, b(Blocks.POLISHED_ANDESITE));     // (its stone foot)
        // a few broken stones on the sand
        for (int i = 0; i < 7; i++) set(l, c.offset(-8 + r.nextInt(8), 1, 3 + r.nextInt(5)), slab(Blocks.STONE_SLAB, false));
    }

    // ------------------------------------------------------------------ Sam's room

    /**
     * Sam's room, at night: purple walls, a dark floor, two tall windows onto the dark with purple curtains, a wide bed
     * with blue pillows and a purple cover, two pictures over it, a big TV on the right wall over a chest of drawers with
     * books and a little plant on top, a tall snake plant, a polka-dot box, and the warm round lamp on the ceiling.
     */
    static void samRoom(ServerLevel l, BlockPos c, RandomSource r) {
        int x0 = -12, x1 = 12, zb = -10, zf = 9, h = 8;
        room(l, c, x0, x1, zb, zf, h, b(Blocks.DEEPSLATE_TILES), b(Blocks.PURPLE_TERRACOTTA), b(Blocks.PURPLE_CONCRETE), b(Blocks.MAGENTA_TERRACOTTA));
        fill(l, c, x0, h, zb, x1, h, zf, b(Blocks.PURPLE_CONCRETE));             // (the moulding up top)
        fill(l, c, x0 + 1, h, zb + 1, x1 - 1, h, zf - 1, b(Blocks.AIR));
        // the two tall windows onto the night, purple curtains either side
        for (int wx : new int[]{-8, 2}) {
            fill(l, c, wx, 1, zb, wx + 2, 6, zb, b(Blocks.BLUE_STAINED_GLASS));
            fill(l, c, wx, 1, zb - 1, wx + 2, 6, zb - 1, b(Blocks.BLACK_CONCRETE));
            for (int cx : new int[]{wx - 1, wx + 3}) fill(l, c, cx, 1, zb + 1, cx, 7, zb + 1, b(Blocks.PURPLE_WOOL));
            fill(l, c, wx - 1, 7, zb + 1, wx + 3, 7, zb + 1, b(Blocks.POLISHED_BLACKSTONE_WALL));     // (the rail)
        }
        // the bed between them, head to the wall; the pillows; the pictures over it
        fill(l, c, -4, 1, zb + 1, -1, 3, zb + 1, b(Blocks.MAGENTA_TERRACOTTA));     // (the headboard)
        bed(l, c, -3, zb + 2, Blocks.PURPLE_BED, Direction.NORTH);
        bed(l, c, -2, zb + 2, Blocks.PURPLE_BED, Direction.NORTH);
        set(l, c.offset(-3, 1, zb + 4), b(Blocks.PURPLE_CARPET)); set(l, c.offset(-2, 1, zb + 4), b(Blocks.PURPLE_CARPET));      // (the cover hanging off)
        set(l, c.offset(-5, 4, zb + 1), b(Blocks.PURPLE_GLAZED_TERRACOTTA));
        fill(l, c, -3, 4, zb + 1, -2, 5, zb + 1, b(Blocks.PURPLE_GLAZED_TERRACOTTA));
        // the big TV on the right wall, the chest of drawers under it with books and a plant
        fill(l, c, x1 - 1, 4, -5, x1 - 1, 6, 1, b(Blocks.BLACK_CONCRETE));
        fill(l, c, x1 - 1, 4, -4, x1 - 1, 5, 0, b(Blocks.BLUE_STAINED_GLASS));
        for (int z = -5; z <= 1; z++) set(l, c.offset(x1 - 1, 1, z), b(Blocks.BARREL).setValue(BarrelBlock.FACING, Direction.WEST));
        fill(l, c, x1 - 1, 2, -5, x1 - 1, 2, 1, slab(Blocks.PURPUR_SLAB, false));
        set(l, c.offset(x1 - 1, 2, -4), b(Blocks.BOOKSHELF)); set(l, c.offset(x1 - 1, 2, 0), b(Blocks.POTTED_FERN));
        // the tall snake plant in its pot; the polka-dot box
        set(l, c.offset(x1 - 2, 1, 4), b(Blocks.PURPLE_TERRACOTTA));
        set(l, c.offset(x1 - 2, 2, 4), b(Blocks.TALL_GRASS).setValue(DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        set(l, c.offset(x1 - 2, 3, 4), b(Blocks.TALL_GRASS).setValue(DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        set(l, c.offset(x1 - 1, 1, 6), b(Blocks.WHITE_GLAZED_TERRACOTTA));
        // the ceiling lamp, warm
        fill(l, c, -1, h, -1, 1, h, 1, b(Blocks.SHROOMLIGHT));
        set(l, c.offset(0, h, 0), b(Blocks.OCHRE_FROGLIGHT));
        // a rug
        for (int x = -6; x <= 2; x++) for (int z = 0; z <= 4; z++) set(l, c.offset(x, 1, z), b((x + z) % 4 == 0 ? Blocks.MAGENTA_CARPET : Blocks.PURPLE_CARPET));
    }

    // ------------------------------------------------------------------ Ongaku's room

    /**
     * Ongaku's room in the palace, at night: dark plum walls over dark wood, a great canopy bed with sheer curtains and gold
     * trim, a little table with a vase of roses and a tall candle, glowing wall lamps, the tall wardrobe with its mirror,
     * a bedside chest with a flowery lamp and another candle, the big window onto the night with heavy curtains, a
     * velvet bench and an armchair.
     */
    static void ongakuRoom(ServerLevel l, BlockPos c, RandomSource r) {
        int x0 = -13, x1 = 13, zb = -11, zf = 10, h = 10;
        room(l, c, x0, x1, zb, zf, h, b(Blocks.DARK_OAK_PLANKS), b(Blocks.PURPLE_TERRACOTTA), b(Blocks.DARK_OAK_PLANKS), b(Blocks.CRIMSON_PLANKS));
        for (int x = x0; x <= x1; x++) for (int z = zb; z <= zf; z++) if (x == x0 || x == x1 || z == zb || z == zf) {
            set(l, c.offset(x, 2, z), b(Blocks.DARK_OAK_PLANKS));                   // (the wood panelling, waist high)
            set(l, c.offset(x, h, z), b(Blocks.CRIMSON_PLANKS));
        }
        fill(l, c, -1, 1, zf, 1, 3, zf, b(Blocks.AIR));
        for (int x = -8; x <= 8; x++) for (int z = -6; z <= 6; z++) set(l, c.offset(x, 1, z), b(Math.abs(x) == 8 || Math.abs(z) == 6 ? Blocks.ORANGE_CARPET : Blocks.RED_CARPET));
        // the canopy bed against the back wall, on the left
        int bx = -8;
        for (int x = bx - 1; x <= bx + 2; x++) for (int z = zb + 1; z <= zb + 4; z++) set(l, c.offset(x, 1, z), b(Blocks.AIR));
        bed(l, c, bx, zb + 2, Blocks.RED_BED, Direction.NORTH);
        bed(l, c, bx + 1, zb + 2, Blocks.RED_BED, Direction.NORTH);
        fill(l, c, bx - 1, 1, zb + 1, bx + 2, 2, zb + 1, b(Blocks.DARK_OAK_PLANKS));    // (the headboard)
        for (int[] p : new int[][]{{bx - 1, zb + 1}, {bx + 2, zb + 1}, {bx - 1, zb + 4}, {bx + 2, zb + 4}}) fill(l, c, p[0], 1, p[1], p[0], 6, p[1], b(Blocks.DARK_OAK_FENCE));
        fill(l, c, bx - 1, 7, zb + 1, bx + 2, 7, zb + 4, slab(Blocks.DARK_OAK_SLAB, false));
        for (int x = bx - 1; x <= bx + 2; x++) set(l, c.offset(x, 7, zb + 4), b(Blocks.GOLD_BLOCK));
        for (int z = zb + 2; z <= zb + 3; z++) for (int y = 3; y <= 6; y++) {     // the sheer curtains, gathered at the posts
            set(l, c.offset(bx - 1, y, z), b(Blocks.PURPLE_STAINED_GLASS));
            set(l, c.offset(bx + 2, y, z), b(Blocks.PURPLE_STAINED_GLASS));
        }
        // the little table with roses and a tall candle; a wall lamp over it
        set(l, c.offset(x0 + 1, 1, zb + 2), b(Blocks.SPRUCE_FENCE)); set(l, c.offset(x0 + 1, 2, zb + 2), slab(Blocks.DARK_OAK_SLAB, false));
        set(l, c.offset(x0 + 1, 2, zb + 1), b(Blocks.ROSE_BUSH).setValue(DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        set(l, c.offset(x0 + 1, 3, zb + 1), b(Blocks.ROSE_BUSH).setValue(DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        set(l, c.offset(x0 + 1, 2, zb + 3), b(Blocks.WHITE_CANDLE).setValue(CandleBlock.LIT, true));
        for (int[] p : new int[][]{{-11, zb + 1}, {-3, zb + 1}, {6, zb + 1}}) {    // the wall lamps
            set(l, c.offset(p[0], 5, p[1]), b(Blocks.DARK_OAK_FENCE));
            set(l, c.offset(p[0], 6, p[1]), b(Blocks.LANTERN));
        }
        // the tall wardrobe with its mirror, the bedside chest beside it with a lamp and a candle
        fill(l, c, -1, 1, zb + 1, 3, 1, zb + 1, b(Blocks.BARREL).setValue(BarrelBlock.FACING, Direction.SOUTH));
        fill(l, c, 0, 2, zb + 1, 2, 6, zb + 1, b(Blocks.DARK_OAK_PLANKS));
        fill(l, c, 1, 2, zb + 1, 1, 5, zb + 1, b(Blocks.MAGENTA_STAINED_GLASS));
        fill(l, c, 0, 7, zb + 1, 2, 7, zb + 1, stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
        set(l, c.offset(4, 1, zb + 1), facing(Blocks.CHISELED_BOOKSHELF, Direction.SOUTH));
        set(l, c.offset(4, 2, zb + 1), b(Blocks.OCHRE_FROGLIGHT));
        set(l, c.offset(5, 1, zb + 1), facing(Blocks.CHISELED_BOOKSHELF, Direction.SOUTH));
        set(l, c.offset(5, 2, zb + 1), b(Blocks.WHITE_CANDLE).setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
        // the big window onto the night, on the right wall, with heavy curtains and a pelmet
        fill(l, c, x1, 2, -6, x1, 8, 2, b(Blocks.BLUE_STAINED_GLASS));
        fill(l, c, x1 + 1, 2, -6, x1 + 1, 8, 2, b(Blocks.BLACK_CONCRETE));
        fill(l, c, x1 - 1, 9, -8, x1 - 1, 9, 4, b(Blocks.DARK_OAK_PLANKS));
        for (int z : new int[]{-8, -7, 3, 4}) fill(l, c, x1 - 1, 2, z, x1 - 1, 8, z, b(Blocks.PURPLE_WOOL));
        fill(l, c, x1 - 1, 8, -6, x1 - 1, 8, 2, b(Blocks.MAGENTA_WOOL));
        // the velvet bench and the armchair by it
        for (int z = -3; z <= -1; z++) set(l, c.offset(7, 1, z), b(Blocks.BLUE_WOOL));
        set(l, c.offset(10, 1, 0), stair(Blocks.PURPUR_STAIRS, Direction.EAST, false));
        set(l, c.offset(11, 1, 0), b(Blocks.BLUE_WOOL)); set(l, c.offset(11, 2, 0), b(Blocks.BLUE_WOOL));
        // the hanging lamps
        for (int x : new int[]{-6, 6}) set(l, c.offset(x, h, 2), hanging(Blocks.LANTERN));
    }

    // ------------------------------------------------------------------ Max and Technica's house

    /**
     * Max and Technica's house by the sea, in the sun: a modern two-storey white house with wood panels, big glass
     * windows and a balcony with a rope rail, a wooden deck out front with a table and chairs, stairs up to the door on
     * the right, palm trees, sand all round. Inside, their bedroom (the user's other two pictures): a glass wall onto the
     * sea, a round mirror and a painting on the panelled wall, the bed with blue pillows, a bedside table and lamp, a
     * hanging egg chair, an armchair and a round table, the TV.
     */
    static void maxTechHouse(ServerLevel l, BlockPos c, RandomSource r) {
        for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) {
            set(l, c.offset(x, 0, z), b(r.nextInt(6) == 0 ? Blocks.SANDSTONE : Blocks.SAND));
            set(l, c.offset(x, -1, z), b(Blocks.SANDSTONE));
        }
        // the sea, out past the house
        for (int x = -24; x <= 24; x++) for (int z = -24; z <= -20; z++) set(l, c.offset(x, 0, z), b(Blocks.WATER));
        // the ground floor: white walls, wood on the right, glass doors onto the deck
        int gx0 = -14, gx1 = 8, gz0 = -16, gz1 = -6;
        for (int x = gx0; x <= gx1; x++) for (int z = gz0; z <= gz1; z++) for (int y = 1; y <= 5; y++) {
            boolean wall = x == gx0 || x == gx1 || z == gz0 || z == gz1;
            set(l, c.offset(x, y, z), wall ? b(x > 0 && z == gz1 && y > 1 ? Blocks.STRIPPED_OAK_LOG : Blocks.WHITE_CONCRETE) : b(Blocks.AIR));
        }
        fill(l, c, gx0, 0, gz0, gx1, 0, gz1, b(Blocks.SMOOTH_QUARTZ));
        fill(l, c, -10, 1, gz1, -2, 4, gz1, b(Blocks.LIGHT_BLUE_STAINED_GLASS));      // the glass doors
        fill(l, c, -6, 1, gz1, -6, 4, gz1, b(Blocks.WHITE_CONCRETE));
        fill(l, c, 2, 2, gz1, 6, 4, gz1, b(Blocks.LIGHT_BLUE_STAINED_GLASS));
        fill(l, c, 3, 1, gz1, 4, 3, gz1, b(Blocks.AIR));                              // the door, at the top of the stairs
        fill(l, c, gx0 - 3, 6, gz0 - 1, gx1 + 1, 6, gz1 + 2, b(Blocks.WHITE_CONCRETE));   // the ground floor's roof, overhanging the deck
        fill(l, c, -9, 1, gz1 + 2, -9, 5, gz1 + 2, b(Blocks.QUARTZ_PILLAR));
        // the upper floor, sticking out over it: white with a wood band, a long glass wall
        int ux0 = -6, ux1 = 14, uz0 = -17, uz1 = -5;
        for (int x = ux0; x <= ux1; x++) for (int z = uz0; z <= uz1; z++) for (int y = 7; y <= 11; y++) {
            boolean wall = x == ux0 || x == ux1 || z == uz0 || z == uz1;
            set(l, c.offset(x, y, z), wall ? b(Blocks.WHITE_CONCRETE) : b(Blocks.AIR));
        }
        fill(l, c, ux0, 6, uz0, ux1, 6, uz1, b(Blocks.WHITE_CONCRETE));
        fill(l, c, ux0 - 1, 12, uz0 - 1, ux1 + 1, 12, uz1 + 1, b(Blocks.WHITE_CONCRETE));
        fill(l, c, ux0 - 1, 13, uz0 - 1, ux1 + 1, 13, uz0 + 2, b(Blocks.STRIPPED_OAK_LOG));
        fill(l, c, 1, 7, uz1, 13, 11, uz1, b(Blocks.LIGHT_BLUE_STAINED_GLASS));
        fill(l, c, -5, 7, uz1, -1, 11, uz1, b(Blocks.STRIPPED_OAK_LOG));            // (the tall wood panel)
        for (int x = 1; x <= 13; x += 4) fill(l, c, x, 7, uz1, x, 11, uz1, b(Blocks.WHITE_CONCRETE));
        // the balcony on the left with its rope rail
        fill(l, c, -14, 6, gz1 - 2, -7, 6, gz1 + 2, b(Blocks.WHITE_CONCRETE));
        for (int x = -14; x <= -7; x++) set(l, c.offset(x, 7, gz1 + 2), b((x & 1) == 0 ? Blocks.BIRCH_FENCE : Blocks.CHAIN));
        for (int z = gz1 - 2; z <= gz1 + 2; z++) set(l, c.offset(-14, 7, z), b(Blocks.BIRCH_FENCE));
        // the wooden deck with its table and chairs, a plant by the doors
        fill(l, c, -16, 0, gz1 + 1, 0, 0, gz1 + 6, b(Blocks.SPRUCE_PLANKS));
        fill(l, c, -16, 1, gz1 + 6, 0, 1, gz1 + 6, slab(Blocks.SPRUCE_SLAB, false));
        fill(l, c, -14, 1, gz1 + 3, -11, 1, gz1 + 3, b(Blocks.SPRUCE_FENCE));
        fill(l, c, -14, 2, gz1 + 3, -11, 2, gz1 + 3, slab(Blocks.SPRUCE_SLAB, false));
        set(l, c.offset(-13, 1, gz1 + 2), stair(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
        set(l, c.offset(-12, 1, gz1 + 4), stair(Blocks.BIRCH_STAIRS, Direction.SOUTH, false));
        set(l, c.offset(-15, 1, gz1 + 3), stair(Blocks.BIRCH_STAIRS, Direction.EAST, false));
        set(l, c.offset(-1, 1, gz1 + 1), b(Blocks.POTTED_FERN));
        // the stairs up to the door, on the right, with a rail
        for (int i = 0; i < 4; i++) for (int x = 2; x <= 5; x++) set(l, c.offset(x, 1, gz1 + 4 - i), i == 3 ? b(Blocks.SPRUCE_PLANKS) : stair(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
        fill(l, c, 6, 1, gz1 + 1, 6, 2, gz1 + 4, b(Blocks.WHITE_CONCRETE));
        set(l, c.offset(7, 1, gz1 + 3), b(Blocks.DECORATED_POT));
        // the palm trees
        palm(l, c, -20, 4, 9, 1, r);
        palm(l, c, -17, 9, 7, 1, r);
        palm(l, c, 18, 6, 8, -1, r);
        palm(l, c, 2, -3, 3, 0, r);                                                    // (the little one in its pot by the stairs)
        set(l, c.offset(2, 0, -3), b(Blocks.TERRACOTTA));
        // Technica's moving boxes on the sand
        for (int[] p : new int[][]{{-4, 4}, {-3, 4}, {-4, 5}, {-4, 4, 1}, {8, 6}, {9, 6}}) {
            int y = p.length > 2 ? 2 : 1;
            set(l, c.offset(p[0], y, p[1]), b(y == 2 ? Blocks.BROWN_WOOL : Blocks.BARREL));
        }
        // ---- their bedroom, upstairs (the user's pictures of the inside): glass wall onto the sea, the bed, the egg chair
        fill(l, c, ux0 + 1, 7, uz0 + 1, ux1 - 1, 7, uz1 - 1, b(Blocks.POLISHED_DEEPSLATE));
        fill(l, c, ux0 + 1, 11, uz0 + 1, ux1 - 1, 11, uz1 - 1, b(Blocks.AIR));
        fill(l, c, ux0, 8, uz0, ux1, 11, uz0, b(Blocks.LIGHT_BLUE_STAINED_GLASS));     // the glass wall onto the sea
        for (int x = ux0; x <= ux1; x += 6) fill(l, c, x, 8, uz0, x, 11, uz0, b(Blocks.DARK_OAK_LOG));
        fill(l, c, ux1, 8, uz0 + 1, ux1, 11, uz1 - 1, b(Blocks.CYAN_TERRACOTTA));      // the panelled wall
        set(l, c.offset(ux1 - 1, 10, -12), b(Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA));    // the painting
        set(l, c.offset(ux1 - 1, 10, -11), b(Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA));
        set(l, c.offset(ux1 - 1, 10, -14), b(Blocks.GOLD_BLOCK));                      // the round mirror
        bed(l, c, ux1 - 1, -11, Blocks.CYAN_BED, Direction.EAST);
        bed(l, c, ux1 - 1, -12, Blocks.CYAN_BED, Direction.EAST);
        set(l, c.offset(ux1 - 1, 8, -14), b(Blocks.DARK_OAK_PLANKS));
        set(l, c.offset(ux1 - 1, 9, -14), b(Blocks.OCHRE_FROGLIGHT));                  // the bedside lamp
        set(l, c.offset(ux1 - 1, 8, -15), b(Blocks.POTTED_FERN));
        set(l, c.offset(2, 10, -9), b(Blocks.CHAIN)); set(l, c.offset(2, 9, -9), b(Blocks.LIGHT_BLUE_WOOL));   // the hanging egg chair
        set(l, c.offset(6, 8, -13), b(Blocks.PURPLE_WOOL)); set(l, c.offset(7, 8, -13), b(Blocks.SPRUCE_FENCE));
        set(l, c.offset(7, 9, -13), b(Blocks.PURPLE_CARPET));                          // the armchair and round table
        fill(l, c, ux0 + 1, 9, uz1 - 1, ux0 + 1, 10, uz1 - 1, b(Blocks.BLACK_CONCRETE)); // the TV
        // the stairs inside, up from the ground floor
        for (int i = 0; i < 6; i++) set(l, c.offset(-4, 1 + i, gz1 - 1 - i), stair(Blocks.OAK_STAIRS, Direction.NORTH, false));
        fill(l, c, -4, 6, gz1 - 7, -4, 6, gz1 - 1, b(Blocks.AIR));
    }

    /** A palm: a leaning trunk and drooping fronds. lean: which way it leans (x). */
    private static void palm(ServerLevel l, BlockPos c, int x, int z, int h, int lean, RandomSource r) {
        int tx = x;
        for (int y = 1; y <= h; y++) {
            if (lean != 0 && y > 2 && y % 3 == 0) tx += lean;
            set(l, c.offset(tx, y, z), b(Blocks.JUNGLE_LOG));
        }
        BlockState f = leaves(Blocks.JUNGLE_LEAVES);
        set(l, c.offset(tx, h + 1, z), f);
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}})
            for (int k = 1; k <= 3; k++) set(l, c.offset(tx + d[0] * k, h + 1 - (k == 3 ? 1 : 0), z + d[1] * k), f);
    }

    // ------------------------------------------------------------------ Natturo's hideout

    /**
     * Natturo's hideout (on the commoner island): a dark wooden hall, night outside - beams across the ceiling, paper
     * lanterns hanging, tall paper doors glowing pink from the street, a flower painting and a scroll on the wall, the
     * lattice window lit blue, a low tea table on a raised mat with cushions round it, a vase of blossom, a lamp on a
     * little cabinet, a lattice-backed chair. Big enough for her gang to fight in.
     */
    static void natturoBase(ServerLevel l, BlockPos c, RandomSource r) {
        int x0 = -22, x1 = 22, zb = -18, zf = 16, h = 11;
        room(l, c, x0, x1, zb, zf, h, b(Blocks.DARK_OAK_PLANKS), b(Blocks.PURPLE_TERRACOTTA), b(Blocks.DARK_OAK_PLANKS), b(Blocks.DARK_OAK_PLANKS));
        for (int x = x0; x <= x1; x++) for (int z = zb; z <= zf; z++) if (x == x0 || x == x1 || z == zb || z == zf) set(l, c.offset(x, h, z), b(Blocks.DARK_OAK_PLANKS));
        for (int z = zb + 4; z < zf; z += 6) fill(l, c, x0 + 1, h, z, x1 - 1, h, z, b(Blocks.STRIPPED_DARK_OAK_LOG));   // the beams
        for (int x = x0 + 6; x < x1; x += 11) fill(l, c, x, 1, zb + 1, x, h - 1, zb + 1, b(Blocks.DARK_OAK_LOG));       // posts on the back wall
        // the tall paper doors, glowing pink from outside
        for (int x = -16; x <= -6; x++) for (int y = 1; y <= 8; y++) {
            boolean frame = x == -16 || x == -6 || x == -11 || y == 8 || y % 3 == 0;
            set(l, c.offset(x, y, zb), b(frame ? Blocks.DARK_OAK_PLANKS : Blocks.PINK_STAINED_GLASS));
            set(l, c.offset(x, y, zb - 1), b(frame ? Blocks.DARK_OAK_PLANKS : Blocks.PEARLESCENT_FROGLIGHT));
        }
        // the flower painting and the little one, the scroll, the lattice window lit blue
        fill(l, c, -3, 4, zb + 1, 1, 7, zb + 1, b(Blocks.DARK_OAK_PLANKS));
        fill(l, c, -2, 5, zb + 1, 0, 6, zb + 1, b(Blocks.PINK_GLAZED_TERRACOTTA));
        set(l, c.offset(3, 5, zb + 1), b(Blocks.PINK_GLAZED_TERRACOTTA));
        fill(l, c, 6, 3, zb + 1, 8, 7, zb + 1, b(Blocks.WHITE_WOOL));
        String[] lat = {"BBBBBBB", "B.B.B.B", "BB...BB", "B.B.B.B", "BBBBBBB"};
        for (int row = 0; row < lat.length; row++) for (int i = 0; i < 7; i++) {
            set(l, c.offset(11 + i, 7 - row, zb), b(lat[row].charAt(i) == 'B' ? Blocks.DARK_OAK_PLANKS : Blocks.LIGHT_BLUE_STAINED_GLASS));
            set(l, c.offset(11 + i, 7 - row, zb - 1), b(Blocks.SEA_LANTERN));
        }
        // the paper lanterns
        for (int[] p : new int[][]{{-8, -6}, {6, -6}, {-12, 4}, {12, 4}, {0, 8}}) {
            set(l, c.offset(p[0], h - 1, p[1]), b(Blocks.CHAIN));
            set(l, c.offset(p[0], h - 2, p[1]), b(Blocks.OCHRE_FROGLIGHT));
            set(l, c.offset(p[0], h - 3, p[1]), b(Blocks.RED_CANDLE));
        }
        // the raised mat with the low tea table and cushions
        for (int x = -6; x <= 6; x++) for (int z = -8; z <= -2; z++) set(l, c.offset(x, 0, z), b(Blocks.STRIPPED_BAMBOO_BLOCK));
        for (int x = -3; x <= 3; x++) for (int z = -6; z <= -4; z++) set(l, c.offset(x, 1, z), slab(Blocks.DARK_OAK_SLAB, false));
        set(l, c.offset(-1, 2, -5), b(Blocks.DECORATED_POT));                          // the teapot
        for (int x : new int[]{-2, 1, 2}) set(l, c.offset(x, 2, -5), b(Blocks.FLOWER_POT));
        for (int[] p : new int[][]{{-5, -5}, {5, -5}, {0, -2}}) set(l, c.offset(p[0], 1, p[1]), b(Blocks.RED_CARPET));
        // the vase of blossom; the lamp on its cabinet; the lattice-backed chair
        set(l, c.offset(10, 1, -10), b(Blocks.BLACK_GLAZED_TERRACOTTA));
        set(l, c.offset(10, 2, -10), leaves(Blocks.CHERRY_LEAVES));
        set(l, c.offset(10, 3, -10), leaves(Blocks.CHERRY_LEAVES));
        set(l, c.offset(-20, 1, -12), b(Blocks.BARREL).setValue(BarrelBlock.FACING, Direction.EAST));
        set(l, c.offset(-20, 2, -12), b(Blocks.OCHRE_FROGLIGHT));
        set(l, c.offset(19, 1, -8), stair(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
        fill(l, c, 20, 1, -8, 20, 3, -8, b(Blocks.DARK_OAK_TRAPDOOR));
    }

    // ------------------------------------------------------------------ Lexy's mom's house

    /**
     * Lexy's mom's kitchen: red-orange walls, a dark ceiling with little round lights and an orange shade over the table,
     * a black tiled floor, a pale tiled wall behind the orange cupboards and counter with the sink, the steel fridge, the
     * oven and its hood, a shelf with two plants, knives on a rack; tall windows onto the city at sunset, a dark door on
     * the left, a mirror on the right, a hanging plant, and the table with its checked cloth and two chairs.
     */
    static void lexyMomHouse(ServerLevel l, BlockPos c, RandomSource r) {
        int x0 = -11, x1 = 11, zb = -10, zf = 9, h = 8;
        room(l, c, x0, x1, zb, zf, h, b(Blocks.BLACKSTONE), b(Blocks.RED_TERRACOTTA), b(Blocks.BLACK_CONCRETE), b(Blocks.GRAY_CONCRETE));
        for (int x = x0 + 1; x < x1; x++) for (int z = zb + 1; z < zf; z++) set(l, c.offset(x, 0, z), b(((x + z) & 1) == 0 ? Blocks.POLISHED_BLACKSTONE : Blocks.DEEPSLATE_TILES));
        for (int[] p : new int[][]{{-6, -4}, {6, -4}, {-6, 4}, {6, 4}, {-6, 0}, {6, 0}}) set(l, c.offset(p[0], h + 1, p[1]), b(Blocks.SEA_LANTERN));
        // the back wall: pale tiles, the cupboards up top, the counter with its sink below
        fill(l, c, -6, 1, zb, 6, 7, zb, b(Blocks.WHITE_TERRACOTTA));
        for (int x = -6; x <= 3; x++) set(l, c.offset(x, 1, zb + 1), b(Blocks.BARREL).setValue(BarrelBlock.FACING, Direction.SOUTH));
        fill(l, c, -6, 2, zb + 1, 3, 2, zb + 1, slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        set(l, c.offset(-4, 2, zb + 1), b(Blocks.CAULDRON));                           // the sink
        fill(l, c, -3, 5, zb + 1, 1, 6, zb + 1, b(Blocks.ORANGE_TERRACOTTA));          // the cupboards
        fill(l, c, 2, 4, zb + 1, 3, 4, zb + 1, slab(Blocks.SPRUCE_SLAB, true));        // the shelf with its plants
        set(l, c.offset(2, 5, zb + 1), b(Blocks.POTTED_FERN)); set(l, c.offset(3, 5, zb + 1), b(Blocks.POTTED_RED_TULIP));
        set(l, c.offset(-1, 2, zb + 1), b(Blocks.FLOWER_POT));                         // (the pot on the counter)
        // the steel fridge on the left, the oven and its hood on the right, the knives
        fill(l, c, -9, 1, zb + 1, -8, 5, zb + 1, b(Blocks.IRON_BLOCK));
        fill(l, c, 4, 1, zb + 1, 5, 1, zb + 1, facing(Blocks.BLAST_FURNACE, Direction.SOUTH));
        fill(l, c, 4, 2, zb + 1, 5, 2, zb + 1, slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        fill(l, c, 4, 5, zb + 1, 5, 6, zb + 1, b(Blocks.POLISHED_BLACKSTONE));
        fill(l, c, 4, 4, zb + 1, 5, 4, zb + 1, slab(Blocks.POLISHED_BLACKSTONE_SLAB, true));
        set(l, c.offset(6, 4, zb + 1), b(Blocks.CHAIN));
        // the tall windows onto the city, both sides; the dark door; the mirror
        for (int s : new int[]{-1, 1}) {
            int wx = s < 0 ? x0 : x1;
            fill(l, c, wx, 1, -6, wx, 7, -1, b(Blocks.LIGHT_BLUE_STAINED_GLASS));
            fill(l, c, wx + s, 1, -6, wx + s, 7, -1, b(Blocks.WHITE_CONCRETE));
            for (int y : new int[]{3, 5}) fill(l, c, wx, y, -6, wx, y, -1, b(Blocks.BLACK_CONCRETE));
        }
        fill(l, c, x0, 1, 2, x0, 4, 4, b(Blocks.BLACK_CONCRETE));
        fill(l, c, x0 + 1, 1, 3, x0 + 1, 3, 3, b(Blocks.GRAY_CONCRETE));               // (the door's frosted panel)
        fill(l, c, x1, 2, 2, x1, 5, 4, b(Blocks.BLACK_CONCRETE));
        fill(l, c, x1 - 1, 3, 3, x1 - 1, 4, 3, b(Blocks.WHITE_STAINED_GLASS));
        // the table with its checked cloth, the two chairs with their striped cushions, the orange shade over it
        fill(l, c, -2, 1, 1, 2, 1, 3, b(Blocks.SPRUCE_FENCE));
        fill(l, c, -1, 1, 1, 1, 1, 3, b(Blocks.AIR));
        fill(l, c, -2, 2, 1, 2, 2, 3, slab(Blocks.SPRUCE_SLAB, false));
        for (int x = -1; x <= 1; x++) for (int z = 1; z <= 3; z++) set(l, c.offset(x, 3, z), b(((x + z) & 1) == 0 ? Blocks.WHITE_CARPET : Blocks.PINK_CARPET));
        set(l, c.offset(-4, 1, 2), stair(Blocks.DARK_OAK_STAIRS, Direction.WEST, false)); set(l, c.offset(-4, 2, 2), b(Blocks.ORANGE_CARPET));
        set(l, c.offset(4, 1, 2), stair(Blocks.DARK_OAK_STAIRS, Direction.EAST, false)); set(l, c.offset(4, 2, 2), b(Blocks.ORANGE_CARPET));
        set(l, c.offset(0, h, 2), b(Blocks.CHAIN));
        set(l, c.offset(0, h - 1, 2), b(Blocks.ORANGE_STAINED_GLASS));
        set(l, c.offset(0, h - 2, 2), b(Blocks.OCHRE_FROGLIGHT));
        // the hanging plant
        set(l, c.offset(8, h, -2), b(Blocks.CHAIN)); set(l, c.offset(8, h - 1, -2), b(Blocks.FLOWER_POT));
        set(l, c.offset(8, h - 2, -2), leaves(Blocks.AZALEA_LEAVES));
    }

    // ------------------------------------------------------------------ Doctor Sku's office

    /**
     * Doctor Sku's office in the palace (where he treats the King): lilac walls, a glossy pink floor, long ceiling lights,
     * a teal examination couch with a stool, charts on the wall (a body, a skull), the wall phone, the white desk with
     * its computer, pens and a bottle, a chair either side, a teal cabinet with the sink, soap and towels over it, a plant,
     * a bin, and the teal cupboards up on the wall with pill bottles. Room to fight in.
     */
    static void docOffice(ServerLevel l, BlockPos c, RandomSource r) {
        int x0 = -21, x1 = 21, zb = -16, zf = 14, h = 9;
        room(l, c, x0, x1, zb, zf, h, b(Blocks.PINK_CONCRETE), b(Blocks.PURPLE_TERRACOTTA), b(Blocks.MAGENTA_TERRACOTTA), b(Blocks.LIGHT_BLUE_TERRACOTTA));
        for (int x = x0 + 1; x < x1; x++) for (int z = zb + 1; z < zf; z++) if (((x + z) & 3) == 0) set(l, c.offset(x, 0, z), b(Blocks.PINK_GLAZED_TERRACOTTA));
        for (int x : new int[]{-12, 0, 12}) for (int z : new int[]{-8, 4}) {          // the long ceiling lights
            fill(l, c, x - 3, h, z, x + 3, h, z, b(Blocks.WHITE_STAINED_GLASS));
            fill(l, c, x - 3, h + 1, z, x + 3, h + 1, z, b(Blocks.SEA_LANTERN));
        }
        // the examination couch and its stool, on the left
        fill(l, c, -18, 1, zb + 2, -12, 1, zb + 2, b(Blocks.IRON_BARS));
        fill(l, c, -18, 2, zb + 2, -12, 2, zb + 2, b(Blocks.CYAN_WOOL));
        set(l, c.offset(-11, 2, zb + 2), stair(Blocks.WARPED_STAIRS, Direction.EAST, false));
        set(l, c.offset(-17, 1, zb + 4), b(Blocks.IRON_BARS)); set(l, c.offset(-17, 2, zb + 4), b(Blocks.CYAN_CARPET));
        // the charts and the wall phone
        fill(l, c, -14, 4, zb + 1, -12, 7, zb + 1, b(Blocks.WHITE_CONCRETE));
        fill(l, c, -13, 5, zb + 1, -13, 6, zb + 1, b(Blocks.PINK_TERRACOTTA));         // (the body on it)
        fill(l, c, -8, 5, zb + 1, -6, 7, zb + 1, b(Blocks.WHITE_CONCRETE));
        set(l, c.offset(-7, 6, zb + 1), b(Blocks.BONE_BLOCK));                          // (the skull)
        set(l, c.offset(-19, 4, zb + 1), b(Blocks.POLISHED_BLACKSTONE));
        set(l, c.offset(-19, 3, zb + 1), b(Blocks.CHAIN));
        // the white desk with its computer, pens and a bottle; a chair either side
        fill(l, c, -3, 1, zb + 3, 3, 1, zb + 3, b(Blocks.WHITE_CONCRETE));
        fill(l, c, -2, 1, zb + 3, 2, 1, zb + 3, b(Blocks.AIR));
        fill(l, c, -3, 2, zb + 3, 3, 2, zb + 3, slab(Blocks.QUARTZ_SLAB, false));
        set(l, c.offset(1, 3, zb + 3), b(Blocks.BLACK_CONCRETE));
        set(l, c.offset(1, 4, zb + 3), b(Blocks.LIGHT_BLUE_STAINED_GLASS));
        set(l, c.offset(-1, 3, zb + 3), b(Blocks.FLOWER_POT)); set(l, c.offset(-2, 3, zb + 3), b(Blocks.RED_CANDLE));
        set(l, c.offset(-5, 1, zb + 3), stair(Blocks.QUARTZ_STAIRS, Direction.WEST, false));
        set(l, c.offset(5, 1, zb + 3), stair(Blocks.WARPED_STAIRS, Direction.EAST, false));
        // the teal cabinet with the sink, soap and towels over it; the plant; the bin
        fill(l, c, 12, 1, zb + 1, 15, 1, zb + 1, b(Blocks.BARREL).setValue(BarrelBlock.FACING, Direction.SOUTH));
        fill(l, c, 12, 2, zb + 1, 15, 2, zb + 1, b(Blocks.CYAN_TERRACOTTA));
        set(l, c.offset(13, 3, zb + 1), b(Blocks.CAULDRON));
        set(l, c.offset(13, 5, zb + 1), b(Blocks.WHITE_CONCRETE)); set(l, c.offset(15, 5, zb + 1), b(Blocks.WHITE_CONCRETE));
        set(l, c.offset(10, 1, zb + 1), b(Blocks.POTTED_FERN));
        set(l, c.offset(17, 1, zb + 1), b(Blocks.WHITE_CONCRETE)); set(l, c.offset(17, 2, zb + 1), slab(Blocks.WARPED_SLAB, false));
        // the cupboards up on the wall, pills in the open one
        fill(l, c, 9, 6, zb + 1, 17, 7, zb + 1, b(Blocks.CYAN_TERRACOTTA));
        fill(l, c, 12, 6, zb + 1, 13, 7, zb + 1, b(Blocks.AIR));
        set(l, c.offset(12, 6, zb + 1), b(Blocks.ORANGE_CANDLE)); set(l, c.offset(13, 6, zb + 1), b(Blocks.ORANGE_CANDLE).setValue(CandleBlock.CANDLES, 2));
        set(l, c.offset(12, 7, zb + 1), b(Blocks.WHITE_CARPET)); set(l, c.offset(13, 7, zb + 1), b(Blocks.WHITE_CARPET));
        // the King's sickbed, by the right wall (he's treated here)
        bed(l, c, 19, 0, Blocks.LIGHT_BLUE_BED, Direction.EAST);
        bed(l, c, 19, 1, Blocks.LIGHT_BLUE_BED, Direction.EAST);
        set(l, c.offset(19, 1, -2), b(Blocks.IRON_BARS)); set(l, c.offset(19, 2, -2), b(Blocks.LIGHT_BLUE_STAINED_GLASS));   // (a drip stand)
    }

    // ------------------------------------------------------------------ Rhalix's room (and after the fight)

    /**
     * King Rhalix's bedroom in the palace: lilac patterned walls, a pink ceiling, white columns with gold rings, a crystal
     * chandelier, the white-and-gold bed with its crown headboard, purple bolsters and cover under a sheer canopy, gold
     * wall lamps either side, a purple throne-like armchair, little gold tables, an oval gold mirror, tall urns of red
     * roses, the tall window with gold curtains, and the purple-and-gold rug. Broken (after the fight with Doctor Sku):
     * the walls torn open, cracks in the ceiling, cobwebs, the chandelier hanging askew, a cracked mirror and urn, roses
     * on the floor, the curtains ripped.
     */
    static void rhalixRoom(ServerLevel l, BlockPos c, RandomSource r, boolean broken) {
        int x0 = -21, x1 = 21, zb = -15, zf = 14, h = 11;
        room(l, c, x0, x1, zb, zf, h, b(Blocks.PINK_TERRACOTTA), b(Blocks.PURPLE_TERRACOTTA), b(Blocks.SMOOTH_QUARTZ), b(Blocks.PINK_CONCRETE));
        for (int x = x0; x <= x1; x++) for (int z = zb; z <= zf; z++) {
            if ((x == x0 || x == x1 || z == zb || z == zf) && ((x + z) & 3) == 0) for (int y = 3; y <= h - 1; y += 3) set(l, c.offset(x, y, z), b(Blocks.MAGENTA_GLAZED_TERRACOTTA));   // (the wallpaper's pattern)
            if (x == x0 || x == x1 || z == zb || z == zf) set(l, c.offset(x, h, z), b(Blocks.SMOOTH_QUARTZ));
        }
        fill(l, c, -1, 1, zf, 1, 3, zf, b(Blocks.AIR));
        for (int x = -8; x <= 8; x++) for (int z = -10; z <= 4; z++)                 // the rug
            set(l, c.offset(x, 1, z), b(Math.abs(x) == 8 || z == -10 || z == 4 ? Blocks.YELLOW_CARPET : (x + z) % 5 == 0 ? Blocks.MAGENTA_CARPET : Blocks.PURPLE_CARPET));
        // the white columns with gold rings
        for (int[] p : new int[][]{{-12, zb + 1}, {12, zb + 1}, {x0 + 1, 0}, {x1 - 1, 0}}) for (int y = 1; y <= h - 1; y++)
            set(l, c.offset(p[0], y, p[1]), b(y == 2 || y == h - 2 ? Blocks.GOLD_BLOCK : y == h - 1 ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.QUARTZ_PILLAR));
        // the bed: white and gold, its round crown headboard, purple bolsters and cover; the sheer canopy over it
        for (int x = -2; x <= 2; x++) for (int z = zb + 1; z <= zb + 6; z++) set(l, c.offset(x, 1, z), b(Blocks.AIR));
        for (int x = -1; x <= 1; x++) { bed(l, c, x, zb + 2, Blocks.WHITE_BED, Direction.NORTH); }
        fill(l, c, -2, 1, zb + 1, 2, 3, zb + 1, b(Blocks.SMOOTH_QUARTZ));
        set(l, c.offset(0, 4, zb + 1), b(Blocks.GOLD_BLOCK)); set(l, c.offset(0, 5, zb + 1), b(Blocks.SMOOTH_QUARTZ));
        set(l, c.offset(-1, 4, zb + 1), b(Blocks.SMOOTH_QUARTZ)); set(l, c.offset(1, 4, zb + 1), b(Blocks.SMOOTH_QUARTZ));
        for (int x = -2; x <= 2; x += 4) set(l, c.offset(x, 1, zb + 2), b(Blocks.PURPLE_WOOL));   // the bolsters
        for (int x = -1; x <= 1; x++) set(l, c.offset(x, 1, zb + 4), b(Blocks.PURPLE_CARPET));
        for (int x = -6; x <= 6; x++) for (int y = 6; y <= 9; y++) {                  // the canopy, swept up to the ceiling
            int dz = Math.abs(x) <= 2 ? 0 : 1;
            if (y >= 9 - Math.abs(x) / 2) set(l, c.offset(x, y, zb + 1 + dz), b(Blocks.WHITE_STAINED_GLASS));
        }
        // gold wall lamps either side of the bed; little gold tables
        for (int x : new int[]{-6, 6}) { set(l, c.offset(x, 4, zb + 1), b(Blocks.GOLD_BLOCK)); set(l, c.offset(x, 5, zb + 1), b(broken ? Blocks.CHAIN : Blocks.LANTERN)); }
        for (int x : new int[]{-8, 6}) { set(l, c.offset(x, 1, zb + 2), b(Blocks.QUARTZ_PILLAR)); set(l, c.offset(x, 2, zb + 2), slab(Blocks.SMOOTH_QUARTZ_SLAB, false)); }
        set(l, c.offset(-8, 3, zb + 2), b(Blocks.PURPLE_CARPET));
        // the purple armchair; the oval gold mirror on the left wall
        set(l, c.offset(-14, 1, -6), stair(Blocks.PURPUR_STAIRS, Direction.WEST, false));
        set(l, c.offset(-15, 1, -6), b(Blocks.PURPLE_WOOL)); set(l, c.offset(-15, 2, -6), b(Blocks.PURPLE_WOOL));
        set(l, c.offset(-14, 1, -7), b(Blocks.GOLD_BLOCK)); set(l, c.offset(-14, 1, -5), b(Blocks.GOLD_BLOCK));
        for (int z = -4; z <= -1; z++) for (int y = 4; y <= 7; y++) {
            boolean rim = z == -4 || z == -1 || y == 4 || y == 7;
            set(l, c.offset(x0 + 1, y, z), b(rim ? Blocks.GOLD_BLOCK : broken && (y + z) % 2 == 0 ? Blocks.GRAY_STAINED_GLASS : Blocks.WHITE_STAINED_GLASS));
        }
        // the tall urns of red roses (one cracked, its roses on the floor, if it's broken)
        for (int[] p : new int[][]{{x0 + 2, 9}, {x1 - 2, 9}}) {
            set(l, c.offset(p[0], 1, p[1]), b(Blocks.QUARTZ_PILLAR));
            set(l, c.offset(p[0], 2, p[1]), b(broken && p[0] < 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.WHITE_GLAZED_TERRACOTTA));
            set(l, c.offset(p[0], 3, p[1]), b(Blocks.ROSE_BUSH).setValue(DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
            set(l, c.offset(p[0], 4, p[1]), b(Blocks.ROSE_BUSH).setValue(DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        }
        if (broken) set(l, c.offset(x0 + 3, 1, 11), b(Blocks.POPPY));
        // the tall window with its gold curtains, on the right wall
        fill(l, c, x1, 2, -8, x1, 9, -2, b(Blocks.PINK_STAINED_GLASS));
        fill(l, c, x1 + 1, 2, -8, x1 + 1, 9, -2, b(Blocks.WHITE_CONCRETE));
        for (int z : new int[]{-10, -9, -1, 0}) for (int y = 2; y <= 10; y++) if (!broken || z == -10 || z == 0 || y > 5 + (z & 1) * 2) set(l, c.offset(x1 - 1, y, z), b(Blocks.YELLOW_WOOL));
        fill(l, c, x1 - 1, 10, -8, x1 - 1, 10, -2, b(Blocks.YELLOW_WOOL));
        // the crystal chandelier
        set(l, c.offset(0, h, -2), b(Blocks.GOLD_BLOCK));
        set(l, c.offset(0, h - 1, -2), b(Blocks.CHAIN));
        int tilt = broken ? 1 : 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) set(l, c.offset(dx + tilt, h - 2 - (broken && dx == 1 ? 1 : 0), -2 + dz), b(dx == 0 && dz == 0 ? Blocks.GLOWSTONE : Blocks.END_ROD));
        if (broken) {
            // torn wallpaper, cracks in the ceiling, cobwebs
            for (int i = 0; i < 40; i++) {
                boolean side = r.nextBoolean();
                int x = side ? (r.nextBoolean() ? x0 : x1) : -15 + r.nextInt(31), z = side ? -12 + r.nextInt(24) : zb, y = 3 + r.nextInt(h - 4);
                set(l, c.offset(x, y, z), b(r.nextBoolean() ? Blocks.BROWN_TERRACOTTA : Blocks.LIGHT_GRAY_TERRACOTTA));
            }
            for (int i = 0; i < 18; i++) set(l, c.offset(-14 + r.nextInt(28), h + 1, -12 + r.nextInt(24)), b(Blocks.GRAY_CONCRETE));
            for (int[] p : new int[][]{{x0 + 1, 2, zb + 1}, {x1 - 1, h - 1, zb + 1}, {-7, 3, zb + 1}, {7, 4, zb + 1}, {x1 - 1, h - 1, 10}, {-14, 1, -7}})
                set(l, c.offset(p[0], p[1], p[2]), b(Blocks.COBWEB));
            for (int x = -2; x <= 2; x++) set(l, c.offset(x, 1, zb + 5), b(Blocks.PURPLE_CARPET));   // (the cover dragged off)
        }
    }

    // ------------------------------------------------------------------ the Skylander auction

    /**
     * The Cyber Auction's club, down on the ground levels: a dark navy round room, glowing pink pillars, a cyan neon ring
     * round the ceiling and laser lines on the walls, a mirror ball, the round stage in the middle where they sell the
     * Skylanders, the bar with its stools between two speakers, a curved couch and a glass table, the DJ booth - and
     * backstage, behind the bar, the cages.
     */
    static void auctionClub(ServerLevel l, BlockPos c, RandomSource r) {
        int R = 21, h = 12;
        for (int x = -R - 1; x <= R + 1; x++) for (int z = -R - 1; z <= R + 1; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > R + 1) continue;
            set(l, c.offset(x, 0, z), b(Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0 ? Blocks.MAGENTA_STAINED_GLASS : Blocks.PURPLE_CONCRETE));
            set(l, c.offset(x, -1, z), b(Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0 ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.BLACK_CONCRETE));
            set(l, c.offset(x, h + 1, z), b(Blocks.BLUE_CONCRETE));
            for (int y = 1; y <= h; y++) set(l, c.offset(x, y, z), d > R ? b(Blocks.BLUE_CONCRETE) : b(Blocks.AIR));
            if (d > R && d <= R + 1) {
                set(l, c.offset(x, h - 1, z), b(Blocks.LIGHT_BLUE_STAINED_GLASS));        // the neon ring
                if (Math.floorMod(x * 3 + z * 7, 11) == 0) for (int y = 2; y <= 9; y++) set(l, c.offset(x, y, z), b(Blocks.LIGHT_BLUE_STAINED_GLASS));   // laser lines
            }
            if (d > R - 2 && d <= R) set(l, c.offset(x, h, z), b(Blocks.SEA_LANTERN));
        }
        fill(l, c, -1, 1, R, 1, 3, R + 1, b(Blocks.AIR));                                // the way in
        // the glowing pink pillars
        for (int[] p : new int[][]{{-11, -9}, {-5, -13}, {5, -13}, {11, -9}}) for (int y = 1; y <= h; y++) set(l, c.offset(p[0], y, p[1]), b(y % 3 == 0 ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.PINK_STAINED_GLASS));
        // the round stage in the middle, lit round its edge
        for (int x = -7; x <= 7; x++) for (int z = -10; z <= 0; z++) {
            double d = Math.sqrt(x * x + (z + 5) * (z + 5) * 1.6);
            if (d <= 7) set(l, c.offset(x, 1, z), d > 6.2 ? b(Blocks.LIGHT_BLUE_STAINED_GLASS) : b(Blocks.PINK_CONCRETE));
        }
        // the mirror ball over it
        set(l, c.offset(0, h, -5), b(Blocks.CHAIN)); set(l, c.offset(0, h - 1, -5), b(Blocks.CHAIN));
        fill(l, c, 0, h - 3, -5, 1, h - 2, -4, b(Blocks.LIGHT_BLUE_STAINED_GLASS));
        // the bar with its stools, between two speakers
        fill(l, c, -4, 1, -16, 4, 1, -16, b(Blocks.CYAN_TERRACOTTA));
        fill(l, c, -4, 2, -16, 4, 2, -16, slab(Blocks.PRISMARINE_BRICK_SLAB, false));
        for (int x = -3; x <= 3; x += 3) { set(l, c.offset(x, 1, -14), b(Blocks.IRON_BARS)); set(l, c.offset(x, 2, -14), b(Blocks.CYAN_CARPET)); }
        for (int x : new int[]{-2, 2}) set(l, c.offset(x, 3, -16), b(Blocks.PINK_STAINED_GLASS));
        for (int x : new int[]{-7, 7}) { fill(l, c, x, 1, -15, x, 3, -15, b(Blocks.BLACK_CONCRETE)); set(l, c.offset(x, 2, -14), b(Blocks.NOTE_BLOCK)); }
        // backstage: the cages, behind the bar
        for (int x = -6; x <= 6; x++) for (int y = 1; y <= 4; y++) set(l, c.offset(x, y, -18), b(Math.floorMod(x, 3) == 0 ? Blocks.IRON_BARS : y == 4 ? Blocks.IRON_BLOCK : Blocks.AIR));
        fill(l, c, -6, 1, -19, 6, 4, -19, b(Blocks.IRON_BARS));
        // the curved couch and its glass table; the DJ booth
        for (int i = -3; i <= 3; i++) set(l, c.offset(-14 + i / 2, 1, 8 + i), stair(Blocks.WARPED_STAIRS, Direction.WEST, false));
        set(l, c.offset(-11, 1, 8), b(Blocks.IRON_BARS)); set(l, c.offset(-11, 2, 8), b(Blocks.LIGHT_BLUE_STAINED_GLASS));
        set(l, c.offset(-11, 3, 8), b(Blocks.PINK_CANDLE));
        fill(l, c, 12, 1, 5, 14, 1, 7, b(Blocks.LIGHT_BLUE_STAINED_GLASS));
        fill(l, c, 12, 2, 5, 14, 2, 7, slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        set(l, c.offset(13, 3, 6), b(Blocks.BLACK_CONCRETE)); set(l, c.offset(13, 4, 6), b(Blocks.BLUE_STAINED_GLASS));
        set(l, c.offset(12, 3, 7), b(Blocks.JUKEBOX));
    }

    // ------------------------------------------------------------------ Kyle's old home (Year 85)

    /**
     * Kyle's home in the past (Year 85, Aurora's underclass city): peeling cream walls, holes in the ceiling, a worn wooden
     * floor with scraps of paper, a long scratched table with four chairs and one mug on a doily, an old green couch under
     * the window with its torn blue curtains (the city outside), a boxy TV on its stand, a dusty bookcase, two doors.
     */
    static void kyleHome(ServerLevel l, BlockPos c, RandomSource r) {
        int x0 = -11, x1 = 11, zb = -10, zf = 9, h = 7;
        room(l, c, x0, x1, zb, zf, h, b(Blocks.STRIPPED_SPRUCE_LOG), b(Blocks.WHITE_TERRACOTTA), b(Blocks.SPRUCE_PLANKS), b(Blocks.BIRCH_PLANKS));
        for (int x = x0 + 1; x < x1; x++) for (int z = zb + 1; z < zf; z++) set(l, c.offset(x, 0, z), b(r.nextInt(5) == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS));
        for (int i = 0; i < 30; i++) {                                                  // the peeling walls
            boolean side = r.nextBoolean();
            int x = side ? (r.nextBoolean() ? x0 : x1) : x0 + 1 + r.nextInt(x1 - x0 - 1), z = side ? zb + 1 + r.nextInt(zf - zb - 1) : zb;
            set(l, c.offset(x, 2 + r.nextInt(h - 2), z), b(r.nextBoolean() ? Blocks.BROWN_TERRACOTTA : Blocks.LIGHT_GRAY_TERRACOTTA));
        }
        for (int i = 0; i < 5; i++) set(l, c.offset(-8 + r.nextInt(16), h + 1, -8 + r.nextInt(14)), b(Blocks.AIR));   // (holes in the ceiling)
        for (int i = 0; i < 6; i++) set(l, c.offset(-9 + r.nextInt(18), 1, -7 + r.nextInt(14)), b(r.nextBoolean() ? Blocks.WHITE_CARPET : Blocks.LIGHT_GRAY_CARPET));   // (scraps on the floor)
        // the window with its torn blue curtains, the couch under it
        fill(l, c, -3, 3, zb, 2, 5, zb, b(Blocks.GLASS));
        fill(l, c, -3, 3, zb - 1, 2, 5, zb - 1, b(Blocks.AIR));
        for (int x : new int[]{-4, 3}) fill(l, c, x, 2 + (x > 0 ? 1 : 0), zb + 1, x, 6, zb + 1, b(Blocks.LIGHT_BLUE_WOOL));
        for (int x = -4; x <= 2; x++) {
            set(l, c.offset(x, 1, zb + 1), stair(Blocks.MOSSY_STONE_BRICK_STAIRS, Direction.SOUTH, false));
            set(l, c.offset(x, 2, zb + 1), b(Blocks.GREEN_TERRACOTTA));
        }
        for (int x : new int[]{-5, 3}) set(l, c.offset(x, 1, zb + 1), b(Blocks.GREEN_TERRACOTTA));
        // the long table, four chairs, the mug on its doily
        fill(l, c, -3, 1, -2, 2, 1, 2, b(Blocks.SPRUCE_FENCE));
        fill(l, c, -2, 1, -2, 1, 1, 2, b(Blocks.AIR));
        fill(l, c, -2, 1, -1, 1, 1, 1, b(Blocks.AIR));
        fill(l, c, -3, 2, -2, 2, 2, 2, slab(Blocks.DARK_OAK_SLAB, false));
        set(l, c.offset(0, 3, 0), b(Blocks.WHITE_CARPET));
        set(l, c.offset(0, 3, -1), b(Blocks.FLOWER_POT));                               // (the mug)
        for (int z : new int[]{-1, 1}) {
            set(l, c.offset(-4, 1, z), stair(Blocks.SPRUCE_STAIRS, Direction.WEST, false));
            set(l, c.offset(3, 1, z), stair(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
        }
        // the boxy TV on its stand, the dusty bookcase, the doors
        fill(l, c, 6, 1, zb + 1, 8, 1, zb + 1, b(Blocks.DARK_OAK_PLANKS));
        fill(l, c, 6, 2, zb + 1, 7, 3, zb + 1, b(Blocks.BLACK_CONCRETE));
        set(l, c.offset(6, 2, zb + 2), b(Blocks.GRAY_STAINED_GLASS));
        fill(l, c, x1 - 1, 1, -6, x1 - 1, 4, -4, b(Blocks.BOOKSHELF));
        set(l, c.offset(x1 - 1, 4, -5), b(Blocks.COBWEB));
        fill(l, c, x0, 1, -3, x0, 3, -2, b(Blocks.AIR));                                // (the open doorway on the left)
        fill(l, c, x0 - 1, 1, -3, x0 - 1, 3, -2, b(Blocks.BLACK_CONCRETE));
        fill(l, c, x1, 1, 3, x1, 3, 4, b(Blocks.SPRUCE_PLANKS));                          // (the old door on the right)
        set(l, c.offset(-9, 5, zb + 1), b(Blocks.GREEN_GLAZED_TERRACOTTA));             // (the painting)
        set(l, c.offset(0, h, 0), b(Blocks.CHAIN)); set(l, c.offset(0, h - 1, 0), b(Blocks.LANTERN));
    }

    // ------------------------------------------------------------------ Ava and Persephone's school

    /**
     * Ava and Persephone's classroom in Aurora (Year 90), at sunset: a warm wooden floor, rows of wooden desks and chairs,
     * the green chalkboard with cork boards either side, a clock and two framed mottos, the teacher's desk, lockers and a
     * shelf of files, a TV on a bookcase, tall windows with pink curtains and the sun coming through, the sliding doors.
     */
    static void avaSchool(ServerLevel l, BlockPos c, RandomSource r) {
        int x0 = -12, x1 = 12, zb = -11, zf = 10, h = 8;
        room(l, c, x0, x1, zb, zf, h, b(Blocks.STRIPPED_OAK_LOG), b(Blocks.WHITE_TERRACOTTA), b(Blocks.SPRUCE_PLANKS), b(Blocks.WHITE_CONCRETE));
        for (int x = x0 + 1; x < x1; x++) for (int z = zb + 1; z < zf; z++) set(l, c.offset(x, 0, z), b(Blocks.STRIPPED_OAK_LOG).setValue(RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.Z));
        for (int x = -6; x <= 6; x += 6) fill(l, c, x - 2, h + 1, -6, x + 2, h + 1, -6, b(Blocks.SEA_LANTERN));   // (the long lights)
        // the chalkboard, the cork boards either side, the clock and the two mottos above
        fill(l, c, -5, 2, zb + 1, 5, 2, zb + 1, b(Blocks.SPRUCE_PLANKS));
        fill(l, c, -4, 3, zb + 1, 4, 5, zb + 1, b(Blocks.GREEN_TERRACOTTA));
        for (int s : new int[]{-1, 1}) {
            fill(l, c, s * 6, 3, zb + 1, s * 7, 5, zb + 1, b(Blocks.ORANGE_TERRACOTTA));
            set(l, c.offset(s * 7, 4, zb + 1), b(Blocks.WHITE_CONCRETE));
        }
        set(l, c.offset(-4, 7, zb + 1), b(Blocks.WHITE_GLAZED_TERRACOTTA));             // the clock
        set(l, c.offset(-1, 7, zb + 1), b(Blocks.WHITE_CONCRETE)); set(l, c.offset(2, 7, zb + 1), b(Blocks.WHITE_CONCRETE));
        // the teacher's desk; the lockers and file shelf; the TV on its bookcase
        fill(l, c, -1, 1, zb + 3, 1, 1, zb + 3, b(Blocks.OAK_PLANKS));
        fill(l, c, -1, 2, zb + 3, 1, 2, zb + 3, slab(Blocks.OAK_SLAB, false));
        fill(l, c, -10, 1, zb + 1, -9, 3, zb + 1, b(Blocks.YELLOW_TERRACOTTA));
        fill(l, c, -8, 1, zb + 1, -7, 1, zb + 1, b(Blocks.WHITE_CONCRETE));
        set(l, c.offset(-8, 2, zb + 1), b(Blocks.CHISELED_BOOKSHELF)); set(l, c.offset(-7, 2, zb + 1), b(Blocks.CHISELED_BOOKSHELF));
        fill(l, c, 8, 1, zb + 1, 10, 2, zb + 1, b(Blocks.BOOKSHELF));
        fill(l, c, 8, 3, zb + 1, 9, 4, zb + 1, b(Blocks.BLACK_CONCRETE));
        // rows of desks and chairs
        for (int x = -9; x <= 9; x += 3) for (int z = -5; z <= 7; z += 3) {
            if (Math.abs(x) == 0 && z > 4) continue;
            set(l, c.offset(x, 1, z), b(Blocks.IRON_BARS));
            set(l, c.offset(x, 2, z), slab(Blocks.OAK_SLAB, false));
            set(l, c.offset(x, 1, z + 1), stair(Blocks.OAK_STAIRS, Direction.SOUTH, false));
        }
        // the tall windows on the left with pink curtains, the sun coming in; the sliding doors on the right
        fill(l, c, x0, 2, -9, x0, 7, 6, b(Blocks.ORANGE_STAINED_GLASS));
        fill(l, c, x0 - 1, 2, -9, x0 - 1, 7, 6, b(Blocks.OCHRE_FROGLIGHT));
        for (int z = -9; z <= 6; z += 5) fill(l, c, x0, 2, z, x0, 7, z, b(Blocks.WHITE_CONCRETE));
        for (int z : new int[]{-10, 7}) fill(l, c, x0 + 1, 2, z, x0 + 1, 7, z, b(Blocks.PINK_WOOL));
        fill(l, c, x1, 1, -2, x1, 4, 3, b(Blocks.OAK_PLANKS));
        fill(l, c, x1, 2, -1, x1, 3, 0, b(Blocks.GLASS)); fill(l, c, x1, 2, 2, x1, 3, 2, b(Blocks.GLASS));
        fill(l, c, x1, 6, -2, x1, 7, 3, b(Blocks.GLASS));
    }

    // ------------------------------------------------------------------ Freedom Fighters Recarnet

    /**
     * Komatsu Norio's Disco Dojo (from the script - no picture yet): a dark club with purple walls and neon strips, a
     * light-up dance floor of coloured squares, a mirror ball, the DJ booth on a stage with speaker stacks either side,
     * the row of treadmills along the side wall (the end one broken - Netsu Bust), the dojo's mats, and the creed's banner.
     */
    static void discoDojo(ServerLevel l, BlockPos c, RandomSource r) {
        int x0 = -14, x1 = 14, zb = -13, zf = 12, h = 9;
        room(l, c, x0, x1, zb, zf, h, b(Blocks.BLACK_CONCRETE), b(Blocks.PURPLE_CONCRETE), b(Blocks.BLACK_CONCRETE), b(Blocks.BLACK_CONCRETE));
        for (int x = x0; x <= x1; x++) for (int z = zb; z <= zf; z++)                   // neon strips round the walls
            if (x == x0 || x == x1 || z == zb || z == zf) {
                set(l, c.offset(x, 6, z), b(Blocks.MAGENTA_STAINED_GLASS));
                set(l, c.offset(x, 2, z), b(Blocks.CYAN_STAINED_GLASS));
            }
        fill(l, c, -1, 1, zf, 1, 3, zf, b(Blocks.AIR));                                   // (the door again: the strips crossed it)
        // the dance floor: squares of colour lit from under
        Block[] glass = {Blocks.MAGENTA_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.LIME_STAINED_GLASS, Blocks.PINK_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS};
        for (int x = -7; x <= 7; x++) for (int z = -6; z <= 6; z++) {
            int cell = Math.floorDiv(x + 7, 3) * 7 + Math.floorDiv(z + 6, 3);
            set(l, c.offset(x, 0, z), b(glass[Math.floorMod(cell * 5 + 3, glass.length)]));
            set(l, c.offset(x, -1, z), b(Blocks.PEARLESCENT_FROGLIGHT));
        }
        // the mirror ball
        set(l, c.offset(0, h, 0), b(Blocks.CHAIN)); set(l, c.offset(0, h - 1, 0), b(Blocks.CHAIN));
        fill(l, c, 0, h - 3, 0, 0, h - 2, 0, b(Blocks.LIGHT_GRAY_STAINED_GLASS));
        for (int[] q : new int[][]{{-6, -5}, {6, -5}, {-6, 5}, {6, 5}}) set(l, c.offset(q[0], h + 1, q[1]), b(Blocks.SEA_LANTERN));
        // the stage at the back: the DJ booth between speaker stacks
        fill(l, c, -6, 1, zb + 1, 6, 1, zb + 3, b(Blocks.POLISHED_BLACKSTONE));
        fill(l, c, -2, 2, zb + 3, 2, 2, zb + 3, b(Blocks.BLACK_CONCRETE));
        fill(l, c, -2, 3, zb + 3, 2, 3, zb + 3, slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        set(l, c.offset(-1, 4, zb + 3), b(Blocks.JUKEBOX)); set(l, c.offset(1, 4, zb + 3), b(Blocks.NOTE_BLOCK));
        for (int s : new int[]{-1, 1}) {
            fill(l, c, s * 5, 2, zb + 1, s * 6, 5, zb + 2, b(Blocks.BLACK_CONCRETE));
            set(l, c.offset(s * 5, 3, zb + 3), b(Blocks.NOTE_BLOCK)); set(l, c.offset(s * 5, 5, zb + 3), b(Blocks.NOTE_BLOCK));
        }
        fill(l, c, -4, 7, zb + 1, 4, 7, zb + 1, b(Blocks.YELLOW_CONCRETE));                // the creed's banner
        for (int x = -4; x <= 4; x += 2) set(l, c.offset(x, 7, zb + 1), b(Blocks.ORANGE_CONCRETE));
        // the treadmills along the left wall, the last one broken (Netsu Bust)
        for (int z = -8; z <= 6; z += 3) {
            boolean broken = z == 6;
            fill(l, c, x0 + 1, 1, z, x0 + 3, 1, z + 1, b(broken ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.GRAY_CONCRETE));
            set(l, c.offset(x0 + 1, 2, z), b(Blocks.IRON_BARS)); set(l, c.offset(x0 + 1, 2, z + 1), b(Blocks.IRON_BARS));
            set(l, c.offset(x0 + 1, 3, z), b(broken ? Blocks.AIR : Blocks.LIGHT_GRAY_STAINED_GLASS));
            if (broken) set(l, c.offset(x0 + 2, 2, z + 1), b(Blocks.IRON_BARS));
        }
        // the dojo's mats on the right, a bench, the trophies
        for (int x = 9; x <= 12; x++) for (int z = -6; z <= 6; z++) set(l, c.offset(x, 1, z), b(Math.floorMod(x + z, 2) == 0 ? Blocks.RED_CARPET : Blocks.WHITE_CARPET));
        for (int z = -4; z <= 4; z++) set(l, c.offset(x1 - 1, 1, z), stair(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
        for (int z = -3; z <= 3; z += 3) set(l, c.offset(x1 - 1, 3, z), b(Blocks.GOLD_BLOCK));
        // the bar by the door
        fill(l, c, -8, 1, zf - 3, -4, 1, zf - 3, b(Blocks.PURPLE_TERRACOTTA));
        fill(l, c, -8, 2, zf - 3, -4, 2, zf - 3, slab(Blocks.QUARTZ_SLAB, false));
        for (int x = -8; x <= -4; x += 2) set(l, c.offset(x, 2, zf - 3), b(Blocks.PINK_CANDLE));
    }

    /**
     * The Gale Empire's hotel (from the script): a house outside, a luxury hotel inside - a polished marble lobby with gold
     * trim, a red carpet to the front desk, columns, chandeliers, a fountain, palms, the grand staircase up to Gale's own
     * house, and the elevator Yuri hacked (that launched the rooms into the sky).
     */
    static void galeHotel(ServerLevel l, BlockPos c, RandomSource r) {
        int x0 = -16, x1 = 16, zb = -14, zf = 13, h = 12;
        room(l, c, x0, x1, zb, zf, h, b(Blocks.SMOOTH_QUARTZ), b(Blocks.QUARTZ_BRICKS), b(Blocks.POLISHED_DEEPSLATE), b(Blocks.SMOOTH_QUARTZ));
        for (int x = x0 + 1; x < x1; x++) for (int z = zb + 1; z < zf; z++)
            set(l, c.offset(x, 0, z), b(Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0 ? Blocks.GOLD_BLOCK : (x + z) % 2 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_DIORITE));
        for (int z = zb + 3; z < zf; z++) for (int x = -1; x <= 1; x++) set(l, c.offset(x, 1, z), b(Blocks.RED_CARPET));   // the red carpet
        // the columns, gold-topped; chandeliers
        for (int x : new int[]{-9, -4, 4, 9}) for (int z : new int[]{-7, 5}) {
            for (int y = 1; y <= h; y++) set(l, c.offset(x, y, z), b(y == h ? Blocks.GOLD_BLOCK : Blocks.QUARTZ_PILLAR));
        }
        for (int[] q : new int[][]{{-6, -1}, {6, -1}, {0, 5}, {0, -8}}) {
            set(l, c.offset(q[0], h, q[1]), b(Blocks.CHAIN)); set(l, c.offset(q[0], h - 1, q[1]), b(Blocks.GOLD_BLOCK));
            for (Direction d : Direction.Plane.HORIZONTAL) set(l, c.offset(q[0] + d.getStepX(), h - 1, q[1] + d.getStepZ()), hanging(Blocks.LANTERN));
        }
        // the front desk at the back, the key wall behind it
        fill(l, c, -5, 1, zb + 3, 5, 1, zb + 3, b(Blocks.DARK_OAK_PLANKS));
        fill(l, c, -5, 2, zb + 3, 5, 2, zb + 3, slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        set(l, c.offset(-3, 3, zb + 3), b(Blocks.BELL)); set(l, c.offset(3, 3, zb + 3), b(Blocks.LECTERN));
        fill(l, c, -5, 3, zb + 1, 5, 6, zb + 1, b(Blocks.DARK_OAK_PLANKS));
        for (int x = -4; x <= 4; x += 2) for (int y = 4; y <= 5; y++) set(l, c.offset(x, y, zb + 1), b(Blocks.GOLD_BLOCK));
        fill(l, c, -3, 8, zb + 1, 3, 9, zb + 1, b(Blocks.YELLOW_CONCRETE));               // the Gale Empire's crest
        set(l, c.offset(0, 8, zb + 1), b(Blocks.BLUE_CONCRETE)); set(l, c.offset(0, 9, zb + 1), b(Blocks.BLUE_CONCRETE));
        // the fountain in the middle
        for (int x = -2; x <= 2; x++) for (int z = -3; z <= 1; z++) {
            boolean rim = Math.abs(x) == 2 || z == -3 || z == 1;
            set(l, c.offset(x, 1, z), rim ? b(Blocks.QUARTZ_BRICKS) : b(Blocks.WATER));
        }
        set(l, c.offset(0, 1, -1), b(Blocks.QUARTZ_PILLAR)); set(l, c.offset(0, 2, -1), b(Blocks.QUARTZ_PILLAR)); set(l, c.offset(0, 3, -1), b(Blocks.GOLD_BLOCK));
        for (int z = 2; z <= 3; z++) for (int x = -1; x <= 1; x++) set(l, c.offset(x, 1, z), b(Blocks.RED_CARPET));
        // the grand staircase on the right, up to Gale's house
        for (int i = 0; i < 8; i++) fill(l, c, x1 - 4, 1 + i, zf - 2 - i, x1 - 1, 1 + i, zf - 2 - i, stair(Blocks.QUARTZ_STAIRS, Direction.NORTH, false));   // (up toward the back)
        fill(l, c, x1 - 4, 8, zb + 1, x1 - 1, 8, zf - 10, b(Blocks.SMOOTH_QUARTZ));
        fill(l, c, x1 - 5, 9, zb + 1, x1 - 5, 9, zf - 2, b(Blocks.GOLD_BLOCK));
        // the elevator on the left (the hacked one): gold doors, its lit panel
        fill(l, c, x0, 1, -3, x0, 5, 3, b(Blocks.GOLD_BLOCK));
        fill(l, c, x0, 1, -1, x0, 4, 1, b(Blocks.IRON_BLOCK));
        set(l, c.offset(x0 + 1, 2, 2), b(Blocks.REDSTONE_LAMP));
        set(l, c.offset(x0 + 1, 2, 3), b(Blocks.STONE_BUTTON).setValue(ButtonBlock.FACING, Direction.EAST));
        // palms in gold pots, velvet couches
        for (int[] q : new int[][]{{-13, -10}, {-13, 9}, {10, 9}, {-7, 9}}) {
            set(l, c.offset(q[0], 1, q[1]), b(Blocks.GOLD_BLOCK));
            for (int y = 2; y <= 4; y++) set(l, c.offset(q[0], y, q[1]), b(Blocks.JUNGLE_LOG));
            for (Direction d : Direction.Plane.HORIZONTAL) set(l, c.offset(q[0] + d.getStepX(), 5, q[1] + d.getStepZ()), leaves(Blocks.JUNGLE_LEAVES));
            set(l, c.offset(q[0], 5, q[1]), leaves(Blocks.JUNGLE_LEAVES));
        }
        for (int z = 4; z <= 8; z++) set(l, c.offset(-10, 1, z), stair(Blocks.CRIMSON_STAIRS, Direction.WEST, false));
        for (int z = 4; z <= 8; z++) set(l, c.offset(-14, 1, z), stair(Blocks.CRIMSON_STAIRS, Direction.EAST, false));
        fill(l, c, -12, 1, 6, -12, 1, 6, b(Blocks.GLASS));
        // the tall windows at the front either side of the door
        for (int x : new int[]{-12, -7, 7, 12}) fill(l, c, x - 1, 3, zf, x + 1, 9, zf, b(Blocks.LIGHT_BLUE_STAINED_GLASS));
    }
}
