package com.xenowarriors.skill.nc;

import com.xenowarriors.skill.UltFx;
import com.xenowarriors.skill.ServerScheduler;
import com.xenowarriors.skill.Skill;
import com.xenowarriors.skill.sp.SpUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.xenowarriors.skill.nc.NcSkills.*;

/**
 * The Royal Skylanders' kits (Dec 2026): Queen Sainea ("Majesty of Elegance", her parasol), Queen Koixea ("Majesty of
 * Strength", her fists), and Demon Barry (twin daggers - unlocked by beating the story on Hard).
 */
public final class RoyalSkills {
    private RoyalSkills() {}

    static final DustParticleOptions CRIMSON = dust(0.55F, 0.05F, 0.06F, 1.3F), PETAL = dust(0.85F, 0.12F, 0.18F, 1.0F),
            QUEEN_BLUE = dust(0.18F, 0.3F, 0.88F, 1.4F), CORAL = dust(0.9F, 0.38F, 0.35F, 1.1F),
            DEMON_GREEN = dust(0.16F, 0.55F, 0.22F, 1.2F), BLOOD = dust(0.7F, 0.04F, 0.06F, 1.1F);

    // ================================================================== Queen Sainea

    /** Sainea - Parasol Thrust: a lunge, parasol first - whoever's in the way is run through and knocked back. */
    public static class ParasolThrust implements Skill {
        @Override public String getId() { return "parasol_thrust"; }
        @Override public int getCooldownTicks() { return 6 * 20; }
        @Override public int getKarmaCost() { return 10; }
        @Override public boolean use(ServerPlayer p) {
            dash(p, 1.25, 8, CRIMSON, 8F, e -> push(e, p.position(), 1.2, 0.25));
            sound(p, SoundEvents.TRIDENT_THROW, 1F, 1.2F);
            return true;
        }
    }

