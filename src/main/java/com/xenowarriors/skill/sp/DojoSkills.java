package com.xenowarriors.skill.sp;

import com.xenowarriors.skill.ServerScheduler;
import com.xenowarriors.skill.Skill;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Stevie and Garry, the Disco Dojo brothers: karma blasts, the war cry, good karma, dance moves and freestyle bars. */
public final class DojoSkills {
    private DojoSkills() {}

    public static void blast(ServerPlayer p, LivingEntity t, float dmg, int rgb) { blast(p, t, dmg, rgb, p.damageSources().playerAttack(p)); }

    /** A Karma Blast dealt as the given damage. */
    public static void blast(ServerPlayer p, LivingEntity t, float dmg, int rgb, net.minecraft.world.damagesource.DamageSource src) {
        ServerLevel l = p.serverLevel();
        DustParticleOptions c = new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F), 1.6F);
        if (com.xenowarriors.compat.DmzFx.on()) {          // DragonMineZ's ki look: a blast streaking across, going off on them
            Vec3 from = p.getEyePosition().subtract(0, 0.3, 0).add(p.getLookAngle().scale(0.6)), to = t.position().add(0, t.getBbHeight() / 2, 0);
            com.xenowarriors.compat.DmzFx.beam(l, from, to, rgb, 0.7F);
            com.xenowarriors.compat.DmzFx.burst(l, to, rgb, 1.2F);
        } else SpUtil.line(l, p.getEyePosition().subtract(0, 0.3, 0), t.position().add(0, t.getBbHeight() / 2, 0), c, 20);
        t.hurt(src, dmg);
        Vec3 k = t.position().subtract(p.position()).multiply(1, 0, 1).normalize();
        t.setDeltaMovement(k.scale(0.9).add(0, 0.3, 0)); t.hurtMarked = true;
        l.sendParticles(ParticleTypes.FLASH, t.getX(), t.getY() + 1, t.getZ(), 1, 0, 0, 0, 0);
        l.playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1F, 0.8F);
    }

    /**
     * Karma Blast: a blast of raw karma at what they're looking at - reaching 3 blocks further each ability tier. From
     * tier 2 it's Karma Blast Barrage: press it again and again, each shot cheap (1% of your Karma), till you've spent a
     * tenth of your Karma in the burst - then 10 seconds' cooldown. From tier 3, holding the middle click keeps it
     * firing. From tier 4 that cooldown shrinks with every tier (down to about 2 seconds at tier 10).
     */
    public static class KarmaBlast implements Skill {
        public static final int BARRAGE_TIER = 2, HOLD_TIER = 3, SHOT_GAP = 5, OVERHEAT = 10 * 20;
        public static final double RANGE = 22, RANGE_PER_TIER = 3;
        public static final float SHOT_DAMAGE = 4F, BURST_SHARE = 0.10F;
        /** player -> {Karma spent in this burst, last shot (game time)} */
        private static final java.util.Map<java.util.UUID, double[]> BURST = new java.util.HashMap<>();
        /** (Tests) barrage shots, overheats. */
        public static int shots, overheats;
        private final int rgb;
        public KarmaBlast(int rgb) { this.rgb = rgb; }
        @Override public String getId() { return "karma_blast"; }
        @Override public int clashColor() { return rgb; }
        @Override public int getCooldownTicks() { return 6 * 20; }
        @Override public int getKarmaCost() { return 15; }
        static int tier(ServerPlayer p) { return com.xenowarriors.skill.SkillLevels.of(p, "karma_blast")[0]; }
        public static boolean barrage(ServerPlayer p) { return tier(p) >= BARRAGE_TIER; }
        public static double range(int tier) { return RANGE + RANGE_PER_TIER * (Math.max(1, tier) - 1); }
        /** The barrage's cooldown once a tenth of your Karma is spent: 10 s, then from tier 4 less with every tier. */
        public static int overheat(int tier) { return tier <= 3 ? OVERHEAT : Math.max(40, Math.round(OVERHEAT * (1F - 0.11F * (tier - 3)))); }
        static int shotCost(ServerPlayer p) { return Math.max(1, Math.round(com.xenowarriors.karma.Karma.max(p) * 0.01F)); }
        @Override public boolean unscaled(ServerPlayer p) { return barrage(p); }
        @Override public boolean holdFire(ServerPlayer p) { return tier(p) >= HOLD_TIER; }
        @Override public int getKarmaCost(ServerPlayer p) { return barrage(p) ? shotCost(p) : getKarmaCost(); }
        @Override public int getCooldownTicks(ServerPlayer p) {
            if (!barrage(p)) return getCooldownTicks();
            double[] b = BURST.get(p.getUUID());
            if (b != null && b[0] >= com.xenowarriors.karma.Karma.max(p) * BURST_SHARE) {   // (a tenth of their Karma gone in this burst: it overheats)
                BURST.remove(p.getUUID());
                overheats++;
                return overheat(tier(p));
            }
            return SHOT_GAP;
        }
        @Override public Component getName(int tier) { return tier >= BARRAGE_TIER ? Component.literal("Karma Blast Barrage") : getName(); }
        @Override public String iconId(int tier) { return tier >= BARRAGE_TIER ? "karma_blast_barrage" : getId(); }
        @Override public boolean use(ServerPlayer p) {
            int tier = tier(p);
            LivingEntity t = SpUtil.front(p, range(tier));
            if (t == null) { p.displayClientMessage(Component.translatable("message.xenowarriors.no_target"), true); return false; }
            if (tier < BARRAGE_TIER) { blast(p, t, 8F, rgb); return true; }
            long now = p.level().getGameTime();
            if (BURST.size() > 200) BURST.clear();
            double[] b = BURST.computeIfAbsent(p.getUUID(), k -> new double[2]);
            if (now - (long) b[1] > 60) b[0] = 0;                                   // (a pause of 3 seconds: a new burst)
            b[0] += p.isCreative() ? 0 : shotCost(p); b[1] = now;
            shots++;
            blast(p, t, SHOT_DAMAGE, rgb);
            return true;
        }
    }

    /** War Cry: "RARRRR!!!" - stronger and tougher for 12 seconds, and nearby enemies flinch. */
    public static class WarCry implements Skill {
        @Override public String getId() { return "war_cry"; }
        @Override public int getCooldownTicks() { return 30 * 20; }
        @Override public int getKarmaCost() { return 15; }
        @Override public boolean use(ServerPlayer p) {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 0));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 0));
            for (LivingEntity e : SpUtil.around(p, p.position(), 6)) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            p.level().playSound(null, p.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.8F, 1.4F);
            for (ServerPlayer o : p.serverLevel().players()) if (o.distanceToSqr(p) < 32 * 32)
                o.displayClientMessage(Component.literal(p.getName().getString() + ": RARRRR!!!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            return true;
        }
    }

    /** Good Karma: a strike so full of good karma it knocks them out of whatever form they're in - their buffs are gone. */
    public static class GoodKarma implements Skill {
        @Override public String getId() { return "good_karma"; }
        @Override public int getCooldownTicks() { return 25 * 20; }
        @Override public int getKarmaCost() { return 30; }
        @Override public boolean use(ServerPlayer p) {
            LivingEntity t = SpUtil.front(p, 4.5);
            if (t == null) { p.displayClientMessage(Component.translatable("message.xenowarriors.no_target"), true); return false; }
            int n = 0;
            for (MobEffectInstance e : new java.util.ArrayList<>(t.getActiveEffects()))
                if (e.getEffect().isBeneficial()) { t.removeEffect(e.getEffect()); n++; }
            t.hurt(p.damageSources().playerAttack(p), 6F);
            p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            p.serverLevel().sendParticles(ParticleTypes.END_ROD, t.getX(), t.getY() + 1, t.getZ(), 25, 0.3, 0.6, 0.3, 0.08);
            p.level().playSound(null, t.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1F, 1.4F);
            p.displayClientMessage(Component.literal("Good karma! (" + n + " effects knocked off)").withStyle(ChatFormatting.AQUA), true);
            return true;
        }
    }

    /** Disco Kick: a spinning dance kick that hits everything around. */
    public static class DiscoKick implements Skill {
        @Override public String getId() { return "disco_kick"; }
        @Override public int getCooldownTicks() { return 8 * 20; }
        @Override public int getKarmaCost() { return 15; }
        @Override public boolean use(ServerPlayer p) {
            for (LivingEntity e : SpUtil.around(p, p.position(), 3.5)) {
                e.hurt(p.damageSources().playerAttack(p), 6F);
                Vec3 out = e.position().subtract(p.position()).multiply(1, 0, 1).normalize();
                e.setDeltaMovement(out.scale(1.0).add(0, 0.35, 0)); e.hurtMarked = true;
            }
            ServerLevel l = p.serverLevel();
            for (int i = 0; i < 16; i++) { double a = i * Math.PI / 8;
                l.sendParticles(ParticleTypes.NOTE, p.getX() + Math.cos(a) * 2.5, p.getY() + 0.6, p.getZ() + Math.sin(a) * 2.5, 1, 0, 0, 0, i / 16.0); }
            l.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 1F, 1.2F);
            return true;
        }
    }

    /** Body Slam (Garry): jumps on the target and slams them into the ground. */
    public static class BodySlam implements Skill {
        @Override public String getId() { return "body_slam"; }
        @Override public int getCooldownTicks() { return 10 * 20; }
        @Override public int getKarmaCost() { return 20; }
        @Override public boolean use(ServerPlayer p) {
            LivingEntity t = SpUtil.front(p, 6);
            if (t == null) { p.displayClientMessage(Component.translatable("message.xenowarriors.no_target"), true); return false; }
            p.teleportTo(t.getX(), t.getY() + 1.5, t.getZ());
            ServerScheduler.later(4, () -> { if (!t.isAlive()) return;
                t.hurt(p.damageSources().playerAttack(p), 10F);
                t.setDeltaMovement(0, -1.2, 0); t.hurtMarked = true; p.fallDistance = 0;
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                p.serverLevel().sendParticles(ParticleTypes.EXPLOSION, t.getX(), t.getY(), t.getZ(), 1, 0, 0, 0, 0);
                p.level().playSound(null, t.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.7F, 1.2F); });
            return true;
        }
    }

    /** Freestyle Bars: drops some bars - his party nearby gets faster and karma comes back. */
    public static class FreestyleBars implements Skill {
        @Override public String getId() { return "freestyle_bars"; }
        @Override public int getCooldownTicks() { return 40 * 20; }
        @Override public int getKarmaCost() { return 20; }
        @Override public boolean use(ServerPlayer p) {
            for (ServerPlayer m : com.xenowarriors.party.Parties.members(p)) {
                if (m.distanceToSqr(p) > 16 * 16) continue;
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
                com.xenowarriors.karma.Karma.add(m, 15F);
            }
            p.serverLevel().sendParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 2.2, p.getZ(), 12, 0.6, 0.3, 0.6, 1);
            p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 1F, 1.3F);
            p.displayClientMessage(Component.literal("Freestyle bars! The crew's hyped").withStyle(ChatFormatting.GREEN), true);
            return true;
        }
    }

    /** Bar Thief (Stevie): steals his brother's bars - copies a random good effect from someone nearby onto himself. */
    public static class BarThief implements Skill {
        @Override public String getId() { return "bar_thief"; }
        @Override public int getCooldownTicks() { return 30 * 20; }
        @Override public int getKarmaCost() { return 15; }
        @Override public boolean use(ServerPlayer p) {
            for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(12), x -> x != p))
                for (MobEffectInstance ef : e.getActiveEffects()) if (ef.getEffect().isBeneficial()) {
                    p.addEffect(new MobEffectInstance(ef.getEffect(), Math.min(400, ef.getDuration()), ef.getAmplifier()));
                    p.displayClientMessage(Component.literal("Stole " + e.getName().getString() + "'s " + ef.getEffect().getDisplayName().getString() + "!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                    p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1F, 0.8F);
                    return true;
                }
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
            p.displayClientMessage(Component.literal("Nothing to steal... he steals a head start instead").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
    }

    /** Ultimate - Brother Blast: a huge karma blast with his brother's name on it (twice as strong with the other brother nearby). */
    public static class BrotherBlast implements Skill {
        private final int rgb;
        public BrotherBlast(int rgb) { this.rgb = rgb; }
        @Override public String getId() { return "brother_blast"; }
        @Override public int clashColor() { return rgb; }
        @Override public int getCooldownTicks() { return 90 * 20; }
        @Override public int getKarmaCost() { return 60; }
        @Override public boolean use(ServerPlayer p) {
            boolean bro = com.xenowarriors.party.Synergy.has(p, com.xenowarriors.party.Synergy.BROTHERS);
            Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
            ServerLevel l = p.serverLevel();
            com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_THRUST, 30);
            com.xenowarriors.skill.UltFx.beamFrom(l, rgb, p, 24, bro ? 1.5 : 1, 26);
            if (bro) com.xenowarriors.skill.UltFx.aura(l, 0xFFD040, p, 1.4, 40);
            com.xenowarriors.skill.UltFx.shake(l, rgb, p.position(), 4);
            for (int k = 0; k < 5; k++) {                                          // it keeps pouring out of his hands: wherever he turns it
                final int n = k;
                ServerScheduler.later(k * 5, () -> {
                    if (!p.isAlive()) return;
                    Vec3 lk = p.getLookAngle(), ey = p.getEyePosition();
                    for (LivingEntity e : SpUtil.around(p, p.position(), 24)) {
                        Vec3 to = e.position().add(0, e.getBbHeight() / 2, 0).subtract(ey);
                        if (to.normalize().dot(lk) < 0.94) continue;
                        e.invulnerableTime = 0;
                        e.hurt(p.damageSources().playerAttack(p), bro ? 10F : 6F);
                        e.setDeltaMovement(lk.scale(n == 4 ? 2.0 : 0.35).add(0, n == 4 ? 0.5 : 0.05, 0)); e.hurtMarked = true;
                        if (n == 4) com.xenowarriors.skill.UltFx.finish(p, rgb, e.position(), 3.5, bro ? 12F : 7F);
                    }
                });
            }
            l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2F, 0.7F);
            p.displayClientMessage(Component.literal(bro ? "BROTHER BLAST!! (together!)" : "Brother Blast!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            return true;
        }
    }
}
