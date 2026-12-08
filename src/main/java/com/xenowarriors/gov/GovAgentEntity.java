package com.xenowarriors.gov;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Government people. Workers (lab coats) and C2 guards (helmets, armor). No elements, no KAs - human modifications
 * instead, like Kyle's: SPEED (dashes), PHASE (invisible, hits pass through until he's been hit a few times),
 * ATTACK MODE (powers up when hurt), ARMOR plating (tanky, slow), SCANNER eye (sees through invisibility, calls guards),
 * JUMP boosters (big leaps). Guards leave you alone until you're caught: breaking things or opening containers in
 * a facility (or hitting anyone there) makes you wanted, and every guard around comes for you.
 */
public class GovAgentEntity extends PathfinderMob {
    public static final int SPEED = 1, PHASE = 2, ATTACK_MODE = 4, ARMOR = 8, SCANNER = 16, JUMP = 32;
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(GovAgentEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MODS = SynchedEntityData.defineId(GovAgentEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GUARD = SynchedEntityData.defineId(GovAgentEntity.class, EntityDataSerializers.BOOLEAN);
    /** Out to fight: a story mission's soldier or a raid's (not in Aurora City) - they go for you and count as enemies. */
    private static final EntityDataAccessor<Boolean> HOSTILE = SynchedEntityData.defineId(GovAgentEntity.class, EntityDataSerializers.BOOLEAN);
    private BlockPos post;
    private int phaseHits, dashCd, attackModeAt = -1;
    /** Panic (its Karma Scanner broke): runs from `panicFrom` until this game time. */
    private long panicUntil;
    private java.util.UUID panicFrom;
    private Vec3 panicFromPos;
    /** In a training fight (Tower, Journey, VR) a guard whose scanner broke flees, then vanishes at this game time (-1: not). */
    private long vanishAt = -1;

    /** Its body turns smoothly as it sets off (no spinning round on the spot). */
    @Override
    protected net.minecraft.world.entity.ai.control.BodyRotationControl createBodyControl() { return new com.xenowarriors.entity.SmoothBodyControl(this); }

    public GovAgentEntity(EntityType<? extends GovAgentEntity> type, Level level) {
        super(type, level);
        this.moveControl = new com.xenowarriors.entity.SmoothMoveControl(this);   // (no snapping round at path corners)
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ARMOR, 4);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, 0);
        entityData.define(MODS, 0);
        entityData.define(GUARD, true);
        entityData.define(HOSTILE, false);
    }

    /**
     * Hostile: soldiers in a story mission or a raid attack players on sight and are enemies to everyone's targeting
     * (combos, skills, bots). The ones that spawn on their own - and anyone in Aurora City - stay peaceful unless provoked.
     */
    public boolean hostile() { return guard() && entityData.get(HOSTILE); }

    /** Anything that's a hostile Government soldier (see hostile()). */
    public static boolean hostileGov(net.minecraft.world.entity.Entity e) { return e instanceof GovAgentEntity g && g.hostile() && !g.panicking(); }

    /** Hostile or not, as things are now (server; once a second on its own). */
    public void refreshHostile() { boolean h = shouldBeHostile(); if (h != entityData.get(HOSTILE)) entityData.set(HOSTILE, h); }

    /** Should be hostile now (server): from a story mission or a raid, and not in Aurora City. */
    boolean shouldBeHostile() {
        boolean fighter = getTags().contains(com.xenowarriors.story.StoryRun.FOE_TAG) || getTags().contains(com.xenowarriors.faction.FactionJobArenas.TAG) || com.xenowarriors.raid.FactionRaids.isRaider(this);
        return fighter && !com.xenowarriors.recarnet.Recarnet.inAurora(level(), blockPosition());
    }

