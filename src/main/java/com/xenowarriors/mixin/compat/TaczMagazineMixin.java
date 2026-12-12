package com.xenowarriors.mixin.compat;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * TACZ: a gun's magazine size (with its extended-mag attachment) grows with its holder's gun level - +1% a level, up
 * to 999 (GunLevel.magazine). Everything in TACZ asks this one method (reloading, the ammo HUD, the tooltip), so the
 * bigger magazine is the same everywhere. The level rides on the gun itself (GunLevel.MAG_LV), set while it's held.
 * (Skipped quietly when TACZ isn't there.)
 */
@Pseudo
@Mixin(targets = "com.tacz.guns.util.AttachmentDataUtils", remap = false)
public abstract class TaczMagazineMixin {
    @Inject(method = "getAmmoCountWithAttachment", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void xenowarriors$gunLevelMagazine(ItemStack gun, @Coerce Object gunData, CallbackInfoReturnable<Integer> cir) {
        int base = cir.getReturnValueI();
        int m = com.xenowarriors.compat.GunLevel.magazine(gun, base);
        if (m != base) cir.setReturnValue(m);
    }
}
