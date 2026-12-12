package com.xenowarriors.story;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;

/**
 * Side missions' own map (the user, Dec 2026): a dimension of themed arenas, one per side mission going on - a city
 * street for gangs and Sky Haters, a Government facility for agents, a dark forest for Corrupted Souls and the
 * possessed, a floating sky island for knights, ruins for the SR, a crystal cave for Elementalists, a training yard for
 * targets. Built when the mission starts, the party is taken there (their bots follow) and back where they were after.
 * The arenas can't be changed (no breaking, placing or explosions), and walls of light keep everyone in.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SideArenas {
    private SideArenas() {}

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, XenoWarriors.id("side"));
    /** Half-width of the fighting floor, the wall height, and how far apart arenas are. */
    public static final int R = 20, WALL = 14, SPACING = 256, Y = 100;
    static final String BACK = "xw_side_back";
    private static final Set<Integer> USED = new HashSet<>();
    /** (Tests) arenas built. */
    public static int built;

    public static boolean is(Level l) { return l.dimension() == LEVEL; }

    public static ServerLevel level(net.minecraft.server.MinecraftServer s) { return s.getLevel(LEVEL); }

    /** The look for a kind of trouble. */
    public static String theme(String enemy) {
        return switch (enemy) {
            case "gang", "sky_hater" -> "street";
            case "gov", "gov_elite" -> "facility";
            case "corrupted_soul", "dark_possessed", "vessel" -> "forest";
            case "knight", "skylander" -> "sky";
            case "sr" -> "ruins";
            case "elementalist" -> "crystal";
            default -> "yard";
        };
    }

    /** A free arena slot (its centre at slot * SPACING along x). */
    public static int take() { int i = 0; while (USED.contains(i)) i++; USED.add(i); return i; }
    public static void free(int slot) { USED.remove(slot); }
    public static BlockPos center(int slot) { return new BlockPos(slot * SPACING, Y, 0); }

    // ------------------------------------------------------------------ building

    public static void build(ServerLevel l, int slot, String theme) {
        buildRaw(l, slot, theme);
        BlockPos c = center(slot);
        com.xenowarriors.world.Connect.region(l, c.offset(-R - 4, -14, -R - 4), c.offset(R + 4, WALL + 8, R + 4));   // fences, panes and walls join up
    }

    private static void buildRaw(ServerLevel l, int slot, String theme) {
        BlockPos c = center(slot);
        RandomSource rnd = RandomSource.create(slot * 31L + theme.hashCode());
        for (int cx = (c.getX() - R - 8) >> 4; cx <= (c.getX() + R + 8) >> 4; cx++)
            for (int cz = (c.getZ() - R - 8) >> 4; cz <= (c.getZ() + R + 8) >> 4; cz++) l.getChunk(cx, cz);
        clear(l, c);
        BlockState floor, edge;
        switch (theme) {
            case "street" -> { floor = Blocks.GRAY_CONCRETE.defaultBlockState(); edge = Blocks.SMOOTH_STONE.defaultBlockState(); }
            case "facility" -> { floor = Blocks.WHITE_CONCRETE.defaultBlockState(); edge = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(); }
            case "forest" -> { floor = Blocks.PODZOL.defaultBlockState(); edge = Blocks.COARSE_DIRT.defaultBlockState(); }
            case "sky" -> { floor = Blocks.GRASS_BLOCK.defaultBlockState(); edge = Blocks.MOSS_BLOCK.defaultBlockState(); }
            case "ruins" -> { floor = Blocks.COBBLESTONE.defaultBlockState(); edge = Blocks.MOSSY_COBBLESTONE.defaultBlockState(); }
            case "crystal" -> { floor = Blocks.DEEPSLATE_TILES.defaultBlockState(); edge = Blocks.CALCITE.defaultBlockState(); }
            default -> { floor = Blocks.GRASS_BLOCK.defaultBlockState(); edge = Blocks.DIRT_PATH.defaultBlockState(); }
        }
        boolean round = theme.equals("sky");
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
            if (round && dx * dx + dz * dz > R * R) continue;
            boolean rim = round ? dx * dx + dz * dz > (R - 2) * (R - 2) : Math.abs(dx) >= R - 1 || Math.abs(dz) >= R - 1;
            set(l, c.offset(dx, -1, dz), rim ? edge : floor);
            set(l, c.offset(dx, -2, dz), theme.equals("sky") ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState());
            if (round) for (int dy = 3; dy < 3 + Math.max(0, (R - (int) Math.sqrt(dx * dx + dz * dz)) / 3); dy++) set(l, c.offset(dx, -dy, dz), Blocks.STONE.defaultBlockState());   // (the island's underside)
        }
        switch (theme) {
            case "street" -> street(l, c, rnd);
            case "facility" -> facility(l, c, rnd);
            case "forest" -> forest(l, c, rnd);
            case "sky" -> sky(l, c, rnd);
            case "ruins" -> ruins(l, c, rnd);
            case "crystal" -> crystal(l, c, rnd);
            default -> yard(l, c, rnd);
        }
        // walls of light: nobody falls off or wanders out
        for (int dx = -R - 1; dx <= R + 1; dx++) for (int dz = -R - 1; dz <= R + 1; dz++) {
            boolean wall = round ? (dx * dx + dz * dz > R * R && dx * dx + dz * dz <= (R + 1.5) * (R + 1.5)) : Math.abs(dx) == R + 1 || Math.abs(dz) == R + 1;
            if (!wall) continue;
            for (int dy = -1; dy < WALL; dy++) set(l, c.offset(dx, dy, dz), Blocks.BARRIER.defaultBlockState());
        }
        built++;
    }

    private static void clear(ServerLevel l, BlockPos c) {
        BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
        for (int dx = -R - 3; dx <= R + 3; dx++) for (int dz = -R - 3; dz <= R + 3; dz++) for (int dy = -12; dy <= WALL + 6; dy++)
            if (!l.getBlockState(b.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz)).isAir()) l.setBlock(b, Blocks.AIR.defaultBlockState(), 2 | 16);
    }

    private static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2 | 16); }

    private static void column(ServerLevel l, BlockPos base, int h, BlockState s) { for (int y = 0; y < h; y++) set(l, base.above(y), s); }

    private static void street(ServerLevel l, BlockPos c, RandomSource r) {
        // the road down the middle (with its line) and sidewalks; shopfronts along both sides
        for (int dx = -R; dx <= R; dx++) {
            for (int dz = -4; dz <= 4; dz++) set(l, c.offset(dx, -1, dz), Blocks.BLACK_CONCRETE.defaultBlockState());
            if (dx % 4 != 0) set(l, c.offset(dx, -1, 0), Blocks.YELLOW_CONCRETE.defaultBlockState());
        }
        for (int side = -1; side <= 1; side += 2)
            for (int b = -R + 1; b < R - 4; b += 8) {
                int h = 6 + r.nextInt(6);
                BlockState wall = r.nextBoolean() ? Blocks.BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
                for (int dx = b; dx < b + 7; dx++) for (int dy = 0; dy < h; dy++)
                    set(l, c.offset(dx, dy, side * (R - 1)), (dy % 3 == 1 && dx % 2 == 0 && dy < h - 1) ? Blocks.GLASS_PANE.defaultBlockState() : wall);
            }
        for (int dx = -R + 3; dx < R; dx += 9) for (int side = -1; side <= 1; side += 2) {   // lamps
            column(l, c.offset(dx, 0, side * 6), 4, Blocks.IRON_BARS.defaultBlockState());
            set(l, c.offset(dx, 4, side * 6), Blocks.SEA_LANTERN.defaultBlockState());
        }
        for (int i = 0; i < 4; i++) set(l, c.offset(r.nextInt(R * 2 - 6) - R + 3, 0, (r.nextBoolean() ? 1 : -1) * (7 + r.nextInt(8))), Blocks.BARREL.defaultBlockState());
    }

    private static void facility(ServerLevel l, BlockPos c, RandomSource r) {
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++)
            if (dx % 6 == 0 || dz % 6 == 0) set(l, c.offset(dx, -1, dz), Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
        for (int dx = -R + 4; dx < R; dx += 9) for (int dz = -R + 4; dz < R; dz += 9) {
            if (Math.abs(dx) < 4 && Math.abs(dz) < 4) continue;
            column(l, c.offset(dx, 0, dz), 6, Blocks.IRON_BLOCK.defaultBlockState());
            set(l, c.offset(dx, 6, dz), Blocks.SEA_LANTERN.defaultBlockState());
        }
        for (int i = -R + 2; i <= R - 2; i++) for (int dy = 0; dy < 5; dy++) {                    // glass offices on two sides
            set(l, c.offset(i, dy, -R + 1), dy == 0 || dy == 4 ? Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.LIGHT_BLUE_STAINED_GLASS_PANE.defaultBlockState());
            set(l, c.offset(R - 1, dy, i), dy == 0 || dy == 4 ? Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.LIGHT_BLUE_STAINED_GLASS_PANE.defaultBlockState());
        }
        for (int i = 0; i < 6; i++) {                                                             // crates to take cover behind
            BlockPos p = c.offset(r.nextInt(R * 2 - 8) - R + 4, 0, r.nextInt(R * 2 - 8) - R + 4);
            if (p.distManhattan(c) < 5) continue;
            set(l, p, Blocks.IRON_BLOCK.defaultBlockState()); set(l, p.east(), Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
        }
    }

    private static void forest(ServerLevel l, BlockPos c, RandomSource r) {
        for (int i = 0; i < 14; i++) {
            BlockPos p = c.offset(r.nextInt(R * 2 - 4) - R + 2, 0, r.nextInt(R * 2 - 4) - R + 2);
            if (p.distManhattan(c) < 6) continue;
            int h = 5 + r.nextInt(4);
            column(l, p, h, Blocks.DARK_OAK_LOG.defaultBlockState());
            BlockState leaf = Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = h - 2; dy <= h; dy++)
                if (Math.abs(dx) + Math.abs(dz) < 4 && l.getBlockState(p.offset(dx, dy, dz)).isAir()) set(l, p.offset(dx, dy, dz), leaf);
        }
        for (int i = 0; i < 40; i++) {
            BlockPos p = c.offset(r.nextInt(R * 2) - R, 0, r.nextInt(R * 2) - R);
            if (l.getBlockState(p).isAir()) set(l, p, (i % 5 == 0 ? Blocks.COBWEB : i % 2 == 0 ? Blocks.FERN : Blocks.DEAD_BUSH).defaultBlockState());
        }
        for (int i = 0; i < 5; i++) set(l, c.offset(r.nextInt(R * 2 - 4) - R + 2, 0, r.nextInt(R * 2 - 4) - R + 2), Blocks.SOUL_LANTERN.defaultBlockState());
    }

    private static void sky(ServerLevel l, BlockPos c, RandomSource r) {
        for (int a = 0; a < 6; a++) {                                                             // quartz pillars round the island
            double ang = a * Math.PI / 3;
            BlockPos p = c.offset((int) Math.round(Math.cos(ang) * (R - 5)), 0, (int) Math.round(Math.sin(ang) * (R - 5)));
            column(l, p, 5 + r.nextInt(3), Blocks.QUARTZ_PILLAR.defaultBlockState());
        }
        for (int i = 0; i < 12; i++) {                                                            // clouds drifting below and around
            BlockPos p = c.offset(r.nextInt(R * 3) - R * 3 / 2, -6 - r.nextInt(8), r.nextInt(R * 3) - R * 3 / 2);
            for (int dx = -3; dx <= 3; dx++) for (int dz = -2; dz <= 2; dz++) if (r.nextFloat() < 0.7F) set(l, p.offset(dx, 0, dz), Blocks.WHITE_WOOL.defaultBlockState());
        }
        for (int i = 0; i < 20; i++) {
            BlockPos p = c.offset(r.nextInt(R * 2) - R, 0, r.nextInt(R * 2) - R);
            if (l.getBlockState(p.below()).is(Blocks.GRASS_BLOCK) && l.getBlockState(p).isAir())
                set(l, p, (i % 3 == 0 ? Blocks.OXEYE_DAISY : Blocks.GRASS).defaultBlockState());
        }
    }

    private static void ruins(ServerLevel l, BlockPos c, RandomSource r) {
        for (int i = 0; i < 10; i++) {
            BlockPos p = c.offset(r.nextInt(R * 2 - 6) - R + 3, 0, r.nextInt(R * 2 - 6) - R + 3);
            if (p.distManhattan(c) < 6) continue;
            boolean along = r.nextBoolean();
            int len = 3 + r.nextInt(5);
            for (int k = 0; k < len; k++) {
                int h = 1 + r.nextInt(4);
                column(l, along ? p.east(k) : p.south(k), h, (r.nextBoolean() ? Blocks.MOSSY_STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS).defaultBlockState());
            }
        }
        for (int i = 0; i < 15; i++) {
            BlockPos p = c.offset(r.nextInt(R * 2) - R, 0, r.nextInt(R * 2) - R);
            if (l.getBlockState(p).isAir()) set(l, p, Blocks.COBBLESTONE_SLAB.defaultBlockState());
        }
    }

    private static void crystal(ServerLevel l, BlockPos c, RandomSource r) {
        Block[] glass = {Blocks.PURPLE_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS, Blocks.MAGENTA_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS};
        for (int i = 0; i < 12; i++) {
            BlockPos p = c.offset(r.nextInt(R * 2 - 6) - R + 3, 0, r.nextInt(R * 2 - 6) - R + 3);
            if (p.distManhattan(c) < 6) continue;
            int h = 2 + r.nextInt(5);
            column(l, p, h, glass[r.nextInt(glass.length)].defaultBlockState());
            set(l, p.above(h), Blocks.AMETHYST_CLUSTER.defaultBlockState());
        }
        for (int i = 0; i < 14; i++) {
            BlockPos p = c.offset(r.nextInt(R * 2) - R, -1, r.nextInt(R * 2) - R);
            set(l, p, Blocks.AMETHYST_BLOCK.defaultBlockState());
        }
    }

    private static void yard(ServerLevel l, BlockPos c, RandomSource r) {
        for (int dx = -R + 1; dx <= R - 1; dx++) { set(l, c.offset(dx, 0, -R + 1), Blocks.OAK_FENCE.defaultBlockState()); set(l, c.offset(dx, 0, R - 1), Blocks.OAK_FENCE.defaultBlockState()); }
        for (int dz = -R + 1; dz <= R - 1; dz++) { set(l, c.offset(-R + 1, 0, dz), Blocks.OAK_FENCE.defaultBlockState()); set(l, c.offset(R - 1, 0, dz), Blocks.OAK_FENCE.defaultBlockState()); }
        for (int i = 0; i < 8; i++) {
            BlockPos p = c.offset(r.nextInt(R * 2 - 6) - R + 3, 0, r.nextInt(R * 2 - 6) - R + 3);
            if (p.distManhattan(c) > 4) set(l, p, Blocks.HAY_BLOCK.defaultBlockState());
        }
    }

    // ------------------------------------------------------------------ in and out

    /** Into the arena (where they were is kept, also on the player in case of a crash). */
    public static void enter(ServerPlayer p, int slot, int i) {
        ServerLevel to = level(p.server);
        if (to == null) return;
        CompoundTag t = new CompoundTag();
        t.putString("dim", p.level().dimension().location().toString());
        t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ());
        t.putFloat("yRot", p.getYRot()); t.putFloat("xRot", p.getXRot());
        if (!is(p.level())) p.getPersistentData().put(BACK, t);
        BlockPos c = center(slot);
        double a = i * Math.PI / 2;
        p.teleportTo(to, c.getX() + 0.5 + Math.cos(a) * 2, c.getY(), c.getZ() + 0.5 + Math.sin(a) * 2, p.getYRot(), 0F);
        p.fallDistance = 0;
    }

    /** Into the side missions' map at this spot (a race course), remembering where they were. */
    static void enterAt(ServerPlayer p, Vec3 at, float yaw) {
        ServerLevel to = level(p.server);
        if (to == null) return;
        CompoundTag t = new CompoundTag();
        t.putString("dim", p.level().dimension().location().toString());
        t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ());
        t.putFloat("yRot", p.getYRot()); t.putFloat("xRot", p.getXRot());
        if (!is(p.level())) p.getPersistentData().put(BACK, t);
        p.teleportTo(to, at.x, at.y, at.z, yaw, 0F);
        p.fallDistance = 0;
    }

    /** Back where they were before the side mission (or to their spawn). */
    public static void leave(ServerPlayer p) {
        CompoundTag t = p.getPersistentData().getCompound(BACK);
        p.getPersistentData().remove(BACK);
        if (!is(p.level())) return;
        ServerLevel to = t.contains("dim") ? p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(t.getString("dim")))) : null;
        if (to != null && !is(to)) { p.teleportTo(to, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getFloat("yRot"), t.getFloat("xRot")); return; }
        ServerLevel ow = p.server.overworld();
        BlockPos s = p.getRespawnPosition() != null && p.getRespawnDimension() == Level.OVERWORLD ? p.getRespawnPosition() : ow.getSharedSpawnPos();
        p.teleportTo(ow, s.getX() + .5, s.getY() + 1, s.getZ() + .5, p.getYRot(), 0);
    }

    /** A spot on the arena floor for a foe (away from the middle, where the party starts). */
    public static Vec3 spot(ServerLevel l, int slot, RandomSource r) {
        BlockPos c = center(slot);
        for (int t = 0; t < 20; t++) {
            double a = r.nextDouble() * Math.PI * 2, d = 8 + r.nextDouble() * (R - 10);
            BlockPos p = c.offset((int) Math.round(Math.cos(a) * d), 0, (int) Math.round(Math.sin(a) * d));
            if (l.getBlockState(p).isAir() && l.getBlockState(p.above()).isAir() && l.getBlockState(p.below()).isSolid()) return Vec3.atBottomCenterOf(p);
        }
        return Vec3.atBottomCenterOf(c.offset(R / 2, 0, 0));
    }

    // ------------------------------------------------------------------ it can't be changed

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (e.getLevel() instanceof Level l && is(l) && !e.getPlayer().isCreative()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (e.getLevel() instanceof Level l && is(l) && !(e.getEntity() instanceof net.minecraft.world.entity.player.Player p && p.isCreative())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplode(ExplosionEvent.Detonate e) { if (is(e.getLevel())) e.getAffectedBlocks().clear(); }

    /** Logged in inside an arena whose mission is over (after a crash or a logout): back where they were. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && is(p.level()) && !StorySides.inSide(p) && !BonusQuests.in(p) && !com.xenowarriors.faction.FactionJobArenas.inArena(p)) {
            leave(p);
            p.displayClientMessage(Component.literal("That side mission is over - you're back where you were.").withStyle(ChatFormatting.GRAY), false);
        }
    }

    public static void serverReset() { USED.clear(); }
}
