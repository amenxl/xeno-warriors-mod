package com.xenowarriors.client.party;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.RpsPacket;
import com.xenowarriors.network.RpsPickPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * A bot's rock, paper, scissors challenge at a party: your card and theirs, a countdown bar, and three big hands to pick
 * from (click, or press 1 / 2 / 3). After you pick, both hands shake - "Rock... Paper... Scissors..." - then flip over,
 * and the winner's card lights up. A draw goes again. (bot.BotRps decides; this only shows it and sends your pick.)
 * Icons: textures/gui/party/rps_*.png (tools/xw/rps/rps_icons.py).
 */
public class RpsScreen extends Screen {
    private static final String[] HANDS = {"Rock", "Paper", "Scissors"};
    private static final ResourceLocation[] ICON = {tex("rock"), tex("paper"), tex("scissors")};
    private static final ResourceLocation UNKNOWN = tex("unknown");
    private static final int W = 300, H = 214, CARD_W = 80, CARD_H = 96, PICK = 56, PICK_GAP = 18, PICK_S = 10;
    private static final int GOLD = 0xFFFFD24A, WIN = 0xFF7CFF7C, LOSE = 0xFFFF7070, DRAW = 0xFFB8B8C8;
    private final int botId;
    private final String name;
    private int round, botPick = -1, myPick = -1, outcome = -1, closeIn = -1, ticks, sentAt = -1, revealAt = -1, nextRound, pickStart;
    /** The hands shake at least this long before they're shown. */
    private static final int SHAKE = 24;
    private boolean sent;

    private static ResourceLocation tex(String n) { return new ResourceLocation(XenoWarriors.MOD_ID, "textures/gui/party/rps_" + n + ".png"); }

    public RpsScreen(RpsPacket m) {
        super(Component.literal("Rock, paper, scissors"));
        botId = m.botId(); name = m.name(); round = m.round();
    }

    @Override public boolean isPauseScreen() { return false; }

    /** From the server. */
    public static void received(RpsPacket m) {
        Minecraft mc = Minecraft.getInstance();
        if (m.outcome() == 3) { if (mc.screen instanceof RpsScreen) mc.setScreen(null); return; }
        if (m.outcome() < 0) { mc.setScreen(new RpsScreen(m)); return; }
        if (!(mc.screen instanceof RpsScreen s) || s.botId != m.botId()) return;
        s.botPick = m.botPick(); s.myPick = m.myPick(); s.outcome = m.outcome();
        s.revealAt = s.sentAt >= 0 ? Math.max(s.ticks, s.sentAt + SHAKE) : s.ticks;   // (the hands shake a moment first)
        if (m.outcome() == 0 && m.round() > s.round) s.nextRound = m.round();   // (a draw: go again once it's shown)
        else s.closeIn = 70 + (s.revealAt - s.ticks);
    }

    private int x0() { return (width - W) / 2; }
    private int y0() { return (height - H) / 2; }
    private boolean picking() { return !sent && closeIn < 0; }

    /** Where pick button k sits (its left edge). */
    private int pickX(int k) { return width / 2 - (3 * PICK + 2 * PICK_GAP) / 2 + k * (PICK + PICK_GAP); }
    private int pickY() { return y0() + H - PICK - 24; }

