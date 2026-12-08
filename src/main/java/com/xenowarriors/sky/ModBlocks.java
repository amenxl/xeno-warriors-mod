package com.xenowarriors.sky;

import com.xenowarriors.XenoWarriors;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, XenoWarriors.MOD_ID);

    /** The Home Chest: your bots bring their loot to the nearest one you placed (com.xenowarriors.home). */
    public static final RegistryObject<Block> BLUETOOTH_SPEAKER = BLOCKS.register("bluetooth_speaker", () -> new com.xenowarriors.music.Speakers.Block_(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(0.8F).sound(net.minecraft.world.level.block.SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Block> HOME_CHEST = BLOCKS.register("home_chest", () -> new com.xenowarriors.home.HomeChestBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).ignitedByLava()));

    /** A split story fight's wall: glowing Karma energy, see-through, unbreakable (but in Creative), no way through (story/KarmaWallBlock). */
    public static final RegistryObject<Block> KARMA_WALL = BLOCKS.register("karma_wall", () -> new com.xenowarriors.story.KarmaWallBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().lightLevel(s -> 12)
                    .emissiveRendering((s, l, p) -> true).isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                    .isValidSpawn((s, l, p, t) -> false).sound(SoundType.AMETHYST).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    /** Sky Ore: only in the sky islands; glows faintly; Karma Sensing can trace it. */
    public static final RegistryObject<Block> SKY_ORE = BLOCKS.register("sky_ore", () -> new DropExperienceBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(4.5F, 6F).requiresCorrectToolForDrops()
                    .sound(SoundType.AMETHYST).lightLevel(s -> 5), UniformInt.of(3, 7)));

    /** Corrupted Ore: deep underground, veined with corrupted-soul purple; Karma Sensing traces it (it glows purple). */
    public static final RegistryObject<Block> CORRUPTED_ORE = BLOCKS.register("corrupted_ore", () -> new com.xenowarriors.corrupted.CorruptedOreBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3.5F, 3F).requiresCorrectToolForDrops()
                    .sound(SoundType.DEEPSLATE).lightLevel(s -> 3), UniformInt.of(2, 5)));

    /** Fox Shards: fox-orange crystal shards in the stone (and deepslate) of the overworld. */
    public static final RegistryObject<Block> FOX_SHARD_ORE = BLOCKS.register("fox_shard_ore", () -> new DropExperienceBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3F, 3F).requiresCorrectToolForDrops()
                    .sound(SoundType.STONE).lightLevel(s -> 2), UniformInt.of(2, 5)));
    public static final RegistryObject<Block> DEEPSLATE_FOX_SHARD_ORE = BLOCKS.register("deepslate_fox_shard_ore", () -> new DropExperienceBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(4.5F, 3F).requiresCorrectToolForDrops()
                    .sound(SoundType.DEEPSLATE).lightLevel(s -> 2), UniformInt.of(3, 6)));
    public static final RegistryObject<Block> FOX_SHARD_BLOCK = BLOCKS.register("fox_shard_block", () -> new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3F, 4F).requiresCorrectToolForDrops()
                    .sound(SoundType.AMETHYST).lightLevel(s -> 7)));

    /** The newer ores: Moonstone, Karma Crystal, Demonite, Old World Relics, Aurora Gems. */
    public static final RegistryObject<Block> MOONSTONE_ORE = BLOCKS.register("moonstone_ore", () -> new DropExperienceBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(3F, 3F).requiresCorrectToolForDrops()
                    .sound(SoundType.STONE).lightLevel(s -> 4), UniformInt.of(2, 5)));
    public static final RegistryObject<Block> KARMA_CRYSTAL_ORE = BLOCKS.register("karma_crystal_ore", () -> new DropExperienceBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(4.5F, 3F).requiresCorrectToolForDrops()
                    .sound(SoundType.DEEPSLATE).lightLevel(s -> 6), UniformInt.of(3, 7)));
    public static final RegistryObject<Block> DEMONITE_ORE = BLOCKS.register("demonite_ore", () -> new DropExperienceBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.CRIMSON_NYLIUM).strength(3F, 3F).requiresCorrectToolForDrops()
                    .sound(SoundType.NETHER_ORE).lightLevel(s -> 3), UniformInt.of(3, 6)));
    public static final RegistryObject<Block> OLD_WORLD_ORE = BLOCKS.register("old_world_ore", () -> new DropExperienceBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(4F, 3F).requiresCorrectToolForDrops()
                    .sound(SoundType.STONE).lightLevel(s -> 0), UniformInt.of(4, 8)));
    public static final RegistryObject<Block> AURORA_GEM_ORE = BLOCKS.register("aurora_gem_ore", () -> new DropExperienceBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(3.5F, 3F).requiresCorrectToolForDrops()
                    .sound(SoundType.STONE).lightLevel(s -> 5), UniformInt.of(3, 6)));

    /** Data Ore: green-veined, found deep; Ultima's Data Sense finds it. Drops Data Shards. */
    public static final RegistryObject<Block> DATA_ORE = BLOCKS.register("data_ore", () -> new DropExperienceBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(4F, 5F).requiresCorrectToolForDrops()
                    .sound(SoundType.DEEPSLATE).lightLevel(s -> 4), UniformInt.of(2, 5)));

    /** The Collection Book on its stand (Mountain Village Element School). */
    public static final RegistryObject<Block> COLLECTION_BOOK = BLOCKS.register("collection_book", () -> new com.xenowarriors.collection.CollectionBookBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).noOcclusion()));

    /** Yuri's VR console (VR training + challenges). */
    public static final RegistryObject<Block> VR_CONSOLE = BLOCKS.register("vr_console", () -> new com.xenowarriors.vr.VrConsoleBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).strength(3F).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 9)));

    /** Bounty Board (village plazas, or craft one). */
    public static final RegistryObject<Block> BOUNTY_BOARD = BLOCKS.register("bounty_board", () -> new com.xenowarriors.bounty.BountyBoardBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2F).sound(SoundType.WOOD).noOcclusion()));

    /** Government healing pod (2 blocks, drawn about 2.6 tall; glows brighter with someone inside). Breaks loose only with a diamond pickaxe or better. */
    public static final RegistryObject<Block> HEALING_POD = BLOCKS.register("healing_pod", () -> new com.xenowarriors.gov.HealingPodBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(30F, 1200F).requiresCorrectToolForDrops()   // (tough: slow to break, blast-proof)
                    .sound(SoundType.METAL).lightLevel(s -> s.getValue(com.xenowarriors.gov.HealingPodBlock.OCCUPIED) ? 14 : 10).noOcclusion()));

    /** The reclining healing pod (Rhalix's in the Season 2 manga): the same pod, its capsule leaning back - you lie back in it. */
    public static final RegistryObject<Block> HEALING_POD_RECLINE = BLOCKS.register("healing_pod_recline", () -> new com.xenowarriors.gov.ReclinePodBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(30F, 1200F).requiresCorrectToolForDrops()
                    .sound(SoundType.METAL).lightLevel(s -> s.getValue(com.xenowarriors.gov.HealingPodBlock.OCCUPIED) ? 14 : 10).noOcclusion()));

    private ModBlocks() {}
}
