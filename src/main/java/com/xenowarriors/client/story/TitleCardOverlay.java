package com.xenowarriors.client.story;

import com.xenowarriors.XenoWarriors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * A character's title card (story.StoryCards): it slides in from the side, holds a moment and fades - over the HUD, and
 * over the story's dialogue too. Several come one after another. It says it's yours now (unlocked), and a click skips
 * it (the next one, if any, comes on); while one's up a story fight waits (StoryRun).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TitleCardOverlay {
    private TitleCardOverlay() {}

    static final int IN = 7, HOLD = 55, OUT = 10, LENGTH = IN + HOLD + OUT;
    private static final Deque<String> QUEUE = new ArrayDeque<>();
    private static String now;
    private static long started;
    /** (Tests) cards shown here. */
    public static int count;
    public static String showing() { return now; }

    public static void queue(String card) {
        if (card == null || card.isEmpty() || QUEUE.size() > 6) return;
        QUEUE.add(card);
    }

    private static float age(Minecraft mc, float pt) {
        long t = mc.level == null ? 0 : mc.level.getGameTime();
        if (now == null || t - started > LENGTH) {
            now = QUEUE.poll();
            if (now == null) return -1;
            started = t;
            count++;
            if (mc.player != null) mc.player.playSound(net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 0.8F);
        }
        return t - started + pt;
    }

    private static void draw(GuiGraphics g, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (com.xenowarriors.client.rhythm.RhythmScreen.quiet() || MissionLoadingScreen.up()) { if (now != null) started = mc.level.getGameTime() - IN; return; }   // (nor over a mission's loading screen)   // (not over a Style of Life's notes: it waits - and comes back in full after)
        float a = age(mc, pt);
        if (a < 0 || now == null) return;
        int sw = g.guiWidth(), sh = g.guiHeight();
        int w = Math.min(sw - 20, Math.max(200, sw * 3 / 5)), h = w * 9 / 16;
        if (h > sh - 20) { h = sh - 20; w = h * 16 / 9; }
        // someone's talking: smaller, all of it above the dialogue box (it used to cover what they said)
        boolean talk = mc.screen instanceof StoryDialogueScreen;
        int room = sh - StoryDialogueScreen.BOX - 26;
        if (talk && h > room) { h = Math.max(60, room); w = h * 16 / 9; }
        float slide = a < IN ? 1F - Mth.clamp(a / IN, 0F, 1F) : 0F;
        float alpha = a > IN + HOLD ? 1F - Mth.clamp((a - IN - HOLD) / OUT, 0F, 1F) : 1F;
        float ease = slide * slide;
        int x = (sw - w) / 2 - Math.round(ease * (sw + w) / 2F), y = talk ? Math.max(4, (room - h) / 2 + 4) : (sh - h) / 2 - sh / 10;
        ResourceLocation tex = XenoWarriors.id("textures/gui/titlecard/" + now + ".png");
        g.pose().pushPose();
        g.pose().translate(0, 0, 900);                                              // (over the dialogue box)
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor(1F, 1F, 1F, alpha);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, ((int) (alpha * 200) << 24));
        g.blit(tex, x, y, w, h, 0, 0, 640, 360, 640, 360);
        g.setColor(1F, 1F, 1F, 1F);
        int ta = Math.max(4, (int) (alpha * 255)) << 24;                           // (what it is: unlocked, and that a click skips it)
        String un = "TITLE CARD UNLOCKED: " + name(now);
        if (talk) un += "  -  click to skip";
        int lw = mc.font.width(un) + 12;
        int ly = Math.min(y + h + 4, sh - 32);                                       // (a small window: over the card's foot)
        g.fill(x + (w - lw) / 2, ly, x + (w + lw) / 2, ly + (talk ? 15 : 28), ((int) (alpha * 190) << 24));
        g.drawCenteredString(mc.font, un, x + w / 2, ly + 3, ta | 0xFFD84A);
        if (!talk) g.drawCenteredString(mc.font, "Click to skip", x + w / 2, ly + 16, ta | 0xC8C8C8);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        g.pose().popPose();
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHud(RenderGuiEvent.Post e) { if (Minecraft.getInstance().screen == null) draw(e.getGuiGraphics(), e.getPartialTick()); }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onScreen(ScreenEvent.Render.Post e) { draw(e.getGuiGraphics(), e.getPartialTick()); }

    /** A card's name for the line under it: "rhalix_s2" -> "Rhalix (Season 2)", "id_max" -> "Max's ID", the storylines' logos. */
    public static String name(String card) {
        switch (card) {
            case "xwr_ff": return "Freedom Fighters";
            case "xwr_sp": return "Sky Patrol";
            case "xwr_sr": return "SR";
            case "xwr_gov": return "The Government";
            case "recarnetwork": return "Recarnetwork";
            case "rhalix_lunar": return "Rhalix (Moon Goddess Apprentice)";
            case "mikiko_young": return "Young Mikiko";
            default: break;
        }
        String k = card, extra = "";
        if (k.startsWith("id_")) { k = k.substring(3); extra = "'s ID"; }
        if (k.endsWith("_s2")) { k = k.substring(0, k.length() - 3); extra = " (Season 2)"; }
        StringBuilder b = new StringBuilder();
        for (String part : k.split("_")) if (!part.isEmpty()) b.append(b.length() == 0 ? "" : " ").append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        return b + extra;
    }

    /** (Tests) cards clicked away. */
    public static int skipped;

    /** A click while one's up: it goes (quickly fading), the next comes on; the server hears what's left. */
    public static boolean skip() {
        Minecraft mc = Minecraft.getInstance();
        if (now == null || mc.level == null) return false;
        long t = mc.level.getGameTime();
        if (t - started > LENGTH) return false;
        if (t - started < IN + HOLD) started = t - (IN + HOLD) - OUT / 2;         // (straight to a quick fade)
        skipped++;
        int left = (int) Math.max(0, LENGTH - (t - started)) + QUEUE.size() * LENGTH;
        com.xenowarriors.network.ModNetwork.sendToServer(new com.xenowarriors.network.TitleCardSkipPacket(left));
        return true;
    }

    /** Up on the screen right now. */
    public static boolean up() {
        Minecraft mc = Minecraft.getInstance();
        return now != null && mc.level != null && mc.level.getGameTime() - started <= LENGTH && !com.xenowarriors.client.rhythm.RhythmScreen.quiet() && !MissionLoadingScreen.up();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClick(net.minecraftforge.client.event.InputEvent.MouseButton.Pre e) {
        if (Minecraft.getInstance().screen != null || e.getAction() != org.lwjgl.glfw.GLFW.GLFW_PRESS || !up()) return;
        if (skip()) e.setCanceled(true);                                           // (the click's for the card - no swing)
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScreenClick(ScreenEvent.MouseButtonPressed.Pre e) {
        if (!up()) return;
        if (skip()) e.setCanceled(true);                                           // (over the dialogue: the click skips the card, not the line)
    }

    /** Logged out: nothing left waiting. */
    public static void clear() { QUEUE.clear(); now = null; }
}
