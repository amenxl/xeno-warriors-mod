package com.xenowarriors.client.vehicle;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.vehicle.VehicleControls;
import com.xenowarriors.vehicle.VehicleEntity;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The driver's extra keys: helicopter climb (jump) and descend (sprint key) - the same keys you already use. */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class VehicleClient {
    private VehicleClient() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        boolean driving = mc.player != null && mc.player.getVehicle() instanceof VehicleEntity v && v.getControllingPassenger() == mc.player;
        VehicleControls.up = driving && mc.screen == null && mc.options.keyJump.isDown();
        VehicleControls.down = driving && mc.screen == null && mc.options.keySprint.isDown();
    }

    /** Driving a Garage vehicle with Nitro: its fuel, a small bar over the hotbar (orange while boosting). */
    @SubscribeEvent
    public static void onHud(net.minecraftforge.client.event.RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.HOTBAR.type()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !(mc.player.getVehicle() instanceof VehicleEntity v) || v.getControllingPassenger() != mc.player
                || !com.xenowarriors.vehicle.Garage.nitro(v.upgrades())) return;
        var g = event.getGuiGraphics();
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        int x = w / 2 - 40, y = h - 60, bw = 80;
        g.fill(x - 1, y - 1, x + bw + 1, y + 4, 0xC0000000);
        g.fill(x, y, x + Math.round(bw * v.nitroFuel / 100F), y + 3, v.boosting ? 0xFFFF8A20 : 0xFF40C0FF);
        g.drawCenteredString(mc.font, "NITRO", w / 2, y - 10, v.boosting ? 0xFFFFA040 : 0xFFB0E0FF);
    }
}
