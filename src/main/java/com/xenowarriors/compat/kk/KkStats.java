package com.xenowarriors.compat.kk;

import net.minecraft.server.level.ServerPlayer;

/**
 * Kingdom Keys' stats added into Xeno Warriors' (the user: "add into XW stats"):
 * <ul>
 *   <li><b>Strength</b> adds to your Attack level - for every weapon but a Keyblade (Kingdom Keys already puts its
 *   Strength into a Keyblade's hit; Attack still multiplies that, as with any weapon).</li>
 *   <li><b>Magic</b> adds to your Karma Damage level (Karma skills, blasts, elements).</li>
 *   <li><b>Defense</b> and <b>HP</b>: Kingdom Keys applies them to you itself (it lowers the damage you take, and its
 *   max HP is your health's base), so they're shown, not added a second time.</li>
 *   <li><b>Level</b>: each Kingdom Keys level counts as {@link #LEVEL_WEIGHT} Character Levels in your Karma Level.</li>
 * </ul>
 */
public final class KkStats {
    private KkStats() {}

    /** One Kingdom Keys level is worth this many Character Levels in the Karma Level (KH Lv 100 = +500). */
    public static final int LEVEL_WEIGHT = 5;

    public static int strength(ServerPlayer p) {
        if (!Kk.loaded() || Kk.isKeyblade(p.getMainHandItem())) return 0;
        return Math.max(0, Kk.strength(p, true));
    }

    public static int magic(ServerPlayer p) { return Kk.loaded() ? Math.max(0, Kk.magic(p, true)) : 0; }

    /** Their Kingdom Keys level (0: none / not installed). */
    public static int level(ServerPlayer p) { return Kk.loaded() && Kk.cap(p) != null ? Math.max(0, Kk.level(p)) : 0; }

    /** The Character Levels their Kingdom Keys level adds to the Karma Level's curve. */
    public static int karmaLevels(ServerPlayer p) { int l = level(p); return l <= 1 ? 0 : (l - 1) * LEVEL_WEIGHT; }
}
