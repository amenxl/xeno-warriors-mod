package com.xenowarriors.util;

import com.xenowarriors.XenoWarriors;

/** The bots' running commentary (stats, power, missions...): in the log in test runs, only at debug level in play - it was 24,000 lines a session. */
public final class Dev {
    private Dev() {}

    public static final boolean TEST = System.getenv("XW_UITEST") != null || System.getenv("XW_SELFTEST") != null || System.getenv("XW_PACKTEST") != null;

    public static void log(String format, Object... args) {
        if (TEST) XenoWarriors.LOGGER.info(format, args); else XenoWarriors.LOGGER.debug(format, args);
    }
}
