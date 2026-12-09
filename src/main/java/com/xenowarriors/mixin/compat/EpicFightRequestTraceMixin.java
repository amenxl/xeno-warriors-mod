package com.xenowarriors.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** (Tests) A skill request arriving at the server, before anything decides on it: its slot and kind - compat/epicfight/EfTrace. */
@Pseudo
@Mixin(targets = "yesman.epicfight.network.client.CPSkillRequest", remap = false)
public abstract class EpicFightRequestTraceMixin {
    @Inject(method = "handle", at = @At("HEAD"), remap = false, require = 0)
    private static void xenowarriors$traceArrival(yesman.epicfight.network.client.CPSkillRequest m,
                                                  java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> ctx, CallbackInfo ci) {
        com.xenowarriors.compat.epicfight.EfTrace.arrived(m);
    }
}
