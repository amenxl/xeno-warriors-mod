package com.xenowarriors.story;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Story Mode's places, built in the Tower dimension far from the Tower floors and Journey's paths (one row of places per
 * party slot): the Sky Patrol hideout, Aurora's streets, the SR hideout, the Royal Capital, a sky island, Kitsune's Farm,
 * the train station, the Elementalist School, the Mountain Village, the Government facility and the battlefield.
 * Each is a round area about 44 blocks across with its own look; built the first time a party goes there (per server run).
 */
public final class StoryScenes {
    private StoryScenes() {}

    public static final List<String> PLACES = List.of("sp_hideout", "aurora_street", "sr_hideout", "royal_capital", "sky_island", "farm",
            "train_station", "school", "mountain_village", "gov_facility", "battlefield", "sr_tunnels", "sr_barracks", "sr_cells",
            "royal_palace", "f2_ruins", "palace_balcony", "night_sky", "aurora_mall", "underclass_city", "village_city", "capital_arcade", "akuma_hq", "lab_hallway", "keepers_palace",
            "gov_hall", "gov_hall_moon", "gov_hall_breach", "tenjo_village", "tenjo_house", "kyle_office", "vr_room", "kyrie_room",
            "run_farm", "run_rooftops", "run_facility", "hekublade_inside", "gov_stairwell", "sp_hideout_s2",
            "training_grounds", "sam_room", "ongaku_room", "max_tech_house", "natturo_base", "lexy_mom_house", "doc_office", "rhalix_room", "rhalix_room_broken", "auction_club", "kyle_home", "ava_school",
            "disco_dojo", "gale_hotel");
    public static final int R = 22, Y = 100, SPACING = 512, Z0 = 60000, PLACE_GAP = 160;

    /** How far a place reaches (its floor's radius): bigger places for the big fights, so a crowd doesn't all end up in one spot. */
    public static int radius(String place) {
        if (place == null) return R;
        if (place.startsWith("run_")) return RUN_R;                               // (a timed run's course: 100 blocks long)
        return switch (place) {
            case "battlefield" -> 44;                                            // (bigger, with things to climb and jump: PARKOUR)
            case "farm", "mountain_village" -> 38;
            case "tenjo_village", "aurora_street" -> 36;
            case "sky_island" -> 28;
            case "sr_hideout", "sr_tunnels", "sr_barracks", "sr_cells" -> 34;
            case "royal_capital", "gov_facility", "school", "sp_hideout",
                 "royal_palace", "f2_ruins", "night_sky", "aurora_mall", "underclass_city", "village_city", "akuma_hq", "keepers_palace", "gov_hall", "gov_hall_moon", "gov_hall_breach", "vr_room", "hekublade_inside" -> 30;
            default -> R;
        };
    }
    private static final Set<String> BUILT = new HashSet<>();
    /** A world closed: forget what was built in it (the next world you open hasn't got its places yet - they were never built there and you fell). */
    public static void serverReset() { BUILT.clear(); COURSES.clear(); }
    /** (Tests) places built. */
    public static int builds;
    /** A timed run course's reach (it runs from 50 blocks south of the middle to 50 north). */
    public static final int RUN_R = 58;
    /** The timed-run courses built (slot|place -> course). */
    static final Map<String, ParkourCourse.Course> COURSES = new HashMap<>();

    private static int slotOf(BlockPos c) { return Math.floorDiv(c.getX() - SPACING / 2, SPACING); }

    /** A run place's course (built if it isn't yet). */
    static ParkourCourse.Course course(ServerLevel l, int slot, String place) {
        ensure(l, slot, place);
        return COURSES.get(slot + "|" + place);
    }

    public static String title(String place) {
        return switch (place) {
            case "sp_hideout" -> "Sky Patrol Hideout"; case "aurora_street" -> "City of Aurora"; case "sr_hideout" -> "Sky Rebellion Hideout";
            case "royal_capital" -> "Royal Capital"; case "sky_island" -> "Sky Island"; case "farm" -> "Kitsune's Farm";
            case "train_station" -> "Mountain Village Station"; case "pharaoh_desert" -> "The Land of the Pharaohs"; case "school" -> "Elementalist School"; case "mountain_village" -> "Mountain Village";
            case "gov_facility" -> "Government Facility, Aurora"; case "battlefield" -> "The Highway of Broken Dreams";
            case "royal_palace" -> "The Royal Palace"; case "f2_ruins" -> "What's Left of F2"; case "palace_balcony" -> "The Palace Balcony";
            case "night_sky" -> "The Night Sky"; case "hekublade_inside" -> "Inside the Hekublade"; case "aurora_mall" -> "Aurora - the Mall"; case "underclass_city" -> "Underclass City";
            case "village_city" -> "Mountain Village - Downtown"; case "capital_arcade" -> "Royal Capital - the Arcade"; case "akuma_hq" -> "Akuma Squad HQ"; case "lab_hallway" -> "The Lab Hallway"; case "keepers_palace" -> "The Keepers' Palace";
            case "gov_hall", "gov_hall_moon", "gov_hall_breach" -> "Government Facility F3 - the Hall"; case "tenjo_village" -> "The Tenjos' Village (Year 90)";
            case "tenjo_house" -> "The Tenjos' Hideaway"; case "kyle_office" -> "Kyle's Office"; case "gov_stairwell" -> "Government Facility - Lower Floors";
            case "vr_room" -> "Yuri's HQ - the VR Room"; case "kyrie_room" -> "Kyrie's Room"; case "sp_hideout_s2" -> "Sky Patrol Hideout (Royal Capital)";
            case "training_grounds" -> "The Royal Training Grounds"; case "sam_room" -> "Sam's Room"; case "ongaku_room" -> "Ongaku's Room";
            case "max_tech_house" -> "Max & Technica's House"; case "natturo_base" -> "Natturo's Hideout"; case "lexy_mom_house" -> "Lexy's Mom's House";
            case "doc_office" -> "Doctor Sku's Office"; case "rhalix_room", "rhalix_room_broken" -> "King Rhalix's Room"; case "auction_club" -> "The Cyber Auction";
            case "kyle_home" -> "Kyle's Home (Year 85)"; case "ava_school" -> "Aurora School (Year 90)";
            case "disco_dojo" -> "The Disco Dojo"; case "gale_hotel" -> "The Gale Empire Hotel"; case "run_sky" -> "Up in the Sky"; case "run_vr" -> "The VR Course"; case "run_palace" -> "The Palace Halls";
            case "sr_tunnels" -> "SR Hideout - the Tunnels"; case "sr_barracks" -> "SR Hideout - the Barracks"; case "sr_cells" -> "SR Hideout - the Cells";
            case "run_farm" -> "The Farm Road"; case "run_rooftops" -> "The Capital Rooftops"; case "run_facility" -> "The Facility's Escape Route"; default -> place;
        };
    }

    /** The middle of a place's floor (stand on it at Y + 1). */
    public static BlockPos center(int slot, String place) {
        int i = Math.max(0, PLACES.indexOf(place));
        return new BlockPos(slot * SPACING + SPACING / 2, Y, Z0 + i * PLACE_GAP);
    }

    /** Where the party arrives (south edge, facing north into the place). */
    public static Vec3 entry(int slot, String place, int k) {
        BlockPos c = center(slot, place);
        if (place != null && place.startsWith("run_")) return new Vec3(c.getX() + 0.5 + (k - 1.5) * 1.6, Y + 1, c.getZ() - 50 + 1.5);   // (a course: at its start line)
        return new Vec3(c.getX() + 0.5 + (k - 1.5) * 1.6, Y + 1, c.getZ() + 8.5);
    }

