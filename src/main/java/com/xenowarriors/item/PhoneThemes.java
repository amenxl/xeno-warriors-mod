package com.xenowarriors.item;

import com.xenowarriors.character.CharacterType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Each character's own phone: its wallpaper colours and pattern (fire for Mikiko, lightning for Rhalix, circuits for
 * Ultima...), their group's logo on it, the case's colour and a ringtone that fits them. The defaults in Settings
 * ("Character theme", "Character's ringtone", "Character colour") follow whoever you're playing.
 */
public final class PhoneThemes {
    private PhoneThemes() {}

    /** Wallpaper patterns. */
    public static final int STARS = 0, EMBERS = 1, WAVES = 2, PETALS = 3, CIRCUIT = 4, LEAVES = 5, NOTES = 6, LIGHTNING = 7, SNOW = 8, FEATHERS = 9, SMOKE = 10, MAGIC = 11;

    /** top / bottom wallpaper colours, its pattern, the pattern's colour, a group logo (textures/gui/logo_*.png, or ""), the case colour. */
    public record Theme(int top, int bottom, int pattern, int ink, String logo, int caseColor, PhoneSettings.Tone tone) {}

    private static PhoneSettings.Tone tone(String name, SoundEvent s, int speed, float... notes) { return new PhoneSettings.Tone(name, s, notes, speed); }

