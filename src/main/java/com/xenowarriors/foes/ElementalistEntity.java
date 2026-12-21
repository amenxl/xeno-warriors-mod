package com.xenowarriors.foes;

import com.xenowarriors.ka.Element;
import com.xenowarriors.ka.Elements;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Spell Caster (the Elementalists): a rogue who already has both their elements ("everyone eventually gets two") and hunts strong
 * Karma users at night. They switch between the two after every cast - bolts, waves, charged blasts you can clash -
 * and fight hand to hand between. Beaten, they may leave an Element Crystal of one of their elements.
 */
public class ElementalistEntity extends PathfinderMob implements Enemy {
    private static final EntityDataAccessor<String> ELS = SynchedEntityData.defineId(ElementalistEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(ElementalistEntity.class, EntityDataSerializers.INT);
    /** Someone's own look instead (the story: Chipped Zane looks like Zane - "char_zane"); "" for the spell caster's. */
    private static final EntityDataAccessor<String> LOOK_KEY = SynchedEntityData.defineId(ElementalistEntity.class, EntityDataSerializers.STRING);
    /** The Spell Caster: hooded, a shadow face with glowing button eyes and a wide grin (tools/xw/npcs/foes.py). */
    public static final String[] LOOKS = {"spellcaster"};
    private long lastCd = -1;

    public ElementalistEntity(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 44).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ARMOR, 4);
    }

    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(ELS, ""); entityData.define(LOOK, 0); entityData.define(LOOK_KEY, ""); }

    public void setLookKey(String key) { entityData.set(LOOK_KEY, key == null ? "" : key); }

    public String look() { String k = entityData.get(LOOK_KEY); if (!k.isEmpty()) return k; return LOOKS[Math.floorMod(entityData.get(LOOK), LOOKS.length)]; }

    public Element first() { String[] a = entityData.get(ELS).split(","); return a.length > 0 ? Element.byId(a[0]) : null; }
    public Element second() { String[] a = entityData.get(ELS).split(","); return a.length > 1 ? Element.byId(a[1]) : null; }

    /** Two different elements, a look, a name. */
    public void setup(Element a, Element b, int look) {
        entityData.set(ELS, a.id() + "," + b.id());
        entityData.set(LOOK, look);
        Elements.give(this, a);
        setCustomName(Component.literal(a.title() + " / " + b.title() + " Spell Caster").withStyle(st -> st.withColor(a.color)));
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);                     // (its staff is part of its robes)
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new KeepRangeGoal());                          // (casting from afar: up close only when cornered)
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> !((Player) p).isCreative() && !p.isSpectator()));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, com.xenowarriors.bot.PartyBotEntity.class, 10, true, false, e -> true));
        // (the type triangle: they hunt C-souls - their elements burn them)
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, com.xenowarriors.corrupted.CorruptedSoulEntity.class, 10, true, false, e -> true));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, com.xenowarriors.corrupted.CorruptedVillagerEntity.class, 10, true, false, e -> true));
    }

    /** Most Spell Casters (7 in 10) fight from afar; all of them do when other enemies are about. */
    private final boolean keepsAway = random.nextFloat() < 0.7F;
    /** (Tests) ticks spent backing off to range. */
    public static int backedOff;

    /** Other enemies near it (or near whoever it's fighting) to do the close work. */
    boolean company(LivingEntity t) {
        return !level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, getBoundingBox().inflate(14),
                m -> m != this && m.isAlive() && m instanceof net.minecraft.world.entity.monster.Enemy && (m.getTarget() == t || m.distanceTo(t) < 10)).isEmpty();
    }

    /** How far off it likes to fight: 10 blocks; 13 with others in the fight (still inside its casting range of 16). */
    public double preferred(LivingEntity t) { return company(t) ? 13 : 10; }

    /** Keeps its distance: backs away when they close in, comes closer when too far, and sidesteps while it casts. */
    final class KeepRangeGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private int strafe = 1, nextStrafe;
        KeepRangeGoal() { setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        private LivingEntity target() { LivingEntity t = getTarget(); return t != null && t.isAlive() ? t : null; }

        @Override public boolean canUse() {
            LivingEntity t = target();
            if (t == null || !(keepsAway || company(t))) return false;
            return distanceTo(t) > 2.2 || !cornered(t);                          // (right on top of it with nowhere to go: it fights)
        }
        @Override public boolean canContinueToUse() { return canUse(); }
        @Override public void stop() { getNavigation().stop(); getMoveControl().strafe(0, 0); }

        private boolean cornered(LivingEntity t) {
            Vec3 away = position().subtract(t.position()).multiply(1, 0, 1);
            if (away.lengthSqr() < 1.0E-4) return false;
            Vec3 to = position().add(away.normalize().scale(4));
            var path = getNavigation().createPath(net.minecraft.core.BlockPos.containing(to), 0);
            return path == null || !path.canReach();
        }

        @Override public void tick() {
            LivingEntity t = target();
            if (t == null) return;
            getLookControl().setLookAt(t, 30F, 30F);
            double d = distanceTo(t), want = preferred(t);
            if (d < want - 2.5) {                                              // too close: back off
                Vec3 away = position().subtract(t.position()).multiply(1, 0, 1);
                if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
                Vec3 to = position().add(away.normalize().scale(want - d + 2));
                getNavigation().moveTo(to.x, to.y, to.z, 1.25);
                backedOff++;
            } else if (d > want + 4 || !hasLineOfSight(t)) {                   // too far (or can't see them): closer
                getNavigation().moveTo(t, 1.0);
            } else {                                                           // in range: sidestep while casting
                getNavigation().stop();
                if (--nextStrafe <= 0) { strafe = -strafe; nextStrafe = 30 + random.nextInt(40); }
                getMoveControl().strafe(0, strafe * 0.45F);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || tickCount % 5 != 0) return;
        long cd = getPersistentData().getLong("xw_el_cd");                         // (Elements sets it at every cast: then the other element)
        if (lastCd >= 0 && cd != lastCd) {
            Element now = Elements.of(this), a = first(), b = second();
            if (a != null && b != null) Elements.give(this, now == a ? b : a);
        }
        lastCd = cd;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource src, int looting, boolean hit) {
        super.dropCustomDeathLoot(src, looting, hit);
        if (!(src.getEntity() instanceof Player) && !(src.getEntity() instanceof com.xenowarriors.bot.PartyBotEntity)) return;
        if (random.nextFloat() < Foes.CRYSTAL_CHANCE + looting * 0.05F) {
            Element el = random.nextBoolean() ? first() : second();
            if (el != null) spawnAtLocation(com.xenowarriors.you.YouItems.crystal(el));
        }
        if (random.nextInt(3) == 0) spawnAtLocation(new ItemStack(Items.AMETHYST_SHARD, 1 + random.nextInt(2)));
        if (random.nextFloat() < 0.08F + looting * 0.03F)                                  // (now and then a Spell Crystal of the spells' own kinds: Healing, Barrier, Time, Spirit)
            spawnAtLocation(com.xenowarriors.compat.kk.KhCrystals.crystal(new String[]{"healing", "barrier", "time", "spirit"}[random.nextInt(4)]));
    }

    @Override public int getExperienceReward() { return 15; }
    @Override protected boolean shouldDespawnInPeaceful() { return true; }

    @Override
    public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putString("Els", entityData.get(ELS)); t.putInt("Look", entityData.get(LOOK)); t.putString("LookKey", entityData.get(LOOK_KEY)); }

    @Override
    public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); entityData.set(ELS, t.getString("Els")); entityData.set(LOOK, t.getInt("Look")); entityData.set(LOOK_KEY, t.getString("LookKey")); }

}