    /** Where the speakers of a scene stand (an arc in front of the party). */
    public static Vec3 npcSpot(int slot, String place, int i, int n) {
        BlockPos c = center(slot, place);
        double a = Math.PI * (n <= 1 ? 0.5 : 0.2 + 0.6 * i / (n - 1));
        return new Vec3(c.getX() + 0.5 + Math.cos(a) * 4.5, Y + 1, c.getZ() + 4.5 - Math.sin(a) * 3.2);
    }

    /** Where enemies come in. */
    public static Vec3 spawnSpot(int slot, String place, RandomSource r) {
        BlockPos c = center(slot, place);
        int rad = radius(place);
        double a = Math.PI * (1.0 + r.nextDouble()), d = 8 + r.nextDouble() * (rad - 12);
        return new Vec3(c.getX() + 0.5 + Math.cos(a) * d, Y + 1, c.getZ() + 0.5 + Math.sin(a) * d * 0.8);
    }

    // ------------------------------------------------------------------ where people can get to

    /** Feet here: something to stand on, and room for a body (a door counts as open - it can be). */
    static boolean standable(ServerLevel l, BlockPos feet) {
        BlockState below = l.getBlockState(feet.below());
        if (below.getCollisionShape(l, feet.below()).isEmpty() && !(below.getBlock() instanceof net.minecraft.world.level.block.DoorBlock)) return false;
        return passable(l, feet) && passable(l, feet.above());
    }

    private static boolean passable(ServerLevel l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        return s.getCollisionShape(l, p).isEmpty() || s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock
                || s.getBlock() instanceof net.minecraft.world.level.block.FenceGateBlock || s.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock;
    }

