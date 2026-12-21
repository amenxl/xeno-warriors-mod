package com.xenowarriors.defense;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.entity.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DefenseEntities {
    public static final RegistryObject<EntityType<DefenseCrystalEntity>> CRYSTAL = ModEntities.ENTITY_TYPES.register("defense_crystal",
            () -> EntityType.Builder.<DefenseCrystalEntity>of(DefenseCrystalEntity::new, MobCategory.MISC).sized(2.2F, 4.5F).clientTrackingRange(16).fireImmune().build("defense_crystal"));

    private DefenseEntities() {}

    public static void init() {}

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) { event.put(CRYSTAL.get(), DefenseCrystalEntity.createAttributes().build()); }
}
