package com.xenowarriors.client.story;

import com.xenowarriors.XenoWarriors;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Minecraft's own loading screens say "Now Conceptualizing" (like the story's mission loading screen): arriving in a
 * world or another dimension, and the "Loading..." / "Joining..." messages - over the same dark backdrop with the
 * spinning gem. Making a new world keeps its chunk map, with the words under it.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ConceptualizingScreens {
    private ConceptualizingScreens() {}

    /** (Tests) loading screens drawn our way. */
    public static int drawn;

    static boolean ours(Screen s) {
        if (s instanceof ReceivingLevelScreen) return true;
        if (s instanceof GenericDirtMessageScreen) {
            String t = s.getTitle().getString().toLowerCase(java.util.Locale.ROOT);
            return t.contains("loading") || t.contains("joining") || t.contains("preparing");
        }
        return false;
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Pre e) {
        if (!ours(e.getScreen())) return;
        e.setCanceled(true);
        draw(e.getGuiGraphics(), e.getScreen().width, e.getScreen().height);
        drawn++;
    }

    @SubscribeEvent
    public static void onRenderPost(ScreenEvent.Render.Post e) {
        if (!(e.getScreen() instanceof LevelLoadingScreen s)) return;
        GuiGraphics g = e.getGuiGraphics();
        var font = net.minecraft.client.Minecraft.getInstance().font;
        g.drawCenteredString(font, "Now Conceptualizing" + ".".repeat((int) (net.minecraft.Util.getMillis() / 400 % 4)), s.width / 2, s.height / 2 + 60, 0xE6E6E6);
    }

    static void draw(GuiGraphics g, int w, int h) {
        var font = net.minecraft.client.Minecraft.getInstance().font;
        float a = net.minecraft.Util.getMillis() / 50F;
        g.fill(0, 0, w, h, 0xFF000000);
        for (int k = -4; k < 14; k++) {
            int x0 = k * w / 9 + (int) (a * 0.6F) % Math.max(1, w / 9);
            int col = ((int) (255 * (0.10F + 0.06F * (k & 1))) << 24) | 0x606068;
            for (int y = 0; y < h; y += 4) g.fill(x0 + y / 2, y, x0 + y / 2 + w / 22, y + 4, col);
        }
        MissionLoadingScreen.gem(g, 34, h - 30, 13, a, 255);
        String nc = "Now Conceptualizing";
        g.pose().pushPose();
        g.pose().translate(54, h - 36, 0);
        g.pose().scale(1.4F, 1.4F, 1F);
        g.drawString(font, nc + ".".repeat((int) (a / 8) % 4), 0, 0, 0xFFE6E6E6, true);
        g.pose().popPose();
    }
}
