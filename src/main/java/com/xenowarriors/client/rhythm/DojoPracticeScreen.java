package com.xenowarriors.client.rhythm;

import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.PhoneAppPacket;
import com.xenowarriors.skill.ffr.KamatsuNorio;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The Disco Dojo's DJ booth: pick a Style of Life song and how hard, and practise it (skill.ffr.DiscoDojo) - or set your
 * rhythm game keys (the four lanes; the same keys every rhythm game uses, remembered).
 */
public class DojoPracticeScreen extends Screen {
    static final int PER_PAGE = 7;
    static int level = 2;
    int page;
    /** Setting the rhythm keys (instead of picking a song); the lane waiting for a key (-1: none). */
    boolean keysMode;
    /** Komatsu's lessons (instead of picking a song). */
    boolean lessonsMode;
    int assigning = -1;
    int[] keys;

    public DojoPracticeScreen() { super(Component.literal("Disco Dojo - Practice")); }

    public static void open() { Minecraft.getInstance().setScreen(new DojoPracticeScreen()); }

    /** Talking to Komatsu: his lessons. */
    public static void openLessons() { DojoPracticeScreen s = new DojoPracticeScreen(); s.lessonsMode = true; Minecraft.getInstance().setScreen(s); }

    static boolean lessonsOpen() { return com.xenowarriors.client.ClientSkillState.season() >= com.xenowarriors.skill.ffr.DiscoTraining.SEASON; }

    static boolean unlocked() { return true; }   // (the Style of Life songs: always - they don't wait for Season 7)

