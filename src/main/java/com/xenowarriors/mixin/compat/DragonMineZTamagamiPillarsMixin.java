package com.xenowarriors.mixin.compat;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A DragonMineZ crash fix (the user's game, Dec 4 2026): the world boss Tamagami Number 3 goes through its list of
 * pillars while they erupt, and hitting someone with one can add to that same list part-way through - a
 * ConcurrentModificationException that crashes the game. Its list becomes one that can be changed while it's being
 * gone through (each pass sees the pillars as they were when it started); nothing else about the boss changes.
 */
@Pseudo
@Mixin(targets = "com.dragonminez.common.init.entities.worldboss.AllWorldBossesEntity$Tamagami3", remap = false)
public abstract class DragonMineZTamagamiPillarsMixin {
    @Shadow(remap = false) @Mutable @Final private List<Object> pillars;

    private void xenowarriors$safeList() {
        if (pillars != null && !(pillars instanceof CopyOnWriteArrayList)) pillars = new CopyOnWriteArrayList<>(pillars);
    }

    @Inject(method = "tickPillars", at = @At("HEAD"), remap = false, require = 0)
    private void xenowarriors$tick(CallbackInfo ci) { xenowarriors$safeList(); }

    @Inject(method = "eruptPillars", at = @At("HEAD"), remap = false, require = 0)
    private void xenowarriors$erupt(CallbackInfo ci) { xenowarriors$safeList(); }
}
