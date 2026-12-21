package com.xenowarriors.client.screen;

import com.xenowarriors.network.CollectionActionPacket;
import com.xenowarriors.network.CollectionPacket;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import java.util.ArrayList;
import java.util.List;

/**
 * The Collection: every hostile enemy (vanilla, modded, DragonMineZ and the show's), how many you've defeated out of
 * 1000, the next stat bonus, and Tower mode. The Achievements side: every achievement (Minecraft's and every mod's),
 * how hard it is, whether you have it, and your points toward the next stat bonus.
 */
public class CollectionScreen extends Screen {
    private record Row(String name, int count, String ns, int max) {}
    private final List<Row> all = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final CollectionPacket m;
    private int page, filter;                       // filter: 0 all, 1 unfinished, 2 found, 3 complete
    private static final int PER_PAGE = 12, MAX = 1000;
    private static final String[] FILTERS = {"All", "Unfinished", "Found", "Complete"};
    private Button filterBtn, modeBtn;
    /** Showing the achievements instead of the enemies. */
    private boolean ach;
    private static boolean lastAch;
    private final List<com.xenowarriors.collection.Achievements.Entry> achRows = new ArrayList<>();
    private static final String[] ACH_FILTERS = {"All", "Not yet", "Earned"};
    private static final int[] TIER_COL = {0xFF3A7A3A, 0xFF2A5A9A, 0xFFB0602A, 0xFFA02A8A};

    public CollectionScreen(CollectionPacket m) {
        super(Component.literal("Collection"));
        this.m = m;
        for (int i = 0; i < m.ids().length; i++) {
            String id = m.ids()[i];
            Component name = EntityType.byString(id).map(EntityType::getDescription).orElse(Component.literal(id));
            all.add(new Row(name.getString(), m.counts()[i], new ResourceLocation(id).getNamespace(), com.xenowarriors.collection.Collection.max(id)));
        }
        ach = lastAch;
        applyFilter();
    }

    private void applyFilter() {
        achRows.clear();
        for (var e : m.achievements()) {
            boolean ok = switch (filter) { case 1 -> !e.done(); case 2 -> e.done(); default -> true; };
            if (ok) achRows.add(e);
        }
        rows.clear();
        for (Row r : all) {
            boolean ok = switch (filter) {
                case 1 -> r.count < r.max;
                case 2 -> r.count > 0;
                case 3 -> r.count >= r.max;
                default -> true;
            };
            if (ok) rows.add(r);
        }
        page = Math.min(page, Math.max(0, (shown() - 1) / PER_PAGE));
    }

    private int shown() { return ach ? achRows.size() : rows.size(); }

    private String filterName() { return ach ? ACH_FILTERS[Math.min(filter, ACH_FILTERS.length - 1)] : FILTERS[filter]; }

    private int left() { return width / 2 - 130; }
    private int top() { return height / 2 - 105; }

    @Override
    protected void init() {
        int x = left(), y = top();
        addRenderableWidget(com.xenowarriors.client.menu.Flat.builder(Component.literal("<"), b -> page = Math.max(0, page - 1)).bounds(x + 140, y + 186, 20, 16).build());
        addRenderableWidget(com.xenowarriors.client.menu.Flat.builder(Component.literal(">"), b -> page = Math.min(Math.max(0, (shown() - 1) / PER_PAGE), page + 1)).bounds(x + 232, y + 186, 20, 16).build());
        filterBtn = addRenderableWidget(com.xenowarriors.client.menu.Flat.builder(Component.literal("Show: " + filterName()), b -> {
            filter = (filter + 1) % (ach ? ACH_FILTERS.length : FILTERS.length); applyFilter(); b.setMessage(Component.literal("Show: " + filterName()));
        }).bounds(x + 8, y + 146, 112, 16).build());
        modeBtn = addRenderableWidget(com.xenowarriors.client.menu.Flat.builder(Component.literal(ach ? "Enemies" : "Achievements"), b -> toggleMode())
                .bounds(x + 8, y + 188, 112, 16).build());
        boolean inTower = m.floor() > 0;
        addRenderableWidget(com.xenowarriors.client.menu.Flat.builder(Component.literal(inTower ? "Leave Tower" : "Tower Mode"), b -> {
            ModNetwork.sendToServer(new CollectionActionPacket(inTower ? 2 : 1));
            onClose();
        }).bounds(x + 8, y + 166, 112, 20).build());
    }

