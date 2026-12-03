package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * (focus "packmikihurt") Mikiko hurt (half and a quarter health) in each outfit, holding food and holding a dagger, out of
 * battle mode and in it - pictures, and the log is checked for textures that failed to load (the purple-and-black body).
 */
final class PackMikiHurtTests {
    private PackMikiHurtTests() {}

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.character.Seasons.set(p.server, 3)), 5));
        l.add(new Step(null, () -> UiTest.character(CharacterType.MIKIKO), 40));
        l.add(new Step(null, () -> PackTests.server(p -> { PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.setYRot(0); p.setXRot(10); }), 20));
        for (int hand = 0; hand < 2; hand++) {
            boolean dagger = hand == 1;
            l.add(new Step(null, () -> {
                PackTests.server(p -> p.getInventory().setItem(p.getInventory().selected, dagger
                        ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD) : new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_COD)));
                mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                try { var pp = yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch(); if (pp != null) { if (dagger) pp.toEpicFightMode(true); else pp.toVanillaMode(true); } } catch (Throwable ignored) {}
            }, 20));
            for (int o = 0; o < 5; o++) for (int h = 0; h < 2; h++) {
                int oo = o; float hp = h == 0 ? 0.45F : 0.2F;
                l.add(new Step(null, () -> PackTests.server(p -> {
                    p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.outfit = oo);
                    com.xenowarriors.character.CharacterManager.syncToTrackingAndSelf(p);
                    p.setHealth(p.getMaxHealth() * hp);
                }), 20));
                l.add(new Step("mikihurt_o" + oo + "_hp" + (h == 0 ? "45" : "20") + (dagger ? "_ef" : ""), () -> {}, 3));
            }
        }
        l.add(new Step(null, () -> {
            PackTests.server(p -> { p.setHealth(p.getMaxHealth()); p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.outfit = 0); });
            mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.hideGui = false;
        }, 5));
    }
}
