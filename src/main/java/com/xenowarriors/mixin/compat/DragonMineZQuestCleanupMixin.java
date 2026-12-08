package com.xenowarriors.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * DragonMineZ crash fix: when a player changes world, DragonMineZ removes their mission enemies from the world they
 * left - while still walking through that world's list of entities, so removing one breaks the walk
 * (ArrayIndexOutOfBoundsException in the server tick: the game crashed leaving a race arena, a story place, a portal).
 * It walks a copy of the list instead. (The name is the runtime one: DragonMineZ calls ServerLevel.getAllEntities.)
 */
@Pseudo
@Mixin(targets = "com.dragonminez.server.events.EntitiesEvents", remap = false)
public abstract class DragonMineZQuestCleanupMixin {
    @Redirect(method = "cleanupQuestEntities", remap = false, require = 0,
            at = @At(value = "INVOKE", remap = false, target = "Lnet/minecraft/server/level/ServerLevel;m_8583_()Ljava/lang/Iterable;"))
    private static Iterable<net.minecraft.world.entity.Entity> xenowarriors$copy(net.minecraft.server.level.ServerLevel level) {
        java.util.List<net.minecraft.world.entity.Entity> l = new java.util.ArrayList<>();
        for (net.minecraft.world.entity.Entity e : level.getAllEntities()) l.add(e);
        com.xenowarriors.compat.DmzQuests.cleanupCopies++;
        return l;
    }
}
