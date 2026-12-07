package com.xenowarriors.story;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Racers use their own abilities now and then mid-race (every ~10 seconds): Mikiko's Netsu, Fox Girl's fox dash and
 * Technica's rocket boots - a burst of speed; Rhalix's Kishi - you're slowed for a moment; Kyle's camouflage - he
 * blinks ahead; Ultima clouds your sight; and Yuri (her course is her VR room) rewrites the floor ahead of you - ice,
 * soul sand or sandstone - for a few seconds.
 */
final class RacerTricks {
    private RacerTricks() {}

    enum Kind { BURST, SLOW, FLOOR, BLIND, BLINK }
    record Trick(Kind kind, String name) {}

    static final Map<String, Trick> TRICKS = Map.of(
            "mikiko", new Trick(Kind.BURST, "Netsu"), "fox_girl", new Trick(Kind.BURST, "Fox Dash"), "technica", new Trick(Kind.BURST, "Rocket Boots"),
            "rhalix", new Trick(Kind.SLOW, "Kishi"), "kyle", new Trick(Kind.BLINK, "Camouflage"), "ultima", new Trick(Kind.BLIND, "Data Storm"),
            "yuri", new Trick(Kind.FLOOR, "VR Override"));
    static final int EVERY = 200, BURST_FOR = 60, FLOOR_FOR = 120;
    static final double BURST = 1.5;
    /** (Tests) tricks used. */
    static int used;

    /** Floors Yuri changed (per race host): position -> what it was, and when it goes back. */
    private static final Map<java.util.UUID, Map<BlockPos, BlockState>> CHANGED = new HashMap<>();
    private static final Map<java.util.UUID, Long> RESTORE_AT = new HashMap<>();

    /** Each racing tick: maybe a trick now; returns what the racer's speed is multiplied by. */
    static double tick(StoryRaces.Session s, long t, List<ServerPlayer> ps) {
        if (s.racer == null || s.bot == null) return 1.0;
        Long back = RESTORE_AT.get(s.host);
        if (back != null && s.level.getGameTime() >= back) restore(s);
        Trick tr = TRICKS.get(s.racer);
        if (tr == null) return 1.0;
        long rt = t - StoryRaces.COUNTDOWN - 100;                                   // (the first one about 5 s in)
        if (rt < 0) return 1.0;
        long phase = rt % EVERY;
        if (phase == 0) use(s, tr, ps);
        return tr.kind() == Kind.BURST && phase < BURST_FOR ? BURST : 1.0;
    }

    static void use(StoryRaces.Session s, Trick tr, List<ServerPlayer> ps) {
        used++;
        var b = s.bot;
        String who = b.getDisplayName().getString();
        for (ServerPlayer p : ps) p.displayClientMessage(Component.literal(who + " used " + tr.name() + "!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        switch (tr.kind()) {
            case BURST -> {
                s.level.sendParticles(s.racer.equals("mikiko") ? ParticleTypes.FLAME : ParticleTypes.CLOUD, b.getX(), b.getY() + 0.6, b.getZ(), 20, 0.3, 0.4, 0.3, 0.05);
                s.level.playSound(null, b.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.NEUTRAL, 0.8F, 1.4F);
            }
            case SLOW -> {
                for (ServerPlayer p : ps) if (p.distanceTo(b) < 30) {
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1, false, true, true));
                    s.level.sendParticles(ParticleTypes.WITCH, p.getX(), p.getY() + 1, p.getZ(), 16, 0.3, 0.5, 0.3, 0.02);
                }
                s.level.playSound(null, b.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.NEUTRAL, 0.8F, 1.3F);
            }
            case BLIND -> {
                for (ServerPlayer p : ps) if (p.distanceTo(b) < 30) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 50, 0, false, true, true));
                s.level.playSound(null, b.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.NEUTRAL, 0.6F, 1.6F);
            }
            case BLINK -> {
                s.level.sendParticles(ParticleTypes.PORTAL, b.getX(), b.getY() + 1, b.getZ(), 30, 0.3, 0.6, 0.3, 0.3);
                s.racerPos = Math.min(s.course.line().size() - 1, s.racerPos + 8 * 4);   // (8 blocks on)
                s.level.playSound(null, b.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.7F, 1.2F);
            }
            case FLOOR -> floor(s, ps);
        }
    }

    /** Yuri rewrites a stretch of floor just ahead of the leading player: ice, soul sand or sandstone. */
    static void floor(StoryRaces.Session s, List<ServerPlayer> ps) {
        restore(s);
        ServerPlayer lead = null;
        for (ServerPlayer p : ps) if (!s.finished.contains(p.getUUID()) && (lead == null || p.getZ() > lead.getZ())) lead = p;
        if (lead == null) return;
        BlockState[] kinds = {Blocks.PACKED_ICE.defaultBlockState(), Blocks.SOUL_SAND.defaultBlockState(), Blocks.SANDSTONE.defaultBlockState()};
        BlockState to = kinds[(int) (used % kinds.length)];
        Map<BlockPos, BlockState> was = new HashMap<>();
        BlockPos o = s.course.origin();
        int z0 = (int) Math.floor(lead.getZ()) + 4;
        for (int z = z0; z < z0 + 7 && z < o.getZ() + s.course.length() - 2; z++)
            for (int x = -ParkourCourse.HALF; x <= ParkourCourse.HALF; x++) {
                BlockPos p = new BlockPos(o.getX() + x, o.getY(), z);
                BlockState st = s.level.getBlockState(p);
                if (st.isAir() || !s.level.getBlockState(p.above()).isAir()) continue;        // (only open floor - never a pit or under an obstacle)
                was.put(p, st);
                s.level.setBlock(p, to, 2);
            }
        CHANGED.put(s.host, was);
        RESTORE_AT.put(s.host, s.level.getGameTime() + FLOOR_FOR);
        s.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, lead.getX(), lead.getY() + 0.2, z0 + 3, 40, 3, 0.2, 3, 0.05);
    }

    /** The floor back as it was. */
    static void restore(StoryRaces.Session s) {
        Map<BlockPos, BlockState> was = CHANGED.remove(s.host);
        RESTORE_AT.remove(s.host);
        if (was != null) for (var e : was.entrySet()) s.level.setBlock(e.getKey(), e.getValue(), 2);
    }
}
