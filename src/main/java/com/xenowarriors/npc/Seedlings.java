package com.xenowarriors.npc;

import com.xenowarriors.XenoWarriors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Seedling townsfolk (the user: "some villages will have Seedlings as NPCs; have them spawn in forest-like areas; have
 * them normally hide from humans and Skylanders"):
 * <ul>
 *   <li><b>Wild Seedlings</b> live in forests (and taigas, jungles): now and then, near a player in one, one to three
 *   of them are about. They keep away from people - townsfolk, Skylanders, and players who aren't sneaking (creep up
 *   on them) - and don't chop trees or build. They wander off again when no one's near.</li>
 *   <li><b>Village Seedlings</b>: about a third of villages (with a Shopkeeper) have two Seedlings among their
 *   townsfolk, living like everyone else there.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Seedlings {
    private Seedlings() {}

    public static final String TAG = "xw_seedling", WILD = "xw_seedling_wild", VILLAGE_DONE = "xw_seedlings_done";
    public static final int MAX_NEAR = 4;
    /** (Tests) wild groups spawned, village Seedlings settled. */
    public static int groups, settled;

    public static boolean is(LivingEntity e) { return e != null && e.getPersistentData().getBoolean(TAG); }

    /** Seedling townsfolk's looks: humanoid grass people (tools/xw/npcs/seedling_folk.py). */
    public static final String[] LOOKS = {"seedfolk_a", "seedfolk_b", "seedfolk_c"};
    public static String folkLook(net.minecraft.util.RandomSource r) { return LOOKS[r.nextInt(LOOKS.length)]; }

    /** Someone with a trade (Shopkeeper, Aurora Trader, Keyblade Merchant, Pet Dealer): never runs off from people. */
    public static boolean trader(HumanNpcEntity h) {
        return com.xenowarriors.shop.Shopkeepers.is(h) || com.xenowarriors.shop.AuroraTraders.is(h) || com.xenowarriors.compat.kk.KhMaterials.is(h) || PetDealers.is(h);
    }
    public static boolean wild(LivingEntity e) { return e != null && e.getPersistentData().getBoolean(WILD); }

    /** Who a wild Seedling keeps away from: townsfolk who aren't Seedlings, Skylanders, and players who aren't sneaking. */
    public static boolean hidesFrom(LivingEntity e) {
        if (e instanceof HumanNpcEntity h) return !is(h);
        if (e instanceof SkylanderEntity) return true;
        return e instanceof Player p && !p.isShiftKeyDown() && !p.isCreative() && !p.isSpectator();
    }

    /** A forest-like place. */
    public static boolean forest(ServerLevel l, BlockPos pos) {
        var b = l.getBiome(pos);
        return b.is(BiomeTags.IS_FOREST) || b.is(BiomeTags.IS_TAIGA) || b.is(BiomeTags.IS_JUNGLE);
    }

    public static HumanNpcEntity make(ServerLevel l, BlockPos at, boolean wild) {
        HumanNpcEntity h = ModNpcs.HUMAN.get().create(l);
        if (h == null) return null;
        h.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, l.random.nextFloat() * 360F, 0F);
        try { h.finalizeSpawn(l, l.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null); } catch (Throwable ignored) {}
        h.makeGentle(wild);                                                         // (no Seedling is a Sky Hater; the wild ones don't fight)
        h.setLook(folkLook(l.random));                                             // (grass people - not the Seedling King's own look)
        h.getPersistentData().putBoolean(TAG, true);
        if (wild) h.getPersistentData().putBoolean(WILD, true);
        else h.setPersistenceRequired();
        l.addFreshEntity(h);
        return h;
    }

    /**
     * Worlds from before: a Seedling that took up a trade goes back to an ordinary townsperson's look (the traders all
     * ended up in the Seedling King's look), and the other Seedlings in the King's look get a grass person's.
     */
    static void fixUp(HumanNpcEntity h) {
        if (trader(h)) {
            h.getPersistentData().remove(TAG); h.getPersistentData().remove(WILD);
            if ("seedling".equals(h.look()) || h.look().startsWith("seedfolk")) h.setLook("");
        } else if ("seedling".equals(h.look())) h.setLook(folkLook(h.getRandom()));
    }

    /** (Tests) times a wild Seedling ran off. */
    public static int fled;

    /** A wild Seedling with someone near (12 blocks, in sight): it runs off, away from them, into the trees. */
    @SubscribeEvent
    public static void onLivingTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof HumanNpcEntity h) || h.level().isClientSide || h.tickCount % 5 != 0) return;
        if (h.tickCount % 100 == 0 && is(h)) fixUp(h);
        if (!wild(h) || h.possessed() || trader(h)) return;
        LivingEntity near = null;
        double best = 12 * 12;
        for (LivingEntity o : h.level().getEntitiesOfClass(LivingEntity.class, h.getBoundingBox().inflate(12), o -> o != h && o.isAlive() && hidesFrom(o))) {
            double d = o.distanceToSqr(h);
            if (d < best && h.hasLineOfSight(o)) { best = d; near = o; }
        }
        if (near == null) return;
        var away = h.position().subtract(near.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0E-4) away = new net.minecraft.world.phys.Vec3(1, 0, 0);
        var to = h.position().add(away.normalize().scale(10));
        if (h.getNavigation().isDone() || h.tickCount % 20 == 0) {
            if (h.getNavigation().moveTo(to.x, h.getY(), to.z, 1.35)) fled++;
        }
    }

    /** Every 30 seconds near a player: a forest might have a few wild Seedlings; a village might take in two. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 600 != 211 || !(p.level() instanceof ServerLevel l)) return;
        if (l.dimension() != Level.OVERWORLD || p.isSpectator()) return;
        // a village: decided once (by where its Shopkeeper is), a third of them
        var shops = l.getEntitiesOfClass(HumanNpcEntity.class, p.getBoundingBox().inflate(48), com.xenowarriors.shop.Shopkeepers::is);
        if (!shops.isEmpty()) {
            HumanNpcEntity shop = shops.get(0);
            if (!shop.getPersistentData().getBoolean(VILLAGE_DONE)) {
                shop.getPersistentData().putBoolean(VILLAGE_DONE, true);
                if (Math.floorMod(shop.getUUID().getLeastSignificantBits(), 3) == 0) {
                    for (int i = 0; i < 2; i++) {
                        BlockPos at = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, shop.blockPosition().offset(l.random.nextInt(9) - 4, 0, l.random.nextInt(9) - 4));
                        if (make(l, at, false) != null) settled++;
                    }
                }
            }
            return;                                                                     // (not wild ones right by a village)
        }
        if (!forest(l, p.blockPosition()) || l.random.nextFloat() > 0.2F) return;
        if (l.getEntitiesOfClass(HumanNpcEntity.class, p.getBoundingBox().inflate(64), Seedlings::is).size() >= MAX_NEAR) return;
        double a = l.random.nextDouble() * Math.PI * 2, d = 24 + l.random.nextInt(16);
        BlockPos col = BlockPos.containing(p.getX() + Math.cos(a) * d, p.getY(), p.getZ() + Math.sin(a) * d);
        if (!l.hasChunkAt(col)) return;
        BlockPos at = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, col);
        if (!forest(l, at) || !l.getBlockState(at.below()).isSolidRender(l, at.below()) || l.getFluidState(at).isSource() || !l.getBlockState(at).isAir()) return;
        int n = 1 + l.random.nextInt(3);
        for (int i = 0; i < n; i++) make(l, l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.offset(l.random.nextInt(5) - 2, 0, l.random.nextInt(5) - 2)), true);
        groups++;
    }
}
