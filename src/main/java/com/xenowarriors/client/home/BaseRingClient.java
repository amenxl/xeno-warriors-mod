package com.xenowarriors.client.home;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.home.HomeBases;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * A base's edge (home.HomeBases): a low ring of light round it, {@value HomeBases#R} blocks out from its Home Chest -
 * green for yours, red for someone else's. Faint from afar, brighter as you get close to it.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BaseRingClient {
    private BaseRingClient() {}

    private static List<long[]> bases = List.of();
    /** (Tests) bases known here. */
    public static int count() { return bases.size(); }

    public static void set(List<long[]> l) { bases = new ArrayList<>(l); }

    private static final int SEG = 256;
    static final float HEIGHT = 6F;

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || bases.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        var cam = e.getCamera().getPosition();
        float time = (mc.level.getGameTime() + e.getPartialTick()) / 20F;
        float rad = HomeBases.R;
        boolean any = false;
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        for (long[] b : bases) {
            BlockPos c = BlockPos.of(b[0]);
            double px = mc.player.getX() - (c.getX() + 0.5), pz = mc.player.getZ() - (c.getZ() + 0.5);
            double fromEdge = Math.abs(rad - Math.sqrt(px * px + pz * pz));
            if (fromEdge > 64) continue;
            if (!any) {
                RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
                RenderSystem.enableBlend();
                RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
                RenderSystem.disableCull();
                RenderSystem.depthMask(false);
                bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
                any = true;
            }
            float r = b[1] != 0 ? 0.25F : 1F, g = b[1] != 0 ? 1F : 0.25F, bl = 0.3F;
            var pose = e.getPoseStack();
            pose.pushPose();
            pose.translate(c.getX() + 0.5 - cam.x, -cam.y, c.getZ() + 0.5 - cam.z);
            var m = pose.last().pose();
            float y0 = (float) mc.player.getY() - 3F;                                      // (a band round your height: you see it wherever you stand)
            for (int i = 0; i < SEG; i++) {
                double a0 = i * Mth.TWO_PI / SEG, a1 = (i + 1) * Mth.TWO_PI / SEG;
                float x0 = (float) Math.cos(a0) * rad, z0 = (float) Math.sin(a0) * rad, x1 = (float) Math.cos(a1) * rad, z1 = (float) Math.sin(a1) * rad;
                double wx = (x0 + x1) / 2 - px, wz = (z0 + z1) / 2 - pz, dist = Math.sqrt(wx * wx + wz * wz);
                if (dist > 64) continue;
                float near = (float) Mth.clamp(1 - dist / 48.0, 0, 1);
                float s = 0.6F + 0.4F * Mth.sin(i * 0.5F - time * 2F);
                float aLow = (0.06F + 0.4F * near * near) * s;
                v(bb, m, x0, y0, z0, r, g, bl, aLow); v(bb, m, x1, y0, z1, r, g, bl, aLow); v(bb, m, x1, y0 + HEIGHT, z1, r, g, bl, 0F);
                v(bb, m, x0, y0, z0, r, g, bl, aLow); v(bb, m, x1, y0 + HEIGHT, z1, r, g, bl, 0F); v(bb, m, x0, y0 + HEIGHT, z0, r, g, bl, 0F);
            }
            pose.popPose();
        }
        if (!any) return;
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void v(BufferBuilder bb, org.joml.Matrix4f m, float x, float y, float z, float r, float g, float b, float a) {
        bb.vertex(m, x, y, z).color(r, g, b, Math.max(0F, a)).endVertex();
    }
}
