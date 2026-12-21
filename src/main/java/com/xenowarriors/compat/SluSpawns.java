package com.xenowarriors.compat;

import com.xenowarriors.XenoWarriors;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Soulslike Universe (slu): every mob of it now (it was just the knights - the user: "all the mobs in that mod", still way
 * too many - make them rare). Its knights (Knight, Dark / Elite / Hollow / Noble / Mad... Knight) came in crowds
 * (the user's report). It adds them to every biome of every dimension, so where few other mobs spawn (the Nether, the
 * End, other mods' dimensions, the Recarnet) they filled the place. Natural and chunk-generation spawns of them are
 * cut to about one in fifty in the Overworld, one in a hundred in other dimensions and one in a hundred and fifty
 * in the Recarnet - and never more than two near each other anywhere (one in other dimensions). Spawn eggs, spawners,
 * commands and their own structures' summons are left alone.
 * In the dark (low light, or under a roof / an overhang - like the shade under Kami's Lookout, where they kept
 * gathering) only a tenth of that is kept, and just one near another.
 * Now (0.314): all its mobs, a quarter of the old share (1 in 200 in the Overworld, 1 in 350 elsewhere, 1 in 500 in the
 * Recarnet), and only one of them within 64 blocks.
 * Now (0.316): none at all in the Recarnet (the user: "don't spawn in any of the mobs from the Souls-like mod in the
 * Recarnet world") - natural, chunk-generation, spawner and structure spawns are all stopped there, and any already
 * saved in it are removed when they load. Only spawn eggs and commands still put one there.
 * Now (0.319): the same everywhere but the Recarnet (the user: "the same for all dimensions") - the Overworld's 1 in 200
 * and one within 64 blocks in the Nether, the End and other mods' dimensions too.
 * Now (0.328): none at all in the Nether and the End either (the user: "don't spawn at all in the nether, as well as
 * the end dimension"), nor in Kingdom Keys' dimensions (Dive to the Heart, the Realm of Darkness, Castle Oblivion...):
 * the same as the Recarnet - stopped, and saved ones removed as they load.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SluSpawns {
    /** The share of their natural spawns that still happen: the Overworld (was 1 in 8, then 1 in 25: the user - still a lot). */
    public static final float KEEP = 0.005F;
    /** In the Recarnet (few other mobs there, so they filled it). */
    public static final float KEEP_RECARNET = 0.002F;
    /** No more than this many near each other (64 blocks), in every dimension. */
    public static final int NEAR = 1, RECARNET_NEAR = 1;

    /** In the dark (light 7 or less, or no sky above): this share of the above is kept. */
    public static final float DARK = 0.1F;

    private SluSpawns() {}

    /** A dark spot: little light, or no open sky above it (under the Lookout, in a cave, under trees or a roof). */
    public static boolean dark(net.minecraft.world.level.LevelAccessor l, net.minecraft.core.BlockPos pos) {
        return l.getMaxLocalRawBrightness(pos) <= 7 || !l.canSeeSky(pos);
    }

    /** Any of the mod's mobs (knights, bosses, the rest). */
    public static boolean slu(net.minecraft.world.entity.EntityType<?> t) {
        var id = ForgeRegistries.ENTITY_TYPES.getKey(t);
        return id != null && id.getNamespace().equals("slu");
    }

    /** (Tests) the share kept in this dimension. */
    public static float keep(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim) {
        if (dim == com.xenowarriors.recarnet.Recarnet.LEVEL) return KEEP_RECARNET;
        return KEEP;                                                              // (every other dimension the same as the Overworld)
    }

    /** (Tests) Recarnet spawns of them stopped / saved ones removed. */
    public static int recarnetCut, recarnetRemoved;

    /** A spawn a player asked for (an egg, a command) - the only way one still gets into the Recarnet. */
    public static boolean asked(MobSpawnType why) { return why == MobSpawnType.SPAWN_EGG || why == MobSpawnType.COMMAND; }

    /** Where none of them spawn at all: the Recarnet, the Nether, the End, and Kingdom Keys' dimensions. */
    public static boolean noneIn(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim) {
        if (dim == com.xenowarriors.recarnet.Recarnet.LEVEL || dim == net.minecraft.world.level.Level.NETHER || dim == net.minecraft.world.level.Level.END) return true;
        String ns = dim.location().getNamespace();
        return ns.equals("kingdomkeys") || ns.equals("magicksaddon");
    }

    /** No slu mob gets into those dimensions unless a player asked for it. */
    public static boolean blockedInRecarnet(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim, net.minecraft.world.entity.EntityType<?> t, MobSpawnType why) {
        return noneIn(dim) && slu(t) && !asked(why);
    }

    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.FinalizeSpawn event) {
        MobSpawnType why = event.getSpawnType();
        if (blockedInRecarnet(event.getEntity().level().dimension(), event.getEntity().getType(), why)) {
            event.setSpawnCancelled(true); recarnetCut++; return;
        }
        if (why != MobSpawnType.NATURAL && why != MobSpawnType.CHUNK_GENERATION) return;
        if (!slu(event.getEntity().getType())) return;
        var e = event.getEntity();
        var dim = e.level().dimension();
        boolean dark = dark(event.getLevel(), e.blockPosition());
        if (e.getRandom().nextFloat() >= keep(dim) * (dark ? DARK : 1F)) { event.setSpawnCancelled(true); return; }
        int near = NEAR;                                                          // (the same in every dimension)
        if (event.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, e.getBoundingBox().inflate(64), m -> slu(m.getType())).size() >= near)
            event.setSpawnCancelled(true);
    }

    /** Ones already saved in those dimensions (from before this change) are removed as they load. */
    @SubscribeEvent
    public static void onJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() || event.getLevel().isClientSide() || !noneIn(event.getLevel().dimension())) return;
        if (event.getEntity() instanceof net.minecraft.world.entity.Mob && slu(event.getEntity().getType())) { event.setCanceled(true); recarnetRemoved++; }
    }
}
