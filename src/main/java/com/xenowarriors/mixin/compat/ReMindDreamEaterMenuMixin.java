package com.xenowarriors.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Re:Mind's Dream Eaters menu: its Ability Links button has nothing behind it yet, and pressing it crashed the game. Now it does nothing. */
@Pseudo
@Mixin(targets = "online.remind.remind.client.gui.DreamEaterMenu", remap = false)
public abstract class ReMindDreamEaterMenuMixin {
    @Inject(method = "action", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void xenowarriors$nothingThere(String what, CallbackInfo ci) {
        if (what == null) ci.cancel();
    }
}
