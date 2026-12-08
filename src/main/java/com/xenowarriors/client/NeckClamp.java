package com.xenowarriors.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

/**
 * The last thing done to a humanoid's pose (mixin.HumanoidModelMixin): the head kept within what a neck can do. Looking
 * straight down at a cake at your feet, a nod or a look-up added by an animation on top of looking up or down - past
 * this the face turns to the sky or the ground and only the top or back of the head shows, which looks broken on our
 * characters (Mikiko's head "going backwards"). Not when the whole body's tipped over (crawling, swimming, gliding,
 * lying down, a dive): there the head's angle is meant to be what it is.
 */
public final class NeckClamp {
    private NeckClamp() {}

    /** How far the head can tip from the body: up (looking up), down (looking down). Radians. */
    public static final float UP = 1.1F, DOWN = 1.0F;
    /** (Tests) heads kept from tipping too far. */
    public static int clamped;

    public static void apply(HumanoidModel<?> m, LivingEntity e) {
        if (e.isSleeping() || e.isFallFlying() || e.isVisuallySwimming() || e.isAutoSpinAttack()) return;
        Pose pose = e.getPose();
        if (pose != Pose.STANDING && pose != Pose.CROUCHING) return;
        if (Math.abs(m.body.xRot) > 0.6F) return;
        if (EntityPoses.state(e, com.xenowarriors.anim.Poses.KNOCKDOWN, 0F) != null) return;
        if (e instanceof Player p && (com.xenowarriors.client.party.PartyClient.knockedOut(p) || com.xenowarriors.client.mikiko.MikikoAnimations.dive(p, 0F) > 0.05F)) return;
        float lo = m.body.xRot - UP, hi = m.body.xRot + DOWN;
        if (m.head.xRot >= lo && m.head.xRot <= hi) return;
        m.head.xRot = Mth.clamp(m.head.xRot, lo, hi);
        m.hat.copyFrom(m.head);
        clamped++;
    }
}
