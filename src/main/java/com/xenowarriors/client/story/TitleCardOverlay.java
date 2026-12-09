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
 * over the story's dialogue too. Several come one after another.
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
        if (com.xenowarriors.client.rhythm.RhythmScreen.quiet()) { if (now != null) started = mc.level.getGameTime() - IN; return; }   // (not over a Style of Life's notes: it waits - and comes back in full after)
        float a = age(mc, pt);
        if (a < 0 || now == null) return;
        int sw = g.guiWidth(), sh = g.guiHeight();
        int w = Math.min(sw - 20, Math.max(200, sw * 3 / 5)), h = w * 9 / 16;
        if (h > sh - 20) { h = sh - 20; w = h * 16 / 9; }
        float slide = a < IN ? 1F - Mth.clamp(a / IN, 0F, 1F) : 0F;
        float alpha = a > IN + HOLD ? 1F - Mth.clamp((a - IN - HOLD) / OUT, 0F, 1F) : 1F;
        float ease = slide * slide;
        int x = (sw - w) / 2 - Math.round(ease * (sw + w) / 2F), y = (sh - h) / 2 - sh / 10;
        ResourceLocation tex = XenoWarriors.id("textures/gui/titlecard/" + now + ".png");
        g.pose().pushPose();
        g.pose().translate(0, 0, 900);                                              // (over the dialogue box)
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor(1F, 1F, 1F, alpha);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, ((int) (alpha * 200) << 24));
        g.blit(tex, x, y, w, h, 0, 0, 640, 360, 640, 360);
        g.setColor(1F, 1F, 1F, 1F);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        g.pose().popPose();
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHud(RenderGuiEvent.Post e) { if (Minecraft.getInstance().screen == null) draw(e.getGuiGraphics(), e.getPartialTick()); }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onScreen(ScreenEvent.Render.Post e) { draw(e.getGuiGraphics(), e.getPartialTick()); }

    /** Logged out: nothing left waiting. */
    public static void clear() { QUEUE.clear(); now = null; }
}
