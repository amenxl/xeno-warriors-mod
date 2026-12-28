package com.xenowarriors.client.story;

import com.xenowarriors.network.StoryActionPacket;
import com.xenowarriors.story.BonusQuests;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * Bonus Missions (from the Story menu): the 200 optional missions - Xenoverse's Parallel Quests, here. A list on the
 * left (cleared ones ticked, ones your Karma Level can't do yet greyed with what they need), the picked one's details
 * on the right, and Start (or Leave, while you're on one). Scroll the list with the mouse wheel.
 */
public class BonusQuestScreen extends Screen {
    private final Screen parent;
    private int sel = 1, scroll;
    private static final int ROW = 14, LIST_X = 12, LIST_Y = 34, LIST_W = 230;

    public BonusQuestScreen(Screen parent) { super(Component.literal("Bonus Missions")); this.parent = parent; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }

    public void refresh() { init(); }

    /** (Tests) picks this mission in the list. */
    public void selectForTest(int n) { sel = Math.max(1, Math.min(BonusQuests.COUNT, n)); scroll = Math.max(0, sel - 3); init(); }

    private static CompoundTag st() { return StoryClient.state; }
    private static long karma() { return st().getLong("karma"); }
    /** Bonus mission n's enemies' level, for you (0 if not known yet). */
    private static int foeLv(int n) { int[] a = st().getIntArray("bonusLv"); return n >= 0 && n < a.length ? a[n] : 0; }
    private static boolean creative() { return net.minecraft.client.Minecraft.getInstance().player != null && net.minecraft.client.Minecraft.getInstance().player.isCreative(); }
    private int rows() { return Math.max(4, (height - LIST_Y - 40) / ROW); }

    @Override
    protected void init() {
        clearWidgets();
        int on = st().getInt("bonusOn");
        int bx = width - 132, by = height - 30;
        if (on > 0) {
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Leave bonus mission"), b -> { StoryClient.act(StoryActionPacket.BONUS, "", -1); onClose(); }).bounds(bx - 40, by, 160, 20).build());
        } else {
            BonusQuests.Quest q = BonusQuests.quest(sel);
            boolean can = q != null && (karma() >= q.need() || creative());
            Button start = com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Start Bonus " + sel), b -> { StoryClient.act(StoryActionPacket.BONUS, "", sel); minecraft.setScreen(null); })
                    .bounds(bx - 40, by, 160, 20).build();
            start.active = can;
            if (!can && q != null) start.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Needs Karma Level " + com.xenowarriors.karma.KarmaLevel.fmt(q.need()))));
            addRenderableWidget(start);
            CompoundTag out = out(sel);                                              // (or someone else does it: story.BonusSends)
            int sw = Math.min(120, width - 172 - 6 - 78);
            Button team = com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal(out != null ? sw < 90 ? "Call back" : "Call team back" : sw < 90 ? "Send team" : "Send characters"), b -> {
                if (out(sel) != null) StoryClient.act(StoryActionPacket.BONUS_RECALL, "", sel); else minecraft.setScreen(new BonusSendScreen(this, sel));
            }).bounds(width - 172 - 6 - sw, by, sw, 20).build();
            team.active = out != null || st().getBoolean("sendOn");
            team.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(out != null ? "They give the mission up and come back - nothing earned"
                    : st().getBoolean("sendOn") ? "Send other characters to do it while you do something else. Their drops go into the Mission Bag" : "Off-duty time is turned off in this world")));
            addRenderableWidget(team);
        }
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Back"), b -> onClose()).bounds(LIST_X, by, 60, 20).build());
        int tx = 12 + font.width("BONUS MISSIONS") + 10, tw = Math.min(96, width - 18 - font.width(head()) - tx);   // (the Mission Board: every team that's out)
        if (tw >= 40) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal(tw < 90 ? "Teams" : "Teams out: " + st().getList("sendOut", net.minecraft.nbt.Tag.TAG_COMPOUND).size() + "/" + com.xenowarriors.story.BonusSends.MAX_OUT),
                b -> minecraft.setScreen(new MissionBoardScreen(this))).bounds(tx, 5, tw, 18)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("The Mission Board: every team that's out, and what the last ones brought back"))).build());
    }

    /** The header's right side: your Karma Level, and how many are cleared. */
    private static String head() {
        long[] done = st().getLongArray("bonusDone");
        int cleared = 0;
        for (int i = 1; i <= BonusQuests.COUNT; i++) if (BonusQuests.done(done, i)) cleared++;
        return "Karma Level " + com.xenowarriors.karma.KarmaLevel.fmt(karma()) + "   Cleared " + cleared + "/" + BonusQuests.COUNT;
    }

    /** The team you've sent on mission n (null: none). */
    private static CompoundTag out(int n) {
        for (net.minecraft.nbt.Tag t : st().getList("sendOut", net.minecraft.nbt.Tag.TAG_COMPOUND)) if (((CompoundTag) t).getInt("n") == n) return (CompoundTag) t;
        return null;
    }

    private static String outLine(CompoundTag o) {
        var l = net.minecraft.client.Minecraft.getInstance().level;
        long left = l == null ? 0 : Math.max(0, o.getLong("until") - l.getGameTime());
        return o.getString("names") + " - on it now: " + o.getInt("ch") + "% to win, " + (left <= 1200 ? "back in a moment" : "back in about " + (left + 1199) / 1200 + " min");
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double d) {
        scroll = Math.max(0, Math.min(BonusQuests.COUNT - rows(), scroll - (int) Math.signum(d) * 3));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= LIST_X && mx < LIST_X + LIST_W && my >= LIST_Y && my < LIST_Y + rows() * ROW) {
            int n = scroll + 1 + (int) ((my - LIST_Y) / ROW);
            if (n >= 1 && n <= BonusQuests.COUNT) { sel = n; init(); return true; }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.drawString(font, "BONUS MISSIONS", 12, 10, 0xFFE8B030, true);
        long[] done = st().getLongArray("bonusDone");
        String kl = head();
        g.drawString(font, kl, width - 12 - font.width(kl), 10, 0xFFB0C8FF, false);
        // the list
        int rows = rows();
        g.fill(LIST_X - 2, LIST_Y - 2, LIST_X + LIST_W + 2, LIST_Y + rows * ROW + 2, 0xC0101420);
        for (int i = 0; i < rows; i++) {
            int n = scroll + 1 + i;
            if (n > BonusQuests.COUNT) break;
            BonusQuests.Quest q = BonusQuests.quest(n);
            int y = LIST_Y + i * ROW;
            boolean locked = karma() < q.need() && !creative(), dn = BonusQuests.done(done, n);
            if (n == sel) g.fill(LIST_X, y, LIST_X + LIST_W, y + ROW - 1, 0xC0384870);
            else if (mx >= LIST_X && mx < LIST_X + LIST_W && my >= y && my < y + ROW) g.fill(LIST_X, y, LIST_X + LIST_W, y + ROW - 1, 0x60384870);
            boolean team = out(n) != null;
            String label = (team ? "» " : dn ? "✔ " : "   ") + n + ". " + q.name();
            g.drawString(font, font.plainSubstrByWidth(label, LIST_W - 8), LIST_X + 4, y + 3, team ? 0xFF7FE8FF : locked ? 0xFF707070 : dn ? 0xFF8AF0A0 : 0xFFFFFFFF, false);
        }
        // scroll bar
        int bh = rows * ROW, th = Math.max(10, bh * rows / BonusQuests.COUNT), ty = LIST_Y + (bh - th) * scroll / Math.max(1, BonusQuests.COUNT - rows);
        g.fill(LIST_X + LIST_W + 3, ty, LIST_X + LIST_W + 6, ty + th, 0xFF6A7AA8);
        // the picked one
        BonusQuests.Quest q = BonusQuests.quest(sel);
        int x = LIST_X + LIST_W + 16, y = LIST_Y, w = width - x - 12;
        g.fill(x - 4, y - 2, width - 8, height - 38, 0xC0101420);
        if (q != null && w > 60) {
            boolean dn = BonusQuests.done(done, sel), locked = karma() < q.need() && !creative();
            g.drawString(font, "Bonus " + q.n() + ": " + q.name(), x, y + 2, 0xFFE8B030, true);
            java.util.List<Object[]> lines = new java.util.ArrayList<>();             // (text, colour)
            CompoundTag o = out(q.n());
            if (o != null) lines.add(new Object[]{outLine(o), 0xFF7FE8FF});
            for (String line : new String[]{
                    "Where: " + q.area(),
                    "Karma Level needed: " + com.xenowarriors.karma.KarmaLevel.fmt(q.need()) + (locked ? "  (not yet)" : ""),
                    "Enemies: " + q.foes() + " from all over the series, at random - then a boss",
                    foeLv(q.n()) > 0 ? "Enemies about Lv " + foeLv(q.n()) + " - recommended Lv " + foeLv(q.n()) + "+" : null,
                    q.rivals() > 0 ? (q.rivals() == 1 ? "A Parallel character fights you too: a version of someone you've unlocked - or one of your own characters" : q.rivals() + " Parallel characters fight you too: versions of people you've unlocked - or your own characters") : null,
                    "Reward: " + com.xenowarriors.economy.Money.fmt(q.money()) + " Money and about " + String.format(java.util.Locale.ROOT, "%.1f", q.xpLevels()) + " levels of XP in every stat",
                    dn ? "Cleared - play it again as often as you like" : "First clear, by you or a team you send: double rewards",
                    "15 minutes. Your party comes along (the leader starts it). Drops go into the Mission Bag",
                    "Or send up to " + com.xenowarriors.story.BonusSends.MAX_TEAM + " other characters: about " + com.xenowarriors.story.BonusSends.minutes(q) + " minutes, and a win counts as your clear",
                    "It suits " + com.xenowarriors.story.BonusSends.suitsText(q) + " (sent ones count half as much again)"}) {
                if (line != null) lines.add(new Object[]{line, 0xFFDDDDDD});
            }
            int room = height - 42 - (y + 18) - (st().getInt("bonusOn") > 0 ? 10 : 0);
            float k = 1F;                                                            // (all of it, always: smaller when it doesn't fit)
            for (; k > 0.5F; k -= 0.05F) { float h = 0; for (Object[] li : lines) h += (font.split(Component.literal((String) li[0]), (int) (w / k)).size() * 11 + 3) * k; if (h <= room) break; }
            g.pose().pushPose();
            g.pose().translate(x, y + 18, 0);
            g.pose().scale(k, k, 1F);
            int ly = 0;
            for (Object[] li : lines) {
                for (var part : font.split(Component.literal((String) li[0]), (int) (w / k))) { g.drawString(font, part, 0, ly, (Integer) li[1], false); ly += 11; }
                ly += 3;
            }
            g.pose().popPose();
        }
        if (st().getInt("bonusOn") > 0) g.drawString(font, "On Bonus " + st().getInt("bonusOn") + " now", x, height - 50, 0xFFFFD060, false);
        super.render(g, mx, my, pt);
    }
}
