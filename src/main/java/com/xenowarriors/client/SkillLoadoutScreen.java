package com.xenowarriors.client;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.SetSkillSlotPacket;
import com.xenowarriors.skill.Skill;
import com.xenowarriors.skill.SkillManager;
import com.xenowarriors.skill.SkillPool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Pick your 4 skills: click a slot on top, then a skill below to put it there (or click a skill first and it goes into
 * the selected slot). Locked skills show the Character Level they unlock at. Slot 5 is always the ultimate.
 */
public class SkillLoadoutScreen extends Screen {
    private final Screen parent;
    private int selected;
    private static final int BOX = 34, CARD_W = 150, CARD_H = 40;

    /** The Xeno Blast tooltip (Mikiko and Rhalix's last resort). */
    public static final String XENO_TIP = "Last resort: Xeno Blast\nPours ALL your remaining Karma into one huge blast - the more Karma, the harder and wider it hits (needs at least 10).\n\nAfterwards your Karma is empty and won't regenerate for 30 seconds.";

    public SkillLoadoutScreen(Screen parent) {
        super(Component.literal("Skills"));
        this.parent = parent;
    }

    private CharacterType type() { return ClientCharacterData.getLocal(); }
    private boolean creative() { return minecraft != null && minecraft.player != null && minecraft.player.isCreative(); }

    private int slotsLeft() { return width / 2 - (5 * (BOX + 8) - 8) / 2; }

    private int cols() { return Math.max(1, Math.min(4, (width - 20) / (CARD_W + 6))); }

    private int cardX(int i) { int c = cols(); return width / 2 - (c * (CARD_W + 6) - 6) / 2 + (i % c) * (CARD_W + 6); }

    private int listScroll;

    /** The pool indices on the cards (right+left click skills are picked in Character Customization > R+L Click). */
    private List<Integer> shown() { return SkillPool.menuIndices(type(), SkillPool.of(minecraft.player), ClientSkillState.level(), creative()); }

    private int cardY(int i) { return 104 + (i / cols()) * (CARD_H + 6) - listScroll; }

    /** How far the skill list can scroll (small windows). */
    private int maxListScroll() {
        int n = shown().size(), rows = (n + cols() - 1) / cols();
        return Math.max(0, 104 + rows * (CARD_H + 6) - (height - 28));
    }

