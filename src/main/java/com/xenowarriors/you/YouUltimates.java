package com.xenowarriors.you;

import com.xenowarriors.ka.Element;
import com.xenowarriors.ka.Elements;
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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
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

    private static void ring(ServerLevel l, Element el, Vec3 c, double r, double y, int n, float size) {
        for (int a = 0; a < n; a++) {
            double ang = a * Math.PI * 2 / n;
            l.sendParticles(YouElementSkills.dust(el, size), c.x + Math.cos(ang) * r, c.y + y, c.z + Math.sin(ang) * r, 1, 0.05, 0.05, 0.05, 0);
        }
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
            com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.EL_RAISE, 40);
            l.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5F, 1.7F);
            double side = p.getRandom().nextDouble() * Math.PI * 2;                  // (they all come in from one side of the sky)
            for (int m = 0; m < 5; m++) {
                final boolean last = m == 4;
                final Vec3 hit = last ? at : at.add((p.getRandom().nextDouble() - 0.5) * 7, 0, (p.getRandom().nextDouble() - 0.5) * 7);
                final Vec3 from = hit.add(Math.cos(side) * 9, 16, Math.sin(side) * 9);
                int start = 8 + m * 9;
                for (int f = 0; f <= 8; f++) {                                      // it streaks down at a slant, trailing fire and smoke
                    final double k = f / 8.0;
                    ServerScheduler.later(start + f, () -> {
                        Vec3 now = from.add(hit.subtract(from).scale(k));
                        l.sendParticles(YouElementSkills.dust(el, last ? 3.4F : 2.4F), now.x, now.y, now.z, last ? 22 : 12, last ? 0.5 : 0.3, last ? 0.5 : 0.3, last ? 0.5 : 0.3, 0.01);
                        for (int q = 1; q <= 3; q++) {
                            Vec3 tail = from.add(hit.subtract(from).scale(Math.max(0, k - q * 0.05)));
                            l.sendParticles(q == 1 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE, tail.x, tail.y, tail.z, 3, 0.15, 0.15, 0.15, 0.01);
                        }
                        l.sendParticles(YouElementSkills.spark(el), now.x, now.y, now.z, 3, 0.2, 0.2, 0.2, 0.02);
                    });
                }
                ServerScheduler.later(start + 9, () -> {
                    double r = last ? 6 : 3;
                    ring(l, el, hit, r, 0.2, 40, 2F);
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
            Set<LivingEntity> trapped = new HashSet<>(SpUtil.around(p, c, RADIUS));
            for (int t = 0; t < 80; t += 2) {
                final int k = t;
                ServerScheduler.later(t, () -> {
                    double R = RADIUS * (k < 50 ? 1 : 1 - (k - 50) / 30.0 * 0.6);    // (the last second and a half it closes in on them)
                    for (int i = 0; i < 4; i++) {                                    // the dome: rings from the ground to the top...
                        double y = (k / 2 % 8 + i * 2) % 8 / 8.0 * R;
                        ring(l, el, c, Math.sqrt(Math.max(0, R * R - y * y)), y, 24, 1.4F);
                    }
                    if (k % 4 == 0) for (int m = 0; m < 8; m++) {                    // ...and ribs over it, so it reads as a cage
                        double a = m * Math.PI / 4 + k * 0.02;
                        for (int q = 0; q <= 8; q++) {
                            double ph = q / 8.0 * Math.PI / 2;
                            l.sendParticles(YouElementSkills.dust(el, 1.2F), c.x + Math.cos(a) * Math.cos(ph) * R, c.y + Math.sin(ph) * R, c.z + Math.sin(a) * Math.cos(ph) * R, 1, 0, 0, 0, 0);
                        }
                    }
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
                for (int i = 0; i < 6; i++) ring(l, el, c, RADIUS * (i + 1) / 6, 0.5 + i * 0.3, 30, 2.2F);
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
            Deque<Vec3> body = new ArrayDeque<>();                                   // (where the head's been: its body)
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
                        body.addFirst(now);
                        while (body.size() > 20) body.removeLast();
                        int seg = 0;
                        for (Vec3 q : body) {                                        // the body: thick behind the head, thinning to the tail
                            float sz = Math.max(0.8F, 2.6F - seg * 0.09F);
                            l.sendParticles(YouElementSkills.dust(el, sz), q.x, q.y, q.z, 2, 0.1, 0.1, 0.1, 0);
                            seg++;
                        }
                        l.sendParticles(YouElementSkills.dust(el, 3.2F), now.x, now.y, now.z, 6, 0.2, 0.2, 0.2, 0);   // the head
                        l.sendParticles(YouElementSkills.spark(el), now.x, now.y, now.z, 4, 0.2, 0.2, 0.2, 0.02);
                        if (step == 6) {
                            Vec3 dir = to.subtract(head[0]).multiply(1, 0, 1);
                            head[0] = to;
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
                for (int i = 0; i < 3; i++) ring(l, el, c, 1 + i * 1.5, i * 0.6, 24, 2.4F);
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
            l.sendParticles(YouElementSkills.dust(el, 2.5F), p.getX(), p.getY() + 1, p.getZ(), 80, 0.8, 1.2, 0.8, 0.05);
            for (int t = 2; t < TICKS; t += 2) {                                    // it swirls round your body the whole time
                final int k = t;
                ServerScheduler.later(t, () -> {
                    if (!p.isAlive()) return;
                    for (int arm = 0; arm < 3; arm++) for (int q = 0; q < 4; q++) {
                        double a = k * 0.4 + arm * Math.PI * 2 / 3 + q * 0.5, y = (q * 0.55 + k * 0.05) % 2.2;
                        l.sendParticles(YouElementSkills.dust(el, 1.6F), p.getX() + Math.cos(a) * 0.85, p.getY() + y, p.getZ() + Math.sin(a) * 0.85, 1, 0, 0, 0, 0);
                    }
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
                            for (int q = 0; q <= 10; q++) {
                                Vec3 at = from.add(to.subtract(from).scale(q / 10.0)).add(0, Math.sin(q / 10.0 * Math.PI) * 0.6, 0);
                                l.sendParticles(YouElementSkills.dust(el, 1.4F), at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0);
                            }
                            l.sendParticles(YouElementSkills.spark(el), to.x, to.y, to.z, 6, 0.2, 0.2, 0.2, 0.05);
                            Elements.strike(p, t, PULSE); Elements.status(p, t, el, 1F);
                        }
                    } else {                                                          // the end: one great burst
                        for (int i = 1; i <= 5; i++) ring(l, el, c, i * 2, 0.4, 40, 2.6F);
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
            for (int t = 0; t < 60; t += 3) {                                       // gathering: it streams in to you
                final int k = t;
                ServerScheduler.later(t, () -> {
                    Vec3 c = p.position().add(0, 1, 0);
                    double r = 8 - k / 60.0 * 7;
                    for (int a = 0; a < 16; a++) {
                        double ang = a * Math.PI / 8 + k * 0.2;
                        l.sendParticles(YouElementSkills.dust(el, 1.6F), c.x + Math.cos(ang) * r, c.y + Math.sin(ang * 2) * 1.5, c.z + Math.sin(ang) * r, 1, 0, 0, 0, 0);
                    }
                    for (int q = 0; q < 6; q++) {                                  // (streams of it pouring in to you from all round)
                        double a = q * Math.PI / 3 + k * 0.05, far = 14 - (k % 12);
                        l.sendParticles(YouElementSkills.dust(el, 1.3F), c.x + Math.cos(a) * far, c.y - 0.5 + (k % 12) * 0.1, c.z + Math.sin(a) * far, 1, 0, 0, 0, 0);
                    }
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
                        l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2F, 0.5F);
                        l.playSound(null, p.blockPosition(), YouElementSkills.sound(el), SoundSource.PLAYERS, 2F, 0.5F);
                    }
                    ring(l, el, c, r, 0.5, (int) (r * 6), 3F);
                    ring(l, el, c, r * 0.97, 1.5, (int) (r * 3), 2F);
                    for (LivingEntity t : SpUtil.around(p, c, r)) {
                        if (!hit.add(t)) continue;
                        Elements.strike(p, t, HIT);
                        Elements.status(p, t, el, 3F);
                        Vec3 at = t.position();                                      // a pillar of it bursts up under them
                        for (int q = 0; q < 6; q++) {
                            int qq = q;
                            ServerScheduler.later(2 + q, () -> {
                                for (int y = 0; y <= qq * 2; y++) l.sendParticles(YouElementSkills.dust(el, 2.4F), at.x, at.y + y * 0.6, at.z, 2, 0.35, 0.15, 0.35, 0);
                                l.sendParticles(YouElementSkills.spark(el), at.x, at.y + qq * 1.2, at.z, 4, 0.3, 0.3, 0.3, 0.05);
                            });
                        }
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
