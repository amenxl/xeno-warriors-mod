package com.xenowarriors.skill.ffr;

import com.xenowarriors.XenoWarriors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Kamatsu Norio Style of Life on a roll (a long streak, a high accuracy): the ground round the dancer turns into a
 * flashing dance floor for as long as the dance lasts - nothing can break it - and the enemies round about all come
 * for the dancer. A team's (back to back) is round the leader. Afterwards every block is put back as it was; what it
 * replaced is kept in the world's save too, so a crash mid-dance still gets it all back next time.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DanceFloor {
    private DanceFloor() {}

    /** How far out the floor goes; how far enemies come in from; how long it stays after the dance (ticks); the longest it lasts. */
    public static final int RADIUS = 7, PULL = 32, LINGER = 40, MAX_TICKS = 20 * 150;
    /** A roll: this many good notes in a row, at least this accuracy. */
    public static final int STREAK = 12;
    public static final float ACCURACY = 0.8F;

    private static final Block[] COLORS = {Blocks.MAGENTA_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE,
            Blocks.PINK_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.PURPLE_CONCRETE};

    static final class Floor {
        final UUID owner; final ResourceKey<Level> dim; final BlockPos center; final Map<BlockPos, BlockState> was = new LinkedHashMap<>();
        final long started; long overAt = -1;
        Floor(UUID owner, ResourceKey<Level> dim, BlockPos center, long started) { this.owner = owner; this.dim = dim; this.center = center; this.started = started; }
    }

    private static final Map<UUID, Floor> FLOORS = new HashMap<>();
    /** (Tests) floors laid, tiles, enemies drawn in. */
    public static int laid, tiles, pulled;

    /** The middle of their floor (on top of it), or null. */
    public static net.minecraft.world.phys.Vec3 centre(ServerPlayer p) {
        Floor f = FLOORS.get(p.getUUID());
        return f == null || f.dim != p.level().dimension() ? null : net.minecraft.world.phys.Vec3.atBottomCenterOf(f.center.above());
    }

    /** (Tests) hits enemies took standing on a floor. */
    public static int floorHits;

    /** On a floor now (their own, or their team's). */
    public static boolean active(ServerPlayer p) { return FLOORS.containsKey(p.getUUID()); }

    /** A floor's block (nothing breaks it). */
    public static boolean protects(LevelAccessor level, BlockPos pos) {
        if (FLOORS.isEmpty() || !(level instanceof Level l)) return false;
        for (Floor f : FLOORS.values()) if (f.dim == l.dimension() && f.was.containsKey(pos)) return true;
        return false;
    }

    /** Lays it round this player (a team's leader), if there's ground there. True if it went down. */
    public static boolean lay(ServerPlayer p) {
        if (FLOORS.containsKey(p.getUUID())) return false;
        ServerLevel l = p.serverLevel();
        BlockPos c = p.blockPosition().below();
        if (!floorable(l, c, p)) c = c.below();                                  // (a slab or a carpet underfoot: the block below it)
        if (!floorable(l, c, p)) return false;
        Floor f = new Floor(p.getUUID(), l.dimension(), c.immutable(), l.getGameTime());
        for (int dx = -RADIUS; dx <= RADIUS; dx++) for (int dz = -RADIUS; dz <= RADIUS; dz++) {
            if (dx * dx + dz * dz > RADIUS * RADIUS) continue;
            for (int dy : new int[]{0, 1, -1}) {                                  // (the ground near the dancer's level: a step up or down)
                BlockPos q = c.offset(dx, dy, dz);
                if (!floorable(l, q, p) || protects(l, q)) continue;
                f.was.put(q.immutable(), l.getBlockState(q));
                break;
            }
        }
        if (f.was.isEmpty()) return false;
        FLOORS.put(p.getUUID(), f);
        paint(l, f, 0);
        save(p.server);
        laid++;
        tiles += f.was.size();
        l.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1F, 1.5F);
        l.sendParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 0.3, p.getZ(), 30, RADIUS * 0.5, 0.2, RADIUS * 0.5, 1);
        p.displayClientMessage(net.minecraft.network.chat.Component.literal("On a roll - the dance floor's yours!").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE, net.minecraft.ChatFormatting.BOLD), true);
        return true;
    }

    /** A solid, full, plain block with room above it: a tile. (Not a chest or a sign, not bedrock, not someone else's base.) */
    static boolean floorable(ServerLevel l, BlockPos q, ServerPlayer p) {
        BlockState s = l.getBlockState(q);
        if (s.isAir() || s.hasBlockEntity() || !s.getFluidState().isEmpty() || s.getDestroySpeed(l, q) < 0 || !s.isCollisionShapeFullBlock(l, q)) return false;
        BlockState up = l.getBlockState(q.above());
        if (up.isCollisionShapeFullBlock(l, q.above())) return false;
        var base = com.xenowarriors.home.HomeBases.at(l, q);
        return base == null || base.owner().equals(p.getUUID());
    }

    private static void paint(ServerLevel l, Floor f, int phase) {
        for (BlockPos q : f.was.keySet()) {
            int dx = q.getX() - f.center.getX(), dz = q.getZ() - f.center.getZ();
            int ring = (int) Math.sqrt(dx * dx + dz * dz);
            int k = ((dx + dz) & 1) == 0 ? phase + ring : phase + ring + COLORS.length / 2;   // (a checkerboard, its colours rippling out)
            l.setBlock(q, COLORS[Math.floorMod(k, COLORS.length)].defaultBlockState(), 2 | 16);
        }
    }

    private static void restore(MinecraftServer s, Floor f) {
        ServerLevel l = s.getLevel(f.dim);
        if (l == null) return;
        for (var en : f.was.entrySet()) l.setBlock(en.getKey(), en.getValue(), 2 | 16);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || FLOORS.isEmpty()) return;
        MinecraftServer s = e.getServer();
        boolean changed = false;
        for (Floor f : new ArrayList<>(FLOORS.values())) {
            ServerLevel l = s.getLevel(f.dim);
            ServerPlayer o = s.getPlayerList().getPlayer(f.owner);
            long now = l == null ? 0 : l.getGameTime();
            boolean on = o != null && o.isAlive() && o.level() == l && (KamatsuNorio.dancing(o) || KamatsuNorio.teamDancing(o));
            if (on) f.overAt = -1; else if (f.overAt < 0) f.overAt = now + LINGER;
            if (l == null || !on && now >= f.overAt || now - f.started > MAX_TICKS) {
                FLOORS.remove(f.owner);
                restore(s, f);
                changed = true;
                continue;
            }
            if (now % 6 == 0) paint(l, f, (int) (now / 6));
            boolean lap = o != null && KamatsuNorio.circling(o);
            net.minecraft.world.phys.Vec3 mid = net.minecraft.world.phys.Vec3.atBottomCenterOf(f.center.above());
            if (o != null && (now % 10 == 0 || lap)) {                              // (everyone round about is drawn to the floor and comes for the dancer)
                var box = new net.minecraft.world.phys.AABB(f.center).inflate(PULL, 8, PULL);
                for (Mob m : l.getEntitiesOfClass(Mob.class, box, m -> m.isAlive() && m instanceof net.minecraft.world.entity.monster.Enemy
                        && com.xenowarriors.skill.SkillTargeting.canTarget(o, m))) {
                    if (now % 10 == 0) {
                        if (m.getTarget() != o) { m.setTarget(o); pulled++; }
                        if (!m.isNoAi() && m.distanceToSqr(o) > 4) m.getNavigation().moveTo(o, 1.3);
                    }
                    if (lap && !m.isNoAi()) {                                         // (the lap round the edge: they're swept in onto the floor)
                        net.minecraft.world.phys.Vec3 in = mid.subtract(m.position()).multiply(1, 0, 1);
                        double dist = in.length();
                        if (dist > RADIUS - 2.5 && dist < PULL) {
                            in = in.scale(0.22 / dist);
                            m.setDeltaMovement(in.x, m.getDeltaMovement().y, in.z);
                            m.hurtMarked = true;
                            if (now % 10 == 0) KamatsuNorio.gathered++;
                        }
                    }
                }
                if (now % 10 == 0) l.sendParticles(ParticleTypes.NOTE, f.center.getX() + 0.5, f.center.getY() + 1.3, f.center.getZ() + 0.5, 4, RADIUS * 0.5, 0.2, RADIUS * 0.5, 1);
            }
            if (on && o != null && now % 20 == 0) {                                   // (on the floor, an enemy keeps getting hurt - harder with the skill's tier)
                float dmg = (1.5F + 0.5F * com.xenowarriors.skill.SkillLevels.tier(o, KamatsuNorio.ID)) * KamatsuNorio.damageMult(o);
                var box = new net.minecraft.world.phys.AABB(f.center).inflate(RADIUS, 3, RADIUS);
                for (Mob m : l.getEntitiesOfClass(Mob.class, box, m -> m.isAlive() && m instanceof net.minecraft.world.entity.monster.Enemy
                        && com.xenowarriors.skill.SkillTargeting.canTarget(o, m))) {
                    double dx = m.getX() - mid.x, dz = m.getZ() - mid.z;
                    if (dx * dx + dz * dz > (RADIUS + 0.5) * (RADIUS + 0.5)) continue;
                    m.invulnerableTime = 0;
                    if (m.hurt(KamatsuNorio.source(o), dmg)) {
                        floorHits++;
                        l.sendParticles(ParticleTypes.NOTE, m.getX(), m.getY() + m.getBbHeight() + 0.3, m.getZ(), 2, 0.3, 0.1, 0.3, 1);
                    }
                }
            }
        }
        if (changed) save(s);
    }

    // ---------------------------------------------------------------- nothing breaks it

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent e) { if (protects(e.getLevel(), e.getPos())) e.setCanceled(true); }

    @SubscribeEvent
    public static void onExplode(ExplosionEvent.Detonate e) { if (!FLOORS.isEmpty()) e.getAffectedBlocks().removeIf(q -> protects(e.getLevel(), q)); }

    @SubscribeEvent
    public static void onLivingDestroy(LivingDestroyBlockEvent e) { if (protects(e.getEntity().level(), e.getPos())) e.setCanceled(true); }

    @SubscribeEvent
    public static void onPiston(net.minecraftforge.event.level.PistonEvent.Pre e) {   // (no pushing its tiles about: no piston near one works)
        if (FLOORS.isEmpty() || !(e.getLevel() instanceof Level l)) return;
        for (Floor f : FLOORS.values()) if (f.dim == l.dimension() && f.center.distSqr(e.getPos()) < (RADIUS + 14) * (RADIUS + 14)) { e.setCanceled(true); return; }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent e) { if (protects(e.getLevel(), e.getPos())) e.setCanceled(true); }

    // ---------------------------------------------------------------- kept in the save (a crash mid-dance: put back next start)

    static final class Saved extends SavedData {
        final ListTag floors = new ListTag();
        @Override public CompoundTag save(CompoundTag t) { t.put("floors", floors.copy()); return t; }
        static Saved load(CompoundTag t) { Saved s = new Saved(); s.floors.addAll(t.getList("floors", 10)); return s; }
    }

    private static Saved data(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(Saved::load, Saved::new, "xenowarriors_dance_floors"); }

    private static void save(MinecraftServer s) {
        Saved d = data(s);
        d.floors.clear();
        for (Floor f : FLOORS.values()) {
            CompoundTag c = new CompoundTag();
            c.putString("dim", f.dim.location().toString());
            ListTag b = new ListTag();
            for (var en : f.was.entrySet()) { CompoundTag x = new CompoundTag(); x.putLong("p", en.getKey().asLong()); x.put("s", NbtUtils.writeBlockState(en.getValue())); b.add(x); }
            c.put("blocks", b);
            d.floors.add(c);
        }
        d.setDirty();
    }

    @SubscribeEvent
    public static void onStarted(net.minecraftforge.event.server.ServerStartedEvent e) {
        MinecraftServer s = e.getServer();
        Saved d = data(s);
        if (d.floors.isEmpty()) return;
        int n = 0;
        for (var t : d.floors) {
            CompoundTag c = (CompoundTag) t;
            ResourceLocation dim = ResourceLocation.tryParse(c.getString("dim"));
            ServerLevel l = dim == null ? null : s.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
            if (l == null) continue;
            for (var x : c.getList("blocks", 10)) {
                CompoundTag b = (CompoundTag) x;
                l.setBlock(BlockPos.of(b.getLong("p")), NbtUtils.readBlockState(l.holderLookup(Registries.BLOCK), b.getCompound("s")), 2 | 16);
                n++;
            }
        }
        d.floors.clear();
        d.setDirty();
        XenoWarriors.LOGGER.info("Dance floors left from last time put back ({} blocks)", n);
    }

    @SubscribeEvent
    public static void onStopping(net.minecraftforge.event.server.ServerStoppingEvent e) {
        for (Floor f : FLOORS.values()) restore(e.getServer(), f);
        FLOORS.clear();
        save(e.getServer());
    }

    /** (Tests) */
    public static int tilesForTest(ServerPlayer p) { Floor f = FLOORS.get(p.getUUID()); return f == null ? 0 : f.was.size(); }
    public static BlockPos aTileForTest(ServerPlayer p) { Floor f = FLOORS.get(p.getUUID()); return f == null || f.was.isEmpty() ? null : f.was.keySet().iterator().next(); }
    public static BlockState wasForTest(ServerPlayer p, BlockPos q) { Floor f = FLOORS.get(p.getUUID()); return f == null ? null : f.was.get(q); }
}
