package com.xenowarriors.client;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A HUD portrait for a character with no drawn one (your own warriors): a picture of their head, straight on - their
 * skin, and their DragonMineZ hair if they have it - in a ring in their colour, like the drawn portraits of the show's
 * characters (it used to be the moving model, turned to the side, in a square). Taken from the model itself, a few
 * times a second, so a new skin / hair / outfit shows.
 */
public final class YouPortrait {
    private YouPortrait() {}

    private static final int N = 128;
    /** Where the face sits (as in the drawn portraits: {@link HudPortrait#RX}, RY, RS). */
    private static final float FACE_Y = HudPortrait.RY + HudPortrait.RS / 2F, FACE = HudPortrait.RS;
    private static final int RE_TAKE = 5, MAX = 8;

    private static final class Slot { DynamicTexture tex; ResourceLocation id; long taken = Long.MIN_VALUE; int colour; }
    private static final Map<UUID, Slot> SLOTS = new LinkedHashMap<>(16, 0.75F, true);
    private static TextureTarget target;
    private static int made;
    /** (Tests) pictures taken, and whether the last one had anything on it. */
    public static int taken, lastFilled;

    /** Draws it (false: nobody to take a picture of - the caller draws its own fallback). */
    public static boolean draw(GuiGraphics g, LivingEntity e, CharacterType type, int x, int y, int size, boolean redFlash) {
        if (e == null) return false;
        int colour = (e instanceof net.minecraft.world.entity.player.Player pl ? ClientCharacterData.color(pl) : type.getColor()) & 0xFFFFFF;
        Slot s = SLOTS.get(e.getUUID());
        if (s == null) {
            s = new Slot();
            s.tex = new DynamicTexture(N, N, true);
            s.id = XenoWarriors.id("you_portrait/" + (made++));
            Minecraft.getInstance().getTextureManager().register(s.id, s.tex);
            SLOTS.put(e.getUUID(), s);
            if (SLOTS.size() > MAX) {
                var it = SLOTS.entrySet().iterator();
                var old = it.next();
                it.remove();
                Minecraft.getInstance().getTextureManager().release(old.getValue().id);
            }
        }
        long now = e.level().getGameTime();
        if (now - s.taken >= RE_TAKE || now < s.taken || s.colour != colour) {
            g.flush();                                                    // (what's drawn so far goes to the screen, not into the picture)
            try {
                NativeImage shot = shoot(e);
                if (shot != null) { compose(s.tex.getPixels(), shot, colour); shot.close(); s.tex.upload(); }
            } catch (Throwable t) {
                XenoWarriors.LOGGER.warn("[Xeno Warriors] couldn't take a HUD portrait", t);
            }
            s.taken = now; s.colour = colour;
        }
        KhHud.portrait(g, s.id, x, y, size, redFlash);
        return true;
    }

    /** The model's head, straight on, drawn into a picture of its own (not on the screen). */
    private static NativeImage shoot(LivingEntity e) {
        Minecraft mc = Minecraft.getInstance();
        if (target == null) target = new TextureTarget(N, N, true, Minecraft.ON_OSX);
        boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        int[] box = new int[4];
        if (scissor) { GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, box); GlStateManager._disableScissorTest(); }
        Matrix4f proj = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        float yb = e.yBodyRot, ybo = e.yBodyRotO, yr = e.getYRot(), xr = e.getXRot(), yh = e.yHeadRot, yho = e.yHeadRotO;
        try {
            target.setClearColor(0F, 0F, 0F, 0F);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0F, N, N, 0F, 1000F, 21000F), VertexSorting.ORTHOGRAPHIC_Z);
            e.yBodyRot = 180F; e.yBodyRotO = 180F; e.setYRot(180F); e.setXRot(0F); e.yHeadRot = 180F; e.yHeadRotO = 180F;
            GuiGraphics pg = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
            int scale = Math.round(FACE / 0.5F);                         // (the head is half a block: its face fills the drawn portraits' face box)
            InventoryScreen.renderEntityInInventory(pg, N / 2, Math.round(FACE_Y + 1.75F * scale), scale,
                    new Quaternionf().rotateZ((float) Math.PI), null, e);
            pg.flush();
        } finally {
            e.yBodyRot = yb; e.yBodyRotO = ybo; e.setYRot(yr); e.setXRot(xr); e.yHeadRot = yh; e.yHeadRotO = yho;
            RenderSystem.setProjectionMatrix(proj, sorting);
            mc.getMainRenderTarget().bindWrite(true);
            if (scissor) { GlStateManager._enableScissorTest(); GlStateManager._scissorBox(box[0], box[1], box[2], box[3]); }
        }
        NativeImage shot = new NativeImage(N, N, false);
        RenderSystem.bindTexture(target.getColorTextureId());
        shot.downloadTexture(0, false);
        shot.flipY();
        taken++;
        return shot;
    }

    /** The picture inside a ring in their colour (dark edge, coloured band, the portraits' dark blue behind the head). */
    private static void compose(NativeImage out, NativeImage shot, int colour) {
        float c = (N - 1) / 2F;
        int bg = 0x1E2234, edge = 0x141418;
        int filled = 0;
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            float d = (float) Math.hypot(x - c, y - c);
            int rgb, a = 255;
            if (d > 63.5F) { out.setPixelRGBA(x, y, 0); continue; }
            if (d > 61.5F) rgb = edge;
            else if (d > 56.5F) rgb = colour;
            else if (d > 55.5F) rgb = edge;
            else {
                int p = shot.getPixelRGBA(x, y);                          // (ABGR)
                int pa = (p >>> 24) & 255, pr = p & 255, pgn = (p >> 8) & 255, pb = (p >> 16) & 255;
                if (pa > 0) filled++;
                float k = pa / 255F;
                int r = Math.round(pr * k + ((bg >> 16) & 255) * (1 - k)), gg = Math.round(pgn * k + ((bg >> 8) & 255) * (1 - k)),
                        b = Math.round(pb * k + (bg & 255) * (1 - k));
                rgb = (r << 16) | (gg << 8) | b;
            }
            out.setPixelRGBA(x, y, (a << 24) | ((rgb & 255) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 255));
        }
        lastFilled = filled;
    }
}