    public void pick(int k) {
        if (!picking() || k < 0 || k > 2) return;
        sent = true;
        sentAt = ticks;
        myPick = k;
        outcome = -1;
        ModNetwork.sendToServer(new RpsPickPacket(botId, k));
        if (minecraft != null) minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.2F));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && picking()) for (int k = 0; k < 3; k++)
            if (mx >= pickX(k) && mx < pickX(k) + PICK && my >= pickY() && my < pickY() + PICK) { pick(k); return true; }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_3) { pick(key - GLFW.GLFW_KEY_1); return true; }
        if (key >= GLFW.GLFW_KEY_KP_1 && key <= GLFW.GLFW_KEY_KP_3) { pick(key - GLFW.GLFW_KEY_KP_1); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void tick() {
        ticks++;
        if (nextRound > 0 && ticks >= revealAt) { round = nextRound; nextRound = 0; sent = false; sentAt = -1; pickStart = ticks; }
        if (closeIn > 0 && --closeIn == 0) onClose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        com.xenowarriors.client.menu.Flat.background(this, g);
        float t = ticks + pt;
        int x = x0(), y = y0(), cx = width / 2;
        // the panel: a gold frame, a dark body, a title strip
        g.fill(x - 3, y - 3, x + W + 3, y + H + 3, 0xFF3A2A08);
        g.fill(x - 2, y - 2, x + W + 2, y + H + 2, GOLD);
        g.fillGradient(x, y, x + W, y + H, 0xF2201C30, 0xF20E0C16);
        g.fillGradient(x, y, x + W, y + 28, 0xFF3A2E10, 0xFF241C0A);
        g.fill(x, y + 28, x + W, y + 29, 0xFF6A5420);
        g.drawCenteredString(font, name + " challenges you!", cx, y + 6, 0xFFE070);
        g.drawCenteredString(font, "Rock, paper, scissors" + (round > 1 ? "  -  round " + round : ""), cx, y + 17, 0xB8B0A0);

        // the two cards
        boolean revealed = revealAt >= 0 && t >= revealAt;
        boolean shaking = sent && (outcome < 0 || !revealed);
        boolean shown = revealed && !shaking && (closeIn >= 0 || outcome == 0 && t - revealAt < 30);
        int cardY = y + 38;
        int mine = shaking ? -1 : shown || sent ? myPick : -1;
        int theirs = shown ? botPick : -1;
        int myEdge = !shown ? 0xFF6A6A80 : outcome == 1 ? WIN : outcome == 2 ? LOSE : DRAW;
        int theirEdge = !shown ? 0xFF6A6A80 : outcome == 2 ? WIN : outcome == 1 ? LOSE : DRAW;
        float bob = shaking ? (float) Math.abs(Math.sin(t * 0.45F)) * 8F : 0F;
        float pop = revealAt >= 0 && shown ? Mth.clamp((t - revealAt) / 6F, 0F, 1F) : 1F;
        card(g, x + 22, cardY, "You", mine, myEdge, bob, pop, outcome == 1 && shown, false);
        card(g, x + W - 22 - CARD_W, cardY, name, theirs, theirEdge, bob, pop, outcome == 2 && shown, true);

        // "vs" in the middle; while shaking, the chant
        int vy = cardY + CARD_H / 2;
        g.fill(cx - 13, vy - 10, cx + 13, vy + 10, 0xFF5A4818);
        g.fill(cx - 12, vy - 9, cx + 12, vy + 9, 0xFF2A2010);
        g.drawCenteredString(font, "VS", cx, vy - 4, 0xFFD24A);
        if (shaking) {
            int beat = (int) ((t - sentAt) / 9) % 4;
            g.drawCenteredString(font, new String[]{"Rock...", "Paper...", "Scissors...", "Shoot!"}[beat], cx, vy + 16, 0xFFE070);
        }

        // the line under the cards
        String line;
        int c = 0xFFFFFF;
        if (shaking) line = "";
        else if (outcome == 1 && closeIn >= 0) { line = HANDS[myPick < 0 ? 0 : myPick] + " beats " + HANDS[botPick < 0 ? 0 : botPick] + " - you win! (XP" + (com.xenowarriors.client.compat.DmzMenu.available() ? " and TP" : "") + ")"; c = 0x7CFF7C; }
        else if (outcome == 2 && closeIn >= 0) { line = HANDS[botPick < 0 ? 0 : botPick] + " beats " + HANDS[myPick < 0 ? 0 : myPick] + " - " + name + " wins!"; c = 0xFF8080; }
        else if (outcome == 0 && closeIn >= 0) { line = "Three draws - call it even!"; c = 0xC0C0C0; }
        else if (outcome == 0 && !sent) { line = "A draw! Again - pick your hand"; c = 0xFFE070; }
        else if (sent) { line = ""; }
        else line = "Pick your hand";
        int lineY = cardY + CARD_H + 8;
        if (!line.isEmpty()) g.drawCenteredString(font, line, cx, lineY, c);

        // the countdown bar while you pick
        if (picking()) {
            float left = Mth.clamp(1F - (ticks - pickStart + pt) / (10F * 20F), 0F, 1F);
            int bw = 3 * PICK + 2 * PICK_GAP, bx = cx - bw / 2, by = pickY() - 7;
            g.fill(bx, by, bx + bw, by + 3, 0xFF2A2A3A);
            g.fill(bx, by, bx + Math.round(bw * left), by + 3, left > 0.3F ? GOLD : 0xFFFF6040);
        }

        // the three hands to pick from
        for (int k = 0; k < 3; k++) {
            int px = pickX(k), py = pickY();
            boolean hover = picking() && mx >= px && mx < px + PICK && my >= py && my < py + PICK;
            boolean chosen = sent && myPick == k;
            int edge = chosen ? GOLD : hover ? 0xFFFFF0B0 : picking() ? 0xFF8A7A50 : 0xFF3A3A48;
            int lift = hover ? 2 : 0;
            g.fill(px - 1, py - 1 - lift, px + PICK + 1, py + PICK + 1 - lift, edge);
            g.fillGradient(px, py - lift, px + PICK, py + PICK - lift, hover || chosen ? 0xFF4A3E1C : 0xFF262234, hover || chosen ? 0xFF2A2210 : 0xFF16141E);
            icon(g, ICON[k], px + (PICK - 44) / 2, py + 2 - lift, 44, picking() || chosen ? 1F : 0.35F);
            g.drawCenteredString(font, HANDS[k], px + PICK / 2, py + PICK - 10 - lift, picking() || chosen ? 0xFFFFFF : 0x707080);
            g.drawString(font, String.valueOf(k + 1), px + 3, py + 2 - lift, 0x9090A0);
        }
        if (picking()) g.drawCenteredString(font, "Click a hand or press 1 / 2 / 3", cx, y + H - 13, 0x8A8A9A);
        super.render(g, mx, my, pt);
    }

    /** A card: who it is, their hand (or a "?" back), its edge colour; it bobs while the hands shake and pops when shown. */
    private void card(GuiGraphics g, int x, int y, String who, int hand, int edge, float bob, float pop, boolean won, boolean mirror) {
        int yy = y + Math.round(bob);
        if (won) {                                                              // (a glow round the winner)
            int a = 0x30 + (int) (0x30 * (0.5F + 0.5F * Mth.sin((ticks) * 0.3F)));
            g.fill(x - 5, yy - 5, x + CARD_W + 5, yy + CARD_H + 5, (a << 24) | 0x7CFF7C);
        }
        g.fill(x - 2, yy - 2, x + CARD_W + 2, yy + CARD_H + 2, edge);
        g.fillGradient(x, yy, x + CARD_W, yy + CARD_H, 0xFF2C2840, 0xFF18161F);
        g.fill(x, yy, x + CARD_W, yy + 13, 0x60000000);
        String label = font.width(who) > CARD_W - 6 ? font.plainSubstrByWidth(who, CARD_W - 10) + "." : who;
        g.drawCenteredString(font, label, x + CARD_W / 2, yy + 3, won ? 0x7CFF7C : 0xFFFFFF);
        int size = 60;
        int s = hand < 0 ? size : Math.round(size * (0.6F + 0.4F * pop));
        int ix = x + (CARD_W - s) / 2, iy = yy + 16 + (size - s) / 2;
        if (hand < 0) icon(g, UNKNOWN, ix, iy, s, 1F);
        else {
            g.pose().pushPose();
            if (mirror) { g.pose().translate(ix + s / 2F, 0, 0); g.pose().scale(-1, 1, 1); g.pose().translate(-(ix + s / 2F), 0, 0); }   // (their hand faces yours)
            icon(g, ICON[hand], ix, iy, s, 1F);
            g.pose().popPose();
            g.drawCenteredString(font, HANDS[hand], x + CARD_W / 2, yy + CARD_H - 12, 0xE0E0E0);
        }
    }

    private static void icon(GuiGraphics g, ResourceLocation tex, int x, int y, int size, float alpha) {
        if (alpha < 1F) { com.mojang.blaze3d.systems.RenderSystem.enableBlend(); g.setColor(1F, 1F, 1F, alpha); }
        g.blit(tex, x, y, size, size, 0, 0, 64, 64, 64, 64);
        if (alpha < 1F) g.setColor(1F, 1F, 1F, 1F);
    }
}
