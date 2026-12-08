package com.xenowarriors.client.story;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.BoundsPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The mission's edge (story.MissionBounds): a wall of Karma light round the place and a faint ceiling of it - just a
 * shimmer from afar, glowing brighter the closer you get, so you can see where you can't go.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BoundsClient {
    private BoundsClient() {}

    static BoundsPacket now;
    /** (Tests) the edge is showing. */
    public static boolean showing() { return now != null && now.on(); }

    public static void set(BoundsPacket m) { now = m.on() ? m : null; }

    private static final int SEG = 96, BANDS = 8;

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || now == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        var cam = e.getCamera().getPosition();
        double px = mc.player.getX() - now.cx(), pz = mc.player.getZ() - now.cz();
        double fromEdge = now.radius() - Math.sqrt(px * px + pz * pz);
        if (fromEdge > 40) return;
        float time = (mc.level.getGameTime() + e.getPartialTick()) / 20F;
        int c = now.color();
        float r = ((c >> 16) & 255) / 255F, g = ((c >> 8) & 255) / 255F, b = (c & 255) / 255F;
        var pose = e.getPoseStack();
        pose.pushPose();
        pose.translate(now.cx() - cam.x, 0 - cam.y, now.cz() - cam.z);
        var m = pose.last().pose();
        RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);   // (it glows)
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        float rad = now.radius(), y0 = now.floor(), y1 = now.ceiling(), band = (y1 - y0) / BANDS;
        double myAng = Math.atan2(pz, px);
        for (int i = 0; i < SEG; i++) {
            double a0 = i * Mth.TWO_PI / SEG, a1 = (i + 1) * Mth.TWO_PI / SEG;
            float x0 = (float) Math.cos(a0) * rad, z0 = (float) Math.sin(a0) * rad, x1 = (float) Math.cos(a1) * rad, z1 = (float) Math.sin(a1) * rad;
            // brighter near you: by how close you are to this bit of the wall
            double wx = (x0 + x1) / 2 - px, wz = (z0 + z1) / 2 - pz, dist = Math.sqrt(wx * wx + wz * wz);
            float near = (float) Mth.clamp(1 - dist / 12.0, 0, 1);
            float base = 0.05F + 0.35F * near * near;
            for (int k = 0; k < BANDS; k++) {
                float ya = y0 + k * band, yb = ya + band;
                float s0 = shimmer(i, k, time), s1 = shimmer(i + 1, k, time);
                float fadeA = k == BANDS - 1 ? 0.6F : 1F, fadeB = k == BANDS - 1 ? 0F : k == BANDS - 2 ? 0.6F : 1F;   // (fading out at the top)
                float aA0 = base * s0 * fadeA, aA1 = base * s1 * fadeA, aB0 = base * s0 * fadeB, aB1 = base * s1 * fadeB;
                v(bb, m, x0, ya, z0, r, g, b, aA0); v(bb, m, x1, ya, z1, r, g, b, aA1); v(bb, m, x1, yb, z1, r, g, b, aB1);
                v(bb, m, x0, ya, z0, r, g, b, aA0); v(bb, m, x1, yb, z1, r, g, b, aB1); v(bb, m, x0, yb, z0, r, g, b, aB0);
            }
            // the bright line along the ground, like a Karma wall's base
            float la = 0.15F + 0.5F * near;
            v(bb, m, x0, y0 + 2.02F, z0, r, g, b, la); v(bb, m, x1, y0 + 2.02F, z1, r, g, b, la); v(bb, m, x1, y0 + 2.4F, z1, r, g, b, 0F);
            v(bb, m, x0, y0 + 2.02F, z0, r, g, b, la); v(bb, m, x1, y0 + 2.4F, z1, r, g, b, 0F); v(bb, m, x0, y0 + 2.4F, z0, r, g, b, 0F);
        }
        // the ceiling: a faint disc, only when you're up near it
        float up = (float) Mth.clamp(1 - (y1 - mc.player.getY()) / 8.0, 0, 1);
        if (up > 0) for (int i = 0; i < SEG; i++) {
            double a0 = i * Mth.TWO_PI / SEG, a1 = (i + 1) * Mth.TWO_PI / SEG;
            float a = 0.25F * up;
            v(bb, m, (float) px, y1, (float) pz, r, g, b, a);
            v(bb, m, (float) Math.cos(a0) * rad, y1, (float) Math.sin(a0) * rad, r, g, b, 0F);
            v(bb, m, (float) Math.cos(a1) * rad, y1, (float) Math.sin(a1) * rad, r, g, b, 0F);
        }
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        pose.popPose();
    }

    /** Light rippling up the wall. */
    private static float shimmer(int i, int k, float t) {
        return 0.55F + 0.45F * Mth.sin(i * 0.9F + k * 0.7F - t * 2.2F) * Mth.sin(i * 0.23F + t * 0.8F);
    }

    private static void v(BufferBuilder bb, org.joml.Matrix4f m, float x, float y, float z, float r, float g, float b, float a) {
        bb.vertex(m, x, y, z).color(r, g, b, Math.max(0F, a)).endVertex();
    }
}
