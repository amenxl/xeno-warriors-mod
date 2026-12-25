package com.xenowarriors.client;

import com.xenowarriors.character.CharacterType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Client-side copy of which character every visible player is using. */
public final class ClientCharacterData {
    private static final Map<UUID, CharacterType> CHARACTERS = new ConcurrentHashMap<>();
    private static CharacterType preview = null;
    private static final Map<UUID, Integer> OUTFITS = new ConcurrentHashMap<>();
    private static final Map<UUID, com.xenowarriors.you.YouSlot> YOU = new ConcurrentHashMap<>();

    public static void setYou(UUID playerId, com.xenowarriors.you.YouSlot slot) {
        if (slot == null) YOU.remove(playerId); else YOU.put(playerId, slot);
    }

    /** The You character this player is playing, or null. */
    public static com.xenowarriors.you.YouSlot you(Player player) {
        if (preview != null && player == Minecraft.getInstance().player)              // (a preview: the character in the picture, never the one being played)
            return preview != CharacterType.YOU ? null : previewSlot != null ? previewSlot : YOU.get(player.getUUID());
        return get(player) == CharacterType.YOU ? YOU.get(player.getUUID()) : null;
    }

    /** Wings: a winged show character, or a winged You race (not a demon in human form). */
    public static boolean winged(Player player) {
        CharacterType t = get(player);
        if (t != CharacterType.YOU) return t.skylander();
        var s = you(player);
        return s != null && s.wingsNow();
    }

    /** What to call this player's character on screen. */
    public static String name(Player player) {
        var s = you(player);
        return s != null ? s.name : get(player).getDisplayName().getString();
    }

    /** The character's colour (a You character's own: the one picked for it, or its element's). */
    public static int color(Player player) {
        var s = you(player);
        return s != null ? 0xFF000000 | s.color() : get(player).getColor();
    }

    /** A character's colour on screens: for the You character, yours (the colour picked for it). */
    public static int screenColor(CharacterType t) { return screenColor(t, null); }

    /** The same for someone in particular (a party member: their You character's colour if they're in view). */
    public static int screenColor(CharacterType t, UUID who) {
        if (t != CharacterType.YOU) return t.getColor();
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.level == null ? null : who == null ? mc.player : mc.level.getPlayerByUUID(who);
        return p != null ? color(p) : t.getColor();
    }
    public static final int RECARNET_1 = 0, ORIGINS_1 = 1, ORIGINS_2 = 2, SEASON_3 = 3, SEASON_3_TIED = 4;

    public static void setOutfit(UUID playerId, int outfit) {
        if (outfit <= 0) OUTFITS.remove(playerId);
        else OUTFITS.put(playerId, outfit);
    }

    /** Which outfit this player's character is wearing (0 = Recarnet 1, the normal one). */
    public static int outfit(Player player) {
        CharacterType t = get(player);
        if (t == CharacterType.NONE) return 0;
        if (t.formOutfit() > 0 && com.xenowarriors.client.NcClient.form(player.getId())) return t.formOutfit();   // (Ava / Persephone in Demon Form)
        int o = OUTFITS.getOrDefault(player.getUUID(), 0);
        o = o < t.outfitKeys().length ? o : 0;
        // Ava and Persephone never learned to change back: their Sky Rebellion look is always their demon one
        if (o == 0 && (t == CharacterType.AVA || t == CharacterType.PERSEPHONE) && t.formOutfit() > 0) return t.formOutfit();
        return o;
    }

    /** Mikiko's outfit number (constants above), 0 for anyone else. */
    public static int mikikoOutfit(Player player) {
        return get(player) == CharacterType.MIKIKO ? outfit(player) : 0;
    }

    /** Rhalix's outfit: 0 normal, 1 Origins 1, 2 Origins 2, 3 Recarnet Season 3; 0 for anyone else. */
    public static int rhalixOutfit(Player player) {
        return get(player) == CharacterType.RHALIX ? outfit(player) : 0;
    }

    public static final int RHALIX_ORIGINS_1 = 1, RHALIX_ORIGINS_2 = 2, RHALIX_SEASON_3 = 3;

    /** Texture/model suffix of this player's outfit ("" = normal look). */
    public static String outfitKey(Player player) {
        return get(player).outfitKeys()[outfit(player)];
    }

    private ClientCharacterData() {}

    public static void set(UUID playerId, CharacterType type) {
        if (type == CharacterType.NONE) CHARACTERS.remove(playerId);
        else CHARACTERS.put(playerId, type);
    }

    public static CharacterType get(Player player) {
        if (preview != null && player == Minecraft.getInstance().player) return preview;
        if (com.xenowarriors.client.compat.ReplayCompat.isReplayCamera(player)) return CharacterType.NONE;
        return CHARACTERS.getOrDefault(player.getUUID(), CharacterType.NONE);
    }

    public static CharacterType getLocal() {
        Player player = Minecraft.getInstance().player;
        return player == null ? CharacterType.NONE : CHARACTERS.getOrDefault(player.getUUID(), CharacterType.NONE);
    }

    /** Used by the selection screen to draw the local player as each character. */
    public static void beginPreview(CharacterType type) { preview = type; PreviewPose.strip(); }   // (none of the player's armor / held items)
    public static void endPreview() { preview = null; previewSlot = null; com.xenowarriors.client.compat.DmzSlotLooks.end(); PreviewPose.restore(); }
    private static com.xenowarriors.you.YouSlot previewSlot;
    private static int previewIndex;
    /** Draws the local player as one of their own characters: this slot's skin, features, face and Dragon Ball look. */
    public static void beginSlotPreview(com.xenowarriors.you.YouSlot slot, int index) {
        beginPreview(CharacterType.YOU);
        previewSlot = slot; previewIndex = index;
        com.xenowarriors.client.compat.DmzSlotLooks.begin(index);
    }
    /** A slot drawn right now that wears its DragonMineZ look (and that look is known). */
    public static boolean previewDmzLook() { return preview != null && previewSlot != null && previewSlot.dmzLook && com.xenowarriors.client.compat.DmzSlotLooks.known(previewIndex); }
    public static boolean isPreviewing() { return preview != null; }
    /** The character being previewed (null: none). */
    public static CharacterType previewType() { return preview; }
    /** The character this player really is (not a preview). */
    public static CharacterType realType(Player p) { return CHARACTERS.getOrDefault(p.getUUID(), CharacterType.NONE); }

    /** Set while a small head-and-shoulders card is drawn: a plain standing pose, no idles (Mikiko sitting down hid his face). */
    public static boolean standStill;

    public static void clear() {
        CHARACTERS.clear();
        OUTFITS.clear();
        YOU.clear();
        com.xenowarriors.client.compat.DmzSlotLooks.clear();
        preview = null; previewSlot = null;
        PreviewPose.restore();
    }
}
