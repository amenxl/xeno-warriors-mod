package com.xenowarriors.client.story;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.PlayerCharacter;
import com.xenowarriors.client.journey.JourneyScreen;
import com.xenowarriors.karma.KarmaLevel;
import com.xenowarriors.network.StoryActionPacket;
import com.xenowarriors.story.BonusQuests;
import com.xenowarriors.story.BonusSends;
import com.xenowarriors.you.YouSlot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.*;

/**
 * Sending characters on a bonus mission (story.BonusSends): everyone who could go as cards - the strongest first - with
 * their level and Karma Level; pick up to five and the bar at the bottom shows their chance of winning.
 */
public class BonusSendScreen extends Screen {
    private static final int CW = 70, CH = 66, GAP = 5, TOP = 38, FOOT = 62;
    private final Screen parent;
    private final int n;
    private final LinkedHashSet<String> picked = new LinkedHashSet<>();
    private final List<Card> cards = new ArrayList<>();
    private Button send;
    private int cols, scroll;
    private float shown;

    private record Card(String key, String name, int lv, long kl, String why, boolean with, int suit, YouSlot you) {}

    public BonusSendScreen(Screen parent, int n) { super(Component.literal("Send characters")); this.parent = parent; this.n = n; load(); }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }

    /** The server's list changed (someone came back, went busy...). */
    public void refresh() { load(); init(); }

    private void load() {
        cards.clear();
        for (Tag x : StoryClient.state.getList("sendWho", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            cards.add(new Card(c.getString("k"), c.getString("name"), c.getInt("lv"), c.getLong("kl"), c.getString("why"), c.getBoolean("with"), c.getInt("suit"), c.contains("you") ? YouSlot.load(c.getCompound("you")) : null));
        }
        cards.sort(Comparator.comparing((Card c) -> !c.why.isEmpty()).thenComparing(c -> -counts(c)));
        picked.removeIf(k -> cards.stream().noneMatch(c -> c.key.equals(k) && c.why.isEmpty()));
    }

    private int gridBottom() { return height - FOOT; }
    private int left() { return (width - (cols * (CW + GAP) - GAP)) / 2; }
    private int maxScroll() { return Math.max(0, (cards.size() + cols - 1) / cols * (CH + GAP) - GAP - (gridBottom() - TOP)); }

    /** What a card's Karma Level counts for here (half as much again where the place suits them). */
    private long counts(Card c) { BonusQuests.Quest q = BonusQuests.quest(n); return q == null ? c.kl : BonusSends.counts(q, c.kl, c.suit); }
    private long karma() { long s = 0; for (Card c : cards) if (picked.contains(c.key)) s += counts(c); return s; }
    /** The picked team's chance of winning, in percent. */
    public int chance() { BonusQuests.Quest q = BonusQuests.quest(n); return q == null ? 0 : BonusSends.chance(karma(), picked.size(), q.need()); }

    @Override
    protected void init() {
        clearWidgets();
        cols = Mth.clamp((width - 20 + GAP) / (CW + GAP), 1, 12);
        scroll = Mth.clamp(scroll, 0, maxScroll());
        send = addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Send them"), b -> {
            StoryClient.act(StoryActionPacket.BONUS_SEND, String.join(",", picked), n);
            onClose();
        }).bounds(width - 112, height - 26, 100, 20).build());
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Back"), b -> onClose()).bounds(12, height - 26, 60, 20).build());
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Best team"), b -> best()).bounds(78, height - 26, 70, 20).build())
                .setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Picks the strongest ones who are free - no more than it takes for a sure win")));
        update();
    }

    private void update() {
        int ch = chance();
        send.active = !picked.isEmpty() && ch > 0;
        send.setTooltip(picked.isEmpty() || ch > 0 ? null : net.minecraft.client.gui.components.Tooltip.create(Component.literal("They'd have no chance - pick stronger characters, or more of them")));
    }

    /** Ai-oni and Rhalix never go together. */
    private boolean clash(String key) { return key.equals("aioni") && picked.contains("rhalix") || key.equals("rhalix") && picked.contains("aioni"); }

    private void best() {
        picked.clear();
        for (Card c : cards) {
            if (picked.size() >= BonusSends.MAX_TEAM || chance() >= 100) break;
            if (c.why.isEmpty() && !clash(c.key)) picked.add(c.key);
        }
        update();
    }

    /** Picks a card, or takes it back out. */
    public void toggle(String key) {
        Card c = cards.stream().filter(x -> x.key.equals(key)).findFirst().orElse(null);
        if (c == null || !c.why.isEmpty()) return;
        if (!picked.remove(key)) {
            if (picked.size() >= BonusSends.MAX_TEAM) return;
            if (key.equals("aioni")) picked.remove("rhalix");
            if (key.equals("rhalix")) picked.remove("aioni");
            picked.add(key);
        }
        update();
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.2F));
    }

    private int cardAt(double mx, double my) {
        if (my < TOP || my >= gridBottom()) return -1;
        for (int i = 0; i < cards.size(); i++) {
            int x = left() + i % cols * (CW + GAP), y = TOP + i / cols * (CH + GAP) - scroll;
            if (mx >= x && mx < x + CW && my >= y && my < y + CH) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        int i = cardAt(mx, my);
        if (i < 0) return false;
        toggle(cards.get(i).key);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double d) { scroll = Mth.clamp(scroll - (int) (d * 24), 0, maxScroll()); return true; }

    static int colour(int ch) { return ch >= 80 ? 0xFF6BE07A : ch >= 50 ? 0xFFFFD84A : ch >= 25 ? 0xFFFF9A3A : 0xFFFF5A5A; }

    private void small(GuiGraphics g, String s, int cx, int y, int w, float most, int col) {
        float k = Math.min(most, w / (float) Math.max(1, font.width(s)));
        g.pose().pushPose();
        g.pose().translate(cx, y, 0);
        g.pose().scale(k, k, 1F);
        g.drawCenteredString(font, s, 0, 0, col);
        g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        com.xenowarriors.client.menu.Flat.background(this, g);
        BonusQuests.Quest q = BonusQuests.quest(n);
        if (q == null) { super.render(g, mx, my, pt); return; }
        small(g, "Bonus " + n + ": " + q.name(), width / 2, 8, width - 24, 1F, 0xFFE8B030);
        small(g, "Pick up to " + BonusSends.MAX_TEAM + " characters - it needs Karma Level " + KarmaLevel.fmt(q.need()) + " between them", width / 2, 22, width - 24, 1F, 0xFFB0C8FF);
        if (cards.isEmpty()) g.drawCenteredString(font, "Nobody to send yet", width / 2, height / 2 - 20, 0xFFCCCCCC);
        int over = cardAt(mx, my);
        g.enableScissor(0, TOP, width, gridBottom());
        for (int i = 0; i < cards.size(); i++) {
            Card c = cards.get(i);
            int x = left() + i % cols * (CW + GAP), y = TOP + i / cols * (CH + GAP) - scroll;
            if (y + CH < TOP || y > gridBottom()) continue;
            boolean sel = picked.contains(c.key), ok = c.why.isEmpty();
            CharacterType t = PlayerCharacter.typeOfKey(c.key);
            int col = (c.you != null ? c.you.color() : com.xenowarriors.client.ClientCharacterData.screenColor(t)) & 0xFFFFFF;
            g.fill(x - 1, y - 1, x + CW + 1, y + CH + 1, sel ? 0xFFFFE070 : i == over && ok ? 0xFF000000 | col : 0xFF2A2A34);
            g.fill(x, y, x + CW, y + CH, sel ? 0xF0262010 : 0xF0101016);
            g.fill(x, y, x + CW, y + 2, 0xFF000000 | col);
            int slot = PlayerCharacter.slotOfKey(c.key);
            if (c.you != null) com.xenowarriors.client.you.YouSlotsScreen.face(g, x + CW / 2 - 14, y + 5, 28, col, c.you, slot);
            else JourneyScreen.face(g, t, x + CW / 2 - 14, y + 5, 28);
            small(g, c.name, x + CW / 2, y + 36, CW - 4, 0.9F, 0xFF000000 | col);
            small(g, "Lv " + c.lv, x + CW / 2, y + 46, CW - 4, 0.8F, 0xFFFFD966);
            small(g, ok ? "Karma " + KarmaLevel.fmt(c.kl) + (BonusSends.suits(q, c.suit) ? " x1.5" : "") : c.why, x + CW / 2, y + 56, CW - 4, 0.75F, !ok ? 0xFFFF9090 : BonusSends.suits(q, c.suit) ? 0xFF7FE8FF : 0xFFB0C8FF);
            if (c.with && ok) small(g, "With you", x + CW - 10, y + 5, 19, 0.6F, 0xFF80E080);
            boolean suits = BonusSends.suits(q, c.suit);
            if (suits) g.drawString(font, "★", x + 4, y + 25, 0xFF7FE8FF, true);
            if (sel) g.drawString(font, "✔", x + 4, y + 5, 0xFFFFE070, true);
            if (!ok) g.fill(x, y + 2, x + CW, y + 35, 0x90000000);
        }
        g.disableScissor();
        if (maxScroll() > 0) {
            int bh = gridBottom() - TOP, th = Math.max(12, bh * bh / (bh + maxScroll())), ty = TOP + (bh - th) * scroll / maxScroll();
            g.fill(width - 6, ty, width - 3, ty + th, 0xFF6A7AA8);
        }
        // the chance
        int ch = chance(), bx = 12, bw = width - 24, by = height - FOOT + 16;
        shown += (ch - shown) * 0.25F;
        if (Math.abs(ch - shown) < 0.5F) shown = ch;
        String head = picked.isEmpty() ? "Chance of winning: pick someone" : "Chance of winning: " + ch + "%";
        g.drawString(font, head, bx, by - 11, picked.isEmpty() ? 0xFFAAAAAA : colour(ch), true);
        String right = "Karma " + KarmaLevel.fmt(karma()) + " / " + KarmaLevel.fmt(q.need()) + "   " + picked.size() + "/" + BonusSends.MAX_TEAM + "   " + BonusSends.minutes(q) + " min";
        int room = bw - font.width(head) - 10;
        float k = Math.min(1F, room / (float) Math.max(1, font.width(right)));
        g.pose().pushPose();
        g.pose().translate(bx + bw - font.width(right) * k, by - 11, 0);
        g.pose().scale(k, k, 1F);
        g.drawString(font, right, 0, 0, 0xFFB0C8FF, false);
        g.pose().popPose();
        g.fill(bx - 1, by - 1, bx + bw + 1, by + 9, 0xFF000000);
        g.fill(bx, by, bx + bw, by + 8, 0xFF24242E);
        g.fill(bx, by, bx + Math.round(bw * shown / 100F), by + 8, colour(ch));
        super.render(g, mx, my, pt);
        if (over >= 0) {
            Card c = cards.get(over);
            String tip = c.name + "\nLv " + c.lv + " - Karma Level " + KarmaLevel.fmt(c.kl) + "\n" + (!c.why.isEmpty() ? "Can't go: " + c.why
                    : (BonusSends.suits(q, c.suit) ? "★ This place suits them: their Karma Level counts half as much again\n" : "") + "On their own: " + BonusSends.chance(counts(c), 1, q.need()) + "% to win" + (c.with ? "\nWith you now - they leave your team till they're back" : ""));
            g.renderTooltip(font, font.split(Component.literal(tip), 180), mx, my);
        }
    }

    // ---- tests
    public int cardsForTest() { return cards.size(); }
    public int pickedForTest() { return picked.size(); }
    public void bestForTest() { best(); }
}
