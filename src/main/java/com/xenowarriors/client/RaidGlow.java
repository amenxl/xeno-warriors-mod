package com.xenowarriors.client;

import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/** Raiders in a raid near you (raid.RaidHelp): outlined red through walls while it lasts. */
public final class RaidGlow {
    private RaidGlow() {}

    public static final int RED = 0xFF2A2A;
    /** entity id -> until (ms) */
    private static final Map<Integer, Long> UNTIL = ClientReset.track(new HashMap<>());

    public static void mark(int[] ids) {
        long until = net.minecraft.Util.getMillis() + 3000;
        for (int id : ids) UNTIL.put(id, until);
    }

    public static boolean has(Entity e) {
        if (UNTIL.isEmpty() || e == null) return false;
        Long u = UNTIL.get(e.getId());
        if (u == null) return false;
        if (u < net.minecraft.Util.getMillis() || !e.isAlive()) { UNTIL.remove(e.getId()); return false; }
        return true;
    }
}