    /**
     * Every spot in a place you can walk to from {@code seeds} (where the players stand, the middle): up and down a
     * block at a time, through doors - never inside a closed-up building or a wall. (Story enemies and the people at the
     * hubs are put only where you can get to them.)
     */
    public static Set<BlockPos> reachable(ServerLevel l, int slot, String place, Collection<BlockPos> seeds) {
        BlockPos c = center(slot, place);
        int rad = radius(place) + 1;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        List<BlockPos> starts = new ArrayList<>(seeds);
        starts.add(c.atY(Y + 1));
        for (BlockPos s0 : starts) {
            BlockPos s1 = settle(l, s0);
            if (s1 != null && seen.add(s1)) q.add(s1);
        }
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!q.isEmpty() && seen.size() < 40000) {
            BlockPos p = q.poll();
            for (int[] d : dirs) for (int dy = -1; dy <= 1; dy++) {
                BlockPos n = p.offset(d[0], dy, d[1]);
                if (seen.contains(n)) continue;
                int dx = n.getX() - c.getX(), dz = n.getZ() - c.getZ();
                if (dx * dx + dz * dz > rad * rad || n.getY() < Y - 4 || n.getY() > Y + 24) continue;
                if (dy == 1 && !passable(l, p.above(2))) continue;                    // (head room to step up)
                if (!standable(l, n)) continue;
                seen.add(n); q.add(n);
            }
        }
        return seen;
    }

    /** A standing spot at or just above/below {@code p} (null: none near). */
    private static BlockPos settle(ServerLevel l, BlockPos p) {
        for (int dy : new int[]{0, 1, -1, 2, -2}) { BlockPos q = p.offset(0, dy, 0); if (standable(l, q)) return q.immutable(); }
        return null;
    }

    /** {@code want}, or the nearest spot to it you can get to (it was inside a building, a wall, out of reach). */
    public static Vec3 fit(Vec3 want, Set<BlockPos> ok) {
        if (ok == null || ok.isEmpty()) return want;
        BlockPos w = BlockPos.containing(want);
        if (ok.contains(w)) return want;
        BlockPos best = null; double bd = Double.MAX_VALUE;
        for (BlockPos p : ok) {
            double d = p.distSqr(w);
            if (d < bd) { bd = d; best = p; }
        }
        fitted++;
        return best == null ? want : Vec3.atBottomCenterOf(best);
    }
    /** (Tests) spots moved to where you can get to. */
    public static int fitted;

    public static boolean inArea(net.minecraft.world.entity.Entity e) {
        return e.level().dimension() == com.xenowarriors.tower.Tower.LEVEL && e.getZ() > Z0 - 200;
    }

    public static void ensure(ServerLevel l, int slot, String place) {
        if (BUILT.add(slot + "|" + place)) { build(l, center(slot, place), place); builds++; }
    }

    /** (Tests) healing potions put in barrels. */
    public static int potionsStocked;

    /**
     * Some of a place's barrels have healing potions in them (about one in three, one or two each - now and then a
     * strong one or a splash one). Stocked every time you arrive, so a place you come back to has them again.
     */
    public static int stockBarrels(ServerLevel l, int slot, String place) {
        BlockPos c = center(slot, place);
        int rad = radius(place), n = 0;
        var rnd = l.getRandom();
        for (int x = -rad; x <= rad; x++) for (int z = -rad; z <= rad; z++) for (int y = Y; y <= Y + 8; y++) {
            BlockPos p = c.atY(y).offset(x, 0, z);
            if (!(l.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity b)) continue;
            if (!b.isEmpty() || rnd.nextFloat() > 0.35F) continue;
            int count = 1 + (rnd.nextFloat() < 0.35F ? 1 : 0);
            for (int i = 0; i < count; i++) {
                var potion = rnd.nextFloat() < 0.2F ? net.minecraft.world.item.alchemy.Potions.STRONG_HEALING : net.minecraft.world.item.alchemy.Potions.HEALING;
                var item = rnd.nextFloat() < 0.25F ? net.minecraft.world.item.Items.SPLASH_POTION : net.minecraft.world.item.Items.POTION;
                int at = rnd.nextInt(b.getContainerSize());
                while (!b.getItem(at).isEmpty()) at = (at + 1) % b.getContainerSize();
                b.setItem(at, net.minecraft.world.item.alchemy.PotionUtils.setPotion(new net.minecraft.world.item.ItemStack(item), potion));
                n++;
            }
        }
        potionsStocked += n;
        return n;
    }

    // ------------------------------------------------------------------ building

    static BlockState b(net.minecraft.world.level.block.Block k) { return k.defaultBlockState(); }

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    static void fill(ServerLevel l, BlockPos c, int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) set(l, c.offset(x, y, z), s);
    }

    static boolean inside(int x, int z, int r) { return x * x + z * z <= r * r; }

    /** The Sky Patrol's new hideout (after Season 2) at c - for its island in the Recarnet's Royal Capital. */
    public static void buildSpHideoutS2(ServerLevel l, BlockPos c) { StoryPlaces2.spHideoutS2(l, c, RandomSource.create(1)); }

    static void build(ServerLevel l, BlockPos c, String place) {
        buildRaw(l, c, place);
        if (place.startsWith("run_")) return;                                    // (its course does its own)
        int r = radius(place) + 4;
        com.xenowarriors.world.Connect.region(l, c.offset(-r, -7, -r), c.offset(r, 27, r));   // fences, panes and walls join up
    }

    static void buildRaw(ServerLevel l, BlockPos c, String place) {
        if (place.startsWith("run_")) {                                          // a timed run: just its course
            COURSES.put(slotOf(c) + "|" + place, ParkourCourse.build(l, c.offset(0, 0, -50), place.substring(4), place.hashCode() * 31L + c.getX()));
            return;
        }
        final int R = radius(place);                                             // (this place's own size)
        RandomSource rnd = RandomSource.create(place.hashCode());
        // clear the space
        for (int x = -R - 3; x <= R + 3; x++) for (int z = -R - 3; z <= R + 3; z++) for (int y = -6; y <= 26; y++) set(l, c.offset(x, y, z), Blocks.AIR.defaultBlockState());
        BlockState floor, floor2, edge;
        switch (place) {
            case "sp_hideout" -> { floor = Blocks.GRAY_CONCRETE.defaultBlockState(); floor2 = Blocks.GRAY_CONCRETE.defaultBlockState(); edge = Blocks.STONE_BRICKS.defaultBlockState(); }
            case "aurora_street", "gov_facility" -> { floor = Blocks.GRAY_CONCRETE.defaultBlockState(); floor2 = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(); edge = Blocks.SMOOTH_STONE.defaultBlockState(); }
            case "sr_hideout", "sr_tunnels", "sr_barracks", "sr_cells" -> { floor = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(); floor2 = Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState(); edge = Blocks.BLACKSTONE.defaultBlockState(); }
            case "royal_capital" -> { floor = Blocks.QUARTZ_BLOCK.defaultBlockState(); floor2 = Blocks.SMOOTH_QUARTZ.defaultBlockState(); edge = Blocks.GOLD_BLOCK.defaultBlockState(); }
            case "royal_palace" -> { floor = b(Blocks.PURPLE_TERRACOTTA); floor2 = b(Blocks.POLISHED_BLACKSTONE); edge = b(Blocks.SMOOTH_QUARTZ); }
            case "f2_ruins" -> { floor = b(Blocks.RED_SAND); floor2 = b(Blocks.ORANGE_TERRACOTTA); edge = b(Blocks.TERRACOTTA); }
            case "palace_balcony" -> { floor = b(Blocks.PURPUR_BLOCK); floor2 = b(Blocks.PURPUR_PILLAR); edge = b(Blocks.SMOOTH_QUARTZ); }
            case "night_sky" -> { floor = b(Blocks.PURPLE_STAINED_GLASS); floor2 = b(Blocks.WHITE_STAINED_GLASS); edge = b(Blocks.PURPLE_WOOL); }
            case "hekublade_inside" -> { floor = b(Blocks.BLACK_STAINED_GLASS); floor2 = b(Blocks.BLUE_STAINED_GLASS); edge = b(Blocks.BLACK_CONCRETE); }
            case "aurora_mall" -> { floor = b(Blocks.BLUE_TERRACOTTA); floor2 = b(Blocks.PURPLE_TERRACOTTA); edge = b(Blocks.STONE); }
            case "village_city" -> { floor = b(Blocks.GRAY_CONCRETE); floor2 = b(Blocks.LIGHT_GRAY_CONCRETE); edge = b(Blocks.STONE); }
            case "tenjo_house", "kyle_office", "vr_room", "kyrie_room", "gov_stairwell", "sp_hideout_s2",
                 "sam_room", "ongaku_room", "natturo_base", "lexy_mom_house", "doc_office", "rhalix_room", "rhalix_room_broken", "auction_club", "kyle_home", "ava_school", "disco_dojo", "gale_hotel" -> { floor = b(Blocks.STONE); floor2 = b(Blocks.STONE); edge = b(Blocks.STONE); }
            case "training_grounds", "max_tech_house" -> { floor = b(Blocks.SAND); floor2 = b(Blocks.SANDSTONE); edge = b(Blocks.SANDSTONE); }
            case "tenjo_village" -> { floor = b(Blocks.GRASS_BLOCK); floor2 = b(Blocks.GRASS_BLOCK); edge = b(Blocks.DIRT); }
            case "keepers_palace" -> { floor = b(Blocks.GRASS_BLOCK); floor2 = b(Blocks.GRASS_BLOCK); edge = b(Blocks.DIRT); }
            case "lab_hallway" -> { floor = b(Blocks.LIGHT_GRAY_CONCRETE); floor2 = b(Blocks.GRAY_CONCRETE); edge = b(Blocks.STONE); }
            case "akuma_hq" -> { floor = b(Blocks.GRAY_CONCRETE); floor2 = b(Blocks.COBBLESTONE); edge = b(Blocks.STONE); }
            case "capital_arcade" -> { floor = b(Blocks.GRASS_BLOCK); floor2 = b(Blocks.GRASS_BLOCK); edge = b(Blocks.DIRT); }
            case "underclass_city" -> { floor = b(Blocks.GRAY_CONCRETE); floor2 = b(Blocks.CYAN_TERRACOTTA); edge = b(Blocks.STONE); }
            case "school" -> { floor = Blocks.STONE_BRICKS.defaultBlockState(); floor2 = Blocks.MOSSY_STONE_BRICKS.defaultBlockState(); edge = Blocks.DEEPSLATE_BRICKS.defaultBlockState(); }
            case "train_station" -> { floor = Blocks.SMOOTH_STONE.defaultBlockState(); floor2 = Blocks.STONE.defaultBlockState(); edge = Blocks.STONE_BRICKS.defaultBlockState(); }
            case "battlefield" -> { floor = Blocks.COARSE_DIRT.defaultBlockState(); floor2 = Blocks.GRAVEL.defaultBlockState(); edge = Blocks.STONE.defaultBlockState(); }
            case "pharaoh_desert" -> { floor = b(Blocks.SAND); floor2 = b(Blocks.SANDSTONE); edge = b(Blocks.SMOOTH_SANDSTONE); }
            default -> { floor = Blocks.GRASS_BLOCK.defaultBlockState(); floor2 = Blocks.GRASS_BLOCK.defaultBlockState(); edge = Blocks.DIRT.defaultBlockState(); }
        }
        boolean floating = place.equals("sky_island") || place.equals("royal_capital") || place.equals("royal_palace")
                || place.equals("palace_balcony") || place.equals("night_sky") || place.equals("capital_arcade");
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
            if (!inside(x, z, R)) continue;
            set(l, c.offset(x, 0, z), rnd.nextInt(5) == 0 ? floor2 : floor);
            int depth = floating ? 1 + Math.max(0, (R * R - x * x - z * z) / 60) : 3;
            for (int y = 1; y <= depth; y++) set(l, c.offset(x, -y, z), y == 1 ? edge : (floating ? Blocks.STONE.defaultBlockState() : Blocks.DIRT.defaultBlockState()));
        }
        // a low rim so nobody walks off by accident (open where it's an island)
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
            int d = x * x + z * z;
            if (d <= R * R && d > (R - 1) * (R - 1)) {
                set(l, c.offset(x, 1, z), floating ? Blocks.BARRIER.defaultBlockState() : edge);
                for (int y = 2; y <= 4; y++) set(l, c.offset(x, y, z), Blocks.BARRIER.defaultBlockState());
            }
        }
        switch (place) {
            case "sp_hideout" -> hideout(l, c, rnd);
            case "aurora_street" -> city(l, c, rnd, false);
            case "gov_facility" -> facility(l, c, rnd);
            case "sr_hideout" -> srHideout(l, c, rnd);
            case "sr_tunnels" -> srTunnels(l, c, rnd);
            case "sr_barracks" -> srBarracks(l, c, rnd);
            case "sr_cells" -> { srCells(l, c, rnd); StoryPlaces2.clockWindow(l, c, rnd); }
            case "royal_capital" -> StoryPlaces2.capital(l, c, rnd);
            case "sky_island" -> island(l, c, rnd);
            case "farm" -> farm(l, c, rnd);
            case "train_station" -> station(l, c, rnd);
            case "pharaoh_desert" -> desert(l, c, rnd);
            case "school" -> StoryPlaces2.school(l, c, rnd);
            case "mountain_village" -> village(l, c, rnd);
            case "battlefield" -> StoryPlaces2.highway(l, c, rnd);
            case "royal_palace" -> StoryPlaces2.royalPalace(l, c, rnd);
            case "f2_ruins" -> StoryPlaces2.f2Ruins(l, c, rnd);
            case "palace_balcony" -> StoryPlaces2.balcony(l, c, rnd);
            case "night_sky" -> StoryPlaces2.nightSky(l, c, rnd);
            case "hekublade_inside" -> StoryPlaces2.hekubladeInside(l, c, rnd);
            case "aurora_mall" -> StoryPlaces2.mall(l, c, rnd);
            case "underclass_city" -> StoryPlaces2.underclass(l, c, rnd);
            case "village_city" -> StoryPlaces2.villageCity(l, c, rnd);
            case "capital_arcade" -> StoryPlaces2.arcade(l, c, rnd);
            case "akuma_hq" -> StoryPlaces2.akumaHq(l, c, rnd);
            case "lab_hallway" -> StoryPlaces2.labHallway(l, c, rnd);
            case "keepers_palace" -> StoryPlaces2.keepersPalace(l, c, rnd);
            case "gov_hall" -> StoryPlaces2.govHall(l, c, rnd, 0);
            case "gov_hall_moon" -> StoryPlaces2.govHall(l, c, rnd, 1);
            case "gov_hall_breach" -> StoryPlaces2.govHall(l, c, rnd, 2);
            case "tenjo_village" -> StoryPlaces2.tenjoVillage(l, c, rnd);
            case "tenjo_house" -> StoryPlaces2.tenjoHouse(l, c, rnd);
            case "kyle_office" -> StoryPlaces2.kyleOffice(l, c, rnd);
            case "gov_stairwell" -> StoryPlaces2.govStairwell(l, c, rnd);
            case "vr_room" -> StoryPlaces2.vrRoom(l, c, rnd);
            case "kyrie_room" -> StoryPlaces2.kyrieRoom(l, c, rnd);
            case "sp_hideout_s2" -> StoryPlaces2.spHideoutS2(l, c, rnd);
            case "training_grounds" -> StoryPlaces3.trainingGrounds(l, c, rnd);
            case "sam_room" -> StoryPlaces3.samRoom(l, c, rnd);
            case "ongaku_room" -> StoryPlaces3.ongakuRoom(l, c, rnd);
            case "max_tech_house" -> StoryPlaces3.maxTechHouse(l, c, rnd);
            case "natturo_base" -> StoryPlaces3.natturoBase(l, c, rnd);
            case "lexy_mom_house" -> StoryPlaces3.lexyMomHouse(l, c, rnd);
            case "doc_office" -> StoryPlaces3.docOffice(l, c, rnd);
            case "rhalix_room" -> StoryPlaces3.rhalixRoom(l, c, rnd, false);
            case "rhalix_room_broken" -> StoryPlaces3.rhalixRoom(l, c, rnd, true);
            case "auction_club" -> StoryPlaces3.auctionClub(l, c, rnd);
            case "kyle_home" -> StoryPlaces3.kyleHome(l, c, rnd);
            case "ava_school" -> StoryPlaces3.avaSchool(l, c, rnd);
            case "disco_dojo" -> StoryPlaces3.discoDojo(l, c, rnd);
            case "gale_hotel" -> StoryPlaces3.galeHotel(l, c, rnd);
            default -> {}
        }
        if (PARKOUR.contains(place)) parkour(l, c, rnd, R, place);
    }

    /** The bigger battle places with things to climb and jump in their outer ring (the user, Dec 2026). */
    static final Set<String> PARKOUR = Set.of("battlefield", "farm", "mountain_village", "tenjo_village", "aurora_street", "sky_island");
    /** (Tests) parkour spots placed. */
    public static int parkourSpots;

    /**
     * Parkour spots round the edge of a place: steps up onto a ledge, pillars to hop between, a stack to climb, a
     * plank bridge between two posts - each only where the ground's clear (nothing built there).
     */
    static void parkour(ServerLevel l, BlockPos c, RandomSource rnd, int R, String place) {
        boolean country = place.equals("farm") || place.equals("tenjo_village") || place.equals("sky_island");
        BlockState low = country ? b(Blocks.HAY_BLOCK) : place.equals("battlefield") ? b(Blocks.COBBLESTONE) : b(Blocks.STONE_BRICKS);
        BlockState tall = country ? b(Blocks.OAK_LOG) : place.equals("battlefield") ? b(Blocks.STONE) : b(Blocks.BRICKS);
        BlockState top = country ? b(Blocks.OAK_PLANKS) : b(Blocks.SMOOTH_STONE);
        int spots = 7 + R / 8;
        for (int i = 0; i < spots; i++) {
            double a = Math.PI * 2 * (i + rnd.nextDouble() * 0.5) / spots;
            double d = R - 9 - rnd.nextInt(5);
            int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d);
            if (z > 2 && Math.abs(x) < 10) continue;                             // (not where the party comes in, south of the middle)
            if (!clear(l, c, x - 3, z - 3, x + 3, z + 3)) continue;
            int kind = rnd.nextInt(4);
            // turned to run along the circle
            int ux = (int) Math.round(-Math.sin(a)), uz = (int) Math.round(Math.cos(a));
            if (ux == 0 && uz == 0) uz = 1;
            switch (kind) {
                case 0 -> {                                                        // steps up onto a ledge
                    for (int k = 0; k < 3; k++) for (int y = 1; y <= k + 1; y++) set(l, c.offset(x + ux * k, y, z + uz * k), low);
                    for (int k = 3; k < 6; k++) { for (int y = 1; y <= 2; y++) set(l, c.offset(x + ux * k, y, z + uz * k), tall); set(l, c.offset(x + ux * k, 3, z + uz * k), top); }
                }
                case 1 -> {                                                        // pillars to hop between
                    for (int k = 0; k < 3; k++) for (int y = 1; y <= 1 + k; y++) set(l, c.offset(x + ux * k * 2, y, z + uz * k * 2), tall);
                }
                case 2 -> {                                                        // a stack to climb: a 3x3, 2x2, 1 pyramid
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) set(l, c.offset(x + dx, 1, z + dz), low);
                    for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) set(l, c.offset(x + dx, 2, z + dz), low);
                    set(l, c.offset(x + 1, 3, z + 1), tall);
                }
                default -> {                                                       // a plank bridge between two posts
                    for (int y = 1; y <= 2; y++) { set(l, c.offset(x, y, z), tall); set(l, c.offset(x + ux * 4, y, z + uz * 4), tall); }
                    set(l, c.offset(x - ux, 1, z - uz), low);
                    for (int k = 0; k <= 4; k++) set(l, c.offset(x + ux * k, 3, z + uz * k), top);
                }
            }
            parkourSpots++;
        }
    }

    /** Nothing built on the floor here (air above it all). */
    private static boolean clear(ServerLevel l, BlockPos c, int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (!l.getBlockState(c.offset(x, 0, z)).isSolid()) return false;          // (off the floor)
            for (int y = 1; y <= 4; y++) if (!l.getBlockState(c.offset(x, y, z)).isAir()) return false;
        }
        return true;
    }

    static void box(ServerLevel l, BlockPos c, int x0, int z0, int x1, int z1, int h, BlockState wall, BlockState roof, BlockState window) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = 1; y <= h; y++) {
            boolean side = x == x0 || x == x1 || z == z0 || z == z1;
            if (!side) continue;
            boolean win = window != null && y >= 2 && y <= h - 1 && (x + z) % 3 == 0 && !(x == x0 && z == z0);
            set(l, c.offset(x, y, z), win ? window : wall);
        }
        if (roof != null) fill(l, c, x0, h + 1, z0, x1, h + 1, z1, roof);
    }

    private static void tower(ServerLevel l, BlockPos c, int x, int z, int w, int h, BlockState wall, BlockState glass) {
        box(l, c, x, z, x + w, z + w, h, wall, wall, glass);
    }

    static void lamp(ServerLevel l, BlockPos c, int x, int z) {
        fill(l, c, x, 1, z, x, 3, z, Blocks.IRON_BARS.defaultBlockState());
        set(l, c.offset(x, 4, z), Blocks.SEA_LANTERN.defaultBlockState());
    }

    private static void tree(ServerLevel l, BlockPos c, int x, int z, RandomSource r) {
        int h = 4 + r.nextInt(2);
        fill(l, c, x, 1, z, x, h, z, Blocks.OAK_LOG.defaultBlockState());
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = h - 1; dy <= h + 1; dy++)
            if (Math.abs(dx) + Math.abs(dz) + Math.max(0, dy - h) < 4 && !(dx == 0 && dz == 0 && dy < h + 1)) set(l, c.offset(x + dx, dy, z + dz), Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
    }

    /**
     * The Sky Patrol hideout: a plain warehouse workroom - pale walls with wall vents, a grey plank floor, two dark
     * steel pillars, steel shelving full of cardboard boxes in the back corners, and the workbench against the back
     * wall with its pegboard of tools (knife, scissors, hammer, screwdriver) and a vise, under ceiling spotlights.
     */
    private static void hideout(ServerLevel l, BlockPos c, RandomSource r) {
        BlockState wall = Blocks.CALCITE.defaultBlockState(), steel = Blocks.GRAY_CONCRETE.defaultBlockState(), dark = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState box = Blocks.SMOOTH_SANDSTONE.defaultBlockState(), box2 = Blocks.CUT_SANDSTONE.defaultBlockState();
        box(l, c, -14, -14, 14, 2, 7, wall, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), null);
        fill(l, c, -2, 1, 2, 2, 3, 2, Blocks.AIR.defaultBlockState());                            // the door way
        // the floor: grey planks (dark seams every third row)
        for (int x = -13; x <= 13; x++) for (int z = -13; z <= 1; z++) set(l, c.offset(x, 0, z), z % 3 == 0 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : steel);
        // wall vents (iron grilles) either side of the bench
        BlockState vent = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true)
                .setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, net.minecraft.core.Direction.SOUTH);
        for (int x : new int[]{-12, -11, -10, -9, -8, 8, 9, 10, 11, 12}) for (int y = 3; y <= 4; y++) set(l, c.offset(x, y, -13), vent);
        // steel shelving with cardboard boxes, in both back corners
        for (int side : new int[]{-1, 1}) {
            int x0 = side < 0 ? -13 : 9, x1 = side < 0 ? -9 : 13;
            for (int x : new int[]{x0, x1}) fill(l, c, x, 1, -12, x, 6, -12, steel);             // the uprights (in front of the vents)
            for (int y : new int[]{2, 4, 6}) fill(l, c, x0, y, -12, x1, y, -12, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());   // shelves
            for (int x = x0 + 1; x < x1; x++) {
                if (r.nextInt(3) != 0) set(l, c.offset(x, 1, -12), r.nextBoolean() ? box : box2);
                if (r.nextInt(3) != 0) set(l, c.offset(x, 3, -12), r.nextBoolean() ? box : box2);
                if (r.nextInt(2) == 0) set(l, c.offset(x, 5, -12), box);
            }
        }
        // two dark steel pillars, floor to ceiling
        for (int x : new int[]{-7, 7}) fill(l, c, x, 1, -6, x, 7, -6, dark);
        // the workbench: a counter with cabinet ends, the pegboard over it in a steel frame
        fill(l, c, -5, 1, -13, 5, 1, -13, Blocks.PACKED_MUD.defaultBlockState());
        for (int x : new int[]{-5, 5}) set(l, c.offset(x, 1, -13), Blocks.MUD_BRICKS.defaultBlockState());
        fill(l, c, -4, 2, -14, 4, 4, -14, Blocks.BIRCH_PLANKS.defaultBlockState());               // the pegboard (set into the wall)
        for (int x : new int[]{-5, 5}) fill(l, c, x, 2, -14, x, 5, -14, steel);
        fill(l, c, -5, 5, -14, 5, 5, -14, steel);
        set(l, c.offset(-1, 2, -13), Blocks.ANVIL.defaultBlockState().setValue(net.minecraft.world.level.block.AnvilBlock.FACING, net.minecraft.core.Direction.EAST));   // the vise
        set(l, c.offset(1, 2, -13), Blocks.GRINDSTONE.defaultBlockState().setValue(net.minecraft.world.level.block.GrindstoneBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        // tools on the pegboard
        var room = new net.minecraft.world.phys.AABB(c.offset(-14, 0, -14)).expandTowards(28, 8, 16);
        for (var f : l.getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class, room)) f.discard();   // (built again: no doubles)
        net.minecraft.world.item.Item[] tools = {net.minecraft.world.item.Items.IRON_SWORD, net.minecraft.world.item.Items.SHEARS, net.minecraft.world.item.Items.IRON_AXE,
                net.minecraft.world.item.Items.FLINT_AND_STEEL};
        int[] at = {-4, -3, 3, 4};
        for (int i = 0; i < tools.length; i++) {
            var frame = new net.minecraft.world.entity.decoration.ItemFrame(l, c.offset(at[i], 3, -13), net.minecraft.core.Direction.SOUTH);
            frame.setItem(new net.minecraft.world.item.ItemStack(tools[i]), false);
            net.minecraft.nbt.CompoundTag t = frame.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            t.putBoolean("Fixed", true); t.putBoolean("Invisible", true); t.putBoolean("Invulnerable", true);
            frame.load(t);
            l.addFreshEntity(frame);
        }
        // ceiling spotlights: over the bench and the shelves, and a row down the room
        for (int[] p : new int[][]{{0, -11}, {-11, -10}, {11, -10}, {0, -4}, {-7, -2}, {7, -2}}) set(l, c.offset(p[0], 8, p[1]), Blocks.SEA_LANTERN.defaultBlockState());
        // a few boxes on the floor by the right-hand shelves (one tipped over)
        set(l, c.offset(12, 1, -10), box);
        set(l, c.offset(11, 1, -10), Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState());
        set(l, c.offset(-12, 1, -10), box2);
    }

    private static void city(ServerLevel l, BlockPos c, RandomSource r, boolean ruined) {
        for (int x = -R; x <= R; x++) for (int z = -3; z <= 3; z++) if (inside(x, z, R)) set(l, c.offset(x, 0, z), Blocks.BLACK_CONCRETE.defaultBlockState());
        for (int x = -R + 2; x <= R - 2; x += 4) set(l, c.offset(x, 0, 0), Blocks.YELLOW_CONCRETE.defaultBlockState());
        int[][] spots = {{-17, -14}, {-8, -17}, {4, -16}, {12, -12}, {-15, 9}, {9, 10}};
        BlockState[] walls = {Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), Blocks.WHITE_CONCRETE.defaultBlockState(), Blocks.CYAN_TERRACOTTA.defaultBlockState()};
        for (int[] s : spots) tower(l, c, s[0], s[1], 5, 10 + r.nextInt(12), walls[r.nextInt(walls.length)], Blocks.LIGHT_BLUE_STAINED_GLASS_PANE.defaultBlockState());
        for (int x = -16; x <= 16; x += 8) { lamp(l, c, x, -5); lamp(l, c, x, 5); }
    }

    private static void facility(ServerLevel l, BlockPos c, RandomSource r) {
        box(l, c, -18, -18, 18, -6, 7, Blocks.WHITE_CONCRETE.defaultBlockState(), Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), Blocks.GLASS_PANE.defaultBlockState());
        fill(l, c, -3, 1, -6, 3, 4, -6, Blocks.AIR.defaultBlockState());
        for (int x = -15; x <= 15; x += 6) {
            fill(l, c, x, 1, -16, x + 1, 3, -15, Blocks.CYAN_STAINED_GLASS.defaultBlockState());   // gas tanks
            set(l, c.offset(x, 4, -16), Blocks.IRON_BLOCK.defaultBlockState());
        }
        for (int x = -12; x <= 12; x += 8) fill(l, c, x, 1, -10, x + 2, 1, -9, Blocks.IRON_BLOCK.defaultBlockState());    // lab tables
        for (int x = -16; x <= 16; x += 8) lamp(l, c, x, 6);
        fill(l, c, -18, 1, 14, 18, 3, 14, Blocks.IRON_BARS.defaultBlockState());                 // the fence
        fill(l, c, -3, 1, 14, 3, 3, 14, Blocks.AIR.defaultBlockState());
        set(l, c.offset(0, 6, -6), Blocks.REDSTONE_LAMP.defaultBlockState());
        StoryPlaces2.gasRoom(l, c, r);
    }

    /** Outside the SR hideout's main hall: side halls and guard posts (the hideout's a lot bigger now). */
    private static void srOuter(ServerLevel l, BlockPos c, RandomSource r) {
        BlockState wall = Blocks.BLACKSTONE.defaultBlockState(), brick = Blocks.RED_NETHER_BRICKS.defaultBlockState();
        for (int side : new int[]{-1, 1}) {                                      // two side halls, open toward the middle
            int x0 = side < 0 ? -31 : 19, x1 = side < 0 ? -19 : 31;
            box(l, c, x0, -14, x1, 8, 6, wall, Blocks.BLACKSTONE_SLAB.defaultBlockState(), null);
            fill(l, c, side < 0 ? x1 : x0, 1, -6, side < 0 ? x1 : x0, 4, 0, Blocks.AIR.defaultBlockState());   // (the way in)
            fill(l, c, x0 + 2, 1, 6, x1 - 2, 3, 8, Blocks.AIR.defaultBlockState());
            for (int z = -10; z <= 4; z += 7) { set(l, c.offset((x0 + x1) / 2, 1, z), Blocks.BARREL.defaultBlockState()); set(l, c.offset((x0 + x1) / 2, 4, z), Blocks.SOUL_LANTERN.defaultBlockState()); }
        }
        for (int x = -12; x <= 12; x += 8) {                                      // guard posts by the front
            fill(l, c, x, 1, 14, x + 1, 3, 15, brick);
            set(l, c.offset(x, 4, 14), Blocks.SOUL_LANTERN.defaultBlockState());
        }
        for (int i = 0; i < 10; i++) {                                           // crates lying about
            int x = r.nextInt(50) - 25, z = r.nextInt(14) + 10;
            if (inside(x, z, 30) && Math.abs(x) > 2) set(l, c.offset(x, 1, z), r.nextBoolean() ? Blocks.BARREL.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
    }

    /** The tunnels under the hideout: thick dark pillars and broken walls in a grid - lanes to fight down, corners to come round. */
    private static void srTunnels(ServerLevel l, BlockPos c, RandomSource r) {
        BlockState wall = Blocks.DEEPSLATE_BRICKS.defaultBlockState(), crack = Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        for (int gx = -24; gx <= 24; gx += 8) for (int gz = -24; gz <= 8; gz += 8) {
            if (!inside(gx, gz, 28) || (Math.abs(gx) < 3 && gz > -4)) continue;   // (the way in stays open)
            fill(l, c, gx - 1, 1, gz - 1, gx + 1, 6, gz + 1, r.nextInt(4) == 0 ? crack : wall);
            if (r.nextInt(3) == 0) fill(l, c, gx + 2, 1, gz, gx + 5, 2 + r.nextInt(3), gz, wall);       // (a broken wall off it)
            set(l, c.offset(gx, 4, gz + 2), Blocks.SOUL_LANTERN.defaultBlockState());
        }
        for (int x = -26; x <= 26; x += 2) for (int z = -26; z <= 10; z += 2) if (inside(x, z, 30)) set(l, c.offset(x, 7, z), Blocks.DEEPSLATE_TILES.defaultBlockState());   // (a ceiling of beams)
    }

    /** The barracks: rows of bunks, weapon racks and supply crates. */
    private static void srBarracks(ServerLevel l, BlockPos c, RandomSource r) {
        box(l, c, -28, -24, 28, 6, 7, Blocks.BLACKSTONE.defaultBlockState(), Blocks.BLACKSTONE_SLAB.defaultBlockState(), null);
        fill(l, c, -3, 1, 6, 3, 4, 6, Blocks.AIR.defaultBlockState());
        for (int x = -24; x <= 24; x += 6) for (int z : new int[]{-20, -12, -4}) {
            if (Math.abs(x) < 3) continue;
            fill(l, c, x, 1, z, x + 1, 1, z + 2, Blocks.RED_WOOL.defaultBlockState());   // (bunks)
            fill(l, c, x, 3, z, x + 1, 3, z + 2, Blocks.DARK_OAK_SLAB.defaultBlockState());
        }
        for (int z = -22; z <= 2; z += 8) { set(l, c.offset(-27, 2, z), Blocks.SOUL_LANTERN.defaultBlockState()); set(l, c.offset(27, 2, z), Blocks.SOUL_LANTERN.defaultBlockState()); }
        for (int i = 0; i < 12; i++) { int x = r.nextInt(50) - 25, z = r.nextInt(26) - 22; if (Math.abs(x) > 2) set(l, c.offset(x, 1, z), Blocks.BARREL.defaultBlockState()); }
        fill(l, c, -2, 1, -23, 2, 3, -23, Blocks.RED_NETHER_BRICKS.defaultBlockState());   // (the armoury wall)
    }

    /** The cells: a long block of barred cells down both sides, where they keep their prisoners. */
    private static void srCells(ServerLevel l, BlockPos c, RandomSource r) {
        box(l, c, -28, -24, 28, 6, 13, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.BLACKSTONE_SLAB.defaultBlockState(), null);   // (tall: the clock window's up the back wall)
        fill(l, c, -3, 1, 6, 3, 4, 6, Blocks.AIR.defaultBlockState());
        for (int x = -26; x <= 22; x += 6) {
            if (Math.abs(x) < 4 || Math.abs(x + 4) < 4) continue;
            for (int z0 : new int[]{-23, -6}) {
                if (z0 == -23 && x + 4 >= -10 && x <= 10) continue;               // (the middle of the back wall: the clock window)                                  // a cell: three walls of stone, bars in front
                int zf = z0 == -23 ? z0 + 4 : z0 - 4;
                fill(l, c, x, 1, Math.min(z0, zf), x, 4, Math.max(z0, zf), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                fill(l, c, x + 1, 1, zf, x + 4, 4, zf, Blocks.IRON_BARS.defaultBlockState());
            }
        }
        for (int z = -20; z <= 0; z += 5) set(l, c.offset(0, 6, z), Blocks.SOUL_LANTERN.defaultBlockState());
    }

    private static void srHideout(ServerLevel l, BlockPos c, RandomSource r) {
        srOuter(l, c, r);
        box(l, c, -16, -16, 16, 4, 7, Blocks.BLACKSTONE.defaultBlockState(), Blocks.BLACKSTONE_SLAB.defaultBlockState(), null);
        fill(l, c, -3, 1, 4, 3, 4, 4, Blocks.AIR.defaultBlockState());
        for (int x = -12; x <= 12; x += 6) { fill(l, c, x, 1, -15, x, 5, -15, Blocks.RED_NETHER_BRICKS.defaultBlockState()); set(l, c.offset(x, 4, -14), Blocks.SOUL_LANTERN.defaultBlockState()); }
        fill(l, c, -4, 1, -14, 4, 1, -12, Blocks.CRIMSON_PLANKS.defaultBlockState());             // the leader's platform
        set(l, c.offset(0, 2, -14), Blocks.CRIMSON_STAIRS.defaultBlockState());
        for (int x = -10; x <= 10; x += 10) set(l, c.offset(x, 1, -6), Blocks.CAMPFIRE.defaultBlockState());
        set(l, c.offset(0, 4, -15), Blocks.RED_BANNER.defaultBlockState());
        fill(l, c, -15, 1, -3, -12, 2, 0, Blocks.CRYING_OBSIDIAN.defaultBlockState());   // (Aurora portal tech)
    }

    private static void capital(ServerLevel l, BlockPos c, RandomSource r) {
        for (int x = -12; x <= 12; x += 6) for (int z : new int[]{-14, 10}) {
            fill(l, c, x, 1, z, x, 7, z, Blocks.QUARTZ_PILLAR.defaultBlockState());
            set(l, c.offset(x, 8, z), Blocks.GOLD_BLOCK.defaultBlockState());
        }
        box(l, c, -6, -20, 6, -16, 10, Blocks.QUARTZ_BRICKS.defaultBlockState(), Blocks.GOLD_BLOCK.defaultBlockState(), Blocks.YELLOW_STAINED_GLASS_PANE.defaultBlockState());   // the palace front
        fill(l, c, -2, 1, -16, 2, 5, -16, Blocks.AIR.defaultBlockState());
        for (int i = 0; i < 14; i++) { double a = i * Math.PI * 2 / 14; set(l, c.offset((int) (Math.cos(a) * (R + 4)), -3, (int) (Math.sin(a) * (R + 4))), Blocks.WHITE_WOOL.defaultBlockState()); }   // clouds
        for (int x = -16; x <= 16; x += 8) lamp(l, c, x, 0);
    }

    private static void island(ServerLevel l, BlockPos c, RandomSource r) {
        for (int i = 0; i < 6; i++) tree(l, c, -16 + r.nextInt(32), -16 + r.nextInt(12), r);
        for (int i = 0; i < 30; i++) { int x = r.nextInt(2 * R) - R, z = r.nextInt(2 * R) - R; if (inside(x, z, R - 2)) set(l, c.offset(x, 1, z), r.nextBoolean() ? Blocks.GRASS.defaultBlockState() : Blocks.POPPY.defaultBlockState()); }
        fill(l, c, 10, 1, -6, 14, 3, -2, Blocks.QUARTZ_BRICKS.defaultBlockState());              // a small shrine
        fill(l, c, 11, 1, -2, 13, 2, -2, Blocks.AIR.defaultBlockState());
    }

    private static void farm(ServerLevel l, BlockPos c, RandomSource r) {
        for (int x = -18; x <= -4; x++) for (int z = -16; z <= -2; z++) {
            if (!inside(x, z, R - 2)) continue;
            if (z % 4 == 0) { set(l, c.offset(x, 0, z), Blocks.WATER.defaultBlockState()); continue; }
            set(l, c.offset(x, 0, z), Blocks.FARMLAND.defaultBlockState());
            BlockState crop = (x + z) % 3 == 0 ? Blocks.CARROTS.defaultBlockState() : Blocks.WHEAT.defaultBlockState();
            set(l, c.offset(x, 1, z), crop.getBlock() == Blocks.WHEAT ? crop.setValue(net.minecraft.world.level.block.CropBlock.AGE, 7) : crop.setValue(net.minecraft.world.level.block.CarrotBlock.AGE, 7));
        }
        StoryPlaces2.farmStore(l, c, r);                                          // Kitsune's Farm Store (Mikiko's room upstairs)
        for (int x = -18; x <= 18; x++) if (inside(x, 12, R - 1)) set(l, c.offset(x, 1, 12), Blocks.OAK_FENCE.defaultBlockState());
        fill(l, c, -2, 1, 12, 2, 1, 12, Blocks.AIR.defaultBlockState());
        tree(l, c, 16, 4, r); tree(l, c, -16, 6, r);
        set(l, c.offset(2, 1, -4), Blocks.HAY_BLOCK.defaultBlockState());
    }

    /** The Land of the Pharaohs: empty desert, a buried pyramid's tip, broken sandstone pillars, a dead bush or two. */
    /**
     * The Land of the Pharaohs, where Fox Girl first found Kaeru (the user's pictures, Dec 2026): golden sand, the great
     * pyramids behind - sandstone lit on one face, red-orange in shadow on the other, gold capstones, cracks across them -
     * a stepped pyramid and smaller ones in front, rolling dunes, red rocks, and the river winding past with reeds.
     */
    private static void desert(ServerLevel l, BlockPos c, RandomSource r) {
        pyramid(l, c, 10, -50, 24, r);                                                 // the great one
        pyramid(l, c, -18, -44, 16, r);
        pyramid(l, c, 30, -40, 11, r);
        steps(l, c, 0, -30, 6);                                                        // the stepped one, nearest
        steps(l, c, -30, -30, 4);
        // dunes rolling away round the edge
        for (int x = -60; x <= 60; x++) for (int z = -70; z <= 40; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d <= R + 1) continue;
            int h = (int) Math.max(0, 2 + 2.5 * Math.sin(x * 0.11 + z * 0.05) + 1.8 * Math.sin(z * 0.17 - x * 0.07) - (d < R + 6 ? 3 : 0));
            for (int y = -2; y <= h; y++) if (l.getBlockState(c.offset(x, y, z)).isAir()) set(l, c.offset(x, y, z), b(y == h && (x * 7 + z * 3) % 9 == 0 ? Blocks.SANDSTONE : Blocks.SAND));
        }
        // the river winding past (south-east), reeds along it
        for (int t = 0; t <= 60; t++) {
            double x = 26 - t * 0.7, z = 2 + t * 0.55 + Math.sin(t * 0.25) * 3;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                int px = (int) Math.round(x) + dx, pz = (int) Math.round(z) + dz;
                if (px * px + pz * pz < 64) continue;                                  // (the middle stays dry: where everyone stands)
                set(l, c.offset(px, 0, pz), b(Blocks.WATER));
                set(l, c.offset(px, -1, pz), b(Blocks.SAND));
                set(l, c.offset(px, 1, pz), b(Blocks.AIR));
            }
            if (t % 3 == 0) for (int s2 : new int[]{-3, 3}) {
                int px = (int) Math.round(x) + s2, pz = (int) Math.round(z) - s2 / 3;
                if (px * px + pz * pz < 64 || !l.getBlockState(c.offset(px, 0, pz)).is(Blocks.SAND)) continue;
                set(l, c.offset(px, 1, pz), b(Blocks.SUGAR_CANE));
                if (r.nextBoolean()) set(l, c.offset(px, 2, pz), b(Blocks.SUGAR_CANE));
            }
        }
        // red rocks, dry grass and dead bushes on the sand
        for (int i = 0; i < 9; i++) {
            int x = -20 + r.nextInt(40), z = -20 + r.nextInt(40);
            if (!inside(x, z, R - 3) || x * x + z * z < 49) continue;
            set(l, c.offset(x, 1, z), b(Blocks.RED_SANDSTONE));
            if (r.nextBoolean()) set(l, c.offset(x + 1, 1, z), slab3(Blocks.RED_SANDSTONE_SLAB));
        }
        for (int i = 0; i < 16; i++) {
            int x = -21 + r.nextInt(42), z = -21 + r.nextInt(42);
            if (inside(x, z, R - 3) && x * x + z * z > 25 && l.getBlockState(c.offset(x, 1, z)).isAir() && l.getBlockState(c.offset(x, 0, z)).is(Blocks.SAND))
                set(l, c.offset(x, 1, z), b(r.nextBoolean() ? Blocks.DEAD_BUSH : Blocks.GRASS));
        }
    }

    private static BlockState slab3(net.minecraft.world.level.block.Block k) { return k.defaultBlockState(); }

    /** A pyramid (half-width h, as tall): sandstone, the west face lit, the east in red-orange shadow, a crack, a gold cap. */
    private static void pyramid(ServerLevel l, BlockPos c, int px, int pz, int h, RandomSource r) {
        int crack = h / 2;
        for (int y = 0; y <= h; y++) {
            int w = h - y;
            for (int x = -w; x <= w; x++) for (int z = -w; z <= w; z++) {
                boolean shell = Math.abs(x) == w || Math.abs(z) == w;
                if (!shell && y > 0) continue;                                         // (hollow: only its faces)
                BlockState s;
                if (w == 0) s = b(Blocks.GOLD_BLOCK);
                else if (y == crack && Math.abs(x) < w - 1 && (x + z) % 3 != 0) s = b(Blocks.CUT_SANDSTONE);
                else if (x == w && Math.abs(z) < w || z == w && x > -w / 3) s = b((x * 3 + y * 7 + z) % 7 == 0 ? Blocks.TERRACOTTA : Blocks.SMOOTH_RED_SANDSTONE);   // the shadowed east and south-east
                else s = b((x * 5 + y * 3 + z * 7) % 9 == 0 ? Blocks.CUT_SANDSTONE : Blocks.SMOOTH_SANDSTONE);
                set(l, c.offset(px + x, y, pz + z), s);
            }
        }
    }

    /** A stepped pyramid (half-width h): stacked tiers of cut sandstone, a step back each tier. */
    private static void steps(ServerLevel l, BlockPos c, int px, int pz, int h) {
        for (int t = 0; t < h; t++) {
            int w = h - t;
            for (int y = t * 2; y < t * 2 + 2; y++) for (int x = -w; x <= w; x++) for (int z = -w; z <= w; z++)
                set(l, c.offset(px + x, y + 1, pz + z), b(y % 2 == 0 ? Blocks.CUT_SANDSTONE : Blocks.SMOOTH_SANDSTONE));
        }
    }

    private static void station(ServerLevel l, BlockPos c, RandomSource r) {
        for (int x = -R; x <= R; x++) for (int z = -12; z <= -9; z++) if (inside(x, z, R)) set(l, c.offset(x, 0, z), Blocks.GRAVEL.defaultBlockState());
        for (int x = -R; x <= R; x++) if (inside(x, -10, R - 1)) { set(l, c.offset(x, 1, -11), Blocks.RAIL.defaultBlockState()); set(l, c.offset(x, 1, -10), Blocks.RAIL.defaultBlockState()); }
        fill(l, c, -16, 1, -7, 16, 1, -6, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        for (int x = -14; x <= 14; x += 7) { fill(l, c, x, 1, -4, x, 5, -4, Blocks.STONE_BRICK_WALL.defaultBlockState()); }
        fill(l, c, -15, 6, -6, 15, 6, -2, Blocks.SPRUCE_SLAB.defaultBlockState());                // the roof over the platform
        for (int x = -12; x <= 12; x += 6) set(l, c.offset(x, 1, -2), Blocks.OAK_STAIRS.defaultBlockState());   // benches
        lamp(l, c, -18, 4); lamp(l, c, 18, 4);
    }

    private static void school(ServerLevel l, BlockPos c, RandomSource r) {
        box(l, c, -18, -18, 18, 4, 9, Blocks.STONE_BRICKS.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(), Blocks.GLASS_PANE.defaultBlockState());
        fill(l, c, -3, 1, 4, 3, 5, 4, Blocks.AIR.defaultBlockState());
        for (int x = -12; x <= 12; x += 4) for (int z = -10; z <= -4; z += 3) set(l, c.offset(x, 1, z), Blocks.OAK_SLAB.defaultBlockState());   // desks
        fill(l, c, -6, 2, -17, 6, 5, -17, Blocks.BLACK_CONCRETE.defaultBlockState());             // the blackboard
        for (int i = 0; i < 12; i++) set(l, c.offset(-16 + r.nextInt(32), 7 + r.nextInt(2), -16 + r.nextInt(18)), Blocks.COBWEB.defaultBlockState());
        for (int x = -15; x <= 15; x += 10) set(l, c.offset(x, 8, -6), Blocks.SOUL_LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }

    private static void village(ServerLevel l, BlockPos c, RandomSource r) {
        for (int x = -R; x <= R; x++) for (int z = -2; z <= 2; z++) if (inside(x, z, R)) set(l, c.offset(x, 0, z), Blocks.DIRT_PATH.defaultBlockState());
        int[][] houses = {{-18, -14}, {-6, -16}, {7, -14}, {-16, 7}, {8, 8}};
        for (int[] h : houses) {
            box(l, c, h[0], h[1], h[0] + 7, h[1] + 5, 4, Blocks.OAK_PLANKS.defaultBlockState(), Blocks.SPRUCE_SLAB.defaultBlockState(), Blocks.GLASS_PANE.defaultBlockState());
            set(l, c.offset(h[0] + 3, 1, h[1] + 5), Blocks.AIR.defaultBlockState()); set(l, c.offset(h[0] + 3, 2, h[1] + 5), Blocks.AIR.defaultBlockState());
        }
        set(l, c.offset(-3, 1, -10), Blocks.RED_BANNER.defaultBlockState());                       // the ramen shop sign
        tree(l, c, 17, -4, r); tree(l, c, -1, 14, r);
        for (int x = -15; x <= 15; x += 10) lamp(l, c, x, 3);
    }

    private static void battlefield(ServerLevel l, BlockPos c, RandomSource r) {
        for (int i = 0; i < 9; i++) {
            int cx = r.nextInt(30) - 15, cz = r.nextInt(30) - 15, rr = 2 + r.nextInt(3);
            for (int x = -rr; x <= rr; x++) for (int z = -rr; z <= rr; z++) if (inside(x, z, rr) && inside(cx + x, cz + z, R - 2)) {
                set(l, c.offset(cx + x, 0, cz + z), Blocks.BLACKSTONE.defaultBlockState());
                if (r.nextInt(6) == 0 && cz + z < 2) set(l, c.offset(cx + x, 1, cz + z), Blocks.FIRE.defaultBlockState());   // (no fire where the party comes in)
            }
        }
        for (int i = 0; i < 6; i++) { int x = r.nextInt(36) - 18, z = r.nextInt(36) - 18; if (inside(x, z, R - 3)) fill(l, c, x, 1, z, x + 1, 1 + r.nextInt(3), z, Blocks.CRACKED_STONE_BRICKS.defaultBlockState()); }
        fill(l, c, -14, 1, 14, -10, 2, 16, Blocks.IRON_BLOCK.defaultBlockState());               // a wrecked Government truck
        set(l, c.offset(-12, 3, 15), Blocks.CAMPFIRE.defaultBlockState());
    }
}
