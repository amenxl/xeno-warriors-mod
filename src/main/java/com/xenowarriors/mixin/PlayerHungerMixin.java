package com.xenowarriors.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The Everfull Fruit (item/EverfullFruitItem): everything that makes you hungry costs a quarter as much, forever. */
@Mixin(Player.class)
public abstract class PlayerHungerMixin {
    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float xenowarriors$everfull(float amount) {
        return amount * com.xenowarriors.item.EverfullFruitItem.scale((Player) (Object) this);
    }
}
