package com.xenowarriors.client.compat.kk;

import com.xenowarriors.compat.kk.KkPaths;
import com.xenowarriors.network.KkPathPacket;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Kingdom Keys' Dive to the Heart choice, once per character: a character new to Kingdom Keys already has the path that
 * suits them; here you keep it, or pick the power to keep (Sword / Shield / Staff) and the one to give up.
 */
public class KkPathScreen extends Screen {
    private final String who;
    private int chosen, given;
    /** (Tests) opened. */
    public static int opened;

    public KkPathScreen(String who, String chosen, String given) {
        super(Component.literal("Dive to the Heart"));
        this.who = who;
        this.chosen = Math.max(0, java.util.Arrays.asList(KkPaths.PATHS).indexOf(chosen));
        this.given = Math.max(0, java.util.Arrays.asList(KkPaths.PATHS).indexOf(given));
        if (this.given == this.chosen) this.given = (this.chosen + 2) % 3;
    }

    /** (Tests) in the UI test runs the picker only shows when a test asks for it - so it doesn't sit over other tests' screens. */
    public static boolean testShow;

    public static void open(String who, String chosen, String given) {
        opened++;
        if (System.getenv("XW_UITEST_FOCUS") != null && !testShow) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof KkPathScreen old) old.answered = true;              // (a newer character's picker replaces it: that one's path stays as set)
        if (mc.screen == null || mc.screen instanceof KkPathScreen) mc.setScreen(new KkPathScreen(who, chosen, given));
        else pending = new KkPathScreen(who, chosen, given);                     // (a menu or cutscene is up: after it)
    }

    /** One waiting for the screen to be free. */
    public static KkPathScreen pending;

    /** Answered (Done, or Escape - which keeps the path already set). */
    private boolean answered;

    @Override
    public void onClose() { answered = true; super.onClose(); }

    /** Another screen (DragonMineZ's race picker, say) pushed it away unanswered: it comes back once that one is closed. */
    @Override
    public void removed() {
        super.removed();
        if (!answered && pending == null) pending = this;
    }

    @Override
    protected void init() {
        int cx = width / 2, y = height / 2 - 40;
        for (int i = 0; i < 3; i++) {
            final int k = i;
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal((chosen == k ? "> " : "") + KkPaths.NAMES[k]), b -> { chosen = k; if (given == k) given = (k + 1) % 3; rebuildWidgets(); })
                    .bounds(cx - 160, y + i * 22, 150, 20).build());
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal((given == k ? "> " : "") + KkPaths.NAMES[k]), b -> { if (chosen != k) given = k; rebuildWidgets(); })
                    .bounds(cx + 10, y + i * 22, 150, 20).build());
        }
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Done"), b -> {
            ModNetwork.sendToServer(new KkPathPacket(who, KkPaths.PATHS[chosen], KkPaths.PATHS[given]));
            onClose();
        }).bounds(cx - 60, y + 74, 120, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int cx = width / 2, y = height / 2 - 40;
        g.drawCenteredString(font, "Dive to the Heart - " + who, cx, y - 34, 0xFFFFFF);
        g.drawCenteredString(font, "Each character walks their own path. Keep the one they were given, or choose.", cx, y - 22, 0xA0B0C0);
        g.drawCenteredString(font, "Keep this power", cx - 85, y - 10, 0x9AE070);
        g.drawCenteredString(font, "Give up this one", cx + 85, y - 10, 0xE08070);
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
