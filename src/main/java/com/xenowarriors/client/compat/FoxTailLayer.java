package com.xenowarriors.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.ClientCharacterData;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** DragonMineZ compatibility: a Saiyan Mikiko grows a bushy fox tail (orange with a white tip) instead of a Saiyan tail. */
public class FoxTailLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(XenoWarriors.id("fox_tail"), "main");
    private static final ResourceLocation TEX = XenoWarriors.id("textures/entity/character/fox_tail.png");
    private static final ResourceLocation RED = XenoWarriors.id("textures/entity/character/fox_tail_red.png");

    /** Origins outfits: young Mikiko still had his red fox tail out. */
    public static boolean outfitTail(AbstractClientPlayer p) {
        int o = ClientCharacterData.mikikoOutfit(p);
        return o == ClientCharacterData.ORIGINS_1 || o == ClientCharacterData.ORIGINS_2;
    }
    private final ModelPart tail, mid, tip;

    public FoxTailLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(LAYER);
        this.tail = root.getChild("tail");
        this.mid = tail.getChild("mid");
        this.tip = mid.getChild("tip");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        PartDefinition t = r.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, 0, -1.5F, 3, 5, 3),
                PartPose.offset(0, 10.5F, 2.2F));
        PartDefinition m = t.addOrReplaceChild("mid", CubeListBuilder.create().texOffs(12, 0).addBox(-2.5F, 0, -2.5F, 5, 6, 5),
                PartPose.offset(0, 4.2F, 0));
        m.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(0, 11).addBox(-2, 0, -2, 4, 4, 4), PartPose.offset(0, 5.5F, 0));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float yaw, float pitch) {
        var ys = com.xenowarriors.client.you.YouFeatures.of(p);
        if (ys != null && ys.foxTail()) {                                              // a made Fox Kin: their own tail
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            YouTails.render(pose, buffers, light, p, ys, parts -> posed(parts[0], parts[1], parts[2], p, limbSwing, limbSwingAmount, partialTick, age));
            pose.popPose();
            return;
        }
        ResourceLocation tex = posed(tail, mid, tip, p, limbSwing, limbSwingAmount, partialTick, age);
        if (tex == null) return;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        tail.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(tex)), light, LivingEntityRenderer.getOverlayCoords(p, 0F));
        pose.popPose();
    }

    private static ModelPart efTail;

    /**
     * On Epic Fight's body (see DetailPatchedLayer): the pose stack already sits in the vanilla body's space (on Epic
     * Fight's animated torso bone), so the tail is there in every Epic Fight animation too (the user's video: it
     * vanished while he held a weapon).
     */
    public static boolean renderOnBody(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, float partialTick) {
        if (efTail == null) {
            try { efTail = net.minecraft.client.Minecraft.getInstance().getEntityModels().bakeLayer(LAYER).getChild("tail"); }
            catch (Throwable t) { return false; }
        }
        ModelPart mid = efTail.getChild("mid");
        float age = p.tickCount + partialTick;
        var ys = com.xenowarriors.client.you.YouFeatures.of(p);
        if (ys != null && ys.foxTail()) {
            float ls = p.walkAnimation.position(partialTick), la = Math.min(1F, p.walkAnimation.speed(partialTick));
            return YouTails.render(pose, buffers, light, p, ys, parts -> posed(parts[0], parts[1], parts[2], p, ls, la, partialTick, age));
        }
        ResourceLocation tex = posed(efTail, mid, mid.getChild("tip"), p, p.walkAnimation.position(partialTick),
                Math.min(1F, p.walkAnimation.speed(partialTick)), partialTick, age);
        if (tex == null) return false;
        efTail.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(tex)), light, LivingEntityRenderer.getOverlayCoords(p, 0F));
        return true;
    }

    /** Poses the tail for this frame; its texture, or null when he has no tail out. */
    private static ResourceLocation posed(ModelPart tail, ModelPart mid, ModelPart tip, AbstractClientPlayer p, float limbSwing, float limbSwingAmount,
                                          float partialTick, float age) {
        if (p.isInvisible()) return null;
        var ys = com.xenowarriors.client.you.YouFeatures.of(p);
        boolean foxKin = ys != null && ys.race == com.xenowarriors.character.Race.FOX_KIN;
        if (!foxKin && ClientCharacterData.get(p) != CharacterType.MIKIKO) return null;
        boolean outfit = foxKin || outfitTail(p);
        if (!outfit && !(DmzCompat.tail(p) && !DmzForms.giantFox(p))) return null;
        if (DmzForms.giantFox(p)) return null;
        float run = com.xenowarriors.client.FoxRun.weight(p);
        // sticks out behind and sways - livelier when he runs
        float sway = Mth.sin(age * 0.12F) * 0.25F + Mth.sin(limbSwing * 0.6F) * 0.3F * limbSwingAmount;
        tail.xRot = 0.95F + limbSwingAmount * 0.4F + Mth.sin(age * 0.07F) * 0.06F + run * 0.5F;   // streams out behind on all fours
        tail.yRot = sway;
        tail.zRot = 0F;
        mid.xRot = -0.25F + Mth.sin(age * 0.09F + 0.6F) * 0.08F;
        // keep it out of the ground: sitting / landing low it lies out behind him and curls up and round;
        // crouching lifts it, riding and lying down it rests along his body, swimming and flying it streams out straight
        float low = Mth.clamp(com.xenowarriors.client.mikiko.MikikoAnimations.lowered(p, partialTick) / 0.5F, 0F, 1F);
        if (low > 0F) {
            tail.xRot = Mth.lerp(low, tail.xRot, 1.55F);
            tail.yRot = Mth.lerp(low, tail.yRot, 0.55F + sway * 0.3F);
            mid.xRot = Mth.lerp(low, mid.xRot, -0.45F);
        }
        if (p.isCrouching()) tail.xRot += 0.35F;
        if (p.isPassenger()) { tail.xRot = 1.5F; mid.xRot = -0.3F; }
        if (p.isSleeping()) { tail.xRot = 0.2F; tail.yRot = 0.35F; mid.xRot = -0.1F; sway = 0F; }
        if (p.isSwimming() || p.isFallFlying() || com.xenowarriors.client.FlightTracker.isFlying(p)) {
            tail.xRot = 1.45F + Mth.sin(age * 0.3F) * 0.05F;
            mid.xRot = -0.05F;
        }
        mid.yRot = sway * 0.6F;
        tip.xRot = -0.2F;
        tip.yRot = sway * 0.4F;
        return com.xenowarriors.client.race.GoldTint.maybe(outfit ? RED : TEX, p);      // (Super Saiyan: a gold tail)
    }
}
