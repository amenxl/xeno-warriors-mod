package com.xenowarriors.mixin.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Kingdom Keys spells need their element's crystal set in your Spell Crystals (compat.kk.KhCrystals) - unless your
 * character is of that element. Stopped here, before the spell takes any MP, however it's cast (its command menu,
 * a shortcut, or one of our skill slots).
 */
@Pseudo
@Mixin(targets = "online.kingdomkeys.kingdomkeys.magic.Magic", remap = false)
public abstract class KkMagicMixin {
    @Inject(method = "onUse", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void xenowarriors$crystal(Player player, Player caster, int level, LivingEntity target, CallbackInfo ci) {
        if (player == null || player.level().isClientSide) return;
        String spell = null;
        try { spell = String.valueOf(this.getClass().getMethod("getRegistryName").invoke(this)); } catch (Throwable ignored) {}
        if (spell != null && !com.xenowarriors.compat.kk.KhCrystals.mayCast(player, spell)) ci.cancel();
    }
}
