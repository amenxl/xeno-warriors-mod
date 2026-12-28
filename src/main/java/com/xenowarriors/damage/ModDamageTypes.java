package com.xenowarriors.damage;

import com.xenowarriors.XenoWarriors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Damage types are defined in data/xenowarriors/damage_type/. */
public final class ModDamageTypes {
    public static final ResourceKey<DamageType> KISHI =
            ResourceKey.create(Registries.DAMAGE_TYPE, XenoWarriors.id("kishi"));

    public static final ResourceKey<DamageType> EARTH_WAVE =
            ResourceKey.create(Registries.DAMAGE_TYPE, XenoWarriors.id("earth_wave"));

    public static final ResourceKey<DamageType> GRAVITY_COMPRESS =
            ResourceKey.create(Registries.DAMAGE_TYPE, XenoWarriors.id("gravity_compress"));
    public static final ResourceKey<DamageType> BANG =
            ResourceKey.create(Registries.DAMAGE_TYPE, XenoWarriors.id("bang"));
    public static final ResourceKey<DamageType> GRAVITY_BARRAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, XenoWarriors.id("gravity_barrage"));

    public static final ResourceKey<DamageType> HEKUBLADE_SCATTER = key("hekublade_scatter");
    public static final ResourceKey<DamageType> KITSUNE = key("kitsune");
    public static final ResourceKey<DamageType> NETSU = key("netsu");
    public static final ResourceKey<DamageType> FIRE_BLITZ = key("fire_blitz");
    public static final ResourceKey<DamageType> BLAZING_WIND = key("blazing_wind");
    public static final ResourceKey<DamageType> HEKUBLADE_RAIN = key("hekublade_rain");
    /** Kamatsu Norio Style of Life: a note's hit (a strike - it scales with DragonMineZ strike damage, not its melee rules). */
    public static final ResourceKey<DamageType> STYLE_OF_LIFE = key("style_of_life");

    /** A summoned gun's bullet (the Hekublade and wire guns): like any gun's, never a punch - DragonMineZ throws punches with a gun in hand away. */
    public static final ResourceKey<DamageType> GUN_SHOT = key("gun_shot");

    private static ResourceKey<DamageType> key(String id) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, XenoWarriors.id(id));
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> key, Entity direct, Entity owner) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key), direct, owner);
    }

    private ModDamageTypes() {}

    private static DamageSource of(Level level, ResourceKey<DamageType> key, Entity direct, Entity owner) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key), direct, owner);
    }

    public static DamageSource gravityCompress(Level level, Entity direct, Entity owner) { return of(level, GRAVITY_COMPRESS, direct, owner); }

    public static DamageSource bang(Level level, Entity direct, Entity owner) { return of(level, BANG, direct, owner); }

    public static DamageSource gravityBarrage(Level level, Entity direct, Entity owner) { return of(level, GRAVITY_BARRAGE, direct, owner); }

    public static DamageSource earthWave(Level level, Entity wave, Entity owner) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(EARTH_WAVE),
                wave, owner);
    }

    public static DamageSource kishi(Level level, Entity dome, Entity owner) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(KISHI),
                dome, owner);
    }
}
