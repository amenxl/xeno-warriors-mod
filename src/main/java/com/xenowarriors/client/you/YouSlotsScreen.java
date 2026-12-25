package com.xenowarriors.client.you;

import com.xenowarriors.client.journey.JourneyScreen;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.YouActionPacket;
import com.xenowarriors.you.YouSlot;
import net.minecraft.client.gui.GuiGraphics;

/** Your ten You characters: play one, make one in an empty slot, or delete one. */
public class YouSlotsScreen extends JourneyScreen {
    private int confirmDelete = -1;

    public YouSlotsScreen() { super("Your own warriors"); }

    @Override
    protected void draw(GuiGraphics g) {
        sc(g, "YOUR OWN WARRIORS", 14, 10, 1.4F, 0xFFFFFF);
        sc(g, "Warriors with your own skin - each keeps its own level and skills. Click a head to change its colour.", 14, 26, 0.65F, 0x9AA8B8);
        int cw = 72, ch = 84, gx = 14, gy = 40;
        for (int slot = 0; slot < YouSlot.SLOTS; slot++) {
            final int i = slot;
            int c = i % 5, r = i / 5;
            int x = gx + c * (cw + 4), y = gy + r * (ch + 6);
            YouSlot s = i < YouClient.slots.length ? YouClient.slots[i] : null;
            boolean has = s != null && s.exists(), cur = i == YouClient.current;
            int col = has ? s.color() : 0x3A4450;
            g.fill(x, y, x + cw, y + ch, cur ? 0xF0203040 : 0xE0101820);
            box(g, x, y, x + cw, y + ch, 0xFF000000 | (cur ? ACCENT : col));
            sc(g, "SLOT " + (i + 1), x + 4, y + 3, 0.55F, 0x7A8898);
            if (has) {
                face(g, x + cw / 2 - 14, y + 11, 28, col, s, i);
                // its colour: click the head to change it (a little swatch in the corner says so)
                g.fill(x + cw / 2 + 9, y + 34, x + cw / 2 + 15, y + 40, 0xFF000000 | col); box(g, x + cw / 2 + 8, y + 33, x + cw / 2 + 16, y + 41, 0xFFFFFFFF);
                if (hover(x + cw / 2 - 14, y + 11, x + cw / 2 + 16, y + 41)) box(g, x + cw / 2 - 15, y + 10, x + cw / 2 + 15, y + 40, 0xFFFFFFFF);
                area(x + cw / 2 - 14, y + 11, x + cw / 2 + 16, y + 41, () -> minecraft.setScreen(new YouColourScreen(s.name, s.colour, s.element.color, this, picked -> {
                    YouSlot d = new YouSlot(); d.name = s.name; d.colour = picked;
                    ModNetwork.sendToServer(new YouActionPacket(YouActionPacket.COLOUR, i, d));
                    minecraft.setScreen(this);
                }).of(s, i)));
                if (s.styleable()) {                                                 // a Fox Kin's tail / a Skylander's wings
                    boolean fresh = !s.featuresSet || s.restyles > 0;
                    button(g, x + 2, y + 18, x + cw / 2 - 16, y + 30, s.foxTail() ? "TAIL" : "WING", fresh ? 0xFFD24A : 0x9AB8D8, true,
                            () -> minecraft.setScreen(new YouFeatureScreen(i, s, this)));
                }
                if (YouClient.looks.length > 0 || (s.look != null && !s.look.isEmpty())) {   // outfits from bonded characters
                    boolean worn = s.look != null && !s.look.isEmpty();
                    button(g, x + cw / 2 + 18, y + 18, x + cw - 2, y + 30, "OUTFIT", worn ? 0xFFD24A : 0x9AB8D8, true,
                            () -> minecraft.setScreen(new YouLookScreen(i, s, this)));
                }
                float k = Math.min(0.8F, (cw - 6) / (float) Math.max(1, font.width(s.name)) * 0.8F);
                sc(g, s.name, x + cw / 2F - font.width(s.name) * k / 2F, y + 41, k, 0xFFFFFF);
                var dk = com.xenowarriors.distortion.Distortion.kind(s);
                String sub = dk != null ? dk.title + (dk == com.xenowarriors.distortion.Distortion.Kind.CASTER ? " • " + s.element.title() : "") : s.race.title + " • " + s.element.title();
                float k2 = Math.min(0.55F, (cw - 6) / (float) Math.max(1, font.width(sub)) * 0.55F);
                sc(g, sub, x + cw / 2F - font.width(sub) * k2 / 2F, y + 50, k2, 0xFF000000 | readable(col));
                // level in the top-right corner (it used to sit on top of the PLAY button)
                String lv = "Lv " + Math.max(1, i < YouClient.levels.length ? YouClient.levels[i] : 1);
                sc(g, lv, x + cw - 4 - font.width(lv) * 0.55F, y + 3, 0.55F, 0xFFD24A);
                boolean dmz = com.xenowarriors.client.compat.DmzMenu.available();
                Runnable skin = () -> minecraft.setScreen(new YouSkinScreen(s.name, s.skin, this, chosen -> {
                    YouSlot d = new YouSlot(); d.name = s.name; d.skin = chosen;
                    ModNetwork.sendToServer(new YouActionPacket(YouActionPacket.SKIN, i, d));
                    minecraft.setScreen(this);
                }));
                if (dk != null) button(g, x + 3, y + ch - 26, x + cw - 3, y + ch - 16, "LOOK", 0xB080FF, true,   // (a Distortion: its face, colours and hair)
                        () -> minecraft.setScreen(new com.xenowarriors.client.distortion.DistortionLookScreen(s, i, this, l -> {
                            ModNetwork.sendToServer(new YouActionPacket(YouActionPacket.DLOOK, i, l));
                            minecraft.setScreen(this);
                        })));
                else if (!dmz) button(g, x + 3, y + ch - 26, x + cw - 3, y + ch - 16, "SKIN: " + shortSkin(s.skin), 0x9AB8D8, true, skin);
                else {
                    // with DragonMineZ: our look (its own skin) or its DragonMineZ character's look
                    // (our look: SKIN | HAIR - its DragonMineZ hair on or off | LOOK)
                    int third = (cw - 6) / 3;
                    button(g, x + 3, y + ch - 26, x + 3 + third - 1, y + ch - 16, "SKIN", 0x9AB8D8, !s.dmzLook, skin);
                    button(g, x + 3 + third + 1, y + ch - 26, x + 3 + 2 * third - 1, y + ch - 16, s.dmzHair && !s.dmzLook ? "HAIR: ON" : "HAIR: OFF", s.dmzHair ? 0xFFB040 : 0x9AB8D8, !s.dmzLook, () -> {
                        YouSlot d = new YouSlot(); d.name = s.name; d.dmzHair = !s.dmzHair;
                        ModNetwork.sendToServer(new YouActionPacket(YouActionPacket.DMZ_HAIR, i, d));
                    });
                    button(g, x + 3 + 2 * third + 1, y + ch - 26, x + cw - 3, y + ch - 16, s.dmzLook ? "LOOK: DMZ" : "LOOK: XW", s.dmzLook ? 0xFFB040 : 0x9AB8D8, true, () -> {
                        YouSlot d = new YouSlot(); d.name = s.name; d.dmzLook = !s.dmzLook;
                        ModNetwork.sendToServer(new YouActionPacket(YouActionPacket.DMZ_LOOK, i, d));
                    });
                }
                if (cur && dmz && (s.dmzLook || s.dmzHair) && (dk == null || s.dmzHair)) button(g, x + 3, y + ch - 13, x + cw - 3, y + ch - 2, "STYLE IN DMZ", 0xFFB040, true,
                        () -> com.xenowarriors.client.compat.DmzMenu.openCustomization(this));
                else if (cur) sc(g, "PLAYING", x + cw - 4 - font.width("PLAYING") * 0.55F, y + ch - 14, 0.55F, ACCENT);
                else {
                    button(g, x + 3, y + ch - 13, x + cw / 2 - 1, y + ch - 2, "PLAY", ACCENT, true, () -> ModNetwork.sendToServer(new YouActionPacket(YouActionPacket.PLAY, i, null)));
                    boolean ask = confirmDelete == i;
                    button(g, x + cw / 2 + 1, y + ch - 13, x + cw - 3, y + ch - 2, ask ? "SURE?" : "DELETE", ask ? 0xFF5050 : 0x8A6070, true, () -> {
                        if (confirmDelete == i) { ModNetwork.sendToServer(new YouActionPacket(YouActionPacket.DELETE, i, null)); confirmDelete = -1; }
                        else confirmDelete = i;
                    });
                }
            } else {
                sc(g, "empty", x + cw / 2F - font.width("empty") * 0.6F / 2F, y + 26, 0.6F, 0x5A6470);
                button(g, x + 8, y + ch - 30, x + cw - 8, y + ch - 8, "+ CREATE", 0x60D080, true, () -> minecraft.setScreen(new YouCreatorScreen(i)));
            }
        }
        button(g, VW - 70, 8, VW - 10, 22, "BACK", /* (top right: at the bottom it sat on the last slot's card) */ 0x9AA8B8, true, () -> onClose());
    }

