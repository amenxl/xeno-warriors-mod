package com.xenowarriors.compat.kk;

import com.xenowarriors.network.TogglesPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Kingdom Keys' Drive Forms on the transform key's hold wheel (the user: "holding N shows drive forms"): every Drive
 * Form you have (Valor, Wisdom, Limit, Master, Final, and Re:Mind's) is on the wheel next to your transformations.
 * Pick one to go into it (its Drive cost, as Kingdom Keys takes it - it ends your transformation: one at a time);
 * pick the one you're in to revert.
 */
public final class KkDrive {
    private KkDrive() {}

    public static final String PREFIX = "kd:";
    /** (Tests) Drive Forms started / reverted from the wheel. */
    public static int started, reverted;

    static Object registry() {
        try {
            return ((java.util.function.Supplier<?>) Class.forName("online.kingdomkeys.kingdomkeys.driveform.ModDriveForms").getField("registry").get(null)).get();
        } catch (Throwable t) { return null; }
    }

    static Object form(String name) {
        Object reg = registry();
        if (reg == null) return null;
        try { return reg.getClass().getMethod("getValue", ResourceLocation.class).invoke(reg, new ResourceLocation(name)); } catch (Throwable t) { return null; }
    }

    /** The Drive Forms they can use: Kingdom Keys' list, only the ones they've unlocked (level 1+), without None and Anti. */
    public static List<String> forms(Player p) {
        List<String> l = new ArrayList<>();
        if (!Kk.loaded()) return l;
        try {
            Object list = Class.forName("online.kingdomkeys.kingdomkeys.util.Utils").getMethod("getVisibleDriveForms", Player.class).invoke(null, p);
            if (list instanceof List<?> forms) for (Object f : forms) {
                Object rn = f.getClass().getMethod("getRegistryName").invoke(f);
                if (rn == null) continue;
                String n = rn.toString();
                if (n.endsWith(":none") || n.endsWith("form_anti") || n.endsWith("synch_blade")) continue;
                if (Kk.i(Kk.call(Kk.cap(p), "getDriveFormLevel", new Class<?>[]{String.class}, n)) < 1) continue;   // (only the ones they've unlocked: shown, and usable)
                l.add(n);
            }
        } catch (Throwable t) { /* (another Kingdom Keys version: no wheel entries) */ }
        return l;
    }

    static int cost(Object form) {
        try { return ((Number) form.getClass().getMethod("getDriveCost").invoke(form)).intValue(); } catch (Throwable t) { return 0; }
    }

    static int color(Object form) {
        try {
            float[] c = (float[]) form.getClass().getMethod("getDriveColor").invoke(form);
            return ((int) (c[0] * 255) & 255) << 16 | ((int) (c[1] * 255) & 255) << 8 | ((int) (c[2] * 255) & 255);
        } catch (Throwable t) { return 0xFFD23C; }
    }

    /** "kingdomkeys:form_valor" -> "Valor Form". */
    public static String title(String name) {
        String path = new ResourceLocation(name).getPath().replace("form_", "");
        StringBuilder b = new StringBuilder();
        for (String w : path.split("_")) if (!w.isEmpty()) b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(' ');
        return b.append("Form").toString();
    }

    /** Their rows on the wheel. */
    public static List<TogglesPacket.Row> rows(ServerPlayer p) {
        List<TogglesPacket.Row> l = new ArrayList<>();
        String in = Kk.drive(p);
        for (String n : forms(p)) {
            Object f = form(n);
            if (f == null) continue;
            boolean active = n.equals(in);
            int c = cost(f);
            String why = active ? "" : Kk.inDrive(p) ? "Revert first" : !p.isCreative() && Kk.dp(p) < c ? "Needs " + c / 100 + " Drive" : "";
            int lv = Kk.i(Kk.call(Kk.cap(p), "getDriveFormLevel", new Class<?>[]{String.class}, n));
            l.add(new TogglesPacket.Row(PREFIX + n, title(n), 0, color(f), why, true, active, Math.max(1, lv), 0F));
        }
        return l;
    }

    /** Picked on the wheel: into it, or out of it. */
    public static void use(ServerPlayer p, String name) {
        Object f = form(name);
        if (f == null || !forms(p).contains(name)) return;
        if (name.equals(Kk.drive(p))) { Kk.endDrive(p); reverted++; return; }
        if (Kk.inDrive(p)) { p.displayClientMessage(Component.literal("Revert from your Drive Form first").withStyle(ChatFormatting.GRAY), true); return; }
        int c = cost(f);
        if (!p.isCreative() && Kk.dp(p) < c) { p.displayClientMessage(Component.literal("Not enough Drive (" + c / 100 + " needed)").withStyle(ChatFormatting.RED), true); return; }
        KkMerge.endTransforms(p);                                                     // (one at a time)
        try { f.getClass().getMethod("initDrive", Player.class).invoke(f, p); }
        catch (Throwable t) { com.xenowarriors.XenoWarriors.LOGGER.warn("Kingdom Keys compat: Drive Form {} failed ({})", name, t.toString()); return; }
        Kk.sync(p);
        started++;
    }
}