    @Override protected void init() {
        clearWidgets();
        int cx = width / 2, top = height / 2 - 100;
        if (keysMode) {                                                        // the rhythm keys: click a lane, press a key
            if (keys == null) keys = RhythmScreen.load();
            for (int i = 0; i < 4; i++) {
                int lane = i;
                addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal(RhythmScreen.LANE[i] + ": " + (assigning == i ? "press a key..." : RhythmScreen.keyName(keys[i]))),
                        b -> { assigning = lane; init(); }).bounds(cx - 100, top + 40 + i * 22, 200, 20).build());
            }
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Arrow keys"), b -> { keys = RhythmScreen.DEFAULT_KEYS.clone(); RhythmScreen.save(keys); assigning = -1; init(); })
                    .bounds(cx - 100, top + 134, 98, 20).build());
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("D F J K"), b -> {
                keys = new int[]{com.mojang.blaze3d.platform.InputConstants.KEY_D, com.mojang.blaze3d.platform.InputConstants.KEY_F,
                        com.mojang.blaze3d.platform.InputConstants.KEY_J, com.mojang.blaze3d.platform.InputConstants.KEY_K};
                RhythmScreen.save(keys); assigning = -1; init();
            }).bounds(cx + 2, top + 134, 98, 20).build());
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Back"), b -> { keysMode = false; assigning = -1; init(); }).bounds(cx - 40, top + 192, 80, 16).build());
            return;
        }
        if (lessonsMode) {
            var ls = com.xenowarriors.skill.ffr.DiscoTraining.LESSONS;
            int done = com.xenowarriors.skill.ffr.DiscoTraining.clientDone;
            for (int i = 0; i < ls.size(); i++) {
                int n = i;
                Button b = com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal(i < done ? "Again" : i == done ? "Dance!" : "Locked"), x -> {
                    ModNetwork.sendToServer(new PhoneAppPacket(PhoneAppPacket.DOJO_LESSON, String.valueOf(n)));
                    onClose();
                }).bounds(cx + 50, top + 34 + i * 34, 50, 18).build();
                b.active = i <= done;
                addRenderableWidget(b);
            }
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Songs"), b -> { lessonsMode = false; init(); }).bounds(cx - 100, top + 192, 96, 16).build());
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Close"), b -> onClose()).bounds(cx + 4, top + 192, 96, 16).build());
            return;
        }
        if (unlocked()) {
            var songs = KamatsuNorio.SONGS;
            int pages = (songs.size() + PER_PAGE - 1) / PER_PAGE;
            page = Math.max(0, Math.min(page, pages - 1));
            for (int i = page * PER_PAGE, k = 0; i < Math.min(songs.size(), (page + 1) * PER_PAGE); i++, k++) {
                String id = songs.get(i);
                addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal(KamatsuNorio.songName(id)), b -> start(id)).bounds(cx - 100, top + 28 + k * 17, 200, 16).build());
            }
            int by = top + 30 + PER_PAGE * 17;
            if (page > 0) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("<"), b -> { page--; init(); }).bounds(cx - 100, by, 20, 16).build());
            if (page < pages - 1) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal(">"), b -> { page++; init(); }).bounds(cx + 80, by, 20, 16).build());
            for (int lv = 1; lv <= 5; lv++) {
                int l = lv;
                addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal(lv == level ? "[" + lv + "]" : String.valueOf(lv)), b -> { level = l; init(); })
                        .bounds(cx - 54 + (lv - 1) * 22, by + 20, 20, 16).build());
            }
        }
        boolean les = lessonsOpen();                                             // (Season 3: Komatsu's lessons too)
        int bw = les ? 64 : 96;
        if (les) addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Lessons"), b -> { lessonsMode = true; init(); }).bounds(cx - 100, top + 192, bw, 16).build());
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Rhythm keys"), b -> { keysMode = true; keys = RhythmScreen.load(); assigning = -1; init(); }).bounds(les ? cx - 32 : cx - 100, top + 192, bw, 16).build());
        addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal("Close"), b -> onClose()).bounds(cx + 100 - bw, top + 192, bw, 16).build());
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (keysMode && assigning >= 0 && key != com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) {
            for (int i = 0; i < 4; i++) if (i != assigning && keys[i] == key) keys[i] = keys[assigning];   // (swap rather than doubling up)
            keys[assigning] = key;
            assigning = -1;
            RhythmScreen.save(keys);                                         // (remembered: every rhythm game uses them)
            init();
            return true;
        }
        if (keysMode && assigning >= 0) { assigning = -1; init(); return true; }   // (Esc: stop waiting for a key)
        return super.keyPressed(key, scan, mods);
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
        if (keysMode) {
            g.drawCenteredString(font, "Rhythm game keys", cx, top + 14, 0xC8C8D0);
            g.drawCenteredString(font, "Click a lane, then press a key", cx, top + 26, 0x9AA0B0);
            g.drawCenteredString(font, "Saved for every rap battle and dance-off", cx, top + 162, 0x9AA0B0);
        } else if (lessonsMode) {
            var ls = com.xenowarriors.skill.ffr.DiscoTraining.LESSONS;
            int done = com.xenowarriors.skill.ffr.DiscoTraining.clientDone;
            g.drawCenteredString(font, "Komatsu's lessons", cx, top + 14, 0xC8C8D0);
            for (int i = 0; i < ls.size(); i++) {
                var x = ls.get(i);
                int y = top + 30 + i * 34;
                g.fill(cx - 104, y, cx + 104, y + 30, i < done ? 0x6028603A : i == done ? 0x60602850 : 0x40303038);
                g.drawString(font, (i + 1) + ". " + x.name(), cx - 99, y + 5, i <= done ? 0xFFFFFF : 0x888890);
                g.drawString(font, i < done ? "Passed" : "Level " + x.level() + "  -  " + x.pass() + "% to pass", cx - 99, y + 17, i < done ? 0x77DD88 : i == done ? 0xFF9AD8 : 0x707078);
            }
            boolean all = done >= ls.size();
            g.drawCenteredString(font, all ? "Mikiko knows the Dance Kick" : "Pass all four: Mikiko learns the", cx, top + 169, all ? 0x77DD88 : 0xFFD75A);
            g.drawCenteredString(font, all ? "at any level - and its Encore from Lv 15" : "Dance Kick (Lv 15+: its Encore)", cx, top + 180, all ? 0x77DD88 : 0xFFD75A);
        } else if (!unlocked()) {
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
