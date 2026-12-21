package com.xenowarriors.compat.kk;

import net.minecraft.server.level.ServerPlayer;

/**
 * Kingdom Keys' stats added into Xeno Warriors' (the user: "add into XW stats"):
 * <ul>
 *   <li><b>Strength</b> adds to your Attack level - for every weapon but a Keyblade (Kingdom Keys already puts its
 *   Strength into a Keyblade's hit; Attack still multiplies that, as with any weapon).</li>
 *   <li><b>Magic</b> adds to your Karma Damage level (Karma skills, blasts, elements), and Karma Damage grows Kingdom
 *   Keys' spells and Shotlocks (they level it too): one stat, the same for both kinds of attack.</li>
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

    /**
     * A hit from one of Kingdom Keys' spells or Shotlocks (its projectile, or its magic damage): a Karma attack, the
     * same as Xeno Warriors' - Karma Damage grows it, and it levels Karma Damage (the user: "the Kingdom Hearts magic
     * stat and the Karma Damage stat function the same").
     */
    public static boolean spell(net.minecraft.world.damagesource.DamageSource src) {
        if (!Kk.loaded() || src == null) return false;
        var d = src.getDirectEntity();
        if (d != null && d != src.getEntity()) {
            var id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(d.getType());
            if (id != null && (id.getNamespace().equals(Kk.MOD) || id.getNamespace().equals(Kk.REMIND))) return true;
        }
        var key = src.typeHolder().unwrapKey().orElse(null);
        return key != null && (key.location().getNamespace().equals(Kk.MOD) || key.location().getNamespace().equals(Kk.REMIND))
                && !(src.getEntity() instanceof ServerPlayer p && Kk.isKeyblade(p.getMainHandItem()) && d == p);
    }

    public static int magic(ServerPlayer p) { return Kk.loaded() ? Math.max(0, Kk.magic(p, true)) : 0; }

    /** Their Kingdom Keys level (0: none / not installed). */
    public static int level(ServerPlayer p) { return Kk.loaded() && Kk.cap(p) != null ? Math.max(0, Kk.level(p)) : 0; }

    /** The Character Levels their Kingdom Keys level adds to the Karma Level's curve. */
    public static int karmaLevels(ServerPlayer p) { int l = level(p); return l <= 1 ? 0 : (l - 1) * LEVEL_WEIGHT; }
}
