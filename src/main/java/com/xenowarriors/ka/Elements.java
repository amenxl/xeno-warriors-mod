package com.xenowarriors.ka;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.corrupted.CSoulBossEntity;
import com.xenowarriors.corrupted.CorruptedSoulEntity;
import com.xenowarriors.corrupted.CorruptedVillagerEntity;
import com.xenowarriors.npc.HumanNpcEntity;
import com.xenowarriors.npc.SkylanderEntity;
import com.xenowarriors.skill.Rooting;
import com.xenowarriors.skill.ServerScheduler;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/** Who has an element, their aura, and their element attacks in a fight (each costs Karma). */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Elements {
    private static final String EL = "xw_element", ROLLED = "xw_el_rolled", CD = "xw_el_cd", CHARGE = "xw_el_charge", CHARGE_T = "xw_el_charge_t";

    /** Blast elements charge up first (that's when you can clash with them). */
    public static boolean blast(Element el) {
        return switch (el) { case FIRE, WATER, ICE, LIGHTNING, WIND, SOUND, LIGHT, METAL, SHADOW, CORRUPTION, CRYSTAL -> true; default -> false; };
    }

    /** Is {@code e} charging an element blast at {@code target} right now? */
    public static boolean chargingAt(LivingEntity e, LivingEntity target) {
        return e.getPersistentData().getLong(CHARGE) > e.level().getGameTime() && e.getPersistentData().getInt(CHARGE_T) == target.getId();
    }

    public static void cancelCharge(LivingEntity e) { e.getPersistentData().remove(CHARGE); }

    private Elements() {}

    public static Element of(LivingEntity e) { return Element.byId(e.getPersistentData().getString(EL)); }

    public static void give(LivingEntity e, Element el) {
        e.getPersistentData().putString(EL, el == null ? "" : el.id());
        e.getPersistentData().putBoolean(ROLLED, true);
    }

    private static boolean csoul(LivingEntity e) {
        return e instanceof CorruptedSoulEntity || e instanceof CorruptedVillagerEntity || e instanceof CSoulBossEntity;
    }

    private static void roll(Mob m) {
        CompoundTag t = m.getPersistentData();
        t.putBoolean(ROLLED, true);
        var r = m.getRandom();
        Element pick = null;
        if (m instanceof HumanNpcEntity h && !h.carriesSoul()) { if (r.nextFloat() < 0.75F) pick = Element.HUMAN[r.nextInt(Element.HUMAN.length)]; }
        else if (m instanceof SkylanderEntity) { if (r.nextFloat() < 0.4F) pick = Element.SKYLANDER[r.nextInt(Element.SKYLANDER.length)]; }
        else if (csoul(m) && r.nextFloat() < 0.9F) pick = r.nextInt(10) == 0 ? Element.VOID : Element.CSOUL[r.nextInt(Element.CSOUL.length)];
        if (pick != null) t.putString(EL, pick.id());
    }

    private static Vector3f rgb(Element el) {
        return new Vector3f((el.color >> 16 & 255) / 255F, (el.color >> 8 & 255) / 255F, (el.color & 255) / 255F);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob m) || m.level().isClientSide) return;
        CompoundTag t = m.getPersistentData();
        if (!t.getBoolean(ROLLED)) {
            if (m.tickCount > 40 && (m instanceof HumanNpcEntity || m instanceof SkylanderEntity || csoul(m))) roll(m);
            return;
        }
        Element el = of(m);
        if (el == null) return;
        ServerLevel level = (ServerLevel) m.level();
        if (m.tickCount % 20 == 0)                                                         // DBZ-style aura, drawn on the client
            com.xenowarriors.network.ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY.with(() -> m),
                    new com.xenowarriors.network.AuraMarkPacket(m.getId(), el.color));
        if (m.tickCount % 8 == 0)                                                          // plus a few motes rising off it
            level.sendParticles(new DustParticleOptions(rgb(el), 0.9F), m.getX(), m.getY() + m.getBbHeight() * 0.5, m.getZ(), 2,
                    m.getBbWidth() * 0.5, m.getBbHeight() * 0.35, m.getBbWidth() * 0.5, 0);
        long now = level.getGameTime();
        if (Clashes.inClash(m)) return;
        // a charged blast goes off
        if (t.contains(CHARGE)) {
            long at = t.getLong(CHARGE);
            if (now < at) {
                Vec3 hand = m.getEyePosition().add(m.getLookAngle().scale(0.7)).subtract(0, 0.3, 0);
                level.sendParticles(new DustParticleOptions(rgb(el), 1.4F), hand.x, hand.y, hand.z, 3, 0.15, 0.15, 0.15, 0);
                return;
            }
            t.remove(CHARGE);
            if (level.getEntity(t.getInt(CHARGE_T)) instanceof LivingEntity ct && ct.isAlive() && ct.distanceTo(m) < 20) cast(m, ct, el, level);
            return;
        }
        LivingEntity target = m.getTarget();
        if (target == null || !target.isAlive() || now < t.getLong(CD) || m.distanceTo(target) > 16 || !m.hasLineOfSight(target)) return;
        if (target instanceof Player p && (p.isCreative() || p.isSpectator())) return;
        if (!EnemyKarma.has(m, el.karma)) return;
        t.putLong(CD, now + 80 + m.getRandom().nextInt(80));
        EnemyKarma.spend(m, el.karma);
        m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        if (blast(el)) {                                     // charge it up (you can see it coming - and clash it)
            t.putLong(CHARGE, now + 16);
            com.xenowarriors.anim.Poses.play(m, com.xenowarriors.anim.Poses.EL_CHARGE, 16);
            t.putInt(CHARGE_T, target.getId());
            sound(level, m, SoundEvents.BEACON_ACTIVATE, 1.8F);
        } else cast(m, target, el, level);
    }

    private static void line(ServerLevel l, LivingEntity a, LivingEntity b, ParticleOptions p, int n) {
        Vec3 s = a.getEyePosition(), e = b.position().add(0, b.getBbHeight() * 0.5, 0);
        for (int i = 0; i <= n; i++) {
            Vec3 q = s.lerp(e, i / (double) n);
            l.sendParticles(p, q.x, q.y, q.z, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    /** Set while an element's hit lands (foes.TypeTriangle: element hits are strong on C-souls, weak on Vessels). */
    public static int hitting;

    private static void hit(LivingEntity m, LivingEntity t, float dmg) {
        hitting++;
        try { hit0(m, t, dmg); } finally { hitting--; }
    }

    private static void hit0(LivingEntity m, LivingEntity t, float dmg) {
        if (m instanceof Player p) t.hurt(p.damageSources().playerAttack(p), dmg * com.xenowarriors.you.YouRaces.damageMult(p));
        else if (m instanceof Mob mob) t.hurt(mob.damageSources().mobAttack(mob), dmg * com.xenowarriors.scaling.EnemyScaling.damageMult(mob));
        else t.hurt(m.damageSources().generic(), dmg);
    }

    /** (The You element skills) a hit of the caster's element damage. */
    public static void strike(LivingEntity m, LivingEntity t, float dmg) { hit(m, t, dmg); }

    /**
     * An element's lasting touch on a target - what the Nova, Eruption and Mantle leave on whoever they catch: fire
     * burns, water washes them back, earth throws them up, ice slows and freezes, lightning stuns, wind blows them away,
     * sound dizzies, light blinds and marks them, crystal weakens, cloud blinds and slows, plant roots, metal crushes
     * (a little extra damage), smoke blinds, shadow darkens and slows, corruption withers and drains Karma, poison
     * poisons, void pulls them in and withers. No damage of its own (besides metal's), so it can ride on any hit.
     */
    public static void status(LivingEntity m, LivingEntity t, Element el, float power) {
        if (!(t.level() instanceof ServerLevel l) || !t.isAlive()) return;
        int d = Math.round(power * 20);                                     // (seconds * power: ticks)
        Vec3 away = t.position().subtract(m.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-4 ? new Vec3(0, 0, 0) : away.normalize();
        switch (el) {
            case FIRE -> t.setSecondsOnFire(Math.max(2, Math.round(3 * power)));
            case WATER -> { t.clearFire(); t.push(away.x * 0.9 * power, 0.2, away.z * 0.9 * power); t.hurtMarked = true; t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 2 * d, 0)); }
            case EARTH -> { t.push(0, 0.55 * Math.min(1.5, power), 0); t.hurtMarked = true; l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), t.getX(), t.getY() + 0.2, t.getZ(), 12, 0.4, 0.1, 0.4, 0.05); }
            case ICE -> { t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3 * d, 2)); t.setTicksFrozen(Math.max(t.getTicksFrozen(), 160)); }
            case LIGHTNING -> { t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.max(10, d), 6)); l.sendParticles(ParticleTypes.ELECTRIC_SPARK, t.getX(), t.getY() + 1, t.getZ(), 10, 0.3, 0.5, 0.3, 0.1); }
            case WIND -> { t.push(away.x * 1.4 * power, 0.45, away.z * 1.4 * power); t.hurtMarked = true; }
            case SOUND -> t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 4 * d, 0));
            case LIGHT -> { t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 2 * d, 0)); t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 5 * d, 0)); }
            case CRYSTAL -> t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 4 * d, 0));
            case CLOUD -> { t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 3 * d, 0)); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3 * d, 0)); }
            case PLANT -> { Vec3 at = t.position(); int n = Math.max(10, 2 * d); for (int i = 0; i < n; i++) ServerScheduler.later(i, () -> { if (t.isAlive()) Rooting.hold(t, at); }); }
            case METAL -> hit(m, t, 1.5F * power);
            case SMOKE -> t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 3 * d, 0));
            case SHADOW -> { t.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 4 * d, 0)); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 2 * d, 0)); }
            case CORRUPTION -> {
                t.addEffect(new MobEffectInstance(MobEffects.WITHER, 2 * d, 0));
                if (t instanceof ServerPlayer sp) com.xenowarriors.karma.Karma.add(sp, -6F * power);
                else if (EnemyKarma.usesKarma(t)) EnemyKarma.spend(t, 6F * power);
            }
            case POISON -> t.addEffect(new MobEffectInstance(MobEffects.POISON, 4 * d, 0));
            case VOID -> { Vec3 in = m.position().subtract(t.position()).normalize().scale(0.6 * power); t.push(in.x, 0.1, in.z); t.hurtMarked = true; t.addEffect(new MobEffectInstance(MobEffects.WITHER, 2 * d, 0)); }
            case GRAVITY -> { t.push(0, -0.8 * Math.min(1.5, power), 0); t.hurtMarked = true; t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3 * d, 2)); }   // (crushed down, heavy)
            case MOON -> { t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 4 * d, 0)); t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 4 * d, 0)); }   // (moonlit: marked and drained)
        }
    }

    /** Is this one on the caster's side (no element skill touches them)? */
    public static boolean allyOf(LivingEntity m, LivingEntity o) { return ally(m, o); }

    /** On the same side as the caster: for mobs the same kind, for players their party. */
    private static boolean ally(LivingEntity m, LivingEntity o) {
        if (m instanceof Player || com.xenowarriors.combat.Allies.side(m) != null) return com.xenowarriors.combat.Allies.isAlly(m, o);   // (a player's side: party, pets, bots, souls)
        return o.getClass() == m.getClass();
    }

    /** A player casting their element at a target (the You characters' element skills). */
    public static void castFrom(Player caster, LivingEntity target, Element el) {
        if (caster.level() instanceof ServerLevel l) cast(caster, target, el, l);
    }

    private static void sound(ServerLevel l, LivingEntity at, SoundEvent s, float pitch) {
        l.playSound(null, at.blockPosition(), s, SoundSource.HOSTILE, 1F, pitch);
    }

    private static void cast(LivingEntity m, LivingEntity t, Element el, ServerLevel l) {
        com.xenowarriors.anim.Poses.play(m, switch (el) {
            case FIRE, CRYSTAL, METAL, POISON -> com.xenowarriors.anim.Poses.EL_THROW;
            case EARTH -> com.xenowarriors.anim.Poses.EL_STOMP;
            case CLOUD, PLANT, VOID, SMOKE -> com.xenowarriors.anim.Poses.EL_RAISE;
            default -> com.xenowarriors.anim.Poses.EL_THRUST;
        }, 12);
        Vec3 to = t.position().subtract(m.position()).normalize();
        switch (el) {
            case FIRE -> {
                Vec3 eye = m.getEyePosition();
                Vec3 d = t.getEyePosition().subtract(eye);
                SmallFireball fb = new SmallFireball(l, m, d.x, d.y, d.z);
                fb.setPos(eye.x + to.x, eye.y - 0.2, eye.z + to.z);
                l.addFreshEntity(fb);
                sound(l, m, SoundEvents.BLAZE_SHOOT, 1.1F);
            }
            case WATER -> {
                line(l, m, t, ParticleTypes.SPLASH, 24);
                line(l, m, t, ParticleTypes.BUBBLE_POP, 12);
                hit(m, t, 4F); t.clearFire();
                t.push(to.x * 1.2, 0.3, to.z * 1.2); t.hurtMarked = true;
                sound(l, t, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1F);
            }
            case EARTH -> {                                  // spikes erupt where they stood, after a rumble
                Vec3 at = t.position();
                l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), at.x, at.y + 0.1, at.z, 25, 0.6, 0.05, 0.6, 0.05);
                sound(l, t, SoundEvents.GRAVEL_BREAK, 0.6F);
                ServerScheduler.later(12, () -> {
                    l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), at.x, at.y + 0.8, at.z, 50, 0.4, 0.9, 0.4, 0.2);
                    sound(l, t, SoundEvents.STONE_BREAK, 0.5F);
                    if (t.isAlive() && t.position().distanceTo(at) < 1.8) { hit(m, t, 6F); t.push(0, 0.75, 0); t.hurtMarked = true; }
                });
            }
            case ICE -> {
                line(l, m, t, ParticleTypes.SNOWFLAKE, 20);
                hit(m, t, 4F);
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                t.setTicksFrozen(Math.max(t.getTicksFrozen(), 200));
                sound(l, t, SoundEvents.GLASS_BREAK, 1.6F);
            }
            case LIGHTNING -> {                              // a bolt that jumps to up to two more
                line(l, m, t, ParticleTypes.ELECTRIC_SPARK, 22);
                hit(m, t, 5F);
                LivingEntity from = t;
                int jumps = 0;
                for (LivingEntity o : l.getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(4), o -> o != m && o != t && o.isAlive() && !ally(m, o))) {
                    if (jumps++ >= 2) break;
                    line(l, from, o, ParticleTypes.ELECTRIC_SPARK, 10);
                    hit(m, o, 3F);
                    from = o;
                }
                sound(l, t, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.8F);
            }
            case WIND -> {
                line(l, m, t, ParticleTypes.CLOUD, 16);
                t.push(to.x * 1.6, 0.55, to.z * 1.6); t.hurtMarked = true;
                hit(m, t, 2F);
                sound(l, m, SoundEvents.PHANTOM_FLAP, 0.7F);
            }
            case SOUND -> {
                line(l, m, t, ParticleTypes.NOTE, 10);
                l.sendParticles(ParticleTypes.SONIC_BOOM, t.getX(), t.getY() + 1, t.getZ(), 1, 0, 0, 0, 0);
                hit(m, t, 4F);
                t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
                sound(l, t, SoundEvents.WARDEN_SONIC_BOOM, 1.5F);
            }
            case LIGHT -> {
                line(l, m, t, ParticleTypes.END_ROD, 24);
                l.sendParticles(ParticleTypes.FLASH, t.getX(), t.getY() + 1, t.getZ(), 1, 0, 0, 0, 0);
                hit(m, t, 4F);
                t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
                sound(l, t, SoundEvents.AMETHYST_BLOCK_CHIME, 1.8F);
            }
            case CRYSTAL -> {
                for (int i = 0; i < 3; i++) ServerScheduler.later(i * 4, () -> {
                    if (!t.isAlive()) return;
                    line(l, m, t, new DustParticleOptions(rgb(el), 1F), 14);
                    hit(m, t, 2F);
                    sound(l, t, SoundEvents.AMETHYST_CLUSTER_HIT, 1.4F);
                });
                m.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 0));         // crystal shield
            }
            case CLOUD -> {
                Vec3 at = t.position();
                l.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1, at.z, 60, 1.5, 0.8, 1.5, 0.01);
                for (LivingEntity o : l.getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(3), o -> o != m && !ally(m, o))) {
                    o.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                    o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
                }
                sound(l, t, SoundEvents.WEATHER_RAIN, 1F);
            }
            case PLANT -> {                                  // vines hold them, and nearby allies get patched up
                Vec3 anchor = t.position();
                l.sendParticles(ParticleTypes.HAPPY_VILLAGER, anchor.x, anchor.y + 0.5, anchor.z, 20, 0.5, 0.5, 0.5, 0);
                for (int i = 0; i < 40; i++) ServerScheduler.later(i, () -> { if (t.isAlive()) Rooting.hold(t, anchor); });
                hit(m, t, 2F);
                for (LivingEntity a : l.getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(6), a -> ally(m, a))) a.heal(4F);
                sound(l, t, SoundEvents.CAVE_VINES_PLACE, 0.8F);
            }
            case METAL -> {
                line(l, m, t, new DustParticleOptions(rgb(el), 1.1F), 18);
                hit(m, t, 6F);
                m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0));
                sound(l, t, SoundEvents.ANVIL_LAND, 1.6F);
            }
            case SMOKE -> {                                  // vanish in smoke, reappear behind them
                l.sendParticles(ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + 1, m.getZ(), 40, 0.6, 0.8, 0.6, 0.02);
                m.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 50, 0));
                Vec3 behind = t.position().subtract(t.getLookAngle().multiply(1.6, 0, 1.6));
                if (l.noCollision(m, m.getBoundingBox().move(behind.subtract(m.position())))) m.teleportTo(behind.x, t.getY(), behind.z);
                sound(l, m, SoundEvents.FIRE_EXTINGUISH, 0.7F);
            }
            case SHADOW -> {
                line(l, m, t, ParticleTypes.SQUID_INK, 18);
                hit(m, t, 5F);
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                if (m.getRandom().nextInt(3) == 0) {          // sinks into the shadows and comes up behind
                    Vec3 behind = t.position().subtract(t.getLookAngle().multiply(1.4, 0, 1.4));
                    if (l.noCollision(m, m.getBoundingBox().move(behind.subtract(m.position())))) m.teleportTo(behind.x, t.getY(), behind.z);
                }
                sound(l, t, SoundEvents.SCULK_SHRIEKER_SHRIEK, 1.5F);
            }
            case CORRUPTION -> {
                line(l, m, t, new DustParticleOptions(rgb(el), 1.2F), 20);
                hit(m, t, 4F);
                t.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 0));
                if (t instanceof ServerPlayer sp) com.xenowarriors.karma.Karma.add(sp, -15F);      // drains Karma
                else if (EnemyKarma.usesKarma(t)) EnemyKarma.spend(t, 15F);
                sound(l, t, SoundEvents.WITHER_SHOOT, 1.4F);
            }
            case POISON -> {
                AreaEffectCloud c = new AreaEffectCloud(l, t.getX(), t.getY(), t.getZ());
                c.setOwner(m);
                c.setRadius(2.5F);
                c.setDuration(80);
                c.setRadiusPerTick(-0.01F);
                c.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
                l.addFreshEntity(c);
                sound(l, t, SoundEvents.SPLASH_POTION_BREAK, 0.8F);
            }
            case VOID -> {                                   // a little black hole that drags them in
                Vec3 hole = m.position().add(to.scale(Math.max(1.5, m.distanceTo(t) * 0.5))).add(0, 1, 0);
                for (int i = 0; i < 30; i++) {
                    final int k = i;
                    ServerScheduler.later(i, () -> {
                        l.sendParticles(ParticleTypes.REVERSE_PORTAL, hole.x, hole.y, hole.z, 6, 0.3, 0.3, 0.3, 0.3);
                        if (!t.isAlive() || t.position().distanceTo(hole) > 8) return;
                        Vec3 pull = hole.subtract(t.position()).normalize().scale(0.18);
                        t.push(pull.x, pull.y * 0.5, pull.z);
                        t.hurtMarked = true;
                        if (k % 10 == 0) hit(m, t, 3F);
                    });
                }
                sound(l, t, SoundEvents.END_PORTAL_SPAWN, 1.8F);
            }
            case GRAVITY -> {                                // crushed into the ground (like Kishi)
                line(l, m, t, ParticleTypes.REVERSE_PORTAL, 18);
                hit(m, t, 5F);
                t.setDeltaMovement(t.getDeltaMovement().multiply(0.2, 0, 0.2).add(0, -1.2, 0)); t.hurtMarked = true;
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
                l.sendParticles(ParticleTypes.CLOUD, t.getX(), t.getY() + 0.1, t.getZ(), 14, 0.6, 0.05, 0.6, 0.05);
                sound(l, t, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 0.7F);
            }
            case MOON -> {                                   // a beam of moonlight: it burns and drains
                line(l, m, t, ParticleTypes.END_ROD, 22);
                hit(m, t, 5F);
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
                t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
                sound(l, t, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6F);
            }
        }
    }
}
