package com.xenowarriors.client.compat.kk;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.compat.kk.Kk;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

/**
 * Kingdom Keys on the client: with the Xeno Warriors HUD on, Kingdom Keys' own HP, MP and Drive bars, its portrait,
 * party list and lock-on icon are hidden (Xeno Warriors' HUD shows your health, your Karma - its MP - and a Drive
 * gauge: client/KhHud). Xeno Warriors' lock-on is the one used: Kingdom Keys' spells and Shotlocks aim at it. No
 * Glide while you can fly.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class KkClient {
    private KkClient() {}

    /** Kingdom Keys' overlays the Xeno Warriors HUD replaces. */
    public static final Set<String> HIDDEN = Set.of("hp_bar", "mp_bar", "drive_bar", "lock_on", "party_info", "player_portrait");
    /** (Tests) overlays hidden. */
    public static int hidden;
    private static java.lang.reflect.Field lockOn;
    private static boolean lockOnBroken;

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onOverlay(RenderGuiOverlayEvent.Pre e) {
        var id = e.getOverlay().id();
        if (id.getNamespace().equals(Kk.MOD) && com.xenowarriors.client.rhythm.RhythmScreen.quiet()) { e.setCanceled(true); return; }   // (a Style of Life: the command menu was over its score and "Esc: stop")
        if (!id.getNamespace().equals(Kk.MOD) || !HIDDEN.contains(id.getPath()) || !com.xenowarriors.client.KhHud.active()) return;
        e.setCanceled(true);
        hidden++;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !Kk.loaded()) return;
        if (KkPathScreen.pending != null && net.minecraft.client.Minecraft.getInstance().screen == null && !com.xenowarriors.client.CutsceneGuardHud.showing() && !com.xenowarriors.client.XenoCutscene.active()) {   // (a path to pick, waiting for the screen to be free)
            net.minecraft.client.Minecraft.getInstance().setScreen(KkPathScreen.pending);
            KkPathScreen.pending = null;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (mc.player.getAbilities().mayfly && Kk.gliding(mc.player)) Kk.setGliding(mc.player, false);   // (the server stops it too)
        if (!lockOnBroken) {
            try {
                if (lockOn == null) lockOn = Class.forName("online.kingdomkeys.kingdomkeys.handler.InputHandler").getField("lockOn");
                var t = com.xenowarriors.client.LockOn.target();
                if (lockOn.get(null) != t) lockOn.set(null, t);
            } catch (Throwable t) {
                lockOnBroken = true;
                XenoWarriors.LOGGER.warn("Kingdom Keys compat: lock-on link failed ({})", t.toString());
            }
        }
    }

    // ------------------------------------------------------------------ the Drive gauge (client/KhHud draws it)

    /** Whether to draw the Drive gauge: Kingdom Keys installed and its data here. */
    public static boolean drive() { return Kk.loaded() && Minecraft.getInstance().player != null && Kk.cap(Minecraft.getInstance().player) != null; }

    public static float dp() { return (float) Kk.dp(Minecraft.getInstance().player); }
    public static float maxDp() { return (float) Math.max(1, Kk.maxDp(Minecraft.getInstance().player)); }
    public static boolean inForm() { return Kk.inDrive(Minecraft.getInstance().player); }
    /** In a Drive Form: its gauge is the Form Points left. */
    public static float fp() { return (float) Kk.fp(Minecraft.getInstance().player); }
}
