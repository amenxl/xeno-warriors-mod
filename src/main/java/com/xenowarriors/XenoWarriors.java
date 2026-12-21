package com.xenowarriors;

import com.mojang.logging.LogUtils;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.entity.ModEntities;
import com.xenowarriors.item.ModItems;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(XenoWarriors.MOD_ID)
public class XenoWarriors {
    public static final String MOD_ID = "xenowarriors";
    public static final Logger LOGGER = LogUtils.getLogger();

    public XenoWarriors() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        com.xenowarriors.compat.YuriGunPack.write();                         // (before TACZ reads its gun packs)
        modBus.addListener(ModCapabilities::register);
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, XwConfig.SPEC);
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT
                && net.minecraftforge.fml.ModList.get().isLoaded("epicfight")) {
            com.xenowarriors.client.compat.epicfight.EpicFightCompat.init(modBus);
        }
        if (net.minecraftforge.fml.ModList.get().isLoaded("epicfight")) com.xenowarriors.compat.epicfight.EfNpcPatches.register(modBus);
        if (net.minecraftforge.fml.ModList.get().isLoaded("epicfight")) com.xenowarriors.compat.epicfight.EfDmzWeapons.register(modBus);
        if (net.minecraftforge.fml.ModList.get().isLoaded("epicfight")) com.xenowarriors.compat.epicfight.EfAnimations.register(modBus);
        if (net.minecraftforge.fml.ModList.get().isLoaded("epicfight")) com.xenowarriors.compat.epicfight.EfRage.register();   // (Defense holds your attack through hits; Rage)
        com.xenowarriors.corrupted.ModCorrupted.init();
        com.xenowarriors.boss.ZombieSaiyans.init();
        com.xenowarriors.boss.EnderSaiyans.init();
        com.xenowarriors.bot.EventItems.init();
        com.xenowarriors.distortion.DistortionItems.init();
        com.xenowarriors.defense.DefenseEntities.init();
        com.xenowarriors.defense.DefenseItems.init();
        com.xenowarriors.compat.kk.KhCrystals.init();
        com.xenowarriors.boss.XenoDragons.init();
        com.xenowarriors.npc.ModNpcs.init();
        com.xenowarriors.gov.GovEntities.init();
        com.xenowarriors.gov.GovFacilityFeature.init();
        com.xenowarriors.s3.S3Entities.init();
        com.xenowarriors.bot.BotEntities.init();
        com.xenowarriors.soul.SoulEntities.init();
        com.xenowarriors.kaiplanet.KaiPlanetEntities.init();
        com.xenowarriors.you.YouEntities.init();
        com.xenowarriors.you.YouItems.init();
        com.xenowarriors.statboost.BoostBag.init();
        com.xenowarriors.foes.Foes.init();
        com.xenowarriors.sr.SrEntities.init();
        com.xenowarriors.vehicle.Vehicles.init();
        com.xenowarriors.vehicle.VehicleBlocks.init();
        com.xenowarriors.vehicle.VehicleItems.init();
        com.xenowarriors.vehicle.TechnicaBike.init();
        com.xenowarriors.gov.GovItems.init();
        com.xenowarriors.vr.VrEntities.init();
        com.xenowarriors.sr.SrCampFeature.init();
        com.xenowarriors.s3.OrderHideoutFeature.init();
        com.xenowarriors.recarnet.AuroraCityFeature.init();
        com.xenowarriors.recarnet.PineConeCityFeature.init();
        com.xenowarriors.recarnet.RoyalCapitalFeature.init();
        com.xenowarriors.recarnet.Recarnet.BIOME_SOURCES.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        com.xenowarriors.world.SkyIslandFeature.FEATURES.register(modBus);
        com.xenowarriors.altar.ModAltar.init();
        com.xenowarriors.sky.ModTools.init();
        com.xenowarriors.corrupted.CorruptionBlocks.init();
        com.xenowarriors.cake.PartyCakes.init();                                 // (the party cakes join the block and item lists)
        com.xenowarriors.sky.ModBlocks.BLOCKS.register(modBus);
        com.xenowarriors.home.HomeBlocks.BLOCK_ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        com.xenowarriors.forms.FormItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        com.xenowarriors.item.BeltUpgradeRecipe.init();                          // (its serializer joins the register before it fires - not when a tooltip first loads the class)
        com.xenowarriors.item.SkyRoundRecipe.SERIALIZERS.register(modBus);
        com.xenowarriors.statboost.StatBoosts.register(modBus);
        com.xenowarriors.world.AddDiscLootModifier.SERIALIZERS.register(modBus);
        com.xenowarriors.fox.ModMenus.MENUS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        modBus.addListener(ModItems::addToTabs);
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(com.xenowarriors.item.MilkStacks::setup));   // (milk buckets stack)
        ModNetwork.register();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
