package com.xenowarriors.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Epic Fight + Epic Arsenal (TACZ guns): shooting leaves Epic Fight's combo counter below zero (Epic Arsenal counts its
 * alternating shots with it), and the next basic attack with a sword or fists then looks up "attack number -3" - which
 * throws on the server, and the attack is dropped without a word (the user's video: after a gun, clicks do nothing). Before
 * a basic attack is decided on, a counter that's out of range is put back to the first attack.
 */
@Pseudo
@Mixin(targets = "yesman.epicfight.skill.SkillContainer", remap = false, priority = 50)
public abstract class EpicFightComboFixMixin {
    @Inject(method = "requestCasting", at = @At("HEAD"), remap = false, require = 0)
    private void xenowarriors$fixComboCounter(yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch patch, net.minecraft.network.FriendlyByteBuf buf,
                                              CallbackInfoReturnable<Boolean> cir) {
        Object self = this;
        if (self instanceof yesman.epicfight.skill.SkillContainer c) com.xenowarriors.compat.epicfight.EfComboFix.check(c, patch);
    }
}
