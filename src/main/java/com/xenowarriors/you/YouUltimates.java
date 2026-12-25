package com.xenowarriors.you;

import com.xenowarriors.ka.Element;
import com.xenowarriors.ka.Elements;
import com.xenowarriors.network.ElementFxPacket;
import com.xenowarriors.skill.ServerScheduler;
import com.xenowarriors.skill.Skill;
import com.xenowarriors.skill.SkillEvents;
import com.xenowarriors.skill.sp.SpUtil;
import net.minecraft.core.BlockPos;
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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * More ultimates for made characters - all of their element, picked for the ultimate slot in Character Customization >
 * Skills once their level is reached. The later the level, the harder they hit (on one target, before DragonMineZ and
 * race scaling; 2.5x what they were, Dec 2026 - they felt weak: Storm ~60, Meteor ~150, Prison ~225, Dragon ~350, Avatar ~450+, Cataclysm ~625).
 * Each does what it's called (Dec 2026 - most of them were a splash with particles):
 * <ul>
 * <li>Meteor Fall (Lv 25): four meteors of your element streak down at a slant where you aim, trailing fire and smoke -
 * each one blasts the ground (debris) and knocks them away - then a fifth, bigger one.</li>
 * <li>Element Prison (Lv 40): a dome of your element closes over where you aim - whoever's inside can't get out (its
 * wall throws them back), they're dragged to its heart and hurt for four seconds while it shrinks round them, then it
 * collapses on them.</li>
 * <li>Element Dragon (Lv 60): a serpent of your element - a long body trailing its head - weaves through the enemies
 * around you (five passes, shared between them), knocking each aside, then coils and bursts.</li>
 * <li>Avatar (Lv 80): you become your element for 12 seconds - it swirls round your body, you're quicker, your hits
 * carry its touch, you take far less damage; every second it lashes out at the enemies near you, and it ends in a
 * great burst.</li>
 * <li>Cataclysm (Lv 100): you rise and gather your element for three seconds - it streams in to you - then let it out
 * in a ring that sweeps 30 blocks, and a pillar of it bursts up under everyone the ring hit.</li>
 * </ul>
 */
public final class YouUltimates {
    private YouUltimates() {}

    public static final int METEOR = 25, PRISON = 40, DRAGON = 60, AVATAR = 80, CATACLYSM = 100;

    private static void shield(ServerPlayer p, int ticks) {
        p.getPersistentData().putLong(SkillEvents.ULT_UNTIL, p.level().getGameTime() + ticks);
    }

    // ------------------------------------------------------------------ Meteor Fall