    private boolean cardVisible(int y) { return y + CARD_H > 100 && y < height - 28; }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        listScroll = Math.max(0, Math.min(maxListScroll(), listScroll - (int) Math.signum(delta) * (CARD_H + 6)));
        return true;
    }


    /** Text that fits its card: a little smaller if it has to be, and "..." only past that (names were cut off mid-word). */
    private void fitText(GuiGraphics g, String s, int x, int y, int room, int color) {
        int w = font.width(s);
        if (w <= room) { g.drawString(font, s, x, y, color); return; }
        float k = Math.max(0.75F, room / (float) w);
        String shown = w * k <= room ? s : font.plainSubstrByWidth(s, (int) (room / k) - font.width("...")) + "...";
        g.pose().pushPose();
        g.pose().translate(x, y + (1 - k) * 4, 0);
        g.pose().scale(k, k, 1F);
        g.drawString(font, shown, 0, 0, color);
        g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        com.xenowarriors.client.menu.Flat.background(this, g);
        CharacterType type = type();
        g.drawCenteredString(font, "Skills - pick 4 + your ultimate", width / 2, 10, 0xFFFFFF);
        g.drawCenteredString(font, "Character Level " + ClientSkillState.level() + (creative() ? "  (creative: everything unlocked)" : ""), width / 2, 22, 0xAAAAAA);
        int[] loadout = ClientSkillState.loadout();
        String hover = null;
        // equipped slots
        for (int s = 0; s < SkillManager.SLOTS; s++) {
            int x = slotsLeft() + s * (BOX + 8), y = 40;
            boolean ult = s == SkillManager.ULTIMATE_SLOT;
            Skill sk = SkillPool.inSlot(minecraft.player, ClientSkillState.fullLoadout(), s);
            int border = ult ? 0xFFFFD24A : s == selected ? 0xFFFFFFFF : com.xenowarriors.client.ClientCharacterData.screenColor(type);
            g.fill(x - 2, y - 2, x + BOX + 2, y + BOX + 2, border);
            g.fill(x, y, x + BOX, y + BOX, 0xEE101018);
            if (sk != null && !SkillIcons.draw(g, com.xenowarriors.client.SkillIcons.idFor(sk), x + 3, y + 1, BOX - 12)) g.drawCenteredString(font, shortName(sk), x + BOX / 2, y + 9, 0xFFFFFF);
            g.drawCenteredString(font, ult ? "ULT" : String.valueOf(s + 1), x + BOX / 2, y + BOX - 10, ult ? 0xFFD24A : 0xBBBBBB);
            if (sk != null && mx >= x && mx < x + BOX && my >= y && my < y + BOX) hover = sk.getName(com.xenowarriors.client.ClientSkillLevels.tier(sk.getId())).getString() + (ult ? (SkillPool.ultimates(minecraft.player).size() > 1 ? " (ultimate - click to switch)" : " (ultimate - always equipped)") : "") + "\n" + desc(sk);
        }
        {   // super ultimate: KAs and really big attacks
            int x = slotsLeft() + 5 * (BOX + 8) + 6, y = 40;
            g.fill(x - 2, y - 2, x + BOX + 2, y + BOX + 2, 0xFF8A3CC8);
            g.fill(x, y, x + BOX, y + BOX, 0xEE140A1E);
            boolean xb = com.xenowarriors.skill.XenoBlast.has(type);
            if (xb) SkillIcons.draw(g, SkillIcons.xenoBlast(type), x + 3, y + 1, BOX - 12);
            else g.drawCenteredString(font, "?", x + BOX / 2, y + 9, 0xB070FF);
            g.drawCenteredString(font, xb ? "LAST" : "KA", x + BOX / 2, y + BOX - 10, 0xB070FF);
            if (mx >= x && mx < x + BOX && my >= y && my < y + BOX) { var tk = ClientSkillState.ka(); hover = com.xenowarriors.skill.XenoBlast.has(type) ? XENO_TIP : "KAs / Last resort\n" + (tk == null ? type.getDisplayName().getString() + "'s KA hasn't been revealed yet." : "Test KA: " + tk.title() + " - " + KaGuideScreen.does(tk) + "\nPrice: " + tk.cost); }
        }
        g.drawCenteredString(font, "Click a slot, then a skill to put in it - hover anything for details", width / 2, 84, 0x888888);
        // every skill this character can learn
        List<SkillPool.Entry> pool = SkillPool.of(minecraft.player);
        listScroll = Math.min(listScroll, maxListScroll());
        g.enableScissor(0, 100, width, height - 28);
        List<Integer> shown = shown();
        for (int k = 0; k < shown.size(); k++) {
            int i = shown.get(k);
            SkillPool.Entry e = pool.get(i);
            int x = cardX(k), y = cardY(k);
            if (!cardVisible(y)) continue;
            boolean seasonOk = ClientSkillState.season() >= e.season();
            boolean open = seasonOk && SkillPool.unlocked(e, ClientSkillState.level(), creative());
            int at = indexOf(loadout, i);
            boolean over = mx >= x && mx < x + CARD_W && my >= y && my < y + CARD_H;
            g.fill(x, y, x + CARD_W, y + CARD_H, at >= 0 ? 0xCC23402A : over && open ? 0xCC30304A : 0xCC1A1A24);
            g.fill(x, y, x + 3, y + CARD_H, open ? com.xenowarriors.client.ClientCharacterData.screenColor(type) : 0xFF555555);
            boolean pic = seasonOk && SkillIcons.get(com.xenowarriors.client.SkillIcons.idFor(e.skill())) != null;
            if (pic) { SkillIcons.draw(g, com.xenowarriors.client.SkillIcons.idFor(e.skill()), x + 5, y + 4, 32); if (!open) g.fill(x + 5, y + 4, x + 37, y + 36, 0xA0101018); }
            int tx = pic ? x + 41 : x + 8;
            fitText(g, seasonOk ? e.skill().getName(com.xenowarriors.client.ClientSkillLevels.tier(e.skill().getId())).getString() : "???", tx, y + 6, x + CARD_W - 4 - tx, open ? 0xFFFFFF : 0x777777);
            String line = !seasonOk ? "Season " + e.season() + " content" : !open ? "Unlocks at Lv " + e.unlockLevel() : at >= 0 ? "Equipped in slot " + (at + 1) : UltimaAnim.resource() + " " + com.xenowarriors.client.ClientSkillLevels.cost(e.skill().getId(), e.skill().getKarmaCost()) + "  CD " + com.xenowarriors.client.ClientSkillLevels.cooldown(e.skill().getId(), e.skill().getCooldownTicks()) / 20 + "s  T" + com.xenowarriors.client.ClientSkillLevels.tier(e.skill().getId()) + " Lv" + com.xenowarriors.client.ClientSkillLevels.level(e.skill().getId());
            fitText(g, line, tx, y + 20, x + CARD_W - 4 - tx, !open ? 0xAA5555 : at >= 0 ? 0x77DD88 : 0x99AABB);
            if (over && my >= 100 && my < height - 28) hover = !seasonOk ? "??? - Season " + e.season() + " content\nLocked so nothing gets spoiled. An operator can unlock it with /xeno season unlock " + e.season() : e.skill().getName(com.xenowarriors.client.ClientSkillLevels.tier(e.skill().getId())).getString() + "\n" + desc(e.skill()) + (!seasonOk ? "\nSeason " + e.season() + " content - locked (no spoilers). An operator can unlock it with /xeno season unlock " + e.season() : open ? "" : "\nUnlocks at Character Level " + e.unlockLevel() + com.xenowarriors.skill.ffr.DiscoTraining.hint(e));
        }
        g.disableScissor();
        if (maxListScroll() > 0) g.drawString(font, listScroll < maxListScroll() ? "\u25bc scroll for more skills" : "\u25b2 scroll up", 8, height - 20, 0x8899AA, false);
        super.render(g, mx, my, pt);
        if (hover != null) {
            List<net.minecraft.util.FormattedCharSequence> lines = new java.util.ArrayList<>();
            boolean first = true;
            for (String l : hover.split("\n")) {
                if (l.isEmpty()) { lines.add(net.minecraft.util.FormattedCharSequence.EMPTY); continue; }
                lines.addAll(font.split(Component.literal(l).withStyle(first ? net.minecraft.ChatFormatting.YELLOW : (l.startsWith("Karma") || l.startsWith("Data")) ? net.minecraft.ChatFormatting.AQUA : net.minecraft.ChatFormatting.GRAY), 240));
                first = false;
            }
            g.renderTooltip(font, lines, mx, my);
        }
    }

    @Override
    protected void init() {
        addRenderableWidget(com.xenowarriors.client.menu.Flat.builder(Component.literal("KA & Element Guide"),
                b -> minecraft.setScreen(new KaGuideScreen(this))).bounds(width - 124, height - 24, 116, 18).build());
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int s = 0; s < SkillManager.ULTIMATE_SLOT; s++) {
            int x = slotsLeft() + s * (BOX + 8), y = 40;
            if (mx >= x && mx < x + BOX && my >= y && my < y + BOX) { selected = s; click(); return true; }
        }
        {   // the ultimate slot: with more than one ultimate unlocked, clicking it switches to the next
            int x = slotsLeft() + SkillManager.ULTIMATE_SLOT * (BOX + 8), y = 40;
            List<SkillPool.Entry> ults = SkillPool.ultimates(minecraft.player);
            if (ults.size() > 1 && mx >= x && mx < x + BOX && my >= y && my < y + BOX) {
                for (int k = 1; k <= ults.size(); k++) {
                    int next = (ClientSkillState.ultimate() + k) % ults.size();
                    if (!SkillPool.available(ults.get(next), ClientSkillState.level(), creative(), ClientSkillState.season())) continue;
                    if (next != ClientSkillState.ultimate()) {
                        ModNetwork.CHANNEL.sendToServer(new SetSkillSlotPacket(SkillManager.ULTIMATE_SLOT, next));
                        ClientSkillState.setUltimate(next);
                        click();
                    }
                    break;
                }
                return true;
            }
        }
        List<SkillPool.Entry> pool = SkillPool.of(minecraft.player);
        List<Integer> shown = shown();
        for (int k = 0; k < shown.size(); k++) {
            int i = shown.get(k);
            int x = cardX(k), y = cardY(k);
            if (!cardVisible(y) || my < 100 || my >= height - 28) continue;
            if (mx >= x && mx < x + CARD_W && my >= y && my < y + CARD_H) {
                if (!SkillPool.available(pool.get(i), ClientSkillState.level(), creative(), ClientSkillState.season())) return true;
                ModNetwork.CHANNEL.sendToServer(new SetSkillSlotPacket(selected, i));
                // show it right away; the server's answer confirms it
                int[] l = ClientSkillState.loadout().clone();
                for (int q = 0; q < l.length; q++) if (l[q] == i) l[q] = l[selected];
                l[selected] = i;
                ClientSkillState.setLoadout(l, ClientSkillState.level());
                selected = (selected + 1) % SkillManager.ULTIMATE_SLOT;
                click();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1F));
    }

    private static int indexOf(int[] l, int v) { for (int i = 0; i < l.length; i++) if (l[i] == v) return i; return -1; }

    public static String shortName(Skill s) {
        String k = "skill.xenowarriors." + s.getId() + ".short";
        return I18n.exists(k) ? I18n.get(k) : s.getName().getString().substring(0, Math.min(2, s.getName().getString().length()));
    }

    /**
     * Damage and DPS: what it really did for you (measured from your own uses - the average, the last one), or until
     * you've used it, what it's built to do to one target. DPS: damage per use over its cooldown.
     */
    public static String damageLine(Skill s, int cooldownTicks) {
        float[] m = com.xenowarriors.skill.SkillDamage.CLIENT.get(s.getId());
        float secs = Math.max(1F, cooldownTicks / 20F);
        if (m != null && m[3] > 0) return "Damage ~" + fmt(m[1]) + " a use (last " + fmt(m[0]) + ", best " + fmt(m[2]) + ")   DPS ~" + fmt1(m[1] / secs)
                + (m.length > 4 && m[4] > 0 ? "   Total " + fmt(m[4]) + " in " + Math.round(m[3]) + " uses" : "");
        float b = s.baseDamage();
        if (b > 0) return "Damage " + fmt(b) + " (one target, before bonuses)   DPS " + fmt1(b / secs);
        return "Damage: use it to measure   DPS: -";
    }

    private static String fmt(float v) { return v >= 1000 ? String.format(java.util.Locale.ROOT, "%.1fk", v / 1000) : String.valueOf(Math.round(v)); }
    private static String fmt1(float v) { return v >= 100 ? String.valueOf(Math.round(v)) : String.format(java.util.Locale.ROOT, "%.1f", v); }

    /** What its damage grows with: Attack (a strike - plus its Karma finisher, and any element in it) or Karma Damage. */
    public static String statLine(Skill s) {
        String id = s.getId();
        if (!com.xenowarriors.skill.SkillTypes.strike(id)) return "Damage stat: Karma Damage (a Karma skill)";
        String el = com.xenowarriors.skill.SkillTypes.element(id);
        return "Damage stat: Attack (a strike)  +  Karma finisher: " + Math.round(com.xenowarriors.skill.StrikeFinish.SHARE * 100) + "% as Karma Damage"
                + (el != null ? "  +  " + el + " (element)" : "");
    }

    public static String desc(Skill s) {
        if (s instanceof com.xenowarriors.skill.DbSkill) return "Dragon Ball technique (DragonMineZ): costs ki, no Karma, with its own cooldown. A ki attack charges while you hold the key and fires when you let go.";
        String k = "skill.xenowarriors." + s.getId() + ".desc", h = "skill.xenowarriors." + s.getId() + ".how";
        int cdt = com.xenowarriors.client.ClientSkillLevels.cooldown(s.getId(), s.getCooldownTicks());     // (with its ability level)
        String cd = cdt < 20 ? "none" : cdt / 20 + "s";
        String stats = UltimaAnim.resource() + " " + com.xenowarriors.client.ClientSkillLevels.cost(s.getId(), s.getKarmaCost()) + "   Cooldown " + cd + (s.clashColor() >= 0 ? "   Can clash" : "");
        stats += "\n" + damageLine(s, cdt) + "\n" + statLine(s);
        return stats + "\n" + com.xenowarriors.client.ClientSkillLevels.describe(s.getId()) + "\n\n" + (I18n.exists(k) ? I18n.get(k) : "") + (I18n.exists(h) ? "\n\nHow: " + I18n.get(h) : "");
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
