package com.xenowarriors.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fox Kin's Keen nose: while they sneak, creatures and players near them glow - on their own screen only. */
@Mixin(Minecraft.class)
public abstract class KeenNoseMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true, require = 0)
    private void xw$keenNose(Entity e, CallbackInfoReturnable<Boolean> cir) {
        if (com.xenowarriors.client.RaceClient.smells(e)) cir.setReturnValue(true);
    }
}
