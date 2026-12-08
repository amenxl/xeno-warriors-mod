package com.xenowarriors.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

/** While the mod draws its own screens, HUD and pop-ups, the default font is its own (client.ModFont). */
@Mixin(Font.class)
public abstract class FontMixin {
    @Shadow @Final private Function<ResourceLocation, FontSet> fonts;

    @Inject(method = "getFontSet", at = @At("HEAD"), cancellable = true)
    private void xw$modFont(ResourceLocation id, CallbackInfoReturnable<FontSet> cir) {
        if (com.xenowarriors.client.ModFont.active && net.minecraft.network.chat.Style.DEFAULT_FONT.equals(id))
            cir.setReturnValue(this.fonts.apply(com.xenowarriors.client.ModFont.ID));
    }
}
