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
 * a Cozy Cabin, a Sky Island (up in the air, a ladder up to it), a Small Village, a Castle, a Treehouse, an Underground
 * Bunker, a Lake House and a Dome Lab. All but the Cabin come with supplies in the chest.
 */
public final class BaseKits {
    private BaseKits() {}

    public enum Kind {
        CABIN("cabin", "Cozy Cabin", "A two-floor wooden lodge: a fireplace, a kitchen corner, a bedroom, a loft and a porch.", false, 4000),
        SKY_ISLAND("sky_island", "Sky Island", "A big floating island: a two-floor house, a pond, orchards and fields - a ladder up from the ground.", true, 12000),
        VILLAGE("village", "Small Village", "Eight houses down two roads round a plaza and its well, fields, an animal pen and orchards.", true, 20000),
        CASTLE("castle", "Castle", "High walls, four big towers, a gatehouse, a three-floor keep, barracks, a smithy and stables - with an armory's worth of gear in the chest.", true, 30000),
        TREEHOUSE("treehouse", "Treehouse", "A giant tree: a cabin on a big deck round its trunk, a lookout up in the leaves, and a rope bridge to a second tree.", true, 8000),
        BUNKER("bunker", "Underground Bunker", "A hatch down a long ladder to hidden rooms: a command hall with two healing pods, an armory, bunks, a grow room and a generator - with gear in the chest.", true, 15000),
        LAKE_HOUSE("lake_house", "Lake House", "A bright house by its own lake: a deck over the water, a long dock and a boathouse.", true, 10000),
        DOME_LAB("dome_lab", "Dome Lab", "A big white dome: a lab with two healing pods, a library, a loft with beds - a garage dome on one side and a landing pad on the other.", true, 18000),
        TRAINING_GROUNDS("training_grounds", "Training Grounds", "A sparring ring, a training hall with weights and dummies, a medical bay with three healing pods, an archery range and a round gravity room.", true, 14000),
        MOUNTAIN_DOJO("mountain_dojo", "Mountain Dojo", "A dojo hall under a sweeping roof, a red gate, cherry trees, a koi pond, stone lanterns and a sleeping hall.", true, 9000),
        DESERT_OASIS("desert_oasis", "Desert Oasis", "Sand and palms round a spring: a domed sandstone house, market stalls, and a little clinic with two healing pods.", true, 7000);
        public final String id, title, blurb;
        public final boolean loot;
        public final long price;
        Kind(String id, String title, String blurb, boolean loot, long price) { this.id = id; this.title = title; this.blurb = blurb; this.loot = loot; this.price = price; }
    }

    /** How far out (blocks) each one reaches from its middle, and how high above the ground. */
    static int reach(Kind k) { return switch (k) { case CABIN -> 14; case SKY_ISLAND -> 26; case VILLAGE -> 50; case CASTLE -> 50; case TREEHOUSE -> 20; case BUNKER -> 17; case LAKE_HOUSE -> 28; case DOME_LAB -> 26; case TRAINING_GROUNDS -> 28; case MOUNTAIN_DOJO -> 26; case DESERT_OASIS -> 24; }; }
    static int height(Kind k) { return switch (k) { case CABIN -> 20; case SKY_ISLAND -> SKY_Y + 14; case VILLAGE -> 16; case CASTLE -> 30; case TREEHOUSE -> 34; case BUNKER -> 8; case LAKE_HOUSE -> 14; case DOME_LAB -> 16; case TRAINING_GROUNDS -> 14; case MOUNTAIN_DOJO -> 16; case DESERT_OASIS -> 14; }; }
    /** How far down it goes. */
    static int depth(Kind k) { return k == Kind.BUNKER ? 16 : 8; }

    /** (Tests) bases built; healing pods placed with them. */
    public static int built, pods;
    /** (Tests) where the last kit's healing pods went (their lower halves). */
    public static final List<BlockPos> podsAt = new ArrayList<>();

