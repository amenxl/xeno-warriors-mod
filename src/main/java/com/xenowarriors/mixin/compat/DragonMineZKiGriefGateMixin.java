package com.xenowarriors.mixin.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The same for DragonMineZ's terrain-destruction gate (its big ki blasts ask this one, block by block). See DragonMineZKiGriefMixin. */
@Pseudo
@Mixin(targets = "com.dragonminez.common.init.MainGameRules$KiGriefGate", remap = false)
public abstract class DragonMineZKiGriefGateMixin {
    @Shadow(remap = false) @Final private Level level;

    @Inject(method = "canGrief", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void xenowarriors$noGrief(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (com.xenowarriors.modes.ModeRules.kiGriefDenied(level) || (level != null && !level.isClientSide && pos != null && com.xenowarriors.home.HomeBases.protects(level, pos))) { com.xenowarriors.modes.ModeRules.kiGriefStopped++; cir.setReturnValue(false); }
        else if (com.xenowarriors.modes.ModeRules.kiHolds(level, pos)) cir.setReturnValue(false);   // (the Recarnet: tougher)
    }

    @Inject(method = "deniesEverything", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void xenowarriors$denyAll(CallbackInfoReturnable<Boolean> cir) {
        if (com.xenowarriors.modes.ModeRules.kiGriefDenied(level)) cir.setReturnValue(true);
    }
}
