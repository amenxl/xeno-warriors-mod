package com.xenowarriors.client.npc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xenowarriors.XenoWarriors;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * The gang's clothes (the user: "custom clothing for gang members so they're easier to tell apart"): a red bandana
 * tied round the head (its knot and tails at the back), and the gang's open jacket - dark purple with gold trim and
 * the gang's mark on the back - with its sleeves. Its Boss wears it in black and gold. Drawn over their own look.
 */
final class GangOutfit {
    private GangOutfit() {}

    private static final ResourceLocation BANDANA = XenoWarriors.id("textures/entity/npc/gang_bandana.png"),
            JACKET = XenoWarriors.id("textures/entity/npc/gang_jacket.png"), BOSS = XenoWarriors.id("textures/entity/npc/gang_jacket_boss.png");
    private static ModelPart head, body, rightArm, leftArm;

    private static void build() {
        if (head != null) return;
        MeshDefinition h = new MeshDefinition();
        h.getRoot().addOrReplaceChild("band", CubeListBuilder.create().texOffs(0, 0).addBox(-4.4F, -6.6F, -4.4F, 8.8F, 2.2F, 8.8F), PartPose.ZERO);
        h.getRoot().addOrReplaceChild("knot", CubeListBuilder.create().texOffs(0, 12).addBox(-1.2F, -6.4F, 4.2F, 2.4F, 1.8F, 1.2F), PartPose.ZERO);
        h.getRoot().addOrReplaceChild("tail_l", CubeListBuilder.create().texOffs(8, 12).addBox(0.2F, -5.0F, 4.6F, 1.4F, 3.2F, 0.4F), PartPose.rotation(0.25F, 0F, -0.25F));
        h.getRoot().addOrReplaceChild("tail_r", CubeListBuilder.create().texOffs(8, 12).addBox(-1.6F, -5.0F, 4.6F, 1.4F, 3.2F, 0.4F), PartPose.rotation(0.25F, 0F, 0.25F));
        head = LayerDefinition.create(h, 64, 32).bakeRoot();
        MeshDefinition b = new MeshDefinition();
        b.getRoot().addOrReplaceChild("jacket", CubeListBuilder.create().texOffs(0, 0).addBox(-4.35F, -0.2F, -2.35F, 8.7F, 12.6F, 4.7F), PartPose.ZERO);
        body = LayerDefinition.create(b, 64, 32).bakeRoot();
        MeshDefinition ra = new MeshDefinition();
        ra.getRoot().addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(32, 0).addBox(-3.35F, -2.3F, -2.35F, 4.7F, 8.2F, 4.7F), PartPose.ZERO);
        rightArm = LayerDefinition.create(ra, 64, 32).bakeRoot();
        MeshDefinition la = new MeshDefinition();
        la.getRoot().addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(32, 0).mirror().addBox(-1.35F, -2.3F, -2.35F, 4.7F, 8.2F, 4.7F), PartPose.ZERO);
        leftArm = LayerDefinition.create(la, 64, 32).bakeRoot();
    }

    static void render(PlayerModel<?> p, PoseStack pose, MultiBufferSource buffers, int light, int overlay, boolean armored, boolean boss) {
        build();
        var bandana = buffers.getBuffer(RenderType.entityCutoutNoCull(BANDANA));
        pose.pushPose(); p.head.translateAndRotate(pose); head.render(pose, bandana, light, overlay); pose.popPose();
        var jacket = buffers.getBuffer(RenderType.entityCutoutNoCull(boss ? BOSS : JACKET));
        float k = armored ? 1.22F : 1F;                                              // (a chestplate on - the Boss: the jacket goes on over it)
        pose.pushPose(); p.body.translateAndRotate(pose); pose.translate(0, 6F / 16F, 0); pose.scale(k, 1.02F, k); pose.translate(0, -6F / 16F, 0); body.render(pose, jacket, light, overlay); pose.popPose();
        pose.pushPose(); p.rightArm.translateAndRotate(pose); pose.scale(k, 1F, k); rightArm.render(pose, jacket, light, overlay); pose.popPose();
        pose.pushPose(); p.leftArm.translateAndRotate(pose); pose.scale(k, 1F, k); leftArm.render(pose, jacket, light, overlay); pose.popPose();
    }
}
