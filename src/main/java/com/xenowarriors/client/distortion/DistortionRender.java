package com.xenowarriors.client.distortion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.client.ClientCharacterData;
import com.xenowarriors.distortion.Distortion;
import com.xenowarriors.you.YouSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Drawing made Distortions: a Corrupted Soul as its floating ball (under Lv 20, or flying on its own) - the same ball
 * the wild ones are; Demon Claw's red claw on its right hand; and over wild Distortions (and other players' / bots'
 * made ones) a small mark saying which they are - Vessel, Spell Caster or Corrupted Soul.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DistortionRender {
    private DistortionRender() {}

    private static final ResourceLocation SOUL = XenoWarriors.id("textures/entity/corrupted/corrupted_soul.png"),
            SOUL_EYES = XenoWarriors.id("textures/entity/corrupted/corrupted_soul_eyes.png");
    private static ModelPart ball;
    /** (Tests) balls drawn, claw frames, marks drawn. */
    public static int balls, claws, marks;

    private static ModelPart ball() {
        if (ball == null) ball = com.xenowarriors.client.corrupted.CorruptedSoulModel.create().bakeRoot();
        return ball;
    }

    /** The slot drawn for this player or bot avatar (null: not a made Distortion). */
    static YouSlot slot(AbstractClientPlayer p) {
        YouSlot s = ClientCharacterData.you(p);
        return s != null && s.distortion() ? s : null;
    }

    /** Drawn as its ball right now. */
    public static boolean ballNow(AbstractClientPlayer p) {
        YouSlot s = slot(p);
        if (s == null || Distortion.kind(s) != Distortion.Kind.SOUL || !s.possessing.isEmpty()) return false;
        if (ClientCharacterData.isPreviewing()) return false;                         // (menus show its body)
        if (p instanceof com.xenowarriors.client.bot.BotAvatar av && av.bot() != null)
            return av.bot().botLevel() < Distortion.BODY_LEVEL || av.bot().isNoGravity() && !av.bot().onGround();
        return s.dball;
    }

    /** A Corrupted Soul's ball: drawn instead of the body (before Epic Fight gets to it). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRender(RenderLivingEvent.Pre<?, ?> e) {
        if (!(e.getEntity() instanceof AbstractClientPlayer p) || p.isInvisible() || !ballNow(p)) return;
        e.setCanceled(true);
        balls++;
        PoseStack pose = e.getPoseStack();
        MultiBufferSource buf = e.getMultiBufferSource();
        float pt = e.getPartialTick(), age = p.tickCount + pt;
        pose.pushPose();
        pose.translate(0, 0.55 + Mth.sin(age * 0.12F) * 0.08, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180F - Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot)));
        pose.scale(-1F, -1F, 1F);
        pose.translate(0, -1.501F + 0.4F, 0);
        ModelPart root = ball(), head = root.getChild("head"), t1 = head.getChild("tail1"), t2 = t1.getChild("tail2"), t3 = t2.getChild("tail3");
        head.yRot = 0; head.xRot = 0;
        t1.yRot = Mth.sin(age * 0.2F) * 0.35F; t2.yRot = Mth.sin(age * 0.2F - 0.8F) * 0.45F; t3.yRot = Mth.sin(age * 0.2F - 1.6F) * 0.55F;
        int tint = YouSlot.validColour(slot(p).dBody) < 0 ? 0xFFFFFFFF : 0xFF000000 | slot(p).dBody;
        float r = ((tint >> 16) & 255) / 255F, g = ((tint >> 8) & 255) / 255F, b = (tint & 255) / 255F;
        root.render(pose, buf.getBuffer(RenderType.entityTranslucent(SOUL)), e.getPackedLight(), OverlayTexture.NO_OVERLAY, r, g, b, 1F);
        root.render(pose, buf.getBuffer(RenderType.eyes(SOUL_EYES)), 0xF000F0, OverlayTexture.NO_OVERLAY, 1F, 1F, 1F, 1F);
        pose.popPose();
    }

    // ------------------------------------------------------------------ Demon Claw

    /** Demon Claw: the right hand becomes a red claw - a thick red gauntlet with three hooked talons. */
    public static class ClawLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        private static final ResourceLocation TEX = XenoWarriors.id("textures/entity/demon_claw.png");
        private static ModelPart claw;

        public ClawLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

        static ModelPart claw() {
            if (claw == null) {
                MeshDefinition mesh = new MeshDefinition();
                var root = mesh.getRoot();
                var hand = root.addOrReplaceChild("hand", CubeListBuilder.create().texOffs(0, 0).addBox(-3.6F, 5.5F, -2.6F, 5.2F, 5F, 5.2F), PartPose.ZERO);
                for (int k = 0; k < 3; k++) {
                    float x = -3F + k * 1.7F;
                    var talon = hand.addOrReplaceChild("talon" + k, CubeListBuilder.create().texOffs(0, 12).addBox(-0.6F, 0F, -0.6F, 1.2F, 3.2F, 1.2F),
                            PartPose.offsetAndRotation(x + 0.6F, 10.3F, -1.8F, -0.35F, 0F, 0F));
                    talon.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(6, 12).addBox(-0.45F, 0F, -0.45F, 0.9F, 2.2F, 0.9F),
                            PartPose.offsetAndRotation(0F, 3F, 0F, -0.6F, 0F, 0F));
                }
                var thumb = hand.addOrReplaceChild("thumb", CubeListBuilder.create().texOffs(0, 12).addBox(-0.6F, 0F, -0.6F, 1.2F, 2.6F, 1.2F),
                        PartPose.offsetAndRotation(1.6F, 8.5F, -1.6F, -0.5F, 0F, -0.5F));
                thumb.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(6, 12).addBox(-0.45F, 0F, -0.45F, 0.9F, 1.8F, 0.9F), PartPose.offsetAndRotation(0F, 2.4F, 0F, -0.5F, 0F, 0F));
                hand.addOrReplaceChild("spikes", CubeListBuilder.create().texOffs(12, 12).addBox(-3.2F, 3F, 1.8F, 1F, 3F, 1F).addBox(-1.2F, 2.6F, 1.8F, 1F, 3.4F, 1F), PartPose.ZERO);
                claw = LayerDefinition.create(mesh, 32, 32).bakeRoot();
            }
            return claw;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, float limb, float limbAmt, float pt, float age, float yaw, float pitch) {
            YouSlot s = slot(p);
            if (s == null || s.dform != 3 || p.isInvisible()) return;
            claws++;
            pose.pushPose();
            getParentModel().rightArm.translateAndRotate(pose);
            claw().render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEX)), light, OverlayTexture.NO_OVERLAY);
            claw().render(pose, buffers.getBuffer(RenderType.eyes(TEX)), 0xF000F0, OverlayTexture.NO_OVERLAY, 0.6F, 0.15F, 0.15F, 0.5F);   // (a red glow)
            pose.popPose();
        }
    }

    // ------------------------------------------------------------------ the marks over Distortions

    private static final ResourceLocation[] MARK = {XenoWarriors.id("textures/gui/distortion/vessel.png"),
            XenoWarriors.id("textures/gui/distortion/caster.png"), XenoWarriors.id("textures/gui/distortion/soul.png")};

    /**
     * A mark over every Distortion near you (not your own body): which kind it is. Drawn after the world's entities
     * (not from their own render event: Epic Fight draws most mobs itself, and that event never fired for them).
     */
    @SubscribeEvent
    public static void onLevelStage(net.minecraftforge.client.event.RenderLevelStageEvent e) {
        if (e.getStage() != net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        var cam = e.getCamera().getPosition();
        float pt = e.getPartialTick();
        var buffers = mc.renderBuffers().bufferSource();
        boolean[] used = new boolean[MARK.length];
        for (var ent : mc.level.entitiesForRendering()) {
            if (!(ent instanceof LivingEntity le) || le == mc.player || le.isInvisible() || !le.isAlive() || le.distanceToSqr(cam) > 32 * 32) continue;
            if (le instanceof com.xenowarriors.client.bot.BotAvatar) continue;                                     // (a bot: drawn on its own entity)
            Distortion.Kind k = le instanceof AbstractClientPlayer ap ? Distortion.kind(slot(ap)) : Distortion.anyKind(le);
            if (k == null && le instanceof com.xenowarriors.bot.PartyBotEntity b && b.ownCharacter()) k = Distortion.kind(b.you());
            if (k == null) continue;
            marks++;
            used[k.ordinal()] = true;
            PoseStack pose = e.getPoseStack();
            pose.pushPose();
            double x = net.minecraft.util.Mth.lerp(pt, le.xo, le.getX()) - cam.x, y = net.minecraft.util.Mth.lerp(pt, le.yo, le.getY()) - cam.y, z = net.minecraft.util.Mth.lerp(pt, le.zo, le.getZ()) - cam.z;
            pose.translate(x, y + le.getBbHeight() + (le.hasCustomName() || le instanceof AbstractClientPlayer ? 0.85 : 0.55), z);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            float sz = 0.28F;
            pose.scale(-sz, -sz, sz);
            var m = pose.last().pose();
            var vc = buffers.getBuffer(RenderType.text(MARK[k.ordinal()]));
            int light = 0xF000F0;
            vc.vertex(m, -0.5F, -0.5F, 0).color(255, 255, 255, 255).uv(0, 0).uv2(light).endVertex();
            vc.vertex(m, -0.5F, 0.5F, 0).color(255, 255, 255, 255).uv(0, 1).uv2(light).endVertex();
            vc.vertex(m, 0.5F, 0.5F, 0).color(255, 255, 255, 255).uv(1, 1).uv2(light).endVertex();
            vc.vertex(m, 0.5F, -0.5F, 0).color(255, 255, 255, 255).uv(1, 0).uv2(light).endVertex();
            pose.popPose();
        }
        for (int i = 0; i < MARK.length; i++) if (used[i]) buffers.endBatch(RenderType.text(MARK[i]));   // (only ours: the rest of the batch is the world's)
    }
}
