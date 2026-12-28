package com.xenowarriors.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** TEMPORARY. */
@Mixin(Entity.class)
public abstract class TraceYawMixin {
    @Shadow public abstract float getYRot();
    @Inject(method = "setYRot", at = @At("HEAD"))
    private void xw$trace(float y, CallbackInfo ci) {
        if (com.xenowarriors.compat.OwnHits.traceYaw && (Object) this instanceof net.minecraft.world.entity.player.Player && Math.abs(net.minecraft.util.Mth.wrapDegrees(y - getYRot())) > 0.5F) {
            StringBuilder b = new StringBuilder();
            var st = Thread.currentThread().getStackTrace();
            for (int i = 2; i < Math.min(st.length, 14); i++) b.append(' ').append(st[i].getClassName().replaceAll(".*\\.", "")).append('.').append(st[i].getMethodName());
            com.xenowarriors.XenoWarriors.LOGGER.info("XW-TEST yawtrace {} {} -> {}:{}", getClass().getSimpleName(), getYRot(), y, b);
        }
    }
}
