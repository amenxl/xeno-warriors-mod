package com.xenowarriors.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** (Tests) The packets Epic Fight's controls queue for the server (a skill request among them) - compat/epicfight/EfTrace. */
@Pseudo
@Mixin(targets = "yesman.epicfight.client.events.engine.ControlEngine", remap = false)
public abstract class EpicFightClientTraceMixin {
    @Inject(method = "addPacketToSend", at = @At("HEAD"), remap = false, require = 0)
    private void xenowarriors$tracePacket(Object packet, CallbackInfo ci) {
        com.xenowarriors.compat.epicfight.EfTrace.packets++;
        com.xenowarriors.compat.epicfight.EfTrace.lastPacket = packet == null ? "null" : packet.getClass().getSimpleName();
    }
}
