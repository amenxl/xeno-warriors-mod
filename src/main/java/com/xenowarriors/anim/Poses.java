package com.xenowarriors.anim;

import com.xenowarriors.network.EntityPosePacket;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Body poses for anyone (players and NPCs): short "action" poses (throw, chop, KA cast...) and lasting "state" poses
 * (clashing, bound, heavy, sliding). Sent to everyone who can see them; drawn by client/EntityPoses. NPCs that Epic
 * Fight animates get the closest Epic Fight animation instead (compat/epicfight/EfPoses).
 */
public final class Poses {
    // lasting states
    public static final int CLEAR = 0, CLASH = 1, BOUND = 2, HEAVY = 3, SLIDING = 4,
            /** Knocked down flat on their back, dazed (Rhalix's Gravity Whirl): drawn by client/KnockdownClient. */
            KNOCKDOWN = 5,
            /** Sitting (a story scene: on the chair next to them, or on the floor) - drawn lowered, legs out in front. */
            SIT = 6;
    // actions
    public static final int EL_THROW = 10, EL_THRUST = 11, EL_STOMP = 12, EL_RAISE = 13, EL_CHARGE = 14, KA_CAST = 15, KA_BURNOUT = 16,
            HOLD_JOLT = 17, CLASH_WIN = 18, CLASH_LOSE = 19, MIRROR = 20, KA_BREAK = 21, CHOP = 22, MINE = 23, PLACE = 24, WIPE = 25,
            PLANT = 26, SHAPE = 27, SKY_MINE = 28, XENO_MIKIKO = 29, XENO_RHALIX = 30, STUNNED = 31,
            // story cutscene gestures (client/story/StoryCinematic picks one for whoever's talking)
            TALK = 32, WAVE = 33, NOD = 34, SHAKE_HEAD = 35, POINT = 36, SHRUG = 37, CHEER = 38, CROSS_ARMS = 39,
            FACEPALM = 40, BOW = 41, LAUGH = 42, THINK = 43, ANGRY = 44, SAD = 45, GASP = 46,
            // dances (Kamatsu Norio Style of Life - from the user's clips): looping, played for as long as the dance lasts
            /** arms up in a V, hands on hips with a hip twist, fists pumped up, arms flung out */
            DANCE_ARMS = 47,
            /** one hand behind the head, the other arm swinging across, a side-to-side sway */
            DANCE_HEAD = 48,
            /** arms crossed side to side in front, a point, hands up, paws at the chest */
            DANCE_CHIKA = 49,
            /** arms pumping, knees kicking up */
            DANCE_PUMP = 50,
            /** knees bent, arms out in front, hopping side to side */
            DANCE_SHUFFLE = 51,
            /** dancing on the way over to them: a skipping walk, arms swinging */
            DANCE_WALK = 52,
            // rap battles: your bars (mic up to your mouth, the other hand chopping the beat; pointing them out; both arms
            // swinging down, bouncing) and theirs (arms crossed, nodding along, unimpressed)
            RAP_SPIT = 53, RAP_POINT = 54, RAP_HYPE = 55, RAP_LISTEN = 56;

    /** Rapping your bars (RAP_LISTEN aside). */
    public static final int[] RAPS = {RAP_SPIT, RAP_POINT, RAP_HYPE};

    /** The dances (DANCE_WALK aside). */
    public static final int[] DANCES = {DANCE_ARMS, DANCE_HEAD, DANCE_CHIKA, DANCE_PUMP, DANCE_SHUFFLE};

    private Poses() {}

    public static boolean isState(int pose) { return pose < 10; }

    public static void play(LivingEntity e, int pose, int ticks) {
        if (e.level().isClientSide) return;
        ModNetwork.sendToTrackingEntityAndSelf(new EntityPosePacket(e.getId(), pose, ticks), e);
        if (!(e instanceof Player) && net.minecraftforge.fml.ModList.get().isLoaded("epicfight"))
            com.xenowarriors.compat.epicfight.EfPoses.play(e, pose);
    }

    public static void clearState(LivingEntity e) { play(e, CLEAR, 0); }
}