    /** Why it can't go up here (null: it can). */
    public static String why(ServerLevel l, ServerPlayer p, BlockPos ground, Kind k) {
        if (l.dimension() != Level.OVERWORLD && l.dimension() != com.xenowarriors.recarnet.Recarnet.LEVEL) return "A base can only go up in the Overworld or the Recarnet";
        if (!com.xenowarriors.modes.ModeRules.canGrief(l) || com.xenowarriors.story.StoryScenes.inArea(p)) return "No base can go up here";
        if (ground.getY() + height(k) + 2 >= l.getMaxBuildHeight() || ground.getY() - depth(k) <= l.getMinBuildHeight()) return "Not at this height";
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
        /** A healing pod (two blocks tall) on the floor at (x, y, z), its door facing that way. */
        void pod(int x, int y, int z, Direction facing) {
            BlockState pod = com.xenowarriors.sky.ModBlocks.HEALING_POD.get().defaultBlockState().setValue(com.xenowarriors.gov.HealingPodBlock.FACING, facing);
            l.setBlock(o.offset(x, y, z), pod.setValue(com.xenowarriors.gov.HealingPodBlock.HALF, DoubleBlockHalf.LOWER), 2 | 16);
            l.setBlock(o.offset(x, y + 1, z), pod.setValue(com.xenowarriors.gov.HealingPodBlock.HALF, DoubleBlockHalf.UPPER), 2 | 16);
            pods++;
            podsAt.add(o.offset(x, y, z).immutable());
        }
        /** The same drawing, moved over (so a building can be drawn round its own middle). */
        Draw at(int x, int z) { return new Draw(l, o.offset(x, 0, z)); }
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
        podsAt.clear();
        BlockPos chest = switch (k) {
            case CABIN -> cabin(d);
            case SKY_ISLAND -> skyIsland(d);
            case VILLAGE -> village(d);
            case CASTLE -> castle(d);
            case TREEHOUSE -> treehouse(d);
            case BUNKER -> bunker(d);
            case LAKE_HOUSE -> lakeHouse(d);
            case DOME_LAB -> domeLab(d);
            case TRAINING_GROUNDS -> trainingGrounds(d);
            case MOUNTAIN_DOJO -> mountainDojo(d);
            case DESERT_OASIS -> desertOasis(d);
        };
        BlockPos at = ground.offset(chest);
        l.setBlock(at, com.xenowarriors.sky.ModBlocks.HOME_CHEST.get().defaultBlockState().setValue(HomeChestBlock.FACING, Direction.SOUTH), 3);
        if (!(l.getBlockEntity(at) instanceof HomeChestBlockEntity be)) return false;
        be.setOwner(p.getUUID());
        HomeBases.claim(l.getServer(), l, at, p.getUUID());
        com.xenowarriors.bot.BotHome.placed(p, l, at);
        if (k.loot) { List<ItemStack> loot = loot(k); for (int i = 0; i < loot.size() && i < be.getContainerSize(); i++) be.setItem(i, loot.get(i)); }
        HomeKeys.leaveIn(be);                                                    // (every kit: a Home Key in the chest)
        HomeBases.nameIfUnset(l.getServer(), l, at, k.title);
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
            case TREEHOUSE -> { l.add(new ItemStack(Items.BREAD, 16)); l.add(new ItemStack(Items.APPLE, 16)); l.add(new ItemStack(Items.OAK_SAPLING, 8)); l.add(new ItemStack(Items.LADDER, 16)); l.add(new ItemStack(Items.LANTERN, 8)); }
            case BUNKER -> {
                l.add(new ItemStack(Items.IRON_HELMET)); l.add(new ItemStack(Items.IRON_CHESTPLATE)); l.add(new ItemStack(Items.IRON_LEGGINGS)); l.add(new ItemStack(Items.IRON_BOOTS));
                l.add(new ItemStack(Items.CROSSBOW)); l.add(new ItemStack(Items.ARROW, 32)); l.add(new ItemStack(Items.IRON_SWORD)); l.add(new ItemStack(Items.SHIELD));
                l.add(new ItemStack(Items.COOKED_BEEF, 24)); l.add(new ItemStack(Items.BREAD, 24)); l.add(new ItemStack(Items.TORCH, 32)); l.add(new ItemStack(Items.REDSTONE, 16));
            }
            case LAKE_HOUSE -> { l.add(new ItemStack(Items.FISHING_ROD)); l.add(new ItemStack(Items.FISHING_ROD)); l.add(new ItemStack(Items.OAK_BOAT)); l.add(new ItemStack(Items.COOKED_COD, 16)); l.add(new ItemStack(Items.BREAD, 16)); l.add(new ItemStack(Items.WATER_BUCKET)); }
            case DOME_LAB -> {
                l.add(new ItemStack(Items.REDSTONE, 32)); l.add(new ItemStack(Items.IRON_INGOT, 16)); l.add(new ItemStack(Items.GLASS, 32)); l.add(new ItemStack(Items.LAPIS_LAZULI, 16));
                l.add(new ItemStack(Items.GLOWSTONE_DUST, 16)); l.add(new ItemStack(Items.BLAZE_POWDER, 4)); l.add(new ItemStack(Items.BREAD, 16)); l.add(new ItemStack(Items.BOOK, 8));
            }
            case TRAINING_GROUNDS -> { l.add(new ItemStack(Items.IRON_SWORD)); l.add(new ItemStack(Items.SHIELD)); l.add(new ItemStack(Items.BOW)); l.add(new ItemStack(Items.ARROW, 32)); l.add(new ItemStack(Items.COOKED_BEEF, 24)); l.add(new ItemStack(Items.GOLDEN_APPLE, 2)); }
            case MOUNTAIN_DOJO -> { l.add(new ItemStack(Items.BAMBOO, 16)); l.add(new ItemStack(Items.CHERRY_SAPLING, 4)); l.add(new ItemStack(Items.COOKED_SALMON, 16)); l.add(new ItemStack(Items.BREAD, 16)); l.add(new ItemStack(Items.IRON_SWORD)); }
            case DESERT_OASIS -> { l.add(new ItemStack(Items.MELON_SLICE, 24)); l.add(new ItemStack(Items.WATER_BUCKET)); l.add(new ItemStack(Items.CACTUS, 8)); l.add(new ItemStack(Items.BREAD, 16)); l.add(new ItemStack(Items.EMERALD, 4)); }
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

    // ------------------------------------------------------------------ the newer kits

    private static BlockState ladder(Direction facing) { return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing); }
    private static BlockState leaves(Block b) { return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true); }
    private static BlockState slab(Block b, SlabType t) { return b.defaultBlockState().setValue(SlabBlock.TYPE, t); }

    /**
     * Treehouse: a giant dark oak (3 x 3 trunk), a 15-wide deck at 12 up with a cabin round the trunk, a ladder up the
     * trunk from the ground into the cabin and on up to a lookout in the leaves; a rope bridge to a second tree's perch.
     */
    static BlockPos treehouse(Draw d) {
        d.ground(18, 34);
        int P = 12;                                                             // (the deck's height)
        // the second tree and its perch, east (first: the big canopy mustn't be cut by it)
        d.fill(14, 1, 0, 14, P + 4, 0, Blocks.OAK_LOG);
        for (int x = 12; x <= 16; x++) for (int z = -2; z <= 2; z++) if (Math.abs(x - 14) + Math.abs(z) <= 3 && !(x == 14 && z == 0)) d.set(x, P, z, Blocks.SPRUCE_PLANKS);
        for (int x = 11; x <= 17; x++) for (int z = -3; z <= 3; z++) for (int y = P + 4; y <= P + 8; y++) {
            int dx = x - 14, dy = y - (P + 6);
            if (dx * dx + z * z + dy * dy * 2 <= 10 && d.get(x, y, z).isAir()) d.set(x, y, z, leaves(Blocks.OAK_LEAVES));
        }
        d.set(15, P + 1, 1, Blocks.BARREL); d.set(13, P + 1, -1, Blocks.LANTERN); d.set(16, P + 1, -1, Blocks.TARGET);
        // the big trunk, with roots
        d.fill(-1, 1, -1, 1, 26, 1, Blocks.DARK_OAK_LOG);
        for (int[] q : new int[][]{{-2, 0}, {2, 0}, {0, -2}, {0, 2}}) d.fill(q[0], 1, q[1], q[0], 2, q[1], Blocks.DARK_OAK_LOG);
        d.set(-2, 1, -2, Blocks.DARK_OAK_LOG); d.set(2, 1, 2, Blocks.DARK_OAK_LOG);
        // the deck, its rails, and the rope bridge east
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            int dd = x * x + z * z;
            if (dd > 52 || (Math.abs(x) <= 1 && Math.abs(z) <= 1)) continue;
            d.set(x, P, z, Blocks.SPRUCE_PLANKS);
            if (dd > 40 && !(z == 0 && x > 0)) d.set(x, P + 1, z, Blocks.SPRUCE_FENCE);
        }
        for (int x = 8; x <= 11; x++) {
            d.set(x, P, 0, slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
            d.set(x, P + 1, -1, Blocks.SPRUCE_FENCE); d.set(x, P + 1, 1, Blocks.SPRUCE_FENCE);
        }
        for (int[] q : new int[][]{{-5, -5}, {5, -5}, {-5, 5}, {5, 5}}) d.fill(q[0], 1, q[1], q[0], P - 1, q[1], Blocks.SPRUCE_LOG);   // (posts under the deck)
        // the cabin round the trunk: 9 x 9
        d.walls(-4, P + 1, -4, 4, P + 5, 4, Blocks.SPRUCE_PLANKS);
        for (int[] q : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) d.fill(q[0], P + 1, q[1], q[0], P + 5, q[1], Blocks.STRIPPED_DARK_OAK_LOG);
        for (int k : new int[]{-2, 2}) { d.fill(k, P + 2, -4, k, P + 3, -4, Blocks.GLASS_PANE); d.fill(k, P + 2, 4, k, P + 3, 4, Blocks.GLASS_PANE); d.fill(-4, P + 2, k, -4, P + 3, k, Blocks.GLASS_PANE); d.fill(4, P + 2, k, 4, P + 3, k, Blocks.GLASS_PANE); }
        d.door(4, P + 1, 0, Blocks.SPRUCE_DOOR, Direction.EAST);                 // (out onto the bridge side)
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) if (!(Math.abs(x) <= 1 && Math.abs(z) <= 1)) d.set(x, P + 6, z, slab(Blocks.DARK_OAK_SLAB, SlabType.BOTTOM));
        // the ladder: up the trunk's south face from the ground, through the deck into the cabin
        d.set(0, P, 2, Blocks.AIR);
        for (int y = 1; y <= P + 1; y++) d.set(0, y, 2, ladder(Direction.SOUTH));
        // and on up its north face, through the roof, to the lookout
        int L = P + 9;
        d.set(0, P + 6, -2, Blocks.AIR);
        for (int y = P + 1; y <= L; y++) d.set(0, y, -2, ladder(Direction.NORTH));
        d.set(0, L + 1, -2, ladder(Direction.NORTH));                             // (one above the lookout's floor: easy to step off)
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            if ((Math.abs(x) <= 1 && Math.abs(z) <= 1) || (x == 0 && z == -2) || x * x + z * z > 12) continue;
            d.set(x, L, z, Blocks.SPRUCE_PLANKS);
            if (x * x + z * z > 6) d.set(x, L + 1, z, Blocks.SPRUCE_FENCE);
        }
        d.set(2, L + 1, 2, Blocks.LANTERN); d.set(-2, L + 1, 2, Blocks.LANTERN);
        // the canopy over it all
        for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) for (int y = L + 2; y <= L + 11; y++) {
            int dy = y - (L + 6);
            if (x * x + z * z + dy * dy * 3 <= 70 && d.get(x, y, z).isAir()) d.set(x, y, z, leaves(Blocks.DARK_OAK_LEAVES));
        }
        // inside: a bed, the kitchen corner, a table
        d.bed(-3, P + 1, -3, Blocks.GREEN_BED, Direction.NORTH);
        d.bed(-3, P + 1, 3, Blocks.GREEN_BED, Direction.SOUTH);
        d.set(3, P + 1, -3, Blocks.CRAFTING_TABLE); d.set(2, P + 1, -3, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
        d.set(-3, P + 1, 0, Blocks.BARREL); d.set(-2, P + 5, -2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));   // (hung from the roof)
        d.set(2, P + 5, 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        d.set(-6, P + 1, -2, Blocks.LANTERN); d.set(-6, P + 1, 2, Blocks.LANTERN);
        return new BlockPos(3, P + 1, 3);
    }

    /**
     * Underground Bunker: a hatch hut on the surface and a ladder 13 down to a sealed shell of rooms - the command hall
     * (with the Home Chest), an armory, bunks, a grow room under glowstone, and a generator's lamps overhead.
     */
    static BlockPos bunker(Draw d) {
        d.ground(10, 8);
        int F = -13, C = -7;                                                    // (the floor and the ceiling inside)
        d.fill(-16, F - 1, -12, 16, C + 2, 12, Blocks.POLISHED_DEEPSLATE);       // the shell
        d.fill(-15, F + 1, -11, 15, C, 11, Blocks.AIR);
        d.fill(-15, F, -11, 15, F, 11, Blocks.POLISHED_DEEPSLATE);
        for (int x = -15; x <= 15; x++) for (int z = -11; z <= 11; z++) if ((x + z) % 2 == 0) d.set(x, F, z, Blocks.DEEPSLATE_TILES);
        // the walls between the rooms, with doorways
        d.fill(-7, F + 1, -11, -7, C, 11, Blocks.DEEPSLATE_BRICKS); d.fill(7, F + 1, -11, 7, C, 11, Blocks.DEEPSLATE_BRICKS);
        d.fill(7, F + 1, 1, 15, C, 1, Blocks.DEEPSLATE_BRICKS);
        d.fill(-7, F + 1, 0, -7, F + 2, 0, Blocks.AIR); d.fill(7, F + 1, -5, 7, F + 2, -5, Blocks.AIR); d.fill(7, F + 1, 5, 7, F + 2, 5, Blocks.AIR);
        // the generator's lamps: lit by redstone blocks set into the ceiling over them
        for (int x = -12; x <= 12; x += 4) for (int z = -8; z <= 8; z += 4) {
            if (x == -8 || x == 8 || (x == 0 && z == -8)) continue;              // (the walls; the shaft)
            d.set(x, C, z, Blocks.REDSTONE_LAMP);
            d.set(x, C + 1, z, Blocks.REDSTONE_BLOCK);
        }
        // the hatch hut up top, and the shaft down (a ladder on its north side)
        d.fill(-2, 0, -11, 2, 0, -6, Blocks.STONE_BRICKS);
        d.walls(-2, 1, -11, 2, 4, -6, Blocks.STONE_BRICKS);
        d.fill(-1, 1, -10, 1, 4, -7, Blocks.AIR);
        d.fill(-2, 5, -11, 2, 5, -6, slab(Blocks.STONE_BRICK_SLAB, SlabType.BOTTOM));
        d.door(0, 1, -6, Blocks.SPRUCE_DOOR, Direction.SOUTH);
        d.set(-1, 3, -7, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        for (int y = F + 1; y <= 1; y++) d.set(0, y, -10, Blocks.STONE_BRICKS);   // (what the ladder hangs on)
        for (int y = F + 1; y <= 0; y++) {
            for (int[] q : new int[][]{{-1, -9}, {1, -9}, {0, -8}}) if (y > C) d.set(q[0], y, q[1], Blocks.STONE_BRICKS);   // (the shaft's sides, down through the earth)
            d.set(0, y, -9, ladder(Direction.SOUTH));
        }
        d.set(0, 1, -9, ladder(Direction.SOUTH));
        // the command hall (two healing pods by the ladder)
        d.pod(-4, F + 1, -10, Direction.SOUTH); d.pod(4, F + 1, -10, Direction.SOUTH);
        d.set(-3, F + 1, -6, Blocks.CRAFTING_TABLE); d.set(-2, F + 1, -6, Blocks.CARTOGRAPHY_TABLE); d.set(2, F + 1, -6, Blocks.LECTERN);
        d.fill(-2, F + 1, 3, 2, F + 1, 3, Blocks.DARK_OAK_PLANKS);
        for (int x = -2; x <= 2; x += 2) { d.stair(x, F + 1, 2, Blocks.DARK_OAK_STAIRS, Direction.SOUTH); }
        d.set(-5, F + 1, 9, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.NORTH));
        d.set(-4, F + 1, 9, Blocks.SMOKER.defaultBlockState().setValue(SmokerBlock.FACING, Direction.NORTH));
        d.set(4, F + 1, 9, Blocks.BARREL); d.set(5, F + 1, 9, Blocks.BARREL);
        // the armory (west)
        d.set(-14, F + 1, -9, Blocks.ANVIL); d.set(-14, F + 1, -7, Blocks.GRINDSTONE); d.set(-14, F + 1, -5, Blocks.SMITHING_TABLE);
        d.set(-14, F + 1, -3, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlastFurnaceBlock.FACING, Direction.EAST));
        for (int z = 2; z <= 10; z += 2) { d.set(-14, F + 1, z, Blocks.BARREL); d.set(-14, F + 2, z, Blocks.BARREL); }
        d.fill(-12, F + 1, 9, -9, F + 1, 9, Blocks.TARGET);
        // the bunks (east, north half): bunk beds two high
        for (int x = 9; x <= 14; x += 2) {
            d.bed(x, F + 1, -10, Blocks.GRAY_BED, Direction.NORTH);
            d.set(x, F + 3, -9, Blocks.DARK_OAK_PLANKS); d.set(x, F + 3, -10, Blocks.DARK_OAK_PLANKS);
            d.bed(x, F + 4, -10, Blocks.GRAY_BED, Direction.NORTH);
        }
        d.set(14, F + 1, -1, Blocks.BARREL); d.set(9, F + 1, -1, Blocks.BARREL);
        // the grow room (east, south half): a field under glowstone
        d.farm(9, F, 4, 6, 6);
        for (int x = 9; x <= 14; x += 2) for (int z = 4; z <= 9; z += 2) d.set(x, C, z, Blocks.GLOWSTONE);
        return new BlockPos(0, F + 1, 0);
    }

    /** Lake House: a bright two-room house by its own lake - a deck over the water, a long dock and a boathouse at its end. */
    static BlockPos lakeHouse(Draw d) {
        d.ground(28, 16);
        // the lake: south of the house, 3 deep, a sandy bed
        int cz = 17;
        for (int x = -18; x <= 18; x++) for (int z = 6; z <= 28; z++) {
            double e = x * x / 324.0 + (z - cz) * (z - cz) / 100.0;
            if (e > 1) continue;
            boolean shore = e > 0.8;
            d.set(x, 0, z, Blocks.WATER); d.set(x, -1, z, shore ? Blocks.SAND : Blocks.WATER); d.set(x, -2, z, shore ? Blocks.SAND : Blocks.WATER);
            d.set(x, shore ? -2 : -3, z, Blocks.SAND); d.set(x, -4, z, Blocks.CLAY);
            if (!shore && (x * 7 + z * 3) % 11 == 0) d.set(x, -2, z, Blocks.SEAGRASS);
        }
        // the house: 15 x 13 of birch, a gable roof
        int X = 7, Z = 6;
        d.fill(-X, 0, -Z, X, 0, Z, Blocks.BIRCH_PLANKS);
        d.walls(-X, 1, -Z, X, 5, Z, Blocks.BIRCH_PLANKS);
        for (int x = -X; x <= X; x += X) for (int z : new int[]{-Z, Z}) d.fill(x, 1, z, x, 5, z, Blocks.STRIPPED_BIRCH_LOG);
        for (int z : new int[]{-Z, Z}) for (int x : new int[]{-X, X}) d.fill(x, 1, z, x, 5, z, Blocks.STRIPPED_BIRCH_LOG);
        d.fill(-X + 1, 1, -Z + 1, X - 1, 5, Z - 1, Blocks.AIR);
        d.fill(-5, 2, Z, 5, 4, Z, Blocks.GLASS_PANE);                             // (the big windows over the lake)
        d.door(0, 1, Z, Blocks.BIRCH_DOOR, Direction.SOUTH);
        for (int x : new int[]{-4, 4}) d.fill(x, 2, -Z, x, 3, -Z, Blocks.GLASS_PANE);
        for (int z : new int[]{-3, 3}) for (int x : new int[]{-X, X}) d.fill(x, 2, z, x, 3, z, Blocks.GLASS_PANE);
        d.door(-X, 1, 4, Blocks.BIRCH_DOOR, Direction.WEST);
        roof(d, -X - 1, X + 1, -Z - 1, Z + 1, 6, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS);
        // inside: the living room (a fireplace, sofas), the kitchen, the bedroom behind a wall
        d.fill(2, 1, -Z + 1, 2, 5, Z - 1, Blocks.BIRCH_PLANKS);
        d.door(2, 1, 0, Blocks.BIRCH_DOOR, Direction.EAST);
        d.bed(X - 1, 1, -Z + 2, Blocks.LIGHT_BLUE_BED, Direction.NORTH);
        d.bed(X - 3, 1, -Z + 2, Blocks.LIGHT_BLUE_BED, Direction.NORTH);
        d.set(X - 1, 1, Z - 1, Blocks.BARREL); d.set(X - 2, 1, Z - 1, Blocks.BOOKSHELF); d.set(4, 4, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        d.fill(-X + 1, 1, -1, -X + 1, 3, 1, Blocks.BRICKS);
        d.set(-X + 1, 1, 0, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, false)); d.set(-X + 1, 2, 0, Blocks.AIR);
        d.stair(-3, 1, 3, Blocks.BIRCH_STAIRS, Direction.NORTH); d.stair(-2, 1, 3, Blocks.BIRCH_STAIRS, Direction.NORTH);
        d.set(-4, 1, -Z + 1, Blocks.CRAFTING_TABLE); d.set(-3, 1, -Z + 1, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
        d.set(-2, 1, -Z + 1, Blocks.SMOKER.defaultBlockState().setValue(SmokerBlock.FACING, Direction.SOUTH)); d.set(-1, 1, -Z + 1, Blocks.BARREL);
        d.set(-3, 4, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // the deck out over the water, the dock, the boathouse
        d.fill(-6, 0, Z + 1, 6, 0, Z + 4, Blocks.SPRUCE_PLANKS);
        for (int x = -6; x <= 6; x++) d.set(x, 1, Z + 4, x == 0 || x == 1 ? Blocks.AIR : Blocks.SPRUCE_FENCE);
        for (int z = Z + 1; z <= Z + 3; z++) { d.set(-6, 1, z, Blocks.SPRUCE_FENCE); d.set(6, 1, z, Blocks.SPRUCE_FENCE); }
        d.set(-5, 1, Z + 2, Blocks.LANTERN); d.set(5, 1, Z + 2, Blocks.LANTERN);
        for (int z = Z + 5; z <= 23; z++) { d.set(0, 0, z, Blocks.SPRUCE_PLANKS); d.set(1, 0, z, Blocks.SPRUCE_PLANKS); if (z % 4 == 0) { d.fill(-1, -3, z, -1, 1, z, Blocks.SPRUCE_LOG); d.fill(2, -3, z, 2, 1, z, Blocks.SPRUCE_LOG); } }
        for (int[] q : new int[][]{{-2, 20}, {3, 20}, {-2, 25}, {3, 25}}) d.fill(q[0], -3, q[1], q[0], 3, q[1], Blocks.SPRUCE_LOG);
        d.fill(-3, 4, 19, 4, 4, 26, slab(Blocks.SPRUCE_SLAB, SlabType.BOTTOM));
        d.fill(-2, 0, 24, 3, 0, 25, Blocks.SPRUCE_PLANKS);
        d.set(2, 1, 24, Blocks.BARREL); d.set(-2, 3, 22, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // a few trees round the back
        for (int[] q : new int[][]{{-14, -10}, {12, -12}, {-20, 2}, {20, -2}}) d.tree(q[0], 1, q[1]);
        return new BlockPos(-4, 1, -2);
    }

    /**
     * Dome Lab: a big white dome (a window band and a yellow ring round it) - the lab floor, a library, a loft with beds
     * up a ladder - a small garage dome on its east side and a landing pad to the west.
     */
    static BlockPos domeLab(Draw d) {
        d.ground(25, 16);
        int R = 11;
        dome(d, 0, 0, R);
        // the floor, a yellow ring, the window band, the door (south)
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) if (x * x + z * z <= (R - 1) * (R - 1)) d.set(x, 0, z, x * x + z * z <= 9 ? Blocks.YELLOW_CONCRETE : Blocks.SMOOTH_STONE);
        for (int x = -R - 1; x <= R + 1; x++) for (int z = -R - 1; z <= R + 1; z++) {
            double r = Math.sqrt(x * x + z * z);
            for (int y = 1; y <= R; y++) {
                if (!d.get(x, y, z).is(Blocks.WHITE_CONCRETE)) continue;
                if (y == 1) d.set(x, y, z, Blocks.YELLOW_CONCRETE);
                else if ((y == 3 || y == 4) && r > R - 2) d.set(x, y, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
            }
        }
        d.door(0, 1, R, Blocks.IRON_DOOR, Direction.SOUTH);                      // (in the shell itself; pressure plates either side open it)
        d.set(0, 0, R + 1, Blocks.SMOOTH_STONE); d.set(0, 1, R + 1, Blocks.STONE_PRESSURE_PLATE); d.set(0, 1, R - 1, Blocks.STONE_PRESSURE_PLATE);
        // the loft: a ring at 6 up, a ladder up to it
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
            double r = Math.sqrt(x * x + z * z);
            if (r >= 4 && r <= R - 2.6 && z < 0) d.set(x, 6, z, slab(Blocks.SMOOTH_QUARTZ_SLAB, SlabType.TOP));
        }
        for (int y = 1; y <= 6; y++) { d.set(0, y, -4, Blocks.QUARTZ_PILLAR); d.set(0, y, -3, ladder(Direction.SOUTH)); }
        d.set(0, 6, -3, ladder(Direction.SOUTH)); d.set(0, 7, -4, Blocks.AIR);
        d.bed(-4, 7, -6, Blocks.YELLOW_BED, Direction.NORTH); d.bed(4, 7, -6, Blocks.YELLOW_BED, Direction.NORTH);
        d.set(-2, 7, -7, Blocks.BARREL); d.set(2, 7, -7, Blocks.BARREL);
        // the lab (west half): brewing, enchanting, redstone lamps lit from below the floor
        d.set(-7, 1, -2, Blocks.BREWING_STAND); d.set(-7, 1, 0, Blocks.CAULDRON); d.set(-7, 1, 2, Blocks.CRAFTING_TABLE);
        d.set(-6, 1, 4, Blocks.SMITHING_TABLE); d.set(-5, 1, 6, Blocks.STONECUTTER);
        for (int z = -3; z <= 3; z += 3) { d.set(-9, 1, z, Blocks.REDSTONE_LAMP); d.set(-9, 0, z, Blocks.REDSTONE_BLOCK); }
        d.pod(-6, 1, -6, Direction.EAST); d.pod(-4, 1, -8, Direction.SOUTH);                   // (two healing pods in the lab)
        // the library (east half): an enchanting table in its ring of shelves
        d.set(6, 1, 0, Blocks.ENCHANTING_TABLE);
        for (int x = 4; x <= 8; x++) for (int z = -2; z <= 2; z++) if ((x == 4 || x == 8 || Math.abs(z) == 2) && !(x == 4 && z == 0)) d.set(x, 1, z, Blocks.BOOKSHELF);
        d.set(5, 1, 4, Blocks.LECTERN); d.set(7, 1, 4, Blocks.CARTOGRAPHY_TABLE);
        // the light up top
        d.fill(-1, R - 1, -1, 1, R - 1, 1, Blocks.GLOWSTONE);
        for (int[] q : new int[][]{{-5, 5}, {5, 6}, {-3, -7}, {3, -7}}) d.set(q[0], 1, q[1], Blocks.LANTERN);
        // the garage dome (east), open toward the front
        int gx = 18;
        dome(d, gx, 0, 6);
        for (int x = gx - 5; x <= gx + 5; x++) for (int z = -5; z <= 5; z++) if ((x - gx) * (x - gx) + z * z <= 25) d.set(x, 0, z, Blocks.IRON_BLOCK);
        for (int y = 1; y <= 3; y++) for (int x = gx - 2; x <= gx + 2; x++) for (int z = 3; z <= 7; z++) if (d.get(x, y, z).is(Blocks.WHITE_CONCRETE)) d.set(x, y, z, Blocks.AIR);
        d.set(gx, 5, 0, Blocks.GLOWSTONE); d.set(gx - 4, 1, -2, Blocks.ANVIL); d.set(gx + 4, 1, -2, Blocks.BARREL);
        // the landing pad (west)
        for (int x = -24; x <= -12; x++) for (int z = -6; z <= 6; z++) {
            int dx = x + 18;
            if (dx * dx + z * z > 36) continue;
            boolean h = (Math.abs(dx) == 2 && Math.abs(z) <= 2) || (z == 0 && Math.abs(dx) <= 2);
            d.set(x, 0, z, h ? Blocks.YELLOW_CONCRETE : dx * dx + z * z > 25 ? Blocks.YELLOW_CONCRETE : Blocks.GRAY_CONCRETE);
        }
        return new BlockPos(0, 1, 2);
    }

    /**
     * Training Grounds: a raised sparring ring in the middle; north, a training hall (weights, dummies, a medical bay with
     * three healing pods, the Home Chest); south, an archery range; east, a round gravity room; west, bunks.
     */
    static BlockPos trainingGrounds(Draw d) {
        d.ground(28, 18);
        // the ring: stone bricks, a smooth floor a step up, posts and chains round it
        for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) {
            int dd = x * x + z * z;
            if (dd > 81) continue;
            d.set(x, 0, z, dd > 64 ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE);
            d.set(x, 1, z, dd > 64 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }
        for (int[] q : new int[][]{{-6, -6}, {6, -6}, {-6, 6}, {6, 6}}) { d.fill(q[0], 2, q[1], q[0], 4, q[1], Blocks.STONE_BRICK_WALL); d.set(q[0], 5, q[1], Blocks.LANTERN); }
        // the hall to the north: 21 x 11
        Draw h = d.at(0, -20);
        h.fill(-10, 0, -5, 10, 0, 5, Blocks.POLISHED_ANDESITE);
        h.walls(-10, 1, -5, 10, 5, 5, Blocks.STONE_BRICKS);
        h.fill(-9, 1, -4, 9, 5, 4, Blocks.AIR);
        for (int x = -8; x <= 8; x += 4) { h.fill(x, 2, -5, x, 3, -5, Blocks.GLASS_PANE); h.fill(x, 2, 5, x, 3, 5, Blocks.GLASS_PANE); }
        h.door(0, 1, 5, Blocks.SPRUCE_DOOR, Direction.SOUTH);
        roof(h, -11, 11, -6, 6, 6, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS);
        // its left half: weights and dummies; its right half: the medical bay behind a glass wall
        for (int x = -8; x <= -3; x += 2) h.set(x, 1, -3, Blocks.ANVIL);
        for (int x = -8; x <= -2; x += 3) { h.set(x, 1, 2, Blocks.HAY_BLOCK); h.set(x, 2, 2, Blocks.TARGET); h.set(x, 3, 2, Blocks.CARVED_PUMPKIN); }
        h.fill(3, 1, -4, 3, 4, 4, Blocks.WHITE_STAINED_GLASS);
        h.set(3, 1, 0, Blocks.AIR); h.set(3, 2, 0, Blocks.AIR);
        h.pod(5, 1, -4, Direction.SOUTH); h.pod(7, 1, -4, Direction.SOUTH); h.pod(9, 1, -4, Direction.SOUTH);
        h.fill(4, 0, -4, 9, 0, 4, Blocks.WHITE_CONCRETE);
        h.set(9, 1, 3, Blocks.BREWING_STAND); h.set(8, 1, 4, Blocks.CAULDRON);
        for (int x : new int[]{-1, 6}) { h.fill(x, 6, 0, x, 11, 0, Blocks.CHAIN); h.set(x, 5, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true)); }   // (hung on chains from the ridge)
        // the archery range south: targets in a row, a shooting line
        for (int x = -8; x <= 8; x += 4) { d.set(x, 1, 24, Blocks.HAY_BLOCK); d.set(x, 2, 24, Blocks.TARGET); }
        d.fill(-9, 0, 14, 9, 0, 14, Blocks.STONE_BRICKS);
        // the gravity room east: a round iron room, a lodestone in its middle
        Draw g = d.at(20, 0);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            int dd = x * x + z * z;
            if (dd > 25) continue;
            g.set(x, 0, z, dd <= 1 ? Blocks.LODESTONE : Blocks.POLISHED_DEEPSLATE);
            if (dd > 16) g.fill(x, 1, z, x, 4, z, (x + z) % 3 == 0 ? Blocks.TINTED_GLASS : Blocks.IRON_BLOCK);
            else g.fill(x, 1, z, x, 4, z, Blocks.AIR);
            g.set(x, 5, z, Blocks.IRON_BLOCK);
        }
        g.set(0, 4, 0, Blocks.GLOWSTONE);
        g.set(-5, 1, 0, Blocks.AIR); g.set(-5, 2, 0, Blocks.AIR);
        // the bunks west
        Draw w = d.at(-20, 0);
        w.fill(-4, 0, -6, 4, 0, 6, Blocks.SPRUCE_PLANKS);
        w.walls(-4, 1, -6, 4, 4, 6, Blocks.SPRUCE_PLANKS);
        w.fill(-3, 1, -5, 3, 4, 5, Blocks.AIR);
        w.fill(-4, 5, -6, 4, 5, 6, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        w.door(4, 1, 0, Blocks.SPRUCE_DOOR, Direction.EAST);
        for (int z = -4; z <= 4; z += 2) w.bed(-3, 1, z, Blocks.RED_BED, Direction.WEST);
        w.set(0, 4, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        return new BlockPos(-6, 1, -20);
    }

    /** Mountain Dojo: a dojo hall under a sweeping roof, a red gate before it, cherry trees, a koi pond, stone lanterns, a sleeping hall. */
    static BlockPos mountainDojo(Draw d) {
        d.ground(26, 20);
        // the path and the red gate
        for (int z = 7; z <= 24; z++) for (int x = -1; x <= 1; x++) d.set(x, 0, z, Blocks.GRAVEL);
        for (int sx : new int[]{-3, 3}) d.fill(sx, 1, 18, sx, 6, 18, Blocks.RED_TERRACOTTA);
        d.fill(-5, 7, 18, 5, 7, 18, Blocks.RED_TERRACOTTA);
        d.fill(-6, 8, 18, 6, 8, 18, Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        d.fill(-3, 5, 18, 3, 5, 18, Blocks.RED_TERRACOTTA);
        // the dojo hall: 19 x 13, white walls in a dark frame, a wide sweeping roof
        int X = 9, Z = 6;
        d.fill(-X, 0, -Z, X, 0, Z, Blocks.SPRUCE_PLANKS);
        d.walls(-X, 1, -Z, X, 5, Z, Blocks.WHITE_TERRACOTTA);
        for (int x = -X; x <= X; x += 3) for (int z : new int[]{-Z, Z}) d.fill(x, 1, z, x, 5, z, Blocks.DARK_OAK_LOG);
        for (int z = -Z; z <= Z; z += 3) for (int x : new int[]{-X, X}) d.fill(x, 1, z, x, 5, z, Blocks.DARK_OAK_LOG);
        d.fill(-X + 1, 1, -Z + 1, X - 1, 5, Z - 1, Blocks.AIR);
        d.fill(-X + 1, 0, -Z + 1, X - 1, 0, Z - 1, Blocks.STRIPPED_BAMBOO_BLOCK);   // (a mat floor)
        for (int x = -X + 2; x <= X - 2; x += 3) { d.fill(x, 2, Z, x, 3, Z, Blocks.AIR); }
        d.fill(-1, 1, Z, 1, 3, Z, Blocks.AIR);
        roof(d, -X - 2, X + 2, -Z - 2, Z + 2, 6, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS);
        for (int x = -X - 2; x <= X + 2; x += X * 2 + 4) for (int z : new int[]{-Z - 2, Z + 2}) d.set(x, 6, z, Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));   // (the eaves turn up at the corners)
        // inside: the scroll wall, the sparring mats, weapon racks
        d.fill(-4, 2, -Z + 1, 4, 4, -Z + 1, Blocks.BOOKSHELF);
        d.set(0, 3, -Z + 2, Blocks.RED_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING, Direction.SOUTH));
        for (int x : new int[]{-7, 7}) { d.set(x, 1, -3, Blocks.SPRUCE_FENCE); d.set(x, 2, -3, Blocks.SPRUCE_FENCE); d.set(x, 3, -3, Blocks.LIGHTNING_ROD); }   // (weapon racks)
        for (int x : new int[]{-3, 3}) { d.fill(x, 6, 0, x, 13, 0, Blocks.CHAIN); d.set(x, 5, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true)); }   // (hung on chains from the ridge)
        // the sleeping hall behind: a long low building
        Draw sl = d.at(0, -14);
        sl.fill(-7, 0, -3, 7, 0, 3, Blocks.SPRUCE_PLANKS);
        sl.walls(-7, 1, -3, 7, 3, 3, Blocks.WHITE_TERRACOTTA);
        sl.fill(-6, 1, -2, 6, 3, 2, Blocks.AIR);
        roof(sl, -8, 8, -4, 4, 4, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS);
        sl.door(0, 1, 3, Blocks.SPRUCE_DOOR, Direction.SOUTH);
        for (int x = -5; x <= 5; x += 2) if (x != 1 && x != -1) sl.bed(x, 1, -2, Blocks.WHITE_BED, Direction.NORTH);
        sl.set(6, 1, 2, Blocks.BARREL); sl.set(-6, 1, 2, Blocks.LANTERN);
        // the koi pond (east), lily pads; cherry trees; stone lanterns along the path
        for (int x = 12; x <= 22; x++) for (int z = -4; z <= 6; z++) {
            double e = (x - 17) * (x - 17) / 25.0 + (z - 1) * (z - 1) / 25.0;
            if (e > 1) continue;
            d.set(x, 0, z, Blocks.WATER); d.set(x, -1, z, e > 0.7 ? Blocks.GRAVEL : Blocks.WATER); d.set(x, -2, z, Blocks.CLAY);
            if ((x * 5 + z * 3) % 9 == 0 && e < 0.7) d.set(x, 1, z, Blocks.LILY_PAD);
        }
        for (int[] q : new int[][]{{-16, 6}, {-14, -8}, {-20, 0}, {16, 14}, {-12, 16}}) cherry(d, q[0], 1, q[1]);
        for (int z = 10; z <= 22; z += 6) for (int sx : new int[]{-3, 3}) { d.set(sx, 1, z, Blocks.STONE_BRICK_WALL); d.set(sx, 2, z, Blocks.LANTERN); }
        for (int z = -10; z <= 10; z += 2) { d.fill(-24, 1, z, -24, 4, z, Blocks.BAMBOO_BLOCK); }
        return new BlockPos(5, 1, -3);
    }

    /** A cherry tree. */
    private static void cherry(Draw d, int x, int y, int z) {
        for (int dy = 0; dy < 5; dy++) d.set(x, y + dy, z, Blocks.CHERRY_LOG);
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = 3; dy <= 6; dy++) {
            int r = dy >= 6 ? 1 : dy == 3 ? 2 : 3;
            if (dx * dx + dz * dz > r * r + 1) continue;
            if (d.get(x + dx, y + dy, z + dz).isAir()) d.set(x + dx, y + dy, z + dz, Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        }
    }

    /** Desert Oasis: sand and palms round a spring - a domed sandstone house, market stalls, a little clinic with two healing pods. */
    static BlockPos desertOasis(Draw d) {
        d.ground(24, 18);
        for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) if (x * x + z * z <= 576) { d.set(x, 0, z, Blocks.SAND); d.set(x, -1, z, Blocks.SANDSTONE); }
        // the spring in the middle
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
            int dd = x * x + z * z;
            if (dd > 36) continue;
            if (dd > 25) { d.set(x, 0, z, Blocks.SMOOTH_SANDSTONE); continue; }
            d.set(x, 0, z, Blocks.WATER); d.set(x, -1, z, Blocks.WATER); d.set(x, -2, z, Blocks.SAND);
        }
        for (int[] q : new int[][]{{-8, -3}, {8, 2}, {-3, 8}, {9, -8}, {-20, 0}, {15, -14}}) palm(d, q[0], 1, q[1]);
        // the house north: sandstone with a dome
        Draw h = d.at(0, -16);
        h.fill(-6, 0, -5, 6, 0, 5, Blocks.SMOOTH_SANDSTONE);
        h.walls(-6, 1, -5, 6, 5, 5, Blocks.CUT_SANDSTONE);
        h.fill(-5, 1, -4, 5, 5, 4, Blocks.AIR);
        h.fill(-6, 6, -5, 6, 6, 5, Blocks.SMOOTH_SANDSTONE);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = 7; y <= 10; y++) {
            double dd = Math.sqrt(x * x + z * z + (y - 6.5) * (y - 6.5) * 1.6);
            if (dd <= 4.6 && dd > 3.6) h.set(x, y, z, Blocks.SMOOTH_SANDSTONE);
        }
        h.set(0, 10, 0, Blocks.GOLD_BLOCK);
        for (int x : new int[]{-3, 3}) { h.fill(x, 2, 5, x, 3, 5, Blocks.AIR); h.fill(x, 2, -5, x, 3, -5, Blocks.AIR); }
        h.fill(-1, 1, 5, 1, 3, 5, Blocks.AIR);
        h.set(-4, 1, -3, Blocks.CRAFTING_TABLE); h.set(-3, 1, -4, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
        h.bed(4, 1, -3, Blocks.ORANGE_BED, Direction.NORTH); h.set(2, 1, -4, Blocks.BARREL);
        for (int x = -5; x <= 5; x += 2) h.set(x, 1, 3, Blocks.YELLOW_CARPET);
        h.set(0, 5, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // market stalls east: posts and wool awnings
        Block[] cols = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.LIGHT_BLUE_WOOL};
        for (int i = 0; i < 3; i++) {
            int z = -8 + i * 7;
            for (int[] q : new int[][]{{13, z - 2}, {17, z - 2}, {13, z + 2}, {17, z + 2}}) d.fill(q[0], 1, q[1], q[0], 3, q[1], Blocks.OAK_FENCE);
            d.fill(13, 4, z - 2, 17, 4, z + 2, cols[i]);
            d.fill(14, 1, z - 1, 16, 1, z - 1, Blocks.BARREL);
        }
        // the clinic south-west: two healing pods
        Draw c = d.at(-14, 12);
        c.fill(-4, 0, -3, 4, 0, 3, Blocks.WHITE_CONCRETE);
        c.walls(-4, 1, -3, 4, 4, 3, Blocks.SMOOTH_SANDSTONE);
        c.fill(-3, 1, -2, 3, 4, 2, Blocks.AIR);
        c.fill(-4, 5, -3, 4, 5, 3, Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        c.door(4, 1, 0, Blocks.BIRCH_DOOR, Direction.EAST);
        c.fill(-4, 3, 0, -4, 3, 0, Blocks.RED_STAINED_GLASS);
        c.pod(-2, 1, -2, Direction.SOUTH); c.pod(0, 1, -2, Direction.SOUTH);
        c.set(2, 1, 2, Blocks.BREWING_STAND); c.set(0, 4, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        return new BlockPos(-3, 1, -18);
    }

    /** A palm: a leaning trunk and a crown of leaves. */
    private static void palm(Draw d, int x, int y, int z) {
        for (int dy = 0; dy < 6; dy++) d.set(x + (dy >= 4 ? 1 : 0), y + dy, z, Blocks.JUNGLE_LOG);
        int tx = x + 1, ty = y + 6;
        d.set(tx, ty, z, Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        for (int[] q : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
            for (int k = 1; k <= 3; k++) d.set(tx + q[0] * k, ty - (k == 3 ? 1 : 0), z + q[1] * k, Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
    }

    /** A hemisphere shell of white concrete, radius r, centred at (cx, 0, cz). */
    private static void dome(Draw d, int cx, int cz, int r) {
        for (int x = -r - 1; x <= r + 1; x++) for (int z = -r - 1; z <= r + 1; z++) for (int y = 1; y <= r + 1; y++) {
            double dd = Math.sqrt(x * x + z * z + (y - 0.5) * (y - 0.5));
            if (dd <= r + 0.5 && dd > r - 0.5) d.set(cx + x, y, cz + z, Blocks.WHITE_CONCRETE);
            else if (dd <= r - 0.5) d.set(cx + x, y, cz + z, Blocks.AIR);
        }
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
