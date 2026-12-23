package com.xenowarriors.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Newer looks for some menus, shown to the user first: each is off until its name is in {@link #PICKED}.
 * (Tests: the env variable XW_NEWLOOK, "all" or a list, turns them on to photograph the "after".)
 */
public final class NewLook {
    private NewLook() {}

    /** The show's font sits level in its line, the way the menus were laid out for (it was 4 px low: labels hung off their buttons). */
    public static final String FONT = "font";
    /** Buttons with a little depth, and the last grey stone ones in the mod's style. */
    public static final String BUTTONS = "buttons";
    /** The Bounty Board: a picture of who's wanted, clean print. */
    public static final String BOUNTY = "bounty";
    /** The weapon and transformation wheels: a dark hub, readable hints. */
    public static final String WHEELS = "wheels";
    /** The main menu: a dark panel behind the list, room under Guide. */
    public static final String MENU = "menu";
    /** Factions: an emblem for the Townsfolk instead of a "T". */
    public static final String TOWN = "town";

    private static final Set<String> PICKED = new HashSet<>(Set.of(FONT, BUTTONS, BOUNTY, WHEELS, MENU, TOWN));   // (all picked by the user, Dec 22 2026)
    private static final Set<String> TEST = new HashSet<>();
    private static final boolean ALL;

    static {
        String e = System.getenv("XW_NEWLOOK");
        ALL = "all".equalsIgnoreCase(e);
        if (e != null) for (String s : e.split(",")) TEST.add(s.trim().toLowerCase(Locale.ROOT));
    }

    public static boolean on(String look) { return ALL || PICKED.contains(look) || TEST.contains(look); }

    /** Centred text without the smudge a shadow leaves round dark print on paper. */
    public static void print(GuiGraphics g, Font font, String s, float x, float y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1F);
        g.drawString(font, s, -font.width(s) / 2, 0, color, false);
        g.pose().popPose();
    }

    /** Centred text on a dark rounded strip (over the hotbar, the sky...). */
    public static void pill(GuiGraphics g, Font font, String s, int cx, int y, int color) {
        int w = font.width(s) / 2 + 7;
        g.fill(cx - w + 1, y - 4, cx + w - 1, y + 12, 0xD8101018);
        g.fill(cx - w, y - 3, cx + w, y + 11, 0xD8101018);
        g.drawCenteredString(font, s, cx, y, color);
    }
}
