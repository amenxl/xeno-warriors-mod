package com.xenowarriors.client.distortion;

import com.xenowarriors.client.journey.JourneyScreen;
import com.xenowarriors.client.you.YouColourScreen;
import com.xenowarriors.you.YouSlot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

import java.util.function.Consumer;

/**
 * A made Distortion's look: its face (the corrupted ones and new ones), its body, arms and legs colours (pitch black to
 * start), its body and arm textures, its hair (a preset - or, with DragonMineZ, its DragonMineZ hair instead, the preset hidden) and the hair's
 * colour. The model turns to follow the mouse and tries the faces' expressions. Done: the look goes back to whoever asked.
 */
public class DistortionLookScreen extends JourneyScreen {
    private final YouSlot look;
    private final Screen back;
    private final Consumer<YouSlot> done;
    private int mood;
    private static final String[] MOODS = {"normal", "happy", "fierce", "hurt", "shut"};
    private static final String[] PARTS = {"BODY", "ARMS", "LEGS", "HAIR"};

    public DistortionLookScreen(YouSlot start, Screen back, Consumer<YouSlot> done) {
        super("Distortion look");
        this.look = start.copy();
        if (look.race != com.xenowarriors.character.Race.DISTORTION) look.race = com.xenowarriors.character.Race.DISTORTION;
        this.back = back;
        this.done = done;
    }

    /** The preview close on the face (on by default: the eyes and mouth are what's being picked here). */
    private boolean zoom = true;
    /** (Tests) */
    public void zoomForTest(boolean z) { zoom = z; }

    private int eyeIndex() { for (int i = 0; i < YouSlot.EYES.length; i++) if (YouSlot.EYES[i].equals(look.deye)) return i; return 0; }

    private int faceIndex() { for (int i = 0; i < YouSlot.FACES.length; i++) if (YouSlot.FACES[i].equals(look.dface)) return i; return 0; }

