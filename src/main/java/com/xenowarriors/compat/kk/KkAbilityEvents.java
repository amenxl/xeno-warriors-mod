package com.xenowarriors.compat.kk;

import java.lang.reflect.Method;

/** Kingdom Keys' ability events with no ability in them (see mixin.compat.ReMindNoAbilityMixin). */
public final class KkAbilityEvents {
    private KkAbilityEvents() {}

    private static Method getAbility;
    /** (Tests) empty events kept from Re:Mind. */
    public static int skipped;

    public static boolean none(Object event) {
        if (event == null) return false;
        try {
            if (getAbility == null) {
                Method m = event.getClass().getMethod("getAbility");
                m.setAccessible(true);
                getAbility = m;
            }
            Method m = getAbility.getDeclaringClass().isInstance(event) ? getAbility : event.getClass().getMethod("getAbility");
            if (m.invoke(event) != null) return false;
            skipped++;
            return true;
        } catch (Throwable t) { return false; }
    }
}
