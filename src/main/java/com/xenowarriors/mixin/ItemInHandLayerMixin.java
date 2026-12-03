package com.xenowarriors.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xenowarriors.client.mikiko.MikikoAnimations;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While Mikiko has tossed his Hekublade in the air or slung it on his back, don't also draw it in his hand. */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void xenowarriors$hideTossedBlade(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm,
                                              PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (arm == entity.getMainArm() && (MikikoAnimations.bladeAwayFromHand(entity) || MikikoAnimations.swordShouldered(entity)
                || com.xenowarriors.client.mikiko.RopeBladeClient.handFree(entity))) {
            ci.cancel();
            return;
        }
        com.xenowarriors.client.mikiko.HekubladeRenderer.current = entity;     // so its crystals know whose blade it is
    }

    /** Down with a blade in hand (kneeling on it, a dagger driven into the ground, crawling): the blade turned to point into the ground. */
    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void xenowarriors$bladeDown(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm,
                                        PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (arm != entity.getMainArm()) return;
        float turn = com.xenowarriors.client.party.PartyClient.bladeTurn(entity);
        if (turn != 0F) pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(turn));
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void xenowarriors$doneArm(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm,
                                      PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        com.xenowarriors.client.mikiko.HekubladeRenderer.current = null;
    }
}