    @Override
    protected void draw(GuiGraphics g) {
        sc(g, "DISTORTION LOOK", 14, 8, 1.3F, 0xFFFFFF);
        var kind = com.xenowarriors.distortion.Distortion.kind(look);
        if (kind != null) sc(g, kind.title.toUpperCase(), VW - 14 - font.width(kind.title.toUpperCase()) * 0.7F, 12, 0.7F, kind.color);
        // the preview
        g.fill(14, 26, 134, 196, 0xE0101018); box(g, 14, 26, 134, 196, 0xFF7828AA);
        var p = minecraft.player;
        if (p != null) {
            org.joml.Matrix4f m = g.pose().last().pose();
            org.joml.Vector4f a = m.transform(new org.joml.Vector4f(15, 27, 0, 1)), b = m.transform(new org.joml.Vector4f(133, 195, 0, 1));
            g.enableScissor((int) Math.floor(a.x), (int) Math.floor(a.y), (int) Math.ceil(b.x), (int) Math.ceil(b.y));
            com.xenowarriors.client.ClientCharacterData.beginPreview(com.xenowarriors.character.CharacterType.YOU);
            YouSlot shown = look.copy();
            DistortionLooks.preview = shown;
            previewMood = MOODS[mood];
            try {
                if (zoom) InventoryScreen.renderEntityInInventoryFollowsMouse(g, 74, 410, 190, (float) (74 - vx), (float) (110 - vy), p);   // (close on the face)
                else InventoryScreen.renderEntityInInventoryFollowsMouse(g, 74, 186, 70, (float) (74 - vx), (float) (186 - 70 * 1.6F - vy), p);
            }
            catch (Throwable ignored) {}
            finally { DistortionLooks.preview = null; previewMood = null; com.xenowarriors.client.ClientCharacterData.endPreview(); g.disableScissor(); }
        }
        button(g, 14, 199, 134, 211, "EXPRESSION: " + MOODS[mood].toUpperCase(), 0x9A80D0, true, () -> mood = (mood + 1) % MOODS.length);
        button(g, 100, 29, 131, 40, zoom ? "BODY" : "FACE", 0x9A80D0, true, () -> zoom = !zoom);   // (a close look at the face, or the whole body)
        // face
        int x = 146, y = 30;
        sc(g, "FACE (MOUTH AND MARKS)", x, y, 0.65F, 0x9AA8B8);
        int fi = faceIndex();
        button(g, x, y + 8, x + 16, y + 22, "<", 0xB080FF, true, () -> look.dface = YouSlot.FACES[Math.floorMod(fi - 1, YouSlot.FACES.length)]);
        g.fill(x + 19, y + 8, x + 151, y + 22, 0xF0141C26); box(g, x + 19, y + 8, x + 151, y + 22, 0xFF7828AA);
        String fn = YouSlot.FACE_NAMES[fi];
        sc(g, fn, x + 85 - font.width(fn) * 0.75F / 2F, y + 12, 0.75F, 0xFFFFFF);
        button(g, x + 154, y + 8, x + 170, y + 22, ">", 0xB080FF, true, () -> look.dface = YouSlot.FACES[Math.floorMod(fi + 1, YouSlot.FACES.length)]);
        // eyes: painted Distortion eyes, or eyes like a Xeno Warriors character's - and their glow colour
        y = 58;
        sc(g, "EYES", x, y, 0.65F, 0x9AA8B8);
        int ei = eyeIndex();
        button(g, x, y + 8, x + 16, y + 22, "<", 0xB080FF, true, () -> look.deye = YouSlot.EYES[Math.floorMod(ei - 1, YouSlot.EYES.length)]);
        g.fill(x + 19, y + 8, x + 121, y + 22, 0xF0141C26); box(g, x + 19, y + 8, x + 121, y + 22, 0xFF7828AA);
        String en = YouSlot.EYE_NAMES[ei];
        sc(g, en, x + 70 - font.width(en) * 0.75F / 2F, y + 12, 0.75F, 0xFFFFFF);
        button(g, x + 124, y + 8, x + 140, y + 22, ">", 0xB080FF, true, () -> look.deye = YouSlot.EYES[Math.floorMod(ei + 1, YouSlot.EYES.length)]);
        int ec = look.deyeCol < 0 ? DistortionFaces.eyeColour(look.deye) : look.deyeCol;
        g.fill(x + 144, y + 8, x + 170, y + 22, 0xFF000000 | ec);
        box(g, x + 144, y + 8, x + 170, y + 22, hover(x + 144, y + 8, x + 170, y + 22) ? 0xFFFFFFFF : 0xFF7828AA);
        area(x + 144, y + 8, x + 170, y + 22, () -> minecraft.setScreen(new YouColourScreen("eye glow", look.deyeCol, DistortionFaces.eyeColour(look.deye), this,
                col -> { look.deyeCol = col; minecraft.setScreen(this); }).usual("THE EYES' OWN", "their own", "eye glow")));
        sc(g, look.deye.startsWith("char:") ? "Their shape; the glow tints the iris." : "Glow colour (click)", x + 144 - font.width(look.deye.startsWith("char:") ? "Their shape; the glow tints the iris." : "Glow colour (click)") * 0.5F, y + 24, 0.5F, 0x7A8898);
        // colours
        y = 90;
        sc(g, "COLOURS (pitch black by default)", x, y, 0.65F, 0x9AA8B8);
        for (int i = 0; i < 4; i++) {
            int k = i, bx = x + i * 58, by = y + 8;
            int c = part(k);
            int shownC = c < 0 ? (k == 3 ? 0x101014 : DistortionLooks.BLACK) : c;
            g.fill(bx, by, bx + 54, by + 26, 0xFF000000 | shownC);
            box(g, bx, by, bx + 54, by + 26, hover(bx, by, bx + 54, by + 26) ? 0xFFFFFFFF : 0xFF7828AA);
            sc(g, PARTS[k], bx + 27 - font.width(PARTS[k]) * 0.6F / 2F, by + 4, 0.6F, lum(shownC) > 1400 ? 0x101418 : 0xFFFFFF);
            sc(g, c < 0 ? "default" : "picked", bx + 27 - font.width(c < 0 ? "default" : "picked") * 0.5F / 2F, by + 15, 0.5F, lum(shownC) > 1400 ? 0x303438 : 0xA0A8B0);
            area(bx, by, bx + 54, by + 26, () -> minecraft.setScreen(new YouColourScreen(PARTS[k].toLowerCase(), part(k), k == 3 ? 0x101014 : DistortionLooks.BLACK, this,
                    col -> { setPart(k, col); minecraft.setScreen(this); }).usual("BLACK", "black", PARTS[k].toLowerCase())));
        }
        // body and arm textures
        y = 128;
        picker(g, x, y, 116, "BODY TEXTURE", YouSlot.BODY_TEX[look.dBodyTex], d -> { look.dBodyTex = Math.floorMod(look.dBodyTex + d, YouSlot.BODY_TEX.length); zoom = false; });
        picker(g, x + 120, y, 116, "ARM TEXTURE", YouSlot.ARM_TEX[look.dArmTex], d -> { look.dArmTex = Math.floorMod(look.dArmTex + d, YouSlot.ARM_TEX.length); zoom = false; });
        // hair
        y = 156;
        boolean dmz = net.minecraftforge.fml.ModList.get().isLoaded("dragonminez");
        boolean useDmz = dmz && look.dmzHair;
        sc(g, "HAIR", x, y, 0.65F, 0x9AA8B8);
        button(g, x, y + 8, x + 16, y + 22, "<", 0xB080FF, !useDmz, () -> look.dHair = Math.floorMod(look.dHair - 1, YouSlot.HAIRS.length));
        g.fill(x + 19, y + 8, x + 151, y + 22, 0xF0141C26); box(g, x + 19, y + 8, x + 151, y + 22, 0xFF7828AA);
        String hn = useDmz ? "Dragon Ball hair" : YouSlot.HAIRS[look.dHair];
        sc(g, hn, x + 85 - font.width(hn) * 0.75F / 2F, y + 12, 0.75F, useDmz ? 0xFFB040 : 0xFFFFFF);
        button(g, x + 154, y + 8, x + 170, y + 22, ">", 0xB080FF, !useDmz, () -> look.dHair = Math.floorMod(look.dHair + 1, YouSlot.HAIRS.length));
        if (dmz) {
            button(g, x + 174, y + 8, x + 236, y + 22, look.dmzHair ? "DB HAIR: ON" : "DB HAIR: OFF", 0xFFB040, true, () -> look.dmzHair = !look.dmzHair);
            sc(g, look.dmzHair ? "Dragon Ball hair (style it in DragonMineZ's customization); the preset is hidden." : "Or wear its Dragon Ball hair instead (DragonMineZ).", x, y + 25, 0.5F, 0x7A8898);
        } else sc(g, "With DragonMineZ you could wear its hair instead.", x, y + 25, 0.5F, 0x7A8898);
        button(g, VW - 150, VH - 22, VW - 80, VH - 6, "DONE", 0x60D080, true, () -> done.accept(look.copy()));
        button(g, VW - 70, VH - 22, VW - 10, VH - 6, "BACK", 0x9AA8B8, true, () -> minecraft.setScreen(back));
    }

