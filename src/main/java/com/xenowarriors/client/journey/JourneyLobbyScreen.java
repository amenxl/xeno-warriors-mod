package com.xenowarriors.client.journey;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.journey.JourneyRules;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Journey setup: the difficulty, and each of you picks your 4 characters (8 when alone). */
public class JourneyLobbyScreen extends JourneyScreen {
    public JourneyLobbyScreen() { super("Journey"); }

    /** 0: the show's warriors, 1: your own created characters. */
    private int tab = startTab, page;
    /** (Tests) the tab a new lobby screen opens on. */
    public static int startTab;

    @Override
    public void onClose() {
        // backing out of the lobby (Esc) leaves it: it used to leave you in the lobby on the server, so the game
        // thought you were still on a Journey (no Tower, Defense or story missions until you came back and left)
        if (JourneyClient.active() && JourneyClient.phase() == 0) JourneyClient.act(5, 0, 0);
        super.onClose();
    }

    private void tabButton(GuiGraphics g, int x0, int y0, String label, int which) {
        boolean sel = tab == which;
        int x1 = x0 + 86, y1 = y0 + 11;
        boolean h = !sel && hover(x0, y0, x1, y1);
        g.fill(x0, y0, x1, y1, sel ? 0xF0183040 : h ? 0xF0202830 : 0xE0141820);
        box(g, x0, y0, x1, y1, sel ? 0xFF000000 | ACCENT : 0xFF2A3038);
        float k = Math.min(0.55F, 80F / font.width(label));
        sc(g, label, (x0 + x1) / 2F - font.width(label) * k / 2F, y0 + 3, k, sel ? 0xFFFFFF : 0x9AA8B8);
        if (!sel) area(x0, y0, x1, y1, () -> { tab = which; page = 0; });
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double d) { page = Math.max(0, page - (int) Math.signum(d)); return true; }

