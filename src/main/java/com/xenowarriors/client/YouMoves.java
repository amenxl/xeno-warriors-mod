package com.xenowarriors.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.SkillAnimPacket;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The moves a made character's skills and ultimates are done with (they had none: the effects came off someone just
 * standing there). Each is a set of keyframes for the arms and legs, a turn of the shoulders, the head, and the whole
 * body (up, forward, a spin, a lean); the feet stay on the ground by themselves. Baked for Epic Fight's battle mode as
 * skill_40 and on (tools/xw/ef/bake.py, test "packbakeyou").
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class YouMoves {
    private YouMoves() {}

    // a key: {tick, right arm x y z, left arm x y z, right leg x z, left leg x z, shoulders' turn (- = right one forward), head x,
    //         lift (blocks), forward (blocks), spin, lean (degrees), elbows' extra bend right left, how much the arms follow the aim}
    private static final int RA = 1, LA = 4, RL = 7, LL = 9, TURN = 11, HEAD = 12, LIFT = 13, FWD = 14, SPIN = 15, LEAN = 16, ER = 17, EL = 18, AIM = 19;

    /** A palm thrust out at them from the hip, stepping into it. */
    private static final float[][] BOLT = {
            {0, -0.4F, 0.2F, 0.45F, -1.35F, 0.25F, 0, 0, 0.06F, 0, -0.06F, 0.55F, 0, 0, 0, 0, -3, -0.8F, 0, 0.3F},
            {2.5F, -1.57F, -0.05F, 0, 0.75F, 0, -0.45F, 0.5F, 0.08F, -0.7F, -0.05F, -0.55F, 0, 0, 0.22F, 0, 9, 0.1F, -0.7F, 1},
            {4.5F, -1.8F, -0.05F, 0.05F, 0.7F, 0, -0.45F, 0.5F, 0.08F, -0.65F, -0.05F, -0.4F, -0.1F, 0, 0.14F, 0, 3, -0.1F, -0.7F, 1},
            {11, -1.57F, 0, 0, 0.55F, 0, -0.4F, 0.4F, 0.08F, -0.55F, -0.05F, -0.4F, 0, 0, 0.12F, 0, 5, 0, -0.5F, 1},
            {20, -0.3F, 0, 0.1F, 0.1F, 0, -0.1F, 0.1F, 0.04F, -0.1F, -0.04F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** Wound up, then a whole spin with the arms flung out: the wave goes off all round. */
    private static final float[][] WAVE = {
            {0, -1.2F, -0.8F, 0, -1.2F, 0.8F, 0, -0.5F, 0.1F, 0.35F, -0.1F, 0.5F, 0.3F, 0, 0, 0, 8, -0.5F, -0.5F, 0},
            {3, -0.5F, 0.2F, 1.35F, -0.5F, -0.2F, -1.35F, -0.5F, 0.25F, 0.45F, -0.25F, -0.3F, 0, 0, 0, 120, 4, 0.1F, 0.1F, 0},
            {9, -0.35F, 0.2F, 1.6F, -0.35F, -0.2F, -1.6F, -0.55F, 0.28F, 0.5F, -0.28F, -0.3F, -0.1F, 0, 0, 360, 0, 0.1F, 0.1F, 0},
            {16, -0.2F, 0, 1.3F, -0.2F, 0, -1.3F, -0.4F, 0.22F, 0.4F, -0.22F, 0, -0.1F, 0, 0, 360, 0, 0, 0, 0},
            {24, 0, 0, 0.15F, 0, 0, -0.15F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 360, 0, 0, 0, 0}};
    /** Curled up small round it, then thrown wide open. */
    private static final float[][] NOVA = {
            {0, -1.3F, -0.8F, 0, -1.2F, 0.8F, 0, -0.95F, 0.12F, 0.55F, -0.12F, 0, 0.55F, 0, 0, 0, 16, -0.8F, -0.8F, 0},
            {2.5F, -1.35F, -0.85F, 0, -1.25F, 0.85F, 0, -1.0F, 0.12F, 0.6F, -0.12F, 0, 0.6F, 0, 0, 0, 18, -0.9F, -0.9F, 0},
            {5, -0.6F, 0, 1.95F, -0.6F, 0, -1.95F, 0.05F, 0.3F, 0.05F, -0.3F, 0, -0.55F, 0.22F, 0, 0, -10, 0.1F, 0.1F, 0},
            {13, -0.45F, 0, 1.75F, -0.45F, 0, -1.75F, 0, 0.26F, 0, -0.26F, 0, -0.45F, 0.05F, 0, 0, -7, 0, 0, 0},
            {27, 0, 0, 0.15F, 0, 0, -0.15F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** A hand raised with it gathering in the palm, then down on one knee, the palm driven into the ground (tick 15). */
    private static final float[][] ERUPT = {
            {0, -0.6F, 0, 0.3F, -0.2F, 0, -0.3F, 0, 0.08F, 0, -0.08F, 0, 0, 0, 0, 0, 0, 0, 0, 0},
            {6, -2.95F, 0, -0.2F, -0.45F, 0, -0.65F, -0.1F, 0.12F, 0.15F, -0.12F, 0.25F, -0.45F, 0.04F, 0, 0, -6, 0, -0.4F, 0},
            {12, -3.05F, 0, -0.12F, -0.5F, 0, -0.75F, -0.1F, 0.12F, 0.2F, -0.12F, 0.35F, -0.55F, 0.1F, 0, 0, -9, 0, -0.4F, 0},
            {15, -0.75F, -0.15F, 0, 0.7F, 0, -0.75F, 0.95F, 0.1F, -1.25F, -0.08F, -0.35F, 0.15F, 0, 0.1F, 0, 30, 0.2F, 0, 0},
            {25, -0.75F, -0.15F, 0, 0.6F, 0, -0.65F, 0.95F, 0.1F, -1.25F, -0.08F, -0.35F, -0.2F, 0, 0.1F, 0, 28, 0.2F, 0, 0},
            {34, -0.1F, 0, 0.1F, 0.05F, 0, -0.1F, 0.1F, 0.05F, -0.1F, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** Fists drawn in, knees bent, then up with a shout, arms flexed, as it wraps round them. */
    private static final float[][] MANTLE = {
            {0, -0.9F, -0.4F, 0.1F, -0.9F, 0.4F, -0.1F, -0.6F, 0.15F, 0.35F, -0.15F, 0, 0.45F, 0, 0, 0, 10, -0.9F, -0.9F, 0},
            {4, -0.95F, -0.45F, 0.1F, -0.95F, 0.45F, -0.1F, -0.8F, 0.18F, 0.45F, -0.18F, 0, 0.55F, 0, 0, 0, 14, -1.1F, -1.1F, 0},
            {7, -0.35F, 0.2F, 0.85F, -0.35F, -0.2F, -0.85F, 0, 0.26F, 0, -0.26F, 0, -0.55F, 0.06F, 0, 0, -9, -1.5F, -1.5F, 0},
            {17, -0.35F, 0.2F, 0.75F, -0.35F, -0.2F, -0.75F, 0, 0.24F, 0, -0.24F, 0, -0.4F, 0, 0, 0, -6, -1.4F, -1.4F, 0},
            {26, 0, 0, 0.12F, 0, 0, -0.12F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** An arm up to the sky, calling it, then brought down on them - twice. */
    private static final float[][] STORM = {
            {0, -0.8F, 0, 0.3F, 0.1F, 0, -0.3F, 0, 0.1F, 0, -0.1F, 0, 0, 0, 0, 0, 0, 0, 0, 0},
            {5, -3.05F, 0, -0.1F, 0.35F, 0, -0.55F, 0.15F, 0.2F, -0.15F, -0.2F, 0.3F, -0.6F, 0.03F, 0, 0, -7, 0, -0.4F, 0},
            {13, -3.1F, 0, -0.05F, 0.4F, 0, -0.6F, 0.15F, 0.2F, -0.15F, -0.2F, 0.35F, -0.65F, 0.05F, 0, 0, -8, 0, -0.4F, 0},
            {16, -1.35F, -0.1F, 0, 0.6F, 0, -0.5F, 0.4F, 0.12F, -0.6F, -0.1F, -0.45F, 0.05F, 0, 0.12F, 0, 10, 0.1F, -0.4F, 0.8F},
            {22, -1.35F, -0.1F, 0, 0.6F, 0, -0.5F, 0.4F, 0.12F, -0.6F, -0.1F, -0.45F, 0, 0, 0.12F, 0, 8, 0.1F, -0.4F, 0.8F},
            {28, -2.9F, 0, -0.25F, -2.9F, 0, 0.25F, 0, 0.2F, 0, -0.2F, 0, -0.55F, 0.05F, 0, 0, -8, 0, 0, 0},
            {32, -1.2F, -0.05F, 0.1F, -1.2F, 0.05F, -0.1F, -0.55F, 0.12F, 0.45F, -0.12F, 0, 0.1F, 0, 0.12F, 0, 14, 0.1F, 0.1F, 0.6F},
            {38, -1.1F, -0.05F, 0.1F, -1.1F, 0.05F, -0.1F, -0.5F, 0.12F, 0.4F, -0.12F, 0, 0, 0, 0.1F, 0, 10, 0, 0, 0.6F},
            {46, -0.1F, 0, 0.1F, -0.1F, 0, -0.1F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** Reaching up and hauling the sky down on them with both arms: once, then the great one. */
    private static final float[][] METEOR = {
            {0, -0.6F, 0, 0.5F, -0.6F, 0, -0.5F, 0, 0.1F, 0, -0.1F, 0, 0, 0, 0, 0, 0, 0, 0, 0},
            {6, -2.75F, 0, -0.5F, -2.75F, 0, 0.5F, 0.05F, 0.2F, 0.05F, -0.2F, 0, -0.6F, 0.15F, 0, 0, -12, 0, 0, 0},
            {12, -2.8F, 0, -0.4F, -2.8F, 0, 0.4F, 0.05F, 0.2F, 0.05F, -0.2F, 0, -0.65F, 0.25F, 0, 0, -14, 0, 0, 0},
            {15, -1.05F, 0, 0.12F, -1.05F, 0, -0.12F, -0.7F, 0.14F, 0.5F, -0.14F, 0, 0.1F, 0, 0.1F, 0, 18, 0.1F, 0.1F, 0.4F},
            {22, -1.1F, 0, 0.12F, -1.1F, 0, -0.12F, -0.6F, 0.14F, 0.45F, -0.14F, 0, 0, 0, 0.1F, 0, 14, 0, 0, 0.4F},
            {29, -2.95F, 0, -0.3F, -2.95F, 0, 0.3F, 0.1F, 0.22F, 0.1F, -0.22F, 0, -0.7F, 0.45F, 0, 0, -16, 0, 0, 0},
            {33, -3.05F, 0, -0.22F, -3.05F, 0, 0.22F, 0.15F, 0.22F, 0.15F, -0.22F, 0, -0.75F, 0.5F, 0, 0, -18, 0, 0, 0},
            {36, -0.7F, 0, 0.12F, -0.7F, 0, -0.12F, -1.0F, 0.16F, 0.65F, -0.16F, 0, 0.2F, 0, 0.15F, 0, 32, 0.2F, 0.2F, 0},
            {43, -0.7F, 0, 0.15F, -0.7F, 0, -0.15F, -1.0F, 0.16F, 0.65F, -0.16F, 0, -0.2F, 0, 0.15F, 0, 28, 0.2F, 0.2F, 0},
            {52, 0, 0, 0.12F, 0, 0, -0.12F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** Hands spread wide round them, drawn together, clapped shut, and the fist turned. */
    private static final float[][] PRISON = {
            {0, -1.2F, 0.5F, 0.3F, -1.2F, -0.5F, -0.3F, 0, 0.1F, 0, -0.1F, 0, 0, 0, 0, 0, 0, 0, 0, 0.4F},
            {4, -1.55F, 0.95F, 0.1F, -1.55F, -0.95F, -0.1F, -0.4F, 0.16F, 0.4F, -0.16F, 0, 0, 0, 0, 0, 3, 0.1F, 0.1F, 0.8F},
            {12, -1.55F, 0.55F, 0, -1.55F, -0.55F, 0, -0.45F, 0.16F, 0.45F, -0.16F, 0, 0.05F, 0, 0, 0, 6, 0, 0, 0.8F},
            {15, -1.55F, -0.22F, 0, -1.55F, 0.22F, 0, -0.6F, 0.16F, 0.5F, -0.16F, 0, 0.15F, 0, 0.1F, 0, 10, 0, 0, 0.8F},
            {21, -1.55F, -0.25F, 0, -1.5F, 0.25F, 0, -0.6F, 0.16F, 0.5F, -0.16F, 0, 0.1F, 0, 0.1F, 0, 9, 0, 0, 0.8F},
            {25, -2.0F, -0.2F, 0.1F, 0.4F, 0, -0.4F, -0.4F, 0.14F, 0.35F, -0.14F, -0.35F, -0.1F, 0, 0, 0, 0, -1.2F, -0.4F, 0},
            {31, -2.0F, -0.2F, 0.1F, 0.4F, 0, -0.4F, -0.4F, 0.14F, 0.35F, -0.14F, -0.35F, -0.1F, 0, 0, 0, 0, -1.2F, -0.4F, 0},
            {40, 0, 0, 0.12F, 0, 0, -0.12F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** Cupped at the hip, then both palms driven out and held there against the kick of it. */
    private static final float[][] DRAGON = {
            {0, -0.35F, -0.6F, 0.1F, -0.9F, 0.75F, 0, -0.5F, 0.2F, 0.5F, -0.2F, 0.75F, 0, 0, -0.05F, 0, 4, -1.0F, -0.4F, 0},
            {4, -0.2F, -0.65F, 0.15F, -0.85F, 0.85F, 0, -0.65F, 0.2F, 0.6F, -0.2F, 0.9F, 0, 0, -0.1F, 0, 6, -1.2F, -0.5F, 0},
            {7, -1.55F, -0.16F, 0, -1.55F, 0.16F, 0, 0.55F, 0.14F, -0.8F, -0.1F, 0, 0, 0, 0.2F, 0, 10, 0.1F, 0.1F, 1},
            {9.5F, -1.75F, -0.14F, 0, -1.75F, 0.14F, 0, 0.55F, 0.14F, -0.75F, -0.1F, 0, -0.1F, 0, 0.08F, 0, 0, -0.1F, -0.1F, 1},
            {14, -1.57F, -0.15F, 0, -1.57F, 0.15F, 0, 0.55F, 0.14F, -0.8F, -0.1F, 0, 0, 0, 0.14F, 0, 7, 0, 0, 1},
            {33, -1.6F, -0.15F, 0, -1.6F, 0.15F, 0, 0.55F, 0.14F, -0.75F, -0.1F, 0, 0, 0, 0.1F, 0, 5, 0, 0, 1},
            {44, -0.1F, 0, 0.1F, -0.1F, 0, -0.1F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** Curled in the air, then flung open as it takes them, hanging there, and down again. */
    private static final float[][] AVATAR = {
            {0, -1.2F, -0.8F, 0, -1.1F, 0.8F, 0, -0.9F, 0.1F, 0.5F, -0.1F, 0, 0.5F, 0, 0, 0, 14, -0.8F, -0.8F, 0},
            {5, -1.3F, -0.85F, 0, -1.2F, 0.85F, 0, -0.95F, 0.08F, -0.5F, -0.08F, 0, 0.65F, 0.4F, 0, 0, 16, -1.0F, -1.0F, 0},
            {9, -0.35F, 0, 2.4F, -0.35F, 0, -2.4F, 0.25F, 0.12F, -0.35F, -0.08F, 0, -0.65F, 0.85F, 0, 0, -14, 0.1F, 0.1F, 0},
            {22, -0.3F, 0, 2.15F, -0.3F, 0, -2.15F, 0.3F, 0.12F, -0.4F, -0.08F, 0, -0.5F, 0.75F, 0, 0, -10, 0, 0, 0},
            {29, -0.4F, 0.2F, 0.7F, -0.4F, -0.2F, -0.7F, -0.6F, 0.2F, 0.45F, -0.2F, 0, 0.1F, 0, 0, 0, 10, -0.9F, -0.9F, 0},
            {40, 0, 0, 0.14F, 0, 0, -0.14F, 0, 0.06F, 0, -0.06F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** Rising with it held overhead, shaking under the weight, until it's slammed down (tick 60). */
    private static final float[][] CATACLYSM = {
            {0, -0.4F, 0, 0.7F, -0.4F, 0, -0.7F, 0, 0.12F, 0, -0.12F, 0, 0, 0, 0, 0, 0, 0, 0, 0},
            {10, -2.7F, 0, -0.55F, -2.7F, 0, 0.55F, 0.05F, 0.12F, -0.1F, -0.1F, 0, -0.5F, 0.3F, 0, 0, -6, 0, 0, 0},
            {35, -2.9F, 0, -0.35F, -2.9F, 0, 0.35F, 0.25F, 0.1F, -0.4F, -0.08F, 0, -0.6F, 0.9F, 0, 0, -9, 0, 0, 0},
            {55, -3.0F, 0, -0.3F, -3.0F, 0, 0.3F, 0.4F, 0.1F, -0.6F, -0.08F, 0, -0.65F, 1.15F, 0, 0, -16, 0, 0, 0},
            {60, -0.6F, 0, 0.15F, -0.6F, 0, -0.15F, -1.15F, 0.16F, 0.85F, -0.16F, 0, 0.25F, 0, 0.1F, 0, 36, 0.2F, 0.2F, 0},
            {74, -0.6F, 0, 0.18F, -0.6F, 0, -0.18F, -1.15F, 0.16F, 0.85F, -0.16F, 0, -0.25F, 0, 0.1F, 0, 32, 0.2F, 0.2F, 0},
            {86, 0, 0, 0.12F, 0, 0, -0.12F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** Torn one way, torn back the other, then ripped open with both hands. */
    private static final float[][] REND = {
            {0, -2.75F, 0.35F, -0.35F, 0.3F, 0, -0.4F, 0.2F, 0.1F, -0.2F, -0.1F, 0.7F, -0.15F, 0, 0, 0, -6, 0, -0.4F, 0},
            {3.5F, -0.55F, -0.85F, 0, 0.6F, 0, -0.5F, 0.5F, 0.12F, -0.8F, -0.08F, -0.7F, 0.1F, 0, 0.2F, 0, 16, 0.1F, -0.4F, 0},
            {7, -0.4F, -0.7F, 0, -2.75F, -0.35F, 0.35F, 0.3F, 0.12F, -0.4F, -0.1F, -0.7F, -0.1F, 0, 0.1F, 0, 2, 0, 0, 0},
            {10.5F, 0.6F, 0, 0.5F, -0.55F, 0.85F, 0, -0.8F, 0.1F, 0.5F, -0.12F, 0.7F, 0.1F, 0, 0.3F, 0, 16, -0.4F, 0.1F, 0},
            {15, -2.2F, -0.65F, -0, -2.2F, 0.65F, -0, -0.5F, 0.14F, 0.4F, -0.14F, 0, -0.1F, 0.1F, 0.1F, 0, -4, -0.6F, -0.6F, 0},
            {19, -0.7F, 0.2F, 1.55F, -0.7F, -0.2F, -1.55F, -0.7F, 0.2F, 0.6F, -0.2F, 0, -0.45F, 0, 0.2F, 0, 8, 0.1F, 0.1F, 0},
            {29, -0.55F, 0.1F, 1.4F, -0.55F, -0.1F, -1.4F, -0.6F, 0.2F, 0.5F, -0.2F, 0, -0.35F, 0, 0.2F, 0, 4, 0, 0, 0},
            {40, 0, 0, 0.14F, 0, 0, -0.14F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** A right and a left, the whole body behind each. */
    private static final float[][] STRIKE = {
            {0, -0.8F, 0.1F, 0.5F, -1.3F, 0.5F, 0, 0.1F, 0.08F, -0.2F, -0.08F, 0.6F, 0.1F, 0, 0, 0, 4, -1.0F, -0.8F, 0.4F},
            {2, -1.57F, -0.08F, 0, -1.0F, 0.5F, -0.1F, 0.55F, 0.08F, -0.7F, -0.05F, -0.65F, 0.05F, 0, 0.25F, 0, 11, 0.15F, -1.2F, 1},
            {4, -1.2F, -0.3F, 0.1F, -0.9F, 0.2F, -0.4F, 0.3F, 0.08F, -0.4F, -0.06F, -0.5F, 0.05F, 0, 0.2F, 0, 7, -0.8F, -1.0F, 0.5F},
            {6, -1.0F, -0.5F, 0.1F, -1.57F, 0.08F, 0, -0.7F, 0.05F, 0.55F, -0.08F, 0.65F, 0.05F, 0, 0.35F, 0, 11, -1.2F, 0.15F, 1},
            {9, -1.0F, -0.4F, 0.1F, -1.5F, 0.08F, 0, -0.6F, 0.05F, 0.5F, -0.08F, 0.5F, 0, 0, 0.3F, 0, 7, -1.0F, 0, 1},
            {15, -0.2F, 0, 0.1F, -0.2F, 0, -0.1F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** Palms together at the chest, head bowed, off the ground a little; then opened. */
    private static final float[][] FOCUS = {
            {0, -0.6F, -0.2F, 0.1F, -0.6F, 0.2F, -0.1F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0},
            {6, -1.0F, -0.62F, 0, -1.0F, 0.62F, 0, 0.12F, 0.04F, -0.35F, -0.04F, 0, 0.45F, 0.2F, 0, 0, 0, -0.7F, -0.7F, 0},
            {20, -1.0F, -0.62F, 0, -1.0F, 0.62F, 0, 0.15F, 0.04F, -0.4F, -0.04F, 0, 0.5F, 0.28F, 0, 0, 0, -0.7F, -0.7F, 0},
            {24, -0.7F, 0.1F, 0.95F, -0.7F, -0.1F, -0.95F, 0.05F, 0.1F, -0.1F, -0.1F, 0, -0.35F, 0.15F, 0, 0, -6, 0, 0, 0},
            {32, 0, 0, 0.12F, 0, 0, -0.12F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** A hand sign, held; then both arms swept open as the domain spreads out from them. */
    private static final float[][] DOMAIN = {
            {0, -0.9F, -0.3F, 0.1F, -0.9F, 0.3F, -0.1F, 0, 0.08F, 0, -0.08F, 0, 0, 0, 0, 0, 0, -0.4F, -0.4F, 0},
            {3, -1.45F, -0.6F, 0, -1.25F, 0.62F, 0, -0.35F, 0.14F, 0.3F, -0.14F, 0, 0.2F, 0, 0, 0, 3, -0.7F, -0.6F, 0},
            {16.5F, -1.5F, -0.62F, 0, -1.3F, 0.64F, 0, -0.35F, 0.14F, 0.3F, -0.14F, 0, 0.25F, 0, 0, 0, 4, -0.7F, -0.6F, 0},
            {20, -0.9F, 0.4F, 1.5F, -0.9F, -0.4F, -1.5F, -0.4F, 0.24F, 0.4F, -0.24F, 0, -0.35F, 0.05F, 0, 0, -7, 0.1F, 0.1F, 0},
            {30, -0.7F, 0.3F, 1.35F, -0.7F, -0.3F, -1.35F, -0.35F, 0.22F, 0.35F, -0.22F, 0, -0.25F, 0, 0, 0, -4, 0, 0, 0},
            {40, 0, 0, 0.12F, 0, 0, -0.12F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};
    /** An arm thrown up, then swept down to point at them: struck from above. */
    private static final float[][] CALL = {
            {0, -2.4F, 0, -0.3F, 0.2F, 0, -0.4F, 0.1F, 0.1F, -0.1F, -0.1F, 0.4F, -0.4F, 0, 0, 0, -6, 0, -0.3F, 0},
            {2.5F, -3.05F, 0, -0.1F, 0.4F, 0, -0.5F, 0.15F, 0.12F, -0.15F, -0.12F, 0.45F, -0.5F, 0.05F, 0, 0, -8, 0, -0.4F, 0},
            {6, -1.35F, -0.1F, 0, 0.6F, 0, -0.45F, 0.45F, 0.1F, -0.65F, -0.06F, -0.5F, 0.05F, 0, 0.15F, 0, 10, 0.1F, -0.5F, 0.8F},
            {15, -1.4F, -0.1F, 0, 0.5F, 0, -0.4F, 0.4F, 0.1F, -0.55F, -0.06F, -0.45F, 0, 0, 0.1F, 0, 6, 0, -0.4F, 0.8F},
            {24, -0.1F, 0, 0.1F, 0, 0, -0.1F, 0, 0.05F, 0, -0.05F, 0, 0, 0, 0, 0, 0, 0, 0, 0}};

    private static float[][] keys(int anim) {
        return switch (anim) {
            case SkillAnimPacket.YOU_BOLT, SkillAnimPacket.YOU_BOLT2 -> BOLT; case SkillAnimPacket.YOU_WAVE -> WAVE; case SkillAnimPacket.YOU_NOVA -> NOVA;
            case SkillAnimPacket.YOU_ERUPT -> ERUPT; case SkillAnimPacket.YOU_MANTLE -> MANTLE; case SkillAnimPacket.YOU_STORM -> STORM;
            case SkillAnimPacket.YOU_METEOR -> METEOR; case SkillAnimPacket.YOU_PRISON -> PRISON; case SkillAnimPacket.YOU_DRAGON -> DRAGON;
            case SkillAnimPacket.YOU_AVATAR -> AVATAR; case SkillAnimPacket.YOU_CATACLYSM -> CATACLYSM; case SkillAnimPacket.YOU_REND -> REND;
            case SkillAnimPacket.YOU_STRIKE -> STRIKE; case SkillAnimPacket.YOU_FOCUS -> FOCUS; case SkillAnimPacket.YOU_DOMAIN -> DOMAIN; case SkillAnimPacket.YOU_CALL -> CALL;
            default -> null;
        };
    }

    /** Whether this is one of these moves, and how long it goes on (ticks). */
    public static boolean is(int anim) { return anim >= SkillAnimPacket.YOU_FIRST && anim <= SkillAnimPacket.YOU_LAST; }
    /** In the middle of one. */
    public static boolean now(LivingEntity e) { ClientSkillState.SkillAnim a = ClientSkillState.currentAnim(e); return a != null && is(a.anim()); }
    public static int duration(int anim) { float[][] k = keys(anim); return k == null ? 1 : Math.round(k[k.length - 1][0]); }

    private static float smooth(float x) { x = Mth.clamp(x, 0F, 1F); return x * x * (3F - 2F * x); }

    /** The pose this far in. */
    private static float[] at(float[][] keys, float t) {
        int i = 0;
        while (i < keys.length - 2 && t >= keys[i + 1][0]) i++;
        float[] a = keys[i], b = keys[i + 1], k = new float[a.length];
        float f = smooth((t - a[0]) / (b[0] - a[0]));
        for (int j = 1; j < a.length; j++) k[j] = Mth.lerp(f, a[j], b[j]);
        return k;
    }

    /** How much of it shows: eased in over the first tick or two, out over the last few. */
    private static float weight(float[][] keys, float t) {
        float end = keys[keys.length - 1][0];
        return t < 0F || t > end ? 0F : Math.min(smooth((t + 0.6F) / 2F), 1F - smooth((t - (end - 5F)) / 5F));
    }

    static void apply(HumanoidModel<?> m, LivingEntity e, int anim, float t) {
        float[][] keys = keys(anim);
        if (keys == null) return;
        float w = weight(keys, t);
        if (w <= 0F) return;
        float[] k = at(keys, t);
        boolean flip = anim == SkillAnimPacket.YOU_BOLT2;                          // (the second one off the other hand)
        float aimX = m.head.xRot * k[AIM], aimY = m.head.yRot * k[AIM], s = flip ? -1F : 1F;
        float shake = anim == SkillAnimPacket.YOU_CATACLYSM && t > 10 && t < 57 ? Mth.sin(t * 2.7F) * 0.045F * smooth((t - 10F) / 30F)
                : anim == SkillAnimPacket.YOU_DRAGON && t > 9 && t < 33 ? Mth.sin(t * 3.1F) * 0.03F : anim == SkillAnimPacket.YOU_PRISON && t > 13 && t < 23 ? Mth.sin(t * 3.3F) * 0.03F : 0F;
        ModelPart ra = flip ? m.leftArm : m.rightArm, la = flip ? m.rightArm : m.leftArm, rl = flip ? m.leftLeg : m.rightLeg, ll = flip ? m.rightLeg : m.leftLeg;
        set(ra, w, k[RA] + aimX + shake, (k[RA + 1]) * s + aimY, k[RA + 2] * s);
        set(la, w, k[LA] + (k[LA] < -1.2F ? aimX : 0F) - shake, k[LA + 1] * s + (k[LA] < -1.2F ? aimY : 0F), k[LA + 2] * s);
        set(rl, w, k[RL], 0F, k[RL + 1] * s);
        set(ll, w, k[LL], 0F, k[LL + 1] * s);
        float turn = Mth.lerp(w, m.body.yRot, k[TURN] * s);                        // the shoulders go round with the turn
        m.body.yRot = turn;
        m.body.xRot = Mth.lerp(w, m.body.xRot, 0F);
        m.rightArm.z = Mth.sin(turn) * 5F; m.rightArm.x = -Mth.cos(turn) * 5F;
        m.leftArm.z = -Mth.sin(turn) * 5F; m.leftArm.x = Mth.cos(turn) * 5F;
        m.head.xRot += (k[HEAD] - (float) Math.toRadians(k[LEAN]) * 0.7F) * w;      // (still looking at them, however the body leans)
        LimbBend.extraElbows(e, (flip ? k[EL] : k[ER]) * w, (flip ? k[ER] : k[EL]) * w);
    }

    private static void set(ModelPart p, float w, float x, float y, float z) {
        p.xRot = Mth.lerp(w, p.xRot, x); p.yRot = Mth.lerp(w, p.yRot, y); p.zRot = Mth.lerp(w, p.zRot, z);
    }

    /** {lift, forward, spin, lean} now, or null. */
    private static float[] body(Player p, float partial) {
        ClientSkillState.SkillAnim a = ClientSkillState.currentAnim(p);
        if (a == null || !is(a.anim()) || p.isPassenger() || p.isVisuallySwimming()) return null;
        float t = p.tickCount + partial - a.startTick();
        float[][] keys = keys(a.anim());
        float w = keys == null ? 0F : weight(keys, t);
        if (w <= 0F) return null;
        float[] k = at(keys, t);
        float down = 0F;
        if (!a.airborne() || p.onGround()) {                                       // knees bent: down, until the lower foot is on the ground
            float reach = Math.max(reach(k[RL], k[LL]), reach(k[LL], k[RL]));
            down = Math.min(0F, (reach - 12F) / 16F * 0.94F) * (1F - Mth.clamp(k[LIFT] / 0.3F, 0F, 1F));
        }
        return new float[]{(k[LIFT] + down) * w, k[FWD] * w, k[SPIN], k[LEAN] * w};
    }

    private static float reach(float leg, float other) { return 6F * Mth.cos(leg) + 6F * Mth.cos(leg + LimbBend.knee(leg, other, false)); }

    private static final java.util.Set<Integer> MOVED = ClientReset.trackAll(new java.util.HashSet<>());

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        if (!(event.getEntity() instanceof net.minecraft.client.player.AbstractClientPlayer p)) return;
        if (FirstPersonHead.noWholeBody(p) || ClientCharacterData.standStill) return;
        float[] b = body(p, event.getPartialTick());
        if (b == null) return;
        PoseStack pose = event.getPoseStack();
        PoseGuard.push(pose);
        MOVED.add(p.getId());
        float yaw = Mth.rotLerp(event.getPartialTick(), p.yBodyRotO, p.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));                               // (in their own facing: +z forward, turning about the hips)
        pose.translate(0, b[0], b[1]);
        pose.translate(0, 0.75, 0);
        pose.mulPose(Axis.YP.rotationDegrees(b[2]));
        pose.mulPose(Axis.XP.rotationDegrees(b[3]));
        pose.translate(0, -0.75, 0);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
    }

    @SubscribeEvent
    public static void onRenderPost(RenderPlayerEvent.Post event) {
        if (MOVED.remove(event.getEntity().getId())) PoseGuard.pop(event.getPoseStack());
    }
}