    public boolean guard() { return entityData.get(GUARD); }
    public int mods() { return entityData.get(MODS); }
    public boolean has(int mod) { return (mods() & mod) != 0; }
    public String look() { return (guard() ? "gov_guard_" : "gov_worker_") + (entityData.get(VARIANT) % 2 + 1); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new PanicRunGoal());
        goalSelector.addGoal(1, new GunGoal());
        // riding in a vehicle (the patrol truck): a guard with no gun drawn fires his sidearm from the seat
        goalSelector.addGoal(1, new com.xenowarriors.npc.NpcRangedGoal(this, com.xenowarriors.npc.NpcRangedGoal.Kind.BULLET, 22, 1.5, 20) {
            @Override public boolean canUse() { return guard() && !hasGun() && !panicking() && getVehicle() instanceof com.xenowarriors.vehicle.VehicleEntity && super.canUse(); }
            @Override public boolean canContinueToUse() { return canUse(); }
        });
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true) {
            @Override public boolean canUse() { return guard() && !hasGun() && !panicking() && super.canUse(); }
            @Override public boolean canContinueToUse() { return !panicking() && super.canContinueToUse(); }
        });
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 10F, 1.0, 1.35, p -> !guard() && GovFacilities.wanted((Player) p)));
        goalSelector.addGoal(3, new com.xenowarriors.npc.rebuild.RebuildGoal(this));   // (Aurora City: putting it back together)
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) { @Override public boolean canUse() { return guard() && !panicking() && super.canUse(); } }.setAlertOthers(GovAgentEntity.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                p -> guard() && !panicking() && (hostile() && !((Player) p).isCreative() || GovFacilities.wanted((Player) p) || com.xenowarriors.faction.Reputation.hostile((Player) p, com.xenowarriors.faction.Faction.GOV) && !com.xenowarriors.item.IdCards.govCleared((Player) p))
                        && !com.xenowarriors.race.RacePassives.govIgnores((Player) p, this)));    // (Modified Humans: Government ID)
    }

    /** (Tower boss) a Government Commander: every human mod but Phase, much tougher. */
    public void makeCommander(float hp, float dmg) {
        entityData.set(MODS, SPEED | ATTACK_MODE | ARMOR | SCANNER | JUMP);
        removeEffect(MobEffects.INVISIBILITY);              // (in case its first roll gave it Phase)
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(dmg);
        getAttribute(Attributes.ARMOR).setBaseValue(16);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.8);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.32);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, 0F);
        setHealth(getMaxHealth());
        restrictTo(blockPosition(), 40);
        GovScanning.give(this, KarmaScanner.Tier.ELITE, random.nextBoolean() ? -1 : KarmaScanner.BLACK);     // (Commanders: an Elite scanner)
    }

    // ---------------------------------------------------------------- panic (its Karma Scanner broke)

    public boolean panicking() { return panicUntil > level().getGameTime(); }

    /** Drop the fight and run from `from` for `ticks`. */
    public void panic(LivingEntity from, int ticks) {
        panicUntil = level().getGameTime() + ticks;
        panicFrom = from == null ? null : from.getUUID();
        panicFromPos = from == null ? position() : from.position();
        setTarget(null);
        setLastHurtByMob(null);
        setAggressive(false);
        getNavigation().stop();
        clearRestriction();                      // (it runs past its post)
    }

    /**
     * Panic in a training fight: flee from `from` for `ticks`, then teleport out of the fight (see {@link #vanish}). The
     * wave / floor / battle counts it as gone, like a defeat - but it's no kill: no drops, XP or Collection credit.
     */
    public void panicAndVanish(LivingEntity from, int ticks) {
        panic(from, ticks + 40);
        vanishAt = level().getGameTime() + ticks;
    }

    public boolean vanishing() { return vanishAt >= 0; }

    /** (Tests) log where a guard's target is dropped, this many more times. */
    public static int traceTargets;

    /** A panicking guard takes no new target (the Tower and Journey arenas re-aim every enemy at you every few ticks). */
    @Override
    public void setTarget(LivingEntity t) {
        if (t == null && getTarget() != null && traceTargets > 0 && !level().isClientSide) {   // (tests: who keeps dropping a guard's target)
            traceTargets--;
            com.xenowarriors.XenoWarriors.LOGGER.info("XW-TEST gov target dropped (" + getTarget().getType().toShortString() + ")", new Throwable());
        }
        if (t != null && panicking()) return;
        super.setTarget(t);
    }

    /** Poof: gone from the fight (discarded, so no death drops or XP). */
    public void vanish() {
        vanishAt = -1;
        if (level() instanceof ServerLevel l) {
            l.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 24, 0.35, 0.6, 0.35, 0.04);
            l.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1, getZ(), 30, 0.3, 0.8, 0.3, 0.1);
            l.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.9F, 1.3F);
            com.xenowarriors.XenoWarriors.LOGGER.info("Gov: {} fled a training fight and vanished at {}", getName().getString(), blockPosition().toShortString());
        }
        discard();
    }

    /** Runs flat out away from what broke its scanner, sweating, until the panic wears off; then back to its post. */
    private class PanicRunGoal extends net.minecraft.world.entity.ai.goal.Goal {
        PanicRunGoal() { setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.TARGET)); }
        @Override public boolean canUse() { return panicking(); }
        @Override public void start() { run(); }
        @Override public void stop() {
            getNavigation().stop();
            if (post != null) restrictTo(post, 20);
        }
        @Override public void tick() {
            setTarget(null);
            if (level() instanceof ServerLevel l && panicFrom != null && l.getEntity(panicFrom) instanceof LivingEntity f) panicFromPos = f.position();
            if (getNavigation().isDone() || tickCount % 20 == 0) run();
            if (tickCount % 6 == 0 && level() instanceof ServerLevel l)
                l.sendParticles(ParticleTypes.SPLASH, getX(), getEyeY() + 0.2, getZ(), 4, 0.2, 0.1, 0.2, 0.05);   // (sweating)
        }
        private void run() {
            Vec3 from = panicFromPos == null ? position() : panicFromPos;
            Vec3 to = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(GovAgentEntity.this, 16, 7, from);
            if (to == null) { Vec3 d = position().subtract(from); d = d.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : d.normalize(); to = position().add(d.scale(10)); }
            getNavigation().moveTo(to.x, to.y, to.z, 1.5);
        }
    }

    /** A worker or guard with its modifications. */
    public void setup(boolean guard, int variant, BlockPos post) {
        entityData.set(GUARD, guard);
        entityData.set(VARIANT, variant);
        this.post = post.immutable();
        restrictTo(post, 20);
        int[] all = {SPEED, PHASE, ATTACK_MODE, ARMOR, SCANNER, JUMP};
        int m;
        if (guard) {
            m = all[random.nextInt(all.length)];
            if (random.nextInt(3) == 0) m |= all[random.nextInt(all.length)];
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(random.nextBoolean() ? Items.IRON_SWORD : Items.IRON_AXE));
            setDropChance(EquipmentSlot.MAINHAND, 0.05F);
        } else m = random.nextBoolean() ? SCANNER : SPEED;
        entityData.set(MODS, m);
        if ((m & ARMOR) != 0) {
            getAttribute(Attributes.ARMOR).setBaseValue(14);
            getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.7);
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.22);
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
            setHealth(40);
        }
        if ((m & SPEED) != 0) getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.34);
        if ((m & PHASE) != 0) addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, -1, 0, false, false));
        if (!guard) getAttribute(Attributes.MAX_HEALTH).setBaseValue(18);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance d, MobSpawnType reason, SpawnGroupData data, CompoundTag tag) {
        if (mods() == 0) setup(random.nextInt(3) != 0, random.nextInt(2), blockPosition());
        return super.finalizeSpawn(level, d, reason, data, tag);
    }

    // ---------------------------------------------------------------- guns (with TACZ installed)

    private boolean gunDrawn;
    private int burst;
    /** (Tests) the gun goal: started, ticked, couldn't see its target, pulled the trigger. */
    public static int gunStarts, gunTicks, gunBlind, gunFires;

    public boolean hasGun() { return com.xenowarriors.compat.TaczGuns.isGun(getMainHandItem()); }

    public static final int RANK_RIFLE = 0, RANK_HEAVY = 1, RANK_MARKSMAN = 2;
    public int rank() { return getPersistentData().getInt("xw_gov_rank"); }

    public boolean skyAmmo() { return getPersistentData().getBoolean("xw_sky_ammo"); }

    /** Some guards carry a gun (Heavy Gunners and Marksmen load Sky Rounds, and a few riflemen). Rolled once per guard. */
    private void armWithGun() {
        var t = getPersistentData();
        if (t.getBoolean("xw_gun_rolled") || !guard() || !com.xenowarriors.compat.TaczGuns.available()) return;
        t.putBoolean("xw_gun_rolled", true);
        if (random.nextFloat() >= 0.7F) return;
        // ranks: most carry a standard gun; Heavy Gunners a machine gun or shotgun, Marksmen a sniper rifle
        float r = random.nextFloat();
        int rank = r < 0.12F ? RANK_MARKSMAN : r < 0.3F ? RANK_HEAVY : RANK_RIFLE;
        String id = com.xenowarriors.compat.TaczGuns.pick(rank == RANK_MARKSMAN ? com.xenowarriors.compat.TaczGuns.SNIPER_GUNS
                : rank == RANK_HEAVY ? com.xenowarriors.compat.TaczGuns.HEAVY_GUNS : com.xenowarriors.compat.TaczGuns.GOV_GUNS, random);
        if (id == null) return;
        net.minecraft.world.item.ItemStack g = com.xenowarriors.compat.TaczGuns.gun(id, 30);
        if (g.isEmpty()) return;
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, g);
        // guns drop more often now - the stronger the gun, the rarer the drop
        setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, rank == RANK_MARKSMAN ? 0.03F : rank == RANK_HEAVY ? 0.06F : 0.15F);
        t.putInt("xw_gov_rank", rank);
        if (rank == RANK_HEAVY) {                                              // heavier armour, more health
            setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(Items.IRON_CHESTPLATE));
            setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(Items.IRON_HELMET));
            setDropChance(net.minecraft.world.entity.EquipmentSlot.CHEST, 0F); setDropChance(net.minecraft.world.entity.EquipmentSlot.HEAD, 0F);
            var hp = getAttribute(Attributes.MAX_HEALTH); if (hp != null) { hp.setBaseValue(hp.getBaseValue() + 20); setHealth(getMaxHealth()); }
            setCustomName(net.minecraft.network.chat.Component.literal("Gov Heavy Gunner"));
        } else if (rank == RANK_MARKSMAN) setCustomName(net.minecraft.network.chat.Component.literal("Gov Marksman"));
        if (rank != RANK_RIFLE || random.nextFloat() < 0.15F) t.putBoolean("xw_sky_ammo", true);   // (Sky Rounds: the elite ranks always, a few riflemen)
    }

    /** Keeps 6-16 blocks away and fires in bursts while it can see its target. */
    private class GunGoal extends net.minecraft.world.entity.ai.goal.Goal {
        GunGoal() { setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean requiresUpdateEveryTick() { return true; }   // (its burst timing counts ticks: ticked every other one, "every 4th tick" could never come round)
        @Override public boolean canUse() { return guard() && hasGun() && !panicking() && getTarget() != null && getTarget().isAlive(); }
        private int aim;
        @Override public void start() { aim = 0; gunStarts++; }
        @Override public void stop() { getNavigation().stop(); }
        @Override public void tick() {
            LivingEntity t = getTarget();
            gunTicks++;
            if (t == null) return;
            if (aim++ < 30) { getLookControl().setLookAt(t, 30F, 30F); return; }     // raise the gun and aim first (a warning)
            getLookControl().setLookAt(t, 30F, 30F);
            double dist = distanceTo(t);
            boolean see = getSensing().hasLineOfSight(t);
            int rank = rank();
            double far = rank == RANK_MARKSMAN ? 30 : 16, near = rank == RANK_MARKSMAN ? 12 : rank == RANK_HEAVY ? 4 : 6;
            if (!see || dist > far) getNavigation().moveTo(t, 1.0);
            else if (dist < near) {
                Vec3 away = position().add(position().subtract(t.position()).normalize().scale(5));
                getNavigation().moveTo(away.x, away.y, away.z, 1.1);
            } else getNavigation().stop();
            burst = (burst + 1) % 60;
            if (!see) gunBlind++;
            if (rank == RANK_MARKSMAN) { if (!see || burst != 0) return; }   // one careful shot every 3 s
            else if (!see || burst >= (rank == RANK_HEAVY ? 40 : 16) || tickCount % (rank == RANK_HEAVY ? 3 : 4) != 0) return;   // short, slow bursts (4 shots) then a 2 s pause; Heavy Gunners spray longer
            if (!gunDrawn) { com.xenowarriors.compat.TaczGuns.draw(GovAgentEntity.this); gunDrawn = true; return; }
            Vec3 d = t.getBoundingBox().getCenter().subtract(getEyePosition());
            float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90F) + (random.nextFloat() - .5F) * 12F;
            float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))) + (random.nextFloat() - .5F) * 8F;
            setYRot(yaw); yBodyRot = yaw; yHeadRot = yaw; setXRot(pitch);
            gunFires++;
            com.xenowarriors.compat.TaczGuns.fire(GovAgentEntity.this, pitch, yaw);   // (unlimited ammo, a reload each magazine; draws / works the bolt as needed)
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tickCount % 20 == 3) refreshHostile();
        if (!level().isClientSide && tickCount % 20 == 9 && getTags().contains(com.xenowarriors.npc.rebuild.VillageRebuild.CREW)) {   // (a rebuild crew: off home a minute after the work's done)
            int idle = com.xenowarriors.npc.rebuild.VillageRebuild.spotFor(this) == null && getTarget() == null ? getPersistentData().getInt("xw_crew_idle") + 1 : 0;
            getPersistentData().putInt("xw_crew_idle", idle);
            if (idle > 60) discard();
        }
        if (level().isClientSide) return;
        ServerLevel l = (ServerLevel) level();
        if (tickCount == 10) armWithGun();
        if (tickCount == 12) GovScanning.equip(this);
        if (vanishAt >= 0 && l.getGameTime() >= vanishAt && isAlive()) { vanish(); return; }
        GovScanning.tick(this);
        if (tickCount == 20 && hasGun()) { com.xenowarriors.compat.TaczGuns.draw(this); gunDrawn = true; }
        LivingEntity t = getTarget();
        if (dashCd > 0) dashCd--;
        if (t != null && t.isAlive() && !panicking()) {          // (panicking: no dashes / leaps at anyone - in the Tower and Journey arenas re-aim everything at you every few ticks)
            double dist = distanceTo(t);
            // SPEED: a burst across the room
            if (has(SPEED) && dashCd == 0 && dist > 4 && dist < 14) {
                Vec3 d = t.position().subtract(position()).normalize();
                setDeltaMovement(d.x * 1.3, 0.15, d.z * 1.3); hurtMarked = true; dashCd = 60;
                l.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.5, getZ(), 8, 0.3, 0.2, 0.3, 0.02);
                l.playSound(null, blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 0.7F, 1.6F);
            }
            // JUMP boosters: a big leap onto them
            if (has(JUMP) && dashCd == 0 && onGround() && dist > 3 && dist < 12) {
                Vec3 d = t.position().subtract(position());
                setDeltaMovement(d.x * 0.16, 0.85, d.z * 0.16); hurtMarked = true; dashCd = 80;
                l.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 10, 0.2, 0.05, 0.2, 0.02);
                l.playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.HOSTILE, 0.7F, 1.2F);
            }
        }
        // SCANNER: shows hidden intruders and calls the guards
        if (has(SCANNER) && tickCount % 20 == 0) {
            for (Player p : l.getEntitiesOfClass(Player.class, getBoundingBox().inflate(16), p -> GovFacilities.wanted(p))) {
                p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
                if (!guard() && tickCount % 100 == 0) GovFacilities.alarm(l, blockPosition(), p, "Intruder spotted!");
            }
            l.sendParticles(new DustParticleOptions(new Vector3f(1F, .2F, .2F), 0.6F), getX(), getEyeY(), getZ(), 1, 0.05, 0.05, 0.05, 0);
        }
        // PHASE: comes back after a while unhit
        if (has(PHASE) && phaseHits >= 3 && tickCount % 300 == 0) { phaseHits = 0; addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, -1, 0, false, false)); }
        if (attackModeAt >= 0 && tickCount % 4 == 0) l.sendParticles(new DustParticleOptions(new Vector3f(1F, .15F, .1F), 1F), getX(), getY() + 1, getZ(), 2, 0.3, 0.6, 0.3, 0);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (!level().isClientSide) {
            // PHASE: the first few hits pass right through him (he flickers visible a bit more each time)
            if (has(PHASE) && phaseHits < 3 && src.getEntity() != null) {
                phaseHits++;
                ((ServerLevel) level()).sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1, getZ(), 12, 0.3, 0.6, 0.3, 0.05);
                playSound(SoundEvents.ENDERMAN_TELEPORT, 0.5F, 1.8F);
                if (phaseHits >= 3) removeEffect(MobEffects.INVISIBILITY);
                if (src.getEntity() instanceof Player p) GovFacilities.makeWanted(p, "attacked Government staff");
                return false;
            }
            if (src.getEntity() instanceof Player p) GovFacilities.makeWanted(p, "attacked Government staff");
        }
        boolean r = super.hurt(src, amount);
        if (r && !level().isClientSide && isAlive()) GovScanning.onHurt(this, src, amount);
        // ATTACK MODE: at half health he switches it on
        if (r && has(ATTACK_MODE) && attackModeAt < 0 && getHealth() < getMaxHealth() / 2) {
            attackModeAt = tickCount;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, -1, 1, false, true));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, -1, 1, false, true));
            if (level() instanceof ServerLevel l) for (ServerPlayer p : l.players()) if (p.distanceToSqr(this) < 30 * 30)
                p.displayClientMessage(Component.literal(getName().getString() + ": ATTACK MODE").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
            playSound(SoundEvents.BEACON_POWER_SELECT, 1F, 0.6F);
        }
        return r;
    }

    @Override
    protected Component getTypeName() {
        return Component.literal(guard() ? "Government Guard" : "Government Worker");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", entityData.get(VARIANT));
        tag.putInt("Mods", mods());
        tag.putBoolean("Guard", guard());
        if (post != null) tag.putLong("Post", post.asLong());
        if (panicking()) tag.putLong("PanicUntil", panicUntil);
        if (vanishAt >= 0) tag.putLong("VanishAt", vanishAt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(VARIANT, tag.getInt("Variant"));
        entityData.set(MODS, tag.getInt("Mods"));
        entityData.set(GUARD, tag.getBoolean("Guard"));
        if (tag.contains("Post")) { post = BlockPos.of(tag.getLong("Post")); restrictTo(post, 20); }
        if (tag.contains("PanicUntil")) { panicUntil = tag.getLong("PanicUntil"); clearRestriction(); }
        if (tag.contains("VanishAt")) vanishAt = tag.getLong("VanishAt");
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    /** (Tests) rounds dropped with soldiers' guns. */
    public static int ammoDropped, skyDropped;
    /** How often a Sky Rounds soldier drops a few of them. */
    public static float SKY_DROP = 0.3F;

    /** Guards sometimes carry a Gov Keycard (opens a facility vault). */
    @Override
    protected void dropCustomDeathLoot(net.minecraft.world.damagesource.DamageSource src, int looting, boolean hit) {
        ItemStack gun = com.xenowarriors.compat.TaczGuns.isGun(getMainHandItem()) ? getMainHandItem().copy() : ItemStack.EMPTY;
        super.dropCustomDeathLoot(src, looting, hit);
        if (!gun.isEmpty() && getMainHandItem().isEmpty()) {                       // (its gun dropped: two magazines' worth of its rounds with it)
            int mag = com.xenowarriors.compat.TaczGuns.stats(gun)[0];
            int n = Math.max(24, Math.min(90, mag * 2 + random.nextInt(Math.max(1, mag))));
            while (n > 0) {
                ItemStack ammo = com.xenowarriors.compat.TaczGuns.ammoFor(gun, Math.min(n, 64));
                if (ammo.isEmpty() || ammo.getCount() <= 0) break;
                n -= ammo.getCount();
                spawnAtLocation(ammo);
                ammoDropped += ammo.getCount();
            }
        }
        if (!gun.isEmpty() && skyAmmo() && random.nextFloat() < SKY_DROP + looting * 0.05F) {   // (now and then a few of its Sky Rounds)
            ItemStack sky = com.xenowarriors.compat.SkyTechRounds.forGun(gun, 4 + random.nextInt(9));
            if (!sky.isEmpty()) { spawnAtLocation(sky); skyDropped += sky.getCount(); }
        }
        if (hit && guard() && random.nextFloat() < 0.08F + looting * 0.03F) spawnAtLocation(GovItems.KEYCARD.get());
    }
}
