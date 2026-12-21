package com.xenowarriors.karma;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Karma Level: how strong someone is, as one number (the show's "power level"). The Government's Karma Scanner,
 * Yuri and Ultima can measure anyone's.
 * The curve (the user's call): 1,000,000 x (level / 1,000)^2 - Character Level 1,000 with no DragonMineZ points is
 * 1,000,000 (Lv 100: 10,000; Lv 500: 250,000), and a player's DragonMineZ power multiplies it. Bots go by their level;
 * enemies by their level and how tough their kind is (a Wither reads higher than a Zombie of the same level).
 */
public final class KarmaLevel {
    private KarmaLevel() {}

    /** (Tests) every player's Karma Level, when 0 or more. */
    public static long testLevel = -1;

    /** The Karma Level of someone at this level (with nothing else on top). */
    public static double curve(double level) {
        double l = Math.max(1, level) / 1000.0;
        return 1_000_000.0 * l * l;
    }

    public static long of(LivingEntity e) {
        if (testLevel >= 0 && e instanceof ServerPlayer) return testLevel;
        if (com.xenowarriors.you.YouDevil.masked(e)) return 1;                  // (a Devil's Karma Mask: nothing to read)
        double v;
        if (e instanceof ServerPlayer p && !(p instanceof net.minecraftforge.common.util.FakePlayer)) {
            v = curve(com.xenowarriors.stats.Stats.characterLevel(p) + com.xenowarriors.compat.kk.KkStats.karmaLevels(p));   // (Kingdom Keys' level counts too)
            if (ModCapabilities.getType(p) == CharacterType.NONE) v *= 0.5;
            v *= dmz(p);
        } else if (e instanceof com.xenowarriors.bot.PartyBotEntity b) {
            v = curve(b.botLevel());
        } else if (com.xenowarriors.scaling.EnemyScaling.dmz(e)) {             // (DragonMineZ's own bring their power, no level: read from it)
            v = curve(Math.min(30000, 10 * toughness(e.getMaxHealth(), attack(e, false))));
        } else {
            v = curve(com.xenowarriors.scaling.EnemyScaling.level(e)) * Math.max(0.25, Math.min(25, toughness(baseHealth(e), attack(e, true))));
        }
        return Math.max(1, Math.round(v));
    }

    /** DragonMineZ's share: its stats multiply the Karma Level (1 without it). */
    public static double dmz(ServerPlayer p) {
        return Math.max(com.xenowarriors.compat.DmzScaling.multiplier(p, true), com.xenowarriors.compat.DmzScaling.multiplier(p, false));
    }

    /** (The stats menu) how much of a player's Karma Level comes from Kingdom Keys' level and from DragonMineZ: {kk, dmz}. */
    public static long[] shares(ServerPlayer p) {
        long all = of(p);
        double half = ModCapabilities.getType(p) == CharacterType.NONE ? 0.5 : 1;
        double noKk = curve(com.xenowarriors.stats.Stats.characterLevel(p)) * half * dmz(p);
        double noDmz = curve(com.xenowarriors.stats.Stats.characterLevel(p) + com.xenowarriors.compat.kk.KkStats.karmaLevels(p)) * half;
        return new long[]{Math.max(0, all - Math.max(1, Math.round(noKk))), Math.max(0, all - Math.max(1, Math.round(noDmz)))};
    }

    /** How tough a kind is next to a Zombie (20 health, 3 attack): 1 for a Zombie. */
    static double toughness(double hp, double atk) { return Math.sqrt(Math.max(1, hp) / 20.0 * Math.max(0.5, atk) / 3.0); }

    private static double baseHealth(LivingEntity e) {
        var a = e.getAttribute(Attributes.MAX_HEALTH);
        return a == null ? e.getMaxHealth() : a.getBaseValue();
    }

    private static double attack(LivingEntity e, boolean base) {
        var a = e.getAttribute(Attributes.ATTACK_DAMAGE);
        return a == null ? 1 : base ? a.getBaseValue() : a.getValue();
    }

    /**
     * A Karma Level requirement written for the old curve (story and bonus missions' numbers), on the new one: the
     * Character Level the old number meant for a player (no DragonMineZ), read on the new curve - so a mission opens at
     * about the same level as before. Past what Lv 1,000 read before, the rest was DragonMineZ power: kept as a multiple.
     */
    public static long requirement(long old) {
        if (old <= 0) return 0;
        double top = oldPlayer(1000), v;
        if (old >= top) v = curve(1000) * old / top;
        else if (old <= oldPlayer(1)) v = curve(1) * old / oldPlayer(1);
        else {
            double lo = 1, hi = 1000;
            for (int i = 0; i < 60; i++) { double mid = (lo + hi) / 2; if (oldPlayer(mid) < old) lo = mid; else hi = mid; }
            v = curve(lo);
        }
        return round3(Math.max(1, v));
    }

    /** What the old curve read for a player at a level: 20 health + a heart per 4 levels, about 5 attack, 100 max Karma. */
    private static double oldPlayer(double level) { return 40 * (20 + level / 2) * (1 + 5 / 4.0) * 2 * (1 + level / 20); }

    /** Rounded to 3 figures (12,345 -> 12,300). */
    static long round3(double v) {
        if (v < 1000) return Math.round(v);
        double mag = Math.pow(10, Math.floor(Math.log10(v)) - 2);
        return Math.round(Math.round(v / mag) * mag);
    }

    public static String fmt(long v) { return String.format(java.util.Locale.ROOT, "%,d", v); }
}
