package com.xenowarriors;

import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The mod's own sounds (files in assets/xenowarriors/sounds/). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, XenoWarriors.MOD_ID);

    /** Whoosh, fire crackle and a metallic "shing" as the Hekublade forms. */
    public static final RegistryObject<SoundEvent> STOMACH_GROWL = SOUNDS.register("stomach_growl",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("stomach_growl")));
    public static final RegistryObject<SoundEvent> HEKUBLADE_SUMMON = SOUNDS.register("hekublade_summon",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("hekublade_summon")));

    /** Music disc: "Zack Eyecatcher". */
    public static final RegistryObject<SoundEvent> ZACK_EYECATCHER = SOUNDS.register("music_disc.zack_eyecatcher",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.zack_eyecatcher")));

    /** Music disc: "Thinking of You". */
    public static final RegistryObject<SoundEvent> THINKING_OF_YOU = SOUNDS.register("music_disc.thinking_of_you",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.thinking_of_you")));

    /** Music disc: "Step Into This New World, Recarnet!" (the theme). */
    public static final RegistryObject<SoundEvent> STEP_INTO_THIS_NEW_WORLD = SOUNDS.register("music_disc.step_into_this_new_world",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.step_into_this_new_world")));

    /** Music disc: "The Sky Rebellion is Approaching!". */
    public static final RegistryObject<SoundEvent> THE_SKY_REBELLION = SOUNDS.register("music_disc.the_sky_rebellion_is_approaching",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.the_sky_rebellion_is_approaching")));

    /** Music disc: "It's Time to Get Groovy". */
    public static final RegistryObject<SoundEvent> GET_GROOVY = SOUNDS.register("music_disc.its_time_to_get_groovy",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.its_time_to_get_groovy")));

    /** Music disc: "Gravity Glitch Duel". */
    public static final RegistryObject<SoundEvent> GRAVITY_GLITCH_DUEL = SOUNDS.register("music_disc.gravity_glitch_duel",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.gravity_glitch_duel")));

    /** Music disc: "Lunar Ascendence". */
    public static final RegistryObject<SoundEvent> LUNAR_ASCENDENCE = SOUNDS.register("music_disc.lunar_ascendence",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.lunar_ascendence")));

    /** Music disc: "Smoke Break". */
    public static final RegistryObject<SoundEvent> SMOKE_BREAK = SOUNDS.register("music_disc.smoke_break",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.smoke_break")));

    /** Music disc: "Mimicry Eye Catcher". */
    public static final RegistryObject<SoundEvent> MIMICRY_EYE_CATCHER = SOUNDS.register("music_disc.mimicry_eye_catcher",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.mimicry_eye_catcher")));

    /** Music disc: "SkyBound Pursuit". */
    public static final RegistryObject<SoundEvent> SKYBOUND_PURSUIT = SOUNDS.register("music_disc.skybound_pursuit",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.skybound_pursuit")));

    /** Music disc: "Virtual Grind". */
    public static final RegistryObject<SoundEvent> VIRTUAL_GRIND = SOUNDS.register("music_disc.virtual_grind",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.virtual_grind")));

    /** Music disc: "Corrupted Pulse". */
    public static final RegistryObject<SoundEvent> CORRUPTED_PULSE = SOUNDS.register("music_disc.corrupted_pulse",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.corrupted_pulse")));

    /** Music disc: "Max's Chill Day". */
    public static final RegistryObject<SoundEvent> MAXS_CHILL_DAY = SOUNDS.register("music_disc.maxs_chill_day",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.maxs_chill_day")));

    /** Music disc: "Crown for Heroine". */
    public static final RegistryObject<SoundEvent> CROWN_FOR_HEROINE = SOUNDS.register("music_disc.crown_for_heroine",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.crown_for_heroine")));

    /** Music disc (Season 7): "Athrea Beat". */
    public static final RegistryObject<SoundEvent> ATHREA_BEAT = SOUNDS.register("music_disc.athrea_beat",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.athrea_beat")));

    /** Music disc (Season 7): "Fox King". */
    public static final RegistryObject<SoundEvent> FOX_KING = SOUNDS.register("music_disc.fox_king",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.fox_king")));

    /** Music disc (Season 7): "Angel of Death Showcase". */
    public static final RegistryObject<SoundEvent> ANGEL_OF_DEATH_SHOWCASE = SOUNDS.register("music_disc.angel_of_death_showcase",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.angel_of_death_showcase")));

    /** Music disc (Season 7): "Bounce". */
    public static final RegistryObject<SoundEvent> BOUNCE = SOUNDS.register("music_disc.bounce",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.bounce")));

    /** Music disc (Season 7): "Holy Matrimony Battle". */
    public static final RegistryObject<SoundEvent> HOLY_MATRIMONY_BATTLE = SOUNDS.register("music_disc.holy_matrimony_battle",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.holy_matrimony_battle")));

    /** Music disc (Season 7): "Rap Note". */
    public static final RegistryObject<SoundEvent> RAP_NOTE = SOUNDS.register("music_disc.rap_note",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.rap_note")));

    /** Music disc (Season 7): "Ranrea Ada". */
    public static final RegistryObject<SoundEvent> RANREA_ADA = SOUNDS.register("music_disc.ranrea_ada",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.ranrea_ada")));

    /** Music disc (Season 7): "Ranrea Eye Catcher (Ada Jingle)". */
    public static final RegistryObject<SoundEvent> RANREA_EYECATCHER_JINGLE = SOUNDS.register("music_disc.ranrea_eyecatcher_jingle",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.ranrea_eyecatcher_jingle")));

    /** Music disc (Season 7): "Skybreak Pursuit". */
    public static final RegistryObject<SoundEvent> SKYBREAK_PURSUIT = SOUNDS.register("music_disc.skybreak_pursuit",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.skybreak_pursuit")));

    /** Music disc (Season 7): "Immortal Sin". */
    public static final RegistryObject<SoundEvent> IMMORTAL_SIN = SOUNDS.register("music_disc.immortal_sin",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.immortal_sin")));

    /** Music disc (Season 7): "The Blade Within". */
    public static final RegistryObject<SoundEvent> THE_BLADE_WITHIN = SOUNDS.register("music_disc.the_blade_within",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.the_blade_within")));

    /** Music disc (Season 7): "Untitled Song". */
    public static final RegistryObject<SoundEvent> UNTITLED_SONG = SOUNDS.register("music_disc.untitled_song",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.untitled_song")));

    /** Music disc (Season 7): "Updated Demon". */
    public static final RegistryObject<SoundEvent> UPDATED_DEMON = SOUNDS.register("music_disc.updated_demon",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.updated_demon")));

    /** Music disc (Season 7): "Fighting Ultima". */
    public static final RegistryObject<SoundEvent> FIGHTING_ULTIMA = SOUNDS.register("music_disc.fighting_ultima",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.fighting_ultima")));

    /** Music disc (Season 7): "Jigg In Ya Boots". */
    public static final RegistryObject<SoundEvent> JIGG_IN_YA_BOOTS = SOUNDS.register("music_disc.jigg_in_ya_boots",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.jigg_in_ya_boots")));

    /** Music disc (Season 7): "Tonight It's Goin Down". */
    public static final RegistryObject<SoundEvent> TONIGHT_ITS_GOIN_DOWN = SOUNDS.register("music_disc.tonight_its_goin_down",
            () -> SoundEvent.createVariableRangeEvent(XenoWarriors.id("music_disc.tonight_its_goin_down")));

    private ModSounds() {}
}
