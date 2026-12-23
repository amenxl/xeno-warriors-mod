package com.xenowarriors.client.party;

import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.PvpArmPacket;
import com.xenowarriors.network.PvpChoicePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Party games with other players (game.PvpGames): the pick-a-game menu, and arm wrestling another player. */
public final class PvpScreens {
    private PvpScreens() {}

    /** Right-clicked a player at a party: what to ask them. */
    /** (From PvpMenuPacket) opens the menu - kept here so the packet never names a client class (a dedicated server couldn't load it). */
    public static void openMenu(int target, String name) { net.minecraft.client.Minecraft.getInstance().setScreen(new Menu(target, name)); }

    public static class Menu extends Screen {
        final int target; final String name;
        public Menu(int target, String name) { super(Component.literal("Party game")); this.target = target; this.name = name; }
        @Override public boolean isPauseScreen() { return false; }
        @Override protected void init() {
            int cx = width / 2, y = height / 2 - 30;
            String[] k = {"Arm wrestle", "Rap battle", "Dance-off"};
            for (int i = 0; i < 3; i++) {
                int kind = i + 1;
                addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal(k[i]), b -> { ModNetwork.sendToServer(new PvpChoicePacket(target, kind)); onClose(); }).bounds(cx - 60, y + i * 24, 120, 20).build());
            }
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Never mind"), b -> onClose()).bounds(cx - 40, y + 76, 80, 16).build());
        }
        @Override public void render(GuiGraphics g, int mx, int my, float pt) {
            g.fill(width / 2 - 90, height / 2 - 56, width / 2 + 90, height / 2 + 66, 0xE0141420);
            g.drawCenteredString(font, "Ask " + name + " to...", width / 2, height / 2 - 46, 0xFFE070);
            super.render(g, mx, my, pt);
        }
    }

    public static void arm(PvpArmPacket m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof Arm a && a.id == m.id()) { a.update(m); return; }
        if (m.outcome() >= 0 && !(mc.screen instanceof Arm)) return;             // (over, and the screen's gone already)
        Arm a = new Arm(m); mc.setScreen(a);
    }

    /** Arm wrestling another player: mash left click; the bar is the server's (both of you push it). */
    public static class Arm extends Screen {
        final int id; final String opp;
        float bar = 0.5F, shown = 0.5F; int outcome = -1, countdown, clicks, closeIn = -1;
        Arm(PvpArmPacket m) { super(Component.literal("Arm wrestling")); id = m.id(); opp = m.opponent(); update(m); }
        void update(PvpArmPacket m) {
            bar = m.bar(); countdown = m.countdown();
            if (outcome < 0 && m.outcome() >= 0) { outcome = m.outcome(); closeIn = 50; }
        }
        @Override public boolean isPauseScreen() { return false; }
        @Override public boolean shouldCloseOnEsc() { return false; }
        @Override public boolean keyPressed(int k, int s, int m) { return true; }
        @Override public boolean mouseClicked(double x, double y, int b) {
            if (b == 0 && countdown <= 0 && outcome < 0) { clicks++; ModNetwork.sendToServer(new PvpChoicePacket(id, 0)); }
            return true;
        }
        @Override public void tick() { if (closeIn > 0 && --closeIn == 0) onClose(); }
        @Override public void render(GuiGraphics g, int mx, int my, float pt) {
            shown = Mth.lerp(0.35F, shown, bar);
            int W = 260, H = 150, x = (width - W) / 2, y = (height - H) / 2;
            g.fill(x - 2, y - 2, x + W + 2, y + H + 2, 0xFFFFB040);
            g.fill(x, y, x + W, y + H, 0xF0141420);
            g.drawCenteredString(font, "ARM WRESTLING vs " + opp.toUpperCase(), width / 2, y + 8, 0xFFE070);
            String sub = countdown > 0 ? (countdown > 26 ? "Ready..." : countdown > 13 ? "Set..." : "GO!") : outcome < 0 ? "MASH LEFT CLICK!" : outcome == 1 ? "YOU WIN!" : opp + " wins!";
            g.drawCenteredString(font, sub, width / 2, y + 22, outcome == 1 ? 0x60FF60 : outcome == 0 ? 0xFF7070 : 0xFFFFFF);
            int cx = width / 2, cy = y + 90;
            g.fill(cx - 60, cy + 8, cx + 60, cy + 14, 0xFF6A4A2A);
            var ps = g.pose(); ps.pushPose(); ps.translate(cx, cy + 8, 0);
            ps.mulPose(com.mojang.math.Axis.ZP.rotation((shown - 0.5F) * 2.4F));
            g.fill(-5, -46, 1, 0, 0xFFE0B090); g.fill(-1, -46, 5, 0, 0xFFC89070); g.fill(-7, -52, 7, -42, 0xFFD8A880);
            ps.popPose();
            int bx = x + 20, bw = W - 40, by = y + H - 30;
            g.fill(bx, by, bx + bw, by + 10, 0xFF20262E);
            int split = bx + Math.round(bw * shown);
            g.fill(bx, by, split, by + 10, 0xFF40C060); g.fill(split, by, bx + bw, by + 10, 0xFFC04040);
            g.drawCenteredString(font, "You   |   " + opp, width / 2, by + 14, 0xA0A8B0);
        }
        /** (Tests) */
        public int clicksForTest() { return clicks; }
    }
}