    /** Sainea - Petal Waltz: she spins, parasol open - a ring of red petals cuts everyone near and throws them off. */
    public static class PetalWaltz implements Skill {
        @Override public String getId() { return "petal_waltz"; }
        @Override public int getCooldownTicks() { return 10 * 20; }
        @Override public int getKarmaCost() { return 16; }
        @Override public boolean use(ServerPlayer p) {
            ServerLevel l = p.serverLevel();
            for (int k = 0; k < 4; k++) {
                final int n = k;
                ServerScheduler.later(n * 5, () -> {
                    if (!p.isAlive()) return;
                    p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                    for (int j = 0; j < 24; j++) {
                        double a = j * Math.PI / 12 + n;
                        l.sendParticles(j % 2 == 0 ? PETAL : CRIMSON, p.getX() + Math.cos(a) * 2.6, p.getY() + 0.9, p.getZ() + Math.sin(a) * 2.6, 1, 0.05, 0.1, 0.05, 0);
                    }
                    for (LivingEntity e : around(p, p.position(), 3.6)) { hit(p, e, n == 3 ? 7F : 3F, false); if (n == 3) push(e, p.position(), 1.6, 0.35); }
                });
            }
            sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1F, 1.3F);
            return true;
        }
    }

    /** Sainea - Commoners, Begone: a cold look down her nose - everyone in front is shoved back, slowed and weakened (5 s). */
    public static class CommonersBegone implements Skill {
        @Override public String getId() { return "commoners_begone"; }
        @Override public int getCooldownTicks() { return 14 * 20; }
        @Override public int getKarmaCost() { return 18; }
        @Override public boolean use(ServerPlayer p) {
            List<LivingEntity> l = cone(p, 8);
            for (LivingEntity e : l) {
                hit(p, e, 5F, true);
                push(e, p.position(), 1.4, 0.2);
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 100, 2); effect(e, MobEffects.WEAKNESS, 100, 1);
            }
            Vec3 f = p.getLookAngle();
            for (int k = 1; k <= 8; k++) p.serverLevel().sendParticles(CRIMSON, p.getX() + f.x * k, p.getEyeY() + f.y * k, p.getZ() + f.z * k, 6, 0.4, 0.4, 0.4, 0);
            say(p, "Commoners. Begone.", ChatFormatting.DARK_RED);
            sound(p, SoundEvents.EVOKER_PREPARE_WOLOLO, 0.8F, 1.4F);
            return true;
        }
    }

    /** Sainea - Elegant Guard: the parasol snaps open in front of her - she takes far less damage for 5 s, and anyone close is pushed away. */
    public static class ElegantGuard implements Skill {
        @Override public String getId() { return "elegant_guard"; }
        @Override public int getCooldownTicks() { return 20 * 20; }
        @Override public int getKarmaCost() { return 18; }
        @Override public boolean use(ServerPlayer p) {
            effect(p, MobEffects.DAMAGE_RESISTANCE, 100, 2);
            for (LivingEntity e : around(p, p.position(), 3)) push(e, p.position(), 1.2, 0.2);
            for (int k = 0; k < 10; k++) {
                final int n = k;
                ServerScheduler.later(n * 10, () -> {
                    if (!p.isAlive()) return;
                    Vec3 f = p.getLookAngle().multiply(1, 0, 1).normalize();
                    for (int j = -3; j <= 3; j++) p.serverLevel().sendParticles(CRIMSON, p.getX() + f.x * 1.1 - f.z * j * 0.3, p.getEyeY() - 0.2, p.getZ() + f.z * 1.1 + f.x * j * 0.3, 1, 0, 0.3, 0, 0);
                });
            }
            sound(p, SoundEvents.ARMOR_EQUIP_LEATHER, 1F, 0.8F);
            return true;
        }
    }

    /** Sainea - Curtsy Step (middle click): a curtsy and a light step back, out of reach. */
    public static class CurtsyStep implements Skill {
        @Override public String getId() { return "curtsy_step"; }
        @Override public int getCooldownTicks() { return 3 * 20; }
        @Override public int getKarmaCost() { return 5; }
        @Override public boolean use(ServerPlayer p) {
            Vec3 back = p.getLookAngle().multiply(-1, 0, -1).normalize().scale(1.4);
            p.setDeltaMovement(back.x, 0.35, back.z); p.hurtMarked = true;
            effect(p, MobEffects.DAMAGE_RESISTANCE, 20, 4);
            p.serverLevel().sendParticles(PETAL, p.getX(), p.getY() + 0.4, p.getZ(), 14, 0.4, 0.2, 0.4, 0);
            sound(p, SoundEvents.ENDER_DRAGON_FLAP, 0.4F, 1.6F);
            return true;
        }
    }

    /** Ultimate - Majesty of Elegance: a storm of red petals where she points - it cuts everyone in it for 4 s, then closes. */
    public static class MajestyOfElegance implements Skill {
        @Override public String getId() { return "majesty_of_elegance"; }
        @Override public int getCooldownTicks() { return 80 * 20; }
        @Override public int getKarmaCost() { return 60; }
        @Override public boolean use(ServerPlayer p) {
            Vec3 c = lookSpot(p, 14);
            ServerLevel l = p.serverLevel();
            say(p, "Behold - the Majesty of Elegance.", ChatFormatting.DARK_RED);
            com.xenowarriors.skill.UltFx.circle(l, 0xE02040, c, 6, 86);
            for (int k = 0; k < 16; k++) {
                final int n = k;
                ServerScheduler.later(n * 5, () -> {
                    if (!p.isAlive()) return;
                    for (int j = 0; j < 3; j++) {                                    // cuts of red light whirling through it
                        double a = n * 1.1 + j * Math.PI * 2 / 3;
                        com.xenowarriors.skill.UltFx.slash(l, j == 0 ? 0xFF90B0 : 0xE02040, c.add(0, 0.5 + j * 0.8, 0), new Vec3(Math.cos(a), 0, Math.sin(a)), 0.3 * (j - 1), 5.2 - j * 0.7, 10);
                    }
                    for (int j = 0; j < 40; j += 2) {
                        double a = j * Math.PI / 20 + n * 0.4, r = 1 + (j % 5);
                        l.sendParticles(j % 3 == 0 ? CRIMSON : PETAL, c.x + Math.cos(a) * r, c.y + 0.3 + (j % 7) * 0.4, c.z + Math.sin(a) * r, 1, 0.05, 0.05, 0.05, 0);
                    }
                    for (LivingEntity e : SpUtil.around(p, c, 6)) { hit(p, e, 3F, true); effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 2); }
                    if (n % 4 == 0) l.playSound(null, net.minecraft.core.BlockPos.containing(c), SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.PLAYERS, 1F, 0.8F);
                });
            }
            ServerScheduler.later(84, () -> {
                if (!p.isAlive()) return;
                l.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x, c.y + 1, c.z, 8, 3, 1, 3, 0);
                com.xenowarriors.skill.UltFx.blast(l, 0xE02040, c, 6.5);
                com.xenowarriors.skill.UltFx.pillar(l, 0xFF90B0, c, 2);
                for (int j = 0; j < 4; j++) { double a = j * Math.PI / 2; com.xenowarriors.skill.UltFx.slash(l, 0xFF4060, c.add(0, 1.2, 0), new Vec3(Math.cos(a), 0, Math.sin(a)), j % 2 == 0 ? 0.5 : -0.5, 6, 16); }
                com.xenowarriors.skill.UltFx.shake(l, 0xE02040, c, 7);
                for (LivingEntity e : SpUtil.around(p, c, 6)) { hit(p, e, 18F, true); push(e, c, 1.8, 0.5); }
                l.playSound(null, net.minecraft.core.BlockPos.containing(c), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1F, 0.7F);
            });
            return true;
        }
    }

    // ================================================================== Queen Koixea

    /** Koixea - Royal Haymaker: one huge punch at whoever she looks at - sent flying. */
    public static class RoyalHaymaker implements Skill {
        @Override public String getId() { return "royal_haymaker"; }
        @Override public int getCooldownTicks() { return 7 * 20; }
        @Override public int getKarmaCost() { return 12; }
        @Override public boolean use(ServerPlayer p) {
            LivingEntity t = aim(p, 5);
            if (t == null) { p.displayClientMessage(Component.translatable("message.xenowarriors.no_target"), true); return false; }
            p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            hit(p, t, 12F, false);
            push(t, p.position(), 2.6, 0.5);
            p.serverLevel().sendParticles(ParticleTypes.EXPLOSION, t.getX(), t.getY() + 1, t.getZ(), 1, 0, 0, 0, 0);
            p.serverLevel().sendParticles(QUEEN_BLUE, t.getX(), t.getY() + 1, t.getZ(), 20, 0.4, 0.4, 0.4, 0);
            sound(p, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1F, 0.6F);
            return true;
        }
    }

    /** Koixea - Quake Slam: both fists into the ground - a shockwave that knocks up everyone near. */
    public static class QuakeSlam implements Skill {
        @Override public String getId() { return "quake_slam"; }
        @Override public int getCooldownTicks() { return 12 * 20; }
        @Override public int getKarmaCost() { return 18; }
        @Override public boolean use(ServerPlayer p) {
            ServerLevel l = p.serverLevel();
            for (int ring = 1; ring <= 3; ring++) {
                final int r = ring;
                ServerScheduler.later(r * 3, () -> {
                    for (int j = 0; j < 20 * r; j++) {
                        double a = j * Math.PI * 2 / (20 * r);
                        l.sendParticles(ParticleTypes.CLOUD, p.getX() + Math.cos(a) * r * 1.8, p.getY() + 0.1, p.getZ() + Math.sin(a) * r * 1.8, 1, 0, 0.05, 0, 0.01);
                    }
                });
            }
            for (LivingEntity e : around(p, p.position(), 6)) {
                hit(p, e, 8F, false);
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.8, 0)); e.hurtMarked = true;
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
            }
            sound(p, SoundEvents.GENERIC_EXPLODE, 0.8F, 0.6F);
            return true;
        }
    }

    /** Koixea - ¡Fuerza!: she and everyone with her get much stronger and tougher for 15 s. */
    public static class Fuerza implements Skill {
        @Override public String getId() { return "fuerza"; }
        @Override public int getCooldownTicks() { return 30 * 20; }
        @Override public int getKarmaCost() { return 22; }
        @Override public boolean use(ServerPlayer p) {
            List<LivingEntity> team = new java.util.ArrayList<>(allies(p, 10));
            if (!team.contains(p)) team.add(p);
            for (LivingEntity e : team) {
                effect(e, MobEffects.DAMAGE_BOOST, 300, 1);
                effect(e, MobEffects.DAMAGE_RESISTANCE, 300, 0);
                p.serverLevel().sendParticles(QUEEN_BLUE, e.getX(), e.getY() + 1, e.getZ(), 16, 0.4, 0.6, 0.4, 0);
            }
            say(p, "¡Fuerza! Majesty of Strength!", ChatFormatting.BLUE);
            sound(p, SoundEvents.RAVAGER_ROAR, 0.7F, 1.4F);
            return true;
        }
    }

    /** Koixea - Iron Embrace: she grabs whoever she looks at and throws them over her shoulder. */
    public static class IronEmbrace implements Skill {
        @Override public String getId() { return "iron_embrace"; }
        @Override public int getCooldownTicks() { return 10 * 20; }
        @Override public int getKarmaCost() { return 15; }
        @Override public boolean use(ServerPlayer p) {
            LivingEntity t = aim(p, 4.5);
            if (t == null) { p.displayClientMessage(Component.translatable("message.xenowarriors.no_target"), true); return false; }
            Vec3 back = p.getLookAngle().multiply(-1, 0, -1).normalize();
            tp(t, p.getX(), p.getY() + 1.8, p.getZ());
            t.setDeltaMovement(back.x * 1.6, 0.6, back.z * 1.6); t.hurtMarked = true;
            hit(p, t, 9F, false);
            effect(t, MobEffects.CONFUSION, 60, 0);
            ServerScheduler.later(14, () -> { if (t.isAlive()) { hit(p, t, 5F, false); p.serverLevel().sendParticles(ParticleTypes.CLOUD, t.getX(), t.getY(), t.getZ(), 10, 0.4, 0.1, 0.4, 0.02); } });
            sound(p, SoundEvents.PLAYER_ATTACK_STRONG, 1F, 0.7F);
            return true;
        }
    }

    /** Koixea - Queen's Roar (middle click): a roar with her fangs bared - everyone in front is blown back and staggered. */
    public static class QueensRoar implements Skill {
        @Override public String getId() { return "queens_roar"; }
        @Override public int getCooldownTicks() { return 4 * 20; }
        @Override public int getKarmaCost() { return 6; }
        @Override public boolean use(ServerPlayer p) {
            for (LivingEntity e : cone(p, 6)) { hit(p, e, 4F, false); push(e, p.position(), 2.0, 0.3); effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 3); }
            Vec3 f = p.getLookAngle();
            for (int k = 1; k <= 6; k++) p.serverLevel().sendParticles(QUEEN_BLUE, p.getX() + f.x * k, p.getEyeY() + f.y * k, p.getZ() + f.z * k, 8, 0.3 * k * 0.4, 0.3, 0.3 * k * 0.4, 0);
            sound(p, SoundEvents.RAVAGER_ROAR, 0.8F, 1.2F);
            return true;
        }
    }

    /** Ultimate - Majesty of Strength: she leaps high and comes down where she looks - a crater-shaking slam. */
    public static class MajestyOfStrength implements Skill {
        @Override public String getId() { return "majesty_of_strength"; }
        @Override public int getCooldownTicks() { return 80 * 20; }
        @Override public int getKarmaCost() { return 60; }
        @Override public boolean use(ServerPlayer p) {
            Vec3 c = lookSpot(p, 14);
            say(p, "MAJESTY OF STRENGTH!", ChatFormatting.BLUE);
            p.setDeltaMovement(0, 1.6, 0); p.hurtMarked = true;
            effect(p, MobEffects.DAMAGE_RESISTANCE, 60, 4);
            ServerLevel l = p.serverLevel();
            com.xenowarriors.skill.UltFx.nova(l, 0x3060FF, p.position(), 4);
            com.xenowarriors.skill.UltFx.aura(l, 0x3060FF, p, 1.6, 26);
            com.xenowarriors.skill.UltFx.circle(l, 0x3060FF, c, 7, 26);                 // (the spot she's picked)
            ServerScheduler.later(16, () -> {
                if (!p.isAlive()) return;
                tp(p, c.x, c.y + 6, c.z);
                p.setDeltaMovement(0, -3, 0); p.hurtMarked = true;
                p.fallDistance = 0;
            });
            ServerScheduler.later(24, () -> {
                if (!p.isAlive()) return;
                p.fallDistance = 0;
                l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.5, c.z, 1, 0, 0, 0, 0);
                for (int j = 0; j < 60; j++) { double a = j * Math.PI / 30; l.sendParticles(QUEEN_BLUE, c.x + Math.cos(a) * 5, c.y + 0.3, c.z + Math.sin(a) * 5, 2, 0.1, 0.2, 0.1, 0); }
                for (LivingEntity e : SpUtil.around(p, c, 7)) { hit(p, e, 36F, false); push(e, c, 2.4, 0.9); }
                com.xenowarriors.skill.UltFx.blast(l, 0x3060FF, c, 8);
                com.xenowarriors.skill.UltFx.nova(l, 0x80B0FF, c, 10);
                com.xenowarriors.skill.UltFx.spikesRound(l, 0x606878, c, 10, 7, 1.5);        // (the ground thrown up round the crater)
                com.xenowarriors.skill.UltFx.shake(l, 0x3060FF, c, 12);
                com.xenowarriors.compat.Effeks.play(l, com.xenowarriors.compat.Effeks.ROCK, c, 2.6F, 0F);
                l.playSound(null, net.minecraft.core.BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2F, 0.6F);
            });
            return true;
        }
    }

    // ================================================================== Demon Barry

    /** Barry - Twin Flurry: both daggers, six cuts in a breath on whoever he looks at. */
    public static class TwinFlurry implements Skill {
        @Override public String getId() { return "twin_flurry"; }
        @Override public int getCooldownTicks() { return 6 * 20; }
        @Override public int getKarmaCost() { return 12; }
        @Override public boolean use(ServerPlayer p) {
            LivingEntity t = aim(p, 5);
            if (t == null) { p.displayClientMessage(Component.translatable("message.xenowarriors.no_target"), true); return false; }
            for (int k = 0; k < 6; k++) {
                final int n = k;
                ServerScheduler.later(n * 3, () -> {
                    if (!p.isAlive() || !t.isAlive()) return;
                    p.swing(n % 2 == 0 ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND, true);
                    hit(p, t, 4F, false);
                    p.serverLevel().sendParticles(ParticleTypes.SWEEP_ATTACK, t.getX(), t.getY() + 1, t.getZ(), 1, 0, 0, 0, 0);
                    p.serverLevel().sendParticles(BLOOD, t.getX(), t.getY() + 1, t.getZ(), 6, 0.3, 0.3, 0.3, 0);
                    sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.6F);
                });
            }
            return true;
        }
    }

    /** Barry - Shadow Pounce: a demon's lunge through everyone in his path. */
    public static class ShadowPounce implements Skill {
        @Override public String getId() { return "shadow_pounce"; }
        @Override public int getCooldownTicks() { return 7 * 20; }
        @Override public int getKarmaCost() { return 12; }
        @Override public boolean use(ServerPlayer p) {
            dash(p, 1.5, 8, DEMON_GREEN, 9F, e -> effect(e, MobEffects.WITHER, 60, 0));
            sound(p, SoundEvents.PHANTOM_SWOOP, 1F, 1.2F);
            return true;
        }
    }

    /** Barry - Horn Charge: head down, horns first - whoever he hits is thrown into the air. */
    public static class HornCharge implements Skill {
        @Override public String getId() { return "horn_charge"; }
        @Override public int getCooldownTicks() { return 10 * 20; }
        @Override public int getKarmaCost() { return 15; }
        @Override public boolean use(ServerPlayer p) {
            dash(p, 1.2, 10, BLOOD, 7F, e -> { e.setDeltaMovement(e.getDeltaMovement().add(0, 1.0, 0)); e.hurtMarked = true; effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 2); });
            sound(p, SoundEvents.RAVAGER_ATTACK, 1F, 1.1F);
            return true;
        }
    }

    /** Barry - Blood Frenzy: his demon blood boils - stronger, faster, and healing as he fights (12 s). */
    public static class BloodFrenzy implements Skill {
        @Override public String getId() { return "blood_frenzy"; }
        @Override public int getCooldownTicks() { return 28 * 20; }
        @Override public int getKarmaCost() { return 22; }
        @Override public boolean use(ServerPlayer p) {
            effect(p, MobEffects.DAMAGE_BOOST, 240, 1);
            effect(p, MobEffects.MOVEMENT_SPEED, 240, 1);
            effect(p, MobEffects.REGENERATION, 240, 1);
            for (int k = 0; k < 24; k++) ServerScheduler.later(k * 10, () -> { if (p.isAlive()) p.serverLevel().sendParticles(BLOOD, p.getX(), p.getY() + 1, p.getZ(), 4, 0.4, 0.6, 0.4, 0); });
            say(p, "...Don't hold back.", ChatFormatting.DARK_RED);
            sound(p, SoundEvents.WITHER_AMBIENT, 0.5F, 1.4F);
            return true;
        }
    }

    /** Barry - Dagger Throw (middle click): one dagger flung straight ahead - it hits the first foe in line. */
    public static class DaggerThrow implements Skill {
        @Override public String getId() { return "dagger_throw"; }
        @Override public int getCooldownTicks() { return 3 * 20; }
        @Override public int getKarmaCost() { return 5; }
        @Override public boolean use(ServerPlayer p) {
            LivingEntity t = aim(p, 16);
            Vec3 a = p.getEyePosition(), b = t != null ? t.position().add(0, t.getBbHeight() * 0.6, 0) : a.add(p.getLookAngle().scale(16));
            for (int k = 0; k <= 20; k++) { Vec3 q = a.lerp(b, k / 20.0); p.serverLevel().sendParticles(ParticleTypes.CRIT, q.x, q.y, q.z, 1, 0, 0, 0, 0); }
            if (t != null) { hit(p, t, 7F, false); p.serverLevel().sendParticles(BLOOD, b.x, b.y, b.z, 8, 0.2, 0.2, 0.2, 0); }
            p.swing(net.minecraft.world.InteractionHand.OFF_HAND, true);
            sound(p, SoundEvents.TRIDENT_THROW, 1F, 1.5F);
            return true;
        }
    }

    /** Ultimate - Demon Unbound: the demon takes over for 8 s - much stronger and faster, cutting everyone round him again and again. */
    public static class DemonUnbound implements Skill {
        @Override public String getId() { return "demon_unbound"; }
        @Override public int getCooldownTicks() { return 80 * 20; }
        @Override public int getKarmaCost() { return 60; }
        @Override public boolean use(ServerPlayer p) {
            say(p, "Let it out... DEMON UNBOUND!", ChatFormatting.DARK_RED);
            com.xenowarriors.skill.UltFx.aura(p.serverLevel(), 0x40D060, p, 1.5, 164);
            com.xenowarriors.skill.UltFx.nova(p.serverLevel(), 0xC01828, p.position(), 6);
            com.xenowarriors.skill.UltFx.finishLater(p, 162, 0xC01828, 6, 14F);
            effect(p, MobEffects.DAMAGE_BOOST, 160, 2);
            effect(p, MobEffects.MOVEMENT_SPEED, 160, 2);
            effect(p, MobEffects.DAMAGE_RESISTANCE, 160, 1);
            ServerLevel l = p.serverLevel();
            for (int k = 0; k < 16; k++) {
                final int n = k;
                ServerScheduler.later(n * 10, () -> {
                    if (!p.isAlive()) return;
                    p.swing(n % 2 == 0 ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND, true);
                    for (int j = 0; j < 2; j++) { double a = Math.toRadians(p.getYRot()) + n * 2.1 + j * Math.PI; com.xenowarriors.skill.UltFx.slash(l, j == 0 ? 0xE02030 : 0x40D060, p.position().add(0, 1, 0), new Vec3(Math.cos(a), 0, Math.sin(a)), n % 2 == 0 ? 0.5 : -0.5, 3.6, 10); }
                    for (LivingEntity e : around(p, p.position(), 4)) { hit(p, e, 6F, false); }
                    l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 0.8F);
                });
            }
            return true;
        }
    }
}
