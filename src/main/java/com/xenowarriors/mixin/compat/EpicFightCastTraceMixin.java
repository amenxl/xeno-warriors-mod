package com.xenowarriors.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** (Tests) The client asking to use a skill (a basic attack is one): counted, with whether it could - compat/epicfight/EfTrace. */
@Pseudo
@Mixin(targets = "yesman.epicfight.skill.SkillContainer", remap = false)
public abstract class EpicFightCastTraceMixin {
    @Inject(method = "sendCastRequest", at = @At("RETURN"), remap = false, require = 0)
    private void xenowarriors$traceClient(yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch patch,
                                          yesman.epicfight.client.events.engine.ControlEngine engine,
                                          CallbackInfoReturnable<yesman.epicfight.world.entity.eventlistener.SkillCastEvent> cir) {
        com.xenowarriors.compat.epicfight.EfTrace.clientAsks++;
        var ev = cir.getReturnValue();
        if (ev != null && ev.isExecutable()) com.xenowarriors.compat.epicfight.EfTrace.clientOk++;
        Object self = this;
        com.xenowarriors.compat.epicfight.EfTrace.lastClient = (self instanceof yesman.epicfight.skill.SkillContainer c ? c.getSlot() + " " + c.getSkill() : "?")
                + (ev == null ? " no event" : " exec " + ev.isExecutable() + " canceled " + ev.isCanceled());
    }
}
