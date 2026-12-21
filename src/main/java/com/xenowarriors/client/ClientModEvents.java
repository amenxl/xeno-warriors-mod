package com.xenowarriors.client;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.client.render.BlazingWindRenderer;
import com.xenowarriors.client.render.EarthBulletRenderer;
import com.xenowarriors.client.render.FireBlitzRenderer;
import com.xenowarriors.client.render.HekubladeShardRenderer;
import com.xenowarriors.client.render.EarthWaveRenderer;
import com.xenowarriors.client.render.GravityBarrageRenderer;
import com.xenowarriors.client.render.GravityCompressRenderer;
import com.xenowarriors.client.render.KishiDomeRenderer;
import com.xenowarriors.client.render.CharacterDetailLayer;
import com.xenowarriors.entity.ModEntities;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.KISHI_DOME.get(), KishiDomeRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.defense.DefenseEntities.CRYSTAL.get(), com.xenowarriors.client.defense.DefenseCrystalRenderer::new);
        event.registerEntityRenderer(ModEntities.EARTH_WAVE.get(), EarthWaveRenderer::new);
        event.registerEntityRenderer(ModEntities.GRAVITY_COMPRESS.get(), GravityCompressRenderer::new);
        event.registerEntityRenderer(ModEntities.EARTH_BULLET.get(), EarthBulletRenderer::new);
        event.registerEntityRenderer(ModEntities.GRAVITY_BARRAGE.get(), GravityBarrageRenderer::new);
        event.registerEntityRenderer(ModEntities.TEAM_ULT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.HEKUBLADE_SHARD.get(), HekubladeShardRenderer::new);
        event.registerEntityRenderer(ModEntities.THROWN_HEKUBLADE.get(), com.xenowarriors.client.render.ThrownHekubladeRenderer::new);
        event.registerEntityRenderer(ModEntities.FIRE_BLITZ.get(), FireBlitzRenderer::new);
        event.registerEntityRenderer(ModEntities.BLAZING_WIND.get(), BlazingWindRenderer::new);
        event.registerEntityRenderer(ModEntities.HEKUBLADE_RAIN.get(), com.xenowarriors.client.render.HekubladeRainRenderer::new);
        event.registerEntityRenderer(ModEntities.HEALTH_ORB.get(), com.xenowarriors.client.render.HealthOrbRenderer::new);
        // possessed villagers still look like villagers - drained dark with red eyes
        event.registerEntityRenderer(com.xenowarriors.corrupted.ModCorrupted.CORRUPTED_VILLAGER.get(),
                com.xenowarriors.client.corrupted.PossessedVillagerRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.npc.ModNpcs.HUMAN.get(),
                ctx -> new com.xenowarriors.client.npc.NpcRenderer<com.xenowarriors.npc.HumanNpcEntity>(ctx,
                        new com.xenowarriors.client.npc.HumanModel(ctx.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER)),
                        com.xenowarriors.npc.HumanNpcEntity::look, com.xenowarriors.npc.HumanNpcEntity::possessed));
        event.registerEntityRenderer(com.xenowarriors.npc.ModNpcs.SKYLANDER.get(), com.xenowarriors.client.npc.SkylanderRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.npc.ModNpcs.ROYAL_GUARD.get(), com.xenowarriors.client.npc.SkylanderRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.kaiplanet.KaiPlanetEntities.BUILDER.get(), ctx -> com.xenowarriors.client.npc.NpcRenderer.plain(ctx, e -> "kai_builder", e -> false));
        event.registerEntityRenderer(com.xenowarriors.you.YouEntities.DEVIL_SHADOW.get(), com.xenowarriors.client.you.ShadowRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.foes.Foes.ELEMENTALIST.get(),
                ctx -> com.xenowarriors.client.npc.NpcRenderer.<com.xenowarriors.foes.ElementalistEntity>glowing(ctx, com.xenowarriors.foes.ElementalistEntity::look));
        event.registerEntityRenderer(com.xenowarriors.foes.Foes.SWORDSTRESS.get(), com.xenowarriors.client.foes.SwordstressRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.foes.Foes.VESSEL.get(), com.xenowarriors.client.foes.VesselRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.foes.Foes.SLEEPING_DOG.get(), com.xenowarriors.client.foes.SleepingDogRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.gov.GovEntities.GOV_AGENT.get(),
                ctx -> com.xenowarriors.client.npc.NpcRenderer.<com.xenowarriors.gov.GovAgentEntity>plain(ctx, com.xenowarriors.gov.GovAgentEntity::look, e -> false));
        event.registerEntityRenderer(com.xenowarriors.s3.S3Entities.ORDER_ASSASSIN.get(),
                ctx -> com.xenowarriors.client.npc.NpcRenderer.<com.xenowarriors.s3.OrderAssassinEntity>plain(ctx, com.xenowarriors.s3.OrderAssassinEntity::look, e -> false));
        event.registerEntityRenderer(com.xenowarriors.s3.S3Entities.DISTORTION.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.bot.BotEntities.BOT.get(), com.xenowarriors.client.bot.BotRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.soul.SoulEntities.SOUL.get(), com.xenowarriors.client.soul.SoulRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.vr.VrEntities.VR_ULTIMA.get(), com.xenowarriors.client.vr.VrUltimaRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.gov.GovEntities.ULTIMA_PROTOTYPE.get(), com.xenowarriors.client.vr.UltimaPrototypeRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.sr.SrEntities.SR_MEMBER.get(), com.xenowarriors.client.npc.SrRenderer::new);
        for (var t : com.xenowarriors.vehicle.Vehicles.TYPES.values()) event.registerEntityRenderer(t.get(), com.xenowarriors.client.vehicle.VehicleRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.npc.ModNpcs.THROWN.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.npc.ModNpcs.KI_BLAST.get(), com.xenowarriors.client.npc.KiBlastRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.npc.ModNpcs.DARK_POSSESSED.get(),
                ctx -> com.xenowarriors.client.npc.NpcRenderer.<com.xenowarriors.npc.DarkPossessedEntity>plain(ctx,
                        e -> com.xenowarriors.npc.NpcLooks.dark(e.variant()), e -> true));
        event.registerEntityRenderer(com.xenowarriors.corrupted.ModCorrupted.CORRUPTED_SOUL.get(),
                com.xenowarriors.client.corrupted.CorruptedSoulRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.corrupted.ModCorrupted.C_SOUL.get(),
                com.xenowarriors.client.corrupted.CSoulRenderer::new);
        event.registerEntityRenderer(com.xenowarriors.corrupted.ModCorrupted.SOUL_BOLT.get(),
                com.xenowarriors.client.corrupted.SoulBoltRenderer::new);
    }

    @SubscribeEvent
    public static void registerSkies(net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent event) {
        event.register(HekubladeSky.ID, new HekubladeSky());
    }

    @SubscribeEvent
    public static void registerLayerDefs(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(com.xenowarriors.client.corrupted.CorruptedSoulModel.LAYER,
                com.xenowarriors.client.corrupted.CorruptedSoulModel::create);
        event.registerLayerDefinition(com.xenowarriors.client.compat.FoxTailLayer.LAYER,
                com.xenowarriors.client.compat.FoxTailLayer::create);
        event.registerLayerDefinition(com.xenowarriors.client.corrupted.CSoulModel.LAYER,
                com.xenowarriors.client.corrupted.CSoulModel::create);
        event.registerLayerDefinition(com.xenowarriors.client.foes.SleepingDogModel.LAYER,
                com.xenowarriors.client.foes.SleepingDogModel::create);
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        for (KeyMapping key : ModKeyMappings.SKILLS) event.register(key);
        event.register(ModKeyMappings.SUPER_ULT);
        event.register(ModKeyMappings.SUMMON_BLADE);
        event.register(ModKeyMappings.TOGGLE_WINGS);
        event.register(ModKeyMappings.TOGGLE_HOOD);
        event.register(ModKeyMappings.ACCEPT_REQUEST);
        event.register(ModKeyMappings.DECLINE_REQUEST);
        event.register(ModKeyMappings.HEKUBLADE_REALM);
        event.register(ModKeyMappings.LOCK_ON);
        event.register(ModKeyMappings.KARMA_SENSE);
        event.register(ModKeyMappings.STATS_MENU);
        event.register(ModKeyMappings.FOX_KING);
    }

    /** A split story fight's Karma wall: in its storyline's colour. */
    @SubscribeEvent
    public static void registerBlockColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> com.xenowarriors.story.KarmaWallBlock.COLORS[state.getValue(com.xenowarriors.story.KarmaWallBlock.TINT)] | 0xFF000000,
                com.xenowarriors.sky.ModBlocks.KARMA_WALL.get());
    }

    /** The hoodie's item icon shows its dye color (the trim layer stays as is). */
    @SubscribeEvent
    public static void registerItemColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer == 0
                        ? ((com.xenowarriors.item.KarmaHoodieItem) stack.getItem()).getColor(stack) | 0xFF000000 : -1,
                com.xenowarriors.item.ModItems.KARMA_HOODIE.get());
        event.register((stack, layer) -> layer == 0 ? com.xenowarriors.item.PhoneItem.color(stack) | 0xFF000000 : -1,
                com.xenowarriors.item.ModItems.PHONE.get());
        // the Karma Scanners: lens and lights in their dye colour (icon layer 0, and the 3D model's tinted faces)
        event.register((stack, layer) -> layer == 0 && stack.getItem() instanceof com.xenowarriors.gov.KarmaScanner.Item k ? k.getColor(stack) | 0xFF000000 : -1,
                com.xenowarriors.gov.GovItems.KARMA_SCANNER.get(), com.xenowarriors.gov.GovItems.ADVANCED_KARMA_SCANNER.get(),
                com.xenowarriors.gov.GovItems.ELITE_KARMA_SCANNER.get(), com.xenowarriors.gov.GovItems.OMNI_KARMA_SCANNER.get());
        // characters' armor (bond gifts): in the character's colour
        event.register((stack, layer) -> layer == 0 ? com.xenowarriors.you.CharacterGear.CharacterArmorItem.colour(stack) | 0xFF000000 : -1,
                com.xenowarriors.item.ModItems.CHAR_HELMET.get(), com.xenowarriors.item.ModItems.CHAR_CHESTPLATE.get(),
                com.xenowarriors.item.ModItems.CHAR_LEGGINGS.get(), com.xenowarriors.item.ModItems.CHAR_BOOTS.get());
        // Element Crystals: in their element's colour
        event.register((stack, layer) -> { var el = com.xenowarriors.you.YouItems.element(stack); return layer == 0 && el != null ? el.color | 0xFF000000 : -1; },
                com.xenowarriors.you.YouItems.ELEMENT_CRYSTAL.get());
    }

    /** Extra Hekublade models (the sword and each crystal, drawn separately so the crystals can move). */
    @SubscribeEvent
    public static void registerModels(net.minecraftforge.client.event.ModelEvent.RegisterAdditional event) {
        event.register(com.xenowarriors.client.mikiko.HekubladeRenderer.BASE);
        event.register(com.xenowarriors.client.mikiko.HekubladeRenderer.ORIGINS_2);
        event.register(com.xenowarriors.client.mikiko.HekubladeRenderer.SEASON_3);
        event.register(com.xenowarriors.client.mikiko.HekubladeRenderer.SEASON_3_GLOBE);
        for (var rl : com.xenowarriors.client.mikiko.HekubladeRenderer.CRYSTALS) event.register(rl);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("skills", new SkillHudOverlay());
        event.registerAboveAll("kh_hud", new KhHud());
        event.registerAboveAll("kh_party", new com.xenowarriors.client.party.KhParty());
        event.registerAboveAll("clash", new ClashClient());
        event.registerAboveAll("cutscene", new UltimateCutscene.Overlay());
        event.registerAboveAll("team_cutscene", new TeamUltCutscene.Overlay());
        event.registerAboveAll("request_popup", new RequestPopups.Overlay());
        event.registerAboveAll("popup_feed", new PopupFeed());
        event.registerAboveAll("stat_toasts", new StatToasts());
        event.registerAboveAll("lock_on", new LockOn.Overlay());
        event.registerAboveAll("karma_sense", new KarmaSense.Overlay());
        event.registerAboveAll("party", new com.xenowarriors.client.party.PartyHud());
        event.registerAboveAll("party_pointers", new com.xenowarriors.client.party.PartyPointers());
        event.registerAboveAll("character_level", new LevelHud());
        event.registerAboveAll("journey", new com.xenowarriors.client.journey.JourneyHud());
        event.registerAboveAll("story", new com.xenowarriors.client.story.StoryHud());
        event.registerAboveAll("karma_scan", new KarmaScanClient());
        event.registerAboveAll("fox_king", new com.xenowarriors.client.mikiko.FoxKingClient.Overlay());
        event.registerAboveAll("revive_warp", new com.xenowarriors.client.party.ReviveWarpClient.Overlay());
    }

    @SubscribeEvent
    public static void clientSetup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) {
        // You characters: the common code reads the synced copy here on the client
        com.xenowarriors.you.You.clientSlot = p -> ClientCharacterData.you(p);
        com.xenowarriors.you.You.clientType = p -> ClientCharacterData.get(p);
        // hoodies on our characters are drawn by our own layers only (see HoodieItem.getArmorTexture)
        com.xenowarriors.item.HoodieItem.characterBody = e -> e instanceof net.minecraft.world.entity.player.Player p
                && e.level().isClientSide && com.xenowarriors.client.render.CharacterArmorLayer.replacesVanilla(p);
        event.enqueueWork(() -> {
            net.minecraft.client.gui.screens.MenuScreens.register(
                    com.xenowarriors.fox.ModMenus.FOX.get(), com.xenowarriors.client.fox.FoxInventoryScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(
                    com.xenowarriors.fox.ModMenus.BOT.get(), com.xenowarriors.client.bot.BotInventoryScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(
                    com.xenowarriors.fox.ModMenus.MISSION_BAG.get(), com.xenowarriors.client.bot.MissionBagScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(
                    com.xenowarriors.altar.ModAltar.MENU.get(), com.xenowarriors.client.KarmaAltarScreen::new);
            net.minecraft.client.renderer.item.ItemProperties.register(com.xenowarriors.item.ModItems.PHONE.get(),
                    com.xenowarriors.XenoWarriors.id("style"), (stack, level, entity, seed) -> com.xenowarriors.item.PhoneItem.style(stack) / 2F);
            net.minecraft.client.renderer.item.ItemProperties.register(com.xenowarriors.item.ModItems.FLOWER_SHIELD.get(), new net.minecraft.resources.ResourceLocation("blocking"),
                    (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1F : 0F);
        });
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        net.minecraft.client.renderer.entity.EntityRenderer<?> foxRenderer = event.getRenderer(net.minecraft.world.entity.EntityType.FOX);
        if (foxRenderer instanceof net.minecraft.client.renderer.entity.FoxRenderer fr) {
            fr.addLayer(new com.xenowarriors.client.fox.FoxArmorLayer(fr, event.getEntityModels()));
            fr.addLayer(new com.xenowarriors.client.fox.FoxSwordLayer(fr));
        }
        for (net.minecraft.world.entity.EntityType<?> type : java.util.List.of(net.minecraft.world.entity.EntityType.BAT,
                net.minecraft.world.entity.EntityType.PARROT, net.minecraft.world.entity.EntityType.CHICKEN,
                net.minecraft.world.entity.EntityType.BEE)) {
            addWingSkin(event.getRenderer((net.minecraft.world.entity.EntityType) type));
        }
        // possessed animals: every animal renderer gets the corruption wash
        for (net.minecraft.world.entity.EntityType<?> type : net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValues()) {
            if (type.getCategory() != net.minecraft.world.entity.MobCategory.CREATURE
                    && type.getCategory() != net.minecraft.world.entity.MobCategory.WATER_CREATURE
                    && type.getCategory() != net.minecraft.world.entity.MobCategory.AXOLOTLS
                    && type.getCategory() != net.minecraft.world.entity.MobCategory.MONSTER
                    && type.getCategory() != net.minecraft.world.entity.MobCategory.MISC) continue;
            net.minecraft.client.renderer.entity.EntityRenderer<?> r;
            try { r = event.getRenderer((net.minecraft.world.entity.EntityType) type); }
            catch (ClassCastException notLiving) { continue; }               // (non-living renderers, e.g. the Distortion's)
            addTint(r);
        }
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new CharacterDetailLayer(renderer));
                renderer.addLayer(new com.xenowarriors.client.PartyHats.Layer<>(renderer));
                renderer.addLayer(new com.xenowarriors.client.compat.FoxTailLayer(renderer, event.getEntityModels()));
                renderer.addLayer(new com.xenowarriors.client.you.YouWingsLayer(renderer));
                renderer.addLayer(new com.xenowarriors.client.you.DevilHornsLayer(renderer));
                renderer.addLayer(new com.xenowarriors.client.distortion.DistortionRender.ClawLayer(renderer));   // (a Corrupted Soul's Demon Claw)
                renderer.addLayer(new com.xenowarriors.client.render.CharacterArmorLayer(renderer));
                renderer.addLayer(new com.xenowarriors.client.fox.FoxBackLayer(renderer, event.getEntityModels()));
                renderer.addLayer(new com.xenowarriors.client.mikiko.MikikoBladeLayer(renderer, event.getContext().getItemInHandRenderer()));
                renderer.addLayer(new com.xenowarriors.client.mikiko.FoxAuraClient.TrimLayer(renderer));   // Shiyoken fire lines
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addTint(net.minecraft.client.renderer.entity.EntityRenderer<?> r) {
        if (r instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer lr) {
            lr.addLayer(new com.xenowarriors.client.corrupted.CorruptionTintLayer(lr, false));
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addWingSkin(net.minecraft.client.renderer.entity.EntityRenderer<?> r) {
        if (r instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer lr) {
            lr.addLayer(new com.xenowarriors.client.wing.WingSkinLayer(lr));
        }
    }
}
