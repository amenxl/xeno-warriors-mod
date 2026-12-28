package com.xenowarriors.client.story;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.network.StoryActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The Story menu (Main Menu > Story, /xeno story, or DragonMineZ's quest screen): the Season 1 storylines and their
 * missions, the next mission's Karma Level requirement, and buttons to start it, visit the storyline's hub (talk to
 * people, take side missions) or leave. Underneath: everyone you've met, your bond with them and whether you can play them.
 */
public class StoryScreen extends Screen {
    private final Screen parent;
    private String sel;

    public StoryScreen(Screen parent) { super(Component.literal("Story Mode")); this.parent = parent; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }

    public void refresh() { init(); }

    /** The season whose storylines are shown (Season 2's tab only once it's unlocked). */
    private int season = 1;
    /** The season tab's been set for this opening (to the storyline you're on). */
    private boolean seasonSet;

    /** (Tests) shows this season's tab with this storyline picked. */
    public void showForTest(int season, String path) { this.season = season; this.seasonSet = true; this.sel = path; init(); }

    private List<CompoundTag> paths() {
        List<CompoundTag> l = new ArrayList<>();
        for (Tag t : StoryClient.state.getList("paths", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            if (Math.max(1, c.getInt("season")) == season) l.add(c);
        }
        return l;
    }

    private CompoundTag path(String id) { for (CompoundTag p : paths()) if (p.getString("id").equals(id)) return p; return null; }

    /** The mode picked on the Mode button (-1: not looked at yet). */
    private int diffSel = -1;

    @Override
    protected void init() {
        clearWidgets();
        CompoundTag st = StoryClient.state;
        String cur = st.getString("cur");
        if (!seasonSet && !cur.isEmpty()) {                                         // (opened: on the tab of the storyline you're on - Season 2, SP Recarnet)
            seasonSet = true;
            for (Tag t : st.getList("paths", Tag.TAG_COMPOUND))
                if (((CompoundTag) t).getString("id").equals(cur)) season = Math.max(1, ((CompoundTag) t).getInt("season"));
        }
        if (!st.getBoolean("s2") || (season >= 3 && !hasSeason(season))) season = 1;
        if (sel == null || path(sel) == null) sel = !cur.isEmpty() && path(cur) != null ? cur : paths().isEmpty() ? null : paths().get(0).getString("id");
        if (st.getBoolean("s2") && st.getBoolean("active")) {                       // the season tabs
            int tabs = tabCount();
            for (int sn = 1; sn <= tabs; sn++) {
                final int k = sn;
                int tx = tabX(), step = tabStep();                                  // (never over the title on a narrow window)
                addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xC08A1C, Component.literal((season == k ? "▶ " : "") + (narrow() && k >= 3 ? k == 3 ? "SP" : "FF" : tabName(k))), b -> { season = k; sel = null; init(); })
                        .tooltip(k < 3 ? null : net.minecraft.client.gui.components.Tooltip.create(Component.literal(k == 3 ? "Sky Patrol Recarnet" : "Freedom Fighters Recarnet")))
                        .bounds(tx + (k - 1) * step, 5, step - 4, 18).build());
            }
        }
        int bx = width - 132, by = height - 30;
        {                                                                           // Bonus Missions: any time, story mode on or off (in the footer's left corner - right of the Karma Level when that's there)
            int bxl = LIST_X + (karmaLow() ? font.width(karmaText()) + 18 : 0);                               // (as render() places it)
            int footRoom = (st.getBoolean("active") ? bx - 126 : bx - 120) - 6 - bxl;
            boolean epsToo = footRoom >= 126;                                    // (room for both; the Episodes are in the main menu too)
            if (epsToo) {
                int ew = Math.min(80, (footRoom - 4) / 2);
                addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xC08A1C, Component.literal("Episodes"), b -> minecraft.setScreen(new EpisodesScreen(this)))
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("A short story of their own for each character")))
                        .bounds(bxl + Math.min(110, footRoom - ew - 4) + 4, by, ew, 20).build());
                footRoom -= ew + 4;
            }
            int bonusW = Math.max(60, Math.min(110, footRoom));   // (never into the buttons on the right)
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xC08A1C, Component.literal(bonusW < font.width("Bonus Missions") + 6 ? "Bonus" : "Bonus Missions"), b -> minecraft.setScreen(new BonusQuestScreen(this)))
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("200 optional missions to grind Money and XP - random enemies, bosses and Parallel versions of characters. They need high Karma Levels.")))
                    .bounds(bxl, by, bonusW, 20).build());
        }
        if (!st.getBoolean("active")) {
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xC08A1C, Component.literal("Start Story Mode"), b -> StoryClient.act(StoryActionPacket.START, "", 0)).bounds(bx - 120, by, 240, 20).build());
            return;
        }
        boolean inRun = st.contains("obj");
        int dMax = st.getInt("diffMax"), dNow = st.getInt("diff");
        if (dMax > 0 && !inRun) {                                                   // the Season 1 story beaten: harder modes
            if (diffSel < 0 || diffSel > dMax) diffSel = dNow;
            String[] names = com.xenowarriors.story.Story.DIFFS;
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xC08A1C, Component.literal((narrow() && diffSel != dNow ? "" : "Mode: ") + names[diffSel] + (diffSel == dNow ? " ✔" : "")), b -> { diffSel = (diffSel + 1) % (dMax + 1); init(); })
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Beat the Season 1 story on a mode to unlock the next: Normal, Hard, Very Hard, then Xeno (a big jump)")))
                    .bounds(width - 12 - modeW(), 5, narrow() && diffSel != dNow ? modeW() / 2 - 2 : modeW(), 18).build());
            if (diffSel != dNow)
                addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xC08A1C, Component.literal(narrow() ? "Restart" : "Restart on " + names[diffSel]), b -> { StoryClient.act(StoryActionPacket.DIFF, "", diffSel); })
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("The storylines start over on this mode - who you've met, your bonds and characters stay")))
                        .bounds(narrow() ? width - 12 - modeW() / 2 + 2 : width - 258, 5, narrow() ? modeW() / 2 - 2 : 122, 18).build());
        }
        if (inRun) {
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xC08A1C, Component.literal(st.getBoolean("inHub") ? "Leave" : "Leave mission"), b -> StoryClient.act(StoryActionPacket.QUIT, "", 0)).bounds(bx, by, 120, 20).build());
            if (st.getBoolean("host") && !st.getBoolean("inHub"))
                addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xC08A1C, Component.literal("Resume scene"), b -> { StoryClient.act(StoryActionPacket.BEGIN, "", 0); onClose(); }).bounds(bx - 126, by, 120, 20).build());
            return;
        }
        CompoundTag p = sel == null ? null : path(sel);
        if (p != null && p.getInt("status") == 1)
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xC08A1C, Component.literal("Begin this storyline"), b -> StoryClient.act(StoryActionPacket.PICK, sel, 0)).bounds(bx - 126, by, 246, 20).build());
        if (p != null && p.getInt("status") == 2) {
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xC08A1C, Component.literal("Start mission"), b -> { StoryClient.act(StoryActionPacket.BEGIN, "", 0); onClose(); }).bounds(bx, by, 120, 20).build());
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xC08A1C, Component.literal("Visit (talk / sides)"), b -> { StoryClient.act(StoryActionPacket.HUB, sel, 0); onClose(); }).bounds(bx - 126, by, 120, 20).build());
        }
        if (p != null && p.getInt("status") == 3)                              // (a storyline you've finished: its people still have side missions)
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(() -> 0xC08A1C, Component.literal("Visit (talk / sides)"), b -> { StoryClient.act(StoryActionPacket.HUB, sel, 0); onClose(); }).bounds(bx, by, 120, 20).build());
    }

    // ------------------------------------------------------------------ looks

    private static final int CARD_W = 160, LIST_X = 12, LIST_Y = 34;
    private static final String TITLE = "STORY MODE - SEASON ";
    /** Tab 3 is Sky Patrol Recarnet, tab 4 Freedom Fighters Recarnet - each a season of its own. */
    static String tabName(int k) { return k == 3 ? "SP Recarnet" : k == 4 ? "FF Recarnet" : "Season " + k; }
    /** A small window (or a big GUI scale): the header and footer hold more than fits at full length. */
    private boolean narrow() { return width < 560; }
    private boolean tabsShown() { return StoryClient.state.getBoolean("s2") && StoryClient.state.getBoolean("active"); }
    /** The Mode button's there (the Season 1 story beaten, not in a mission). */
    private boolean modeShown() { return StoryClient.state.getInt("diffMax") > 0 && StoryClient.state.getBoolean("active") && !StoryClient.state.contains("obj"); }
    private int modeW() { return narrow() ? 108 : 120; }
    private String karmaText() { return (narrow() && karmaLow() ? "KL " : "Karma Level ") + com.xenowarriors.karma.KarmaLevel.fmt(StoryClient.state.getLong("karma")); }
    /** Your Karma Level goes in the footer's left corner (the header has no room for it). */
    private boolean karmaLow() {
        int w = font.width("Karma Level " + com.xenowarriors.karma.KarmaLevel.fmt(StoryClient.state.getLong("karma"))) + 12;
        int tabsEnd = tabsShown() ? tabX() + tabCount() * tabStep() - 4 : 12 + font.width(title());
        return modeShown() || width - 12 - w <= tabsEnd + 6;
    }
    private String title() {
        if (narrow() && tabsShown()) return "STORY MODE";                         // (the tabs say which season)
        if (season == 4) return width < 560 ? "STORY MODE - FF RECARNET" : "STORY MODE - FREEDOM FIGHTERS RECARNET";   // (short on a narrow window: room for the tabs)
        return season == 3 ? "STORY MODE - SKY PATROL RECARNET" : TITLE + season;
    }
    /** Where the season tabs start: centred-ish, never over the title. */
    private int tabX() {
        int least = 12 + font.width(title()) + 10;
        return narrow() ? least : Math.max(width / 2 - 64 - (tabCount() - 2) * 40, least);
    }
    /** Each tab's room (66 normally; narrower on a narrow window so they all fit). */
    private int tabStep() { return Math.max(46, Math.min(66, (width - 6 - (modeShown() ? modeW() + 8 : 0) - tabX()) / tabCount())); }
    /** How many season tabs there are (Season 1, 2, then the spin-offs that are in). */
    private static int tabCount() { return hasSeason(4) ? 4 : hasSeason(3) ? 3 : 2; }
    private static boolean hasSeason(int k) {
        for (Tag t : StoryClient.state.getList("paths", Tag.TAG_COMPOUND)) if (((CompoundTag) t).getInt("season") == k) return true;
        return false;
    }
    /** A card's height: a little shorter when the season has a lot of storylines. */
    /** A storyline card's height: 30, smaller when they'd run into the footer (small windows). */
    private int cardH() {
        int n = Math.max(1, paths().size());
        int fit = (height - 36 - LIST_Y) / n - 4;
        return Math.max(22, Math.min(paths().size() > 6 ? 27 : 30, fit));
    }

    /** Between the cards: less when even the smallest ones would run into the footer. */
    private int gap() { return LIST_Y + paths().size() * (cardH() + 4) > height - 32 ? 2 : 4; }

    /** Who each storyline is about (the face on its card). */
    private static String face(String path) {
        return switch (path) { case "rhalix" -> "rhalix"; case "mikiko" -> "mikiko"; case "sr" -> "senju"; case "gov" -> "kyle"; case "finale" -> "ultima";
            case "past" -> "yuri"; case "s2_xeno" -> "mikiko"; case "s2_sp" -> "max"; case "s2_fall" -> "ultima"; case "s2_royals" -> "kyrie";
            case "s2_blade" -> "kaeru"; case "s2_demons" -> "zack"; case "s2_finale" -> "rhalix"; case "s2_spr" -> "sam"; case "s2_ffr" -> "mikiko"; default -> "mikiko"; };
    }

    private static int pathColor(String path) {
        return switch (path) { case "rhalix" -> 0xA02CD2; case "mikiko" -> 0xE8801A; case "sr" -> 0xC03030; case "gov" -> 0x6A3AC8; case "finale" -> 0x1FE07A;
            case "past" -> 0x40B060; case "s2_xeno" -> 0xE8801A; case "s2_sp" -> 0x5AA0E0; case "s2_fall" -> 0x30C070; case "s2_royals" -> 0xD040A0;
            case "s2_blade" -> 0xF0A040; case "s2_demons" -> 0x8040C0; case "s2_finale" -> 0xA02CD2; case "s2_spr" -> 0x4FA8F0; case "s2_ffr" -> 0xE04A2A; default -> 0xE8B030; };
    }

    /** The storyline's banner (textures/gui/story/<path>.png: the user's art of Rhalix / Mikiko, the characters' portraits and their groups' logos). */
    private static net.minecraft.resources.ResourceLocation banner(String path) {
        String k = path == null ? "finale" : path;                                       // (every storyline has its own, Season 2's and the flashbacks too)
        return com.xenowarriors.XenoWarriors.id("textures/gui/story/" + k + ".png");
    }

    private static net.minecraft.resources.ResourceLocation portrait(String who) {
        return com.xenowarriors.XenoWarriors.id("textures/gui/hud/portrait_" + who + "_normal.png");
    }

    // ---- who can play the next mission: their faces under it; click one to play them for it

    private record Chip(String id, int x, int y, boolean ok, boolean on) {}
    private final List<Chip> chips = new ArrayList<>();
    private Component whoTip;
    private static final int CHIP = 16, CHIP_GAP = 3;

    private static String whoLabel(CompoundTag who) {
        return switch (who.getString("mode")) { case "solo" -> "Only: "; case "as" -> "Played as: "; case "any" -> "Anyone can play it (Hard) - its people: "; default -> "Who can play it: "; };
    }

    private int whoCount(CompoundTag who) { return who.getList("list", Tag.TAG_COMPOUND).size() + (who.getBoolean("you") ? 1 : 0); }

    private int whoHeight(CompoundTag who, int room) {
        if (who.isEmpty()) return 0;
        int per = Math.max(1, (room - font.width(whoLabel(who))) / (CHIP + CHIP_GAP));
        return ((whoCount(who) + per - 1) / per) * (CHIP + CHIP_GAP) + 4;
    }

    /** The row of faces: gold frame = playing them now, dimmed = can't pick them yet (the tooltip says why). Returns the y under it. */
    private int whoRow(GuiGraphics g, CompoundTag who, int x, int y, int room, int mx, int my) {
        chips.clear();
        if (who.isEmpty()) return y;
        String label = whoLabel(who);
        g.drawString(font, label, x, y + 4, 0xFFB8C0D0, false);
        int x0 = x + font.width(label), cx = x0, cy = y, lineEnd = x + room;
        List<CompoundTag> list = new ArrayList<>();
        for (Tag t : who.getList("list", Tag.TAG_COMPOUND)) list.add((CompoundTag) t);
        if (who.getBoolean("you")) { CompoundTag u = new CompoundTag(); u.putString("id", "you"); u.putBoolean("on", who.getBoolean("onYou")); u.putString("why", ""); list.add(u); }
        boolean as = "as".equals(who.getString("mode"));
        Component tip = null;
        for (CompoundTag c : list) {
            if (cx + CHIP > lineEnd && cx > x0) { cx = x0; cy += CHIP + CHIP_GAP; }
            String id = c.getString("id");
            boolean on = c.getBoolean("on"), ok = c.getString("why").isEmpty();
            g.fill(cx - 1, cy - 1, cx + CHIP + 1, cy + CHIP + 1, on ? 0xFFFFD24A : ok ? 0xFF4A5068 : 0xFF2A2A34);
            if (id.equals("you")) {
                if (minecraft.player != null) net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, minecraft.player.getSkinTextureLocation(), cx, cy, CHIP);
            } else if (!CharacterType.byId(id).kid()) g.blit(portrait(id), cx, cy, CHIP, CHIP, 0, 0, 128, 128, 128, 128);
            else com.xenowarriors.client.journey.JourneyScreen.face(g, CharacterType.byId(id), cx, cy, CHIP);     // (no drawn portrait: their live face)
            if (!ok && !on) g.fill(cx, cy, cx + CHIP, cy + CHIP, 0xA0101018);
            boolean hov = mx >= cx - 1 && mx < cx + CHIP + 1 && my >= cy - 1 && my < cy + CHIP + 1;
            if (hov && ok && !on && !as) g.fill(cx, cy, cx + CHIP, cy + CHIP, 0x40FFFFFF);
            if (hov) {
                String name = id.equals("you") ? "Your own characters" : CharacterType.byId(id).getDisplayName().getString();
                String line = on ? "Playing them now" : as ? "This part of the story is theirs - you're switched to them when it starts"
                        : id.equals("you") ? "Click to pick one of yours" : ok ? (c.contains("busy") ? "Busy (" + c.getString("busy") + ") - click to play them for this mission anyway; you switch back after and they go back to it" : "Click to play them for this mission") : c.getString("why");
                tip = Component.literal(name + "\n").withStyle(net.minecraft.ChatFormatting.YELLOW).append(Component.literal(line).withStyle(ok || on ? net.minecraft.ChatFormatting.GRAY : net.minecraft.ChatFormatting.RED));
            }
            chips.add(new Chip(id, cx, cy, ok && !as, on));
            cx += CHIP + CHIP_GAP;
        }
        whoTip = tip;                                                            // (drawn last, over the buttons)
        return cy + CHIP + CHIP_GAP + 4;
    }

    /** (Tests) the faces shown for the next mission. */
    public List<String> whoForTest() { List<String> l = new ArrayList<>(); for (Chip c : chips) l.add(c.id()); return l; }

    /** (Tests) clicks a face. */
    public void pickForTest(String id) { for (Chip c : chips) if (c.id().equals(id)) pickChip(c); }

    private void pickChip(Chip c) {
        if (c.on() || !c.ok()) return;
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1F));
        if (c.id().equals("you")) { minecraft.setScreen(new com.xenowarriors.client.you.YouSlotsScreen()); return; }
        StoryClient.act(StoryActionPacket.PLAY_AS, c.id(), 0);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Chip c : chips) if (mx >= c.x() - 1 && mx < c.x() + CHIP + 1 && my >= c.y() - 1 && my < c.y() + CHIP + 1) { pickChip(c); return true; }
        int y = LIST_Y;
        for (CompoundTag p : paths()) {
            if (mx >= LIST_X && mx < LIST_X + CARD_W && my >= y && my < y + cardH()) {
                sel = p.getString("id");
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1F));
                init();
                return true;
            }
            y += cardH() + gap();
        }
        return super.mouseClicked(mx, my, button);
    }

    private void cards(GuiGraphics g, int mx, int my) {
        int y = LIST_Y;
        for (CompoundTag p : paths()) {
            String id = p.getString("id");
            int status = p.getInt("status"), col = pathColor(id);
            boolean on = id.equals(sel), over = mx >= LIST_X && mx < LIST_X + CARD_W && my >= y && my < y + cardH();
            g.fill(LIST_X, y, LIST_X + CARD_W, y + cardH(), on ? 0xE0000000 | dim(col, 0.45F) : over ? 0xD0282834 : 0xC0181820);
            g.fill(LIST_X, y, LIST_X + 3, y + cardH(), status == 0 ? 0xFF555560 : 0xFF000000 | col);
            if (on) outline(g, LIST_X, y, LIST_X + CARD_W, y + cardH(), 0xFF000000 | col);
            int ps = Math.min(24, cardH() - 4), py = y + (cardH() - ps) / 2;
            g.blit(portrait(face(id)), LIST_X + 6, py, ps, ps, 0, 0, 128, 128, 128, 128);
            if (status == 0) g.fill(LIST_X + 6, py, LIST_X + 6 + ps, py + ps, 0xA0101014);
            String t = p.getString("title");
            int tw = font.width(t), room = CARD_W - 40, tc = status == 0 ? 0xFF8A8A94 : 0xFFFFFFFF;
            int ty = cardH() < 27 ? y + 3 : y + 5;
            if (tw <= room) g.drawString(font, t, LIST_X + 34, ty, tc, false);
            else {                                                                        // a long name: smaller, so it fits whole
                float sc = Math.max(0.7F, room / (float) tw);
                if (tw * sc > room) t = font.plainSubstrByWidth(t, (int) (room / sc));
                g.pose().pushPose(); g.pose().translate(LIST_X + 34, ty + 1, 0); g.pose().scale(sc, sc, 1F);
                g.drawString(font, t, 0, 0, tc, false); g.pose().popPose();
            }
            var ms = p.getList("missions", Tag.TAG_COMPOUND);
            int done = 0; for (int i = 0; i < ms.size(); i++) if (ms.getCompound(i).getBoolean("done")) done++;
            String sub = status == 3 ? "Complete" : status == 2 ? "Playing - " + done + "/" + ms.size() : status == 1 ? "Available" : "Locked";
            g.drawString(font, sub, LIST_X + 34, y + cardH() - 11, status == 3 ? 0xFF88CC88 : status == 2 ? 0xFFFFE080 : status == 1 ? 0xFF9ACCFF : 0xFFAA6666, false);
            y += cardH() + gap();
        }
    }

    private static int dim(int c, float f) {
        return ((int) (((c >> 16) & 255) * f) << 16) | ((int) (((c >> 8) & 255) * f) << 8) | (int) ((c & 255) * f);
    }

    private static void outline(GuiGraphics g, int x0, int y0, int x1, int y1, int c) {
        g.fill(x0, y0, x1, y0 + 1, c); g.fill(x0, y1 - 1, x1, y1, c); g.fill(x0, y0, x0 + 1, y1, c); g.fill(x1 - 1, y0, x1, y1, c);
    }

    /** The banner of a storyline, as wide as the right column allows (2:1); returns its bottom. */
    private int bannerAt(GuiGraphics g, String path, int x, int y, String title, String sub, int col) {
        return bannerAt(g, path, x, y, title, sub, col, Integer.MAX_VALUE);
    }

    /** As above, but no taller than {@code maxH} (it's cropped top and bottom, not squashed). */
    private int bannerAt(GuiGraphics g, String path, int x, int y, String title, String sub, int col, int maxH) {
        int w = Math.min(width - x - 12, 340), h = Math.max(48, Math.min(w / 2, maxH));
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF000000 | col);
        int vh = Math.min(256, Math.round(512F * h / w)), v0 = Math.round((256 - vh) * 0.3F);   // (cropped a little above the middle: that's where the faces are)
        g.blit(banner(path), x, y, w, h, 0, v0, 512, vh, 512, 256);
        g.fillGradient(x, y + h - 30, x + w, y + h, 0x00000000, 0xC0000000);
        g.drawString(font, title, x + 8, y + h - 22, 0xFFFFFFFF, true);
        if (sub != null) g.drawString(font, sub, x + 8, y + h - 11, 0xFFD8D8E0, false);
        return y + h;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        chips.clear();
        whoTip = null;
        // a solid backdrop (the world and the HUD used to show through, under the mission list), a header bar
        g.fillGradient(0, 0, width, height, 0xF4141420, 0xF80A0A12);
        g.fillGradient(0, 0, width, 28, 0xFF1C1C2A, 0xFF121220);
        g.fill(0, 28, width, 29, 0xFF000000 | 0xE8B030);
        CompoundTag st = StoryClient.state;
        g.drawString(font, title(), 12, 10, 0xFFE8B030, true);
        // your Karma Level: in the header's right end - or, where the Mode buttons are, in the footer's left corner
        String kl = karmaText();
        int klw = font.width(kl) + 12, kx, ky;
        if (!karmaLow()) { kx = width - 12 - klw; ky = 6; }
        else { kx = LIST_X; ky = height - 28; }
        g.fill(kx, ky, kx + klw, ky + 16, 0xC0283048); outline(g, kx, ky, kx + klw, ky + 16, 0xFF4A5A88);
        g.drawString(font, kl, kx + 6, ky + 4, 0xFFB0C8FF, false);
        cards(g, mx, my);
        if (!st.getBoolean("active")) {
            int y = bannerAt(g, "finale", 180, 34, "Season 1: the Xeno Warriors' story", "Rhalix and Mikiko - and you", 0xE8B030) + 8;
            // wrapped to the room there is, and a little smaller if it has to be - it ran off the right side and under
            // the Start button on smaller windows
            Component about = Component.literal("Play the Season 1 story with your own character. Every character gets locked except yours. "
                    + "Meet people to call them as bots; grow your bond with them (40, or 75 for Rhalix, Mikiko, Senju and Kyle) - or finish "
                    + "their storyline - to play them. Rhalix's or Mikiko's story first, then the other, then the Sky Rebellion and the "
                    + "Government, then the finale. Parties of up to 4: the party leader's story is the one you all play.");
            int room = Math.max(80, width - 180 - 12), stop = height - 36;
            float k = 1F;
            var lines = font.split(about, room);
            while (k > 0.55F && y + lines.size() * 11 * k > stop) { k -= 0.05F; lines = font.split(about, (int) (room / k)); }
            g.pose().pushPose();
            g.pose().translate(180, y, 0);
            g.pose().scale(k, k, 1F);
            int ly = 0;
            for (var line : lines) { g.drawString(font, line, 0, ly, 0xFFD8D8E0, false); ly += 11; }
            g.pose().popPose();
            super.render(g, mx, my, pt);
            return;
        }
        // the selected storyline's missions
        CompoundTag p = sel == null ? null : path(sel);
        int x = 184, y = 34;
        if (p != null) {
            int status = p.getInt("status");
            String stt = status == 3 ? "Complete" : status == 2 ? "Playing" : status == 1 ? "Available - begin it below" : "Locked - finish the earlier storylines";
            int cur = st.getInt("mi");
            var ms = p.getList("missions", Tag.TAG_COMPOUND);
            // everything has to stay above the buttons (and the objective lines over them)
            int limit = height - 36 - (st.contains("obj") ? 14 : 0) - (st.contains("sideObj") ? 12 : 0);
            int descN = status == 2 && cur < ms.size() ? font.split(Component.literal(ms.getCompound(cur).getString("desc")), width - x - 16).size() : 0;
            int whoH = status == 2 ? whoHeight(st.getCompound("who"), width - x - 28) : 0;   // (who can play the next mission)
            int need = 24 + ms.size() * 11 + (status == 2 ? descN * 10 + 12 + whoH : 0);
            y = bannerAt(g, sel, x, y, p.getString("title"), stt, pathColor(sel), limit - y - need) + 6;
            int nDone = 0; for (int i = 0; i < ms.size(); i++) if (ms.getCompound(i).getBoolean("done")) nDone++;
            int bw = Math.min(width - x - 12, 340);                                       // progress
            g.fill(x, y, x + bw, y + 5, 0xFF26262E);
            g.fill(x, y, x + Math.round(bw * (ms.isEmpty() ? 0F : nDone / (float) ms.size())), y + 5, 0xFF000000 | pathColor(sel));
            g.drawString(font, nDone + "/" + ms.size() + " missions", x + bw - font.width(nDone + "/" + ms.size() + " missions"), y + 7, 0xFF9098A8, false);
            y += 18;
            // still too many to show? start a little before the current one, and say how many are hidden
            int rows = Math.max(1, (limit - y - (status == 2 ? descN * 10 + 12 + whoH : 0)) / 11);
            int first = ms.size() <= rows ? 0 : Math.max(0, Math.min(status == 2 ? cur - 1 : 0, ms.size() - rows + 1));
            if (first > 0) { g.drawString(font, "  ... " + first + " earlier", x, y, 0xFF6A7080, false); y += 11; rows--; }
            for (int i = first; i < ms.size(); i++) {
                if (i - first >= rows - 1 && i < ms.size() - 1 && y + 22 > limit) {
                    g.drawString(font, "  ... " + (ms.size() - i) + " more", x, y, 0xFF6A7080, false); break;
                }
                CompoundTag m = ms.getCompound(i);
                boolean done = m.getBoolean("done"), now = status == 2 && i == cur;
                int c = done ? 0xFF70B070 : now ? 0xFFFFE080 : 0xFF9098A8;
                // a row: its mark, the title (cut to fit), an "extra" tag, and the Karma Level it needs at the right
                int rw = Math.min(width - x - 12, 340);
                g.fill(x - 2, y - 1, x + rw, y + 10, now ? 0x60000000 | dim(pathColor(sel), 0.6F) : (i & 1) == 0 ? 0x30FFFFFF : 0x18FFFFFF);
                String klS = "KL " + com.xenowarriors.karma.KarmaLevel.fmt(m.getInt("karma"));
                int klW = font.width(klS);
                g.drawString(font, klS, x + rw - klW - 4, y + 1, done ? 0xFF5A8A5A : now ? 0xFFFFE080 : 0xFF7A8090, false);
                g.drawString(font, done ? "✔" : now ? "▶" : "•", x + 1, y + 1, c, false);
                String tag = m.getBoolean("extra") ? "extra" : null;
                int tagW = tag == null ? 0 : font.width(tag) + 6;
                int room = rw - 14 - klW - 10 - tagW;
                String title = font.width(m.getString("title")) > room ? font.plainSubstrByWidth(m.getString("title"), Math.max(10, room - font.width("..."))) + "..." : m.getString("title");
                g.drawString(font, title, x + 12, y + 1, c, false);
                if (tag != null) {
                    int tx = x + 12 + font.width(title) + 4;
                    g.fill(tx, y, tx + tagW, y + 9, 0x80405070);
                    g.drawString(font, tag, tx + 3, y + 1, 0xFFA0C0E0, false);
                }
                y += 11;
                if (now) {
                    for (var w : font.split(Component.literal(m.getString("desc")), width - x - 16)) { g.drawString(font, w, x + 12, y, 0xFFC0C0D0, false); y += 10; }
                    boolean ok = st.getLong("karma") >= m.getInt("karma");
                    g.drawString(font, ok ? "Ready (Karma Level " + com.xenowarriors.karma.KarmaLevel.fmt(m.getInt("karma")) + " needed)" : "Needs Karma Level " + com.xenowarriors.karma.KarmaLevel.fmt(m.getInt("karma")) + " - train up!", x + 12, y, ok ? 0xFF88DD88 : 0xFFE06060, false);
                    y += 12;
                    if (m.contains("foeLv")) {                                    // (the enemies' average level: a level to aim for)
                        int fl = m.getInt("foeLv");
                        String foes = "Enemies: about Lv " + fl + " (Karma Level ~" + com.xenowarriors.karma.KarmaLevel.fmt(Math.round(com.xenowarriors.karma.KarmaLevel.curve(fl))) + ") - recommended Lv " + fl + "+";
                        if (font.width(foes) > width - x - 24) foes = "Enemies: about Lv " + fl + " - recommended Lv " + fl + "+";   // (a small window: it ran off the side)
                        g.drawString(font, foes,
                                x + 12, y, 0xFFE0C070, false);
                        y += 12;
                    }
                    if (st.contains("who")) y = whoRow(g, st.getCompound("who"), x + 12, y, width - x - 28, mx, my);
                }
            }
        }
        if (st.contains("obj")) g.drawString(font, "Now: " + st.getString("obj"), x, height - 52, 0xFFFFE080, true);
        if (st.contains("sideObj")) g.drawString(font, st.getString("sideObj"), x, height - 64, 0xFF80D0FF, true);
        // who you've met
        int gy = LIST_Y + paths().size() * (cardH() + gap()) + 8, gx = LIST_X, n = 0;
        boolean room = gy + 12 + 16 <= height - 34;                                          // (a season with a lot of storylines leaves none on a small window)
        if (room) g.drawString(font, "People you've met", gx, gy, 0xFFE8B030, false);
        gy += 12;
        if (room) for (Tag tt : st.getList("chars", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) tt;
            if (!c.getBoolean("met")) continue;
            CharacterType t = CharacterType.byId(c.getString("id"));
            int cx = gx + (n % 2) * 82, cy = gy + (n / 2) * 20;
            if (cy + 16 > height - 32) break;                                                    // (never into the footer)
            if (com.xenowarriors.client.HudFaces.hasArt(t)) g.blit(portrait(t.getId()), cx, cy, 16, 16, 0, 0, 128, 128, 128, 128);
            else com.xenowarriors.client.journey.JourneyScreen.face(g, t, cx, cy, 16);
            boolean play = c.getBoolean("play");
            g.drawString(font, font.plainSubstrByWidth(t.getDisplayName().getString(), 58), cx + 19, cy, play ? 0xFF88DD88 : 0xFFD0D0D8, false);
            int need = Math.max(1, c.getInt("need"));
            g.fill(cx + 19, cy + 11, cx + 77, cy + 14, 0xFF26262E);                          // bond toward playing them
            g.fill(cx + 19, cy + 11, cx + 19 + Math.round(58 * (play ? 1F : Math.min(1F, c.getInt("bond") / (float) need))), cy + 14, play ? 0xFF60C060 : 0xFF000000 | (t.getColor() & 0xFFFFFF));
            if (mx >= cx && mx < cx + 78 && my >= cy && my < cy + 16)
                g.renderTooltip(font, Component.literal(t.getDisplayName().getString() + (play ? " - playable" : " - bond " + c.getInt("bond") + "/" + need + " to play")), mx, my);
            n++;
        }
        if (room && n == 0) g.drawString(font, "Nobody yet - start a storyline.", gx, gy, 0xFF9098A8, false);
        super.render(g, mx, my, pt);
        if (whoTip != null) g.renderTooltip(font, font.split(whoTip, 220), mx, my);
    }
}
