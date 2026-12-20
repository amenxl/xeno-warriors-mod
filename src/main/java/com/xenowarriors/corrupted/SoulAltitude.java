package com.xenowarriors.corrupted;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Corrupted souls (and the C-Soul) stay low: no more than {@link #MAX} blocks over the ground under them - unless
 * they're past level 100 and whoever they're after (or a player near them) is flying: then they follow them up. Corrupted souls mostly drift along just over the ground
 * ({@link #LOW}); only now and then (about once every half minute, for a few seconds) do they take to the air.
 */
public final class SoulAltitude {
    public static final double MAX = 10;
    /** A corrupted soul's height off the ground when it isn't taking flight. */
    public static final double LOW = 1.6;
    /** Chance per tick a corrupted soul takes flight, and for how long (ticks: FLIGHT + up to FLIGHT_MORE). */
    static final int FLIGHT_CHANCE = 600, FLIGHT = 60, FLIGHT_MORE = 80;
    private static final String FLY = "xw_soul_fly";
    /** (Tests) flights taken. */
    public static int flights;
    private static final double PROBE = 24;

    private SoulAltitude() {}

    /** Flying for real: creative/skill flight, an elytra, or hanging in the air well off the ground and not falling (other mods' flight). */
    public static boolean flying(LivingEntity t) {
        if (t == null) return false;
        if (t instanceof Player p && p.getAbilities().flying) return true;
        if (t.isFallFlying()) return true;
        if (!(t instanceof Player)) return t.isNoGravity() && !t.onGround();
        return t instanceof Player && !t.onGround() && !t.isInWater() && !t.isPassenger() && t.fallDistance < 1F && above(t) > 3.5;
    }

    /** Past this level, corrupted souls and the Distortions' foes fly after someone flying. */
    public static final int FLY_LEVEL = 100;

    /**
     * Past level 100 and whoever it's fighting is flying - or, after a player (or no one), a player within 24 blocks is:
     * it takes to the air after them. The one it goes after, or null.
     */
    public static LivingEntity flyTarget(Mob m) {
        if (com.xenowarriors.scaling.EnemyScaling.level(m) <= FLY_LEVEL) return null;
        LivingEntity t = m.getTarget();
        if (t != null && t.isAlive() && flying(t)) return t;
        if (t != null && !(t instanceof Player)) return null;
        Player near = m.level().getNearestPlayer(m, 24);
        return near != null && !near.isSpectator() && !near.isCreative() && flying(near) ? near : null;
    }

    static boolean chasesUp(Mob m) { return flyTarget(m) != null; }

    /** Blocks between it and the ground under it ({@link #PROBE} if nothing's that close). */
    public static double above(net.minecraft.world.entity.Entity e) {
        Vec3 a = e.position();
        var hit = e.level().clip(new ClipContext(a, a.subtract(0, PROBE, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, e));
        return hit.getType() == HitResult.Type.MISS ? PROBE : a.y - hit.getLocation().y;
    }

    /** Call every server tick: over the limit (and its target isn't flying), it's pulled back down. Returns how high it is. */
    public static double tick(Mob m) {
        double h = above(m);
        if (chasesUp(m)) return h;
        double cap = MAX;
        if (m instanceof CorruptedSoulEntity) {                                  // (a corrupted soul: low, but for a flight now and then)
            int fly = m.getPersistentData().getInt(FLY);
            if (fly > 0) m.getPersistentData().putInt(FLY, fly - 1);
            else if (m.getRandom().nextInt(FLIGHT_CHANCE) == 0) { m.getPersistentData().putInt(FLY, FLIGHT + m.getRandom().nextInt(FLIGHT_MORE)); flights++; }
            else cap = LOW;
            LivingEntity t = m.getTarget();                                        // (after someone up on a ledge or a roof: up to them)
            if (t != null && t.isAlive()) cap = Math.min(MAX, Math.max(cap, t.getY() - (m.getY() - h) + 1.5));
        }
        if (h > cap) {
            Vec3 v = m.getDeltaMovement();
            double down = -Math.min(0.35, 0.06 + (h - cap) * 0.04);
            m.setDeltaMovement(v.x, Math.min(v.y, down), v.z);
        } else if (h > cap - 1.5 && m.getDeltaMovement().y > 0) {
            Vec3 v = m.getDeltaMovement();
            m.setDeltaMovement(v.x, v.y * 0.3, v.z);                 // eases up to the ceiling instead of bouncing off it
        }
        return h;
    }
}
