package com.xenowarriors.client.foes;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.foes.SleepingDogEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** The Sleeping Dog, half again a wolf's size: eyes shut asleep, red when enraged. */
public class SleepingDogRenderer extends MobRenderer<SleepingDogEntity, SleepingDogModel> {
    private static final ResourceLocation SLEEP = XenoWarriors.id("textures/entity/sleeping_dog/sleeping.png"),
            AWAKE = XenoWarriors.id("textures/entity/sleeping_dog/awake.png"), RAGE = XenoWarriors.id("textures/entity/sleeping_dog/enraged.png");

    public SleepingDogRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SleepingDogModel(ctx.bakeLayer(SleepingDogModel.LAYER)), 0.8F);
    }

    @Override
    protected void scale(SleepingDogEntity e, PoseStack pose, float pt) { pose.scale(1.5F, 1.5F, 1.5F); }

    @Override
    public ResourceLocation getTextureLocation(SleepingDogEntity e) { return e.asleep() ? SLEEP : e.enraged() ? RAGE : AWAKE; }
}
