package com.xenowarriors.client;

import com.xenowarriors.XenoWarriors;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Refontnet, the show's font, for everything the mod draws: its screens, its HUD and its pop-ups (never the game's
 * chat or other mods' screens). While one of ours is drawing, the game's default font is swapped for it (FontMixin) -
 * text and the widths the layouts measure alike. Symbols it doesn't have fall back to the game's font.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ModFont {
    private ModFont() {}

    public static final ResourceLocation ID = XenoWarriors.id(NewLook.on(NewLook.FONT) ? "refontnet_level" : "refontnet");
    /** Drawing something of ours right now. */
    public static boolean active;
    /** (Tests / a setting) off: the game's own font everywhere. */
    public static boolean enabled = true;

    static boolean ours(Object o) { return o != null && o.getClass().getName().startsWith("com.xenowarriors."); }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenPre(ScreenEvent.Render.Pre e) { active = enabled && ours(e.getScreen()); }

    @SubscribeEvent
    public static void onScreenPost(ScreenEvent.Render.Post e) { active = false; }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onOverlayPre(RenderGuiOverlayEvent.Pre e) { active = enabled && XenoWarriors.MOD_ID.equals(e.getOverlay().id().getNamespace()); }

    @SubscribeEvent
    public static void onOverlayPost(RenderGuiOverlayEvent.Post e) { active = false; }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFrame(RenderGuiEvent.Pre e) { active = false; }   // (a frame starts: nothing of ours yet)
}
