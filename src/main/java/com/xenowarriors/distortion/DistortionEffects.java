package com.xenowarriors.distortion;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.List;

/**
 * The three Distortions' effects (made and wild alike):
 * <ul>
 * <li>Dizzy - a Vessel's strike skills (a wild Vessel's hits): {@value #DIZZY_CHANCE} of the time the target reels for
 *     {@value #DIZZY_TICKS} ticks - it can't move or attack (a player: dizzy and slowed).</li>
 * <li>Confusion - a Spell Caster's elements: {@value #CONFUSE_CHANCE} of the time the target, and its friends nearby that
 *     were after the caster's side, turn on other enemies for {@value #CONFUSE_TICKS} ticks.</li>
 * <li>Madness - a Corrupted Soul's hits: {@value #CRAZY_CHANCE} of the time the target goes crazy for
 *     {@value #CRAZY_TICKS} ticks - it hits harder (x{@value #CRAZY_DAMAGE}) but everyone around looks like an enemy, so it
 *     attacks whoever's nearest (a player: Strength, and dizzy).</li>
 * </ul>
 * Mikiko (all three in one) is immune to all of them, and each kind to its own.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DistortionEffects {
    private DistortionEffects() {}

    public static final float DIZZY_CHANCE = 0.12F, CONFUSE_CHANCE = 0.15F, CRAZY_CHANCE = 0.10F, CRAZY_DAMAGE = 1.3F;
    public static final int DIZZY_TICKS = 50, CONFUSE_TICKS = 120, CRAZY_TICKS = 160;
    public static final String DIZZY = "xw_dizzy_until", CONFUSED = "xw_confused_until", CRAZY = "xw_crazy_until";
    /** (Tests) a fixed roll (null: random); effects given. */
    public static Boolean testRoll;
    public static int dizzied, confused, crazed, immuneBlocks;

    private static Entity attacker(Entity a) { return a instanceof Projectile pr && pr.getOwner() != null ? pr.getOwner() : a; }

    public static boolean has(LivingEntity e, String key) { return e.getPersistentData().getLong(key) > e.level().getGameTime(); }

    private static boolean roll(LivingEntity e, float chance) { return testRoll != null ? testRoll : e.getRandom().nextFloat() < chance; }

    /** After a hit lands: the attacker's kind may set its effect off. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity v = e.getEntity();
        if (e.isCanceled() || v.level().isClientSide || e.getAmount() <= 0) return;
        Entity a = attacker(e.getSource().getEntity());
        if (a == null || a == v) return;
        if (a instanceof LivingEntity la && !(la instanceof Player) && has(la, CRAZY)) e.setAmount(e.getAmount() * CRAZY_DAMAGE);   // (mad: it hits harder - a player gets Strength instead)
        Distortion.Kind k = Distortion.anyKind(a);
        if (k == null) return;
        boolean made = Distortion.kind(a) != null;
        boolean fits = switch (k) {
            case VESSEL -> made ? com.xenowarriors.skill.SkillTypes.strike(com.xenowarriors.combat.SkillContext.skill()) : com.xenowarriors.foes.TypeTriangle.physical(e.getSource());
            case CASTER -> com.xenowarriors.foes.TypeTriangle.elemental(e.getSource());
            case SOUL -> true;
        };
        if (!fits) return;
        if (Distortion.immune(v, k)) { immuneBlocks++; return; }
        switch (k) {
            case VESSEL -> { if (roll(v, DIZZY_CHANCE)) dizzy(v); }
            case CASTER -> { if (roll(v, CONFUSE_CHANCE)) confuse(v, a); }
            case SOUL -> { if (roll(v, CRAZY_CHANCE)) crazy(v); }
        }
    }

    public static void dizzy(LivingEntity v) {
        long now = v.level().getGameTime();
        v.getPersistentData().putLong(DIZZY, now + DIZZY_TICKS);
        dizzied++;
        if (v instanceof ServerPlayer p) {
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, DIZZY_TICKS + 40, 0));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DIZZY_TICKS, 2));
            p.displayClientMessage(Component.literal("Dizzy!").withStyle(ChatFormatting.YELLOW), true);
        }
        if (v instanceof Mob m) m.getNavigation().stop();
        if (v.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.CRIT, v.getX(), v.getY() + v.getBbHeight() + 0.3, v.getZ(), 10, 0.3, 0.1, 0.3, 0.05);
    }

    /** The target and its friends nearby (who were after the caster's side) fight other enemies for a while. */
    public static void confuse(LivingEntity v, Entity caster) {
        long now = v.level().getGameTime();
        confused++;
        if (v instanceof ServerPlayer p) {
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, CONFUSE_TICKS, 0));
            p.displayClientMessage(Component.literal("Confused!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return;
        }
        List<Mob> group = v.level().getEntitiesOfClass(Mob.class, v.getBoundingBox().inflate(12), m -> m.isAlive()
                && (m == v || m.getTarget() != null && (m.getTarget() == caster || sameSide(m.getTarget(), caster))) && !Distortion.immune(m, Distortion.Kind.CASTER));
        for (Mob m : group) {
            m.getPersistentData().putLong(CONFUSED, now + CONFUSE_TICKS);
            retarget(m, false);
            if (m.level() instanceof ServerLevel l) l.sendParticles(new DustParticleOptions(new Vector3f(0.7F, 0.4F, 1F), 1.2F), m.getX(), m.getY() + m.getBbHeight() + 0.2, m.getZ(), 8, 0.3, 0.2, 0.3, 0);
        }
    }

    public static void crazy(LivingEntity v) {
        long now = v.level().getGameTime();
        v.getPersistentData().putLong(CRAZY, now + CRAZY_TICKS);
        crazed++;
        if (v instanceof ServerPlayer p) {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, CRAZY_TICKS, 0));
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, CRAZY_TICKS, 0));
            p.displayClientMessage(Component.literal("Something in you snaps - everyone looks like an enemy!").withStyle(ChatFormatting.DARK_RED), true);
            return;
        }
        if (v instanceof Mob m) retarget(m, true);
        if (v.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.ANGRY_VILLAGER, v.getX(), v.getY() + v.getBbHeight() + 0.2, v.getZ(), 6, 0.3, 0.2, 0.3, 0);
    }

    /** On the caster's side: the caster itself, its owner / bots / party. */
    private static boolean sameSide(Entity t, Entity caster) {
        if (t == caster) return true;
        if (caster instanceof Player cp) {
            if (t instanceof com.xenowarriors.bot.PartyBotEntity b) return cp.getUUID().equals(b.ownerId());
            if (t instanceof Player tp) return com.xenowarriors.party.Parties.sameParty(tp, cp);
        }
        if (caster instanceof com.xenowarriors.bot.PartyBotEntity cb) return t instanceof Player tp ? tp.getUUID().equals(cb.ownerId()) : t instanceof com.xenowarriors.bot.PartyBotEntity b && cb.ownerId() != null && cb.ownerId().equals(b.ownerId());
        return false;
    }

    /**
     * A new target: confused - the nearest other enemy (never a player or anyone's bot); mad - whoever's nearest, friend
     * or foe. Nobody there: it just stands about.
     */
    private static void retarget(Mob m, boolean anyone) {
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (LivingEntity o : m.level().getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(16), o -> o != m && o.isAlive() && !(o instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            if (!anyone && (o instanceof Player || o instanceof com.xenowarriors.bot.PartyBotEntity || !(o instanceof Enemy || o instanceof Mob om && om.getTarget() != null))) continue;
            double d = o.distanceToSqr(m);
            if (d < bd) { bd = d; best = o; }
        }
        m.setTarget(best);
    }

    /** Dizzy: can't attack. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent e) {
        if (e.getEntity().level().isClientSide) return;
        Entity a = attacker(e.getSource().getEntity());
        if (a instanceof Mob m && has(m, DIZZY)) e.setCanceled(true);
    }

    /** Twice a second: a dizzy one stands reeling; a confused / mad one keeps on its new target; when it wears off it forgets a friend it was hitting. */
    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Mob m) || m.level().isClientSide || m.tickCount % 10 != 3) return;
        var t = m.getPersistentData();
        if (!t.contains(DIZZY) && !t.contains(CONFUSED) && !t.contains(CRAZY)) return;
        long now = m.level().getGameTime();
        if (t.getLong(DIZZY) > now) {
            m.getNavigation().stop();
            if (m.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.CRIT, m.getX(), m.getY() + m.getBbHeight() + 0.3, m.getZ(), 3, 0.25, 0.05, 0.25, 0);
        } else if (t.contains(DIZZY)) t.remove(DIZZY);
        boolean conf = t.getLong(CONFUSED) > now, mad = t.getLong(CRAZY) > now;
        if (conf || mad) {
            LivingEntity tg = m.getTarget();
            boolean bad = tg == null || !tg.isAlive() || (!mad && (tg instanceof Player || tg instanceof com.xenowarriors.bot.PartyBotEntity));
            if (bad || m.tickCount % 40 == 3) retarget(m, mad);
        }
        if (!conf && t.contains(CONFUSED)) { t.remove(CONFUSED); if (m.getTarget() instanceof Mob om && !(om instanceof com.xenowarriors.bot.PartyBotEntity) && om instanceof Enemy) m.setTarget(null); }
        if (!mad && t.contains(CRAZY)) { t.remove(CRAZY); if (m.getTarget() instanceof Mob om && om instanceof Enemy) m.setTarget(null); }
    }
}
