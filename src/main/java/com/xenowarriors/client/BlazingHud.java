package com.xenowarriors.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Blazing Wind HUD (the default): bottom right, the character's portrait inside a ring emblem in their colour, with
 * round labelled bubbles and bars running left - HP, KP (Karma; MP for Zane, DP for Ultima), HG (hunger) or KI and ST
 * with DragonMineZ, the LV plate and the EXP bar.
 */
public final class BlazingHud {
    private BlazingHud() {}

    private static final ResourceLocation EMBLEM = XenoWarriors.id("textures/gui/hud/blazing_emblem.png");
    private static final int EW = 480, EH = 456;
    /** The middle of the emblem's opening (its centre of mass) and a radius that fills all of it - the ring is drawn on top. */
    private static final float CX = 258F / EW, CY = 225F / EH, CR = 142F / EW;

    private static ResourceLocation bubble(String name) { return XenoWarriors.id("textures/gui/hud/blazing_" + name + ".png"); }

    /** The top of your own gauge (the party cards sit above it). */
    public static int top(int height) {
        int E = 70, H = Math.round(E * EH / (float) EW);
        return height - H - 24 - HudLayout.skillBarLift();
    }

    /** Portrait placement for the rest of the HUD (KA orb, chat bubble, effects): {x, y, size, barsLeft, barsTop}. */
    public static int[] render(GuiGraphics g, Minecraft mc, Font font, CharacterType type, int width, int height, int lift,
                               float hp, float max, float chip, boolean low, boolean flash, boolean dbz, String face) {
        var p = mc.player;
        int col = ClientCharacterData.color(p) & 0xFFFFFF;
        int E = 70, H = Math.round(E * EH / (float) EW);
        int ex = width - E - 1, ey = height - H - 24 - lift;
        float pcx = ex + CX * E, pcy = ey + CY * H, pr = CR * E;

        // the portrait, then the emblem over it in the character's colour
        disc(g, pcx, pcy, pr, 0xFF000000 | mix(col, 0.35F));
        boolean youPic = false;
        if (HudFaces.hasArt(type)) {
            // the framed portrait, a little bigger and nudged left and down so it sits snug in the emblem's opening (nothing shows through)
            int s = Math.round(pr * 2 * 0.97F / 0.828F);
            int qx = Math.round(pcx - s / 2F - 1.5F), qy = Math.round(pcy - s / 2F + 2F);
            if (!HudPortrait.draw(g, p, type, qx, qy, s, flash)) KhHud.portrait(g, HudFaces.texture(type, face), qx, qy, s, flash);
        } else {
            // your own warriors: a portrait like the others' (their head straight on, skin and DragonMineZ hair)
            int s = Math.round(pr * 2 * 0.97F / 0.828F);
            youPic = YouPortrait.draw(g, p, type, Math.round(pcx - s / 2F - 1.5F), Math.round(pcy - s / 2F + 2F), s, flash);
        }
        RenderSystem.enableBlend();
        HudFade.color(((col >> 16) & 255) / 255F, ((col >> 8) & 255) / 255F, (col & 255) / 255F, 1F);
        g.blit(EMBLEM, ex, ey, E, H, 0, 0, EW, EH, EW, EH);
        HudFade.reset();
        if (!HudFaces.hasArt(type) && !youPic) {
            // a live head, big and in front of the ring: hair spills over the top and sides, shoulders stop at the ring's bottom
            int s = Math.round(pr * 2.6F);
            g.enableScissor(Math.round(pcx - pr * 1.3F), Math.round(pcy - pr * 1.4F), Math.round(pcx + pr * 1.3F), Math.round(pcy + pr * 0.95F));
            HudHead.draw(g, p, type, Math.round(pcx - s / 2F), Math.round(pcy - s / 2F), s, flash, 0.56F, 0.78F, false, 0F);   // (eyes about the ring's middle)
            g.disableScissor();
        }

        // the bars, running left from their bubbles
        int hotbarRight = width / 2 + 91;
        int bw = Mth.clamp(ex - hotbarRight - 22, 50, 110);
        float karma = ClientSkillState.karma(), kmax = Math.max(1F, ClientSkillState.maxKarma());
        int sealed = ClientKarmaLock.secondsLeft();
        String kp = type == CharacterType.ZANE ? "mp" : type == CharacterType.ULTIMA ? "dp" : "kp";
        int kc = type == CharacterType.ZANE ? 0xFFB050F0 : type == CharacterType.ULTIMA ? 0xFF20D890 : 0xFF3C8CFF;
        int y0 = ey + Math.round(H * 0.16F);
        row(g, font, "hp", ex + 3, y0, bw, 6, hp / max, chip / max, low ? (flash ? 0xFFFF5040 : 0xFFD03A30) : 0xFFE04868, 0xFFC81E3C,
                Math.round(hp) + " / " + Math.round(max));
        row(g, font, kp, ex - 4, y0 + 15, bw, 5, karma / kmax, 0, sealed > 0 ? 0xFF6A5A70 : kc, 0xFF000000 | darker(kc),
                sealed > 0 ? "DRAINED " + sealed + "s" : Math.round(karma) + " / " + Math.round(kmax));
        if (com.xenowarriors.client.compat.kk.KkClient.drive()) {    // Kingdom Keys: the Drive gauge over the HP bar (its Form gauge while in a Drive Form)
            boolean form = com.xenowarriors.client.compat.kk.KkClient.inForm();
            float dp = com.xenowarriors.client.compat.kk.KkClient.dp(), dmax = com.xenowarriors.client.compat.kk.KkClient.maxDp();
            row(g, font, "dp", ex + 8, y0 - 13, bw, 4, form ? Math.min(1F, com.xenowarriors.client.compat.kk.KkClient.fp() / dmax) : dp / dmax, 0,
                    form ? 0xFFFF8A2A : 0xFFFFD23C, 0xFFA07A10, form ? "FORM " + Math.round(com.xenowarriors.client.compat.kk.KkClient.fp()) : "DRIVE " + (int) (dp / 100) + "/" + (int) (dmax / 100));
        }
        int y = y0 + 30;
        if (dbz) {                                                     // (the form line above; KI and ST take the EXP bar's place below)
            String fl = DmzHud.form + "  " + DmzHud.powerRelease + "%";
            KhHud.small(g, font, fl, pcx - font.width(fl) * 0.275F, ey - 6, 0xFFD25A, 0.55F);
        }
        if (com.xenowarriors.client.you.YouClient.sun >= 0) {          // Seedlings: sunlight instead of food
            float sun = com.xenowarriors.client.you.YouClient.sun / (float) com.xenowarriors.you.YouRaces.SUN_MAX;
            row(g, font, "hg", ex + 2, y, bw, 4, sun, 0, sun > 0.15F ? 0xFFFFD040 : 0xFF806020, 0xFFA08A10, "SUN");
        } else if (type != CharacterType.ULTIMA) {                     // (Ultima doesn't get hungry)
            if (BigHungerHud.layered())                                // layers of hunger bars: the one being eaten from, in its colour
            { under = BigHungerHud.underColor(0xFFE8D020);                   // (the layer below shows in the empty part, not grey)
                try { row(g, font, "hg", ex + 2, y, bw, 4, BigHungerHud.layerFill(), 0F, BigHungerHud.layerColor(0xFFE8D020), 0xFFA08A10, BigHungerHud.layerLabel()); }
                finally { under = 0; } }
            else row(g, font, "hg", ex + 2, y, bw, 4, p.getFoodData().getFoodLevel() / 20F, 0, 0xFFE8D020, 0xFFA08A10, "");
        }
        // LV plate under the emblem, and the EXP bar
        int lvY = ey + H - 5;
        int plateL = ex + Math.round(E * 0.18F), plateR = ex + Math.round(E * 0.86F);
        g.fill(plateL, lvY, plateR, lvY + 8, 0xFF7A2A08);
        g.fill(plateL + 1, lvY + 1, plateR - 1, lvY + 7, 0xFFFF6A1A);
        g.fill(plateL + 1, lvY + 1, plateR - 1, lvY + 3, 0xFFFFA060);
        String lv = String.valueOf(LevelHud.level());
        KhHud.small(g, font, lv, plateR - 13 - font.width(lv) * 0.65F, lvY + 1.2F, 0xFFFFFF, 0.65F);
        bub(g, "lv", plateR - 6, lvY - 3, 14);
        int expB = plateL - 15, expY = lvY;
        if (dbz) {
            // DragonMineZ: KI where the EXP bar was (ST tucked under it); EXP becomes a thin line under the LV plate
            row(g, font, "ki", expB + 1, expY - 6, bw, 5, DmzHud.ki / Math.max(1F, DmzHud.maxKi), 0, 0xFFFFCD3C, 0xFFB07A10, Math.round(DmzHud.ki) + "/" + Math.round(DmzHud.maxKi));
            row(g, font, "st", expB + 7, expY + 7, bw - 10, 3, DmzHud.sta / Math.max(1F, DmzHud.maxSta), 0, 0xFF8CE678, 0xFF3C8A3C, "");
            g.fill(plateL + 1, lvY + 9, plateR - 1, lvY + 10, 0xFF40281A);
            g.fill(plateL + 1, lvY + 9, plateL + 1 + Math.round((plateR - plateL - 2) * LevelHud.progress()), lvY + 10, 0xFFFF9A30);
        } else {
            // EXP sits level with the LV plate, just left of it, its bar touching the bubble
            bar(g, expB + 3 - bw, expY + 3, bw, 3, LevelHud.progress(), 0, 0xFFFF9A30, 0xFFA0581A);
            bub(g, "exp", expB, expY - 2, 13);
        }
        return new int[]{Math.round(pcx - pr), Math.round(pcy - pr), Math.round(pr * 2), Math.min(expB + 3 - bw, ex + 3 - bw), y0 - 4};
    }

