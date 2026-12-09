package com.xenowarriors.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** (Tests) The server deciding on a skill request (a basic attack is one): counted, with its answer - compat/epicfight/EfTrace. */
@Pseudo
@Mixin(targets = "yesman.epicfight.skill.SkillContainer", remap = false, priority = 100)   // (first: its HEAD sees every request, even ones another mod then answers itself)
public abstract class EpicFightSkillTraceMixin {
    @Inject(method = "requestCasting", at = @At("HEAD"), remap = false, require = 0)
    private void xenowarriors$traceServerHead(yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch patch, net.minecraft.network.FriendlyByteBuf buf,
                                              CallbackInfoReturnable<Boolean> cir) {
        Object self = this;
        com.xenowarriors.compat.epicfight.EfTrace.serverHead(self instanceof yesman.epicfight.skill.SkillContainer c ? c.getSlot() + " " + c.getSkill() : "?",
                buf == null ? -1 : buf.readableBytes(), buf != null && buf.readableBytes() >= 4 ? buf.getInt(buf.readerIndex()) : 0);
    }

    @Inject(method = "requestCasting", at = @At("RETURN"), remap = false, require = 0)
    private void xenowarriors$traceServer(yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch patch, net.minecraft.network.FriendlyByteBuf buf,
                                          CallbackInfoReturnable<Boolean> cir) {
        com.xenowarriors.compat.epicfight.EfTrace.serverAsks++;
        if (Boolean.TRUE.equals(cir.getReturnValue())) com.xenowarriors.compat.epicfight.EfTrace.serverOk++;
        Object self = this;
        com.xenowarriors.compat.epicfight.EfTrace.lastServer = (self instanceof yesman.epicfight.skill.SkillContainer c ? c.getSlot() + " " + c.getSkill() : "?") + " -> " + cir.getReturnValue();
    }
}
