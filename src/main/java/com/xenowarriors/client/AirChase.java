package com.xenowarriors.client;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.AirChasePacket;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Everyone fights like Mikiko against something in the air: attack while locked on to an enemy up in the air, out of
 * reach - if you can fly you take off and dash up to it; if you can't, you leap up to its height (and the landing does
 * no fall damage: AirChasePacket). Every character, your own made ones too. (Mikiko and Rhalix already in the air:
 * their aerial combo's own dash does it - AerialCombo.)
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class AirChase {
    private AirChase() {}

    public static final double RANGE = 20, REACH = 3.2, MAX_RISE = 22;
    private static long lastAt;
    /** (Tests) leaps and take-offs. */
    public static int leaps, takeoffs;

    @SubscribeEvent
    public static void onAttack(InputEvent.InteractionKeyMappingTriggered e) {
        if (!e.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p != null && mc.screen == null) chase(p, LockOn.target());
    }

    /** Off after it, if it's up in the air out of reach. True if you went. */
    public static boolean chase(LocalPlayer p, LivingEntity t) {
        if (t == null || !t.isAlive() || p.isPassenger() || p.isSpectator() || p.isFallFlying() || p.isInWater()) return false;
        if (!airborne(t)) return false;                                               // (only something truly up in the air)
        double dy = t.getY() - p.getY(), dist = p.distanceTo(t);
        if (dist <= REACH || dist > RANGE || dy < 1.5) return false;
        if (com.xenowarriors.client.mikiko.AerialCombo.applies(p)) return false;     // (Mikiko / Rhalix mid-air: their combo dashes)
        long now = p.level().getGameTime();
        if (now - lastAt < 12) return false;
        lastAt = now;
        Vec3 to = t.position().add(0, t.getBbHeight() * 0.4, 0).subtract(p.position());
        if (p.getAbilities().mayfly) {                                                 // can fly: take off and dash up to it
            if (!p.getAbilities().flying) { p.getAbilities().flying = true; p.onUpdateAbilities(); }
            p.setDeltaMovement(to.normalize().scale(Math.min(1.6, (to.length() - 1.8) * 0.45)));
            takeoffs++;
        } else {                                                                       // can't: leap up to its height
            if (!p.onGround()) return false;
            double rise = Math.min(MAX_RISE, dy + 0.6);
            double vy = 0.42; int apex = 0;
            for (; vy < 3.2; vy += 0.04) { int[] a = new int[1]; if (peak(vy, a) >= rise) { apex = a[0]; break; } }
            if (apex == 0) { vy = 3.2; int[] a = new int[1]; peak(vy, a); apex = a[0]; }   // (as high as a leap goes)
            int ticks = Math.max(1, apex);
            double horiz = Math.max(0, Math.hypot(to.x, to.z) - 1.5);
            double vh = Math.min(1.4, horiz * (1 - 0.91) / (1 - Math.pow(0.91, ticks)));    // (air drag 0.91 a tick: there by the top of the jump)
            Vec3 flat = new Vec3(to.x, 0, to.z);
            flat = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize().scale(vh);
            p.setDeltaMovement(flat.x, vy, flat.z);
            p.hasImpulse = true;
            leaps++;
        }
        p.level().addParticle(net.minecraft.core.particles.ParticleTypes.CLOUD, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0.05, 0);
        ModNetwork.sendToServer(new AirChasePacket(t.getId()));
        return true;
    }

    /** In the air and well off the ground (not just jumping). */
    static boolean airborne(LivingEntity t) {
        if (t.onGround() || t.isInWater() || t.isInLava() || t.isPassenger()) return false;
        return com.xenowarriors.corrupted.SoulAltitude.above(t) > 2.2;
    }

    /** How high a jump starting at this upward speed gets (Minecraft's gravity and drag); a[0]: ticks to the top. */
    static double peak(double vy, int[] a) {
        double y = 0, v = vy; int n = 0;
        while (v > 0 && n < 200) { y += v; v = (v - 0.08) * 0.98; n++; }
        a[0] = n;
        return y;
    }
}
