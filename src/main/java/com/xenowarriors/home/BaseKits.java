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
        CABIN("cabin", "Cozy Cabin", "A snug wooden cabin with a bed, a furnace and a workbench.", false, 4000),
        SKY_ISLAND("sky_island", "Sky Island", "A floating island with a little house, trees and a farm - a ladder up from the ground.", true, 12000),
        VILLAGE("village", "Small Village", "Four houses round a plaza, gravel roads and a farm.", true, 20000),
        CASTLE("castle", "Castle", "Stone walls, four towers and a keep - with an armory's worth of gear in the chest.", true, 30000);
        public final String id, title, blurb;
        public final boolean loot;
        public final long price;
        Kind(String id, String title, String blurb, boolean loot, long price) { this.id = id; this.title = title; this.blurb = blurb; this.loot = loot; this.price = price; }
    }

    /** How far out (blocks) each one reaches from its middle, and how high above the ground. */
    static int reach(Kind k) { return switch (k) { case CABIN -> 8; case SKY_ISLAND -> 14; case VILLAGE -> 32; case CASTLE -> 26; }; }
    static int height(Kind k) { return switch (k) { case CABIN -> 12; case SKY_ISLAND -> 44; case VILLAGE -> 14; case CASTLE -> 22; }; }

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

    /** Cozy Cabin: 11 x 9, spruce. */
    static BlockPos cabin(Draw d) {
        d.ground(8, 12);
        d.fill(-5, 0, -4, 5, 0, 4, Blocks.SPRUCE_PLANKS);
        d.walls(-5, 1, -4, 5, 4, 4, Blocks.SPRUCE_PLANKS);
        for (int x : new int[]{-5, 5}) for (int z : new int[]{-4, 4}) d.fill(x, 1, z, x, 4, z, Blocks.SPRUCE_LOG);
        for (int x : new int[]{-3, 3}) { d.fill(x, 2, -4, x, 3, -4, Blocks.GLASS_PANE); d.fill(x, 2, 4, x, 3, 4, Blocks.GLASS_PANE); }
        d.fill(-5, 2, 0, -5, 3, 0, Blocks.GLASS_PANE); d.fill(5, 2, 0, 5, 3, 0, Blocks.GLASS_PANE);
        d.door(0, 1, 4, Blocks.SPRUCE_DOOR, Direction.SOUTH);
        roof(d, -6, 6, -5, 5, 5, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_PLANKS);
        d.bed(-3, 1, -3, Blocks.RED_BED, Direction.NORTH);
        d.set(3, 1, -3, Blocks.CRAFTING_TABLE);
        d.set(4, 1, -3, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
        d.set(-4, 1, 3, Blocks.LANTERN);
        d.set(4, 1, 3, Blocks.BARREL);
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

    /** Sky Island: an island 28 up, a little house, two trees, a field - a ladder from the ground. */
    static BlockPos skyIsland(Draw d) {
        int Y = 28, r = 11;
        for (int x = -r - 2; x <= r + 2; x++) for (int z = -r - 2; z <= r + 2; z++) for (int y = Y - 11; y <= Y + 10; y++) if (!d.get(x, y, z).isAir()) d.set(x, y, z, Blocks.AIR);
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            int dd = x * x + z * z;
            if (dd > r * r) continue;
            d.set(x, Y, z, Blocks.GRASS_BLOCK);
            d.set(x, Y - 1, z, Blocks.DIRT); d.set(x, Y - 2, z, Blocks.DIRT);
            double dist = Math.sqrt(dd);
            int depth = (int) Math.round((r - dist) * 0.9);                       // (an upside-down cone of stone underneath)
            for (int y = Y - 3; y >= Y - 3 - depth; y--) d.set(x, y, z, y == Y - 3 - depth && depth > 2 ? Blocks.COBBLESTONE : Blocks.STONE);
        }
        // the house
        d.fill(-3, Y, -3, 3, Y, 3, Blocks.SMOOTH_QUARTZ);
        d.walls(-3, Y + 1, -3, 3, Y + 4, 3, Blocks.QUARTZ_BLOCK);
        for (int x : new int[]{-3, 3}) for (int z : new int[]{-3, 3}) d.fill(x, Y + 1, z, x, Y + 4, z, Blocks.QUARTZ_PILLAR);
        d.fill(-1, Y + 2, -3, 1, Y + 3, -3, Blocks.GLASS_PANE);
        d.fill(-3, Y + 2, -1, -3, Y + 3, 1, Blocks.GLASS_PANE); d.fill(3, Y + 2, -1, 3, Y + 3, 1, Blocks.GLASS_PANE);
        d.door(0, Y + 1, 3, Blocks.BIRCH_DOOR, Direction.SOUTH);
        d.fill(-4, Y + 5, -4, 4, Y + 5, 4, Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        d.bed(-2, Y + 1, -2, Blocks.LIGHT_BLUE_BED, Direction.NORTH);
        d.set(2, Y + 1, -2, Blocks.CRAFTING_TABLE);
        d.set(2, Y + 1, 2, Blocks.LANTERN);
        // trees and a field
        d.tree(7, Y + 1, -5);
        d.tree(-7, Y + 1, 5);
        d.farm(-9, Y, -3, 3, 3);
        // the way up: a pillar and its ladder
        for (int y = 1; y <= Y; y++) {
            d.set(0, y, r + 1, Blocks.STONE_BRICKS);
            d.set(0, y, r + 2, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        }
        return new BlockPos(0, Y + 1, 0);
    }

    /** Small Village: a plaza with the Home Chest, four houses, gravel roads, a farm. */
    static BlockPos village(Draw d) {
        d.ground(32, 14);
        for (int x = -28; x <= 28; x++) for (int w = -1; w <= 1; w++) { d.set(x, 0, w, Blocks.GRAVEL); d.set(w, 0, x, Blocks.GRAVEL); }   // (the roads)
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) if (x * x + z * z <= 18) d.set(x, 0, z, Blocks.STONE_BRICKS);        // (the plaza)
        for (int x : new int[]{-3, 3}) for (int z : new int[]{-3, 3}) { d.fill(x, 1, z, x, 2, z, Blocks.OAK_FENCE); d.set(x, 3, z, Blocks.LANTERN); }
        d.set(0, 1, -3, Blocks.BELL);
        for (int sx : new int[]{-14, 14}) for (int sz : new int[]{-14, 14}) house(d, sx, sz);
        d.farm(4, 0, -26, 7, 6);
        d.farm(-10, 0, 20, 7, 6);
        return new BlockPos(0, 1, 0);
    }

    /** A village house (7 x 7), its door toward the road. */
    static void house(Draw d, int cx, int cz) {
        d.fill(cx - 3, 0, cz - 3, cx + 3, 0, cz + 3, Blocks.COBBLESTONE);
        d.walls(cx - 3, 1, cz - 3, cx + 3, 3, cz + 3, Blocks.OAK_PLANKS);
        for (int x : new int[]{cx - 3, cx + 3}) for (int z : new int[]{cz - 3, cz + 3}) d.fill(x, 1, z, x, 3, z, Blocks.OAK_LOG);
        d.set(cx - 3, 2, cz, Blocks.GLASS_PANE); d.set(cx + 3, 2, cz, Blocks.GLASS_PANE);
        boolean north = cz > 0;                                                     // (the door faces the road at z = 0)
        int dz = north ? cz - 3 : cz + 3;
        d.set(cx, 2, north ? cz + 3 : cz - 3, Blocks.GLASS_PANE);
        d.door(cx, 1, dz, Blocks.OAK_DOOR, north ? Direction.NORTH : Direction.SOUTH);
        d.fill(cx - 4, 4, cz - 4, cx + 4, 4, cz + 4, Blocks.OAK_PLANKS);
        d.fill(cx - 2, 5, cz - 2, cx + 2, 5, cz + 2, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        int back = north ? cz + 2 : cz - 2;
        d.bed(cx - 2, 1, back, Blocks.WHITE_BED, north ? Direction.SOUTH : Direction.NORTH);
        d.set(cx + 2, 1, back, Blocks.BARREL);
        d.set(cx + 2, 1, cz, Blocks.CRAFTING_TABLE);
        d.set(cx - 2, 1, cz, Blocks.LANTERN);
    }

    /** Castle: 33 x 33 walls, four towers, a gate, a keep with the Home Chest. */
    static BlockPos castle(Draw d) {
        d.ground(26, 22);
        int w = 16;
        d.walls(-w, 1, -w, w, 8, w, Blocks.STONE_BRICKS);
        for (int i = -w; i <= w; i += 2) { d.set(i, 9, -w, Blocks.STONE_BRICKS); d.set(i, 9, w, Blocks.STONE_BRICKS); d.set(-w, 9, i, Blocks.STONE_BRICKS); d.set(w, 9, i, Blocks.STONE_BRICKS); }   // (battlements)
        d.fill(-1, 1, w, 1, 4, w, Blocks.AIR);                                         // the gate
        d.set(-2, 4, w + 1, Blocks.LANTERN.defaultBlockState()); d.set(2, 4, w + 1, Blocks.LANTERN.defaultBlockState());
        d.set(-2, 3, w + 1, Blocks.COBBLESTONE_WALL); d.set(2, 3, w + 1, Blocks.COBBLESTONE_WALL);
        for (int x = -1; x <= 1; x++) for (int z = 6; z <= w; z++) d.set(x, 0, z, Blocks.GRAVEL);   // (the road to the keep)
        // the towers
        for (int sx : new int[]{-w, w}) for (int sz : new int[]{-w, w}) {
            d.fill(sx - 2, 0, sz - 2, sx + 2, 0, sz + 2, Blocks.STONE_BRICKS);
            d.walls(sx - 2, 1, sz - 2, sx + 2, 12, sz + 2, Blocks.STONE_BRICKS);
            d.fill(sx - 1, 1, sz - 1, sx + 1, 12, sz + 1, Blocks.AIR);
            for (int i = -2; i <= 2; i += 2) { d.set(sx + i, 13, sz - 2, Blocks.STONE_BRICKS); d.set(sx + i, 13, sz + 2, Blocks.STONE_BRICKS); d.set(sx - 2, 13, sz + i, Blocks.STONE_BRICKS); d.set(sx + 2, 13, sz + i, Blocks.STONE_BRICKS); }
            d.fill(sx - 1, 12, sz - 1, sx + 1, 12, sz + 1, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            int ix = sx < 0 ? sx + 2 : sx - 2, iz = sz < 0 ? sz + 2 : sz - 2;       // (a way in from the courtyard: the tower's inner corner)
            int nz = sz + (sz < 0 ? 1 : -1), nx = sx + (sx < 0 ? 1 : -1);            // (next to the castle wall, on the courtyard side)
            d.fill(ix, 1, nz, ix, 2, nz, Blocks.AIR);
            d.fill(nx, 1, iz, nx, 2, iz, Blocks.AIR);
            int lx = sx < 0 ? sx - 1 : sx + 1;                                        // (a ladder up its outer side, inside)
            for (int y = 1; y <= 11; y++) d.set(lx, y, sz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, sx < 0 ? Direction.EAST : Direction.WEST));
            d.set(lx, 12, sz, Blocks.AIR);
        }
        // the keep
        int k = 5;
        d.fill(-k, 0, -k, k, 0, k, Blocks.POLISHED_ANDESITE);
        d.walls(-k, 1, -k, k, 10, k, Blocks.STONE_BRICKS);
        for (int x : new int[]{-k, k}) for (int z : new int[]{-k, k}) d.fill(x, 1, z, x, 10, z, Blocks.CHISELED_STONE_BRICKS);
        for (int i : new int[]{-3, 3}) for (int y : new int[]{2, 7}) {
            d.fill(i, y, -k, i, y + 1, -k, Blocks.GLASS_PANE); d.fill(-k, y, i, -k, y + 1, i, Blocks.GLASS_PANE); d.fill(k, y, i, k, y + 1, i, Blocks.GLASS_PANE);
        }
        d.door(0, 1, k, Blocks.DARK_OAK_DOOR, Direction.SOUTH);
        d.fill(-k + 1, 5, -k + 1, k - 1, 5, k - 1, Blocks.DARK_OAK_PLANKS);          // (its upper floor)
        for (int y = 1; y <= 5; y++) d.set(k - 1, y, -k + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        d.fill(-k, 11, -k, k, 11, k, Blocks.STONE_BRICKS);
        for (int i = -k; i <= k; i += 2) { d.set(i, 12, -k, Blocks.STONE_BRICKS); d.set(i, 12, k, Blocks.STONE_BRICKS); d.set(-k, 12, i, Blocks.STONE_BRICKS); d.set(k, 12, i, Blocks.STONE_BRICKS); }
        d.set(-3, 1, -4, Blocks.CRAFTING_TABLE);
        d.set(-2, 1, -4, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
        d.set(2, 1, -4, Blocks.ANVIL);
        d.set(3, 1, -4, Blocks.SMITHING_TABLE);
        d.set(-4, 1, 4, Blocks.LANTERN); d.set(4, 1, 4, Blocks.LANTERN);
        d.bed(-3, 6, -3, Blocks.BLUE_BED, Direction.NORTH);
        d.bed(-1, 6, -3, Blocks.BLUE_BED, Direction.NORTH);
        d.set(2, 6, 2, Blocks.LANTERN);
        return new BlockPos(0, 1, 0);
    }
}