    /** Enemies <-> Achievements. */
    public void toggleMode() {
        ach = !ach; lastAch = ach; filter = 0; page = 0; applyFilter();
        if (modeBtn != null) modeBtn.setMessage(Component.literal(ach ? "Enemies" : "Achievements"));
        if (filterBtn != null) filterBtn.setMessage(Component.literal("Show: " + filterName()));
    }

    /** (Tests) */
    public boolean achModeForTest() { return ach; }
    public int achShownForTest() { return achRows.size(); }

    private void renderAch(GuiGraphics g, int mx, int my) {
        int x = left(), y = top(), pts = m.achievementPoints();
        g.drawCenteredString(font, "Achievements", x + 64, y + 8, 0xFF7A3A12);
        int have = 0;
        int[] tierAll = new int[4], tierHave = new int[4];
        for (var e : m.achievements()) {
            int t = Math.max(0, Math.min(3, e.tier()));
            tierAll[t]++;
            if (e.done()) { have++; tierHave[t]++; }
        }
        g.drawString(font, "Earned: " + have + "/" + m.achievements().size(), x + 10, y + 24, 0xFF3A2A1A, false);
        int every = com.xenowarriors.collection.Achievements.EVERY, next = (pts / every + 1) * every;
        g.drawString(font, "Points: " + pts + " (bonus at " + next + ")", x + 10, y + 36, 0xFF6A4A2A, false);
        g.fill(x + 10, y + 48, x + 118, y + 55, 0xFFD8CCB0);
        g.fill(x + 10, y + 48, x + 10 + (int) (108 * ((pts % every) / (float) every)), y + 55, 0xFFC88A2A);
        for (int t = 0; t < 4; t++) {
            String l = com.xenowarriors.collection.Achievements.TIERS[t] + " (" + com.xenowarriors.collection.Achievements.TIER_POINTS[t] + "): " + tierHave[t] + "/" + tierAll[t];
            g.drawString(font, l, x + 10, y + 62 + t * 11, TIER_COL[t], false);
        }
        g.drawString(font, "Each one earned: stat XP", x + 10, y + 110, 0xFF8A7A5A, false);
        g.drawString(font, "Every " + every + " points: a stat", x + 10, y + 121, 0xFF8A7A5A, false);
        g.drawString(font, "bonus", x + 10, y + 132, 0xFF8A7A5A, false);
        int start = page * PER_PAGE;
        com.xenowarriors.collection.Achievements.Entry over = null;
        for (int i = 0; i < PER_PAGE && start + i < achRows.size(); i++) {
            var e = achRows.get(start + i);
            int ry = y + 8 + i * 14, t = Math.max(0, Math.min(3, e.tier()));
            String tag = com.xenowarriors.collection.Achievements.TIERS[t];
            int tagW = (int) (font.width(tag) * 0.75F);
            String n = font.plainSubstrByWidth((e.done() ? "✔ " : "") + e.title().getString(), 112 - tagW);
            g.drawString(font, n, x + 138, ry, e.done() ? 0xFF2A2A2A : 0xFF9A9080, false);
            g.pose().pushPose();
            g.pose().translate(x + 254 - tagW, ry + 1, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.drawString(font, tag, 0, 0, TIER_COL[t], false);
            g.pose().popPose();
            g.fill(x + 138, ry + 10, x + 254, ry + 11, e.done() ? 0xFFE0B040 : 0xFFD8CCB0);
            if (mx >= x + 136 && mx < x + 258 && my >= ry - 1 && my < ry + 12) over = e;
        }
        if (achRows.isEmpty()) g.drawCenteredString(font, "Nothing here", x + 196, y + 90, 0xFF8A7A5A);
        g.drawCenteredString(font, (page + 1) + "/" + Math.max(1, (achRows.size() + PER_PAGE - 1) / PER_PAGE), x + 196, y + 190, 0xFF6A4A2A);
        if (over != null) {
            int t = Math.max(0, Math.min(3, over.tier()));
            List<net.minecraft.util.FormattedCharSequence> tip = new ArrayList<>();
            tip.add(over.title().getVisualOrderText());
            tip.addAll(font.split(over.desc(), 200));
            tip.add(Component.literal(com.xenowarriors.collection.Achievements.TIERS[t] + " - " + com.xenowarriors.collection.Achievements.TIER_POINTS[t] + " point"
                    + (t == 0 ? "" : "s") + (over.done() ? " (earned)" : "")).withStyle(over.done() ? net.minecraft.ChatFormatting.GOLD : net.minecraft.ChatFormatting.GRAY).getVisualOrderText());
            achTip = tip; achTipX = mx; achTipY = my;
        }
    }

    private List<net.minecraft.util.FormattedCharSequence> achTip;
    private int achTipX, achTipY;

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        if (ach) {
            com.xenowarriors.client.menu.Flat.background(this, g);
            int x = left(), y = top();
            g.fill(x - 4, y - 4, x + 264, y + 214, 0xFF3A4A62);             // a blue cover for this side
            g.fill(x, y, x + 128, y + 206, 0xFFF2E8D2);
            g.fill(x + 132, y, x + 260, y + 206, 0xFFF2E8D2);
            g.fill(x + 128, y, x + 132, y + 206, 0xFFCDBF9F);
            achTip = null;
            renderAch(g, mx, my);
            super.render(g, mx, my, pt);
            if (achTip != null) g.renderTooltip(font, achTip, achTipX, achTipY);
            return;
        }
        com.xenowarriors.client.menu.Flat.background(this, g);
        int x = left(), y = top(), total = m.total();
        g.fill(x - 4, y - 4, x + 264, y + 214, 0xFF5A3A22);                 // leather cover
        g.fill(x, y, x + 128, y + 206, 0xFFF2E8D2);                          // pages
        g.fill(x + 132, y, x + 260, y + 206, 0xFFF2E8D2);
        g.fill(x + 128, y, x + 132, y + 206, 0xFFCDBF9F);
        g.drawCenteredString(font, "Collection", x + 64, y + 8, 0xFF7A3A12);
        g.drawString(font, "Defeated: " + total, x + 10, y + 24, 0xFF3A2A1A, false);
        int next = (total / 100 + 1) * 100;
        g.drawString(font, "Next bonus at " + next, x + 10, y + 36, 0xFF6A4A2A, false);
        g.fill(x + 10, y + 48, x + 118, y + 55, 0xFFD8CCB0);
        g.fill(x + 10, y + 48, x + 10 + (int) (108 * ((total % 100) / 100F)), y + 55, 0xFFC88A2A);
        int found = 0, done = 0;
        for (Row r : all) { if (r.count > 0) found++; if (r.count >= r.max) done++; }
        g.drawString(font, "Found " + found + "/" + all.size(), x + 10, y + 64, 0xFF3A2A1A, false);
        g.drawString(font, "Complete " + done + "/" + all.size(), x + 10, y + 76, 0xFF3A2A1A, false);
        g.drawString(font, "Max 1000 per enemy", x + 10, y + 88, 0xFF8A7A5A, false);      // (two lines: the list is right beside it)
        g.drawString(font, "(bosses 10)", x + 10, y + 97, 0xFF8A7A5A, false);
        g.drawString(font, "Tower best: floor " + m.best(), x + 10, y + 108, 0xFF2A5A8A, false);
        if (m.floor() > 0) g.drawString(font, "In the Tower: floor " + m.floor(), x + 10, y + 120, 0xFFAA3A2A, false);
        else g.drawString(font, "Saves every 10 floors", x + 10, y + 120, 0xFF8A7A5A, false);
        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < rows.size(); i++) {
            Row r = rows.get(start + i);
            int ry = y + 8 + i * 14;
            boolean seen = r.count > 0, complete = r.count >= r.max;
            String n = r.name.length() > 14 ? r.name.substring(0, 13) + "." : r.name;
            int col = complete ? 0xFFB8860B : !seen ? 0xFF9A9080 : r.ns.equals("xenowarriors") ? 0xFF6A2A9A : r.ns.equals("dragonminez") ? 0xFFC85A12 : 0xFF2A2A2A;
            g.drawString(font, (complete ? "★" : "") + n, x + 138, ry, col, false);
            String c = r.count + "/" + r.max;
            g.pose().pushPose();
            g.pose().translate(x + 254 - font.width(c) * 0.75F, ry + 1, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.drawString(font, c, 0, 0, complete ? 0xFFB8860B : 0xFF7A3A12, false);
            g.pose().popPose();
            g.fill(x + 138, ry + 10, x + 138 + (int) (116 * Math.min(1F, r.count / (float) r.max)), ry + 11, complete ? 0xFFE0B040 : 0xFFC88A2A);
        }
        if (rows.isEmpty()) g.drawCenteredString(font, "Nothing here", x + 196, y + 90, 0xFF8A7A5A);
        g.drawCenteredString(font, (page + 1) + "/" + Math.max(1, (rows.size() + PER_PAGE - 1) / PER_PAGE), x + 196, y + 190, 0xFF6A4A2A);
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
