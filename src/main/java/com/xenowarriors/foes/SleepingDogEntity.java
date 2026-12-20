package com.xenowarriors.foes;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Sleeping Dog: a Distortion's Vessel shaped like a big dog, curled up asleep. Asleep it doesn't move and only
 * blows snot bubbles at you (a little damage, a little slowness). Once a fight with it starts, it wakes by itself after
 * 30 seconds - beat it before then and it's easy. Awake it's ENRAGED for 20 seconds: no knockback, dashing at you
 * again and again. After that it calms into an ordinary enemy (it takes knockback, walks up and bites).
 */
public class SleepingDogEntity extends PathfinderMob implements Enemy {
    public static final int SLEEP = 0, RAGE = 1, NORMAL = 2;
    /** Ticks of fighting before it wakes, and how long the rage lasts. */
    public static final int WAKE_AFTER = 20 * 30, RAGE_TICKS = 20 * 20, BUBBLE_EVERY = 40, DASH_EVERY = 30;
    public static final String SNOT = "xw_snot";
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(SleepingDogEntity.class, EntityDataSerializers.INT);
    /** Ticks since the fight began (-1: not yet), ticks of rage left. */
    private int fightTicks = -1, rageLeft;
    /** (Tests) */
    public static int bubbles, wakes, dashes, calms;
    /** (Tests) a shorter wait before it wakes (-1: the usual). */
    public static int testWakeAfter = -1;

    public SleepingDogEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 90).add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ARMOR, 6).add(Attributes.ATTACK_KNOCKBACK, 0.6);
    }

    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(STATE, SLEEP); }

    public int state() { return entityData.get(STATE); }
    public boolean asleep() { return state() == SLEEP; }
    public boolean enraged() { return state() == RAGE; }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true) {
            @Override public boolean canUse() { return !asleep() && super.canUse(); }
            @Override public boolean canContinueToUse() { return !asleep() && super.canContinueToUse(); }
        });
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (asleep() && tickCount % 30 == 0)                               // (z's drifting up)
                level().addParticle(ParticleTypes.NOTE, getX(), getY() + 1.1, getZ(), 0.1, 0, 0);
            if (enraged() && random.nextInt(2) == 0)
                level().addParticle(ParticleTypes.ANGRY_VILLAGER, getRandomX(0.6), getY() + 1 + random.nextDouble() * 0.5, getRandomZ(0.6), 0, 0, 0);
            return;
        }
        LivingEntity t = getTarget();
        if (t != null && (!t.isAlive() || t instanceof Player p && (p.isCreative() || p.isSpectator()))) { setTarget(null); t = null; }
        if (fightTicks < 0 && (t != null && distanceTo(t) < 16 || getLastHurtByMob() != null)) fightTicks = 0;   // (the fight's on: the clock to waking starts)
        switch (state()) {
            case SLEEP -> {
                getNavigation().stop();
                setDeltaMovement(0, getDeltaMovement().y, 0);
                if (fightTicks >= 0 && ++fightTicks >= (testWakeAfter >= 0 ? testWakeAfter : WAKE_AFTER)) wake();
                else if (t != null && tickCount % BUBBLE_EVERY == 0 && distanceTo(t) < 14 && hasLineOfSight(t)) bubble(t);
                if (tickCount % 60 == 0) level().playSound(null, blockPosition(), SoundEvents.WOLF_PANT, SoundSource.HOSTILE, 0.5F, 0.6F);   // (snoring)
            }
            case RAGE -> {
                if (--rageLeft <= 0) calm();
                else if (t != null && tickCount % DASH_EVERY == 0 && distanceTo(t) > 2.5) dash(t);
            }
            default -> {}
        }
    }

    /** A snot bubble, blown at them. */
    private void bubble(LivingEntity t) {
        Snowball s = new Snowball(level(), this);
        s.setItem(new ItemStack(Items.SLIME_BALL));
        s.addTag(SNOT);
        s.setPos(getX(), getY() + 0.55, getZ());
        Vec3 to = t.getEyePosition().subtract(s.position());
        s.shoot(to.x, to.y + to.horizontalDistance() * 0.12, to.z, 0.9F, 2F);
        level().addFreshEntity(s);
        bubbles++;
        level().playSound(null, blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.HOSTILE, 0.8F, 1.4F);
    }

    /** Hit by a snot bubble: a little damage, scaled with its level, and slowed. */
    public static void snotHit(LivingEntity owner, LivingEntity hit) {
        float dmg = 2F * (owner == null ? 1F : com.xenowarriors.scaling.EnemyScaling.damageMult(owner));
        hit.hurt(owner == null ? hit.damageSources().generic() : hit.damageSources().mobProjectile(owner, owner), dmg);
        hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
    }

    private void wake() {
        entityData.set(STATE, RAGE);
        rageLeft = RAGE_TICKS;
        wakes++;
        level().playSound(null, blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.HOSTILE, 1.5F, 0.6F);
        level().playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.8F, 1.3F);
        if (level() instanceof ServerLevel s) {
            s.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + 1.2, getZ(), 12, 0.6, 0.4, 0.6, 0);
            for (ServerPlayer p : s.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(32)))
                p.displayClientMessage(Component.literal("The Sleeping Dog wakes up - ENRAGED!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
        }
    }

    private void calm() {
        entityData.set(STATE, NORMAL);
        calms++;
        level().playSound(null, blockPosition(), SoundEvents.WOLF_WHINE, SoundSource.HOSTILE, 1F, 0.8F);
    }

    /** Enraged: a lunge straight at them. */
    private void dash(LivingEntity t) {
        Vec3 to = t.position().subtract(position());
        Vec3 flat = new Vec3(to.x, 0, to.z);
        if (flat.lengthSqr() < 1.0E-4) return;
        double sp = Math.min(1.8, 0.7 + flat.length() * 0.1);
        setDeltaMovement(flat.normalize().scale(sp).add(0, 0.25, 0));
        hurtMarked = true;
        dashes++;
        getLookControl().setLookAt(t);
        level().playSound(null, blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.HOSTILE, 1F, 1.2F);
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (enraged()) return;                                                 // (enraged: nothing moves it)
        super.knockback(strength, x, z);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        boolean ok = super.hurt(src, amount);
        if (ok && fightTicks < 0) fightTicks = 0;
        return ok;
    }

    /** Now and then a Full Moon Crystal. */
    @Override
    protected void dropCustomDeathLoot(DamageSource src, int looting, boolean hit) {
        super.dropCustomDeathLoot(src, looting, hit);
        if (random.nextFloat() < 0.3F + 0.05F * looting) spawnAtLocation(new ItemStack(com.xenowarriors.item.ModItems.FULL_MOON_CRYSTAL.get()));
    }

    @Override public boolean removeWhenFarAway(double d) { return !hasCustomName() && fightTicks < 0 && super.removeWhenFarAway(d); }

    /** (Tests) wakes it now. */
    public void wakeForTest() { if (asleep()) wake(); }
    public void rageEndForTest() { if (enraged()) rageLeft = 1; }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("DogState", state()); t.putInt("DogFight", fightTicks); t.putInt("DogRage", rageLeft);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        entityData.set(STATE, Math.max(SLEEP, Math.min(NORMAL, t.getInt("DogState"))));
        fightTicks = t.contains("DogFight") ? t.getInt("DogFight") : -1;
        rageLeft = t.getInt("DogRage");
    }
}
