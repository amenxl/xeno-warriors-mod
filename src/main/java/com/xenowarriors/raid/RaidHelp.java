package com.xenowarriors.raid;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Collection;
import java.util.List;

/**
 * Every raid (the Sky Haters' on a village, a faction's on you, pirates): the raiders show up outlined in red for
 * everyone near (client.RaidGlow) - through walls, so they're easy to find; and a raider that wandered far off (on foot,
 * not on a ship or in a vehicle) is brought back near the closest player, onto open ground.
 */
public final class RaidHelp {
    private RaidHelp() {}

    /** Further than this from every player: brought back. How close it's put (a ring round the player). */
    public static final double FAR = 40, NEAR_MIN = 8, NEAR_MAX = 14;
    /** (Tests) raiders brought back; glow lists sent. */
    public static int broughtBack, glowSent;

    /** Once a second or so for a raid: the red outlines, and the far ones brought in (if {@code bring}). */
    public static void assist(ServerLevel l, Collection<? extends LivingEntity> raiders, List<ServerPlayer> players, boolean bring) {
        if (raiders.isEmpty() || players.isEmpty()) return;
        int[] ids = raiders.stream().filter(LivingEntity::isAlive).mapToInt(LivingEntity::getId).toArray();
        for (ServerPlayer p : players) com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.RaidGlowPacket(ids), p);
        glowSent++;
        if (!bring) return;
        for (LivingEntity r : raiders) {
            if (!r.isAlive() || r.level() != l || r.isPassenger() || r.isVehicle()) continue;
            ServerPlayer close = null;
            double best = Double.MAX_VALUE;
            for (ServerPlayer p : players) {
                if (p.level() != l || !p.isAlive() || p.isSpectator()) continue;
                double d = p.distanceToSqr(r);
                if (d < best) { best = d; close = p; }
            }
            if (close == null || best < FAR * FAR) continue;
            BlockPos at = spotNear(l, close, r);
            if (at == null) continue;
            r.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            r.fallDistance = 0;
            if (r instanceof net.minecraft.world.entity.Mob m) { m.getNavigation().stop(); if (m.getTarget() == null) m.setTarget(close); }
            broughtBack++;
        }
    }

    /** Open ground a few blocks from the player (at about their height), or null. */
    static BlockPos spotNear(ServerLevel l, ServerPlayer p, LivingEntity who) {
        for (int k = 0; k < 12; k++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, d = NEAR_MIN + p.getRandom().nextDouble() * (NEAR_MAX - NEAR_MIN);
            int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
            if (!l.hasChunkAt(new BlockPos(x, p.getBlockY(), z))) continue;
            BlockPos top = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            BlockPos feet = Math.abs(top.getY() - p.getBlockY()) <= 6 ? top : findNear(l, x, p.getBlockY(), z);
            if (feet == null) continue;
            if (!l.getBlockState(feet.below()).isFaceSturdy(l, feet.below(), net.minecraft.core.Direction.UP)) continue;
            if (!l.noCollision(who, who.getType().getDimensions().makeBoundingBox(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5))) continue;
            if (!l.getFluidState(feet).isEmpty()) continue;
            return feet;
        }
        return null;
    }

    /** Indoors or under a roof: a floor near the player's own height. */
    private static BlockPos findNear(ServerLevel l, int x, int y, int z) {
        for (int dy = 0; dy <= 4; dy++) for (int s : new int[]{1, -1}) {
            BlockPos q = new BlockPos(x, y + dy * s, z);
            if (l.getBlockState(q).isAir() && l.getBlockState(q.above()).isAir() && !l.getBlockState(q.below()).isAir()) return q;
        }
        return null;
    }
}
