package com.xenowarriors.client.bot;

import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.bot.PartyBots;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.party.PartyClient;
import com.xenowarriors.network.BotActionPacket;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.PartySyncPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * The party menu: everyone in the party, your bots' settings (mode, their menu), and adding bots. It's laid out for the
 * world's party limit (/xeno partylimit): a slot for everyone who can be in it, the empty ones with an "Add" button;
 * smaller rows for a big party, and two columns once one won't fit on the screen.
 */
public class PartyScreen extends Screen {
    private static final int GAP = 8;
    private int CW = 260, scroll, visible;
    private final List<PartySyncPacket.Member> rows = new ArrayList<>();
    private int slots, rowH, cols, perCol;
    private boolean compact;

    public PartyScreen() { super(Component.literal("Party")); }

    private int w() { return cols * CW + (cols - 1) * GAP; }
    private int x0() { return (width - w()) / 2; }
    private int head() { return compact ? 26 : 30; }
    private int h() { return head() + 10 + visible * rowH + 30; }
    private int y0() { return Math.max(10, (height - h()) / 2); }
    private int slotX(int i) { return x0() + (i / perCol) * (CW + GAP); }
    private int slotY(int i) { return y0() + head() + (i % perCol - scroll) * rowH; }
    private boolean shown(int i) { int r = i % perCol; return r >= scroll && r < scroll + visible; }

    private void layout() {
        slots = Math.max(Math.max(1, PartyClient.limit()), rows.size());
        compact = slots > 6;
        rowH = compact ? 18 : 26;
        cols = 1;
        CW = 260;
        perCol = slots;
        int room = height - 16 - (compact ? 26 : 30) - 40;                         // rows that fit on the screen
        if (slots * rowH > room) {                                              // two columns (narrower if need be)
            int cw = Math.min(260, (width - 16 - GAP) / 2);
            if (cw >= 190) { cols = 2; CW = cw; perCol = (slots + 1) / 2; }
        }
        visible = Math.max(1, Math.min(perCol, room / rowH));                   // and a scroll for the rest
        scroll = Math.max(0, Math.min(scroll, perCol - visible));
    }

    private PartyBotEntity myBot(PartySyncPacket.Member m) {
        if (!m.bot() || minecraft.level == null) return null;
        for (Entity e : minecraft.level.entitiesForRendering())
            if (e instanceof PartyBotEntity b && b.getUUID().equals(m.id()) && minecraft.player.getUUID().equals(b.ownerId())) return b;
        return null;
    }

