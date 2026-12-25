package com.xenowarriors.you;

import com.xenowarriors.ka.Element;
import com.xenowarriors.ka.Elements;
import com.xenowarriors.skill.ServerScheduler;
import com.xenowarriors.skill.Skill;
import com.xenowarriors.skill.SkillEvents;
import com.xenowarriors.skill.SkillTargeting;
import com.xenowarriors.skill.sp.SpUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/** The skills You characters learn: the starter kit everyone gets, their element's skills, and their race's. */
public final class YouSkillSet {
    private YouSkillSet() {}

    static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F), size);
    }

    static boolean noTarget(ServerPlayer p) { p.displayClientMessage(Component.translatable("message.xenowarriors.no_target"), true); return false; }

    // ------------------------------------------------------------------ starter kit

    /**
     * Karma Strike: a dash that cuts through whoever's in the way - further each ability tier. From tier 2 it's Karma
     * Strike Barrage: locked on to someone, you dash at them again and again from every side (more dashes the higher
     * the tier); with no one locked on, the plain dash.
     */
    public static final class KarmaStrike implements Skill {
        public static final int BARRAGE_TIER = 2;
        /** (Tests) barrage dashes. */
        public static int barrageDashes;
        @Override public String getId() { return "you_strike"; }
        @Override public int getCooldownTicks() { return 7 * 20; }
        @Override public int getKarmaCost() { return 15; }
        static int tier(ServerPlayer p) { return com.xenowarriors.skill.SkillLevels.of(p, "you_strike")[0]; }
        /** How long the dash is (ticks at 1.3 blocks a tick): 6, and one more every tier - about 8 blocks at tier 1, 20 at tier 10. */
        public static int dashTicks(int tier) { return 6 + Math.max(0, tier - 1); }
        public static int barrageHits(int tier) { return 3 + tier / 2; }
        @Override public Component getName(int tier) { return tier >= BARRAGE_TIER ? Component.literal("Karma Strike Barrage") : getName(); }
        @Override public String iconId(int tier) { return tier >= BARRAGE_TIER ? "you_strike_barrage" : getId(); }
        @Override public boolean use(ServerPlayer p) {
            int rgb = You.color(p) & 0xFFFFFF, tier = tier(p);
            LivingEntity t = tier >= BARRAGE_TIER ? com.xenowarriors.toggle.Passives.locked(p, 12 + tier * 1.5) : null;
            if (t != null && t.isAlive()) return barrage(p, t, tier, rgb);
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1F, 1.1F);
            SpUtil.dash(p, 1.3, dashTicks(tier), dust(rgb, 1.2F), e -> {
                e.hurt(p.damageSources().playerAttack(p), 7F);
                slash(p.serverLevel(), rgb, e.position().add(0, e.getBbHeight() * 0.55, 0).subtract(p.getLookAngle().scale(1.2)), p.getLookAngle(), 0.4, 1.8F, 10);
                e.setDeltaMovement(p.getLookAngle().scale(0.8).add(0, 0.3, 0)); e.hurtMarked = true;
            });
            return true;
        }

        /** Dash after dash at who you're locked on to: from where you are, then from all round them, cutting through each time. */
        static boolean barrage(ServerPlayer p, LivingEntity t, int tier, int rgb) {
            int n = barrageHits(tier);
            ServerLevel l = p.serverLevel();
            double side = p.getRandom().nextDouble() * Math.PI * 2;
            for (int i = 0; i < n; i++) {
                final int k = i;
                ServerScheduler.later(i * 4, () -> {
                    if (!p.isAlive() || !t.isAlive() || t.level() != p.level() || t.distanceTo(p) > 30) return;
                    Vec3 c = t.position();
                    if (k > 0) {                                                      // (round to another side of them - if there's room there)
                        double a = side + k * 2.4;
                        Vec3 from = c.add(Math.cos(a) * 3.2, 0, Math.sin(a) * 3.2);
                        var box = p.getBoundingBox().move(from.subtract(p.position()));
                        if (l.noCollision(p, box) && !l.noCollision(p, box.move(0, -1, 0)) && p.hasLineOfSight(t)) {
                            float yaw = (float) Math.toDegrees(Math.atan2(-(c.x - from.x), c.z - from.z));
                            p.connection.teleport(from.x, from.y, from.z, yaw, p.getXRot());
                        }
                    }
                    Vec3 dir = c.add(0, t.getBbHeight() * 0.5, 0).subtract(p.getEyePosition()).normalize();
                    Vec3 start = p.position();
                    for (int q = 0; q <= 4; q++) { Vec3 at = start.add(dir.scale(q * 1.1)); l.sendParticles(dust(rgb, 1.3F), at.x, at.y + 1, at.z, 1, 0.1, 0.1, 0.1, 0); }
                    slash(l, rgb, t.position().add(0, t.getBbHeight() * 0.55, 0).subtract(dir.scale(1.2)), dir, k % 2 == 0 ? 0.55 : -0.55, 1.9F, 9);   // (a cut across them each time, one way and then the other)
                    if (k == n - 1) com.xenowarriors.network.ElementFxPacket.coloured(l, com.xenowarriors.network.ElementFxPacket.BLAST, rgb, null, t.position(), Vec3.ZERO, 2.2F, 14);
                    p.setDeltaMovement(dir.scale(1.4)); p.hurtMarked = true; p.fallDistance = 0;
                    t.invulnerableTime = 0;
                    t.hurt(p.damageSources().playerAttack(p), 5F);
                    t.setDeltaMovement(dir.scale(0.3).add(0, 0.15, 0)); t.hurtMarked = true;
                    l.sendParticles(ParticleTypes.SWEEP_ATTACK, t.getX(), t.getY() + 1, t.getZ(), 1, 0, 0, 0, 0);
                    l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.2F + k * 0.05F);
                    barrageDashes++;
                });
            }
            ServerScheduler.later(n * 4 + 2, () -> { if (p.isAlive()) { p.setDeltaMovement(p.getDeltaMovement().scale(0.2)); p.hurtMarked = true; } });
            p.getPersistentData().putLong(SkillEvents.ULT_UNTIL, l.getGameTime() + n * 4L);   // (untouchable while it's going)
            return true;
        }
    }

    /** A crescent of light cut across something, facing dir. */
    static void slash(ServerLevel l, int rgb, Vec3 at, Vec3 dir, double tilt, float size, int life) {
        com.xenowarriors.network.ElementFxPacket.coloured(l, com.xenowarriors.network.ElementFxPacket.SLASH, rgb, null, at, new Vec3(dir.x, tilt, dir.z), size, life);
    }

    /** Focus: steady yourself - cleanse, then regenerate for 8 seconds. */
    public static final class Focus implements Skill {
        @Override public String getId() { return "you_focus"; }
        @Override public int getCooldownTicks() { return 35 * 20; }
        @Override public int getKarmaCost() { return 25; }
        @Override public boolean use(ServerPlayer p) {
            p.removeEffect(MobEffects.POISON); p.removeEffect(MobEffects.WITHER); p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN); p.removeEffect(MobEffects.WEAKNESS);
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
            p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 12, 0.5, 0.6, 0.5, 0.02);
            com.xenowarriors.network.ElementFxPacket.coloured(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.CIRCLE, You.color(p) & 0xFFFFFF, p, p.position(), Vec3.ZERO, 1.6F, 40);
            com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_CHARGE, 14);
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1F, 1.2F);
            return true;
        }
    }

    /** Burst Step: a quick sidestep in the direction you're moving - untouchable for a moment. */
    public static final class BurstStep implements Skill {
        @Override public String getId() { return "you_step"; }
        @Override public int getCooldownTicks() { return 8 * 20; }
        @Override public int getKarmaCost() { return 10; }
        @Override public boolean use(ServerPlayer p) {
            Vec3 v = p.getDeltaMovement().multiply(1, 0, 1);
            Vec3 dir = v.lengthSqr() < 0.002 ? p.getLookAngle().multiply(-1, 0, -1).normalize() : v.normalize();
            p.setDeltaMovement(dir.scale(1.4).add(0, 0.25, 0)); p.hurtMarked = true;
            p.getPersistentData().putLong(SkillEvents.ULT_UNTIL, p.level().getGameTime() + 14);
            p.serverLevel().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.2, p.getZ(), 10, 0.3, 0.05, 0.3, 0.05);
            com.xenowarriors.network.ElementFxPacket.coloured(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.NOVA, You.color(p) & 0xFFFFFF, null, p.position(), Vec3.ZERO, 1.8F, 9);   // (kicked off the ground)
            p.level().playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.5F, 1.9F);
            return true;
        }
    }

    // ------------------------------------------------------------------ element skills

    /** Bolt: your element, cast at what you're looking at. */
    public static final class Bolt implements Skill {
        private final Element el;
        private final boolean second;
        public Bolt(Element el) { this(el, false); }
        /** second: the second element's (from an Element Crystal) - its own skill. */
        public Bolt(Element el, boolean second) { this.el = el; this.second = second; }
        @Override public String getId() { return second ? "you_bolt2" : "you_bolt"; }
        @Override public Component getName() { return Component.literal(el.title() + " Bolt"); }
        @Override public int getCooldownTicks() { return 7 * 20; }
        @Override public int getKarmaCost() { return el.karma; }
        @Override public int clashColor() { return Elements.blast(el) ? el.color : -1; }
        @Override public boolean use(ServerPlayer p) {
            LivingEntity t = SkillTargeting.aimed(p, 20, 12);
            if (t == null) return noTarget(p);
            Element cast = second ? el : YouElements.boltElement(p, el);
            Vec3 from = p.getEyePosition().add(p.getLookAngle().scale(0.8)).subtract(0, 0.35, 0), to = t.position().add(0, t.getBbHeight() * 0.5, 0);
            if (cast != Element.FIRE) com.xenowarriors.network.ElementFxPacket.to(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.BEAM, cast, from, to.subtract(from), 0.2F, 10);   // (Fire's is a fireball that flies)
            if (cast == Element.EARTH || cast == Element.ICE || cast == Element.CRYSTAL || cast == Element.PLANT || cast == Element.METAL)   // (the solid ones burst out of the ground on the way)
                com.xenowarriors.network.ElementFxPacket.to(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.SPIKES, cast, p.position().add(p.getLookAngle().multiply(1.4, 0, 1.4)), t.position().subtract(p.position()).multiply(1, 0, 1), 0.9F, 34);
            else ServerScheduler.later(3, () -> com.xenowarriors.network.ElementFxPacket.at(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.BLAST, cast, t.position(), 1.6F, 12));
            Elements.castFrom(p, t, cast);   // (the wheel can switch the first Bolt to your second element)
            return true;
        }
    }

    /** Wave: your element at everyone around you. */
    public static final class Wave implements Skill {
        private final Element el;
        private final boolean second;
        public Wave(Element el) { this(el, false); }
        public Wave(Element el, boolean second) { this.el = el; this.second = second; }
        @Override public String getId() { return second ? "you_wave2" : "you_wave"; }
        @Override public Component getName() { return Component.literal(el.title() + " Wave"); }
        @Override public int getCooldownTicks() { return 24 * 20; }
        @Override public int getKarmaCost() { return el.karma * 2; }
        @Override public boolean use(ServerPlayer p) {
            List<LivingEntity> around = SpUtil.around(p, p.position(), 6);
            if (around.isEmpty()) return noTarget(p);
            ServerLevel l = p.serverLevel();
            com.xenowarriors.network.ElementFxPacket.at(l, com.xenowarriors.network.ElementFxPacket.NOVA, el, p.position(), 6F, 16);
            YouElementSkills.impact(l, el, p.position(), 2.5F);
            l.sendParticles(YouElementSkills.spark(el), p.getX(), p.getY() + 1, p.getZ(), 14, 2.5, 0.6, 2.5, 0.02);
            l.playSound(null, p.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1F, 0.9F);
            for (LivingEntity t : around) { Elements.castFrom(p, t, el); if (around.size() <= 8) com.xenowarriors.network.ElementFxPacket.at(l, com.xenowarriors.network.ElementFxPacket.PILLAR, el, t.position(), 0.6F, 16); }
            return true;
        }
    }

    /**
     * Storm (ultimate): a storm cloud of your element gathers over you and churns for two seconds; three times it
     * strikes down - a bolt of your element from the cloud onto each enemy under it, each wave reaching wider. (It
     * used to be three bursts round you.)
     */
    public static final class Storm implements Skill {
        private final Element el; private final float scale;
        public Storm(Element el, float scale) { this.el = el; this.scale = scale; }
        @Override public String getId() { return "you_storm"; }
        @Override public float baseDamage() { return 3 * 10F * scale; }
        @Override public Component getName() { return Component.literal(el.title() + " Storm"); }
        @Override public int getCooldownTicks() { return 90 * 20; }
        @Override public int getKarmaCost() { return 60; }
        @Override public boolean use(ServerPlayer p) {
            ServerLevel l = p.serverLevel();
            p.getPersistentData().putLong(SkillEvents.ULT_UNTIL, l.getGameTime() + 50);
            l.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.6F, 1.6F);
            double top = 7;
            double wide = (5 + 2 * 2.5) * scale;
            com.xenowarriors.network.ElementFxPacket.on(l, com.xenowarriors.network.ElementFxPacket.CIRCLE, el, p, (float) wide, 50);
            for (int t = 0; t < 44; t += 2) {                                       // the cloud: churning over you
                int tt = t;
                ServerScheduler.later(t, () -> {
                    if (!p.isAlive()) return;
                    double cr = Math.min(wide, 2 + tt * 0.4);
                    for (int k = 0; k < 14; k++) {
                        double a = tt * 0.15 + k * Math.PI / 7, rr = cr * (0.35 + (k % 3) * 0.3);
                        l.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX() + Math.cos(a) * rr, p.getY() + top, p.getZ() + Math.sin(a) * rr, 1, 0.3, 0.15, 0.3, 0);
                        if (k % 4 == 0) l.sendParticles(dust(el.color, 2.4F), p.getX() + Math.cos(-a) * rr, p.getY() + top - 0.3, p.getZ() + Math.sin(-a) * rr, 1, 0.3, 0.1, 0.3, 0);
                    }
                    if (tt % 10 == 0) l.playSound(null, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.25F, 1.6F);
                });
            }
            for (int i = 0; i < 3; i++) {
                double r = (5 + i * 2.5) * scale; int at = 6 + i * 15;
                ServerScheduler.later(at, () -> {
                    if (!p.isAlive()) return;
                    l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.7F, 1.5F);
                    for (LivingEntity t : SpUtil.around(p, p.position(), r)) {
                        l.sendParticles(ParticleTypes.FLASH, t.getX(), t.getY() + 0.5, t.getZ(), 1, 0, 0, 0, 0);
                        Vec3 sky = new Vec3(t.getX() + p.getRandom().nextDouble() - 0.5, p.getY() + top, t.getZ() + p.getRandom().nextDouble() - 0.5);
                        com.xenowarriors.network.ElementFxPacket.to(l, com.xenowarriors.network.ElementFxPacket.BEAM, el, sky, t.position().subtract(sky), 0.35F, 9);
                        com.xenowarriors.network.ElementFxPacket.at(l, com.xenowarriors.network.ElementFxPacket.BLAST, el, t.position(), 2.6F, 15);
                        YouElementSkills.impact(l, el, t.position(), 2.5F);
                        if (el == Element.LIGHTNING) {
                            var bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(l);
                            if (bolt != null) { bolt.moveTo(t.position()); bolt.setVisualOnly(true); l.addFreshEntity(bolt); }
                        }
                        Elements.castFrom(p, t, el); t.hurt(p.damageSources().playerAttack(p), 10F * scale);   // (2.5x, Dec 2026: it felt weak)
                    }
                });
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ race skills

    /** Fox Kin: the Kitsune attack, tier I-III (harder and harder hitting). */
    public static final class KitsuneTier extends com.xenowarriors.skill.mikiko.KitsuneSkill {
        private final int tier;
        public KitsuneTier(int tier) { this.tier = tier; }
        @Override protected float power() { return tier == 3 ? 2.2F : tier == 2 ? 1.5F : 1F; }
        @Override public String getId() { return "kitsune"; }
        @Override public Component getName() { return Component.literal("Kitsune " + "I".repeat(tier)); }
        @Override public int getKarmaCost() { return 30 + tier * 5; }
    }

    /**
     * Fox Kin's Kitsune IV: a skill of its own (Kitsune I-III replace each other as you level). It hits far harder,
     * and whoever it hits can't move for 3 seconds.
     */
    public static final class KitsuneFinal extends com.xenowarriors.skill.mikiko.KitsuneSkill {
        public static final int LEVEL = 75, HOLD = 60;
        /** (Tests) targets held. */
        public static int held;
        @Override protected float power() { return 3.6F; }
        @Override public String getId() { return "kitsune4"; }
        @Override public Component getName() { return Component.literal("Kitsune IV"); }
        @Override public int getKarmaCost() { return 60; }
        @Override public int getCooldownTicks() { return 30 * 20; }
        @Override public boolean use(ServerPlayer p) {
            LivingEntity target = com.xenowarriors.skill.SkillTargeting.aimed(p, 22, 10);
            boolean ok = super.use(p);
            if (!ok || target == null) return ok;
            held++;
            // can't move for 3 seconds, from the first hit (held in place through the finisher too)
            net.minecraft.world.phys.Vec3[] at = {null};
            for (int t = 6; t < 6 + HOLD; t++) {
                int tt = t;
                com.xenowarriors.skill.ServerScheduler.later(t, () -> {
                    if (!target.isAlive()) return;
                    if (at[0] == null) at[0] = target.position();
                    com.xenowarriors.skill.Rooting.hold(target, at[0]);
                    if (tt % 6 == 0) p.serverLevel().sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1F, 0.55F, 0.1F), 1.2F),
                            target.getX(), target.getY() + 0.1, target.getZ(), 6, target.getBbWidth() * 0.6, 0.05, target.getBbWidth() * 0.6, 0);
                });
            }
            return true;
        }
    }

    /** Skylander: Lunar or Solar form - 30 seconds of power, strongest at the matching time of day. */
    public static final class SkyForm implements Skill {
        private final boolean lunar;
        public SkyForm(boolean lunar) { this.lunar = lunar; }
        @Override public String getId() { return lunar ? "you_lunar" : "you_solar"; }
        @Override public int getCooldownTicks() { return 60 * 20; }
        @Override public int getKarmaCost() { return 30; }
        @Override public boolean use(ServerPlayer p) {
            boolean night = p.level().isNight();
            boolean strong = lunar == night;
            int amp = strong ? 1 : 0, len = strong ? 600 : 400;
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, len, amp));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, len, amp));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, len, 0));
            if (strong) p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, len, 0));
            YouRaces.form(p, lunar ? "lunar" : "solar", len);
            Element sky = lunar ? Element.MOON : Element.FIRE;
            com.xenowarriors.network.ElementFxPacket.on(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.AVATAR, sky, p, 0.9F, 60);
            com.xenowarriors.network.ElementFxPacket.at(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.PILLAR, sky, p.position(), 1.1F, 26);
            com.xenowarriors.network.ElementFxPacket.at(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.NOVA, sky, p.position(), 4F, 16);
            if (strong) YouAngel.formUsed(p, lunar);                                // (path mastery: the form at its own time of day)
            p.serverLevel().sendParticles(lunar ? ParticleTypes.END_ROD : ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 40, 0.6, 0.8, 0.6, 0.03);
            p.level().playSound(null, p.blockPosition(), lunar ? SoundEvents.BEACON_POWER_SELECT : SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1F, lunar ? 1.4F : 0.8F);
            p.displayClientMessage(Component.literal(strong ? (lunar ? "The moon is with you." : "The sun is with you.") : (lunar ? "Lunar form - stronger at night." : "Solar form - stronger by day.")), true);
            return true;
        }
    }

    /** Seedling: roots burst up and hold everyone nearby for 3 seconds. */
    public static final class RootSnare implements Skill {
        @Override public String getId() { return "you_roots"; }
        @Override public int getCooldownTicks() { return 20 * 20; }
        @Override public int getKarmaCost() { return 20; }
        @Override public boolean use(ServerPlayer p) {
            List<LivingEntity> around = SpUtil.around(p, p.position(), 5);
            if (around.isEmpty()) return noTarget(p);
            ServerLevel l = p.serverLevel();
            l.playSound(null, p.blockPosition(), SoundEvents.GRASS_BREAK, SoundSource.PLAYERS, 1F, 0.6F);
            for (LivingEntity t : around) {
                Vec3 at = t.position();
                t.hurt(p.damageSources().playerAttack(p), 3F);
                com.xenowarriors.network.ElementFxPacket.at(l, com.xenowarriors.network.ElementFxPacket.CIRCLE, Element.PLANT, at, 1.2F, 60);
                com.xenowarriors.network.ElementFxPacket.to(l, com.xenowarriors.network.ElementFxPacket.SPIKES, Element.PLANT, p.position(), at.subtract(p.position()).multiply(1, 0, 1).add(0.01, 0, 0), 0.8F, 34);
                for (int i = 0; i < 60; i += 2) ServerScheduler.later(i, () -> { if (t.isAlive()) { com.xenowarriors.skill.Rooting.hold(t, at);
                    l.sendParticles(ParticleTypes.COMPOSTER, at.x, at.y + 0.3, at.z, 2, 0.3, 0.2, 0.3, 0); } });
            }
            return true;
        }
    }

    /** Seedling: Bloom - heal yourself and allies around you, more in sunlight. */
    public static final class Bloom implements Skill {
        @Override public String getId() { return "you_bloom"; }
        @Override public int getCooldownTicks() { return 40 * 20; }
        @Override public int getKarmaCost() { return 30; }
        @Override public boolean use(ServerPlayer p) {
            boolean sun = p.level().isDay() && p.level().canSeeSky(p.blockPosition());
            float amt = sun ? 10F : 6F;
            p.heal(amt);
            for (ServerPlayer o : p.serverLevel().players()) if (o != p && o.distanceTo(p) < 8 && com.xenowarriors.party.Parties.sameParty(p, o)) o.heal(amt);
            com.xenowarriors.network.ElementFxPacket.at(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.NOVA, Element.PLANT, p.position(), 8F, 24);
            com.xenowarriors.network.ElementFxPacket.on(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.CIRCLE, Element.PLANT, p, 3F, 40);
            p.serverLevel().sendParticles(ParticleTypes.CHERRY_LEAVES, p.getX(), p.getY() + 1, p.getZ(), 40, 1.5, 0.8, 1.5, 0.02);
            p.level().playSound(null, p.blockPosition(), SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.PLAYERS, 1F, 1F);
            return true;
        }
    }

    /** Angel: Divine Light - a pillar of light on your target and everything near it. */
    public static final class DivineLight implements Skill {
        @Override public String getId() { return "you_light"; }
        @Override public int getCooldownTicks() { return 12 * 20; }
        @Override public int getKarmaCost() { return 25; }
        @Override public boolean use(ServerPlayer p) {
            LivingEntity t = SkillTargeting.aimed(p, 24, 12);
            if (t == null) return noTarget(p);
            ServerLevel l = p.serverLevel();
            Vec3 at = t.position();
            for (int y = 0; y < 12; y += 2) l.sendParticles(ParticleTypes.END_ROD, at.x, at.y + y, at.z, 3, 0.4, 0.4, 0.4, 0);
            com.xenowarriors.network.ElementFxPacket.to(l, com.xenowarriors.network.ElementFxPacket.BEAM, Element.LIGHT, at.add(0, 16, 0), new Vec3(0, -16, 0), 0.9F, 18);
            com.xenowarriors.network.ElementFxPacket.at(l, com.xenowarriors.network.ElementFxPacket.BLAST, Element.LIGHT, at, 3F, 18);
            YouElementSkills.impact(l, Element.LIGHT, at, 3F);
            l.playSound(null, t.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.5F, 1.8F);
            for (LivingEntity o : SpUtil.around(p, at, 3)) { o.hurt(p.damageSources().playerAttack(p), 12F); o.setSecondsOnFire(3); }
            return true;
        }
    }

    /** You race: Scan - everything around you glows, and the weakest is marked. */
    public static final class Scan implements Skill {
        @Override public String getId() { return "you_scan"; }
        @Override public int getCooldownTicks() { return 20 * 20; }
        @Override public int getKarmaCost() { return 10; }
        @Override public boolean use(ServerPlayer p) {
            List<LivingEntity> around = SpUtil.around(p, p.position(), 24);
            if (around.isEmpty()) return noTarget(p);
            for (LivingEntity t : around) t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
            com.xenowarriors.network.ElementFxPacket.coloured(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.NOVA, You.color(p) & 0xFFFFFF, null, p.position(), Vec3.ZERO, 24F, 30);   // (the scan going out)
            p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.6F);
            p.displayClientMessage(Component.literal(around.size() + " signatures found"), true);
            return true;
        }
    }

    /** You race: Suppress - weakens and slows the target (what the capture will one day finish). */
    public static final class Suppress implements Skill {
        @Override public String getId() { return "you_suppress"; }
        @Override public int getCooldownTicks() { return 18 * 20; }
        @Override public int getKarmaCost() { return 20; }
        @Override public boolean use(ServerPlayer p) {
            LivingEntity t = SkillTargeting.aimed(p, 20, 12);
            if (t == null) return noTarget(p);
            t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
            t.hurt(p.damageSources().playerAttack(p), 4F);
            com.xenowarriors.network.ElementFxPacket.coloured(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.CIRCLE, 0xC8A0FF, t, t.position(), Vec3.ZERO, 1.3F, 60);
            com.xenowarriors.network.ElementFxPacket.coloured(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.PILLAR, 0xC8A0FF, null, t.position(), Vec3.ZERO, 0.7F, 18);
            p.level().playSound(null, t.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1F, 0.7F);
            return true;
        }
    }

    /** Human: Second Wind - when you're low, a burst of health and speed. */
    public static final class SecondWind implements Skill {
        @Override public String getId() { return "you_second_wind"; }
        @Override public int getCooldownTicks() { return 50 * 20; }
        @Override public int getKarmaCost() { return 20; }
        @Override public boolean use(ServerPlayer p) {
            boolean low = p.getHealth() <= p.getMaxHealth() * 0.4F;
            p.heal(low ? p.getMaxHealth() * 0.35F : 4F);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, low ? 1 : 0));
            com.xenowarriors.network.ElementFxPacket.coloured(p.serverLevel(), com.xenowarriors.network.ElementFxPacket.AVATAR, 0x70FF90, p, p.position(), Vec3.ZERO, 0.85F, low ? 40 : 18);
            p.serverLevel().sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.2, p.getZ(), low ? 12 : 4, 0.4, 0.3, 0.4, 0);
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, low ? 1.4F : 1.8F);
            return true;
        }
    }
}
