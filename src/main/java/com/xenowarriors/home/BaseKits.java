package com.xenowarriors.home;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.List;

/**
 * The bases a Base Kit builds (BaseKitItem), each round its Home Chest - the base's middle:
 * a Cozy Cabin, a Sky Island (up in the air, a ladder up to it), a Small Village (four houses, a farm, a plaza) and a
 * Castle (walls, four towers, a keep). The Village and the Castle come with supplies in the chest; the Sky Island a few.
 */
public final class BaseKits {
    private BaseKits() {}

    public enum Kind {
        CABIN("cabin", "Cozy Cabin", "A two-floor wooden lodge: a fireplace, a kitchen corner, a bedroom, a loft and a porch.", false, 4000),
        SKY_ISLAND("sky_island", "Sky Island", "A big floating island: a two-floor house, a pond, orchards and fields - a ladder up from the ground.", true, 12000),
        VILLAGE("village", "Small Village", "Eight houses down two roads round a plaza and its well, fields, an animal pen and orchards.", true, 20000),
        CASTLE("castle", "Castle", "High walls, four big towers, a gatehouse, a three-floor keep, barracks, a smithy and stables - with an armory's worth of gear in the chest.", true, 30000);
        public final String id, title, blurb;
        public final boolean loot;
        public final long price;
        Kind(String id, String title, String blurb, boolean loot, long price) { this.id = id; this.title = title; this.blurb = blurb; this.loot = loot; this.price = price; }
    }

    /** How far out (blocks) each one reaches from its middle, and how high above the ground. */
    static int reach(Kind k) { return switch (k) { case CABIN -> 14; case SKY_ISLAND -> 26; case VILLAGE -> 50; case CASTLE -> 50; }; }
    static int height(Kind k) { return switch (k) { case CABIN -> 20; case SKY_ISLAND -> SKY_Y + 14; case VILLAGE -> 16; case CASTLE -> 30; }; }

    /** (Tests) bases built. */
    public static int built;

    /** Why it can't go up here (null: it can). */
    public static String why(ServerLevel l, ServerPlayer p, BlockPos ground, Kind k) {
        if (l.dimension() != Level.OVERWORLD && l.dimension() != com.xenowarriors.recarnet.Recarnet.LEVEL) return "A base can only go up in the Overworld or the Recarnet";
        if (!com.xenowarriors.modes.ModeRules.canGrief(l) || com.xenowarriors.story.StoryScenes.inArea(p)) return "No base can go up here";
        if (ground.getY() + height(k) + 2 >= l.getMaxBuildHeight() || ground.getY() - 8 <= l.getMinBuildHeight()) return "Not at this height";
        HomeBases.Base c = HomeBases.crowding(l, ground, null);
        if (c != null) {
            long dx = ground.getX() - c.pos().getX(), dz = ground.getZ() - c.pos().getZ();
            return "Too close to another base (" + Math.round(Math.sqrt(dx * dx + dz * dz)) + " blocks - a base needs " + HomeBases.GAP + ")";
        }
        return null;
    }

    // ------------------------------------------------------------------ drawing

