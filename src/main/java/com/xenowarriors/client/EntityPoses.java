package com.xenowarriors.client;

import com.xenowarriors.anim.Poses;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/** Draws anim/Poses on any humanoid model: one lasting state underneath, one short action on top. */
public final class EntityPoses {
    private record P(int pose, int start, int ticks) {}

    private static final Map<Integer, P> STATE = com.xenowarriors.client.ClientReset.perLife(new HashMap<>()), ACTION = com.xenowarriors.client.ClientReset.perLife(new HashMap<>());

    private EntityPoses() {}

    public static void set(int id, int pose, int ticks) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        Entity e = level.getEntity(id);
        if (e == null) return;
        if (pose == Poses.CLEAR) { STATE.remove(id); return; }
        (Poses.isState(pose) ? STATE : ACTION).put(id, new P(pose, e.tickCount, ticks));
    }

    /** The action pose an entity is in (for non-humanoid models to read), or -1. */
    public static int action(Entity e) {
        P p = ACTION.get(e.getId());
        return p != null && e.tickCount - p.start <= p.ticks ? p.pose : -1;
    }

    /** In one of our poses right now (an action or a lasting state)? Epic Fight hands the body back to us for these. */
    public static boolean posed(Entity e) {
        if (action(e) >= 0) return true;
        P s = STATE.get(e.getId());
        return s != null && e.tickCount - s.start <= s.ticks;
    }

    /** {ticks into it, how long it lasts} if the entity is in this lasting state right now, else null. */
    public static float[] state(Entity e, int pose, float partial) {
        P s = STATE.get(e.getId());
        if (s == null || s.pose != pose) return null;
        float t = e.tickCount - s.start + partial;
        return t < 0 || t > s.ticks ? null : new float[]{t, s.ticks};
    }

    public static float actionTime(Entity e, float partial) {
        P p = ACTION.get(e.getId());
        return p == null ? 0 : (e.tickCount - p.start + partial) / Math.max(1, p.ticks);
    }

    /** (Tests) what ended the last action early, and what's stored now. */
    public static String lastEnd = "-";
    public static String debug(Entity e) { return "action " + ACTION.get(e.getId()) + " state " + STATE.get(e.getId()) + " tick " + e.tickCount + " last end " + lastEnd; }

    public static void apply(HumanoidModel<?> m, LivingEntity e, float age) {
        if (Math.abs(age - e.tickCount) > 3F) age = e.tickCount;                  // (drawn with a clock of its own - a face on the HUD, a menu's model: that threw a dance or a pose away halfway)
        P s = STATE.get(e.getId());
        if (s != null) {
            float t = age - s.start;
            if (t > s.ticks || t < -2) STATE.remove(e.getId());
            else state(m, s.pose, t, s.ticks);
        }
        P a = ACTION.get(e.getId());
        if (a != null) {
            float t = age - a.start;
            if (t > a.ticks || t < -2) { lastEnd = a + " at " + age; ACTION.remove(e.getId()); }
            else if (a.pose < Poses.EL_THROW || a.pose > Poses.EL_CHARGE || !YouMoves.now(e)) action(m, a.pose, Math.max(0, t), a.ticks);   // (a made character's own move for the skill instead)
        }
    }

    // ---------------------------------------------------------------- helpers

    private static float smooth(float x) { x = Mth.clamp(x, 0F, 1F); return x * x * (3F - 2F * x); }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    /** Fade in over the first {@code in} ticks and out over the last {@code out}. */
    private static float w(float t, float dur, float in, float out) {
        return Math.min(smooth(t / in), smooth((dur - t) / out));
    }

    private static void pose(ModelPart p, float w, float x, float y, float z) {
        p.xRot = lerp(p.xRot, x, w);
        p.yRot = lerp(p.yRot, y, w);
        p.zRot = lerp(p.zRot, z, w);
    }

    // ---------------------------------------------------------------- dances (keyframes, looped)

    /**
     * Each keyframe: right arm x y z, left arm x y z, right leg x z, left leg x z, body yaw, body roll, head pitch, head
     * roll, and how far the whole body dips (model pixels). Up-raised arms lean out with a negative z on the right
     * (positive on the left); lowered ones with a positive z on the right.
     */
    private static final Map<Integer, float[][]> DANCE = new HashMap<>();
    /** Ticks per keyframe. */
    private static final Map<Integer, Integer> DANCE_STEP = new HashMap<>();
    static {
        DANCE.put(Poses.DANCE_ARMS, new float[][]{           // (the first clip)
                {-2.9F, 0F, -0.45F, -2.9F, 0F, 0.45F, 0F, 0.05F, 0F, -0.05F, 0F, 0F, -0.2F, 0F, 0F},          // arms up in a V
                {-2.8F, 0F, -0.55F, -2.8F, 0F, 0.55F, -0.2F, 0.05F, -0.2F, -0.05F, 0F, 0F, -0.1F, 0F, 1.2F},   // ...a bounce
                {-0.2F, -0.3F, 0.8F, -0.2F, 0.3F, -0.8F, -0.25F, 0.1F, 0.15F, -0.05F, 0.5F, 0.12F, 0F, -0.15F, 0.5F},   // hands on hips, twisting
                {-0.2F, -0.3F, 0.8F, -0.2F, 0.3F, -0.8F, 0.15F, 0.05F, -0.25F, -0.1F, -0.5F, -0.12F, 0F, 0.15F, 0.5F},  // ...the other way
                {-2.6F, 0.2F, -0.2F, -2.6F, -0.2F, 0.2F, 0F, 0.05F, 0F, -0.05F, 0F, 0F, -0.25F, 0F, 1F},       // fists pumped up
                {-0.1F, 0F, 1.3F, -0.1F, 0F, -1.3F, -0.4F, 0.2F, 0.1F, -0.1F, 0F, 0.08F, 0F, 0.2F, 0.3F}});     // arms flung out, a step
        DANCE_STEP.put(Poses.DANCE_ARMS, 6);
        DANCE.put(Poses.DANCE_HEAD, new float[][]{           // (the second clip)
                {-0.6F, 0F, -0.5F, -2.6F, 0F, -0.4F, -0.1F, 0.05F, 0.1F, -0.05F, 0.1F, 0.15F, 0F, 0.2F, 0.2F},     // hand behind the head, the other arm across
                {-0.4F, 0F, 0.7F, -2.6F, 0F, -0.4F, 0.1F, 0.08F, -0.1F, -0.02F, -0.1F, -0.15F, 0F, -0.2F, 0.9F}});  // ...swung out, swaying back
        DANCE_STEP.put(Poses.DANCE_HEAD, 8);
        DANCE.put(Poses.DANCE_CHIKA, new float[][]{          // (the third clip)
                {-1.4F, 0.6F, 0F, -1.6F, 0.6F, 0F, -0.3F, 0.05F, 0.1F, -0.05F, 0.35F, 0F, 0F, 0.1F, 0.5F},      // arms across in front, to one side
                {-1.6F, -0.6F, 0F, -1.4F, -0.6F, 0F, 0.1F, 0.05F, -0.3F, -0.05F, -0.35F, 0F, 0F, -0.1F, 0.5F},  // ...and the other
                {-2.0F, -0.3F, 0F, -1.0F, 0.4F, 0F, 0F, 0.05F, 0F, -0.05F, 0F, 0.1F, -0.1F, 0F, 0F},           // a point up
                {-2.8F, 0F, -0.3F, -2.8F, 0F, 0.3F, 0F, 0.05F, 0F, -0.05F, 0F, 0F, -0.25F, 0F, 0F},            // hands up
                {-1.3F, -0.3F, 0F, -1.3F, 0.3F, 0F, -0.15F, 0.05F, -0.15F, -0.05F, 0F, 0F, 0.1F, 0F, 1.2F},     // paws at the chest, knees bent
                {-1.5F, 0.1F, 0F, -0.6F, 0.5F, 0F, 0F, 0.05F, 0F, -0.05F, 0.3F, 0F, 0F, 0.1F, 0.3F}});          // a point out
        DANCE_STEP.put(Poses.DANCE_CHIKA, 6);
        DANCE.put(Poses.DANCE_PUMP, new float[][]{           // (the fourth clip)
                {-1.6F, 0F, 0.2F, 0.4F, 0F, -0.2F, -0.9F, 0.05F, 0.2F, -0.05F, 0.15F, 0F, 0F, 0F, 0.3F},       // right arm up, right knee up
                {0.4F, 0F, 0.2F, -1.6F, 0F, -0.2F, 0.2F, 0.05F, -0.9F, -0.05F, -0.15F, 0F, 0F, 0F, 0.3F},      // ...left
                {-1.2F, -0.5F, 0F, -1.2F, 0.5F, 0F, 0F, 0.05F, 0F, -0.05F, 0F, 0F, 0.1F, 0F, 1.2F},             // fists in, a dip
                {-0.3F, 0F, 1F, -0.3F, 0F, -1F, -0.3F, 0.3F, 0F, -0.2F, 0F, 0F, -0.1F, 0F, 0F}});               // arms out, a step
        DANCE_STEP.put(Poses.DANCE_PUMP, 5);
        DANCE.put(Poses.DANCE_SHUFFLE, new float[][]{        // (the sixth clip)
                {-1.5F, 0.25F, 0F, -1.2F, -0.1F, 0F, -0.6F, 0.15F, 0.3F, -0.1F, 0.2F, 0F, 0.1F, 0F, 1.5F},     // arms out front, a knee up
                {-1.6F, 0.4F, 0F, -1.6F, -0.4F, 0F, -0.2F, 0.2F, -0.2F, -0.2F, 0F, 0F, 0.1F, 0F, 2.2F},        // both in, low
                {-1.2F, 0.1F, 0F, -1.5F, -0.25F, 0F, 0.3F, 0.1F, -0.6F, -0.15F, -0.2F, 0F, 0.1F, 0F, 1.5F},    // ...the other knee
                {-1.6F, 0.4F, 0F, -1.6F, -0.4F, 0F, -0.2F, 0.2F, -0.2F, -0.2F, 0F, 0F, 0.1F, 0F, 2.2F}});
        DANCE_STEP.put(Poses.DANCE_SHUFFLE, 4);
        DANCE.put(Poses.DANCE_WALK, new float[][]{           // (the fifth clip: skipping over to them)
                {-1.1F, 0F, 0.3F, 0.6F, 0F, -0.15F, 0.5F, 0.05F, -1.0F, -0.05F, 0.15F, 0F, 0F, 0.1F, 0F},
                {0.6F, 0F, 0.15F, -1.1F, 0F, -0.3F, -1.0F, 0.05F, 0.5F, -0.05F, -0.15F, 0F, 0F, -0.1F, 0F}});
        DANCE_STEP.put(Poses.DANCE_WALK, 5);
        // rap battles (keyframes as above: right arm, left arm, legs, body, head, dip)
        DANCE.put(Poses.RAP_SPIT, new float[][]{             // the mic up at the mouth, the other hand chopping the beat
                {-2.0F, -0.45F, 0F, -0.9F, 0.2F, 0.1F, 0F, 0.05F, 0F, -0.05F, 0.1F, 0F, 0.12F, 0F, 0.3F},
                {-2.0F, -0.45F, 0F, -1.5F, 0.3F, 0F, 0F, 0.05F, 0F, -0.05F, 0.15F, 0F, -0.05F, 0F, 0F},
                {-2.0F, -0.45F, 0F, -0.6F, 0.5F, 0.2F, -0.15F, 0.05F, 0F, -0.05F, 0.05F, 0F, 0.14F, 0F, 0.45F},
                {-2.0F, -0.4F, 0F, -1.7F, -0.2F, 0F, 0F, 0.05F, 0F, -0.05F, 0.1F, 0F, -0.08F, 0F, 0F}});
        DANCE_STEP.put(Poses.RAP_SPIT, 5);
        DANCE.put(Poses.RAP_POINT, new float[][]{            // pointing them out, leaning in, a step
                {-1.6F, 0.05F, 0F, -0.3F, 0F, -0.2F, 0F, 0.05F, 0F, -0.05F, -0.1F, 0F, 0.1F, 0F, 0.3F},
                {-1.45F, 0.05F, 0F, -0.6F, 0.2F, -0.1F, 0F, 0.05F, 0F, -0.05F, -0.15F, 0F, -0.05F, 0F, 0F},
                {-1.7F, -0.1F, 0F, -0.2F, 0F, -0.3F, -0.25F, 0.05F, 0F, -0.05F, -0.05F, 0F, 0.12F, 0F, 0.4F},
                {-1.5F, 0.1F, 0F, -0.5F, 0.1F, -0.1F, 0F, 0.05F, 0F, -0.05F, -0.1F, 0F, 0F, 0F, 0F}});
        DANCE_STEP.put(Poses.RAP_POINT, 5);
        DANCE.put(Poses.RAP_HYPE, new float[][]{             // both arms swinging down on the beat, bouncing
                {-1.2F, 0F, 0.3F, -1.2F, 0F, -0.3F, 0F, 0.05F, 0F, -0.05F, 0F, 0F, 0.15F, 0F, 0.6F},
                {-0.3F, 0F, 0.5F, -0.3F, 0F, -0.5F, 0F, 0.05F, 0F, -0.05F, 0F, 0F, -0.1F, 0F, 0F},
                {-1.4F, -0.3F, 0.2F, -1.4F, 0.3F, -0.2F, 0F, 0.05F, 0F, -0.05F, 0.2F, 0F, 0.15F, 0F, 0.6F},
                {-0.2F, 0F, 0.6F, -0.2F, 0F, -0.6F, 0F, 0.05F, 0F, -0.05F, -0.2F, 0F, -0.1F, 0F, 0F}});
        DANCE_STEP.put(Poses.RAP_HYPE, 5);
        DANCE.put(Poses.RAP_LISTEN, new float[][]{           // their bars: arms crossed, nodding along
                {-1.05F, -0.75F, 0F, -0.95F, 0.75F, 0F, 0F, 0.05F, 0F, -0.05F, 0F, 0F, 0.15F, 0F, 0F},
                {-1.05F, -0.75F, 0F, -0.95F, 0.75F, 0F, 0F, 0.05F, 0F, -0.05F, 0.05F, 0F, -0.05F, 0.05F, 0.2F}});
        DANCE_STEP.put(Poses.RAP_LISTEN, 7);
    }

    private static void dance(HumanoidModel<?> m, int pose, float t, int dur) {
        float[][] k = DANCE.get(pose);
        int step = DANCE_STEP.getOrDefault(pose, 6);
        float w = w(t, dur, 3F, 4F), f = t / step;
        int i = Mth.floor(f) % k.length;
        float[] a = k[i], b = k[(i + 1) % k.length];
        float s = smooth((f - Mth.floor(f)) * 1.6F);                             // (a snap onto each move, a hold, then on)
        float[] v = new float[15];
        for (int j = 0; j < 15; j++) v[j] = lerp(a[j], b[j], s);
        pose(m.rightArm, w, v[0], v[1], v[2]);
        pose(m.leftArm, w, v[3], v[4], v[5]);
        pose(m.rightLeg, w, v[6], 0F, v[7]);
        pose(m.leftLeg, w, v[8], 0F, v[9]);
        m.body.yRot = lerp(m.body.yRot, v[10], w);
        m.body.zRot = lerp(m.body.zRot, v[11], w);
        m.head.xRot += v[12] * w;
        m.head.zRot += v[13] * w;
        float dip = v[14] * w;
        for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm}) p.y += dip;
        m.hat.copyFrom(m.head);
    }

    // ---------------------------------------------------------------- lasting states

    private static void state(HumanoidModel<?> m, int pose, float t, int dur) {
        float w = w(t, dur, 3F, 3F);
        switch (pose) {
            case Poses.CLASH -> {           // both hands thrust out holding the blast, leaning in and straining
                float shake = Mth.sin(t * 2.7F) * 0.06F;
                float aimX = m.head.xRot - Mth.HALF_PI;
                pose(m.rightArm, w, aimX + shake, -0.25F, 0.05F);
                pose(m.leftArm, w, aimX - shake, 0.25F, -0.05F);
                pose(m.rightLeg, w, -0.45F, 0F, 0.1F);
                pose(m.leftLeg, w, 0.5F, 0F, -0.1F);
                m.body.xRot = lerp(m.body.xRot, 0.22F, w);
                m.head.zRot = shake * 0.5F * w;
            }
            case Poses.BOUND -> {           // arms pinned to the sides, twisting to get free
                float tw = Mth.sin(t * 1.1F) * 0.18F, jerk = Mth.sin(t * 3.3F) * 0.05F;
                pose(m.rightArm, w, 0.05F + jerk, 0F, 0.05F);
                pose(m.leftArm, w, 0.05F - jerk, 0F, -0.05F);
                pose(m.rightLeg, w, 0F, 0F, 0.02F);
                pose(m.leftLeg, w, 0F, 0F, -0.02F);
                m.body.yRot = lerp(m.body.yRot, tw, w);
                m.head.xRot += 0.25F * w;
                m.head.zRot = tw * 0.6F * w;
            }
            case Poses.HEAVY -> {           // hunched under the weight, arms hanging, dragging steps
                m.body.xRot = lerp(m.body.xRot, 0.45F, w);
                pose(m.rightArm, w, m.rightArm.xRot * 0.3F + 0.35F, 0F, 0.1F);
                pose(m.leftArm, w, m.leftArm.xRot * 0.3F + 0.35F, 0F, -0.1F);
                m.rightLeg.xRot *= lerp(1F, 0.4F, w);
                m.leftLeg.xRot *= lerp(1F, 0.4F, w);
                m.head.xRot += 0.2F * w;
            }
            case Poses.SLIDING -> {         // no grip: arms windmilling for balance
                float flail = Mth.sin(t * 0.9F);
                pose(m.rightArm, w, -1.2F + flail * 0.9F, 0F, 1.1F);
                pose(m.leftArm, w, -1.2F - flail * 0.9F, 0F, -1.1F);
                pose(m.rightLeg, w, 0.3F * flail, 0F, 0.25F);
                pose(m.leftLeg, w, -0.3F * flail, 0F, -0.25F);
                m.body.zRot = flail * 0.15F * w;
            }
            case Poses.SIT -> {             // sitting: hips down at the feet's level (a seat, or the floor), legs out in front, hands on the knees
                float d = 12F * w;
                for (ModelPart p : new ModelPart[]{m.head, m.hat, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) p.y += d;
                pose(m.rightLeg, w, -1.45F, 0.12F, 0.05F);
                pose(m.leftLeg, w, -1.45F, -0.12F, -0.05F);
                if (Math.abs(m.rightArm.xRot) < 0.3F) pose(m.rightArm, w, -0.55F, -0.1F, 0.05F);   // (unless a gesture has the arm already)
                if (Math.abs(m.leftArm.xRot) < 0.3F) pose(m.leftArm, w, -0.55F, 0.1F, -0.05F);
            }
            default -> {}
        }
    }

    // ---------------------------------------------------------------- actions

    private static void action(HumanoidModel<?> m, int pose, float t, int dur) {
        float aimX = m.head.xRot - Mth.HALF_PI, aimY = m.head.yRot;
        switch (pose) {
            case Poses.EL_CHARGE -> {       // power gathering in cupped hands at the hip
                float w = w(t, dur, 3F, 2F), sh = Mth.sin(t * 3F) * 0.04F;
                pose(m.rightArm, w, -0.6F + sh, -0.6F, 0.2F);
                pose(m.leftArm, w, -0.6F - sh, 0.6F, -0.2F);
                m.body.yRot = lerp(m.body.yRot, -0.35F, w);
                pose(m.rightLeg, w, 0.3F, 0F, 0.08F);
                pose(m.leftLeg, w, -0.3F, 0F, -0.08F);
            }
            case Poses.EL_THROW -> {        // wind back and hurl overhand
                float w = w(t, dur, 2F, 4F), go = smooth((t - 3F) / 3F);
                pose(m.rightArm, w, lerp(-2.8F, aimX + 0.3F, go), aimY, 0F);
                pose(m.leftArm, w, lerp(-0.4F, 0.3F, go), 0F, -0.3F);
                m.body.yRot = lerp(m.body.yRot, lerp(0.4F, -0.3F, go), w);
                pose(m.rightLeg, w, lerp(0.2F, -0.3F, go), 0F, 0.05F);
                pose(m.leftLeg, w, lerp(-0.3F, 0.35F, go), 0F, -0.05F);
            }
            case Poses.EL_THRUST -> {       // both palms driven forward
                float w = w(t, dur, 2F, 4F), go = smooth((t - 2F) / 2.5F);
                pose(m.rightArm, w, lerp(-0.8F, aimX, go), lerp(-0.6F, aimY - 0.15F, go), 0F);
                pose(m.leftArm, w, lerp(-0.8F, aimX, go), lerp(0.6F, aimY + 0.15F, go), 0F);
                m.body.xRot = lerp(m.body.xRot, 0.15F * go, w);
                pose(m.rightLeg, w, -0.35F * go, 0F, 0.08F);
                pose(m.leftLeg, w, 0.4F * go, 0F, -0.08F);
            }
            case Poses.EL_STOMP -> {        // knee up, stomp, fists down
                float w = w(t, dur, 2F, 4F), lift = smooth(t / 5F), slam = smooth((t - 5F) / 2F);
                pose(m.rightLeg, w, lerp(lerp(0F, -1.5F, lift), 0.1F, slam), 0F, 0.12F);
                pose(m.leftLeg, w, 0.2F, 0F, -0.1F);
                pose(m.rightArm, w, lerp(-0.4F, 0.35F, slam), 0F, lerp(0.8F, 0.4F, slam));
                pose(m.leftArm, w, lerp(-0.4F, 0.35F, slam), 0F, lerp(-0.8F, -0.4F, slam));
                m.body.xRot = lerp(m.body.xRot, 0.3F * slam, w);
            }
            case Poses.EL_RAISE -> {        // palms raised to call it up
                float w = w(t, dur, 3F, 4F), up = smooth(t / 6F);
                pose(m.rightArm, w, lerp(-0.5F, -2.6F, up), 0F, 0.5F);
                pose(m.leftArm, w, lerp(-0.5F, -2.6F, up), 0F, -0.5F);
                m.head.xRot -= 0.35F * up * w;
            }
            case Poses.KA_CAST -> {         // a hand over one eye, the other pointing - "KA!"
                float w = w(t, dur, 3F, 4F), point = smooth((t - 6F) / 3F);
                pose(m.leftArm, w, -2.0F, 0.75F, 0.15F);
                pose(m.rightArm, w, lerp(-0.4F, aimX + 0.05F, point), lerp(0F, aimY, point), 0F);
                m.head.xRot += 0.15F * w;
            }
            case Poses.KA_BURNOUT -> {      // drops to a knee clutching their head
                float w = w(t, dur, 4F, 8F);
                pose(m.rightArm, w, -2.6F, -0.3F, -0.5F);
                pose(m.leftArm, w, -2.6F, 0.3F, 0.5F);
                pose(m.rightLeg, w, -1.4F, 0F, 0.1F);
                pose(m.leftLeg, w, 0.2F, 0F, -0.1F);
                m.body.xRot = lerp(m.body.xRot, 0.5F, w);
                m.head.xRot += 0.6F * w;
            }
            case Poses.HOLD_JOLT -> {       // hands spring open
                float w = w(t, dur, 1F, 6F);
                pose(m.rightArm, w, -0.9F, 0F, 1.0F);
                pose(m.leftArm, w, -0.9F, 0F, -1.0F);
                m.head.xRot -= 0.25F * w;
            }
            case Poses.CLASH_WIN -> {       // fist up
                float w = w(t, dur, 3F, 6F);
                pose(m.rightArm, w, -2.9F, 0F, 0.2F);
                m.head.xRot -= 0.3F * w;
            }
            case Poses.CLASH_LOSE -> {      // thrown back, arms flung
                float w = w(t, dur, 1F, 8F);
                pose(m.rightArm, w, -1.6F, 0F, 1.3F);
                pose(m.leftArm, w, -1.6F, 0F, -1.3F);
                m.body.xRot = lerp(m.body.xRot, -0.4F, w);
                m.head.xRot -= 0.5F * w;
                pose(m.rightLeg, w, -0.6F, 0F, 0.2F);
                pose(m.leftLeg, w, -0.2F, 0F, -0.2F);
            }
            case Poses.MIRROR -> {          // hands framing his face, then opening like a mirror
                float w = w(t, dur, 1.5F, 2F), open = smooth((t - 3F) / 2F);
                pose(m.rightArm, w, -2.2F, lerp(-0.6F, -0.2F, open), lerp(0.2F, 0.9F, open));
                pose(m.leftArm, w, -2.2F, lerp(0.6F, 0.2F, open), lerp(-0.2F, -0.9F, open));
            }
            case Poses.KA_BREAK -> {        // tensed and curled... then everything flung out at once
                float w = w(t, dur, 1F, 6F), burst = smooth((t - 6F) / 2F), shake = t < 6F ? Mth.sin(t * 4F) * 0.07F : 0F;
                pose(m.rightArm, w, lerp(-1.4F + shake, -0.2F, burst), lerp(-0.7F, 0F, burst), lerp(-0.3F, 1.9F, burst));
                pose(m.leftArm, w, lerp(-1.4F - shake, -0.2F, burst), lerp(0.7F, 0F, burst), lerp(0.3F, -1.9F, burst));
                pose(m.rightLeg, w, lerp(-0.4F, 0F, burst), 0F, lerp(0.05F, 0.3F, burst));
                pose(m.leftLeg, w, lerp(0.3F, 0F, burst), 0F, lerp(-0.05F, -0.3F, burst));
                m.body.xRot = lerp(m.body.xRot, lerp(0.45F, -0.15F, burst), w);
                m.head.xRot += lerp(0.4F, -0.5F, burst) * w;
            }
            case Poses.CHOP -> {            // two-handed axe swing from the side
                float w = w(t, dur, 1F, 3F), sw = smooth(t / (dur * 0.6F));
                pose(m.rightArm, w, lerp(-1.6F, -0.9F, sw), lerp(1.0F, -0.4F, sw), 0F);
                pose(m.leftArm, w, lerp(-1.5F, -0.9F, sw), lerp(1.2F, -0.2F, sw), 0F);
                m.body.yRot = lerp(m.body.yRot, lerp(0.6F, -0.3F, sw), w);
            }
            case Poses.MINE, Poses.SKY_MINE -> {   // pickaxe raised high and brought down
                float w = w(t, dur, 1F, 3F), sw = smooth(t / (dur * 0.6F));
                pose(m.rightArm, w, lerp(-2.9F, -0.6F, sw), 0F, 0.1F);
                if (pose == Poses.MINE) pose(m.leftArm, w, lerp(-2.6F, -0.7F, sw), 0F, -0.1F);
                m.body.xRot = lerp(m.body.xRot, 0.3F * sw, w);
            }
            case Poses.PLACE -> {           // crouched, reaching down to set a block
                float w = w(t, dur, 2F, 3F);
                pose(m.rightArm, w, -0.9F, -0.1F, 0F);
                m.body.xRot = lerp(m.body.xRot, 0.5F, w);
                pose(m.rightLeg, w, -0.5F, 0F, 0.05F);
                pose(m.leftLeg, w, 0.3F, 0F, -0.05F);
                m.head.xRot += 0.4F * w;
            }
            case Poses.WIPE -> {            // wipes the sweat off their forehead
                float w = w(t, dur, 4F, 5F), rub = Mth.sin(t * 0.8F) * 0.25F;
                pose(m.rightArm, w, -2.3F, -0.6F + rub, 0.3F);
                pose(m.leftArm, w, 0.1F, 0F, -0.15F);
                m.head.xRot -= 0.25F * w;
            }
            case Poses.PLANT -> {           // kneels, hand pressed to the soil
                float w = w(t, dur, 4F, 5F);
                pose(m.rightLeg, w, -1.4F, 0F, 0.1F);
                pose(m.leftLeg, w, 0.3F, 0F, -0.1F);
                pose(m.rightArm, w, -0.6F, 0F, 0F);
                m.body.xRot = lerp(m.body.xRot, 0.6F, w);
                m.head.xRot += 0.5F * w;
            }
            case Poses.STUNNED -> {         // dazed: head rolling in circles, arms hanging limp, swaying on bent knees
                float w = w(t, dur, 2F, 6F), a = t * 0.45F;
                m.head.xRot = lerp(m.head.xRot, 0.25F + Mth.sin(a) * 0.18F, w);
                m.head.zRot = lerp(m.head.zRot, Mth.cos(a) * 0.25F, w);
                m.body.zRot = lerp(m.body.zRot, Mth.sin(a * 0.7F) * 0.12F, w);
                m.body.xRot = lerp(m.body.xRot, 0.18F, w);
                pose(m.rightArm, w, 0.25F + Mth.sin(a + 1F) * 0.12F, 0F, 0.12F + Mth.cos(a) * 0.05F);
                pose(m.leftArm, w, 0.25F + Mth.sin(a) * 0.12F, 0F, -0.12F - Mth.cos(a) * 0.05F);
                pose(m.rightLeg, w, -0.15F, 0F, 0.08F + Mth.sin(a * 0.7F) * 0.05F);
                pose(m.leftLeg, w, 0.1F, 0F, -0.08F + Mth.sin(a * 0.7F) * 0.05F);
            }
            case Poses.XENO_MIKIKO -> {     // Xeno Blast (from the art): hands cupped back at the hip, then both thrust out in a deep lunge
                float rel = dur > 100 ? dur - (com.xenowarriors.skill.XenoBlast.CUTSCENE - com.xenowarriors.skill.XenoBlast.RELEASE) - 2F : 14F;   // (the 20 s cutscene charges for 10 s; a clash-back starts later but lets go at the same moment)
                float w = w(t, dur, 3F, 5F), go = smooth((t - rel) / 3F), sh = (1F - go) * Mth.sin(t * 3.1F) * (dur > 100 ? 0.09F : 0.05F);
                // charge: hands cupped behind at the hip, body wound back
                float rx = lerp(0.35F + sh, aimX, go), lx = lerp(0.25F - sh, aimX + 0.08F, go);
                pose(m.rightArm, w, rx, lerp(-0.9F, aimY - 0.12F, go), lerp(0.25F, 0.05F, go));
                pose(m.leftArm, w, lx, lerp(-0.4F, aimY + 0.12F, go), lerp(0.1F, -0.05F, go));
                m.body.yRot = lerp(m.body.yRot, lerp(-0.55F, 0.15F, go), w);
                m.body.xRot = lerp(m.body.xRot, lerp(0.05F, 0.28F, go), w);
                pose(m.leftLeg, w, -0.75F, 0F, -0.12F);          // front leg forward, knee bent
                pose(m.rightLeg, w, 0.7F, 0F, 0.15F);            // back leg stretched behind
                m.head.xRot += 0.12F * w;
            }
            case Poses.XENO_RHALIX -> {     // Xeno Blast (from the art): side-on stance, pointing finger out, other hand steadying the wrist
                float w = w(t, dur, 3F, 5F), sh = Mth.sin(t * 2.3F) * 0.03F;
                pose(m.rightArm, w, aimX + sh, aimY - 0.05F, 0F);
                pose(m.leftArm, w, aimX + 0.22F - sh, aimY - 0.55F, 0.1F);
                m.body.yRot = lerp(m.body.yRot, 0.45F, w);
                pose(m.rightLeg, w, -0.45F, 0F, 0.22F);
                pose(m.leftLeg, w, 0.45F, 0F, -0.22F);
                m.head.yRot -= 0.3F * w;
            }
            // ---- story cutscene gestures
            case Poses.TALK -> {            // talking with their hands: one hand moving in small beats
                float w = w(t, dur, 4F, 6F), beat = Mth.sin(t * 0.45F);
                pose(m.rightArm, w, -0.9F + beat * 0.25F, -0.3F + beat * 0.15F, 0.1F);
                pose(m.leftArm, w, -0.4F - beat * 0.1F, 0.2F, -0.1F);
                m.head.yRot += Mth.sin(t * 0.2F) * 0.12F * w;
            }
            case Poses.WAVE -> {            // hand up, waving
                float w = w(t, dur, 3F, 5F);
                pose(m.rightArm, w, -2.8F, 0F, 0.3F + Mth.sin(t * 0.9F) * 0.35F);
            }
            case Poses.NOD -> {             // a couple of nods
                float w = w(t, dur, 2F, 4F);
                m.head.xRot += Math.max(0F, Mth.sin(t * 0.7F)) * 0.45F * w;
            }
            case Poses.SHAKE_HEAD -> {      // no, no
                float w = w(t, dur, 2F, 4F);
                m.head.yRot += Mth.sin(t * 0.8F) * 0.45F * w;
                pose(m.rightArm, w, -0.5F, 0F, 0.4F);
            }
            case Poses.POINT -> {           // pointing straight ahead
                float w = w(t, dur, 3F, 6F);
                pose(m.rightArm, w, -1.55F, -0.1F, 0F);
                m.head.xRot -= 0.05F * w;
            }
            case Poses.SHRUG -> {           // palms up, shoulders up
                float w = w(t, dur, 3F, 5F), up = Math.max(0F, Mth.sin(t * 0.35F));
                pose(m.rightArm, w, -0.7F, -0.4F, 0.6F + up * 0.2F);
                pose(m.leftArm, w, -0.7F, 0.4F, -0.6F - up * 0.2F);
                m.head.zRot += 0.15F * w;
            }
            case Poses.CHEER -> {           // fist pumped in the air, a hop of joy in it
                float w = w(t, dur, 2F, 5F), pump = Mth.sin(t * 0.8F);
                pose(m.rightArm, w, -2.7F - pump * 0.25F, 0F, 0.25F);
                pose(m.leftArm, w, -0.6F, 0F, -0.4F);
                m.head.xRot -= 0.3F * w;
            }
            case Poses.CROSS_ARMS -> {      // arms folded across the chest
                float w = w(t, dur, 4F, 6F);
                pose(m.rightArm, w, -1.0F, -0.85F, 0F);
                pose(m.leftArm, w, -1.05F, 0.85F, 0F);
                m.head.xRot -= 0.1F * w;
            }
            case Poses.FACEPALM -> {        // hand over the face, head down
                float w = w(t, dur, 3F, 6F);
                pose(m.rightArm, w, -2.1F, -0.55F, 0.2F);
                m.head.xRot += 0.35F * w;
            }
            case Poses.BOW -> {             // a bow from the waist
                float w = w(t, dur, 4F, 6F);
                m.body.xRot = lerp(m.body.xRot, 0.55F, w);
                m.head.xRot += 0.4F * w;
                pose(m.rightArm, w, 0.25F, 0F, 0.05F);
                pose(m.leftArm, w, 0.25F, 0F, -0.05F);
            }
            case Poses.LAUGH -> {           // head thrown back, shaking with it, a hand on the belly
                float w = w(t, dur, 2F, 5F), shake = Mth.sin(t * 1.6F) * 0.08F;
                m.head.xRot -= (0.35F + shake) * w;
                m.body.xRot = lerp(m.body.xRot, -0.1F + shake, w);
                pose(m.leftArm, w, -0.8F, 0.6F, 0F);
            }
            case Poses.THINK -> {           // hand on the chin, head tilted
                float w = w(t, dur, 4F, 6F);
                pose(m.rightArm, w, -1.9F, -0.6F, 0.1F);
                pose(m.leftArm, w, -0.8F, 0.7F, 0F);
                m.head.zRot += 0.18F * w;
                m.head.xRot -= 0.1F * w;
            }
            case Poses.ANGRY -> {           // fists clenched and down at the sides, trembling, leaning in
                float w = w(t, dur, 2F, 5F), tr = Mth.sin(t * 3.1F) * 0.05F;
                pose(m.rightArm, w, -0.25F + tr, 0F, 0.35F);
                pose(m.leftArm, w, -0.25F - tr, 0F, -0.35F);
                m.body.xRot = lerp(m.body.xRot, 0.18F, w);
                m.head.xRot -= 0.1F * w;
            }
            case Poses.SAD -> {             // head hung, shoulders slumped
                float w = w(t, dur, 5F, 6F);
                m.head.xRot += 0.55F * w;
                m.body.xRot = lerp(m.body.xRot, 0.15F, w);
                pose(m.rightArm, w, 0.1F, 0F, 0.05F);
                pose(m.leftArm, w, 0.1F, 0F, -0.05F);
            }
            case Poses.GASP -> {            // a startled step back, hands up
                float w = w(t, dur, 1F, 6F);
                pose(m.rightArm, w, -1.7F, 0F, 0.5F);
                pose(m.leftArm, w, -1.7F, 0F, -0.5F);
                m.body.xRot = lerp(m.body.xRot, -0.2F, w);
                m.head.xRot -= 0.3F * w;
            }
            case Poses.DANCE_ARMS, Poses.DANCE_HEAD, Poses.DANCE_CHIKA, Poses.DANCE_PUMP, Poses.DANCE_SHUFFLE, Poses.DANCE_WALK,
                    Poses.RAP_SPIT, Poses.RAP_POINT, Poses.RAP_HYPE, Poses.RAP_LISTEN -> dance(m, pose, t, dur);
            case Poses.SHAPE -> {           // hands held out, shaping crystal into place
                float w = w(t, dur, 2F, 3F), circ = Mth.sin(t * 0.7F) * 0.3F;
                pose(m.rightArm, w, -1.4F + circ, -0.35F, 0F);
                pose(m.leftArm, w, -1.4F - circ, 0.35F, 0F);
                m.head.xRot += 0.2F * w;
            }
            default -> {}
        }
    }
}
