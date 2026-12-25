package com.xenowarriors.skill.kid;

import com.xenowarriors.skill.Skill;
import com.xenowarriors.skill.sp.SpUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Kid Goku's and Kid Krillin's moves from the original Dragon Ball (their DragonMineZ techniques come on top). */
public final class KidSkills {
    private KidSkills() {}

    static DustParticleOptions dust(int rgb, float size) { return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F), size); }

    /** A Kamehameha: a beam straight ahead, hitting everything along it. */
    static boolean beam(ServerPlayer p, double len, double width, float dmg, float size) {
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition().add(0, -0.2, 0);
        double reach = SpUtil.pathReach(p, p.position(), look, len);
        ServerLevel l = p.serverLevel();
        DustParticleOptions core = dust(0xE8FAFF, size), glow = dust(0x4AB4FF, size * 1.5F);
        com.xenowarriors.skill.UltFx.beam(l, 0x4AB4FF, eye.add(look.scale(0.9)), eye.add(look.scale(reach)), width * 0.45, size > 2 ? 26 : 16);   // (solid, like DragonMineZ's)
        com.xenowarriors.skill.UltFx.blast(l, 0x4AB4FF, eye.add(look.scale(reach)).subtract(0, 0.8, 0), width * 2.2);
        com.xenowarriors.skill.UltFx.shake(l, 0x4AB4FF, p.position(), size * 1.5);
        for (double d = 0; d < reach; d += 1.5) {
            Vec3 q = eye.add(look.scale(d));
            l.sendParticles(glow, q.x, q.y, q.z, 1, width * 0.3, width * 0.3, width * 0.3, 0);
            l.sendParticles(core, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0);
        }
        for (LivingEntity e : SpUtil.swept(p, p.position(), look, reach, width)) { e.invulnerableTime = 0; e.hurt(p.damageSources().indirectMagic(p, p), dmg); }
        l.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2F, 1.6F);
        return true;
    }

    public static class Kamehameha implements Skill {
        @Override public String getId() { return "kid_kamehameha"; }
        @Override public int clashColor() { return 0x4AB4FF; }
        @Override public int getCooldownTicks() { return 12 * 20; }
        @Override public int getKarmaCost() { return 30; }
        @Override public boolean use(ServerPlayer p) { return beam(p, 24, 1.1, 14F, 1.6F); }
    }

    /** Power Pole, extend! It shoots out ahead and slams whoever it hits back. */
    public static class PowerPole implements Skill {
        @Override public String getId() { return "power_pole"; }
        @Override public int getCooldownTicks() { return 7 * 20; }
        @Override public int getKarmaCost() { return 12; }
        @Override public boolean use(ServerPlayer p) {
            Vec3 look = p.getLookAngle(), eye = p.getEyePosition().add(0, -0.3, 0);
            double reach = SpUtil.pathReach(p, p.position(), look, 14);
            ServerLevel l = p.serverLevel();
            DustParticleOptions red = dust(0xD81E1E, 1.2F);
            for (double d = 0; d < reach; d += 0.35) { Vec3 q = eye.add(look.scale(d)); l.sendParticles(red, q.x, q.y, q.z, 1, 0, 0, 0, 0); }
            for (LivingEntity e : SpUtil.swept(p, p.position(), look, reach, 0.8)) {
                e.hurt(p.damageSources().playerAttack(p), 8F);
                e.setDeltaMovement(look.scale(1.4).add(0, 0.3, 0)); e.hurtMarked = true;
            }
            p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            l.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1F, 1.3F);
            return true;
        }
    }

    /** Rock, Paper, Scissors: three blows - a punch, a poke, a slap - on the one in front. */
    public static class RockPaperScissors implements Skill {
        @Override public String getId() { return "rock_paper_scissors"; }
        @Override public int getCooldownTicks() { return 9 * 20; }
        @Override public int getKarmaCost() { return 15; }
        @Override public boolean use(ServerPlayer p) {
            LivingEntity t = SpUtil.front(p, 4.0);
            if (t == null) { p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.xenowarriors.no_target"), true); return false; }
            for (int i = 0; i < 3; i++) { t.invulnerableTime = 0; t.hurt(p.damageSources().playerAttack(p), 4.5F); }
            Vec3 out = t.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            t.setDeltaMovement(out.scale(1.1).add(0, 0.25, 0)); t.hurtMarked = true;
            p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            p.serverLevel().sendParticles(ParticleTypes.CRIT, t.getX(), t.getY() + 1, t.getZ(), 20, 0.3, 0.4, 0.3, 0.2);
            p.serverLevel().playSound(null, t.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1F, 1.1F);
            return true;
        }
    }

    /** Nimbus! A burst of speed and a leap, on the cloud for a moment. */
    public static class Nimbus implements Skill {
        @Override public String getId() { return "flying_nimbus"; }
        @Override public int getCooldownTicks() { return 15 * 20; }
        @Override public int getKarmaCost() { return 10; }
        @Override public boolean use(ServerPlayer p) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 2));
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0));
            Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
            p.setDeltaMovement(look.scale(1.2).add(0, 0.8, 0)); p.hurtMarked = true;
            p.serverLevel().sendParticles(dust(0xF2D23A, 2.2F), p.getX(), p.getY(), p.getZ(), 30, 0.6, 0.1, 0.6, 0);
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.6F, 1.6F);
            return true;
        }
    }

    /** Afterimage: you blur out of the way - quick, and hard to hit for a few seconds. */
    public static class Afterimage implements Skill {
        @Override public String getId() { return "afterimage"; }
        @Override public int getCooldownTicks() { return 14 * 20; }
        @Override public int getKarmaCost() { return 15; }
        @Override public boolean use(ServerPlayer p) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 3));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 2));
            Vec3 side = new Vec3(-p.getLookAngle().z, 0, p.getLookAngle().x).normalize().scale(p.getRandom().nextBoolean() ? 1.3 : -1.3);
            p.setDeltaMovement(side.add(0, 0.2, 0)); p.hurtMarked = true;
            p.serverLevel().sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 1, p.getZ(), 14, 0.3, 0.6, 0.3, 0.02);
            return true;
        }
    }

    /** Destructo Disc (Kienzan): a spinning blade of ki that cuts through everything in a line. */
    public static class DestructoDisc implements Skill {
        @Override public String getId() { return "destructo_disc"; }
        @Override public int clashColor() { return 0xF2E040; }
        @Override public int getCooldownTicks() { return 14 * 20; }
        @Override public int getKarmaCost() { return 35; }
        @Override public boolean use(ServerPlayer p) {
            Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
            double reach = SpUtil.pathReach(p, p.position(), look, 26);
            ServerLevel l = p.serverLevel();
            DustParticleOptions y = dust(0xF6E85A, 1.2F);
            for (double d = 0; d < reach; d += 0.6) {
                Vec3 q = eye.add(look.scale(d));
                for (int k = 0; k < 6; k++) { double a = k / 6.0 * Math.PI * 2 + d; l.sendParticles(y, q.x + Math.cos(a) * 0.5, q.y, q.z + Math.sin(a) * 0.5, 1, 0, 0, 0, 0); }
            }
            for (LivingEntity e : SpUtil.swept(p, p.position(), look, reach, 0.9)) { e.invulnerableTime = 0; e.hurt(p.damageSources().indirectMagic(p, p), 18F); }
            l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2F, 0.6F);
            return true;
        }
    }

    /** Solar Flare: a blinding flash - everything around can't see and staggers. */
    public static class SolarFlare implements Skill {
        @Override public String getId() { return "solar_flare"; }
        @Override public int getCooldownTicks() { return 20 * 20; }
        @Override public int getKarmaCost() { return 20; }
        @Override public boolean use(ServerPlayer p) {
            for (LivingEntity e : SpUtil.around(p, p.position(), 9)) {
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
                if (e instanceof net.minecraft.world.entity.Mob m) m.setTarget(null);
            }
            p.serverLevel().sendParticles(ParticleTypes.FLASH, p.getX(), p.getY() + 1.8, p.getZ(), 3, 0, 0, 0, 0);
            p.serverLevel().sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.8, p.getZ(), 40, 0.2, 0.2, 0.2, 0.4);
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5F, 2F);
            for (ServerPlayer o : p.serverLevel().players()) if (o.distanceToSqr(p) < 24 * 24)
                o.displayClientMessage(net.minecraft.network.chat.Component.literal(p.getName().getString() + ": SOLAR FLARE!").withStyle(net.minecraft.ChatFormatting.YELLOW, net.minecraft.ChatFormatting.BOLD), true);
            return true;
        }
    }

    /** Ultimates: a full-power Kamehameha (Goku) and the Scattering Kamehameha (Krillin: a spread of beams). */
    public static class FullKamehameha implements Skill {
        @Override public String getId() { return "full_kamehameha"; }
        @Override public int clashColor() { return 0x4AB4FF; }
        @Override public int getCooldownTicks() { return 90 * 20; }
        @Override public int getKarmaCost() { return 60; }
        @Override public boolean use(ServerPlayer p) { return beam(p, 40, 2.2, 40F, 2.8F); }
    }

    public static class ScatteringKamehameha implements Skill {
        @Override public String getId() { return "scattering_kamehameha"; }
        @Override public int clashColor() { return 0x4AB4FF; }
        @Override public int getCooldownTicks() { return 90 * 20; }
        @Override public int getKarmaCost() { return 60; }
        @Override public boolean use(ServerPlayer p) {
            float yaw = p.getYRot();
            for (int k = -3; k <= 3; k++) {
                double a = Math.toRadians(yaw + k * 14);
                Vec3 dir = new Vec3(-Math.sin(a), p.getLookAngle().y, Math.cos(a)).normalize();
                Vec3 eye = p.getEyePosition();
                double reach = SpUtil.pathReach(p, p.position(), dir, 22);
                ServerLevel l = p.serverLevel();
                com.xenowarriors.skill.UltFx.beam(l, 0x5AB8FF, eye.subtract(0, 0.35, 0).add(dir.scale(0.8)), eye.add(dir.scale(reach)), 0.4, 18);
                if (k % 2 == 0) com.xenowarriors.skill.UltFx.blast(l, 0x5AB8FF, eye.add(dir.scale(reach)).subtract(0, 1, 0), 2.4);
                for (LivingEntity e : SpUtil.swept(p, p.position(), dir, reach, 0.9)) { e.invulnerableTime = 0; e.hurt(p.damageSources().indirectMagic(p, p), 12F); }
            }
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.4F, 1.4F);
            return true;
        }
    }
}
