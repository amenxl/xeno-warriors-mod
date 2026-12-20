package com.xenowarriors.client.foes;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.foes.SleepingDogEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * The Sleeping Dog: a big, chunky dog - body, head with a snout and floppy ears, four legs and a tail. Asleep it lies
 * curled on the ground (legs tucked, chin down, tail round, breathing slowly); awake it stands and trots; enraged it
 * runs with its head low.
 */
public class SleepingDogModel extends HierarchicalModel<SleepingDogEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(XenoWarriors.id("sleeping_dog"), "main");
    private final ModelPart root, body, head, legFL, legFR, legBL, legBR, tail;

    public SleepingDogModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.legFL = root.getChild("leg_fl");
        this.legFR = root.getChild("leg_fr");
        this.legBL = root.getChild("leg_bl");
        this.legBR = root.getChild("leg_br");
        this.tail = root.getChild("tail");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -3, -5, 6, 6, 10), PartPose.offset(0, 15, 0));
        PartDefinition head = r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(32, 0).addBox(-3, -3, -3, 6, 6, 5), PartPose.offset(0, 13, -6));
        head.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(32, 12).addBox(-1.5F, 0, -6, 3, 3, 3), PartPose.ZERO);
        head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(56, 0).addBox(-3, -4, -1, 2, 3, 1), PartPose.rotation(0, 0, -0.35F));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(56, 4).addBox(1, -4, -1, 2, 3, 1), PartPose.rotation(0, 0, 0.35F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 16).addBox(-1, 0, -1, 2, 6, 2);
        r.addOrReplaceChild("leg_fl", leg, PartPose.offset(-2, 18, -3.5F));
        r.addOrReplaceChild("leg_fr", leg, PartPose.offset(2, 18, -3.5F));
        r.addOrReplaceChild("leg_bl", leg, PartPose.offset(-2, 18, 3.5F));
        r.addOrReplaceChild("leg_br", leg, PartPose.offset(2, 18, 3.5F));
        r.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(8, 16).addBox(-1, 0, -1, 2, 6, 2), PartPose.offsetAndRotation(0, 13, 5, 0.9F, 0, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override public ModelPart root() { return root; }

    @Override
    public void setupAnim(SleepingDogEntity e, float limbSwing, float limbAmt, float age, float yaw, float pitch) {
        if (e.asleep()) {
            float breathe = Mth.sin(age * 0.08F) * 0.35F;
            body.y = 20 + breathe; body.xRot = 0;
            head.y = 20.5F; head.z = -6.5F; head.xRot = 0.15F; head.yRot = 0.35F; head.zRot = 0.2F;
            for (ModelPart l : new ModelPart[]{legFL, legFR}) { l.y = 22; l.xRot = -Mth.HALF_PI; l.z = -4; }   // (front paws out ahead)
            for (ModelPart l : new ModelPart[]{legBL, legBR}) { l.y = 22; l.xRot = -Mth.HALF_PI; l.z = 2; }    // (back legs tucked under)
            tail.y = 21; tail.z = 4.5F; tail.xRot = 1.45F; tail.yRot = 0.9F;
            return;
        }
        boolean rage = e.enraged();
        body.y = 15; body.xRot = 0;
        head.y = rage ? 14.5F : 13; head.z = -6; head.zRot = 0;
        head.yRot = yaw * Mth.DEG_TO_RAD;
        head.xRot = pitch * Mth.DEG_TO_RAD + (rage ? 0.35F : 0F);
        float sp = rage ? 1.0F : 0.6662F;
        legFL.y = legFR.y = legBL.y = legBR.y = 18;
        legFL.z = legFR.z = -3.5F; legBL.z = legBR.z = 3.5F;
        legFL.xRot = Mth.cos(limbSwing * sp) * 1.4F * limbAmt;
        legBR.xRot = legFL.xRot;
        legFR.xRot = Mth.cos(limbSwing * sp + Mth.PI) * 1.4F * limbAmt;
        legBL.xRot = legFR.xRot;
        tail.y = 13; tail.z = 5;
        tail.xRot = rage ? 1.5F : 0.9F + Mth.sin(age * 0.1F) * 0.1F;
        tail.yRot = rage ? 0F : Mth.sin(age * 0.6F) * 0.4F;                     // (wagging, unless it's angry)
        if (attackTime > 0) head.xRot += Mth.sin(attackTime * Mth.PI) * 0.6F;    // (the bite)
    }
}
