package com.xenowarriors.world;

import com.xenowarriors.XenoWarriors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;

/**
 * Swinging a sword cuts the grass in front of you (grass, tall grass, ferns) - a plain swing, or an Epic Fight attack
 * (EpicFightLungeStopMixin calls {@link #efAttackTick}). Now and then a health orb comes out of it, and rarely a Money
 * note.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class GrassCutting {
    private GrassCutting() {}

    public static final double REACH = 3.0;
    public static final float ORB_CHANCE = 0.02F, MONEY_CHANCE = 0.006F;
    /** (Tests) blades of grass cut, orbs and notes that came out; a test chance (-1: the real ones). */
    public static int cut, orbs, notes;
    public static float testChance = -1F;
    private static final Map<UUID, Long> LAST = new java.util.HashMap<>();

    /** A sword - vanilla or modded (Epic Fight's greatswords, katanas... are swords too) or a blade by its name. */
    public static boolean sword(ItemStack s) {
        if (s.isEmpty()) return false;
        if (s.getItem() instanceof net.minecraft.world.item.SwordItem) return true;
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem());
        String n = id == null ? "" : id.getPath();
        return n.contains("sword") || n.contains("katana") || n.contains("blade") || n.contains("tachi") || n.contains("uchigatana") || n.contains("longsword");
    }

    static boolean grass(BlockState b) {
        return b.is(Blocks.GRASS) || b.is(Blocks.TALL_GRASS) || b.is(Blocks.FERN) || b.is(Blocks.LARGE_FERN);
    }

    /** A plain swing starting (swingTime is 0 on the tick after swing()). */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        if (p.swinging && p.swingTime == 0) swing(p);
    }

    /** An Epic Fight attack animation moving them this tick (server side). */
    public static void efAttackTick(Player p) {
        if (p instanceof ServerPlayer sp && !(p instanceof FakePlayer)) swing(sp);
    }

    /** Cuts the grass in an arc in front of them (at most once every 4 ticks). */
    public static void swing(ServerPlayer p) {
        if (p.isSpectator() || !sword(p.getMainHandItem())) return;
        long now = p.level().getGameTime();
        Long last = LAST.get(p.getUUID());
        if (last != null && now - last < 4 && now >= last) return;
        LAST.put(p.getUUID(), now);
        if (LAST.size() > 200) LAST.clear();
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1e-4) look = Vec3.directionFromRotation(0, p.getYRot());
        look = look.normalize();
        BlockPos feet = p.blockPosition();
        int r = (int) Math.ceil(REACH);
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) for (int dy = -1; dy <= 1; dy++) {
            BlockPos q = feet.offset(dx, dy, dz);
            BlockState b = l.getBlockState(q);
            if (!grass(b)) continue;
            Vec3 to = Vec3.atCenterOf(q).subtract(p.getX(), Vec3.atCenterOf(q).y, p.getZ());
            double d = to.length();
            if (d > REACH || d > 0.6 && to.normalize().dot(look) < 0.35) continue;     // (in front: a ~140 degree arc)
            l.destroyBlock(q, true, p);
            cut++;
            float orbChance = testChance >= 0 ? testChance : ORB_CHANCE, noteChance = testChance >= 0 ? testChance : MONEY_CHANCE;
            if (l.random.nextFloat() < orbChance) {                                          // a health orb out of the grass
                var orb = com.xenowarriors.entity.ModEntities.HEALTH_ORB.get().create(l);
                if (orb != null) {
                    orb.moveTo(q.getX() + 0.5, q.getY() + 0.4, q.getZ() + 0.5, 0, 0);
                    orb.setDeltaMovement((l.random.nextDouble() - 0.5) * 0.15, 0.25, (l.random.nextDouble() - 0.5) * 0.15);
                    l.addFreshEntity(orb);
                    orbs++;
                }
            }
            if (l.random.nextFloat() < noteChance) {                                         // rarely, some Money
                ItemEntity it = new ItemEntity(l, q.getX() + 0.5, q.getY() + 0.4, q.getZ() + 0.5, new ItemStack(com.xenowarriors.item.ModItems.MONEY_NOTE.get()));
                it.setDeltaMovement(0, 0.25, 0);
                l.addFreshEntity(it);
                notes++;
            }
        }
    }
}