    @Override
    protected void draw(GuiGraphics g) {
        var st = JourneyClient.state;
        List<JourneyClient.Member> ms = JourneyClient.members();
        JourneyClient.Member me = JourneyClient.me(), mate = JourneyClient.partner();
        if (me == null) return;
        int cap = st.getInt("cap"), diff = st.getInt("diff"), stage = st.getInt("stage"), maxIdx = st.getInt("maxIdx"), max = maxIdx / JourneyRules.STAGES;
        boolean host = st.getBoolean("host");
        // header
        sc(g, "JOURNEY", 10, 8, 2.4F, 0xFFFFFF);
        sc(g, ms.size() == 1 ? "Solo: pick 8 characters (fewer Journey Coins)" : "Duo: you and " + mate.name() + " pick 4 each",
                10, 32, 0.6F, 0xA8B8C8);
        // difficulty
        sc(g, "DIFFICULTY - clear Stage 3 to open the next" + (host ? "" : " (the host picks)"), 196, 6, 0.55F, 0x8898A8);
        for (int i = 0; i < 5; i++) {
            int x0 = 196 + i * 40, y0 = 14, col = JourneyRules.DIFF_COLOR[i];
            boolean locked = i > max, sel = i == diff;
            g.fill(x0, y0, x0 + 38, y0 + 16, sel ? 0xFF000000 | (col & 0x3F3F3F) + 0x101010 : 0xE0141820);
            box(g, x0, y0, x0 + 38, y0 + 16, sel ? 0xFF000000 | col : locked ? 0xFF2A2A30 : 0xFF404A54);
            String n = JourneyRules.DIFF[i];
            float k = Math.min(0.75F, 34F / font.width(n));
            sc(g, n, x0 + 19 - font.width(n) * k / 2F, y0 + 3, k, locked ? 0x50505A : col);
            sc(g, locked ? "locked" : sel ? "selected" : "", x0 + 19 - font.width(locked ? "locked" : "selected") * 0.45F / 2F, y0 + 11, 0.45F, locked ? 0x60606A : 0xFFFFFF);
            if (host && !locked && !sel) { final int d = i; area(x0, y0, x0 + 38, y0 + 16, () -> JourneyClient.act(2, d, 0)); }
        }
        // stage (longer each time, pays more)
        for (int i = 0; i < JourneyRules.STAGES; i++) {
            int x0 = 196 + i * 67, y0 = 32, col = JourneyRules.DIFF_COLOR[diff];
            boolean locked = diff * JourneyRules.STAGES + i > maxIdx, sel = i == stage;
            g.fill(x0, y0, x0 + 65, y0 + 10, sel ? 0xFF000000 | (col & 0x3F3F3F) + 0x101010 : 0xE0141820);
            box(g, x0, y0, x0 + 65, y0 + 10, sel ? 0xFF000000 | col : locked ? 0xFF2A2A30 : 0xFF404A54);
            String n = "STAGE " + (i + 1) + "  " + (locked ? "locked" : JourneyRules.STAGE_ROWS[i] + " steps");
            sc(g, n, x0 + 32.5F - font.width(n) * 0.5F / 2F, y0 + 3, 0.5F, locked ? 0x50505A : sel ? 0xFFFFFF : col);
            if (host && !locked && !sel) { final int s = i; area(x0, y0, x0 + 65, y0 + 10, () -> JourneyClient.act(11, s, 0)); }
        }

        // the characters: the show's warriors, or your own created ones (a tab each, paged when there are more)
        List<Integer> avail = new ArrayList<>();
        List<net.minecraft.nbt.CompoundTag> mine = me.mineList();
        int warriors = 0;
        for (CharacterType t : CharacterType.PLAYABLE) if (t.season() <= st.getInt("season")) warriors++;
        if (tab == 0) { for (CharacterType t : CharacterType.PLAYABLE) if (t.season() <= st.getInt("season")) avail.add(t.ordinal()); }
        else for (var c : mine) avail.add(com.xenowarriors.journey.Journey.OWN + c.getInt("slot"));
        tabButton(g, 10, 44, "WARRIORS (" + warriors + ")", 0);
        tabButton(g, 100, 44, "YOUR CHARACTERS (" + mine.size() + ")", 1);
        int per = 9, rows = 2, cw = 40, ch = 46, perPage = per * rows;
        int pages = Math.max(1, (avail.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));
        if (pages > 1) {
            String pg = "Page " + (page + 1) + "/" + pages;
            sc(g, pg, VW - 64 - font.width(pg) * 0.55F / 2F, 47, 0.55F, 0xA8B8C8);
            button(g, VW - 104, 44, VW - 88, 55, "<", ACCENT, page > 0, () -> page--);
            button(g, VW - 26, 44, VW - 10, 55, ">", ACCENT, page < pages - 1, () -> page++);
        }
        int gx = (VW - per * (cw + 3)) / 2, gy = 58;
        if (avail.isEmpty() && tab == 1)
            sc(g, "You haven't made any characters yet - make one on the character select screen (Your own warriors).", 12, gy + 20, 0.6F, 0x8090A0);
        for (int i = page * perPage; i < Math.min(avail.size(), (page + 1) * perPage); i++) {
            int t = avail.get(i), j = i - page * perPage;
            int x = gx + (j % per) * (cw + 3), y = gy + (j / per) * (ch + 3);
            int mine0 = me.picks().indexOf(t);
            boolean theirs = mate != null && !JourneyClient.Member.isOwn(t) && mate.picks().contains(t);
            boolean angel = JourneyClient.Member.isOwn(t) && me.race(t) == com.xenowarriors.character.Race.ANGEL;
            boolean full = mine0 < 0 && !theirs && me.picks().size() >= cap;
            boolean blocked = theirs || angel;
            boolean h = hover(x, y, x + cw, y + ch) && !blocked;
            g.fill(x, y, x + cw, y + ch, mine0 >= 0 ? 0xF0183020 : theirs ? 0xF0141C30 : h ? 0xF0202830 : 0xF0141820);
            g.fill(x, y, x + cw, y + 2, 0xFF000000 | me.color(t));
            me.face(g, t, x + 7, y + 4, 26);
            if (blocked || full) g.fill(x + 7, y + 4, x + 33, y + 30, 0x90000000);
            String n = me.name(t);
            float k = Math.min(0.6F, (cw - 4F) / Math.max(1, font.width(n)));
            sc(g, n, x + cw / 2F - font.width(n) * k / 2F, y + 32, k, 0xE8E8F0);
            com.xenowarriors.character.Race rc = me.race(t);
            String race = angel ? "creative only" : rc.title;
            float rk = Math.min(0.42F, (cw - 2F) / Math.max(1, font.width(race)));
            sc(g, race, x + cw / 2F - font.width(race) * rk / 2F, y + 39, rk, angel ? 0x8A8A94 : rc.color);
            if (mine0 >= 0) { box(g, x, y, x + cw, y + ch, 0xFF5FD05F); g.fill(x + cw - 9, y + 3, x + cw - 2, y + 11, 0xFF5FD05F); sc(g, String.valueOf(mine0 + 1), x + cw - 7.5F, y + 3.5F, 0.7F, 0x102010); }
            else if (theirs) { box(g, x, y, x + cw, y + ch, 0xFF50A0FF); float nk = Math.min(0.45F, (cw - 4F) / Math.max(1, font.width(mate.name()))); sc(g, mate.name(), x + 2, y + 5, nk, 0x80C0FF); }
            else box(g, x, y, x + cw, y + ch, h ? 0xFF8A9AAA : 0xFF2A3038);
            if (!blocked && (mine0 >= 0 || !full)) area(x, y, x + cw, y + ch, () -> JourneyClient.act(1, t, 0));
        }

        // your team / partner's team
        int py = 156;
        int col = 0;
        for (JourneyClient.Member m : ms) {
            int x0 = ms.size() == 1 ? 10 : 10 + col * 190, x1 = ms.size() == 1 ? VW - 10 : x0 + 184;
            g.fill(x0, py, x1, py + 40, 0xE0101820);
            box(g, x0, py, x1, py + 40, m.ready() ? 0xFF5FD05F : 0xFF303A44);
            sc(g, (m.me() ? "YOU" : m.name()) + "  " + m.picks().size() + "/" + cap, x0 + 4, py + 3, 0.7F, m.me() ? 0x5FD05F : 0x50A0FF);
            sc(g, m.ready() ? "READY" : "picking...", x1 - 4 - font.width(m.ready() ? "READY" : "picking...") * 0.6F, py + 3, 0.6F, m.ready() ? 0x5FD05F : 0x8090A0);
            for (int i = 0; i < cap; i++) {
                int fx = x0 + 4 + i * 22, fy = py + 13;
                g.fill(fx, fy, fx + 20, fy + 20, 0xFF0A0E12);
                if (i < m.picks().size()) m.face(g, m.picks().get(i), fx + 1, fy + 1, 18);
                box(g, fx, fy, fx + 20, fy + 20, 0xFF2A3440);
            }
            col++;
        }
        if (ms.size() == 1) sc(g, "Want a partner? Party up with one player - they join from Main Menu > Journey.", 10, py + 43, 0.55F, 0x707A86);

        // buttons
        int by = 204;
        boolean full = me.picks().size() == cap;
        button(g, 10, by, 80, by + 16, "Leave", 0xA05050, true, () -> JourneyClient.act(5, 0, 0));
        if (ms.size() > 1 && !host) button(g, VW - 110, by, VW - 10, by + 16, me.ready() ? "Not ready" : "Ready", 0x5FD05F, full, () -> JourneyClient.act(3, 0, 0));
        if (host) {
            boolean ok = full;
            for (JourneyClient.Member m : ms) if (!m.me() && (!m.ready() || m.picks().size() != cap)) ok = false;
            button(g, VW - 120, by, VW - 10, by + 16, "START JOURNEY", JourneyRules.DIFF_COLOR[diff], ok, () -> JourneyClient.act(4, 0, 0));
            if (!ok) {
                String why = !full ? "Pick " + (cap - me.picks().size()) + " more" : "Waiting for " + (mate == null ? "" : mate.name()) + " to be ready";
                sc(g, why, VW - 124 - font.width(why) * 0.6F, by + 5, 0.6F, 0x8090A0);
            }
        }
    }
}
