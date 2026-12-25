package com.xenowarriors.client.menu;

import com.xenowarriors.XenoWarriors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * Where a menu was opened from, so its way back leads there (the user: Kingdom Hearts' abilities opened from Character
 * Customization went back to the main menu). Kept for the menus that can't be told: Kingdom Keys' and DragonMineZ's own
 * screens, the character select and your own warriors' screens. Moving between screens of the same kind keeps it.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CameFrom {
    private CameFrom() {}

    public static final String KK = "kk", DMZ = "dmz", SELECT = "select", YOU = "you";
    private static final Map<String, Screen> FROM = com.xenowarriors.client.ClientReset.track(new HashMap<>());
    private static boolean returning;

    private static String kind(Screen s) {
        if (s == null) return null;
        String n = s.getClass().getName();
        if (n.startsWith("online.kingdomkeys.kingdomkeys.client.gui.")) return KK;
        if (n.startsWith("com.dragonminez.client.gui.")) return DMZ;
        if (s instanceof com.xenowarriors.client.screen.CharacterSelectScreen) return SELECT;
        if (n.startsWith("com.xenowarriors.client.you.") || s instanceof com.xenowarriors.client.distortion.DistortionLookScreen) return YOU;
        return null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onOpen(ScreenEvent.Opening e) {
        String k = kind(e.getNewScreen());
        if (k == null || returning) return;
        Screen now = e.getCurrentScreen();
        if (now == null) { FROM.remove(k); return; }                              // (opened from the game: there's nothing to go back to)
        if (k.equals(kind(now)) || now instanceof com.xenowarriors.client.compat.kk.KhCrystalScreen c && k.equals(kind(c.parent()))) return;
        if (now.getClass().getName().startsWith("com.xenowarriors.") || kind(now) != null) FROM.put(k, now);
    }

    /** The menu this kind was opened from (null: the game). */
    public static Screen from(String kind) { return FROM.get(kind); }

    /** Goes back there - or to {@code otherwise} (null: the game). */
    public static void back(String kind, Screen otherwise) {
        Screen s = FROM.remove(kind);
        returning = true;
        try { Minecraft.getInstance().setScreen(s != null ? s : otherwise); } finally { returning = false; }
    }

    /** What the way back is called: the main menu by name, anything else "Back". */
    public static String label(String kind) { return from(kind) == null || from(kind) instanceof MainMenuScreen ? "◀ XW Menu" : "◀ Back"; }

    /** DragonMineZ's menu, opened from one of ours: a way back to it (it had none - closing it left you in the game). */
    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post e) {
        if (!DMZ.equals(kind(e.getScreen())) || from(DMZ) == null) return;
        String n = e.getScreen().getClass().getSimpleName();
        if (n.contains("Customization") || n.contains("RaceSelection")) return;       // (they have their own)
        e.addListener(Button.builder(Component.literal(label(DMZ)), b -> back(DMZ, new MainMenuScreen())).bounds(4, 4, 70, 16).build());
    }
}
