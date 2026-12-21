package com.xenowarriors.defense;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The crystal you defend (Defense mode): big, it never moves, players and your statues can't hurt it - only the
 * enemies. Its look: the Crystal, a Heart (Kingdom Keys), Shenron or one of the seven Dragon Balls (DragonMineZ).
 */
public class DefenseCrystalEntity extends Mob {
    private static final EntityDataAccessor<String> LOOK = SynchedEntityData.defineId(DefenseCrystalEntity.class, EntityDataSerializers.STRING);

    public DefenseCrystalEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setNoAi(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 500).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.MOVEMENT_SPEED, 0);
    }

    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(LOOK, "crystal"); }

    public String look() { return entityData.get(LOOK); }
    public void setLook(String l) { entityData.set(LOOK, l == null ? "crystal" : l); }

    @Override public boolean isPushable() { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public void knockback(double s, double x, double z) {}
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected void pushEntities() {}

    @Override
    public boolean hurt(DamageSource src, float amount) {
        var by = src.getEntity();
        if (by instanceof Player || by instanceof com.xenowarriors.bot.PartyBotEntity || src.getDirectEntity() instanceof Player) return false;   // (only the enemies break it)
        if (src.is(net.minecraft.tags.DamageTypeTags.IS_FALL) || src.is(net.minecraft.tags.DamageTypeTags.IS_DROWNING) || src.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) return false;
        boolean r = super.hurt(src, amount);
        if (r) Defense.crystalHit(this, amount);
        return r;
    }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putString("Look", look()); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); setLook(t.getString("Look")); }
}
