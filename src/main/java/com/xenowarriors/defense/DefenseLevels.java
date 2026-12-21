package com.xenowarriors.defense;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Defense mode's 20 levels (and Infinite): which map, how many waves and gates, how many enemies and how strong, who
 * comes (Heartless with Kingdom Keys, DragonMineZ's foes with it, Xeno Warriors' own and the usual monsters), and the
 * boss at the end of every fifth level.
 */
public final class DefenseLevels {
    private DefenseLevels() {}

    public static final int LEVELS = 20;

    public static DefenseMaps.Map map(int level) { return DefenseMaps.MAPS.get(Math.floorMod(level - 1, DefenseMaps.MAPS.size())); }

    public static int waves(int level) { return level <= 0 ? Integer.MAX_VALUE : 3 + (level - 1) / 4; }

    /** Gates the enemies use (more as the levels go up; all of a map's in Infinite). */
    public static int gates(int level, DefenseMaps.Map m) { return level <= 0 ? m.gates() : Math.min(m.gates(), 1 + (level - 1) / 5); }

    /** Enemies in a wave (more for more players). */
    public static int count(int level, int wave, int players) {
        int base = level <= 0 ? 10 + wave * 3 : 6 + level + wave * 3;
        return Math.round(base * (1F + 0.5F * Math.max(0, players - 1)));
    }

    /** Their Xeno Warriors level (scaling/EnemyScaling: health and damage). */
    public static int enemyLevel(int level, int wave) { return level <= 0 ? 10 + wave * 6 : 1 + (level - 1) * 6 + wave * 2; }

    /** A boss closes the last wave of every fifth level (and every fifth wave of Infinite). */
    public static boolean bossWave(int level, int wave) { return level <= 0 ? wave % 5 == 0 : level % 5 == 0 && wave == waves(level); }

    public static int buildSeconds(int wave) { return wave <= 1 ? 60 : 30; }

    static final String[] XW = {"minecraft:zombie", "minecraft:husk", "minecraft:skeleton", "minecraft:spider", "minecraft:vindicator", "minecraft:pillager"};
    static final String[] KK = {"kingdomkeys:shadow", "kingdomkeys:soldier", "kingdomkeys:large_body", "kingdomkeys:red_nocturne", "kingdomkeys:blue_rhapsody",
            "kingdomkeys:yellow_opera", "kingdomkeys:green_requiem", "kingdomkeys:minute_bomb", "kingdomkeys:skater_bomb", "kingdomkeys:dire_plant",
            "kingdomkeys:assassin", "kingdomkeys:dusk", "kingdomkeys:dragoon", "kingdomkeys:mega_shadow"};
    static final String[] DMZ = {"dragonminez:saga_saibaman1", "dragonminez:saga_saibaman2", "dragonminez:saga_saibaman3", "dragonminez:red_ribbon_soldier",
            "dragonminez:saga_friezasoldier01", "dragonminez:saga_friezasoldier02", "dragonminez:saga_friezasoldier03", "dragonminez:saga_slug_soldier",
            "dragonminez:saga_cell_jr", "dragonminez:robot1", "dragonminez:robot2"};
    static final String[] BOSSES_KK = {"kingdomkeys:giga_shadow", "kingdomkeys:mega_shadow"};
    static final String[] BOSSES_DMZ = {"dragonminez:saga_raditz", "dragonminez:saga_nappa", "dragonminez:saga_zarbon", "dragonminez:saga_recoome", "dragonminez:saga_cell_imperfect"};
    static final String[] BOSSES_XW = {"minecraft:ravager", "minecraft:evoker"};

    private static List<String> present(String[] ids) {
        List<String> l = new ArrayList<>();
        for (String id : ids) if (ForgeRegistries.ENTITY_TYPES.containsKey(new ResourceLocation(id))) l.add(id);
        return l;
    }

    /** Who can come: the usual monsters always, Heartless and DragonMineZ's foes when those mods are there (more of them later on). */
    public static String pick(int level, int wave, RandomSource r) {
        List<String> pool = new ArrayList<>(present(XW));
        boolean kk = ModList.get().isLoaded("kingdomkeys"), dmz = ModList.get().isLoaded("dragonminez");
        int tier = level <= 0 ? 14 : Math.min(14, 3 + level / 2 + wave);
        if (kk) { List<String> k = present(KK); for (int i = 0; i < Math.min(tier, k.size()); i++) { pool.add(k.get(i)); pool.add(k.get(i)); } }
        if (dmz) { List<String> d = present(DMZ); for (int i = 0; i < Math.min(tier, d.size()); i++) { pool.add(d.get(i)); pool.add(d.get(i)); } }
        return pool.get(r.nextInt(pool.size()));
    }

    public static String boss(int level, RandomSource r) {
        List<String> pool = new ArrayList<>();
        if (ModList.get().isLoaded("kingdomkeys")) pool.addAll(present(BOSSES_KK));
        if (ModList.get().isLoaded("dragonminez")) pool.addAll(present(BOSSES_DMZ));
        if (pool.isEmpty()) pool.addAll(present(BOSSES_XW));
        return pool.isEmpty() ? "minecraft:ravager" : pool.get(r.nextInt(pool.size()));
    }

    public static EntityType<?> type(String id) { return ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id)); }
}
