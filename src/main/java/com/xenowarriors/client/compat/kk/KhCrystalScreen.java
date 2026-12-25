package com.xenowarriors.client.compat.kk;

import com.xenowarriors.compat.kk.KhCrystals;
import com.xenowarriors.network.KhCrystalPacket;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Spell Crystals (opened from Kingdom Keys' equipment screen, or Character Customization > Abilities): a card per element - set (glowing), your character's
 * own element (no crystal needed), or how many of that crystal you carry. Click a card to set one from your
 * inventory, or to take it back out. Below each: the spells it opens.
 */
public class KhCrystalScreen extends Screen {
    private static final int VW = 400, VH = 225, COLS = 3, CW = 124, CH = 32;
    private final Screen parent;
    private CompoundTag state = new CompoundTag();

    public KhCrystalScreen(Screen parent) { super(Component.literal("Spell Crystals")); this.parent = parent; }

    public static void open(Screen parent) {
        Minecraft.getInstance().setScreen(new KhCrystalScreen(parent));
        ModNetwork.sendToServer(new KhCrystalPacket("", new CompoundTag()));
    }

    /** (Tests) the last state */
    public static CompoundTag last;

    public static void receive(CompoundTag t) {
        last = t;
        if (Minecraft.getInstance().screen instanceof KhCrystalScreen s) s.state = t;
    }

    /** What it was opened from. */
    public Screen parent() { return parent; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }

    private float scale() { return Math.min(width / (float) VW, height / (float) VH); }
    private float[] origin() { float s = scale(); return new float[]{(width - VW * s) / 2F, (height - VH * s) / 2F}; }
    private static float cx(int i) { return 8 + (i % COLS) * (CW + 4); }
    private static float cy(int i) { return 30 + (i / COLS) * (CH + 4); }

    private static String spells(String kind) {
        List<String> l = new ArrayList<>();
        for (var e : KhCrystals.SPELL.entrySet()) if (e.getValue().equals(kind)) {
            String n = e.getKey().substring(6).replace('-', ' ');
            l.add(Character.toUpperCase(n.charAt(0)) + n.substring(1));
        }
        return l.isEmpty() ? "-" : String.join(", ", l);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        float s = scale(); float[] o = origin();
        double vx = (mx - o[0]) / s, vy = (my - o[1]) / s;
        if (vx < 30 && vy < 22) { onClose(); return true; }
        for (int i = 0; i < KhCrystals.KINDS.length; i++)
            if (vx >= cx(i) && vx < cx(i) + CW && vy >= cy(i) && vy < cy(i) + CH) {
                ModNetwork.sendToServer(new KhCrystalPacket(KhCrystals.KINDS[i], new CompoundTag()));
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 0.6F));
                return true;
            }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0xF0101016, 0xF0060608);
        float s = scale(); float[] o = origin();
        double vx = (mx - o[0]) / s, vy = (my - o[1]) / s;
        g.pose().pushPose(); g.pose().translate(o[0], o[1], 0); g.pose().scale(s, s, 1F);
        g.fill(4, 4, 26, 20, 0xFF16161C);
        g.drawString(font, "↶", 11, 8, vx < 30 && vy < 22 ? 0xFFFFFF : 0xB0B0C0, false);
        sc(g, "SPELL CRYSTALS", 34, 5.5F, 2F, 0xFFFFFF);
        String note = "A spell needs its crystal set here - unless your character is of that element. Click: set one / take it out.";
        sc(g, note, VW - 6 - font.width(note) * 0.55F, 22, 0.55F, 0x8A8A9A);
        for (int i = 0; i < KhCrystals.KINDS.length; i++) {
            String k = KhCrystals.KINDS[i];
            int v = state.getInt(k), col = KhCrystals.colour(k);
            boolean set = (v & 1) != 0, own = (v & 2) != 0;
            int have = v >> 2;
            int x = (int) cx(i), y = (int) cy(i);
            boolean over = vx >= x && vx < x + CW && vy >= y && vy < y + CH;
            g.fill(x, y, x + CW, y + CH, set ? 0xFF000000 | dark(col) : over ? 0xFF24242E : 0xFF18181F);
            g.fill(x, y, x + 3, y + CH, 0xFF000000 | col);
            if (set) { g.fill(x, y, x + CW, y + 1, 0xFF000000 | col); g.fill(x, y + CH - 1, x + CW, y + CH, 0xFF000000 | col); }
            sc(g, KhCrystals.title(k), x + 7, y + 4, 1F, 0xFFFFFF);
            String st = own ? "Your element - no crystal needed" : set ? "Set" + (have > 0 ? "  (" + have + " more carried)" : "") : have > 0 ? "Carrying " + have + " - click to set" : "No crystal";
            sc(g, st, x + 7, y + 15, 0.6F, own ? 0x77DD88 : set ? 0xFFFFFF : have > 0 ? 0xFFD24A : 0x707080);
            String sp = font.plainSubstrByWidth(spells(k), (int) ((CW - 12) / 0.55F));
            sc(g, sp, x + 7, y + 23, 0.55F, 0x9AA0B0);
        }
        g.pose().popPose();
    }

    private void sc(GuiGraphics g, String t, float x, float y, float k, int c) {
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(k, k, 1F); g.drawString(font, t, 0, 0, c, false); g.pose().popPose();
    }

    private static int dark(int c) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return ((r * 30 / 100) << 16) | ((g * 30 / 100) << 8) | (b * 30 / 100);
    }
}
