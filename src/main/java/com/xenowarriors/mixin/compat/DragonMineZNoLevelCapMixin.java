package com.xenowarriors.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DragonMineZ's level cap gone (the user: "just completely remove the level cap"). DragonMineZ stops you at level
 * {@code maxValue} (10,000) - your stats' total can't pass six times that, so there's nothing left to put points in.
 * Here there's always room for more points, and the level keeps counting up the same way past it (it's the same
 * number as DragonMineZ's own up to the old cap). Only when DragonMineZ is installed; see compat.DmzNoLevelCap.
 */
@Pseudo
@Mixin(targets = "com.dragonminez.common.stats.StatsData", remap = false)
public abstract class DragonMineZNoLevelCapMixin {
    @Inject(method = "getConfiguredMaxTotalStats", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void xenowarriors$noTotalCap(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(Integer.MAX_VALUE);
    }

    @Inject(method = "isMaxLevelValueInsteadOfStats", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void xenowarriors$noStatCap(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(true);                                             // (the max value never caps a single stat either)
    }

    @Inject(method = "getLevel", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void xenowarriors$noLevelCap(CallbackInfoReturnable<Integer> cir) {
        int l = com.xenowarriors.compat.DmzNoLevelCap.level(this);
        if (l > 0) cir.setReturnValue(l);
    }
}
