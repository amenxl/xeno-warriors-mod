package com.xenowarriors.item;

import com.xenowarriors.XenoWarriors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The phone's Settings app: wallpaper, ringtone, ring volume, request alerts, 12/24-hour clock and an accent colour.
 * Kept in your save (the server needs the ringtone - everyone near you hears it) and sent to your screen.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PhoneSettings {
    private PhoneSettings() {}

    public static final int WALLPAPER = 0, RINGTONE = 1, VOLUME = 2, ALERTS = 3, CLOCK = 4, ACCENT = 5, COUNT = 6;

    public static final String[] WALLPAPERS = {"Midnight", "Sunset", "Ocean", "Forest", "Sakura", "Galaxy", "Karma", "Ember", "Your character", "Character theme"};
    /** Each wallpaper's top and bottom colours (the last: your character's portrait over the first). */
    public static final int[][] WALL_COLORS = {{0xFF1A1E2C, 0xFF10131C}, {0xFFFF8A4C, 0xFF6A2A6A}, {0xFF2A8ACC, 0xFF0A2440}, {0xFF3A7A3A, 0xFF102A14},
            {0xFFF4B4D4, 0xFF9A4A7A}, {0xFF2A1A4A, 0xFF05050F}, {0xFF8A3CC8, 0xFF2A0A40}, {0xFFE05A20, 0xFF301008}, {0xFF1A1E2C, 0xFF10131C}, {0xFF1A1E2C, 0xFF10131C}};   // (the last: PhoneThemes)

    /** A ringtone: its instrument, its eight notes (pitches; 0 = a rest), and how fast (ticks a note). */
    public record Tone(String name, SoundEvent sound, float[] notes, int speed) {}
    public static final Tone[] TONES = {
            new Tone("Classic", SoundEvents.NOTE_BLOCK_BELL.value(), new float[]{1.2F, 1.6F, 1.35F, 1.8F, 0, 1.2F, 1.6F, 1.35F}, 5),
            new Tone("Chime", SoundEvents.NOTE_BLOCK_CHIME.value(), new float[]{1.0F, 1.26F, 1.5F, 2.0F, 0, 1.5F, 2.0F, 0}, 4),
            new Tone("Xylophone", SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), new float[]{1.0F, 1.12F, 1.26F, 1.5F, 1.68F, 1.5F, 1.26F, 0}, 3),
            new Tone("Flute", SoundEvents.NOTE_BLOCK_FLUTE.value(), new float[]{1.0F, 0, 1.33F, 0, 1.5F, 1.33F, 1.0F, 0}, 5),
            new Tone("Arcade", SoundEvents.NOTE_BLOCK_BIT.value(), new float[]{1.0F, 1.5F, 2.0F, 1.5F, 1.0F, 1.5F, 2.0F, 0}, 3),
            new Tone("Bass Groove", SoundEvents.NOTE_BLOCK_BASS.value(), new float[]{0.7F, 0, 0.7F, 0.94F, 0, 0.84F, 0.7F, 0}, 4),
            new Tone("Banjo", SoundEvents.NOTE_BLOCK_BANJO.value(), new float[]{1.0F, 1.26F, 1.5F, 1.26F, 1.0F, 0, 1.0F, 0}, 4),
            new Tone("Cow Bell", SoundEvents.NOTE_BLOCK_COW_BELL.value(), new float[]{1.0F, 1.0F, 0, 1.33F, 0, 1.0F, 0, 0}, 4),
            new Tone("Character's own", SoundEvents.NOTE_BLOCK_BELL.value(), new float[]{1.2F, 1.6F, 1.35F, 1.8F, 0, 1.2F, 1.6F, 1.35F}, 5)};   // (the last: whoever you play - PhoneThemes)
    public static final int THEME_WALL = 9, THEME_TONE = 8, THEME_ACCENT = 6;

    /** The ringtone this player hears: the one picked, or (Character's own) the one of who they're playing. */
    public static Tone tone(Player p) { return tone(get(p, RINGTONE), com.xenowarriors.character.ModCapabilities.getType(p)); }

    public static Tone tone(int index, com.xenowarriors.character.CharacterType t) {
        int i = Math.floorMod(index, TONES.length);
        return i == THEME_TONE ? PhoneThemes.of(t).tone() : TONES[i];
    }
    public static final String[] VOLUMES = {"Silent", "Quiet", "Normal", "Loud"};
    public static final float[] VOLUME_MULT = {0F, 0.4F, 1F, 1.6F};
    public static final String[] ONOFF = {"On", "Off"};
    public static final String[] CLOCKS = {"12-hour", "24-hour"};
    public static final String[] ACCENTS = {"Sky", "Rose", "Mint", "Gold", "Violet", "Crimson", "Character colour"};
    public static final int[] ACCENT_COLORS = {0xFF60C8FF, 0xFFFF7AB8, 0xFF60E0A0, 0xFFFFC84A, 0xFFB07AFF, 0xFFFF5A5A, 0xFF60C8FF};   // (the last: who you play)

    /** How many choices each setting has. */
    public static int choices(int key) {
        return switch (key) { case WALLPAPER -> WALLPAPERS.length; case RINGTONE -> TONES.length; case VOLUME -> VOLUMES.length; case ALERTS -> 2; case CLOCK -> 2; case ACCENT -> ACCENTS.length; default -> 1; };
    }

    /** The defaults: your character's theme, ringtone and colour; Normal, alerts on, 12-hour. */
    public static final int[] DEFAULTS = {9, 8, 2, 0, 0, 6};

    private static final String ROOT = "xw_phone_settings";

    public static int get(Player p, int key) {
        CompoundTag t = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT);
        String k = String.valueOf(key);
        return t.contains(k) ? Math.floorMod(t.getInt(k), choices(key)) : DEFAULTS[key];
    }

    public static int[] all(Player p) { int[] v = new int[COUNT]; for (int i = 0; i < COUNT; i++) v[i] = get(p, i); return v; }

    public static void set(ServerPlayer p, int key, int value) {
        if (key < 0 || key >= COUNT) return;
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag t = pers.getCompound(ROOT);
        t.putInt(String.valueOf(key), Math.floorMod(value, choices(key)));
        pers.put(ROOT, t);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
        sync(p);
    }

    public static void sync(ServerPlayer p) { com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.PhoneSettingsPacket(-1, all(p)), p); }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) sync(p); }

    /** The local player's, on the client (synced). */
    public static final int[] CLIENT = DEFAULTS.clone();

    /** Request alerts are on for this player. */
    public static boolean alerts(Player p) { return get(p, ALERTS) == 0; }
}
