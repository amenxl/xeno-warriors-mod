package com.xenowarriors.compat;

import java.lang.reflect.Method;

/**
 * DragonMineZ's level, without its cap (mixin.compat.DragonMineZNoLevelCapMixin): DragonMineZ's own formula - how far
 * your stats' total has come from where you started, over (six times the max value, less where you started), times
 * (the max value - 1), plus 1 - just not stopped at the max value. By reflection; if anything's off, DragonMineZ's own.
 */
public final class DmzNoLevelCap {
    private DmzNoLevelCap() {}

    private static Method maxValue, initial, stats, total;
    private static boolean broken;

    /** The level (0: couldn't work it out - DragonMineZ's own is used). */
    public static int level(Object statsData) {
        if (broken) return 0;
        try {
            if (maxValue == null) {
                Class<?> c = statsData.getClass();
                while (c != null && !c.getName().equals("com.dragonminez.common.stats.StatsData")) c = c.getSuperclass();
                if (c == null) { broken = true; return 0; }
                maxValue = c.getMethod("getConfiguredMaxValue");
                initial = c.getDeclaredMethod("getInitialTotalStats");
                initial.setAccessible(true);
                stats = c.getMethod("getStats");
                total = stats.getReturnType().getMethod("getTotalStats");
            }
            int max = (Integer) maxValue.invoke(statsData);
            if (max <= 1) return 1;
            int init = (Integer) initial.invoke(statsData);
            int tot = Math.max(init, (Integer) total.invoke(stats.invoke(statsData)));
            double span = Math.max(1.0, 6.0 * max - init);
            double lvl = 1 + Math.floor((tot - init) / span * (max - 1));
            return (int) Math.max(1, Math.min(Integer.MAX_VALUE, lvl));
        } catch (Throwable t) {
            broken = true;
            com.xenowarriors.XenoWarriors.LOGGER.warn("DragonMineZ's level cap couldn't be lifted (its API changed?)", t);
            return 0;
        }
    }
}