    private static final class Draw {
        final ServerLevel l; final BlockPos o;
        Draw(ServerLevel l, BlockPos o) { this.l = l; this.o = o; }
        void set(int x, int y, int z, BlockState s) { l.setBlock(o.offset(x, y, z), s, 3); }
        void set(int x, int y, int z, Block b) { set(x, y, z, b.defaultBlockState()); }
        void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
            for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, s);
        }
        void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block b) { fill(x0, y0, z0, x1, y1, z1, b.defaultBlockState()); }
        /** A hollow box's walls (no floor or top). */
        void walls(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++)
                if (x == x0 || x == x1 || z == z0 || z == z1) for (int y = y0; y <= y1; y++) set(x, y, z, b);
        }
        BlockState get(int x, int y, int z) { return l.getBlockState(o.offset(x, y, z)); }

        /** Level ground in a circle: grass on top, earth and stone under it (filling hollows), the air above cleared. */
        void ground(int r, int clear) {
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                if (x * x + z * z > r * r) continue;
                for (int y = 1; y <= clear; y++) if (!get(x, y, z).isAir()) set(x, y, z, Blocks.AIR);
                set(x, 0, z, Blocks.GRASS_BLOCK);
                for (int y = -1; y >= -6; y--) {
                    BlockState s = get(x, y, z);
                    if (!s.isAir() && s.getFluidState().isEmpty() && !s.canBeReplaced()) break;
                    set(x, y, z, y > -3 ? Blocks.DIRT : Blocks.STONE);
                }
            }
        }
        void door(int x, int y, int z, Block door, Direction facing) {
            set(x, y, z, door.defaultBlockState().setValue(DoorBlock.FACING, facing).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            set(x, y + 1, z, door.defaultBlockState().setValue(DoorBlock.FACING, facing).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
        /** A bed whose head is at (x, z) and foot one step the other way from facing. */
        void bed(int x, int y, int z, Block bed, Direction facing) {
            BlockPos foot = new BlockPos(x, y, z).relative(facing.getOpposite());
            set(foot.getX(), y, foot.getZ(), bed.defaultBlockState().setValue(BedBlock.FACING, facing).setValue(BedBlock.PART, BedPart.FOOT));
            set(x, y, z, bed.defaultBlockState().setValue(BedBlock.FACING, facing).setValue(BedBlock.PART, BedPart.HEAD));
        }
        void stair(int x, int y, int z, Block b, Direction f) { set(x, y, z, b.defaultBlockState().setValue(StairBlock.FACING, f).setValue(StairBlock.HALF, Half.BOTTOM)); }
        void tree(int x, int y, int z) {
            for (int dy = 0; dy < 5; dy++) set(x, y + dy, z, Blocks.OAK_LOG);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 3; dy <= 6; dy++) {
                int r = dy >= 5 ? 1 : 2;
                if (Math.abs(dx) > r || Math.abs(dz) > r || (Math.abs(dx) == r && Math.abs(dz) == r && dy != 4)) continue;
                if (get(x + dx, y + dy, z + dz).isAir()) set(x + dx, y + dy, z + dz, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
            }
        }
        /** A field: farmland round a water source, ripe wheat on it. */
        void farm(int x0, int y, int z0, int w, int d) {
            for (int x = x0; x < x0 + w; x++) for (int z = z0; z < z0 + d; z++) {
                boolean water = x == x0 + w / 2 && z == z0 + d / 2;
                set(x, y, z, water ? Blocks.WATER.defaultBlockState() : Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                if (!water) set(x, y + 1, z, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
            }
        }
    }

    // ------------------------------------------------------------------ building

    /** Builds it, with its Home Chest (yours) in the middle. */
    public static boolean build(ServerLevel l, ServerPlayer p, BlockPos ground, Kind k) {
        Draw d = new Draw(l, ground);
        BlockPos chest = switch (k) {
            case CABIN -> cabin(d);
            case SKY_ISLAND -> skyIsland(d);
            case VILLAGE -> village(d);
            case CASTLE -> castle(d);
        };
        BlockPos at = ground.offset(chest);
        l.setBlock(at, com.xenowarriors.sky.ModBlocks.HOME_CHEST.get().defaultBlockState().setValue(HomeChestBlock.FACING, Direction.SOUTH), 3);
        if (!(l.getBlockEntity(at) instanceof HomeChestBlockEntity be)) return false;
        be.setOwner(p.getUUID());
        HomeBases.claim(l.getServer(), l, at, p.getUUID());
        com.xenowarriors.bot.BotHome.placed(p, l, at);
        if (k.loot) { List<ItemStack> loot = loot(k); for (int i = 0; i < loot.size() && i < be.getContainerSize(); i++) be.setItem(i, loot.get(i)); }
        built++;
        return true;
    }

    static List<ItemStack> loot(Kind k) {
        List<ItemStack> l = new ArrayList<>();
        switch (k) {
            case SKY_ISLAND -> { l.add(new ItemStack(Items.BREAD, 16)); l.add(new ItemStack(Items.WHEAT_SEEDS, 16)); l.add(new ItemStack(Items.OAK_SAPLING, 4)); l.add(new ItemStack(Items.TORCH, 16)); }
            case VILLAGE -> {
                l.add(new ItemStack(Items.BREAD, 32)); l.add(new ItemStack(Items.CARROT, 16)); l.add(new ItemStack(Items.POTATO, 16)); l.add(new ItemStack(Items.WHEAT_SEEDS, 16));
                l.add(new ItemStack(Items.IRON_INGOT, 16)); l.add(new ItemStack(Items.IRON_PICKAXE)); l.add(new ItemStack(Items.IRON_AXE)); l.add(new ItemStack(Items.IRON_HOE));
                l.add(new ItemStack(Items.TORCH, 32)); l.add(new ItemStack(Items.OAK_LOG, 32));
            }
            case CASTLE -> {
                l.add(new ItemStack(Items.IRON_HELMET)); l.add(new ItemStack(Items.IRON_CHESTPLATE)); l.add(new ItemStack(Items.IRON_LEGGINGS)); l.add(new ItemStack(Items.IRON_BOOTS));
                l.add(new ItemStack(Items.IRON_SWORD)); l.add(new ItemStack(Items.SHIELD)); l.add(new ItemStack(Items.BOW)); l.add(new ItemStack(Items.ARROW, 32));
                l.add(new ItemStack(Items.DIAMOND, 4)); l.add(new ItemStack(Items.GOLD_INGOT, 12)); l.add(new ItemStack(Items.GOLDEN_APPLE, 2)); l.add(new ItemStack(Items.BREAD, 32));
                l.add(new ItemStack(Items.TORCH, 32));
            }
            default -> {}
        }
        return l;
    }

    /** Cozy Cabin: a two-floor lodge, 19 x 15 - a living room with a fireplace, a bedroom, a loft up a ladder, a porch. */
    static BlockPos cabin(Draw d) {
        d.ground(14, 20);
        int X = 9, Z = 7;
        d.fill(-X, 0, -Z, X, 0, Z, Blocks.SPRUCE_PLANKS);
        d.walls(-X, 1, -Z, X, 9, Z, Blocks.SPRUCE_PLANKS);
        for (int x = -X; x <= X; x += 6) for (int z : new int[]{-Z, Z}) d.fill(x, 1, z, x, 9, z, Blocks.SPRUCE_LOG);
        for (int z : new int[]{-Z, 0, Z}) for (int x : new int[]{-X, X}) d.fill(x, 1, z, x, 9, z, Blocks.SPRUCE_LOG);
        d.fill(-X, 5, -Z, X, 5, Z, Blocks.STRIPPED_SPRUCE_LOG);                          // (the band between the floors)
        d.fill(-X + 1, 1, -Z + 1, X - 1, 4, Z - 1, Blocks.AIR); d.fill(-X + 1, 6, -Z + 1, X - 1, 9, Z - 1, Blocks.AIR);
        for (int x : new int[]{-6, -2, 2, 6}) for (int z : new int[]{-Z, Z}) { d.fill(x, 2, z, x, 3, z, Blocks.GLASS_PANE); d.fill(x, 7, z, x, 8, z, Blocks.GLASS_PANE); }
        for (int z : new int[]{-3, 3}) for (int x : new int[]{-X, X}) { d.fill(x, 2, z, x, 3, z, Blocks.GLASS_PANE); d.fill(x, 7, z, x, 8, z, Blocks.GLASS_PANE); }
        d.door(0, 1, Z, Blocks.SPRUCE_DOOR, Direction.SOUTH);
        // the upper floor (a hole for the ladder) and the roof
        d.fill(-X + 1, 5, -Z + 1, X - 1, 5, Z - 1, Blocks.SPRUCE_PLANKS);
        roof(d, -X - 1, X + 1, -Z - 1, Z + 1, 10, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_PLANKS);
        for (int y = 1; y <= 5; y++) d.set(-X + 1, y, -Z + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        // the porch
        d.fill(-5, 0, Z + 1, 5, 0, Z + 3, Blocks.SPRUCE_PLANKS);
        for (int x : new int[]{-5, 5}) { d.fill(x, 1, Z + 3, x, 3, Z + 3, Blocks.SPRUCE_FENCE); }
        d.fill(-5, 4, Z + 1, 5, 4, Z + 3, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        d.stair(-3, 1, Z + 2, Blocks.SPRUCE_STAIRS, Direction.WEST); d.stair(3, 1, Z + 2, Blocks.SPRUCE_STAIRS, Direction.EAST);
        d.set(-2, 1, Z + 1, Blocks.LANTERN); d.set(2, 1, Z + 1, Blocks.LANTERN);
        // the living room: the fireplace, the kitchen corner, a table
        d.fill(-X + 1, 1, -1, -X + 1, 4, 1, Blocks.COBBLESTONE);
        d.set(-X + 1, 1, 0, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, false));
        d.set(-X + 1, 2, 0, Blocks.AIR);
        d.set(-X + 2, 1, -2, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
        d.set(-X + 2, 1, 2, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
        d.set(-3, 1, -Z + 1, Blocks.CRAFTING_TABLE);
        d.set(-2, 1, -Z + 1, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
        d.set(-1, 1, -Z + 1, Blocks.SMOKER.defaultBlockState().setValue(SmokerBlock.FACING, Direction.SOUTH));
        d.set(0, 1, -Z + 1, Blocks.BARREL); d.set(1, 1, -Z + 1, Blocks.BARREL);
        d.set(-4, 1, 3, Blocks.SPRUCE_FENCE); d.set(-4, 2, 3, Blocks.SPRUCE_PRESSURE_PLATE);
        d.stair(-5, 1, 3, Blocks.SPRUCE_STAIRS, Direction.EAST); d.stair(-3, 1, 3, Blocks.SPRUCE_STAIRS, Direction.WEST);
        d.set(-X + 2, 4, -4, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true)); d.set(1, 4, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));   // (hung from the floor above)
        // the bedroom behind its wall
        d.fill(4, 1, -Z + 1, 4, 4, Z - 1, Blocks.SPRUCE_PLANKS);
        d.door(4, 1, 2, Blocks.SPRUCE_DOOR, Direction.EAST);
        d.bed(X - 1, 1, -Z + 2, Blocks.RED_BED, Direction.NORTH);
        d.bed(X - 3, 1, -Z + 2, Blocks.RED_BED, Direction.NORTH);
        d.set(X - 1, 1, Z - 1, Blocks.BARREL); d.set(X - 2, 1, Z - 1, Blocks.BOOKSHELF); d.set(X - 3, 1, Z - 1, Blocks.LANTERN);
        // the loft: beds, books, a reading corner
        d.bed(X - 1, 6, -Z + 2, Blocks.LIGHT_BLUE_BED, Direction.NORTH);
        d.bed(X - 3, 6, -Z + 2, Blocks.LIGHT_BLUE_BED, Direction.NORTH);
        d.fill(-3, 6, -Z + 1, 2, 7, -Z + 1, Blocks.BOOKSHELF);
        d.stair(0, 6, 2, Blocks.SPRUCE_STAIRS, Direction.NORTH); d.set(0, 6, 4, Blocks.LANTERN);
        d.set(-X + 1, 6, Z - 1, Blocks.BARREL); d.set(-X + 2, 6, Z - 1, Blocks.BARREL);
        return new BlockPos(0, 1, 0);
    }

    /** A gable roof along x over x0..x1 / z0..z1 (z0 = -z1), its eaves at y. */
    static void roof(Draw d, int x0, int x1, int z0, int z1, int y, Block stairs, Block fill) {
        int half = (z1 - z0) / 2;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int k = half - Math.abs(z);
            if (z == 0) d.set(x, y + k, z, fill);
            else d.stair(x, y + k, z, stairs, z < 0 ? Direction.SOUTH : Direction.NORTH);
        }
        for (int x : new int[]{x0 + 1, x1 - 1}) for (int z = z0 + 1; z <= z1 - 1; z++) for (int y2 = y; y2 < y + half - Math.abs(z); y2++) d.set(x, y2, z, fill);   // (the gable ends)
    }

    /** Sky Island: a big island 34 up - a two-floor house, a pond, orchards and fields - a ladder from the ground. */
    static BlockPos skyIsland(Draw d) {
        int Y = SKY_Y, r = 22;
        for (int x = -r - 2; x <= r + 2; x++) for (int z = -r - 2; z <= r + 2; z++) for (int y = Y - 22; y <= Y + 14; y++) if (!d.get(x, y, z).isAir()) d.set(x, y, z, Blocks.AIR);
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            int dd = x * x + z * z;
            if (dd > r * r) continue;
            d.set(x, Y, z, Blocks.GRASS_BLOCK);
            d.set(x, Y - 1, z, Blocks.DIRT); d.set(x, Y - 2, z, Blocks.DIRT);
            double dist = Math.sqrt(dd);
            int depth = (int) Math.round((r - dist) * 0.85);                      // (an upside-down cone of stone underneath)
            for (int y = Y - 3; y >= Y - 3 - depth; y--) d.set(x, y, z, y == Y - 3 - depth && depth > 2 ? Blocks.COBBLESTONE : y % 5 == 0 && (x + z) % 3 == 0 ? Blocks.ANDESITE : Blocks.STONE);
        }
        // the house: 13 x 11, two floors
        int hx = 6, hz = 5;
        d.fill(-hx, Y, -hz, hx, Y, hz, Blocks.SMOOTH_QUARTZ);
        d.walls(-hx, Y + 1, -hz, hx, Y + 8, hz, Blocks.QUARTZ_BLOCK);
        d.fill(0, Y + 1, -hz, 0, Y + 8, -hz, Blocks.QUARTZ_PILLAR);
        for (int x : new int[]{-hx, hx}) for (int z : new int[]{-hz, hz}) d.fill(x, Y + 1, z, x, Y + 8, z, Blocks.QUARTZ_PILLAR);
        for (int x : new int[]{-4, -2, 2, 4}) for (int z : new int[]{-hz, hz}) for (int y : new int[]{Y + 2, Y + 6}) d.fill(x, y, z, x, y + 1, z, Blocks.GLASS_PANE);
        for (int z : new int[]{-2, 2}) for (int x : new int[]{-hx, hx}) for (int y : new int[]{Y + 2, Y + 6}) d.fill(x, y, z, x, y + 1, z, Blocks.GLASS_PANE);
        d.door(0, Y + 1, hz, Blocks.BIRCH_DOOR, Direction.SOUTH);
        d.fill(-hx + 1, Y + 5, -hz + 1, hx - 1, Y + 5, hz - 1, Blocks.BIRCH_PLANKS);       // (the upper floor)
        for (int y = Y + 1; y <= Y + 5; y++) d.set(hx - 1, y, -hz + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        d.fill(-hx - 1, Y + 9, -hz - 1, hx + 1, Y + 9, hz + 1, Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        d.fill(-hx + 2, Y + 10, -hz + 2, hx - 2, Y + 10, hz - 2, Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        // inside: the kitchen and workbench downstairs, the beds upstairs
        d.set(-hx + 1, Y + 1, -hz + 1, Blocks.CRAFTING_TABLE);
        d.set(-hx + 2, Y + 1, -hz + 1, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
        d.set(-hx + 3, Y + 1, -hz + 1, Blocks.SMOKER.defaultBlockState().setValue(SmokerBlock.FACING, Direction.SOUTH));
        d.set(-hx + 1, Y + 1, hz - 1, Blocks.BARREL); d.set(-hx + 2, Y + 1, hz - 1, Blocks.BARREL);
        d.set(3, Y + 1, 2, Blocks.LANTERN); d.set(-3, Y + 1, 2, Blocks.LANTERN);
        d.bed(-hx + 1, Y + 6, -hz + 2, Blocks.LIGHT_BLUE_BED, Direction.NORTH);
        d.bed(-hx + 3, Y + 6, -hz + 2, Blocks.LIGHT_BLUE_BED, Direction.NORTH);
        d.fill(0, Y + 6, -hz + 1, 3, Y + 7, -hz + 1, Blocks.BOOKSHELF);
        d.set(2, Y + 6, 3, Blocks.LANTERN); d.set(-2, Y + 6, 3, Blocks.BARREL);
        // the pond, the orchards, the fields, a path to the ladder
        for (int x = 9; x <= 15; x++) for (int z = -14; z <= -8; z++) if ((x - 12) * (x - 12) + (z + 11) * (z + 11) <= 9) { d.set(x, Y, z, Blocks.WATER); d.set(x, Y - 1, z, Blocks.CLAY); }
        for (int[] t : new int[][]{{-14, -8}, {-10, -14}, {14, 4}, {9, 13}, {-15, 6}, {-4, -16}, {16, -2}}) d.tree(t[0], Y + 1, t[1]);
        d.farm(-17, Y, -2, 7, 5);
        d.farm(-9, Y, 9, 6, 5);
        d.farm(6, Y, -18, 5, 4);
        for (int z = hz + 1; z <= r; z++) d.set(0, Y, z, Blocks.DIRT_PATH);
        for (int x : new int[]{-hx - 1, hx + 1}) d.set(x, Y + 1, hz + 1, Blocks.LANTERN);
        // the way up: a pillar and its ladder
        for (int y = 1; y <= Y; y++) {
            d.set(0, y, r + 1, Blocks.STONE_BRICKS);
            d.set(0, y, r + 2, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        }
        return new BlockPos(0, Y + 1, 0);
    }

    /** How high the Sky Island floats. */
    public static final int SKY_Y = 34;

    /** Small Village: a plaza with a well and the Home Chest, eight houses down two roads, fields, a pen, orchards. */
    static BlockPos village(Draw d) {
        d.ground(50, 16);
        for (int x = -46; x <= 46; x++) for (int w = -1; w <= 1; w++) { d.set(x, 0, w, Blocks.GRAVEL); d.set(w, 0, x, Blocks.GRAVEL); }   // (the roads)
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) if (x * x + z * z <= 50) d.set(x, 0, z, (x + z) % 2 == 0 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE);   // (the plaza)
        for (int x : new int[]{-5, 5}) for (int z : new int[]{-5, 5}) { d.fill(x, 1, z, x, 3, z, Blocks.OAK_FENCE); d.set(x, 4, z, Blocks.LANTERN); }
        d.set(0, 1, -6, Blocks.BELL);
        // the well, off the plaza
        for (int x = 5; x <= 7; x++) for (int z = -9; z <= -7; z++) d.set(x, 0, z, x == 6 && z == -8 ? Blocks.WATER : Blocks.COBBLESTONE);
        for (int[] q : new int[][]{{5, -9}, {7, -9}, {5, -7}, {7, -7}}) d.fill(q[0], 1, q[1], q[0], 2, q[1], Blocks.OAK_FENCE);
        d.fill(5, 3, -9, 7, 3, -7, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        // eight houses, doors to the road
        for (int sx : new int[]{-1, 1}) for (int sz : new int[]{-1, 1}) { house(d, sx * 14, sz * 12); house(d, sx * 32, sz * 12); }
        // fields, the animal pen, orchards
        d.farm(8, 0, -34, 9, 7);
        d.farm(-18, 0, -34, 9, 7);
        d.farm(10, 0, 26, 9, 7);
        d.walls(-30, 1, 24, -18, 1, 34, Blocks.OAK_FENCE);
        d.fill(-24, 1, 24, -24, 1, 24, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.SOUTH));
        for (int i = 0; i < 4; i++) d.set(-28 + i * 3, 1, 32, Blocks.HAY_BLOCK);
        for (int[] t : new int[][]{{-38, -30}, {-28, -38}, {36, -30}, {36, 30}, {28, 38}, {-36, 32}, {24, -42}, {-12, 42}}) d.tree(t[0], 1, t[1]);
        return new BlockPos(0, 1, 0);
    }

    /** A village house (9 x 9, a peaked roof), its door toward the road. */
    static void house(Draw d, int cx, int cz) {
        int h = 4;
        d.fill(cx - h, 0, cz - h, cx + h, 0, cz + h, Blocks.COBBLESTONE);
        d.walls(cx - h, 1, cz - h, cx + h, 4, cz + h, Blocks.OAK_PLANKS);
        d.fill(cx - h + 1, 1, cz - h + 1, cx + h - 1, 4, cz + h - 1, Blocks.AIR);
        for (int x : new int[]{cx - h, cx + h}) for (int z : new int[]{cz - h, cz + h}) d.fill(x, 1, z, x, 4, z, Blocks.OAK_LOG);
        for (int z : new int[]{cz - 2, cz + 2}) { d.fill(cx - h, 2, z, cx - h, 3, z, Blocks.GLASS_PANE); d.fill(cx + h, 2, z, cx + h, 3, z, Blocks.GLASS_PANE); }
        boolean north = cz > 0;                                                     // (the door faces the road at z = 0)
        int dz = north ? cz - h : cz + h, back = north ? cz + h : cz - h;
        for (int x : new int[]{cx - 2, cx + 2}) d.fill(x, 2, back, x, 3, back, Blocks.GLASS_PANE);
        d.door(cx, 1, dz, Blocks.OAK_DOOR, north ? Direction.NORTH : Direction.SOUTH);
        d.set(cx - 1, 1, dz + (north ? -1 : 1), Blocks.LANTERN.defaultBlockState());   // (by the door, outside)
        for (int k = 0; k <= h; k++)                                                // (the roof: stepping in to a ridge)
            d.fill(cx - h - 1 + k, 5 + k, cz - h - 1 + k, cx + h + 1 - k, 5 + k, cz + h + 1 - k, k == h ? Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM) : Blocks.SPRUCE_PLANKS.defaultBlockState());
        for (int k = 0; k < h; k++) d.fill(cx - h + k + 1, 5 + k, cz - h + k + 1, cx + h - k - 1, 5 + k, cz + h - k - 1, Blocks.AIR);   // (hollow under it)
        int in = north ? cz + h - 1 : cz - h + 1;
        d.bed(cx - h + 1, 1, in, Blocks.WHITE_BED, north ? Direction.SOUTH : Direction.NORTH);
        d.bed(cx - h + 3, 1, in, Blocks.WHITE_BED, north ? Direction.SOUTH : Direction.NORTH);
        d.set(cx + h - 1, 1, in, Blocks.BARREL); d.set(cx + h - 2, 1, in, Blocks.BARREL);
        d.set(cx + h - 1, 1, cz, Blocks.CRAFTING_TABLE);
        d.set(cx + h - 1, 1, cz + (north ? -1 : 1), Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.WEST));
        d.set(cx - h + 1, 1, cz, Blocks.LANTERN);
    }

    /** Castle: 61 x 61 walls, four big towers, a gatehouse, a three-floor keep with the Home Chest, barracks, a smithy, a well, stables. */
    static BlockPos castle(Draw d) {
        d.ground(50, 30);
        int w = 30;
        d.walls(-w, 1, -w, w, 12, w, Blocks.STONE_BRICKS);
        for (int i = -w; i <= w; i += 2) { d.set(i, 13, -w, Blocks.STONE_BRICKS); d.set(i, 13, w, Blocks.STONE_BRICKS); d.set(-w, 13, i, Blocks.STONE_BRICKS); d.set(w, 13, i, Blocks.STONE_BRICKS); }   // (battlements)
        for (int i = -w + 2; i <= w - 2; i += 6) for (int y : new int[]{4, 9}) { d.set(i, y, -w, Blocks.IRON_BARS); d.set(-w, y, i, Blocks.IRON_BARS); d.set(w, y, i, Blocks.IRON_BARS); }   // (arrow slits)
        // the gatehouse
        d.fill(-2, 1, w, 2, 6, w, Blocks.AIR);
        d.fill(-4, 1, w - 1, -3, 15, w + 1, Blocks.STONE_BRICKS); d.fill(3, 1, w - 1, 4, 15, w + 1, Blocks.STONE_BRICKS);
        d.fill(-4, 13, w - 1, 4, 14, w + 1, Blocks.STONE_BRICKS);
        for (int x = -4; x <= 4; x += 2) d.set(x, 15, w + 1, Blocks.STONE_BRICKS);
        for (int x : new int[]{-5, 5}) { d.set(x, 4, w + 1, Blocks.COBBLESTONE_WALL); d.set(x, 5, w + 1, Blocks.LANTERN); }
        for (int x = -2; x <= 2; x++) for (int z = 10; z <= w + 2; z++) d.set(x, 0, z, Blocks.GRAVEL);   // (the road to the keep)
        // the towers: 9 x 9, 18 high
        int t = 4;
        for (int sx : new int[]{-w, w}) for (int sz : new int[]{-w, w}) {
            d.fill(sx - t, 0, sz - t, sx + t, 0, sz + t, Blocks.STONE_BRICKS);
            d.walls(sx - t, 1, sz - t, sx + t, 18, sz + t, Blocks.STONE_BRICKS);
            d.fill(sx - t + 1, 1, sz - t + 1, sx + t - 1, 18, sz + t - 1, Blocks.AIR);
            for (int i = -t; i <= t; i += 2) { d.set(sx + i, 19, sz - t, Blocks.STONE_BRICKS); d.set(sx + i, 19, sz + t, Blocks.STONE_BRICKS); d.set(sx - t, 19, sz + i, Blocks.STONE_BRICKS); d.set(sx + t, 19, sz + i, Blocks.STONE_BRICKS); }
            d.fill(sx - t + 1, 18, sz - t + 1, sx + t - 1, 18, sz + t - 1, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            d.fill(sx - t + 1, 9, sz - t + 1, sx + t - 1, 9, sz + t - 1, Blocks.SPRUCE_PLANKS);     // (a floor halfway up)
            int ix = sx < 0 ? sx + t : sx - t, iz = sz < 0 ? sz + t : sz - t;            // (ways in from the courtyard: its two inner walls)
            int nz = sz + (sz < 0 ? 2 : -2), nx = sx + (sx < 0 ? 2 : -2);
            d.fill(ix, 1, nz, ix, 2, nz, Blocks.AIR);
            d.fill(nx, 1, iz, nx, 2, iz, Blocks.AIR);
            int lx = sx < 0 ? sx - t + 1 : sx + t - 1;                                  // (a ladder up its outer side, inside)
            for (int y = 1; y <= 18; y++) d.set(lx, y, sz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, sx < 0 ? Direction.EAST : Direction.WEST));
            d.set(sx, 10, sz, Blocks.LANTERN);
        }
        // the keep: 19 x 19, three floors, battlements on top
        int k = 9;
        d.fill(-k, 0, -k, k, 0, k, Blocks.POLISHED_ANDESITE);
        d.walls(-k, 1, -k, k, 16, k, Blocks.STONE_BRICKS);
        d.fill(-k + 1, 1, -k + 1, k - 1, 16, k - 1, Blocks.AIR);
        for (int x : new int[]{-k, k}) for (int z : new int[]{-k, k}) d.fill(x, 1, z, x, 16, z, Blocks.CHISELED_STONE_BRICKS);
        for (int i : new int[]{-5, 0, 5}) for (int y : new int[]{2, 7, 12}) {
            if (i == 0 && y == 2) continue;
            d.fill(i, y, -k, i, y + 1, -k, Blocks.GLASS_PANE); d.fill(i, y, k, i, y + 1, k, Blocks.GLASS_PANE);
            d.fill(-k, y, i, -k, y + 1, i, Blocks.GLASS_PANE); d.fill(k, y, i, k, y + 1, i, Blocks.GLASS_PANE);
        }
        d.door(0, 1, k, Blocks.DARK_OAK_DOOR, Direction.SOUTH);
        for (int y : new int[]{6, 11}) d.fill(-k + 1, y, -k + 1, k - 1, y, k - 1, Blocks.DARK_OAK_PLANKS);   // (its upper floors)
        for (int y = 1; y <= 16; y++) d.set(k - 1, y, -k + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        d.fill(-k, 17, -k, k, 17, k, Blocks.STONE_BRICKS);
        d.set(k - 1, 17, -k + 1, Blocks.AIR);
        for (int i = -k; i <= k; i += 2) { d.set(i, 18, -k, Blocks.STONE_BRICKS); d.set(i, 18, k, Blocks.STONE_BRICKS); d.set(-k, 18, i, Blocks.STONE_BRICKS); d.set(k, 18, i, Blocks.STONE_BRICKS); }
        // the great hall (ground floor): the long table, the banners; the workshop corner
        for (int z = -4; z <= 3; z++) { d.set(0, 1, z, Blocks.DARK_OAK_FENCE); d.set(0, 2, z, Blocks.DARK_OAK_PRESSURE_PLATE); d.stair(-1, 1, z, Blocks.DARK_OAK_STAIRS, Direction.EAST); d.stair(1, 1, z, Blocks.DARK_OAK_STAIRS, Direction.WEST); }
        d.set(0, 1, 0, Blocks.AIR); d.set(0, 2, 0, Blocks.AIR); d.set(-1, 1, 0, Blocks.AIR); d.set(1, 1, 0, Blocks.AIR);   // (the chest's spot, at the table's middle)
        d.set(-k + 1, 1, -k + 1, Blocks.CRAFTING_TABLE);
        d.set(-k + 2, 1, -k + 1, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
        d.set(-k + 3, 1, -k + 1, Blocks.ANVIL);
        d.set(-k + 4, 1, -k + 1, Blocks.SMITHING_TABLE);
        for (int x : new int[]{-k + 1, k - 1}) for (int z : new int[]{-3, 3}) d.set(x, 1, z, Blocks.LANTERN);
        for (int x : new int[]{-6, 6}) d.fill(x, 3, -k + 1, x, 5, -k + 1, Blocks.RED_WOOL);
        // the second floor: bedrooms; the third: the lookout and the store
        for (int i = 0; i < 4; i++) d.bed(-k + 1 + i * 2, 7, -k + 2, Blocks.BLUE_BED, Direction.NORTH);
        d.fill(2, 7, -k + 1, 6, 8, -k + 1, Blocks.BOOKSHELF);
        d.set(0, 7, 4, Blocks.LANTERN); d.set(-4, 7, 4, Blocks.BARREL); d.set(4, 7, 4, Blocks.BARREL);
        for (int x = -k + 1; x <= -k + 6; x++) d.set(x, 12, k - 1, Blocks.BARREL);
        d.set(0, 12, 0, Blocks.LANTERN); d.set(-3, 12, -3, Blocks.CARTOGRAPHY_TABLE);
        // barracks along the west wall
        int bx0 = -w + 1, bx1 = -w + 8;
        d.fill(bx0, 0, -12, bx1, 0, 12, Blocks.SPRUCE_PLANKS);
        d.walls(bx0, 1, -12, bx1, 5, 12, Blocks.COBBLESTONE);
        d.fill(bx0 + 1, 1, -11, bx1 - 1, 5, 11, Blocks.AIR);
        d.fill(bx0, 6, -12, bx1, 6, 12, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        d.door(bx1, 1, 0, Blocks.SPRUCE_DOOR, Direction.EAST);
        for (int z : new int[]{-8, -4, 4, 8}) { d.fill(bx1, 2, z, bx1, 3, z, Blocks.GLASS_PANE); d.bed(bx0 + 1, 1, z, Blocks.RED_BED, Direction.WEST); d.set(bx0 + 3, 1, z, Blocks.BARREL); }
        d.set(bx0 + 2, 4, 0, Blocks.LANTERN);
        // the smithy along the east wall: a roof on posts
        int sx0 = w - 9, sx1 = w - 1;
        for (int[] q : new int[][]{{sx0, -8}, {sx0, 8}, {sx1, -8}, {sx1, 8}}) d.fill(q[0], 1, q[1], q[0], 4, q[1], Blocks.SPRUCE_LOG);
        d.fill(sx0, 5, -8, sx1, 5, 8, Blocks.SPRUCE_PLANKS);
        d.fill(sx0, 0, -8, sx1, 0, 8, Blocks.COBBLESTONE);
        d.set(sx1 - 1, 1, -6, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlastFurnaceBlock.FACING, Direction.WEST));
        d.set(sx1 - 1, 1, -4, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.WEST));
        d.set(sx1 - 2, 1, 0, Blocks.ANVIL); d.set(sx1 - 1, 1, 3, Blocks.GRINDSTONE); d.set(sx1 - 1, 1, 5, Blocks.SMITHING_TABLE);
        d.set(sx0 + 1, 1, 6, Blocks.BARREL); d.set(sx0 + 1, 4, 0, Blocks.LANTERN);
        // the well, the stables, the training yard
        for (int x = -2; x <= 2; x++) for (int z = -22; z <= -18; z++) {
            boolean rim = Math.abs(x) == 2 || z == -22 || z == -18;
            d.set(x, 0, z, rim ? Blocks.STONE_BRICKS : Blocks.WATER);
            if (rim) d.set(x, 1, z, Blocks.STONE_BRICK_WALL);
        }
        for (int[] q : new int[][]{{-2, -22}, {2, -22}, {-2, -18}, {2, -18}}) d.fill(q[0], 2, q[1], q[0], 3, q[1], Blocks.OAK_FENCE);
        d.fill(-2, 4, -22, 2, 4, -18, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        d.walls(12, 1, 16, 22, 1, 26, Blocks.OAK_FENCE);
        d.fill(12, 1, 21, 12, 1, 21, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.WEST));
        for (int z = 18; z <= 24; z += 3) d.set(21, 1, z, Blocks.HAY_BLOCK);
        for (int x = -20; x <= -12; x += 4) { d.set(x, 1, 20, Blocks.HAY_BLOCK); d.set(x, 2, 20, Blocks.TARGET); }
        for (int[] q : new int[][]{{-12, 12}, {12, 12}, {-12, -12}, {12, -12}}) { d.fill(q[0], 1, q[1], q[0], 2, q[1], Blocks.COBBLESTONE_WALL); d.set(q[0], 3, q[1], Blocks.LANTERN); }
        return new BlockPos(0, 1, 0);
    }
}