    /** Back to the menu it was opened from (Character Select, Story...). */
    @Override
    public void onClose() {
        com.xenowarriors.client.menu.CameFrom.back(com.xenowarriors.client.menu.CameFrom.YOU, new com.xenowarriors.client.screen.CharacterSelectScreen());
    }

    static String shortSkin(String skin) {
        String d = com.xenowarriors.you.YouSkins.describe(skin);
        return d.equals("your skin") ? "yours" : d.length() > 11 ? d.substring(0, 10) + "." : d;
    }

    /** Your own head (your real skin), on a colour. */
    static void face(GuiGraphics g, int x, int y, int size, int col) { face(g, x, y, size, col, null, -1); }

    /** That character's head (index: its slot) - its skin, or a made Distortion's painted look. */
    public static void face(GuiGraphics g, int x, int y, int size, int col, com.xenowarriors.you.YouSlot s, int index) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        g.fillGradient(x, y, x + size, y + size, 0xFF000000 | mix(col, 0.55F), 0xFF000000 | mix(col, 0.2F));
        var e = mc.player;
        if (e == null) return;
        org.joml.Matrix4f m = g.pose().last().pose();
        org.joml.Vector4f a = m.transform(new org.joml.Vector4f(x, y, 0, 1)), b = m.transform(new org.joml.Vector4f(x + size, y + size, 0, 1));
        int scale = Math.round(size * 1.25F);
        float yb = e.yBodyRot, ybo = e.yBodyRotO, yr = e.getYRot(), xr = e.getXRot(), yh = e.yHeadRot, yho = e.yHeadRotO;
        e.yBodyRot = 180F; e.yBodyRotO = 180F; e.setYRot(180F); e.setXRot(0F); e.yHeadRot = 180F; e.yHeadRotO = 180F;
        g.enableScissor((int) Math.floor(a.x), (int) Math.floor(a.y), (int) Math.ceil(b.x), (int) Math.ceil(b.y));
        boolean still = com.xenowarriors.client.ClientCharacterData.standStill;
        com.xenowarriors.client.ClientCharacterData.standStill = true;
        if (s != null) com.xenowarriors.client.ClientCharacterData.beginSlotPreview(s, index);   // (all of it that slot's: skin, face, features, Dragon Ball hair)
        else com.xenowarriors.client.ClientCharacterData.beginPreview(com.xenowarriors.character.CharacterType.YOU);
        try {
            org.joml.Quaternionf pose = new org.joml.Quaternionf().rotateZ((float) Math.PI).mul(new org.joml.Quaternionf().rotateY(-0.2F));
            net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventory(g, x + size / 2, Math.round(y + size * 0.55F + 1.55F * scale), scale, pose, null, e);
        } catch (Throwable ignored) {
        } finally {
            com.xenowarriors.client.ClientCharacterData.standStill = still;
            com.xenowarriors.client.ClientCharacterData.endPreview();
            g.disableScissor();
            e.yBodyRot = yb; e.yBodyRotO = ybo; e.setYRot(yr); e.setXRot(xr); e.yHeadRot = yh; e.yHeadRotO = yho;
        }
    }

    /** That colour, light enough to read on the dark cards (Shadow's and Void's were all but black). */
    static int readable(int c) {
        int r = (c >> 16) & 255, gg = (c >> 8) & 255, b = c & 255, l = (r * 3 + gg * 6 + b) / 10;
        if (l >= 95) return c;
        float t = (95 - l) / 160F + 0.15F;
        return Math.round(r + (255 - r) * t) << 16 | Math.round(gg + (225 - gg) * t) << 8 | Math.round(b + (255 - b) * t);
    }

    static int mix(int c, float f) {
        int r = (int) (((c >> 16) & 255) * f), gg = (int) (((c >> 8) & 255) * f), bb = (int) ((c & 255) * f);
        return (r << 16) | (gg << 8) | bb;
    }
}
