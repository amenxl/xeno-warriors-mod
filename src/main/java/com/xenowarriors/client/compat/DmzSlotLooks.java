package com.xenowarriors.client.compat;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.client.you.YouClient;
import com.xenowarriors.compat.DmzPerCharacter;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * With DragonMineZ: each of your own characters has its own Dragon Ball hair, race and colours, but DragonMineZ on your
 * side only knows the one being played - so every face in the warriors list wore that one's hair. While a slot's preview
 * is drawn, your DragonMineZ character is swapped for that slot's (a plain one for a slot with none), and put straight back.
 */
public final class DmzSlotLooks {
    private DmzSlotLooks() {}

    /** A character not made yet (the creator's preview). */
    public static final int NEW = -2;
    private static final Map<Integer, Object> LOOKS = new HashMap<>();
    private static Field character;
    private static Constructor<?> fresh;
    private static Method load;
    private static boolean broken;
    private static Object blank, data, mine;
    /** (Tests) swaps made. */
    public static int swaps;

    private static boolean ready() {
        if (broken || !net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) return false;
        if (character != null) return true;
        try {
            Class<?> c = Class.forName("com.dragonminez.common.stats.character.Character");
            Constructor<?> f = c.getConstructor();
            load = c.getMethod("load", CompoundTag.class);
            Field ch = Class.forName("com.dragonminez.common.stats.StatsData").getDeclaredField("character");
            ch.setAccessible(true);
            fresh = f;
            blank = f.newInstance();
            character = ch;
            return true;
        } catch (Throwable t) {
            broken = true;
            XenoWarriors.LOGGER.warn("XW: your warriors' Dragon Ball looks can't be shown in their list ({})", t.toString());
            return false;
        }
    }

    public static void set(int slot, CompoundTag look) {
        LOOKS.remove(slot);
        if (look == null || look.isEmpty() || !ready()) return;
        try {
            Object c = fresh.newInstance();
            load.invoke(c, look);
            LOOKS.put(slot, c);
        } catch (Throwable t) { XenoWarriors.LOGGER.warn("XW: slot {}'s Dragon Ball look couldn't be read ({})", slot + 1, t.toString()); }
    }

    /** Is that slot's Dragon Ball look known here (the one being played: always)? */
    public static boolean known(int slot) { return slot == YouClient.current && slot >= 0 || LOOKS.containsKey(slot); }

    public static void begin(int slot) {
        end();
        var p = Minecraft.getInstance().player;
        if (p == null || slot >= 0 && slot == YouClient.current || !ready()) return;
        try {
            Object d = DmzPerCharacter.live(p);
            if (d == null) return;
            Object was = character.get(d);
            character.set(d, LOOKS.getOrDefault(slot, blank));
            data = d; mine = was;
            swaps++;
        } catch (Throwable t) { broken = true; XenoWarriors.LOGGER.warn("XW: Dragon Ball look swap failed ({})", t.toString()); }
    }

    public static void end() {
        if (data == null) return;
        try { character.set(data, mine); } catch (Throwable t) { XenoWarriors.LOGGER.error("XW: Dragon Ball look not put back", t); }
        data = null; mine = null;
    }

    public static void clear() { end(); LOOKS.clear(); }
}
