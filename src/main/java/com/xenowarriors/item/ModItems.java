package com.xenowarriors.item;

import com.xenowarriors.XenoWarriors;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, XenoWarriors.MOD_ID);

    public static final RegistryObject<Item> KARMA_POTION = ITEMS.register("karma_potion",
            () -> new KarmaPotionItem(new Item.Properties().stacksTo(16)));
    /** Karma back over a minute (2 a second) instead of all at once. */
    public static final RegistryObject<Item> KARMA_REGEN_POTION = ITEMS.register("karma_regen_potion",
            () -> new KarmaRegenPotionItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> HEKUBLADE = ITEMS.register("hekublade",
            () -> new HekubladeItem(new Item.Properties().stacksTo(1).fireResistant()));

    /** A long metal pole: Epic Fight's spear moves; Mikiko's last hit of a combo sends out a gust of wind. */
    public static final RegistryObject<Item> METAL_POLE = ITEMS.register("metal_pole",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, 3, -2.8F, new Item.Properties()));

    public static final RegistryObject<Item> HUMAN_SPAWN_EGG = ITEMS.register("human_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.xenowarriors.npc.ModNpcs.HUMAN, 0xE8C8A8, 0x2A2A44, new Item.Properties()));
    public static final RegistryObject<Item> SKY_CRYSTAL = ITEMS.register("sky_crystal", () -> new Item(new Item.Properties()));
    /** Sunlight in a bottle: a Seedling You character's food for the night. */
    public static final RegistryObject<Item> SUNLIGHT = ITEMS.register("sunlight", () -> new com.xenowarriors.you.SunlightItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SKY_ORE = ITEMS.register("sky_ore",
            () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.SKY_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> HEALING_POD = ITEMS.register("healing_pod",
            () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.HEALING_POD.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> HEALING_POD_RECLINE = ITEMS.register("healing_pod_recline",
            () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.HEALING_POD_RECLINE.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SKY_HELMET = ITEMS.register("sky_helmet",
            () -> new com.xenowarriors.sky.SkyArmorItem(net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> SKY_CHESTPLATE = ITEMS.register("sky_chestplate",
            () -> new com.xenowarriors.sky.SkyArmorItem(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> SKY_LEGGINGS = ITEMS.register("sky_leggings",
            () -> new com.xenowarriors.sky.SkyArmorItem(net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> SKY_BOOTS = ITEMS.register("sky_boots",
            () -> new com.xenowarriors.sky.SkyArmorItem(net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties()));
    /** Queen Sainea's parasol (the user's picture): her weapon - a sword-strong parasol (iron-sword damage). */
    public static final RegistryObject<Item> SAINEA_PARASOL = ITEMS.register("sainea_parasol", () -> new SaineaParasolItem(new Item.Properties()));
    public static final RegistryObject<Item> EVERFULL_FRUIT = ITEMS.register("everfull_fruit", () -> new EverfullFruitItem(new Item.Properties()));
    public static final RegistryObject<Item> KARMA_CORE = ITEMS.register("karma_core", () -> new KarmaCoreItem(new Item.Properties()));
    /** Holds the gun mod's rounds (AmmoBeltItem): worn as pants or carried. */
    public static final RegistryObject<Item> AMMO_BELT = ITEMS.register("ammo_belt", () -> new AmmoBeltItem(new Item.Properties()));
    /** The Ammo Belt's tiers (BeltUpgradeRecipe): 100,000 rounds; 500,000 with real armor; 9,000,000 with armor better than diamond. */
    public static final RegistryObject<Item> HEAVY_AMMO_BELT = ITEMS.register("heavy_ammo_belt", () -> new AmmoBeltItem(AmmoBeltItem.Tier.HEAVY, new Item.Properties()));
    public static final RegistryObject<Item> ARMORED_AMMO_BELT = ITEMS.register("armored_ammo_belt", () -> new AmmoBeltItem(AmmoBeltItem.Tier.ARMORED, new Item.Properties()));
    public static final RegistryObject<Item> SKY_AMMO_BELT = ITEMS.register("sky_ammo_belt", () -> new AmmoBeltItem(AmmoBeltItem.Tier.SKY, new Item.Properties()));
    /** A character's armor for your own characters (bond gifts - you.CharacterGear). */
    public static final RegistryObject<Item> CHAR_HELMET = ITEMS.register("character_helmet",
            () -> new com.xenowarriors.you.CharacterGear.CharacterArmorItem(net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> CHAR_CHESTPLATE = ITEMS.register("character_chestplate",
            () -> new com.xenowarriors.you.CharacterGear.CharacterArmorItem(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> CHAR_LEGGINGS = ITEMS.register("character_leggings",
            () -> new com.xenowarriors.you.CharacterGear.CharacterArmorItem(net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> CHAR_BOOTS = ITEMS.register("character_boots",
            () -> new com.xenowarriors.you.CharacterGear.CharacterArmorItem(net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties()));
    public static final RegistryObject<Item> KARMA_ALTAR = ITEMS.register("karma_altar",
            () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.altar.ModAltar.ALTAR.get(), new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_SOIL = ITEMS.register("corrupted_soil",
            () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.corrupted.CorruptionBlocks.SOIL.get(), new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_STONE = ITEMS.register("corrupted_stone",
            () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.corrupted.CorruptionBlocks.STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_SHARD = ITEMS.register("corrupted_shard", () -> new Item(new Item.Properties()));
    /** Garry's microphone (he pulls it out to beatbox). */
    public static final RegistryObject<Item> MICROPHONE = ITEMS.register("microphone", () -> new Item(new Item.Properties().stacksTo(1)));
    /** Skylander Wings (dropped by Skylanders): Mikiko eats them for +10 to every stat. */
    public static final RegistryObject<Item> SKYLANDER_WINGS = ITEMS.register("skylander_wings", () -> new SkylanderWingsItem(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.RARE)));
    /** A hamburger: 40% health + Regeneration II (crafted, or cooked by Yuri). */
    public static final RegistryObject<Item> HAMBURGER = ITEMS.register("hamburger", () -> new HamburgerItem(new Item.Properties().stacksTo(16)));
    /** Fox PJs: a fox onesie made with Fox Shards (+5% running speed per piece; fits every character over any outfit). */
    public static final RegistryObject<Item> FOX_PJS_HOOD = ITEMS.register("fox_pjs_hood", () -> new FoxPjsItem(net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> FOX_PJS_TOP = ITEMS.register("fox_pjs_top", () -> new FoxPjsItem(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> FOX_PJS_BOTTOMS = ITEMS.register("fox_pjs_bottoms", () -> new FoxPjsItem(net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> FOX_PJS_SLIPPERS = ITEMS.register("fox_pjs_slippers", () -> new FoxPjsItem(net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties()));
    /** Flower Armor and the Flower Shield (iron and flowers). */
    public static final RegistryObject<Item> FLOWER_HELMET = ITEMS.register("flower_helmet", () -> new FlowerArmorItem(net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> FLOWER_CHESTPLATE = ITEMS.register("flower_chestplate", () -> new FlowerArmorItem(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> FLOWER_LEGGINGS = ITEMS.register("flower_leggings", () -> new FlowerArmorItem(net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> FLOWER_BOOTS = ITEMS.register("flower_boots", () -> new FlowerArmorItem(net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties()));
    public static final RegistryObject<Item> FLOWER_SHIELD = ITEMS.register("flower_shield", () -> new FlowerShieldItem(new Item.Properties().durability(420)));
    public static final RegistryObject<Item> HOME_CHEST = ITEMS.register("home_chest", () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.HOME_CHEST.get(), new Item.Properties()));
    public static final RegistryObject<Item> MOONSTONE_ORE = ITEMS.register("moonstone_ore", () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.MOONSTONE_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> KARMA_CRYSTAL_ORE = ITEMS.register("karma_crystal_ore", () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.KARMA_CRYSTAL_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> DEMONITE_ORE = ITEMS.register("demonite_ore", () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.DEMONITE_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> OLD_WORLD_ORE = ITEMS.register("old_world_ore", () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.OLD_WORLD_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> AURORA_GEM_ORE = ITEMS.register("aurora_gem_ore", () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.AURORA_GEM_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> MOONSTONE = ITEMS.register("moonstone", () -> new OreGems.Moonstone(new Item.Properties()));
    public static final RegistryObject<Item> KARMA_CRYSTAL = ITEMS.register("karma_crystal", () -> new OreGems.KarmaCrystal(new Item.Properties()));
    public static final RegistryObject<Item> DEMONITE_SHARD = ITEMS.register("demonite_shard", () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> OLD_WORLD_FRAGMENT = ITEMS.register("old_world_fragment", () -> new OreGems.OldWorldFragment(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> AURORA_GEM = ITEMS.register("aurora_gem", () -> new OreGems.AuroraGem(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final RegistryObject<Item> DEMONITE_SWORD = ITEMS.register("demonite_sword", () -> new OreGems.DemoniteSword(new Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> MONEY_NOTE = ITEMS.register("money_note", () -> new com.xenowarriors.economy.MoneyNoteItem(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> SKY_ID = ITEMS.register("sky_id", () -> new IdCards.IdItem(false, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    /** A Gov ID: a Government character with one walks a facility without setting off the alarm (IdCards). */
    public static final RegistryObject<Item> GOV_ID = ITEMS.register("gov_id", () -> new IdCards.IdItem(true, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    /** Mikiko's flyers for Kitsune's Farm (the user's drawing): use it to look at it. */
    public static final RegistryObject<Item> FARM_FLYER = ITEMS.register("farm_flyer", () -> new Item(new Item.Properties().stacksTo(16)) {
        @Override public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(net.minecraft.world.level.Level l, net.minecraft.world.entity.player.Player p, net.minecraft.world.InteractionHand h) {
            if (p instanceof net.minecraft.server.level.ServerPlayer sp) com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.TitleCardPacket("farm_flyer"), sp);
            return net.minecraft.world.InteractionResultHolder.sidedSuccess(p.getItemInHand(h), l.isClientSide);
        }
        @Override public void appendHoverText(net.minecraft.world.item.ItemStack s, net.minecraft.world.level.Level l, java.util.List<net.minecraft.network.chat.Component> tip, net.minecraft.world.item.TooltipFlag f) {
            tip.add(net.minecraft.network.chat.Component.literal("Kitsune's Farm - now hiring! Farm work: cutting grass, selling fruit.").withStyle(net.minecraft.ChatFormatting.GRAY));
            tip.add(net.minecraft.network.chat.Component.literal("Use it to look at it").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
    });
    public static final RegistryObject<Item> FOX_SHARD = ITEMS.register("fox_shard", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> FOX_SHARD_ORE = ITEMS.register("fox_shard_ore",
            () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.FOX_SHARD_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> DEEPSLATE_FOX_SHARD_ORE = ITEMS.register("deepslate_fox_shard_ore",
            () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.DEEPSLATE_FOX_SHARD_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> FOX_SHARD_BLOCK = ITEMS.register("fox_shard_block",
            () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.FOX_SHARD_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_ORE = ITEMS.register("corrupted_ore",
            () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.CORRUPTED_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_HELMET = ITEMS.register("corrupted_helmet",
            () -> new com.xenowarriors.sky.CorruptedArmorItem(net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_CHESTPLATE = ITEMS.register("corrupted_chestplate",
            () -> new com.xenowarriors.sky.CorruptedArmorItem(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_LEGGINGS = ITEMS.register("corrupted_leggings",
            () -> new com.xenowarriors.sky.CorruptedArmorItem(net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_BOOTS = ITEMS.register("corrupted_boots",
            () -> new com.xenowarriors.sky.CorruptedArmorItem(net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties()));
    public static final RegistryObject<Item> MAGICAL_ORB = ITEMS.register("magical_orb", () -> new com.xenowarriors.item.recarnet.MagicalOrbItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> DATA_CAPSULE = ITEMS.register("data_capsule", () -> new com.xenowarriors.item.recarnet.DataCapsuleItem(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> TRACKER_PENDANT = ITEMS.register("tracker_pendant", () -> new com.xenowarriors.item.recarnet.TrackerPendantItem(new Item.Properties().stacksTo(1)));
    /** Senju's Blade: the SR leader's long sword (he drops it sometimes). */
    public static final RegistryObject<Item> SENJU_BLADE = ITEMS.register("senju_blade", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.NETHERITE, 5, -2.6F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    /** Chase's two swords (he keeps them crossed on his back): Ash to Ash in his right hand, Dust to Dust in his left. */
    public static final RegistryObject<Item> ASH_TO_ASH = ITEMS.register("ash_to_ash", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.NETHERITE, 4, -2.4F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> DUST_TO_DUST = ITEMS.register("dust_to_dust", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.NETHERITE, 4, -2.4F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    /** Logan's long sword and Keita's slim curved one (they drop them sometimes). */
    public static final RegistryObject<Item> LOGAN_BLADE = ITEMS.register("logan_blade", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.DIAMOND, 5, -2.7F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> KEITA_BLADE = ITEMS.register("keita_blade", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.DIAMOND, 4, -2.2F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Kyrie's rapier: a slender white blade with a curled purple guard and a ribbon (quick, precise thrusts). */
    public static final RegistryObject<Item> KYRIE_RAPIER = ITEMS.register("kyrie_rapier", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.DIAMOND, 3, -2.0F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Lexy's claws: three hooked blades over the knuckles (she summons a pair, one for each hand). */
    public static final RegistryObject<Item> LEXY_CLAWS = ITEMS.register("lexy_claws", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.DIAMOND, 2, -1.9F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Zane's broom staff, Max's serrated knife and Sam's bat. */
    public static final RegistryObject<Item> ZANE_BROOM = ITEMS.register("zane_broom", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, 3, -2.6F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> MAX_KNIFE = ITEMS.register("max_knife", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.DIAMOND, 2, -1.8F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> SAM_BAT = ITEMS.register("sam_bat", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON, 5, -3.0F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> FOX_KING_CROWN = ITEMS.register("fox_king_crown", () -> new com.xenowarriors.item.recarnet.FoxKingCrownItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> FACILITY_MAP = ITEMS.register("facility_map", () -> new com.xenowarriors.item.recarnet.FacilityMapItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> VR_CONSOLE = ITEMS.register("vr_console", () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.VR_CONSOLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> BOUNTY_BOARD = ITEMS.register("bounty_board", () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.BOUNTY_BOARD.get(), new Item.Properties()));
    public static final RegistryObject<Item> COLLECTION_BOOK = ITEMS.register("collection_book", () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.COLLECTION_BOOK.get(), new Item.Properties()));
    public static final RegistryObject<Item> DATA_ORE = ITEMS.register("data_ore", () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.DATA_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> DATA_SHARD = ITEMS.register("data_shard", () -> new com.xenowarriors.ultima.DataShardItem(new Item.Properties()));
    /** The Xeno Warriors Guide (how to play; the same pages as the main menu's Guide). */
    public static final RegistryObject<Item> GUIDE_BOOK = ITEMS.register("guide_book", () -> new GuideBookItem(new Item.Properties().stacksTo(1)));
    /** Human modification chip (Gov C2 tech) - made from Data Shards; for modded characters like Kyle later. */
    public static final RegistryObject<Item> MOD_CHIP = ITEMS.register("mod_chip", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ROOM_TECH = ITEMS.register("room_tech", () -> new com.xenowarriors.room.RoomTechItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> ROOM_TECH_2 = ITEMS.register("room_tech_2", () -> new com.xenowarriors.room.RoomTechItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC), 2));
    public static final RegistryObject<Item> ROOM_TECH_3 = ITEMS.register("room_tech_3", () -> new com.xenowarriors.room.RoomTechItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant(), 3));
    public static final RegistryObject<Item> FULL_MOON_CRYSTAL = ITEMS.register("full_moon_crystal", () -> new FullMoonCrystalItem(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> SLEEPING_DOG_SPAWN_EGG = ITEMS.register("sleeping_dog_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.xenowarriors.foes.Foes.SLEEPING_DOG, 0x7A5434, 0x7828AA, new Item.Properties()));
    public static final RegistryObject<Item> RECARNET_PASS = ITEMS.register("recarnet_pass", () -> new com.xenowarriors.recarnet.RecarnetPassItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CRIMSON_HEART_SEED = ITEMS.register("crimson_heart_seed", () -> new com.xenowarriors.kaioken.CrimsonHeartSeedItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> AURORA_MEDICINE = ITEMS.register("aurora_medicine", () -> new com.xenowarriors.virus.AuroraMedicineItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> BLUETOOTH_SPEAKER = ITEMS.register("bluetooth_speaker",
            () -> new net.minecraft.world.item.BlockItem(com.xenowarriors.sky.ModBlocks.BLUETOOTH_SPEAKER.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> PHONE = ITEMS.register("phone", () -> new PhoneItem(new Item.Properties().stacksTo(1)));
    /** Charges your phone to full (PhoneBattery). Crafted (copper, redstone, iron), or bought from a village shopkeeper. */
    public static final RegistryObject<Item> BATTERY_PACK = ITEMS.register("battery_pack", () -> new BatteryPackItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> BRIEFCASE = ITEMS.register("briefcase", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SKYLANDER_SPAWN_EGG = ITEMS.register("skylander_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.xenowarriors.npc.ModNpcs.SKYLANDER, 0xF2F2FF, 0x5EA8E8, new Item.Properties()));
    public static final RegistryObject<Item> DARK_POSSESSED_SPAWN_EGG = ITEMS.register("dark_possessed_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.xenowarriors.npc.ModNpcs.DARK_POSSESSED, 0x141016, 0xE01818, new Item.Properties()));

    public static final RegistryObject<Item> KARMA_HOODIE = ITEMS.register("karma_hoodie",
            () -> new KarmaHoodieItem(new Item.Properties()));

    public static final RegistryObject<Item> SR_HOODIE = ITEMS.register("sr_hoodie",
            () -> new SrHoodieItem(new Item.Properties()));

    public static final RegistryObject<Item> FOX_WHISTLE = ITEMS.register("fox_whistle",
            () -> new FoxWhistleItem(new Item.Properties().stacksTo(1)));

    /** Music disc: "Zack Eyecatcher" (42.5 seconds). */
    public static final RegistryObject<Item> MUSIC_DISC_ZACK_EYECATCHER = ITEMS.register("music_disc_zack_eyecatcher",
            () -> new net.minecraft.world.item.RecordItem(11, com.xenowarriors.ModSounds.ZACK_EYECATCHER,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 850));

    /** Music disc: "Thinking of You" (3:15). */
    public static final RegistryObject<Item> MUSIC_DISC_THINKING_OF_YOU = ITEMS.register("music_disc_thinking_of_you",
            () -> new net.minecraft.world.item.RecordItem(4, com.xenowarriors.ModSounds.THINKING_OF_YOU,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 3902));

    /** Music disc: "Step Into This New World, Recarnet!" (2:44). */
    public static final RegistryObject<Item> MUSIC_DISC_STEP_INTO_THIS_NEW_WORLD = ITEMS.register("music_disc_step_into_this_new_world",
            () -> new net.minecraft.world.item.RecordItem(15, com.xenowarriors.ModSounds.STEP_INTO_THIS_NEW_WORLD,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC), 3289));

    /** Music disc: "The Sky Rebellion is Approaching!". */
    public static final RegistryObject<Item> MUSIC_DISC_THE_SKY_REBELLION = ITEMS.register("music_disc_the_sky_rebellion_is_approaching",
            () -> new net.minecraft.world.item.RecordItem(13, com.xenowarriors.ModSounds.THE_SKY_REBELLION,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 2883));

    /** Music disc: "It's Time to Get Groovy". */
    public static final RegistryObject<Item> MUSIC_DISC_GET_GROOVY = ITEMS.register("music_disc_its_time_to_get_groovy",
            () -> new net.minecraft.world.item.RecordItem(9, com.xenowarriors.ModSounds.GET_GROOVY,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 1554));

    /** Music disc: "Gravity Glitch Duel". */
    public static final RegistryObject<Item> MUSIC_DISC_GRAVITY_GLITCH_DUEL = ITEMS.register("music_disc_gravity_glitch_duel",
            () -> new net.minecraft.world.item.RecordItem(12, com.xenowarriors.ModSounds.GRAVITY_GLITCH_DUEL,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 3998));

    /** Music disc: "Lunar Ascendence". */
    public static final RegistryObject<Item> MUSIC_DISC_LUNAR_ASCENDENCE = ITEMS.register("music_disc_lunar_ascendence",
            () -> new net.minecraft.world.item.RecordItem(6, com.xenowarriors.ModSounds.LUNAR_ASCENDENCE,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 3306));

    /** Music disc: "Smoke Break". */
    public static final RegistryObject<Item> MUSIC_DISC_SMOKE_BREAK = ITEMS.register("music_disc_smoke_break",
            () -> new net.minecraft.world.item.RecordItem(3, com.xenowarriors.ModSounds.SMOKE_BREAK,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 458));

    /** Music disc: "Mimicry Eye Catcher". */
    public static final RegistryObject<Item> MUSIC_DISC_MIMICRY_EYE_CATCHER = ITEMS.register("music_disc_mimicry_eye_catcher",
            () -> new net.minecraft.world.item.RecordItem(7, com.xenowarriors.ModSounds.MIMICRY_EYE_CATCHER,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 308));

    /** Music disc: "SkyBound Pursuit". */
    public static final RegistryObject<Item> MUSIC_DISC_SKYBOUND_PURSUIT = ITEMS.register("music_disc_skybound_pursuit",
            () -> new net.minecraft.world.item.RecordItem(14, com.xenowarriors.ModSounds.SKYBOUND_PURSUIT,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 2546));

    /** Music disc: "Virtual Grind". */
    public static final RegistryObject<Item> MUSIC_DISC_VIRTUAL_GRIND = ITEMS.register("music_disc_virtual_grind",
            () -> new net.minecraft.world.item.RecordItem(10, com.xenowarriors.ModSounds.VIRTUAL_GRIND,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 1807));

    /** Music disc: "Corrupted Pulse". */
    public static final RegistryObject<Item> MUSIC_DISC_CORRUPTED_PULSE = ITEMS.register("music_disc_corrupted_pulse",
            () -> new net.minecraft.world.item.RecordItem(5, com.xenowarriors.ModSounds.CORRUPTED_PULSE,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 2923));

    /** Music disc: "Max's Chill Day". */
    public static final RegistryObject<Item> MUSIC_DISC_MAXS_CHILL_DAY = ITEMS.register("music_disc_maxs_chill_day",
            () -> new net.minecraft.world.item.RecordItem(2, com.xenowarriors.ModSounds.MAXS_CHILL_DAY,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 1413));

    /** Music disc: "Crown for Heroine". */
    public static final RegistryObject<Item> MUSIC_DISC_CROWN_FOR_HEROINE = ITEMS.register("music_disc_crown_for_heroine",
            () -> new net.minecraft.world.item.RecordItem(8, com.xenowarriors.ModSounds.CROWN_FOR_HEROINE,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 516));

    /** Music disc (Season 7): "Athrea Beat". */
    public static final RegistryObject<Item> MUSIC_DISC_ATHREA_BEAT = ITEMS.register("music_disc_athrea_beat",
            () -> new net.minecraft.world.item.RecordItem(1, com.xenowarriors.ModSounds.ATHREA_BEAT,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 1008));

    /** Music disc (Season 7): "Fox King". */
    public static final RegistryObject<Item> MUSIC_DISC_FOX_KING = ITEMS.register("music_disc_fox_king",
            () -> new net.minecraft.world.item.RecordItem(2, com.xenowarriors.ModSounds.FOX_KING,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 2166));

    /** Music disc (Season 7): "Angel of Death Showcase". */
    public static final RegistryObject<Item> MUSIC_DISC_ANGEL_OF_DEATH_SHOWCASE = ITEMS.register("music_disc_angel_of_death_showcase",
            () -> new net.minecraft.world.item.RecordItem(3, com.xenowarriors.ModSounds.ANGEL_OF_DEATH_SHOWCASE,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 1247));

    /** Music disc (Season 7): "Bounce". */
    public static final RegistryObject<Item> MUSIC_DISC_BOUNCE = ITEMS.register("music_disc_bounce",
            () -> new net.minecraft.world.item.RecordItem(4, com.xenowarriors.ModSounds.BOUNCE,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 1204));

    /** Music disc (Season 7): "Holy Matrimony Battle". */
    public static final RegistryObject<Item> MUSIC_DISC_HOLY_MATRIMONY_BATTLE = ITEMS.register("music_disc_holy_matrimony_battle",
            () -> new net.minecraft.world.item.RecordItem(5, com.xenowarriors.ModSounds.HOLY_MATRIMONY_BATTLE,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 1814));

    /** Music disc (Season 7): "Rap Note". */
    public static final RegistryObject<Item> MUSIC_DISC_RAP_NOTE = ITEMS.register("music_disc_rap_note",
            () -> new net.minecraft.world.item.RecordItem(6, com.xenowarriors.ModSounds.RAP_NOTE,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 3048));

    /** Music disc (Season 7): "Ranrea Ada". */
    public static final RegistryObject<Item> MUSIC_DISC_RANREA_ADA = ITEMS.register("music_disc_ranrea_ada",
            () -> new net.minecraft.world.item.RecordItem(7, com.xenowarriors.ModSounds.RANREA_ADA,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 358));

    /** Music disc (Season 7): "Ranrea Eye Catcher (Ada Jingle)". */
    public static final RegistryObject<Item> MUSIC_DISC_RANREA_EYECATCHER_JINGLE = ITEMS.register("music_disc_ranrea_eyecatcher_jingle",
            () -> new net.minecraft.world.item.RecordItem(8, com.xenowarriors.ModSounds.RANREA_EYECATCHER_JINGLE,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 594));

    /** Music disc (Season 7): "Skybreak Pursuit". */
    public static final RegistryObject<Item> MUSIC_DISC_SKYBREAK_PURSUIT = ITEMS.register("music_disc_skybreak_pursuit",
            () -> new net.minecraft.world.item.RecordItem(9, com.xenowarriors.ModSounds.SKYBREAK_PURSUIT,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 1948));

    /** Music disc (Season 7): "Immortal Sin". */
    public static final RegistryObject<Item> MUSIC_DISC_IMMORTAL_SIN = ITEMS.register("music_disc_immortal_sin",
            () -> new net.minecraft.world.item.RecordItem(10, com.xenowarriors.ModSounds.IMMORTAL_SIN,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 2093));

    /** Music disc (Season 7): "The Blade Within". */
    public static final RegistryObject<Item> MUSIC_DISC_THE_BLADE_WITHIN = ITEMS.register("music_disc_the_blade_within",
            () -> new net.minecraft.world.item.RecordItem(11, com.xenowarriors.ModSounds.THE_BLADE_WITHIN,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 2480));

    /** Music disc (Season 7): "Untitled Song". */
    public static final RegistryObject<Item> MUSIC_DISC_UNTITLED_SONG = ITEMS.register("music_disc_untitled_song",
            () -> new net.minecraft.world.item.RecordItem(12, com.xenowarriors.ModSounds.UNTITLED_SONG,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 2129));

    /** Music disc (Season 7): "Updated Demon". */
    public static final RegistryObject<Item> MUSIC_DISC_UPDATED_DEMON = ITEMS.register("music_disc_updated_demon",
            () -> new net.minecraft.world.item.RecordItem(13, com.xenowarriors.ModSounds.UPDATED_DEMON,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 3009));

    /** Music disc (Season 7): "Fighting Ultima". */
    public static final RegistryObject<Item> MUSIC_DISC_FIGHTING_ULTIMA = ITEMS.register("music_disc_fighting_ultima",
            () -> new net.minecraft.world.item.RecordItem(14, com.xenowarriors.ModSounds.FIGHTING_ULTIMA,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 2088));

    /** Music disc (Season 7): "Jigg In Ya Boots". */
    public static final RegistryObject<Item> MUSIC_DISC_JIGG_IN_YA_BOOTS = ITEMS.register("music_disc_jigg_in_ya_boots",
            () -> new net.minecraft.world.item.RecordItem(15, com.xenowarriors.ModSounds.JIGG_IN_YA_BOOTS,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 2457));

    /** Music disc (Season 7): "Tonight It's Goin Down". */
    public static final RegistryObject<Item> MUSIC_DISC_TONIGHT_ITS_GOIN_DOWN = ITEMS.register("music_disc_tonight_its_goin_down",
            () -> new net.minecraft.world.item.RecordItem(1, com.xenowarriors.ModSounds.TONIGHT_ITS_GOIN_DOWN,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE), 5048));

    /** Base Kit: Cozy Cabin (the shop) - builds a whole base round a Home Chest (home.BaseKits). */
    public static final RegistryObject<Item> BASE_KIT_CABIN = ITEMS.register("base_kit_cabin",
            () -> new com.xenowarriors.home.BaseKitItem(com.xenowarriors.home.BaseKits.Kind.CABIN, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    /** Base Kit: Sky Island (the shop) - builds a whole base round a Home Chest (home.BaseKits). */
    public static final RegistryObject<Item> BASE_KIT_SKY_ISLAND = ITEMS.register("base_kit_sky_island",
            () -> new com.xenowarriors.home.BaseKitItem(com.xenowarriors.home.BaseKits.Kind.SKY_ISLAND, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    /** Base Kit: Small Village (the shop) - builds a whole base round a Home Chest (home.BaseKits). */
    public static final RegistryObject<Item> BASE_KIT_VILLAGE = ITEMS.register("base_kit_village",
            () -> new com.xenowarriors.home.BaseKitItem(com.xenowarriors.home.BaseKits.Kind.VILLAGE, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    /** Base Kit: Castle (the shop) - builds a whole base round a Home Chest (home.BaseKits). */
    public static final RegistryObject<Item> BASE_KIT_CASTLE = ITEMS.register("base_kit_castle",
            () -> new com.xenowarriors.home.BaseKitItem(com.xenowarriors.home.BaseKits.Kind.CASTLE, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    /** Base Kit: Treehouse (the shop) - builds a whole base round a Home Chest (home.BaseKits). */
    public static final RegistryObject<Item> BASE_KIT_TREEHOUSE = ITEMS.register("base_kit_treehouse",
            () -> new com.xenowarriors.home.BaseKitItem(com.xenowarriors.home.BaseKits.Kind.TREEHOUSE, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    /** Base Kit: Underground Bunker (the shop) - builds a whole base round a Home Chest (home.BaseKits). */
    public static final RegistryObject<Item> BASE_KIT_BUNKER = ITEMS.register("base_kit_bunker",
            () -> new com.xenowarriors.home.BaseKitItem(com.xenowarriors.home.BaseKits.Kind.BUNKER, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    /** Base Kit: Lake House (the shop) - builds a whole base round a Home Chest (home.BaseKits). */
    public static final RegistryObject<Item> BASE_KIT_LAKE_HOUSE = ITEMS.register("base_kit_lake_house",
            () -> new com.xenowarriors.home.BaseKitItem(com.xenowarriors.home.BaseKits.Kind.LAKE_HOUSE, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    /** Base Kit: Dome Lab (the shop) - builds a whole base round a Home Chest (home.BaseKits). */
    public static final RegistryObject<Item> BASE_KIT_DOME_LAB = ITEMS.register("base_kit_dome_lab",
            () -> new com.xenowarriors.home.BaseKitItem(com.xenowarriors.home.BaseKits.Kind.DOME_LAB, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    /** Base Kit: Training Grounds (the shop) - builds a whole base round a Home Chest (home.BaseKits). */
    public static final RegistryObject<Item> BASE_KIT_TRAINING_GROUNDS = ITEMS.register("base_kit_training_grounds",
            () -> new com.xenowarriors.home.BaseKitItem(com.xenowarriors.home.BaseKits.Kind.TRAINING_GROUNDS, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    /** Base Kit: Mountain Dojo (the shop) - builds a whole base round a Home Chest (home.BaseKits). */
    public static final RegistryObject<Item> BASE_KIT_MOUNTAIN_DOJO = ITEMS.register("base_kit_mountain_dojo",
            () -> new com.xenowarriors.home.BaseKitItem(com.xenowarriors.home.BaseKits.Kind.MOUNTAIN_DOJO, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    /** Base Kit: Desert Oasis (the shop) - builds a whole base round a Home Chest (home.BaseKits). */
    public static final RegistryObject<Item> BASE_KIT_DESERT_OASIS = ITEMS.register("base_kit_desert_oasis",
            () -> new com.xenowarriors.home.BaseKitItem(com.xenowarriors.home.BaseKits.Kind.DESERT_OASIS, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    /** The Home Key (every Base Kit leaves one in its chest; the shop sells spares): your bases - go to one, name them (home.HomeKeys). */
    public static final RegistryObject<Item> HOME_KEY = ITEMS.register("home_key",
            () -> new com.xenowarriors.home.HomeKeyItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));

    /** The Season 7 songs' discs (locked until /xeno season unlock 7: not in the tab, loot, shops, the phone or bots' playlists). */
    public static final java.util.Set<String> SEASON_7_DISCS = java.util.Set.of("music_disc_athrea_beat", "music_disc_fox_king", "music_disc_angel_of_death_showcase", "music_disc_bounce", "music_disc_holy_matrimony_battle", "music_disc_rap_note", "music_disc_ranrea_ada", "music_disc_ranrea_eyecatcher_jingle", "music_disc_skybreak_pursuit", "music_disc_immortal_sin", "music_disc_the_blade_within", "music_disc_untitled_song", "music_disc_updated_demon", "music_disc_fighting_ultima", "music_disc_jigg_in_ya_boots", "music_disc_tonight_its_goin_down");

    /** A Season 7 disc while Season 7 is still locked. */
    public static boolean discLocked(Item i) {
        var k = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(i);
        return k != null && k.getNamespace().equals(XenoWarriors.MOD_ID) && SEASON_7_DISCS.contains(k.getPath()) && !com.xenowarriors.character.Seasons.unlockedForTab(7);
    }

    // ---------------------------------------------------------------- the mod's own creative tab
    public static final RegistryObject<Item> CORRUPTED_VILLAGER_SPAWN_EGG = ITEMS.register("corrupted_villager_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.xenowarriors.corrupted.ModCorrupted.CORRUPTED_VILLAGER,
                    0x3B2A4A, 0xB04CFF, new Item.Properties()));
    public static final RegistryObject<Item> C_SOUL_SPAWN_EGG = ITEMS.register("c_soul_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.xenowarriors.corrupted.ModCorrupted.C_SOUL,
                    0x0A0010, 0xFF3060, new Item.Properties()));
    public static final RegistryObject<Item> CORRUPTED_SOUL_SPAWN_EGG = ITEMS.register("corrupted_soul_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.xenowarriors.corrupted.ModCorrupted.CORRUPTED_SOUL,
                    0x14081F, 0xD77BFF, new Item.Properties()));

    // Season 3's foes: the Spell Caster (Elementalist), the Cynic Dancer (a Vessel) and the Ancient Swordstress (a C-soul)
    public static final RegistryObject<Item> SPELLCASTER_SPAWN_EGG = ITEMS.register("spellcaster_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.xenowarriors.foes.Foes.ELEMENTALIST, 0x2A2440, 0x8C6CFF, new Item.Properties()));
    public static final RegistryObject<Item> CYNIC_DANCER_SPAWN_EGG = ITEMS.register("cynic_dancer_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.xenowarriors.foes.Foes.VESSEL, 0x0C0C10, 0xD0202E, new Item.Properties()));
    public static final RegistryObject<Item> SWORDSTRESS_SPAWN_EGG = ITEMS.register("ancient_swordstress_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.xenowarriors.foes.Foes.SWORDSTRESS, 0x1E3A16, 0x7EE06A, new Item.Properties()));
    /** The Ancient Swordstress's greatsword (a rare drop): fights in the Aatrox greatsword's style with Epic Fight (wom:solar). */
    public static final RegistryObject<Item> SWORDSTRESS_GREATSWORD = ITEMS.register("swordstress_greatsword", () -> new net.minecraft.world.item.SwordItem(
            net.minecraft.world.item.Tiers.NETHERITE, 11, -3.0F, new Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));   // (16 damage: was 12)
    /** Zack's curved black knife, Kate's double-sided axe and Barry's glove blades (a pair, one on each glove). */
    public static final RegistryObject<Item> ZACK_KNIFE = ITEMS.register("zack_knife", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.DIAMOND, 3, -1.7F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> KAITLYN_AXE = ITEMS.register("kaitlyn_axe", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.DIAMOND, 6, -2.8F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Ai-oni's black-and-red electric guitar (the user's picture): swung like a club, and every hit rings out. */
    public static final RegistryObject<Item> AIONI_GUITAR = ITEMS.register("aioni_guitar", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.DIAMOND, 5, -2.9F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)) {
        @Override public boolean hurtEnemy(net.minecraft.world.item.ItemStack s, net.minecraft.world.entity.LivingEntity target, net.minecraft.world.entity.LivingEntity by) {
            target.level().playSound(null, target.blockPosition(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_GUITAR.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1F, 0.6F + target.getRandom().nextFloat() * 0.8F);
            return super.hurtEnemy(s, target, by);
        }
    });
    public static final RegistryObject<Item> BARRY_GLOVE_BLADE = ITEMS.register("barry_glove_blade", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.DIAMOND, 2, -1.6F,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Corrupted Mikiko's dark blade (his C-soul form carries it; now and then it's left behind when he's beaten). */
    public static final RegistryObject<Item> DARK_BLADE = ITEMS.register("dark_blade", () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.NETHERITE, 7, -2.5F,
            new Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));
    /** The Cynic Dancer's dark claws (Weapons of Harmony's Tsume style with Epic Fight). */
    public static final RegistryObject<Item> CYNIC_TSUME = ITEMS.register("cynic_tsume", () -> new net.minecraft.world.item.SwordItem(
            net.minecraft.world.item.Tiers.DIAMOND, 3, -1.8F, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));

    /** Ki guns like DragonMineZ's Blaster Cannon: registered (craftable, in the creative tab, carried by mobs) only with DragonMineZ. */
    private static final boolean DMZ = net.minecraftforge.fml.ModList.get() != null && net.minecraftforge.fml.ModList.get().isLoaded("dragonminez");
    public static final RegistryObject<Item> BLASTER_RIFLE = DMZ ? ITEMS.register("blaster_rifle",
            () -> new DmzGunItem(com.xenowarriors.compat.DmzGuns.Kind.RIFLE, new Item.Properties())) : null;
    public static final RegistryObject<Item> BURST_CANNON = DMZ ? ITEMS.register("burst_cannon",
            () -> new DmzGunItem(com.xenowarriors.compat.DmzGuns.Kind.BURST, new Item.Properties())) : null;
    public static final RegistryObject<Item> BLASTER_MORTAR = DMZ ? ITEMS.register("blaster_mortar",
            () -> new DmzGunItem(com.xenowarriors.compat.DmzGuns.Kind.MORTAR, new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON))) : null;

    public static final DeferredRegister<net.minecraft.world.item.CreativeModeTab> TABS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.CREATIVE_MODE_TAB, XenoWarriors.MOD_ID);

    /**
     * "Xeno Warriors": every item from this mod, filled in automatically from the item list (so anything new
     * shows up here by itself), with all the Karma hoodie colors.
     */
    public static final RegistryObject<net.minecraft.world.item.CreativeModeTab> TAB = TABS.register("xenowarriors",
            () -> net.minecraft.world.item.CreativeModeTab.builder()
                    .title(net.minecraft.network.chat.Component.translatable("itemGroup.xenowarriors"))
                    .icon(() -> new net.minecraft.world.item.ItemStack(HEKUBLADE.get()))
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .displayItems((params, out) -> {
                        for (RegistryObject<Item> entry : ITEMS.getEntries()) {
                            Item item = entry.get();
                            if (item == PHONE.get()) {
                                for (int st = 0; st < PhoneItem.STYLES.length; st++)
                                    for (int color : PhoneItem.COLORS) out.accept(PhoneItem.make(item, st, color));
                            } else if ((item == com.xenowarriors.boss.ZombieSaiyans.SPAWN_EGG.get() || item == com.xenowarriors.boss.EnderSaiyans.SPAWN_EGG.get() || item == com.xenowarriors.boss.XenoDragons.SPAWN_EGG.get()) && !com.xenowarriors.boss.ZombieSaiyans.dmz()) {
                                // (the Zombie Saiyan is a DragonMineZ boss: its egg only shows with DragonMineZ)
                            } else if (item == AURORA_MEDICINE.get() && !com.xenowarriors.character.Seasons.unlockedForTab(2)) {
                                // (the Aurora virus is Season 2: its medicine shows once Season 2 is unlocked, like the Season 2 stat boosts)
                            } else if (item instanceof com.xenowarriors.gov.KarmaScanner.Item ks) {
                                // every Karma Scanner tier in every lens colour (its own colour first)
                                out.accept(new net.minecraft.world.item.ItemStack(item));
                                for (int color : com.xenowarriors.gov.KarmaScanner.COLORS) if (color != ks.tier.color) out.accept(com.xenowarriors.gov.KarmaScanner.colored(item, color));
                            } else if (item == KARMA_HOODIE.get()) {
                                for (int color : KarmaHoodieItem.PRESETS) out.accept(KarmaHoodieItem.colored(item, color));
                            } else {
                                out.accept(item);
                            }
                        }
                    })
                    .build());

    private ModItems() {}

    public static void addToTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(KARMA_POTION);
            event.accept(KARMA_REGEN_POTION);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(FOX_WHISTLE);
            event.accept(BASE_KIT_CABIN); event.accept(BASE_KIT_SKY_ISLAND); event.accept(BASE_KIT_VILLAGE); event.accept(BASE_KIT_CASTLE);
            event.accept(BASE_KIT_TREEHOUSE); event.accept(BASE_KIT_BUNKER); event.accept(BASE_KIT_LAKE_HOUSE); event.accept(BASE_KIT_DOME_LAB);
            event.accept(BASE_KIT_TRAINING_GROUNDS); event.accept(BASE_KIT_MOUNTAIN_DOJO); event.accept(BASE_KIT_DESERT_OASIS); event.accept(HOME_KEY);
            event.accept(MUSIC_DISC_ZACK_EYECATCHER);
            event.accept(MUSIC_DISC_THINKING_OF_YOU);
            event.accept(MUSIC_DISC_STEP_INTO_THIS_NEW_WORLD);
            event.accept(MUSIC_DISC_THE_SKY_REBELLION);
            event.accept(MUSIC_DISC_GET_GROOVY);
            event.accept(MUSIC_DISC_GRAVITY_GLITCH_DUEL);
            event.accept(MUSIC_DISC_LUNAR_ASCENDENCE);
            event.accept(MUSIC_DISC_SMOKE_BREAK);
            event.accept(MUSIC_DISC_MIMICRY_EYE_CATCHER);
            event.accept(MUSIC_DISC_SKYBOUND_PURSUIT);
            event.accept(MUSIC_DISC_VIRTUAL_GRIND);
            event.accept(MUSIC_DISC_CORRUPTED_PULSE);
            event.accept(MUSIC_DISC_MAXS_CHILL_DAY);
            event.accept(MUSIC_DISC_CROWN_FOR_HEROINE);
            if (com.xenowarriors.character.Seasons.unlockedForTab(7)) {
                event.accept(MUSIC_DISC_ATHREA_BEAT);
                event.accept(MUSIC_DISC_FOX_KING);
                event.accept(MUSIC_DISC_ANGEL_OF_DEATH_SHOWCASE);
                event.accept(MUSIC_DISC_BOUNCE);
                event.accept(MUSIC_DISC_HOLY_MATRIMONY_BATTLE);
                event.accept(MUSIC_DISC_RAP_NOTE);
                event.accept(MUSIC_DISC_RANREA_ADA);
                event.accept(MUSIC_DISC_RANREA_EYECATCHER_JINGLE);
                event.accept(MUSIC_DISC_SKYBREAK_PURSUIT);
                event.accept(MUSIC_DISC_IMMORTAL_SIN);
                event.accept(MUSIC_DISC_THE_BLADE_WITHIN);
                event.accept(MUSIC_DISC_UNTITLED_SONG);
                event.accept(MUSIC_DISC_UPDATED_DEMON);
                event.accept(MUSIC_DISC_FIGHTING_ULTIMA);
                event.accept(MUSIC_DISC_JIGG_IN_YA_BOOTS);
                event.accept(MUSIC_DISC_TONIGHT_ITS_GOIN_DOWN);
            }
        }
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            for (int color : KarmaHoodieItem.PRESETS) event.accept(KarmaHoodieItem.colored(KARMA_HOODIE.get(), color));
            event.accept(SR_HOODIE);
            event.accept(SENJU_BLADE);
            event.accept(ASH_TO_ASH);
            event.accept(DUST_TO_DUST);
            event.accept(LOGAN_BLADE);
            event.accept(KEITA_BLADE);
            event.accept(KYRIE_RAPIER);
            event.accept(LEXY_CLAWS);
            event.accept(ZANE_BROOM);
            event.accept(MAX_KNIFE);
            event.accept(SAM_BAT);
            event.accept(ZACK_KNIFE);
            event.accept(KAITLYN_AXE);
            event.accept(AIONI_GUITAR);
            event.accept(BARRY_GLOVE_BLADE);
            event.accept(DARK_BLADE);
        }
    }
}
