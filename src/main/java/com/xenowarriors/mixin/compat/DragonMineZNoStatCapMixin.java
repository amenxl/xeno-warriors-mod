package com.xenowarriors.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** DragonMineZ: no stat is held at the max value either (with the level cap gone - DragonMineZNoLevelCapMixin). */
@Pseudo
@Mixin(targets = "com.dragonminez.common.stats.character.Stats", remap = false)
public abstract class DragonMineZNoStatCapMixin {
    @Inject(method = "clampStatValue", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void xenowarriors$noStatCap(int value, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(Math.max(0, value));
    }
}
