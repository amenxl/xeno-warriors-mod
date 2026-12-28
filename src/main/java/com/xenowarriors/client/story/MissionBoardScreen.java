package com.xenowarriors.client.story;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.PlayerCharacter;
import com.xenowarriors.client.journey.JourneyScreen;
import com.xenowarriors.network.StoryActionPacket;
import com.xenowarriors.story.BonusQuests;
import com.xenowarriors.story.BonusSends;
import com.xenowarriors.you.YouSlot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * The Mission Board: every team you've sent on a bonus mission (who, their chance, how long till they're back, calling
 * them back), and under them how the last ones went and what they brought (story.BonusSends).
 */
public class MissionBoardScreen extends Screen {
    private static final int X = 12, OUT_Y = 40, OUT_H = 38, ROW = 34;
    private final Screen parent;
    private int scroll;

    public MissionBoardScreen(Screen parent) { super(Component.literal("Mission Board")); this.parent = parent; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
    public void refresh() { init(); }

    private static ListTag out() { return StoryClient.state.getList("sendOut", Tag.TAG_COMPOUND); }
    private static ListTag log() { return StoryClient.state.getList("sendLog", Tag.TAG_COMPOUND); }
    /** Where the results start: under the teams (or the line that says there are none). */
    private int logY() { return OUT_Y + (out().isEmpty() ? 14 : out().size() * (OUT_H + 4)) + 16; }
    private int maxScroll() { return Math.max(0, log().size() * ROW - (height - 34 - logY())); }

    @Override
    protected void init() {
        clearWidgets();
        scroll = Mth.clamp(scroll, 0, maxScroll());
        for (int i = 0; i < out().size(); i++) {
            int n = out().getCompound(i).getInt("n");
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Call back"), b -> StoryClient.act(StoryActionPacket.BONUS_RECALL, "", n))
                    .bounds(width - X - 74, OUT_Y + i * (OUT_H + 4) + 9, 68, 18)
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("They give the mission up and come back - nothing earned"))).build());
        }
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Back"), b -> onClose()).bounds(X, height - 26, 60, 20).build());
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double d) { scroll = Mth.clamp(scroll - (int) (d * 20), 0, maxScroll()); return true; }

    /** Everyone's faces in a row; how wide they are. */
    private int faces(GuiGraphics g, String who, int x, int y, int size) {
        int cx = x;
        for (String k : who.split(",")) {
            if (k.isEmpty()) continue;
            CharacterType t = PlayerCharacter.typeOfKey(k);
            if (t == CharacterType.NONE) continue;
            if (t != CharacterType.YOU) JourneyScreen.face(g, t, cx, y, size);
            else {
                YouSlot s = null;
                for (Tag c : StoryClient.state.getList("sendWho", Tag.TAG_COMPOUND)) if (((CompoundTag) c).getString("k").equals(k) && ((CompoundTag) c).contains("you")) s = YouSlot.load(((CompoundTag) c).getCompound("you"));
                if (s != null) com.xenowarriors.client.you.YouSlotsScreen.face(g, cx, y, size, s.color() & 0xFFFFFF, s, PlayerCharacter.slotOfKey(k));
                else g.fill(cx, y, cx + size, y + size, 0xFF30303A);
            }
            cx += size + 2;
        }
        return cx - x;
    }

    private void line(GuiGraphics g, String s, int x, int y, int w, int col, float most) {
        float k = Math.min(most, Math.max(0.6F, w / (float) Math.max(1, font.width(s))));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(k, k, 1F);
        g.drawString(font, font.plainSubstrByWidth(s, (int) (w / k)), 0, 0, col, false);
        g.pose().popPose();
    }

    private static String title(int n) { BonusQuests.Quest q = BonusQuests.quest(n); return "Bonus " + n + (q == null ? "" : ": " + q.name()); }

    static String ago(long ms) {
        long m = Math.max(0, ms) / 60000;
        return m < 1 ? "just now" : m < 60 ? m + " min ago" : m < 1440 ? m / 60 + " h ago" : m / 1440 + " d ago";
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        com.xenowarriors.client.menu.Flat.background(this, g);
        g.drawString(font, "MISSION BOARD", X, 10, 0xFFE8B030, true);
        ListTag out = out(), log = log();
        g.drawString(font, "Out now: " + out.size() + "/" + BonusSends.MAX_OUT, X, 26, 0xFF7FE8FF, false);
        if (out.isEmpty()) g.drawString(font, "Nobody's out. Pick a bonus mission and press Send characters.", X, OUT_Y, 0xFFAAAAAA, false);
        long now = minecraft.level == null ? 0 : minecraft.level.getGameTime();
        for (int i = 0; i < out.size(); i++) {
            CompoundTag o = out.getCompound(i);
            int y = OUT_Y + i * (OUT_H + 4), x1 = width - X;
            g.fill(X, y, x1, y + OUT_H, 0xD0141A28);
            g.fill(X, y, X + 2, y + OUT_H, 0xFF7FE8FF);
            int fw = faces(g, o.getString("who"), X + 6, y + 4, 24), tx = X + 6 + fw + 4, room = x1 - 82 - tx;
            line(g, title(o.getInt("n")), tx, y + 4, room, 0xFFFFFFFF, 1F);
            long left = Math.max(0, o.getLong("until") - now), len = Math.max(1, o.getLong("len"));
            line(g, o.getInt("ch") + "% to win - " + (left <= 1200 ? "back in a moment" : "back in about " + (left + 1199) / 1200 + " min"), tx, y + 16, room, BonusSendScreen.colour(o.getInt("ch")), 1F);
            float done = Mth.clamp(1F - left / (float) len, 0F, 1F);
            g.fill(X + 6, y + OUT_H - 6, x1 - 82, y + OUT_H - 3, 0xFF24242E);
            g.fill(X + 6, y + OUT_H - 6, X + 6 + Math.round((x1 - 88 - X) * done), y + OUT_H - 3, 0xFF7FE8FF);
        }
        int ly = logY(), bottom = height - 34;
        g.drawString(font, "How the last ones went", X, ly - 12, 0xFFE8B030, false);
        if (log.isEmpty()) g.drawString(font, "Nothing yet", X, ly, 0xFFAAAAAA, false);
        long clock = StoryClient.state.getLong("sendNow");
        List<Component> tip = new ArrayList<>();
        g.enableScissor(0, ly, width, bottom);
        for (int i = 0; i < log.size(); i++) {
            CompoundTag e = log.getCompound(i);
            int y = ly + i * ROW - scroll, x1 = width - X - 4;
            if (y + ROW < ly || y > bottom) continue;
            boolean win = e.getString("how").equals("win"), loss = e.getString("how").equals("loss");
            int col = win ? 0xFF6BE07A : loss ? 0xFFFF6A6A : 0xFFAAAAAA;
            g.fill(X, y, x1, y + ROW - 3, 0xB0141418);
            g.fill(X, y, X + 2, y + ROW - 3, col);
            int fw = faces(g, e.getString("who"), X + 6, y + 5, 20), tx = X + 6 + fw + 4;
            String when = ago(clock - e.getLong("at"));
            g.drawString(font, when, x1 - 4 - font.width(when), y + 4, 0xFF8A8A96, false);
            line(g, (win ? "Won - " : loss ? "Lost - " : "Called back - ") + title(e.getInt("n")), tx, y + 4, x1 - 12 - font.width(when) - tx, col, 1F);
            line(g, e.getString("got"), tx, y + 17, x1 - 6 - tx, 0xFFDDDDDD, 0.85F);
            if (mx >= X && mx < x1 && my >= Math.max(y, ly) && my < Math.min(bottom, y + ROW - 3)) {
                tip.add(Component.literal(e.getString("names") + " (" + e.getInt("ch") + "% chance)"));
                tip.add(Component.literal(e.getString("got")));
            }
        }
        g.disableScissor();
        if (maxScroll() > 0) {
            int bh = bottom - ly, th = Math.max(12, bh * bh / (bh + maxScroll())), ty = ly + (bh - th) * scroll / maxScroll();
            g.fill(width - 6, ty, width - 3, ty + th, 0xFF6A7AA8);
        }
        super.render(g, mx, my, pt);
        if (!tip.isEmpty()) {
            List<net.minecraft.util.FormattedCharSequence> t = new ArrayList<>();
            for (Component c : tip) t.addAll(font.split(c, 220));
            g.renderTooltip(font, t, mx, my);
        }
    }
}
