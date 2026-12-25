package com.xenowarriors.client.you;

import com.xenowarriors.client.ClientCharacterData;
import com.xenowarriors.you.YouSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.joml.Quaternionf;

/**
 * The picture of one of your own characters in their screens (look, skin, outfit, tail and wings, the creator): facing you
 * and still, so the face can be seen while it's being picked - it used to turn after the mouse. Drag on it to turn it.
 */
public final class YouPreview {
    private YouPreview() {}

    private static Class<?> owner;
    private static float turn;
    private static boolean wasDown, dragging;
    private static double lastX;
    /** (Tests) how far it's been turned. */
    public static float turnForTest() { return turn; }

    /** Turned back to the front. */
    public static void front() { turn = 0F; }

    /**
     * In the box x0..y1 (screen units, scaled by the screen's own pose): the model's feet at cx / feet, size pixels a block.
     * base: the angle it starts at. index: the character's slot ({@link com.xenowarriors.client.compat.DmzSlotLooks#NEW}: not made yet).
     */
    public static void draw(GuiGraphics g, Screen screen, int x0, int y0, int x1, int y1, int cx, int feet, int size, double vx, double vy, float base, YouSlot slot, int index) {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null) return;
        if (owner != screen.getClass()) { owner = screen.getClass(); turn = 0F; dragging = false; wasDown = true; }
        boolean down = mc.mouseHandler.isLeftPressed(), in = vx >= x0 && vx < x1 && vy >= y0 && vy < y1;
        if (down && !wasDown && in) { dragging = true; lastX = vx; }
        if (!down) dragging = false;
        if (dragging) { turn += (float) (vx - lastX) * 0.035F; lastX = vx; }
        wasDown = down;
        org.joml.Matrix4f m = g.pose().last().pose();
        org.joml.Vector4f a = m.transform(new org.joml.Vector4f(x0 + 1, y0 + 1, 0, 1)), b = m.transform(new org.joml.Vector4f(x1 - 1, y1 - 1, 0, 1));
        g.enableScissor((int) Math.floor(a.x), (int) Math.floor(a.y), (int) Math.ceil(b.x), (int) Math.ceil(b.y));
        float yb = p.yBodyRot, ybo = p.yBodyRotO, yr = p.getYRot(), xr = p.getXRot(), xro = p.xRotO, yh = p.yHeadRot, yho = p.yHeadRotO;
        p.yBodyRot = 180F; p.yBodyRotO = 180F; p.setYRot(180F); p.setXRot(0F); p.xRotO = 0F; p.yHeadRot = 180F; p.yHeadRotO = 180F;
        ClientCharacterData.beginSlotPreview(slot, index);
        try {
            InventoryScreen.renderEntityInInventory(g, cx, feet, size, new Quaternionf().rotateZ((float) Math.PI).mul(new Quaternionf().rotateY(base + turn)), null, p);
        } catch (Throwable ignored) {
        } finally {
            ClientCharacterData.endPreview();
            p.yBodyRot = yb; p.yBodyRotO = ybo; p.setYRot(yr); p.setXRot(xr); p.xRotO = xro; p.yHeadRot = yh; p.yHeadRotO = yho;
            g.disableScissor();
        }
    }
}
