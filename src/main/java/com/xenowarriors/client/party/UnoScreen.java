package com.xenowarriors.client.party;

import com.xenowarriors.game.Uno;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.UnoActionPacket;
import com.xenowarriors.network.UnoStatePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

/**
 * Uno at a party (game/Uno): the others round the top with how many cards they hold, the draw pile and the top card in
 * the middle (ringed in the colour to match), your hand along the bottom - the cards that can go lifted when it's your
 * turn. Click one to play it (a Wild asks for its colour), click the pile to draw (and again to keep a card you drew).
 * Esc puts the table aside - /xenouno (or the link in chat) brings it back.
 */
public class UnoScreen extends Screen {
    public static final int[] RGB = {0xFFE53935, 0xFFFDD835, 0xFF43A047, 0xFF1E88E5, 0xFF262626};
    /** The table as last seen (null: not at one). */
    public static UnoStatePacket state;
    /** (Tests) tables shown, and the last one's state. */
    public static int seen;

    private int picking = -1;                         // (a Wild clicked: waiting for its colour)
    private int closeIn = -1;

    public UnoScreen() { super(Component.literal("Uno")); seen++; }

    @Override public boolean isPauseScreen() { return false; }

    public static void received(UnoStatePacket m) {
        Minecraft mc = Minecraft.getInstance();
        UnoStatePacket was = state;
        state = m;
        if (mc.screen instanceof UnoScreen u) { u.update(was); return; }
        if (m.open()) { mc.setScreen(new UnoScreen()); return; }
        if (mc.player == null) return;
        if (m.over()) {
            mc.player.displayClientMessage(Component.literal("Uno: " + m.log()).withStyle(ChatFormatting.GOLD), false);
            state = null;
            return;
        }
        boolean mine = m.turn() == m.me(), wasMine = was != null && was.id() == m.id() && was.turn() == was.me();
        if (mine && !wasMine)
            mc.player.displayClientMessage(Component.literal("Uno: your turn! ").withStyle(ChatFormatting.GOLD).append(Component.literal("[Back to the table]")
                    .withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/xenouno")))), false);
    }

    private void update(UnoStatePacket was) {
        picking = -1;
        if (state.over() && closeIn < 0) closeIn = 20 * 6;
        if (minecraft != null && minecraft.player != null && state.turn() == state.me() && (was == null || was.turn() != was.me()) && !state.over())
            minecraft.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.get(), 0.6F, 1.4F);
    }

    @Override
    public void tick() {
        if (closeIn > 0 && --closeIn == 0) { state = null; onClose(); }
    }

    @Override
    public void onClose() {
        if (state != null && !state.over() && minecraft != null && minecraft.player != null)
            minecraft.player.displayClientMessage(Component.literal("Uno: the table's set aside - ").withStyle(ChatFormatting.GRAY).append(Component.literal("[Back to the table]")
                    .withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/xenouno")))), false);
        if (state != null && state.over()) state = null;
        super.onClose();
    }

    // ---------------------------------------------------------------- layout

    static final int CW = 30, CH = 44;

    private boolean myTurn() { return state != null && !state.over() && state.turn() == state.me(); }

    private boolean canPlay(int card) {
        if (!myTurn()) return false;
        if (state.drawn() >= 0 && card != state.drawn()) return false;
        return Uno.playable(card, state.top(), state.color());
    }

    private int handStep(int n) { return n <= 1 ? CW : Math.min(CW + 4, Math.max(10, (width - 60 - CW) / (n - 1))); }
    private int handX(int i, int n) { int step = handStep(n), w = (n - 1) * step + CW; return (width - w) / 2 + i * step; }
    private int handY(int card) { return height - CH - 18 - (canPlay(card) ? 8 : 0); }
    private int pileX() { return width / 2 - CW - 12; }
    private int topX() { return width / 2 + 12; }
    private int midY() { return height / 2 - CH / 2 - 6; }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (state == null || button != 0) return super.mouseClicked(mx, my, button);
        if (state.over()) { onClose(); return true; }
        if (picking >= 0) {                                                       // the four colours for a Wild
            for (int c = 0; c < 4; c++) {
                int x = width / 2 - 70 + c * 36, y = height / 2 + 40;
                if (mx >= x && mx < x + 32 && my >= y && my < y + 20) { send(0, picking, c); picking = -1; return true; }
            }
            picking = -1;
            return true;
        }
        // leave
        if (mx >= 6 && mx < 56 && my >= 6 && my < 20) { send(2, -1, -1); state = null; super.onClose(); return true; }
        if (!myTurn()) return true;
        // the draw pile (or keeping the card you drew)
        if (mx >= pileX() && mx < pileX() + CW && my >= midY() && my < midY() + CH) { send(1, -1, -1); return true; }
        int[] hand = state.hand();
        for (int i = hand.length - 1; i >= 0; i--) {                              // (the top-most card first: they overlap)
            int x = handX(i, hand.length), y = handY(hand[i]);
            int w = i == hand.length - 1 ? CW : Math.min(CW, handStep(hand.length));
            if (mx >= x && mx < x + w && my >= y && my < y + CH) {
                if (!canPlay(hand[i])) return true;
                if (Uno.color(hand[i]) == Uno.WILD) picking = i; else send(0, i, -1);
                return true;
            }
        }
        return true;
    }

    private void send(int what, int idx, int pick) { if (state != null) ModNetwork.sendToServer(new UnoActionPacket(state.id(), what, idx, pick)); }

    /** (Tests) play the first card that goes (a Wild in its first colour), or draw. */
    public boolean autoForTest() {
        if (!myTurn()) return false;
        int[] hand = state.hand();
        for (int i = 0; i < hand.length; i++) if (canPlay(hand[i])) { send(0, i, 0); return true; }
        send(1, -1, -1);
        return true;
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(0, 0, width, height, 0xD0103018);                                  // (the green of a card table - the HUD behind kept well down)
        if (state == null) { super.render(g, mx, my, pt); return; }
        var f = font;
        g.drawCenteredString(f, Component.literal("UNO").withStyle(ChatFormatting.BOLD), width / 2, 6, 0xFFFFE060);
        g.fill(6, 6, 56, 20, 0xAA401010);
        g.drawCenteredString(f, "Leave", 31, 9, 0xFFFFB0B0);
        // the others, round the top
        int n = state.names().length, others = n - 1, slot = 0;
        int boxW = Math.min(110, (width - 20) / Math.max(1, others));
        for (int k = 1; k < n; k++) {
            int i = Math.floorMod(state.me() + k, n);
            int x = (width - others * boxW) / 2 + slot * boxW + 4, y = 26;
            boolean turn = state.turn() == i && !state.over();
            g.fill(x, y, x + boxW - 8, y + 34, turn ? 0xCC5A4A10 : 0xAA101010);
            if (turn) g.renderOutline(x, y, boxW - 8, 34, 0xFFFFE060);
            String nm = state.names()[i];
            g.drawString(f, f.plainSubstrByWidth(nm, boxW - 14), x + 3, y + 3, state.winner() == i ? 0xFFFFE060 : 0xFFFFFFFF);
            int c = state.counts()[i];
            int fit = Math.max(1, Math.min(10, (boxW - 8 - 3 - 10 - 6 - f.width("x" + c)) / 6 + 1));   // (as many backs as fit the box - six at the table makes them narrow)
            String cnt = c == 1 && fit > 1 ? "x1 UNO!" : "x" + c;
            for (int b = 0; b < Math.min(c, fit); b++) back(g, x + 3 + b * 6, y + 14, 10, 14);
            g.drawString(f, cnt, x + 3 + (Math.min(c, fit) - 1) * 6 + 10 + 4, y + 18, c == 1 ? 0xFFFF5050 : 0xFFDDDDDD);
            slot++;
        }
        // the middle: the pile and the top card, ringed in the colour to play
        back(g, pileX(), midY(), CW, CH);
        boolean pileHot = myTurn() && mx >= pileX() && mx < pileX() + CW && my >= midY() && my < midY() + CH;
        if (myTurn()) g.renderOutline(pileX() - 1, midY() - 1, CW + 2, CH + 2, pileHot ? 0xFFFFFFFF : 0xAAFFFFFF);
        g.drawCenteredString(f, state.drawn() >= 0 ? "Keep" : "Draw", pileX() + CW / 2, midY() + CH + 3, 0xFFDDDDDD);
        if (!state.over()) g.drawCenteredString(f, state.deck() + " left", pileX() + CW / 2, midY() - 12, 0xFF999999);
        int ring = RGB[Math.max(0, Math.min(3, state.color()))];
        g.fill(topX() - 4, midY() - 4, topX() + CW + 4, midY() + CH + 4, ring);
        if (state.top() >= 0) card(g, topX(), midY(), state.top(), false);
        g.drawString(f, Uno.COLOR_NAMES[Math.max(0, Math.min(3, state.color()))] + (state.dir() > 0 ? "  >>" : "  <<"), topX() + CW + 10, midY() + CH / 2 - 4, ring);
        // what just happened, and whose turn
        String whose = state.over() ? (state.winner() >= 0 ? state.names()[state.winner()] + " wins!" : "Game over")
                : myTurn() ? (state.drawn() >= 0 ? "Your turn - play the card you drew, or keep it" : "Your turn - play a card or draw") : state.names()[state.turn()] + "'s turn...";
        g.drawCenteredString(f, whose, width / 2, midY() + CH + 16, myTurn() || state.over() ? 0xFFFFE060 : 0xFFCCCCCC);
        for (int i = 0; i < 2; i++) {                                              // (the log, wrapped)
            var lines = f.split(Component.literal(state.log()), width - 40);
            if (i < lines.size()) g.drawCenteredString(f, lines.get(i), width / 2, midY() + CH + 28 + i * 10, 0xFFFFFFFF);
        }
        // your hand
        int[] hand = state.hand();
        int hover = -1;
        for (int i = hand.length - 1; i >= 0; i--) {
            int x = handX(i, hand.length), y = handY(hand[i]);
            int w = i == hand.length - 1 ? CW : Math.min(CW, handStep(hand.length));
            if (mx >= x && mx < x + w && my >= y && my < y + CH) { hover = i; break; }
        }
        for (int i = 0; i < hand.length; i++) {
            int x = handX(i, hand.length), y = handY(hand[i]) - (i == hover && canPlay(hand[i]) ? 4 : 0);
            card(g, x, y, hand[i], myTurn() && !canPlay(hand[i]));
        }
        g.drawCenteredString(f, "You: " + hand.length + (hand.length == 1 ? " - UNO!" : " cards"), width / 2, height - 12, state.turn() == state.me() ? 0xFFFFE060 : 0xFFAAAAAA);
        // a Wild's colour
        if (picking >= 0) {
            g.fill(width / 2 - 76, height / 2 + 28, width / 2 + 76, height / 2 + 66, 0xEE101010);
            g.drawCenteredString(f, "Pick the colour", width / 2, height / 2 + 30, 0xFFFFFFFF);
            for (int c = 0; c < 4; c++) {
                int x = width / 2 - 70 + c * 36, y = height / 2 + 40;
                g.fill(x, y, x + 32, y + 20, RGB[c]);
                if (mx >= x && mx < x + 32 && my >= y && my < y + 20) g.renderOutline(x - 1, y - 1, 34, 22, 0xFFFFFFFF);
            }
        }
        if (state.over()) {
            String big = state.winner() == state.me() ? "YOU WIN!" : state.winner() >= 0 ? state.names()[state.winner()] + " wins" : "Game over";
            g.pose().pushPose();
            int bw = (int) (f.width(big) * 2.5F) + 16;
            g.fill(width / 2 - bw / 2, height / 2 - 64, width / 2 + bw / 2, height / 2 - 34, 0xCC000000);   // (clear of the pile behind it)
            g.pose().translate(width / 2F, height / 2F - 60, 0);
            g.pose().scale(2.5F, 2.5F, 1F);
            g.drawCenteredString(f, big, 0, 0, state.winner() == state.me() ? 0xFFFFE060 : 0xFFFFFFFF);
            g.pose().popPose();
        }
        super.render(g, mx, my, pt);
    }

    /** A card back: dark red with the yellow oval. */
    private void back(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF1A1A1A);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFFB71C1C);
        if (w >= 20) { g.fill(x + 6, y + h / 2 - 6, x + w - 6, y + h / 2 + 6, 0xFFFDD835); g.drawCenteredString(font, "UNO", x + w / 2, y + h / 2 - 4, 0xFFB71C1C); }
    }