    public static final class Meteor implements Skill {
        public static final float HIT = 25F, LAST = 50F;
        private final Element el;
        public Meteor(Element el) { this.el = el; }
        @Override public String getId() { return "you_ult_meteor"; }
        @Override public Component getName() { return Component.literal(el.title() + " Meteor Fall"); }
        @Override public int getCooldownTicks() { return 90 * 20; }
        @Override public int getKarmaCost() { return 60; }
        @Override public float baseDamage() { return 4 * HIT + LAST; }
        @Override public boolean use(ServerPlayer p) {
            ServerLevel l = p.serverLevel();
            Vec3 at = YouElementSkills.aimPoint(p);
            if (at.distanceTo(p.position()) > 28) return YouSkillSet.noTarget(p);
            shield(p, 60);
            ElementFxPacket.at(l, ElementFxPacket.CIRCLE, el, at, 6.5F, 62);              // (the mark they all fall on)
            com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_RAISE, 40);
            l.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5F, 1.7F);
            double side = p.getRandom().nextDouble() * Math.PI * 2;                  // (they all come in from one side of the sky)
            for (int m = 0; m < 5; m++) {
                final boolean last = m == 4;
                final Vec3 hit = last ? at : at.add((p.getRandom().nextDouble() - 0.5) * 7, 0, (p.getRandom().nextDouble() - 0.5) * 7);
                final Vec3 from = hit.add(Math.cos(side) * 9, 16, Math.sin(side) * 9);
                int start = 8 + m * 9;
                ServerScheduler.later(start, () -> ElementFxPacket.to(l, ElementFxPacket.METEOR, el, from, hit, last ? 1.9F : 1F, 9));   // it streaks down at a slant, burning
                for (int f = 2; f <= 8; f += 3) {
                    final double k = f / 8.0;
                    ServerScheduler.later(start + f, () -> {
                        Vec3 now = from.add(hit.subtract(from).scale(k));
                        l.sendParticles(ParticleTypes.LARGE_SMOKE, now.x, now.y, now.z, last ? 8 : 4, 0.4, 0.4, 0.4, 0.01);
                        l.sendParticles(YouElementSkills.spark(el), now.x, now.y, now.z, 4, 0.3, 0.3, 0.3, 0.02);
                    });
                }
                ServerScheduler.later(start + 9, () -> {
                    double r = last ? 6 : 3;
                    ElementFxPacket.at(l, ElementFxPacket.BLAST, el, hit, (float) r, last ? 24 : 16);
                    YouElementSkills.impact(l, el, hit, last ? 6F : 3F);
                    l.sendParticles(ParticleTypes.EXPLOSION, hit.x, hit.y + 0.5, hit.z, last ? 4 : 1, r * 0.3, 0.3, r * 0.3, 0);
                    BlockPos g = BlockPos.containing(hit.x, hit.y - 0.5, hit.z);         // the ground it hits: debris and dust
                    var gs = l.getBlockState(g).isAir() ? net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState() : l.getBlockState(g);
                    l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, gs), hit.x, hit.y + 0.4, hit.z, last ? 80 : 35, r * 0.3, 0.5, r * 0.3, 0.35);
                    l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, hit.x, hit.y + 0.5, hit.z, last ? 14 : 6, r * 0.3, 0.2, r * 0.3, 0.02);
                    l.playSound(null, BlockPos.containing(hit), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, last ? 1.2F : 0.7F, last ? 0.8F : 1.3F);
                    l.playSound(null, BlockPos.containing(hit), YouElementSkills.sound(el), SoundSource.PLAYERS, 1F, 0.8F);
                    for (LivingEntity t : SpUtil.around(p, hit, r)) {
                        Elements.strike(p, t, last ? LAST : HIT);
                        Elements.status(p, t, el, last ? 2F : 1F);
                        Vec3 away = t.position().subtract(hit).multiply(1, 0, 1);      // (knocked away from where it landed)
                        away = away.lengthSqr() < 0.01 ? Vec3.ZERO : away.normalize().scale(last ? 1.1 : 0.7);
                        t.push(away.x, last ? 0.6 : 0.35, away.z); t.hurtMarked = true;
                    }
                });
            }
            used++;
            return true;
        }
    }

    // ------------------------------------------------------------------ Element Prison

    public static final class Prison implements Skill {
        public static final double RADIUS = 6;
        public static final float TICK = 12.5F, COLLAPSE = 125F;
        private final Element el;
        public Prison(Element el) { this.el = el; }
        @Override public String getId() { return "you_ult_prison"; }
        @Override public Component getName() { return Component.literal(el.title() + " Prison"); }
        @Override public int getCooldownTicks() { return 100 * 20; }
        @Override public int getKarmaCost() { return 70; }
        @Override public float baseDamage() { return 8 * TICK + COLLAPSE; }
        @Override public boolean use(ServerPlayer p) {
            ServerLevel l = p.serverLevel();
            Vec3 c = YouElementSkills.aimPoint(p);
            if (c.distanceTo(p.position()) > 28) return YouSkillSet.noTarget(p);
            shield(p, 30);
            com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_THRUST, 20);
            l.playSound(null, BlockPos.containing(c), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2F, 0.6F);
            ElementFxPacket.at(l, ElementFxPacket.DOME, el, c, (float) RADIUS, 114);     // (82 ticks of it, then crushed)
            Set<LivingEntity> trapped = new HashSet<>(SpUtil.around(p, c, RADIUS));
            for (int t = 0; t < 80; t += 2) {
                final int k = t;
                ServerScheduler.later(t, () -> {
                    double R = RADIUS * (k < 50 ? 1 : 1 - (k - 50) / 30.0 * 0.6);    // (the last second and a half it closes in on them)
                    trapped.addAll(SpUtil.around(p, c, R));
                    for (LivingEntity e : trapped) {                                 // nobody gets out: the wall throws them back in, and it drags them in
                        if (!e.isAlive() || e.level() != l) continue;
                        Vec3 in = c.subtract(e.position()).multiply(1, 0, 1);
                        double d = in.length();
                        if (d < 0.6) continue;
                        Vec3 n = in.normalize();
                        Vec3 v = d > R - 0.8 ? n.scale(0.55) : n.scale(0.12);
                        e.setDeltaMovement(v.x, Math.min(0.1, e.getDeltaMovement().y), v.z);
                        e.hurtMarked = true;
                        if (d > R - 0.8) l.sendParticles(YouElementSkills.spark(el), e.getX(), e.getY() + 1, e.getZ(), 4, 0.2, 0.4, 0.2, 0.05);
                    }
                    if (k % 10 != 0) return;
                    for (LivingEntity e : SpUtil.around(p, c, RADIUS + 0.5)) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3));
                        Elements.strike(p, e, TICK);
                        if (k % 40 == 0) Elements.status(p, e, el, 1F);
                    }
                });
            }
            ServerScheduler.later(82, () -> {
                l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
                ElementFxPacket.at(l, ElementFxPacket.BLAST, el, c, (float) RADIUS + 1, 26);
                ElementFxPacket.at(l, ElementFxPacket.PILLAR, el, c, 2.6F, 24);
                YouElementSkills.impact(l, el, c, 7F);
                l.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.4F, 0.6F);
                l.playSound(null, BlockPos.containing(c), YouElementSkills.sound(el), SoundSource.PLAYERS, 1.2F, 0.6F);
                for (LivingEntity e : SpUtil.around(p, c, RADIUS + 1)) {
                    Elements.strike(p, e, COLLAPSE);
                    Elements.status(p, e, el, 2.5F);
                }
            });
            used++;
            return true;
        }
    }

    // ------------------------------------------------------------------ Element Dragon

    public static final class Dragon implements Skill {
        public static final double RANGE = 20;
        public static final int PASSES = 5;
        public static final float PASS = 50F, BURST = 100F;
        private final Element el;
        public Dragon(Element el) { this.el = el; }
        @Override public String getId() { return "you_ult_dragon"; }
        @Override public Component getName() { return Component.literal(el.title() + " Dragon"); }
        @Override public int getCooldownTicks() { return 110 * 20; }
        @Override public int getKarmaCost() { return 80; }
        @Override public float baseDamage() { return PASSES * PASS + BURST; }
        @Override public boolean use(ServerPlayer p) {
            ServerLevel l = p.serverLevel();
            List<LivingEntity> foes = new ArrayList<>(SpUtil.around(p, p.position(), RANGE));
            if (foes.isEmpty()) return YouSkillSet.noTarget(p);
            foes.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p)));
            if (foes.size() > PASSES) foes = foes.subList(0, PASSES);
            shield(p, 40);
            com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_THRUST, 30);
            l.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.8F, 1.4F);
            Vec3[] head = {p.getEyePosition()};
            ElementFxPacket.send(l, new ElementFxPacket(ElementFxPacket.DRAGON, el.ordinal(), el.color, p.getId(), p.getEyePosition(), Vec3.ZERO, 1.3F, PASSES * 7 + 6,
                    foes.stream().mapToInt(net.minecraft.world.entity.Entity::getId).toArray()));
            ElementFxPacket.on(l, ElementFxPacket.CIRCLE, el, p, 3F, 40);
            final List<LivingEntity> order = foes;
            int at = 0;
            for (int pass = 0; pass < PASSES; pass++) {
                final LivingEntity t = order.get(pass % order.size());
                final int startAt = at;
                for (int s = 1; s <= 6; s++) {                                      // the head glides to it over 6 ticks, its body trailing
                    final int step = s;
                    ServerScheduler.later(startAt + s, () -> {
                        if (!t.isAlive()) return;
                        Vec3 to = t.position().add(0, t.getBbHeight() * 0.6, 0);
                        Vec3 from = head[0];
                        Vec3 now = from.add(to.subtract(from).scale(step / 6.0));
                        Vec3 side = to.subtract(from).cross(new Vec3(0, 1, 0)).normalize().scale(Math.sin(step * 1.2) * 0.8);
                        now = now.add(side);
                        l.sendParticles(YouElementSkills.spark(el), now.x, now.y, now.z, 4, 0.2, 0.2, 0.2, 0.02);
                        if (step == 6) {
                            Vec3 dir = to.subtract(head[0]).multiply(1, 0, 1);
                            head[0] = to;
                            ElementFxPacket.at(l, ElementFxPacket.BLAST, el, t.position(), 2.4F, 12);
                            YouElementSkills.impact(l, el, t.position(), 2F);
                            Elements.strike(p, t, PASS);
                            Elements.status(p, t, el, 1.5F);
                            if (dir.lengthSqr() > 0.01) { Vec3 kb = dir.normalize().scale(0.8); t.push(kb.x, 0.35, kb.z); t.hurtMarked = true; }   // (knocked aside as it goes through)
                            l.playSound(null, t.blockPosition(), YouElementSkills.sound(el), SoundSource.PLAYERS, 1F, 1.2F);
                        }
                    });
                }
                at += 7;
            }
            ServerScheduler.later(at + 4, () -> {                                    // it coils where it ended, and bursts
                Vec3 c = head[0];
                ElementFxPacket.at(l, ElementFxPacket.BLAST, el, c.subtract(0, 1, 0), 6F, 24);
                ElementFxPacket.at(l, ElementFxPacket.PILLAR, el, c.subtract(0, 1, 0), 1.8F, 22);
                YouElementSkills.impact(l, el, c, 6F);
                l.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 3, 1, 0.5, 1, 0);
                l.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2F, 0.9F);
                for (LivingEntity e : SpUtil.around(p, c, 5)) { Elements.strike(p, e, BURST); Elements.status(p, e, el, 2F); }
            });
            used++;
            return true;
        }
    }

    // ------------------------------------------------------------------ Avatar

    public static final class Avatar implements Skill {
        public static final int TICKS = 12 * 20;
        public static final float PULSE = 25F, END = 150F;
        private final Element el;
        public Avatar(Element el) { this.el = el; }
        @Override public String getId() { return "you_ult_avatar"; }
        @Override public Component getName() { return Component.literal("Avatar of " + el.title()); }
        @Override public int getCooldownTicks() { return 120 * 20; }
        @Override public int getKarmaCost() { return 90; }
        @Override public float baseDamage() { return 12 * PULSE + END; }
        @Override public boolean use(ServerPlayer p) {
            ServerLevel l = p.serverLevel();
            shield(p, 20);
            YouElementSkills.wrap(p, el, TICKS);                                    // (its Mantle: the gift, and hits carry its touch)
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, TICKS, 1));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, TICKS, 1, false, false));
            l.playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
            ElementFxPacket.on(l, ElementFxPacket.AVATAR, el, p, 1.25F, TICKS);
            ElementFxPacket.at(l, ElementFxPacket.BLAST, el, p.position(), 4F, 20);
            ElementFxPacket.at(l, ElementFxPacket.PILLAR, el, p.position(), 1.4F, 24);
            YouElementSkills.impact(l, el, p.position(), 4F);
            for (int t = 6; t < TICKS; t += 6) {                                    // it swirls round your body the whole time
                final int k = t;
                ServerScheduler.later(t, () -> {
                    if (!p.isAlive()) return;
                    if (k % 6 == 0) l.sendParticles(YouElementSkills.spark(el), p.getX(), p.getY() + 1, p.getZ(), 3, 0.4, 0.7, 0.4, 0.02);
                });
            }
            for (int s = 1; s <= 12; s++) {
                final int k = s;
                ServerScheduler.later(s * 20, () -> {
                    if (!p.isAlive()) return;
                    Vec3 c = p.position();
                    if (k < 12) {                                                     // it lashes out: a tendril of it to each enemy near you
                        List<LivingEntity> near = SpUtil.around(p, c, 6);
                        if (!near.isEmpty()) l.playSound(null, p.blockPosition(), YouElementSkills.sound(el), SoundSource.PLAYERS, 0.6F, 1.4F);
                        Vec3 from = c.add(0, 1.2, 0);
                        for (LivingEntity t : near) {
                            Vec3 to = t.position().add(0, t.getBbHeight() * 0.5, 0);
                            ElementFxPacket.to(l, ElementFxPacket.BEAM, el, from, to.subtract(from), 0.16F, 9);
                            l.sendParticles(YouElementSkills.spark(el), to.x, to.y, to.z, 6, 0.2, 0.2, 0.2, 0.05);
                            Elements.strike(p, t, PULSE); Elements.status(p, t, el, 1F);
                        }
                    } else {                                                          // the end: one great burst
                        ElementFxPacket.at(l, ElementFxPacket.BLAST, el, c, 9F, 28);
                        ElementFxPacket.at(l, ElementFxPacket.NOVA, el, c, 10F, 22);
                        YouElementSkills.impact(l, el, c, 9F);
                        l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
                        l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.5F, 0.7F);
                        for (LivingEntity t : SpUtil.around(p, c, 10)) { Elements.strike(p, t, END); Elements.status(p, t, el, 2.5F); }
                    }
                });
            }
            used++;
            return true;
        }
    }

    // ------------------------------------------------------------------ Cataclysm

    public static final class Cataclysm implements Skill {
        public static final double RADIUS = 30;
        public static final float HIT = 625F;
        private final Element el;
        public Cataclysm(Element el) { this.el = el; }
        @Override public String getId() { return "you_ult_cataclysm"; }
        @Override public Component getName() { return Component.literal(el.title() + " Cataclysm"); }
        @Override public int getCooldownTicks() { return 150 * 20; }
        @Override public int getKarmaCost() { return 100; }
        @Override public float baseDamage() { return HIT; }
        @Override public boolean use(ServerPlayer p) {
            ServerLevel l = p.serverLevel();
            shield(p, 100);
            p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 0, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0, false, false));
            com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_RAISE, 60);
            l.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5F, 0.5F);
            ElementFxPacket.on(l, ElementFxPacket.GATHER, el, p, 3.2F, 60);
            for (int t = 0; t < 60; t += 3) {                                       // gathering: it streams in to you
                final int k = t;
                ServerScheduler.later(t, () -> {
                    Vec3 c = p.position().add(0, 1, 0);
                    l.sendParticles(YouElementSkills.spark(el), c.x, c.y + 0.5, c.z, 4, 3 - k * 0.04, 1.2, 3 - k * 0.04, 0.01);
                    if (k % 15 == 0) l.playSound(null, p.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1F, 0.6F + k / 100F);
                });
            }
            Set<LivingEntity> hit = new HashSet<>();
            for (int s = 0; s <= 15; s++) {                                         // the ring sweeps out, 2 blocks a tick
                final double r = 2 + (RADIUS - 2) * s / 15.0;
                final int k = s;
                ServerScheduler.later(60 + s, () -> {
                    Vec3 c = p.position();
                    if (k == 0) {
                        l.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1, c.z, 3, 0, 0, 0, 0);
                        ElementFxPacket.at(l, ElementFxPacket.NOVA, el, c, (float) RADIUS, 34);
                        ElementFxPacket.at(l, ElementFxPacket.BLAST, el, c, 12F, 34);
                        YouElementSkills.impact(l, el, c, 14F);
                        l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2F, 0.5F);
                        l.playSound(null, p.blockPosition(), YouElementSkills.sound(el), SoundSource.PLAYERS, 2F, 0.5F);
                    }
                    for (LivingEntity t : SpUtil.around(p, c, r)) {
                        if (!hit.add(t)) continue;
                        Elements.strike(p, t, HIT);
                        Elements.status(p, t, el, 3F);
                        Vec3 at = t.position();                                      // a pillar of it bursts up under them
                        if (hit.size() <= 12) ServerScheduler.later(2, () -> ElementFxPacket.at(l, ElementFxPacket.PILLAR, el, at, 1.1F, 26));
                        ServerScheduler.later(2, () -> { if (t.isAlive()) { t.push(0, 0.9, 0); t.hurtMarked = true; } });
                        if (el == Element.LIGHTNING) {                               // (lightning: real bolts come down on them - just the flash)
                            var bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(l);
                            if (bolt != null) { bolt.moveTo(t.position()); bolt.setVisualOnly(true); l.addFreshEntity(bolt); }
                        }
                    }
                });
            }
            used++;
            return true;
        }
    }

    /** (Tests) ultimates of these used. */
    public static int used;
}