    /** A "<  name  >" picker w wide under its label. */
    private void picker(GuiGraphics g, int x, int y, int w, String label, String name, java.util.function.IntConsumer step) {
        sc(g, label, x, y, 0.65F, 0x9AA8B8);
        button(g, x, y + 8, x + 16, y + 22, "<", 0xB080FF, true, () -> step.accept(-1));
        g.fill(x + 19, y + 8, x + w - 19, y + 22, 0xF0141C26); box(g, x + 19, y + 8, x + w - 19, y + 22, 0xFF7828AA);
        sc(g, name, x + w / 2F - font.width(name) * 0.7F / 2F, y + 12, 0.7F, 0xFFFFFF);
        button(g, x + w - 16, y + 8, x + w, y + 22, ">", 0xB080FF, true, () -> step.accept(1));
    }

    /** The expression the preview shows (null: whatever the player's doing). */
    public static String previewMood;

    private int part(int k) { return switch (k) { case 0 -> look.dBody; case 1 -> look.dArms; case 2 -> look.dLegs; default -> look.dHairColour; }; }

    private void setPart(int k, int c) {
        switch (k) { case 0 -> look.dBody = c; case 1 -> look.dArms = c; case 2 -> look.dLegs = c; default -> look.dHairColour = c; }
    }

    private static int lum(int c) { return ((c >> 16) & 255) * 3 + ((c >> 8) & 255) * 6 + (c & 255); }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256) { minecraft.setScreen(back); return true; }
        return super.keyPressed(key, scan, mods);
    }

    /** (Tests) the look being made. */
    public YouSlot lookForTest() { return look; }
}
