package com.xenowarriors.client.defense;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.ClientCharacterData;
import com.xenowarriors.client.ModKeyMappings;
import com.xenowarriors.defense.Defense;
import com.xenowarriors.defense.DefenseLevels;
import com.xenowarriors.defense.DefenseMaps;
import com.xenowarriors.network.DefenseActionPacket;
import com.xenowarriors.network.DefensePacket;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Defense mode (from the main menu): pick a level (1-20, each opens when the one before is beaten; Infinite after
 * all 20), see its map from above with the lanes the enemies come along, upgrade the crystal's health for Money,
 * change how it looks, and start (or leave a run you're in). Laid out on a 400x225 grid scaled to the window, in
 * your character's colour.
 */
public class DefenseScreen extends Screen {
    private static final int VW = 400, VH = 225, GRID_X = 8, GRID_Y = 30, TILE = 30, GAP = 4, PANEL_X = 156, PANEL_W = 236;
    private final Screen parent;
    private DefensePacket state;
    /** the level picked (0 = Infinite) */
    private int selected = 1;
    private boolean picked;
    private long ticks;
    private Boolean hudWas;

    public DefenseScreen(Screen parent) {
        super(Component.literal("Defense"));
        this.parent = parent;
    }

    public static void open(Screen parent) {
        Minecraft.getInstance().setScreen(new DefenseScreen(parent));
        ModNetwork.sendToServer(new DefenseActionPacket(DefenseActionPacket.OPEN, 0));
    }

    /** (UI tests) the last state the server sent */
    public static DefensePacket last;

    public static void receive(DefensePacket m) {
        last = m;
        if (Minecraft.getInstance().screen instanceof DefenseScreen s) {
            s.state = m;
            if (!s.picked) { s.selected = Math.min(DefenseLevels.LEVELS, m.beaten() + 1); s.picked = true; }
        }
    }

    @Override
    protected void init() {
        if (hudWas == null) { hudWas = minecraft.options.hideGui; minecraft.options.hideGui = true; }
    }

    @Override
    public void removed() {
        if (hudWas != null) { minecraft.options.hideGui = hudWas; hudWas = null; }
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public void tick() { ticks++; }

    private float scale() { return Math.min(width / (float) VW, height / (float) VH); }
    private float[] origin() { float s = scale(); return new float[]{(width - VW * s) / 2F, (height - VH * s) / 2F}; }

    private int beaten() { return state == null ? 0 : state.beaten(); }
    private boolean open(int level) {
        if (level == 0) return beaten() >= DefenseLevels.LEVELS;
        return level <= beaten() + 1 || (minecraft.player != null && minecraft.player.isCreative());
    }

    /** (UI tests) pick a level */
    public void select(int level) { selected = Mth.clamp(level, 0, DefenseLevels.LEVELS); picked = true; }

    // ------------------------------------------------------------------ buttons (virtual coords)

    private record Btn(String label, float x, float y, float w, float h, boolean enabled, Runnable run) {}

    private List<Btn> buttons() {
        List<Btn> l = new ArrayList<>();
        boolean inRun = state != null && state.inRun();
        int up = state == null ? 0 : state.upgrades();
        long cost = Defense.upgradeCost(up);
        l.add(new Btn(up >= Defense.MAX_UPGRADES ? "Fully upgraded" : "Upgrade  (" + com.xenowarriors.economy.Money.fmt(cost) + ")",
                PANEL_X + 8, VH - 42, 108, 15, state != null && up < Defense.MAX_UPGRADES && (state.money() >= cost || minecraft.player.isCreative()),
                () -> ModNetwork.sendToServer(new DefenseActionPacket(DefenseActionPacket.UPGRADE, 0))));
        l.add(new Btn("Look: " + lookName(state == null ? "crystal" : state.look()) + "  ▶", PANEL_X + 120, VH - 42, 108, 15, state != null,
                () -> ModNetwork.sendToServer(new DefenseActionPacket(DefenseActionPacket.LOOK, 0))));
        if (inRun)
            l.add(new Btn("Leave the run", PANEL_X + 8, VH - 22, PANEL_W - 16, 15, true, () -> {
                ModNetwork.sendToServer(new DefenseActionPacket(DefenseActionPacket.LEAVE, 0));
                minecraft.setScreen(null);
            }));
        else
            l.add(new Btn(selected == 0 ? "Start Infinite" : "Start level " + selected, PANEL_X + 8, VH - 22, PANEL_W - 16, 15, state != null && open(selected), () -> {
                ModNetwork.sendToServer(new DefenseActionPacket(DefenseActionPacket.START, selected));
                minecraft.setScreen(null);
            }));
        return l;
    }

    /** (UI tests) press the button with this label start */
    public boolean press(String start) {
        for (Btn b : buttons()) if (b.label.startsWith(start) && b.enabled) { b.run.run(); return true; }
        return false;
    }

    public static String lookName(String look) {
        if (look.startsWith("dball")) return look.substring(5) + "-Star Ball";
        return switch (look) { case "heart" -> "Heart"; case "shenron" -> "Shenron"; default -> "Crystal"; };
    }

    // tiles: 20 levels in 4 columns x 5 rows, Infinite under them
    private float[] tile(int level) {
        if (level == 0) return new float[]{GRID_X, GRID_Y + 5 * (TILE - 6 + GAP), 4 * TILE + 3 * GAP, TILE - 10};
        int i = level - 1;
        return new float[]{GRID_X + (i % 4) * (TILE + GAP), GRID_Y + (i / 4) * (TILE - 6 + GAP), TILE, TILE - 6};
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (ModKeyMappings.STATS_MENU.matches(key, scan)) { minecraft.setScreen(null); return true; }
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT || key == org.lwjgl.glfw.GLFW.GLFW_KEY_A) { selected = selected <= 1 ? (beaten() >= DefenseLevels.LEVELS ? 0 : 1) : selected - 1; return true; }
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT || key == org.lwjgl.glfw.GLFW.GLFW_KEY_D) { selected = selected == 0 ? 0 : Math.min(DefenseLevels.LEVELS, selected + 1); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        float s = scale();
        float[] o = origin();
        double vx = (mx - o[0]) / s, vy = (my - o[1]) / s;
        if (vx < 30 && vy < 22) { onClose(); return true; }
        for (Btn b : buttons()) if (b.enabled && vx >= b.x && vx < b.x + b.w && vy >= b.y && vy < b.y + b.h) { click(); b.run.run(); return true; }
        for (int lv = 0; lv <= DefenseLevels.LEVELS; lv++) {
            float[] t = tile(lv);
            if (vx >= t[0] && vx < t[0] + t[2] && vy >= t[1] && vy < t[1] + t[3]) { selected = lv; picked = true; click(); return true; }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void click() {
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.4F, 0.3F));
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        CharacterType type = ClientCharacterData.getLocal();
        int col = type == CharacterType.NONE ? 0x8090A0 : ClientCharacterData.screenColor(type) & 0xFFFFFF;
        g.fillGradient(0, 0, width, height, 0xF0101016, 0xF0060608);
        float s = scale();
        float[] o = origin();
        double vx = (mx - o[0]) / s, vy = (my - o[1]) / s;
        g.pose().pushPose();
        g.pose().translate(o[0], o[1], 0);
        g.pose().scale(s, s, 1F);

        // header
        g.fill(4, 4, 26, 20, 0xFF16161C);
        box(g, 4, 4, 26, 20, 0xFF000000 | col);
        g.drawString(font, "↶", 11, 8, vx < 30 && vy < 22 ? 0xFFFFFF : light(col), false);
        g.fill(30, 4, 30 + font.width("DEFENSE") * 2 + 12, 20, 0xFF16161C);
        sc(g, "DEFENSE", 36, 5.5F, 2F, 0xFFFFFF);
        String money = state == null ? "" : "Money: " + com.xenowarriors.economy.Money.fmt(state.money());
        sc(g, money, VW - 6 - font.width(money) * 0.8F, 8, 0.8F, 0xFFD24A);
        String best = state == null || state.best() <= 0 ? "" : "Infinite best: " + state.best();
        sc(g, best, VW - 6 - font.width(best) * 0.7F, 18, 0.7F, 0xA0A0B0);

        // the level tiles
        for (int lv = 1; lv <= DefenseLevels.LEVELS + 1; lv++) {
            int level = lv > DefenseLevels.LEVELS ? 0 : lv;
            float[] t = tile(level);
            int x0 = (int) t[0], y0 = (int) t[1], x1 = (int) (t[0] + t[2]), y1 = (int) (t[1] + t[3]);
            boolean on = selected == level, over = vx >= t[0] && vx < t[0] + t[2] && vy >= t[1] && vy < t[1] + t[3];
            boolean op = open(level), done = level > 0 && level <= beaten();
            g.fill(x0, y0, x1, y1, on ? 0xFF000000 | dark(col) : over ? 0xFF24242E : op ? 0xFF18181F : 0xFF101013);
            if (level > 0 && level % 5 == 0) g.fill(x0, y1 - 2, x1, y1, 0xFFB03030);           // (a boss level)
            box(g, x0, y0, x1, y1, on ? 0xFF000000 | light(col) : done ? 0xFF3A6A44 : 0xFF2A2A34);
            String lab = level == 0 ? "∞  INFINITE" : String.valueOf(level);
            int c = !op ? 0x55555E : done ? 0x88E0A0 : 0xFFFFFF;
            float k = level == 0 ? 0.9F : 1.1F;
            sc(g, lab, (x0 + x1) / 2F - font.width(lab) * k / 2F, (y0 + y1) / 2F - 4 * k, k, c);
        }
        sc(g, "Red edge: a boss level.  Green: beaten.", GRID_X, VH - 12, 0.6F, 0x7A7A8A);

        // the selected level
        g.fill(PANEL_X, 28, PANEL_X + PANEL_W, VH - 4, 0xEE141418);
        box(g, PANEL_X, 28, PANEL_X + PANEL_W, VH - 4, 0xFF34343E);
        DefenseMaps.Map m = DefenseLevels.map(selected <= 0 ? 1 + (int) ((ticks / 80) % DefenseMaps.MAPS.size()) : selected);
        String title = selected == 0 ? "Infinite" : "Level " + selected + ": " + m.name;
        sc(g, title, PANEL_X + 8, 33, 1.2F, 0xFFFFFF);
        int ty = 46;
        String blurb = selected == 0 ? "Waves that never end, on every map in turn. Get the highest score you can - everything you win is kept." : m.blurb;
        for (FormattedCharSequence line : font.split(Component.literal(blurb), (int) ((PANEL_W - 92) / 0.7F))) { sc(g, line, PANEL_X + 8, ty, 0.7F, 0xB0B0C0); ty += 7; }
        ty += 3;
        if (selected > 0) {
            int gates = DefenseLevels.gates(selected, m);
            row(g, PANEL_X + 8, ty, PANEL_W - 96, "Waves", String.valueOf(DefenseLevels.waves(selected)), 0xFFFFFF); ty += 10;
            row(g, PANEL_X + 8, ty, PANEL_W - 96, "Gates", gates + (gates == 1 ? " lane" : " lanes"), 0xFFFFFF); ty += 10;
            row(g, PANEL_X + 8, ty, PANEL_W - 96, "Enemy level", DefenseLevels.enemyLevel(selected, 1) + " - " + DefenseLevels.enemyLevel(selected, DefenseLevels.waves(selected)), 0xFFFFFF); ty += 10;
            if (selected % 5 == 0) { row(g, PANEL_X + 8, ty, PANEL_W - 96, "Boss", "in the last wave", 0xFF8080); ty += 10; }
            if (!open(selected)) { sc(g, "Beat level " + (selected - 1) + " to open this.", PANEL_X + 8, ty + 2, 0.75F, 0xFF9A7A); }
        } else if (!open(0)) sc(g, "Beat all " + DefenseLevels.LEVELS + " levels to open Infinite.", PANEL_X + 8, ty + 2, 0.75F, 0xFF9A7A);

        // the map from above (61x61 cells, 80px)
        drawMap(g, m, selected <= 0 ? m.gates() : DefenseLevels.gates(selected, m), PANEL_X + PANEL_W - 86, 34, 80);

        // crystal
        int up = state == null ? 0 : state.upgrades();
        int hp = Math.round(Defense.CRYSTAL_BASE * (1F + Defense.UPGRADE * up));
        sc(g, "CRYSTAL", PANEL_X + 8, VH - 64, 0.75F, light(col));
        sc(g, "Health " + hp + "  (+" + Math.round(Defense.UPGRADE * 100 * up) + "%,  " + up + " / " + Defense.MAX_UPGRADES + " upgrades)", PANEL_X + 8, VH - 55, 0.7F, 0xD0D0DC);
        sc(g, "More players: +50% health each.  Up to " + Defense.MAX_PLAYERS + " players.", PANEL_X + 120, VH - 64, 0.55F, 0x8A8A9A);

        for (Btn b : buttons()) {
            boolean over = b.enabled && vx >= b.x && vx < b.x + b.w && vy >= b.y && vy < b.y + b.h;
            g.fill((int) b.x, (int) b.y, (int) (b.x + b.w), (int) (b.y + b.h), !b.enabled ? 0xFF2A2A30 : over ? 0xFF000000 | light(col) : 0xFF000000 | col);
            float k = Math.min(1F, (b.w - 6) / Math.max(1F, font.width(b.label)));
            g.pose().pushPose();
            g.pose().translate(b.x + b.w / 2, b.y + b.h / 2 - 4 * k, 0);
            g.pose().scale(k, k, 1F);
            g.drawCenteredString(font, b.label, 0, 0, !b.enabled ? 0x707078 : over ? 0x101010 : 0xFFFFFF);
            g.pose().popPose();
        }
        if (state == null) sc(g, "Loading...", PANEL_X + 8, VH - 74, 0.7F, 0x8A8A9A);
        g.pose().popPose();
        com.xenowarriors.client.menu.MenuInterrupt.warning(g, width, height);
    }

    /** The map from above: floor, walls, the plaza; the lanes this level uses with arrows at their gates. */
    private void drawMap(GuiGraphics g, DefenseMaps.Map m, int lanes, int x, int y, int size) {
        g.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF2A2A34);
        g.fill(x, y, x + size, y + size, 0xFF07070A);
        float c = size / (float) DefenseMaps.SIZE;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(c, c, 1F);
        for (int i = 0; i < DefenseMaps.SIZE; i++)
            for (int j = 0; j < DefenseMaps.SIZE; j++) {
                int dx = i - DefenseMaps.R, dz = j - DefenseMaps.R;
                int col = m.wall[i][j] ? 0xFF5A5A66 : m.open[i][j] ? (dx * dx + dz * dz <= 16 ? 0xFF6A5A90 : 0xFF2E3A2E) : 0;
                if (col != 0) g.fill(i, j, i + 1, j + 1, col);
            }
        for (int l = 0; l < m.lanes.size(); l++) {
            boolean used = l < lanes;
            List<DefenseMaps.P> pts = m.lanes.get(l);
            int lc = used ? 0xFFD04040 : 0xFF443030;
            for (int k = 0; k + 1 < pts.size(); k++) line(g, pts.get(k), pts.get(k + 1), lc);
            if (used) { DefenseMaps.P gt = pts.get(0); g.fill(gt.x() + DefenseMaps.R - 1, gt.z() + DefenseMaps.R - 1, gt.x() + DefenseMaps.R + 2, gt.z() + DefenseMaps.R + 2, 0xFFFF60FF); }
        }
        // the crystal
        g.fill(DefenseMaps.R - 1, DefenseMaps.R - 1, DefenseMaps.R + 2, DefenseMaps.R + 2, 0xFF60E0FF);
        g.pose().popPose();
    }

    private static void line(GuiGraphics g, DefenseMaps.P a, DefenseMaps.P b, int col) {
        int n = Math.max(Math.abs(b.x() - a.x()), Math.abs(b.z() - a.z()));
        for (int i = 0; i <= n; i++) {
            int px = Math.round(a.x() + (b.x() - a.x()) * (i / (float) Math.max(1, n))) + DefenseMaps.R;
            int pz = Math.round(a.z() + (b.z() - a.z()) * (i / (float) Math.max(1, n))) + DefenseMaps.R;
            g.fill(px, pz, px + 1, pz + 1, col);
        }
    }

    private void row(GuiGraphics g, int x, int y, int w, String label, String value, int vc) {
        sc(g, label, x, y + 1, 0.75F, 0xA0A0B0);
        sc(g, value, x + w - font.width(value) * 0.75F, y + 1, 0.75F, vc);
    }

    private static void box(GuiGraphics g, int x0, int y0, int x1, int y1, int c) {
        g.fill(x0, y0, x1, y0 + 1, c); g.fill(x0, y1 - 1, x1, y1, c);
        g.fill(x0, y0, x0 + 1, y1, c); g.fill(x1 - 1, y0, x1, y1, c);
    }

    private void sc(GuiGraphics g, String s, float x, float y, float k, int c) {
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(k, k, 1F);
        g.drawString(font, s, 0, 0, c, false);
        g.pose().popPose();
    }

    private void sc(GuiGraphics g, FormattedCharSequence s, float x, float y, float k, int c) {
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(k, k, 1F);
        g.drawString(font, s, 0, 0, c, false);
        g.pose().popPose();
    }

    private static int light(int c) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return ((r + (255 - r) * 45 / 100) << 16) | ((g + (255 - g) * 45 / 100) << 8) | (b + (255 - b) * 45 / 100);
    }

    private static int dark(int c) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return ((r * 30 / 100) << 16) | ((g * 30 / 100) << 8) | (b * 30 / 100);
    }
}
