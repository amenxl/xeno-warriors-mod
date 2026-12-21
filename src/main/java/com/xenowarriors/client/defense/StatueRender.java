package com.xenowarriors.client.defense;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Defense mode statues: the character as it is, wrapped in a faint, slightly bigger shell of glowing stone round it
 * (an outline glow - the user found a stone skin over the model looked buggy). Done here, before Epic Fight (which
 * draws bots itself), by drawing the bot twice - itself, then the shell through our own buffers - and dropping the plain draw.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StatueRender {
    private StatueRender() {}

    private static final ResourceLocation STONE = XenoWarriors.id("textures/entity/statue_stone.png");
    private static boolean inside;
    /** (tests) statue draws done */
    public static int drawn;

    @SuppressWarnings({"unchecked", "rawtypes"})
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRender(RenderLivingEvent.Pre<?, ?> e) {
        if (inside) return;
        var b = e.getEntity();                                                        // (a bot is drawn as its player-shaped avatar)
        PartyBotEntity bot = b instanceof PartyBotEntity pb ? pb : b instanceof com.xenowarriors.client.bot.BotAvatar av ? av.bot() : null;
        if (bot == null || !bot.statue()) return;
        e.setCanceled(true);
        LivingEntityRenderer r = e.getRenderer();
        float yaw = Mth.rotLerp(e.getPartialTick(), b.yRotO, b.getYRot());
        inside = true;
        try {
            // the character as it is, then a slightly bigger see-through shell of glowing stone round it: an outline glow
            r.render(b, yaw, e.getPartialTick(), e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight());
            var pose = e.getPoseStack();
            pose.pushPose();
            float h = b.getBbHeight() * 0.5F;
            pose.translate(0, h, 0);
            pose.scale(1.07F, 1.04F, 1.07F);
            pose.translate(0, -h, 0);
            r.render(b, yaw, e.getPartialTick(), pose, new Overlay(e.getMultiBufferSource()), 0xF000F0);
            pose.popPose();
            drawn++;
        } finally { inside = false; }
    }

    /** Every model part into the stone skin (anything not drawn like a model - a name tag, say - is left out). */
    private static final class Overlay implements MultiBufferSource {
        private final MultiBufferSource in;
        Overlay(MultiBufferSource in) { this.in = in; }
        @Override
        public VertexConsumer getBuffer(RenderType t) {
            if (t.format() == DefaultVertexFormat.NEW_ENTITY && t.mode() == VertexFormat.Mode.QUADS) return in.getBuffer(RenderType.entityTranslucentEmissive(STONE));
            return NOTHING;
        }
    }

    private static final VertexConsumer NOTHING = new VertexConsumer() {
        @Override public VertexConsumer vertex(double x, double y, double z) { return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer uv(float u, float v) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void endVertex() {}
        @Override public void defaultColor(int r, int g, int b, int a) {}
        @Override public void unsetDefaultColor() {}
    };
}
