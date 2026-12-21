package com.xenowarriors.client;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Idles for the characters that had none: stand still a few seconds and each one does its own thing (Ultima runs a
 * systems check, Stevie does the disco point, Logan rests on his sword, Demon Barry flexes...), looping until you move.
 * Each is a few key poses blended smoothly, with a little effect here and there. One body animation at a time
 * ({@link Idles}); anything you do stops it. A made character can borrow one at bond 100 (YouIdles, once approved).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShowIdles {
    private ShowIdles() {}

    private static final int AFTER = 100;
    private static final Map<Integer, int[]> STILL = ClientReset.track(new HashMap<>());

    /** A key pose: right arm x y z, left arm x y z, body x, head x y z, right leg x z, left leg x z. */
    private static float[] P(float... v) { return v; }
    private static final float[] REST = P(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);

    /** An idle: its key poses at their times (ticks from the start; the last is the loop's length, back to the first). */
    private record Idle(String what, int[] at, float[][] poses, ParticleOptions fx, int fxFrom, int fxTo, int fxHand) {
        int length() { return at[at.length - 1]; }
    }

    private static final Map<CharacterType, Idle> IDLES = new EnumMap<>(CharacterType.class);

    private static void add(CharacterType t, String what, int[] at, float[][] poses) { add(t, what, at, poses, null, 0, 0, 0); }
    private static void add(CharacterType t, String what, int[] at, float[][] poses, ParticleOptions fx, int from, int to, int hand) {
        IDLES.put(t, new Idle(what, at, poses, fx, from, to, hand));
    }

    static {
        // Ultima: a systems check - head tilts, then each arm out and its joint turned, both together, back to rest
        add(CharacterType.ULTIMA, "Runs a systems check: head tilts, arms out, joints turned",
                new int[]{0, 20, 40, 60, 80, 100, 120, 140, 160, 190},
                new float[][]{REST, P(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.35F, 0, 0, 0, 0), P(0, 0, 0, 0, 0, 0, 0, 0, 0, -0.35F, 0, 0, 0, 0),
                        P(-1.57F, 0, 0, 0, 0, 0, 0, 0, -0.3F, 0, 0, 0, 0, 0), P(-1.57F, 0.9F, 0, 0, 0, 0, 0, 0, -0.3F, 0, 0, 0, 0, 0),
                        P(0, 0, 0, -1.57F, 0, 0, 0, 0, 0.3F, 0, 0, 0, 0, 0), P(0, 0, 0, -1.57F, -0.9F, 0, 0, 0, 0.3F, 0, 0, 0, 0, 0),
                        P(-1.57F, 0, 0, -1.57F, 0, 0, 0, 0.1F, 0, 0, 0, 0, 0, 0), P(-1.57F, 0, 0, -1.57F, 0, 0, 0, 0.1F, 0, 0, 0, 0, 0, 0), REST},
                ParticleTypes.ELECTRIC_SPARK, 60, 160, 2);
        // Kyrie: hands behind her back, rocking on her heels, head swaying
        add(CharacterType.KYRIE, "Hands behind her back, rocking on her heels and humming",
                new int[]{0, 20, 60, 100},
                new float[][]{REST, P(0.45F, 0, -0.25F, 0.45F, 0, 0.25F, 0.06F, -0.05F, 0, 0.12F, 0, 0, 0, 0),
                        P(0.45F, 0, -0.25F, 0.45F, 0, 0.25F, -0.06F, -0.15F, 0, -0.12F, 0, 0, 0, 0), REST},
                ParticleTypes.NOTE, 30, 90, -1);
        // Lexy: looks at her nails, buffs them on her top, holds them up to admire
        add(CharacterType.LEXY, "Checks her nails, buffs them on her top, admires them",
                new int[]{0, 20, 50, 60, 70, 80, 90, 115, 150, 170},
                new float[][]{REST, P(-1.3F, -0.45F, 0, 0, 0, 0, 0.05F, 0.45F, -0.2F, 0.1F, 0, 0, 0, 0), P(-1.3F, -0.45F, 0, 0, 0, 0, 0.05F, 0.45F, -0.2F, 0.1F, 0, 0, 0, 0),
                        P(-0.75F, -0.85F, 0, 0, 0, 0, 0.02F, 0.2F, 0, 0, 0, 0, 0, 0), P(-0.95F, -0.85F, 0, 0, 0, 0, 0.02F, 0.2F, 0, 0, 0, 0, 0, 0),
                        P(-0.75F, -0.85F, 0, 0, 0, 0, 0.02F, 0.2F, 0, 0, 0, 0, 0, 0), P(-0.95F, -0.85F, 0, 0, 0, 0, 0.02F, 0.2F, 0, 0, 0, 0, 0, 0),
                        P(-1.75F, -0.3F, 0.1F, 0, 0, 0, -0.03F, -0.1F, -0.25F, 0.15F, 0, 0, 0, 0), P(-1.75F, -0.3F, 0.1F, 0, 0, 0, -0.03F, -0.1F, -0.25F, 0.15F, 0, 0, 0, 0), REST},
                ParticleTypes.WAX_ON, 115, 150, 0);
        // Max: a smoke - hand to his mouth, a long drag, the hand down, smoke out; the other hand in his pocket
        add(CharacterType.MAX, "Has a smoke: a drag, the hand down, a slow breath of smoke",
                new int[]{0, 20, 50, 70, 110, 130, 160, 180, 220},
                new float[][]{REST, P(-1.95F, -0.55F, -0.25F, 0.15F, 0, 0.12F, 0, -0.05F, 0, 0, 0, 0.05F, 0, -0.05F), P(-1.95F, -0.55F, -0.25F, 0.15F, 0, 0.12F, -0.03F, -0.15F, 0, 0, 0, 0.05F, 0, -0.05F),
                        P(-0.65F, -0.25F, 0.05F, 0.15F, 0, 0.12F, 0, -0.2F, 0.15F, 0, 0, 0.05F, 0, -0.05F), P(-0.65F, -0.25F, 0.05F, 0.15F, 0, 0.12F, 0, 0, 0.3F, 0, 0, 0.05F, 0, -0.05F),
                        P(-1.95F, -0.55F, -0.25F, 0.15F, 0, 0.12F, -0.03F, -0.15F, 0, 0, 0, 0.05F, 0, -0.05F), P(-1.95F, -0.55F, -0.25F, 0.15F, 0, 0.12F, -0.03F, -0.15F, 0, 0, 0, 0.05F, 0, -0.05F),
                        P(-0.65F, -0.25F, 0.05F, 0.15F, 0, 0.12F, 0, -0.2F, -0.2F, 0, 0, 0.05F, 0, -0.05F), REST},
                ParticleTypes.SMOKE, 70, 220, 3);
        // Sam: bored - hands at his sides, scuffing a foot at the ground, whistling
        add(CharacterType.SAM, "Gets bored: scuffs a foot at the ground and whistles",
                new int[]{0, 20, 30, 40, 50, 60, 80, 110, 140},
                new float[][]{REST, P(0.1F, 0, 0.05F, 0.1F, 0, -0.05F, 0.05F, 0.4F, 0, 0, -0.35F, 0.05F, 0, 0), P(0.1F, 0, 0.05F, 0.1F, 0, -0.05F, 0.05F, 0.4F, 0, 0, 0.15F, 0.05F, 0, 0),
                        P(0.1F, 0, 0.05F, 0.1F, 0, -0.05F, 0.05F, 0.4F, 0, 0, -0.35F, 0.05F, 0, 0), P(0.1F, 0, 0.05F, 0.1F, 0, -0.05F, 0.05F, 0.4F, 0, 0, 0.15F, 0.05F, 0, 0),
                        P(0.1F, 0, 0.05F, 0.1F, 0, -0.05F, 0.05F, 0.4F, 0, 0, 0, 0, 0, 0), P(0.05F, 0, 0.05F, 0.05F, 0, -0.05F, -0.03F, -0.3F, 0.35F, 0.1F, 0, 0, 0, 0),
                        P(0.05F, 0, 0.05F, 0.05F, 0, -0.05F, -0.03F, -0.3F, -0.35F, -0.1F, 0, 0, 0, 0), REST},
                ParticleTypes.NOTE, 80, 140, 3);
        // Technica: swipes through a hologram screen in front of her, glowing bits where her hand goes
        add(CharacterType.TECHNICA, "Swipes through a hologram screen in front of her",
                new int[]{0, 20, 35, 50, 65, 80, 95, 110, 130, 150},
                new float[][]{REST, P(-1.35F, -0.6F, 0, -0.4F, 0.2F, 0, 0.02F, 0.1F, -0.25F, 0, 0, 0, 0, 0), P(-1.35F, 0.5F, 0, -0.4F, 0.2F, 0, 0.02F, 0.1F, 0.2F, 0, 0, 0, 0, 0),
                        P(-1.35F, -0.6F, 0, -0.4F, 0.2F, 0, 0.02F, 0.1F, -0.25F, 0, 0, 0, 0, 0), P(-1.6F, 0, 0, -0.4F, 0.2F, 0, 0.02F, -0.05F, 0, 0, 0, 0, 0, 0),
                        P(-1.1F, 0, 0, -0.4F, 0.2F, 0, 0.02F, 0.2F, 0, 0, 0, 0, 0, 0), P(-1.35F, -0.6F, 0, -1.35F, 0.6F, 0, 0.02F, 0.1F, 0, 0, 0, 0, 0, 0),
                        P(-1.35F, 0.3F, 0, -1.35F, -0.3F, 0, 0.02F, 0.1F, 0, 0, 0, 0, 0, 0), REST, REST},
                ParticleTypes.GLOW, 20, 110, 2);
        // Stevie: the disco point - up and out, down and across - with a bob
        add(CharacterType.STEVIE, "Does the disco point",
                new int[]{0, 10, 20, 30, 40},
                new float[][]{P(-2.6F, 0, 0.55F, 0.1F, 0, -0.35F, 0, -0.15F, 0, -0.1F, -0.1F, 0, 0.05F, 0), P(-0.6F, 0, -0.55F, 0.1F, 0, -0.35F, 0.05F, 0.2F, 0, 0.1F, 0, 0, -0.15F, 0),
                        P(-2.6F, 0, 0.55F, 0.1F, 0, -0.35F, 0, -0.15F, 0, -0.1F, -0.1F, 0, 0.05F, 0), P(-0.6F, 0, -0.55F, 0.1F, 0, -0.35F, 0.05F, 0.2F, 0, 0.1F, 0, 0, -0.15F, 0),
                        P(-2.6F, 0, 0.55F, 0.1F, 0, -0.35F, 0, -0.15F, 0, -0.1F, -0.1F, 0, 0.05F, 0)},
                ParticleTypes.NOTE, 0, 40, -1);
        // Ai-oni: arms folded, head tilting, dark wisps about her
        add(CharacterType.AIONI, "Folds her arms, dark wisps curling round her",
                new int[]{0, 20, 70, 120},
                new float[][]{REST, P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, 0, 0, 0, 0.18F, 0, 0, 0, 0), P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, 0, -0.1F, 0.2F, -0.1F, 0, 0, 0, 0), REST},
                ParticleTypes.SMOKE, 20, 110, -1);
        // Zane: leans on his staff, pushes his glasses up, a little sparkle of magic off his free hand
        add(CharacterType.ZANE, "Leans on his staff, pushes his glasses up, a little magic sparkles off his hand",
                new int[]{0, 20, 50, 62, 74, 100, 130, 160},
                new float[][]{REST, P(-0.45F, -0.25F, -0.1F, 0, 0, 0, 0.06F, 0.1F, 0.2F, 0.05F, 0, 0.04F, 0, -0.04F), P(-0.45F, -0.25F, -0.1F, 0, 0, 0, 0.06F, 0.1F, 0.2F, 0.05F, 0, 0.04F, 0, -0.04F),
                        P(-0.45F, -0.25F, -0.1F, -2.45F, 0.55F, 0.1F, 0.04F, 0.15F, 0, 0, 0, 0.04F, 0, -0.04F), P(-0.45F, -0.25F, -0.1F, -2.45F, 0.55F, 0.1F, 0.04F, 0.15F, 0, 0, 0, 0.04F, 0, -0.04F),
                        P(-0.45F, -0.25F, -0.1F, -1.1F, 0.2F, 0, 0.04F, 0.3F, -0.25F, 0, 0, 0.04F, 0, -0.04F), P(-0.45F, -0.25F, -0.1F, -1.1F, 0.2F, 0, 0.04F, 0.3F, -0.25F, 0, 0, 0.04F, 0, -0.04F), REST},
                ParticleTypes.WITCH, 100, 130, 1);
        // Logan: sword drills - on guard, two cuts and a thrust, back on guard
        add(CharacterType.LOGAN, "Runs sword drills: on guard, two cuts and a thrust",
                new int[]{0, 20, 40, 50, 65, 75, 95, 108, 130, 160},
                new float[][]{REST, P(-1.2F, -0.4F, 0, -0.9F, 0.5F, 0, 0.05F, 0, -0.2F, 0, 0.3F, 0.05F, -0.3F, -0.05F), P(-1.2F, -0.4F, 0, -0.9F, 0.5F, 0, 0.05F, 0, -0.2F, 0, 0.3F, 0.05F, -0.3F, -0.05F),
                        P(-2.7F, 0.3F, 0, -0.9F, 0.5F, 0, -0.05F, -0.1F, -0.2F, 0, 0.3F, 0.05F, -0.3F, -0.05F), P(-0.5F, -0.6F, 0, -0.9F, 0.5F, 0, 0.15F, 0.1F, 0.1F, 0, 0.3F, 0.05F, -0.3F, -0.05F),
                        P(-2.0F, -0.9F, 0, -0.9F, 0.5F, 0, 0.05F, 0, -0.3F, 0, 0.3F, 0.05F, -0.3F, -0.05F), P(-0.8F, 0.5F, 0, -0.9F, 0.5F, 0, 0.12F, 0.05F, 0.2F, 0, 0.3F, 0.05F, -0.3F, -0.05F),
                        P(-1.55F, 0, 0, -0.3F, 0.2F, 0, 0.18F, 0.05F, 0, 0, 0.45F, 0.05F, -0.45F, -0.05F), P(-1.2F, -0.4F, 0, -0.9F, 0.5F, 0, 0.05F, 0, -0.2F, 0, 0.3F, 0.05F, -0.3F, -0.05F), REST},
                ParticleTypes.SWEEP_ATTACK, 50, 52, 0);
        // Kill: cracks his neck, then shadow-boxes
        add(CharacterType.KILL, "Cracks his neck, then shadow-boxes",
                new int[]{0, 10, 18, 28, 36, 50, 56, 62, 68, 74, 80, 86, 100, 120},
                new float[][]{REST, P(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.5F, 0, 0, 0, 0), P(0, 0, 0, 0, 0, 0, 0, 0, 0, -0.5F, 0, 0, 0, 0), P(0, 0, 0, 0, 0, 0, 0, 0, 0, 0.5F, 0, 0, 0, 0), REST,
                        P(-0.6F, 0.3F, 0, -0.9F, -0.3F, 0, 0.1F, 0, 0, 0, 0, 0, -0.3F, 0), P(-1.65F, 0.1F, 0, -0.9F, -0.3F, 0, 0.12F, 0, 0, 0, 0, 0, -0.3F, 0),
                        P(-0.6F, 0.3F, 0, -0.9F, -0.3F, 0, 0.1F, 0, 0, 0, 0, 0, -0.3F, 0), P(-0.6F, 0.3F, 0, -1.65F, -0.1F, 0, 0.12F, 0, 0, 0, 0, 0, -0.3F, 0),
                        P(-0.6F, 0.3F, 0, -0.9F, -0.3F, 0, 0.1F, 0, 0, 0, 0, 0, -0.3F, 0), P(-1.65F, 0.1F, 0, -0.9F, -0.3F, 0, 0.12F, 0, 0, 0, 0, 0, -0.3F, 0),
                        P(-0.6F, 0.3F, 0, -0.9F, -0.3F, 0, 0.1F, 0, 0, 0, 0, 0, -0.3F, 0), REST, REST});
        // Ava: swinging her arms, looking up and about with a little tilt
        add(CharacterType.AVA, "Swings her arms and looks about, head tilted",
                new int[]{0, 20, 40, 60, 80, 100, 120},
                new float[][]{REST, P(0.3F, 0, 0.15F, -0.3F, 0, -0.15F, 0, -0.25F, 0.3F, 0.15F, 0, 0, 0, 0), P(-0.3F, 0, 0.15F, 0.3F, 0, -0.15F, 0, -0.25F, -0.3F, -0.15F, 0, 0, 0, 0),
                        P(0.3F, 0, 0.15F, -0.3F, 0, -0.15F, 0, -0.25F, 0.3F, 0.15F, 0, 0, 0, 0), P(-0.3F, 0, 0.15F, 0.3F, 0, -0.15F, 0, -0.25F, -0.3F, -0.15F, 0, 0, 0, 0), REST, REST});
        // Persephone: arms crossed, tapping her foot
        add(CharacterType.PERSEPHONE, "Crosses her arms and taps her foot",
                new int[]{0, 20, 28, 36, 44, 52, 60, 68, 76, 100},
                new float[][]{REST, P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, 0, 0.05F, 0, 0.15F, 0, 0, 0, 0), P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, 0, 0.05F, 0, 0.15F, -0.3F, 0.05F, 0, 0),
                        P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, 0, 0.05F, 0, 0.15F, 0, 0.05F, 0, 0), P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, 0, 0.05F, 0, 0.15F, -0.3F, 0.05F, 0, 0),
                        P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, 0, 0.05F, 0, 0.15F, 0, 0.05F, 0, 0), P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, 0, 0.05F, 0, 0.15F, -0.3F, 0.05F, 0, 0),
                        P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, 0, 0.05F, 0, 0.15F, 0, 0.05F, 0, 0), P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, 0, 0.05F, 0, 0.15F, 0, 0, 0, 0), REST});
        // Senju: arms folded, drumming his fingers, now and then looking up at the sky
        add(CharacterType.SENJU, "Folds his arms, drums his fingers, glances up at the sky",
                new int[]{0, 20, 30, 40, 50, 60, 80, 110, 130},
                new float[][]{REST, P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, 0, 0.05F, 0, 0, 0, 0.05F, 0, -0.05F), P(-0.85F, 0.7F, 0, -0.95F, -0.75F, 0, 0, 0.05F, 0, 0, 0, 0.05F, 0, -0.05F),
                        P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, 0, 0.05F, 0, 0, 0, 0.05F, 0, -0.05F), P(-0.85F, 0.7F, 0, -0.95F, -0.75F, 0, 0, 0.05F, 0, 0, 0, 0.05F, 0, -0.05F),
                        P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, 0, 0.05F, 0, 0, 0, 0.05F, 0, -0.05F), P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, -0.03F, -0.45F, 0.15F, 0, 0, 0.05F, 0, -0.05F),
                        P(-0.95F, 0.75F, 0, -0.95F, -0.75F, 0, -0.03F, -0.45F, -0.15F, 0, 0, 0.05F, 0, -0.05F), REST});
        // Kyle: checks his watch, looks about, checks it again
        add(CharacterType.KYLE, "Checks his watch, looks about, checks it again",
                new int[]{0, 15, 40, 55, 90, 105, 130, 145, 170},
                new float[][]{REST, P(0, 0, 0, -1.5F, 0.6F, 0, 0, 0.45F, 0.3F, 0, 0, 0, 0, 0), P(0, 0, 0, -1.5F, 0.6F, 0, 0, 0.45F, 0.3F, 0, 0, 0, 0, 0),
                        P(0, 0, 0, 0, 0, 0, 0, 0, 0.6F, 0, 0, 0, 0, 0), P(0, 0, 0, 0, 0, 0, 0, 0, -0.6F, 0, 0, 0, 0, 0),
                        P(0, 0, 0, -1.5F, 0.6F, 0, 0, 0.45F, 0.3F, 0, 0, 0, 0, 0), P(0, 0, 0, -1.5F, 0.6F, 0, 0, 0.45F, 0.3F, 0, 0, 0, 0, 0), REST, REST});
        // Zack: a huge yawn and a stretch back
        add(CharacterType.ZACK, "A huge yawn and a stretch back",
                new int[]{0, 25, 55, 75, 100, 160},
                new float[][]{REST, P(-2.9F, 0, -0.2F, -2.9F, 0, 0.2F, -0.15F, -0.45F, 0, 0, 0, 0, 0, 0), P(-3.05F, 0, -0.1F, -3.05F, 0, 0.1F, -0.2F, -0.5F, 0, 0, 0, 0, 0, 0),
                        P(-0.2F, 0, 0.1F, -0.2F, 0, -0.1F, 0.05F, 0.15F, 0, 0, 0, 0, 0, 0), REST, REST});
        // Kaitlyn: hands clasped behind her, a big stretch back, then rolls her shoulders and neck
        add(CharacterType.KAITLYN, "Stretches her arms out behind her, then rolls her shoulders and neck",
                new int[]{0, 20, 50, 65, 80, 95, 110, 140},
                new float[][]{REST, P(0.75F, 0, -0.3F, 0.75F, 0, 0.3F, -0.12F, -0.3F, 0, 0, 0, 0, 0, 0), P(0.85F, 0, -0.25F, 0.85F, 0, 0.25F, -0.14F, -0.35F, 0, 0, 0, 0, 0, 0),
                        P(-0.2F, 0, 0.25F, 0.2F, 0, -0.25F, 0, 0, 0, 0.35F, 0, 0, 0, 0), P(0.2F, 0, 0.25F, -0.2F, 0, -0.25F, 0, 0.3F, 0, 0, 0, 0, 0, 0),
                        P(-0.2F, 0, 0.25F, 0.2F, 0, -0.25F, 0, 0, 0, -0.35F, 0, 0, 0, 0), P(0, 0, 0.1F, 0, 0, -0.1F, 0, -0.2F, 0, 0, 0, 0, 0, 0), REST});
        // Chase: crouches to look at tracks in the ground, then stands and scans the way they went
        add(CharacterType.CHASE, "Studies tracks on the ground, then looks off the way they went",
                new int[]{0, 20, 50, 70, 90, 115, 140, 170},
                new float[][]{REST, P(-0.7F, -0.2F, 0.05F, -0.3F, 0, -0.1F, 0.55F, 0.6F, 0, 0, -0.55F, 0.05F, 0.35F, -0.05F), P(-0.95F, -0.1F, 0.05F, -0.3F, 0, -0.1F, 0.55F, 0.7F, 0.2F, 0, -0.55F, 0.05F, 0.35F, -0.05F),
                        P(-0.95F, -0.1F, 0.05F, -0.3F, 0, -0.1F, 0.55F, 0.7F, -0.2F, 0, -0.55F, 0.05F, 0.35F, -0.05F), P(0, 0, 0.05F, 0, 0, -0.05F, 0, -0.1F, 0.6F, 0, 0, 0, 0, 0),
                        P(-2.4F, -0.45F, 0, 0, 0, 0, 0, -0.15F, 0.55F, 0, 0, 0, 0, 0), P(-2.4F, -0.45F, 0, 0, 0, 0, 0, -0.15F, 0.3F, 0, 0, 0, 0, 0), REST});
        // Fox Girl: a playful bounce, paws up, head tilting side to side
        add(CharacterType.FOX_GIRL, "Bounces playfully, paws up, head tilting",
                new int[]{0, 10, 20, 30, 40, 50},
                new float[][]{REST, P(-1.3F, -0.2F, 0, -1.1F, 0.2F, 0, 0, 0, 0, 0.3F, -0.15F, 0, 0.05F, 0), P(-1.1F, -0.2F, 0, -1.3F, 0.2F, 0, 0, 0, 0, -0.3F, 0.05F, 0, -0.15F, 0),
                        P(-1.3F, -0.2F, 0, -1.1F, 0.2F, 0, 0, 0, 0, 0.3F, -0.15F, 0, 0.05F, 0), P(-1.1F, -0.2F, 0, -1.3F, 0.2F, 0, 0, 0, 0, -0.3F, 0.05F, 0, -0.15F, 0), REST},
                ParticleTypes.HEART, 10, 45, -1);
        // Athrea: cups a little orb of light between her hands
        add(CharacterType.ATHREA, "Cups a little orb of light between her hands",
                new int[]{0, 20, 60, 85, 110},
                new float[][]{REST, P(-1.15F, -0.45F, 0, -1.15F, 0.45F, 0, 0.05F, 0.4F, 0, 0, 0, 0, 0, 0), P(-1.25F, -0.4F, 0, -1.25F, 0.4F, 0, 0.05F, 0.35F, 0, 0.1F, 0, 0, 0, 0),
                        P(-1.15F, -0.45F, 0, -1.15F, 0.45F, 0, 0.05F, 0.4F, 0, 0, 0, 0, 0, 0), REST},
                ParticleTypes.END_ROD, 20, 85, 2);
        // Ranrea: balances on one leg, arms out
        add(CharacterType.RANREA, "Balances on one leg, arms out",
                new int[]{0, 20, 45, 70, 95, 120},
                new float[][]{REST, P(0, 0, 1.25F, 0, 0, -1.25F, 0, 0, 0, 0.08F, 0, 0, -0.7F, 0), P(0, 0, 1.15F, 0, 0, -1.35F, 0.05F, 0, 0, -0.08F, 0, 0, -0.75F, 0),
                        P(0, 0, 1.35F, 0, 0, -1.15F, 0, 0, 0, 0.08F, 0, 0, -0.7F, 0), REST, REST});
        // Sainea: looks down at a flower in her hand, petals drifting
        add(CharacterType.SAINEA, "Looks at a flower in her hand, petals drifting",
                new int[]{0, 20, 70, 100, 120},
                new float[][]{REST, P(-1.1F, -0.3F, 0, 0, 0, 0, 0.04F, 0.5F, -0.2F, 0.1F, 0, 0, 0, 0), P(-1.15F, -0.25F, 0, 0, 0, 0, 0.04F, 0.45F, -0.2F, -0.1F, 0, 0, 0, 0), REST, REST},
                ParticleTypes.CHERRY_LEAVES, 20, 90, 0);
        // Koixea: hands behind her head, leaning back, tapping a foot
        add(CharacterType.KOIXEA, "Hands behind her head, leaning back, tapping a foot",
                new int[]{0, 20, 30, 40, 50, 60, 80},
                new float[][]{REST, P(-2.75F, 0, -0.5F, -2.75F, 0, 0.5F, -0.08F, -0.15F, 0, 0, 0, 0, -0.25F, 0), P(-2.75F, 0, -0.5F, -2.75F, 0, 0.5F, -0.08F, -0.15F, 0, 0, 0, 0, 0, 0),
                        P(-2.75F, 0, -0.5F, -2.75F, 0, 0.5F, -0.08F, -0.15F, 0, 0, 0, 0, -0.25F, 0), P(-2.75F, 0, -0.5F, -2.75F, 0, 0.5F, -0.08F, -0.15F, 0, 0, 0, 0, 0, 0),
                        P(-2.75F, 0, -0.5F, -2.75F, 0, 0.5F, -0.08F, -0.15F, 0, 0, 0, 0, -0.25F, 0), REST});
        // Demon Barry: a double biceps, then a front flex
        add(CharacterType.DEMON_BARRY, "Flexes: double biceps, then a front flex",
                new int[]{0, 15, 45, 60, 90, 120},
                new float[][]{REST, P(-0.3F, 0, 1.5F, -0.3F, 0, -1.5F, 0, -0.1F, 0, 0, 0, 0.12F, 0, -0.12F), P(-0.3F, 0, 1.4F, -0.3F, 0, -1.4F, 0, -0.15F, 0, 0, 0, 0.12F, 0, -0.12F),
                        P(-0.55F, 0.35F, 0.55F, -0.55F, -0.35F, -0.55F, 0.12F, 0.1F, 0, 0, 0, 0.1F, 0, -0.1F), P(-0.55F, 0.35F, 0.55F, -0.55F, -0.35F, -0.55F, 0.12F, 0.1F, 0, 0, 0, 0.1F, 0, -0.1F), REST},
                ParticleTypes.CRIT, 15, 90, -1);
    }

    /** The characters with an idle from here. */
    public static java.util.Set<CharacterType> characters() { return IDLES.keySet(); }
    public static String what(CharacterType t) { Idle i = IDLES.get(t); return i == null ? "" : i.what; }

    private static CharacterType who(Player p) {
        CharacterType t = IdleBorrow.idleType(p);
        return IDLES.containsKey(t) ? t : null;
    }

    private static String id(CharacterType t) { return "show_" + t.getId(); }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) return;
        STILL.keySet().removeIf(id -> mc.level.getEntity(id) == null);
        for (AbstractClientPlayer p : com.xenowarriors.client.bot.BotAvatars.players(mc.level)) {
            CharacterType t = who(p);
            if (t == null) { STILL.remove(p.getId()); continue; }
            int[] s = STILL.computeIfAbsent(p.getId(), k -> new int[1]);
            boolean calm = Math.abs(p.getX() - p.xo) + Math.abs(p.getZ() - p.zo) < 0.02 && !p.swinging && p.onGround() && !p.isCrouching()
                    && !Busy.action(p) && !Idles.taken(p, id(t)) && p.hurtTime == 0 && !p.isUsingItem();
            s[0] = calm ? s[0] + 1 : 0;
            if (s[0] < AFTER) continue;
            Idles.hold(p, id(t));
            Idle i = IDLES.get(t);
            int at = (s[0] - AFTER) % i.length();
            if (i.fx != null && at >= i.fxFrom && at <= i.fxTo && at % 6 == 0) {
                // at the hand (0 right, 1 left, 2 between them), or round them (-1)
                double yaw = Math.toRadians(p.yBodyRot), fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -Math.cos(yaw), rz = -Math.sin(yaw);
                double x = p.getX(), y = p.getY() + 1.3, z = p.getZ();
                if (i.fxHand == 0) { x += fx * 0.55 + rx * 0.3; z += fz * 0.55 + rz * 0.3; }
                else if (i.fxHand == 1) { x += fx * 0.55 - rx * 0.3; z += fz * 0.55 - rz * 0.3; }
                else if (i.fxHand == 2) { x += fx * 0.6; z += fz * 0.6; y = p.getY() + 1.25; }
                else if (i.fxHand == 3) { x += fx * 0.35; z += fz * 0.35; y = p.getY() + 1.55; }   // (at the mouth: smoke, a whistle)
                else { double a = p.getRandom().nextDouble() * Math.PI * 2; x += Math.cos(a) * 0.6; z += Math.sin(a) * 0.6; y = p.getY() + 0.6 + p.getRandom().nextDouble() * 1.4; }
                mc.level.addParticle(i.fx, x, y, z, 0, 0.02, 0);
            }
        }
    }

    /** Ticks into its idle (or -1). */
    public static int time(Player p) {
        int[] s = STILL.get(p.getId());
        return s == null || s[0] < AFTER ? -1 : s[0] - AFTER;
    }

    public static void apply(HumanoidModel<?> m, Player p, float age) {
        CharacterType t = who(p);
        if (t == null) return;
        int[] s = STILL.get(p.getId());
        if (s == null || s[0] < AFTER || Idles.taken(p, id(t))) return;
        Idle i = IDLES.get(t);
        float pt = Minecraft.getInstance().getFrameTime();
        float time = ((s[0] - AFTER) % i.length()) + pt;
        int k = 0;
        while (k + 1 < i.at.length && time >= i.at[k + 1]) k++;
        float[] a = i.poses[Math.min(k, i.poses.length - 1)], b = i.poses[(k + 1) % i.poses.length];
        int span = k + 1 < i.at.length ? i.at[k + 1] - i.at[k] : 1;
        float f = Mth.clamp((time - i.at[k]) / Math.max(1, span), 0F, 1F);
        f = f * f * (3 - 2 * f);
        // in over the first few ticks from however they were standing
        float in = Mth.clamp((s[0] - AFTER + pt) / 10F, 0F, 1F);
        float[] q = new float[14];
        for (int j = 0; j < 14; j++) q[j] = Mth.lerp(f, a[j], b[j]);
        m.rightArm.xRot = Mth.lerp(in, m.rightArm.xRot, q[0]); m.rightArm.yRot = Mth.lerp(in, m.rightArm.yRot, q[1]); m.rightArm.zRot = Mth.lerp(in, m.rightArm.zRot, q[2]);
        m.leftArm.xRot = Mth.lerp(in, m.leftArm.xRot, q[3]); m.leftArm.yRot = Mth.lerp(in, m.leftArm.yRot, q[4]); m.leftArm.zRot = Mth.lerp(in, m.leftArm.zRot, q[5]);
        m.body.xRot = Mth.lerp(in, m.body.xRot, q[6]);
        m.head.xRot = Mth.lerp(in, m.head.xRot, q[7]); m.head.yRot = Mth.lerp(in, m.head.yRot, q[8]); m.head.zRot = Mth.lerp(in, m.head.zRot, q[9]);
        m.rightLeg.xRot = Mth.lerp(in, m.rightLeg.xRot, q[10]); m.rightLeg.zRot = Mth.lerp(in, m.rightLeg.zRot, q[11]);
        m.leftLeg.xRot = Mth.lerp(in, m.leftLeg.xRot, q[12]); m.leftLeg.zRot = Mth.lerp(in, m.leftLeg.zRot, q[13]);
        m.hat.copyFrom(m.head);
    }
}
