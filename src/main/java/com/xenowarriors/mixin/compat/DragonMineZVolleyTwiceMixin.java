package com.xenowarriors.mixin.compat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * DragonMineZ's ki volleys put every shot in the world twice (its setup adds it, then the volley adds it again). The
 * second try was refused, but each one still ran every mod's "entity joined" code and wrote a "UUID of added entity
 * already exists" warning - about 20,000 of them in one evening with bots in the party. The second try is skipped.
 */
@Pseudo
@Mixin(targets = "com.dragonminez.common.init.entities.ki.KiBlastEntity", remap = false)
public abstract class DragonMineZVolleyTwiceMixin {
    @Redirect(method = "onKiTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;m_7967_(Lnet/minecraft/world/entity/Entity;)Z", remap = false),
            remap = false, require = 0, expect = 0)
    private boolean xenowarriors$once(Level level, Entity shot) {
        return shot.isAddedToWorld() || level.addFreshEntity(shot);
    }
}