    private static final PhoneSettings.Tone FOX_BLAZE = tone("Fox Blaze", SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 3, 1.0F, 1.19F, 1.5F, 2.0F, 1.5F, 1.78F, 2.0F, 0),
            THUNDER = tone("Thunderclap", SoundEvents.NOTE_BLOCK_BASS.value(), 3, 0.6F, 0.6F, 0.9F, 0, 0.6F, 0.8F, 1.2F, 0),
            SYSTEM = tone("System Alert", SoundEvents.NOTE_BLOCK_BIT.value(), 2, 1.5F, 1.5F, 0, 2.0F, 2.0F, 0, 1.5F, 2.0F),
            HUM = tone("Hum", SoundEvents.NOTE_BLOCK_CHIME.value(), 5, 1.0F, 1.12F, 1.33F, 1.12F, 1.0F, 0, 1.33F, 0),
            GRAVITY = tone("Gravity Pop", SoundEvents.NOTE_BLOCK_BELL.value(), 3, 2.0F, 1.5F, 1.19F, 1.0F, 0, 1.0F, 1.5F, 0),
            WINGS = tone("Wingbeat", SoundEvents.NOTE_BLOCK_FLUTE.value(), 4, 1.0F, 1.33F, 1.5F, 0, 1.5F, 1.78F, 2.0F, 0),
            MOON = tone("Moonlight", SoundEvents.NOTE_BLOCK_HARP.value(), 5, 0.75F, 0.94F, 1.12F, 1.5F, 0, 1.12F, 0.94F, 0),
            PATROL = tone("Patrol", SoundEvents.NOTE_BLOCK_BANJO.value(), 3, 1.0F, 1.0F, 1.33F, 1.5F, 0, 1.5F, 1.33F, 0),
            DISCO = tone("Disco Drop", SoundEvents.NOTE_BLOCK_BASS.value(), 3, 0.7F, 0, 0.7F, 1.05F, 0.94F, 0, 0.84F, 0.7F),
            DEMON = tone("Dark Call", SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 6, 0.6F, 0, 0.7F, 0, 0.6F, 0.5F, 0, 0),
            HACKER = tone("Keystrokes", SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), 2, 1.5F, 1.68F, 1.5F, 2.0F, 0, 1.5F, 1.33F, 0),
            SPELL = tone("Spellbook", SoundEvents.NOTE_BLOCK_CHIME.value(), 3, 1.0F, 1.26F, 1.5F, 1.89F, 2.0F, 1.89F, 1.5F, 0),
            REBEL = tone("Rebel Riff", SoundEvents.NOTE_BLOCK_GUITAR.value(), 3, 0.9F, 0.9F, 1.2F, 1.35F, 0, 1.2F, 0.9F, 0),
            SHADOW = tone("Shadow Step", SoundEvents.NOTE_BLOCK_PLING.value(), 4, 0.8F, 0, 0.95F, 0, 1.07F, 0.95F, 0.8F, 0),
            WANDER = tone("Wanderer", SoundEvents.NOTE_BLOCK_FLUTE.value(), 5, 0.84F, 1.0F, 1.12F, 1.26F, 1.12F, 1.0F, 0, 0),
            FARM = tone("Farm Bell", SoundEvents.NOTE_BLOCK_COW_BELL.value(), 4, 1.0F, 0, 1.0F, 1.33F, 0, 1.0F, 1.5F, 0),
            ROYAL = tone("Royal Fanfare", SoundEvents.NOTE_BLOCK_BELL.value(), 4, 1.0F, 1.0F, 1.5F, 0, 1.33F, 1.5F, 2.0F, 0),
            FASHION = tone("Runway", SoundEvents.NOTE_BLOCK_PLING.value(), 3, 1.26F, 1.5F, 1.68F, 2.0F, 0, 1.68F, 2.0F, 0),
            GUARD = tone("Guard Horn", SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 5, 0.9F, 1.2F, 0, 0.9F, 1.35F, 0, 0, 0),
            BEAST = tone("Beast Drum", SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 3, 1.0F, 0, 1.0F, 1.0F, 0, 1.2F, 0, 0);

    private static Theme th(int color, int pattern, String logo, PhoneSettings.Tone tone) {
        int r = (color >> 16) & 255, g = (color >> 8) & 255, b = color & 255;
        int top = 0xFF000000 | (r * 55 / 100) << 16 | (g * 55 / 100) << 8 | (b * 55 / 100);
        int bottom = 0xFF000000 | (r * 12 / 100 + 6) << 16 | (g * 12 / 100 + 6) << 8 | (b * 12 / 100 + 10);
        int ink = 0xFF000000 | Math.min(255, r + 70) << 16 | Math.min(255, g + 70) << 8 | Math.min(255, b + 70);
        int caseC = 0xFF000000 | (r * 70 / 100) << 16 | (g * 70 / 100) << 8 | (b * 70 / 100);
        return new Theme(top, bottom, pattern, ink, logo, caseC, tone);
    }

    public static Theme of(CharacterType t) {
        int c = t == null ? 0x8090A0 : t.getColor() & 0xFFFFFF;
        if (t == null) return th(c, STARS, "", PhoneSettings.TONES[0]);
        return switch (t) {
            case MIKIKO -> th(c, EMBERS, "logo_xeno_warriors", FOX_BLAZE);
            case RHALIX -> th(c, LIGHTNING, "logo_xeno_warriors", THUNDER);
            case ULTIMA -> th(c, CIRCUIT, "logo_government", SYSTEM);
            case KAERU -> th(c, NOTES, "logo_orenji", HUM);
            case KYRIE -> th(c, STARS, "logo_sky_patrol", GRAVITY);
            case LEXY -> th(c, FEATHERS, "logo_sky_rebellion", WINGS);
            case MAX -> th(c, STARS, "logo_government", MOON);
            case SAM -> th(c, FEATHERS, "logo_sky_patrol", PATROL);
            case TECHNICA -> th(c, CIRCUIT, "logo_government", SYSTEM);
            case STEVIE, GARRY -> th(c, NOTES, "logo_freedom_fighters", DISCO);
            case AIONI, ZACK, KAITLYN -> th(c, SMOKE, "logo_demons", t == CharacterType.AIONI ? DEMON : SHADOW);
            case YURI -> th(c, CIRCUIT, "logo_government", HACKER);
            case ZANE -> th(c, MAGIC, "logo_freedom_fighters", SPELL);
            case LOGAN, KILL, KEITA -> th(c, FEATHERS, "logo_sky_rebellion", t == CharacterType.LOGAN ? GUARD : REBEL);
            case AVA, PERSEPHONE -> th(c, SMOKE, "logo_sky_rebellion", t == CharacterType.AVA ? BEAST : SHADOW);
            case SENJU -> th(c, FEATHERS, "logo_sky_rebellion", ROYAL);
            case KYLE -> th(c, CIRCUIT, "logo_government", SYSTEM);
            case CHASE -> th(c, LEAVES, "logo_wanderers", WANDER);
            case FOX_GIRL -> th(c, LEAVES, "logo_freedom_fighters", FARM);
            case ATHREA, RANREA -> th(c, PETALS, "logo_sky_patrol", FASHION);
            case SAINEA, KOIXEA -> th(c, PETALS, "logo_royal_skylanders", ROYAL);
            case DEMON_BARRY -> th(c, EMBERS, "logo_wanderers", BEAST);
            default -> th(c, STARS, "", PhoneSettings.TONES[0]);
        };
    }
}
