package com.xenowarriors.client.rhythm;

import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.PhoneAppPacket;
import com.xenowarriors.skill.ffr.KamatsuNorio;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The Disco Dojo's DJ booth: pick a Style of Life song and how hard, and practise it (skill.ffr.DiscoDojo). */
public class DojoPracticeScreen extends Screen {
    static final int PER_PAGE = 7;
    static int level = 2;
    int page;

    public DojoPracticeScreen() { super(Component.literal("Disco Dojo - Practice")); }

    public static void open() { Minecraft.getInstance().setScreen(new DojoPracticeScreen()); }

    static boolean unlocked() { return true; }   // (the Style of Life songs: always - they don't wait for Season 7)

    @Override protected void init() {
        clearWidgets();
        int cx = width / 2, top = height / 2 - 100;
        if (unlocked()) {
            var songs = KamatsuNorio.SONGS;
            int pages = (songs.size() + PER_PAGE - 1) / PER_PAGE;
            page = Math.max(0, Math.min(page, pages - 1));
            for (int i = page * PER_PAGE, k = 0; i < Math.min(songs.size(), (page + 1) * PER_PAGE); i++, k++) {
                String id = songs.get(i);
                addRenderableWidget(Button.builder(Component.literal(KamatsuNorio.songName(id)), b -> start(id)).bounds(cx - 100, top + 28 + k * 17, 200, 16).build());
            }
            int by = top + 30 + PER_PAGE * 17;
            if (page > 0) addRenderableWidget(Button.builder(Component.literal("<"), b -> { page--; init(); }).bounds(cx - 100, by, 20, 16).build());
            if (page < pages - 1) addRenderableWidget(Button.builder(Component.literal(">"), b -> { page++; init(); }).bounds(cx + 80, by, 20, 16).build());
            for (int lv = 1; lv <= 5; lv++) {
                int l = lv;
                addRenderableWidget(Button.builder(Component.literal(lv == level ? "[" + lv + "]" : String.valueOf(lv)), b -> { level = l; init(); })
                        .bounds(cx - 54 + (lv - 1) * 22, by + 20, 20, 16).build());
            }
        }
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose()).bounds(cx - 40, top + 192, 80, 16).build());
    }

    void start(String id) {
        ModNetwork.sendToServer(new PhoneAppPacket(PhoneAppPacket.DOJO_PRACTICE, id + "|" + level));
        onClose();
    }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int cx = width / 2, top = height / 2 - 100;
        g.fill(cx - 112, top - 6, cx + 112, top + 214, 0xD0140A1E);
        if (top - 6 - 60 >= 2) {                                                   // (room above the panel: the Disco Dojo's logo - the user's)
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.blit(com.xenowarriors.XenoWarriors.id("textures/gui/logo_disco_dojo.png"), cx - 60, top - 6 - 60, 120, 60, 0, 0, 256, 128, 256, 128);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        }
        g.drawCenteredString(font, "~ DISCO DOJO ~", cx, top, 0xFF5AB4);
        if (!unlocked()) {
            g.drawCenteredString(font, "Komatsu Norio's songs are Season 7 content", cx, top + 40, 0xC8C8D0);
            g.drawCenteredString(font, "(locked in this world)", cx, top + 52, 0x9AA0B0);
        } else {
            g.drawCenteredString(font, "Practise Style of Life - pick a song", cx, top + 14, 0xC8C8D0);
            int by = top + 30 + PER_PAGE * 17;
            g.drawCenteredString(font, "Page " + (page + 1) + "/" + ((KamatsuNorio.SONGS.size() + PER_PAGE - 1) / PER_PAGE), cx, by + 4, 0x9AA0B0);
            g.drawString(font, "Level", cx - 96, by + 24, 0xC8C8D0);
        }
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
