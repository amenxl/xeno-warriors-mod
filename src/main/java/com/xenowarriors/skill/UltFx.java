package com.xenowarriors.skill;

import com.xenowarriors.XwFx;
import com.xenowarriors.compat.Effeks;
import com.xenowarriors.network.ElementFxPacket;
import com.xenowarriors.network.FxPacket;
import com.xenowarriors.skill.sp.SpUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * What everyone's ultimates are made of (Dec 2026 - only Rhalix's and Mikiko's felt like ultimates): solid shapes in
 * their colour (network.ElementFxPacket), the ground shaking, the other mods' effects where they're installed - and a
 * finisher, so each one ends on something instead of fizzling out.
 */
public final class UltFx {
    private UltFx() {}

    private static void s(ServerLevel l, int kind, int c, Entity e, Vec3 a, Vec3 b, double size, int life) { ElementFxPacket.coloured(l, kind, c, e, a, b, (float) size, life); }

    public static void nova(ServerLevel l, int c, Vec3 at, double r) { s(l, ElementFxPacket.NOVA, c, null, at, Vec3.ZERO, r, (int) (12 + r)); }
    public static void blast(ServerLevel l, int c, Vec3 at, double r) { s(l, ElementFxPacket.BLAST, c, null, at, Vec3.ZERO, r, (int) (12 + r * 1.6)); }
    public static void pillar(ServerLevel l, int c, Vec3 at, double w) { s(l, ElementFxPacket.PILLAR, c, null, at, Vec3.ZERO, w, 24); }
    public static void circle(ServerLevel l, int c, Entity on, double r, int life) { s(l, ElementFxPacket.CIRCLE, c, on, on.position(), Vec3.ZERO, r, life); }
    public static void circle(ServerLevel l, int c, Vec3 at, double r, int life) { s(l, ElementFxPacket.CIRCLE, c, null, at, Vec3.ZERO, r, life); }
    public static void aura(ServerLevel l, int c, Entity on, double size, int life) { s(l, ElementFxPacket.AVATAR, c, on, on.position(), Vec3.ZERO, size, life); }
    public static void gather(ServerLevel l, int c, Entity on, double size, int life) { s(l, ElementFxPacket.GATHER, c, on, on.position(), Vec3.ZERO, size, life); }
    public static void beam(ServerLevel l, int c, Vec3 from, Vec3 to, double w, int life) { s(l, ElementFxPacket.BEAM, c, null, from, to.subtract(from), w, life); }
    /** A beam out of their hands that turns with them, this long. */
    public static void beamFrom(ServerLevel l, int c, Entity who, double len, double w, int life) { s(l, ElementFxPacket.BEAM, c, who, who.position(), who.getLookAngle().scale(len), w, life); }
    public static void meteor(ServerLevel l, int c, Vec3 from, Vec3 to, double size, int life) { s(l, ElementFxPacket.METEOR, c, null, from, to, size, life); }
    /** Out of the ground, from here along dir. */
    public static void spikes(ServerLevel l, int c, Vec3 at, Vec3 dir, double size) { s(l, ElementFxPacket.SPIKES, c, null, at, dir, size, 36); }
    public static void spikesRound(ServerLevel l, int c, Vec3 at, int n, double len, double size) {
        for (int i = 0; i < n; i++) { double a = i * Math.PI * 2 / n + 0.3; spikes(l, c, at, new Vec3(Math.cos(a) * len, 0, Math.sin(a) * len), size); }
    }
    /** A crescent facing dir, leaning by tilt. */
    public static void slash(ServerLevel l, int c, Vec3 at, Vec3 dir, double tilt, double r, int life) { s(l, ElementFxPacket.SLASH, c, null, at, new Vec3(dir.x, tilt, dir.z), r, life); }
    /** Two crossing cuts through someone. */
    public static void cross(ServerLevel l, int c, LivingEntity t, Vec3 from, double r) {
        Vec3 d = t.position().subtract(from).multiply(1, 0, 1);
        d = d.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : d.normalize();
        Vec3 at = t.position().add(0, t.getBbHeight() * 0.55, 0).subtract(d.scale(r * 0.75));
        slash(l, c, at, d, 0.8, r, 12);
        slash(l, c, at, d, -0.8, r, 12);
    }

    /** The ground shakes for whoever's near. */
    public static void shake(ServerLevel l, int c, Vec3 at, double size) { XwFx.send(l, FxPacket.SHOCK, at.x, at.y, at.z, c, (float) size); }

    /** The last blow of an ultimate: everyone within r is hit for dmg and thrown, in a blast that looks like it. */
    public static void finish(ServerPlayer p, int c, Vec3 at, double r, float dmg) {
        ServerLevel l = p.serverLevel();
        blast(l, c, at, r);
        nova(l, c, at, r * 1.25);
        pillar(l, c, at, r * 0.28);
        shake(l, c, at, r);
        Effeks.play(l, Effeks.BURST, at.add(0, 0.8, 0), (float) Math.min(2.6, r * 0.35), p.getYRot());
        l.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.6, at.z, 3, r * 0.3, 0.3, r * 0.3, 0);
        l.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.4F, 0.65F);
        l.playSound(null, BlockPos.containing(at), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.8F, 0.7F);
        for (LivingEntity e : SpUtil.around(p, at, r)) {
            e.invulnerableTime = 0;
            e.hurt(p.damageSources().playerAttack(p), dmg);
            Vec3 d = e.position().subtract(at).multiply(1, 0, 1);
            d = d.lengthSqr() < 1e-4 ? p.getLookAngle().multiply(1, 0, 1) : d.normalize();
            e.setDeltaMovement(d.scale(1.1).add(0, 0.55, 0));
            e.hurtMarked = true;
        }
        finishers++;
    }
    /** (Tests) */
    public static int finishers;

    /** ...after this many ticks, on them where they are then (if they're still up). */
    public static void finishLater(ServerPlayer p, int ticks, int c, double r, float dmg) {
        ServerScheduler.later(ticks, () -> { if (p.isAlive()) finish(p, c, p.position(), r, dmg); });
    }
}