    /** A bubble with its bar running left, the value inside the bar. */
    private static void row(GuiGraphics g, Font font, String name, int bx, int by, int w, int h, float frac, float chip, int fill, int border, String text) {
        bar(g, bx + 3 - w, by, w, h, frac, chip, fill, border);       // (runs under the bubble's rim so they touch)
        if (!text.isEmpty()) KhHud.small(g, Minecraft.getInstance().font, text, bx - 3 - font.width(text) * 0.5F, by + (h - 4.5F) / 2F, 0xFFFFFF, 0.5F);
        bub(g, name, bx, by + h / 2 - 7, 14);
    }

    /** A rounded bar with a coloured border; fills from the right (the bubble side). */
    /** (Hunger layers) the colour behind the fill: the layer below (0: the usual grey). */
    private static int under;

    private static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, float chip, int fill, int border) {
        g.fill(x + 1, y - 1, x + w - 1, y + h + 1, border);
        g.fill(x, y, x + w, y + h, border);
        g.fill(x + 1, y, x + w - 1, y + h, under != 0 ? under : 0xFF4A4A50);
        g.fill(x + 1, y, x + w - 1, y + Math.max(1, h / 3), under != 0 ? KhHud.brighten(under) : 0xFF6A6A72);
        int inner = w - 2;
        if (chip > frac) g.fill(x + 1 + Math.round(inner * (1 - Mth.clamp(chip, 0, 1))), y, x + w - 1, y + h, 0xFFFFE27A);
        int fx = x + 1 + Math.round(inner * (1 - Mth.clamp(frac, 0, 1)));
        g.fill(fx, y, x + w - 1, y + h, fill);
        if (h > 2) g.fill(fx, y, x + w - 1, y + 1, KhHud.brighten(fill));
    }

    private static void bub(GuiGraphics g, String name, int x, int y, int s) {
        RenderSystem.enableBlend();
        g.blit(bubble(name), x, y, s, s, 0, 0, 64, 64, 64, 64);
    }

    private static void disc(GuiGraphics g, float cx, float cy, float r, int c) {
        for (int dy = (int) -r; dy <= r; dy++) {
            int w = (int) Math.sqrt(Math.max(0, r * r - dy * dy));
            g.fill(Math.round(cx - w), Math.round(cy + dy), Math.round(cx + w), Math.round(cy + dy + 1), c);
        }
    }

    private static int mix(int c, float f) {
        return ((int) (((c >> 16) & 255) * f) << 16) | ((int) (((c >> 8) & 255) * f) << 8) | (int) ((c & 255) * f);
    }

    private static int darker(int c) { return mix(c & 0xFFFFFF, 0.6F); }
}