    @Override
    protected void init() {
        rows.clear();
        rows.addAll(PartyClient.members());
        layout();
        int bh = compact ? 15 : 18, by = compact ? 1 : 2;
        for (int i = 0; i < slots; i++) {
            if (!shown(i)) continue;
            int x = slotX(i), y = slotY(i);
            if (i < rows.size()) {
                PartyBotEntity b = myBot(rows.get(i));
                if (b == null) continue;
                int id = b.getId();
                addRenderableWidget(com.xenowarriors.client.menu.Flat.builder(Component.literal(PartyBotEntity.MODES[b.mode()]), btn -> {
                    int next = (b.mode() + 1) % PartyBotEntity.MODES.length;
                    ModNetwork.sendToServer(new BotActionPacket(id, PartyBots.ACT_MODE, next));
                    btn.setMessage(Component.literal(PartyBotEntity.MODES[next]));
                }).bounds(x + CW - 118, y + by, 64, bh).build());
                addRenderableWidget(com.xenowarriors.client.menu.Flat.builder(Component.literal("Menu"), btn -> ModNetwork.sendToServer(new BotActionPacket(id, PartyBots.ACT_MENU, 0)))
                        .bounds(x + CW - 50, y + by, 44, bh).build());
            } else if (rows.size() > 0 || i == 0) {                                  // an empty slot: add a bot teammate into it
                addRenderableWidget(com.xenowarriors.client.menu.Flat.builder(Component.literal("+ Add bot"), b -> minecraft.player.connection.sendCommand("xeno bot"))
                        .bounds(x + CW - 70, y + by, 64, bh).build());
            }
        }
        int y = y0() + head() + visible * rowH, x = x0();
        addRenderableWidget(com.xenowarriors.client.menu.Flat.builder(Component.literal("Add bot teammates"), b -> { minecraft.player.connection.sendCommand("xeno bot"); })
                .bounds(x + 8, y + 6, 110, 20).build());
        addRenderableWidget(                                                     // the party's bag: DragonMineZ mission items, and what bots send for your requests
            com.xenowarriors.client.menu.Flat.builder(Component.literal("Mission Bag"), b -> minecraft.player.connection.sendCommand("xeno missionbag"))
                    .bounds(x + 122, y + 6, 66, 20).build());
        addRenderableWidget(com.xenowarriors.client.menu.Flat.builder(Component.literal("Done"), b -> onClose()).bounds(x + w() - 68, y + 6, 60, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        com.xenowarriors.client.menu.Flat.background(this, g);
        int x = x0(), y = y0(), h = h();
        g.fill(x - 2, y - 2, x + w() + 2, y + h + 2, 0xFF6CC4FF);
        g.fill(x, y, x + w(), y + h, 0xF0101018);
        g.drawString(font, "PARTY  (" + rows.size() + "/" + PartyClient.limit() + ")", x + 8, y + 10, 0xC8E1FF);
        if (rows.isEmpty() && !compact) g.drawString(font, "Just you. Invite people or add bot teammates.", x + 8, y + 20, 0x999999, false);
        if (visible < perCol) {
            String more = (scroll > 0 ? "▲ " : "") + "scroll for more" + (scroll + visible < perCol ? " ▼" : "");
            g.drawString(font, more, x + w() - 8 - font.width(more), y + 10, 0x7090A8, false);
        }
        for (int i = 0; i < slots; i++) {
            if (!shown(i)) continue;
            int sx = slotX(i), sy = slotY(i);
            if (i >= rows.size()) {
                g.fill(sx + 4, sy, sx + CW - 4, sy + rowH - 3, 0x18FFFFFF);
                g.drawString(font, "Empty slot", sx + 10, sy + (rowH - 3) / 2 - 4, 0x666A70, false);
                continue;
            }
            PartySyncPacket.Member m = rows.get(i);
            CharacterType t = CharacterType.values()[Math.max(0, Math.min(CharacterType.values().length - 1, m.type()))];
            g.fill(sx + 4, sy, sx + CW - 4, sy + rowH - 3, 0x40FFFFFF & (com.xenowarriors.client.ClientCharacterData.screenColor(t, m.id()) | 0xFF000000));
            String sub = (m.bot() ? "BOT • " : "") + t.getDisplayName().getString() + (m.knockedOut() ? " • DOWN" : "");
            if (compact) {                                                           // one line: name, then what they are
                String name = m.name() + (m.leader() ? " ★" : "");
                int room = CW - 130 - 6;
                if (font.width(name) > room) name = font.plainSubstrByWidth(name, room - font.width("…")) + "…";
                g.drawString(font, name, sx + 10, sy + 4, com.xenowarriors.client.ClientCharacterData.screenColor(t, m.id()));
                String small = font.plainSubstrByWidth(sub, Math.max(0, room - font.width(name) - 6));
                if (!small.isEmpty()) g.drawString(font, small, sx + 16 + font.width(name), sy + 4, m.knockedOut() ? 0xFF6060 : 0x888888, false);
            } else {
                g.drawString(font, m.name() + (m.leader() ? " ★" : ""), sx + 10, sy + 3, com.xenowarriors.client.ClientCharacterData.screenColor(t, m.id()));
                g.drawString(font, sub, sx + 10, sy + 13, m.knockedOut() ? 0xFF6060 : 0xAAAAAA, false);
            }
        }
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (visible >= perCol) return false;
        int s = Math.max(0, Math.min(perCol - visible, scroll - (int) Math.signum(delta)));
        if (s != scroll) { scroll = s; rebuildWidgets(); }
        return true;
    }

    @Override public boolean isPauseScreen() { return false; }
}
