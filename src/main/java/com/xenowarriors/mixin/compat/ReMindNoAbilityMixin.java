package com.xenowarriors.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Going into (or out of) a Drive Form with no growth ability at its level, Kingdom Keys announces "equipped: nothing",
 * and Re:Mind's handler threw on it - so the form's other abilities were never given (or never taken away again).
 */
@Pseudo
@Mixin(targets = "online.remind.remind.handler.EntityEventsRM", remap = false)
public abstract class ReMindNoAbilityMixin {
    @Inject(method = {"equipAbility", "unequipAbility"}, at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void xenowarriors$none(@Coerce Object event, CallbackInfo ci) {
        if (com.xenowarriors.compat.kk.KkAbilityEvents.none(event)) ci.cancel();
    }
}
