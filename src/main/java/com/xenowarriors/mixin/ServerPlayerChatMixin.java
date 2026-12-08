package com.xenowarriors.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The mod's own news to a player goes to a pop-up instead of chat (ModChat decides). */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerChatMixin {
    @Inject(method = "sendSystemMessage(Lnet/minecraft/network/chat/Component;Z)V", at = @At("HEAD"), cancellable = true)
    private void xw$popup(Component c, boolean overlay, CallbackInfo ci) {
        if (!overlay && com.xenowarriors.ModChat.toPopup((ServerPlayer) (Object) this, c)) ci.cancel();
    }
}
