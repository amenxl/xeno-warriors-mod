package com.xenowarriors.client.defense;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** (Defense mode statues) everything drawn through this comes out greyed, like stone. */
public final class StoneBuffers implements MultiBufferSource {
    private final MultiBufferSource in;
    public StoneBuffers(MultiBufferSource in) { this.in = in; }

    @Override public VertexConsumer getBuffer(RenderType t) { return new Stone(in.getBuffer(t)); }

    /** A vertex consumer that greys every colour (towards stone grey, darker). */
    static final class Stone implements VertexConsumer {
        private final VertexConsumer v;
        Stone(VertexConsumer v) { this.v = v; }
        private static int g(int r, int gg, int b, int which) {
            int lum = (r * 3 + gg * 6 + b) / 10;                                      // (most of the colour out: grey)
            int c = which == 0 ? r : which == 1 ? gg : b;
            return Math.min(255, (int) ((lum * 0.8F + c * 0.2F) * (which == 2 ? 0.72F : 0.68F)));
        }
        @Override public VertexConsumer vertex(double x, double y, double z) { v.vertex(x, y, z); return this; }
        @Override public VertexConsumer color(int r, int gg, int b, int a) { v.color(g(r, gg, b, 0), g(r, gg, b, 1), g(r, gg, b, 2), a); return this; }
        @Override public VertexConsumer uv(float u, float w) { v.uv(u, w); return this; }
        @Override public VertexConsumer overlayCoords(int u, int w) { v.overlayCoords(u, w); return this; }
        @Override public VertexConsumer uv2(int u, int w) { v.uv2(u, w); return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { v.normal(x, y, z); return this; }
        @Override public void endVertex() { v.endVertex(); }
        @Override public void defaultColor(int r, int gg, int b, int a) { v.defaultColor(g(r, gg, b, 0), g(r, gg, b, 1), g(r, gg, b, 2), a); }
        @Override public void unsetDefaultColor() { v.unsetDefaultColor(); }
    }
}
