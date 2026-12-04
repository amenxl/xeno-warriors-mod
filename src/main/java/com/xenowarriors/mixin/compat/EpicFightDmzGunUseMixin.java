package com.xenowarriors.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Epic Fight: with its guard on the right mouse button it can cancel using the held item (when its guard could run
 * instead). Holding one of our Dragon Ball guns, a right-click always fires it (client/OurClicks.dmzGun).
 */
@Pseudo
@Mixin(targets = "yesman.epicfight.client.events.engine.ControlEngine$Events", remap = false)
public abstract class EpicFightDmzGunUseMixin {
    @Inject(method = "interactionEvent", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void xenowarriors$dmzGunFires(net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered e, CallbackInfo ci) {
        if (e.isUseItem() && com.xenowarriors.client.OurClicks.dmzGun(net.minecraft.client.Minecraft.getInstance().player)) {
            com.xenowarriors.client.OurClicks.dmzGunUses++;
            ci.cancel();
        }
    }
}
