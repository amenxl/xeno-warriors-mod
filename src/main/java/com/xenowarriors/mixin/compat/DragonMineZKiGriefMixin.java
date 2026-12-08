package com.xenowarriors.mixin.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DragonMineZ's ki attacks don't break blocks where nothing may be broken (ModeRules.canGrief: the Tower - Journey and
 * story missions - VR, the side missions' arenas, the Hekublade realm), whatever its ki-griefing game rules say.
 */
@Pseudo
@Mixin(targets = "com.dragonminez.common.init.MainGameRules", remap = false)
public abstract class DragonMineZKiGriefMixin {
    @Inject(method = "canKiGrief", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void xenowarriors$noGrief(Level level, BlockPos pos, Entity source, CallbackInfoReturnable<Boolean> cir) {
        if (com.xenowarriors.modes.ModeRules.kiGriefDenied(level) || (level != null && !level.isClientSide && com.xenowarriors.home.HomeBases.protects(level, pos))) { com.xenowarriors.modes.ModeRules.kiGriefStopped++; cir.setReturnValue(false); }
        else if (com.xenowarriors.modes.ModeRules.kiHolds(level, pos)) cir.setReturnValue(false);   // (the Recarnet: tougher)
    }
}