    /** A card face: its colour, white rim, the number or symbol big in the middle (and small in the corner). */
    private void card(GuiGraphics g, int x, int y, int c, boolean dim) {
        int col = Uno.color(c), v = Uno.value(c);
        g.fill(x, y, x + CW, y + CH, 0xFF1A1A1A);
        g.fill(x + 1, y + 1, x + CW - 1, y + CH - 1, 0xFFFFFFFF);
        g.fill(x + 3, y + 3, x + CW - 3, y + CH - 3, RGB[col]);
        if (col == Uno.WILD) {                                                     // (a Wild: the four colours in the middle)
            int cx = x + CW / 2, cy = y + CH / 2;
            g.fill(cx - 8, cy - 8, cx, cy, RGB[0]); g.fill(cx, cy - 8, cx + 8, cy, RGB[3]);
            g.fill(cx - 8, cy, cx, cy + 8, RGB[1]); g.fill(cx, cy, cx + 8, cy + 8, RGB[2]);
        } else g.fill(x + 7, y + 12, x + CW - 7, y + CH - 12, 0xFFFFFFFF);
        String label = v <= 9 ? String.valueOf(v) : v == Uno.SKIP ? "Ø" : v == Uno.REVERSE ? "R" : v == Uno.DRAW2 ? "+2" : v == Uno.WILD_CARD ? "W" : "+4";
        int ink = col == Uno.WILD ? 0xFFFFFFFF : RGB[col];
        g.pose().pushPose();
        g.pose().translate(x + CW / 2F, y + CH / 2F - 5, 0);
        g.pose().scale(1.5F, 1.5F, 1F);
        g.drawCenteredString(font, label, 0, 0, col == Uno.WILD ? 0xFF000000 : ink);
        g.pose().popPose();
        g.drawString(font, label, x + 4, y + 4, 0xFFFFFFFF);
        if (dim) g.fill(x, y, x + CW, y + CH, 0x88000000);
    }
}
