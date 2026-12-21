package com.xenowarriors.compat.kk;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Kingdom Keys' AP is Xeno Warriors' APL (the user: "the AP in the Kingdom Hearts mod is changed into the Xeno Warriors
 * APL, and all those things cost APL points instead"): equipping a Kingdom Keys ability (in its Abilities menu) spends
 * {@link #SCALE} APL for each AP it costs, from the same APL your Xeno Warriors abilities use. Its AP bar always shows
 * what your free APL buys. The AP its accessories give is APL too (+{@link #SCALE} each).
 */
public final class KkAp {
    private KkAp() {}

    /** APL per Kingdom Keys AP (its abilities cost 1-6 AP; Xeno Warriors' ranks 3-15 APL). */
    public static final int SCALE = 2;

    /** The AP of the Kingdom Keys abilities they have on. */
    public static int consumed(Player p) {
        if (!Kk.loaded()) return 0;
        Object c = Kk.cap(p);
        if (c == null) return 0;
        try {
            Class<?> cap = Class.forName("online.kingdomkeys.kingdomkeys.capability.IPlayerCapabilities");
            Object v = Class.forName("online.kingdomkeys.kingdomkeys.util.Utils").getMethod("getConsumedAP", cap).invoke(null, c);
            return v instanceof Number n ? Math.max(0, n.intValue()) : 0;
        } catch (Throwable t) { return 0; }
    }

    /** The AP their accessories (and boosts) add. */
    public static int bonus(Player p) {
        if (!Kk.loaded() || Kk.cap(p) == null) return 0;
        int all = Kk.i(Kk.call(Kk.cap(p), "getMaxAP", new Class<?>[]{boolean.class}, true)), base = Kk.i(Kk.call(Kk.cap(p), "getMaxAP", new Class<?>[]{boolean.class}, false));
        return Math.max(0, all - base);
    }

    /** APL the Kingdom Keys abilities take. */
    public static int spentApl(Player p) { return consumed(p) * SCALE; }

    /** APL its accessories give. */
    public static int earnedApl(Player p) { return bonus(p) * SCALE; }

    /** Keeps Kingdom Keys' AP bar on their free APL (KkMerge, once a second). Returns true if it changed. */
    public static boolean update(ServerPlayer p) {
        int consumed = consumed(p), bonus = bonus(p);
        int free = com.xenowarriors.apl.Apl.available(p) / SCALE;
        int base = Math.max(0, consumed + free - bonus);
        int now = Kk.i(Kk.call(Kk.cap(p), "getMaxAP", new Class<?>[]{boolean.class}, false));
        if (now == base) return false;
        Kk.call(Kk.cap(p), "setMaxAP", new Class<?>[]{int.class}, base);
        return true;
    }
}
