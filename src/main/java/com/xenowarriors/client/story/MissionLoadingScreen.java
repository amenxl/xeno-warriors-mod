package com.xenowarriors.client.story;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Starting a story mission (like the loading screens in the user's video): your character on the right, close up, dark
 * and drained of colour with their eyes closed; their moves down the left; "Now Conceptualizing" by a spinning gem in
 * the corner. Then the colour floods in, the list fades, their eyes open - "Let's go!" - and the mission's on (the
 * server holds its fight till then: story.StoryCards). Your own made characters get it without the eyes (their faces
 * are their own). A click hurries it to the eyes opening. Minecraft's own loading screens say Now Conceptualizing too
 * (client.story.ConceptualizingScreens).
 */
public class MissionLoadingScreen extends Screen {
    /** In ticks (of 50 ms): dark with eyes shut, the colour coming in, eyes open, gone. */
    static final int DARK = 70, COLOUR = 22, OPEN = 30, FADE = 14, LENGTH = DARK + COLOUR + OPEN + FADE;
    private final String mission, line;
    private long began = -1;
    /** (Tests) shown; reached the eyes opening; the last one up. */
    public static int shownCount, openedCount;
    public static MissionLoadingScreen last;
    private boolean opened;
    /** A story dialogue that came while this was up: it opens after. */
    net.minecraft.nbt.CompoundTag after;

    public MissionLoadingScreen(String mission, String line) {
        super(Component.literal("Now Conceptualizing"));
        this.mission = mission;
        this.line = line;
        shownCount++;
        last = this;
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean shouldCloseOnEsc() { return false; }

    float age(float pt) {
        if (began < 0) began = net.minecraft.Util.getMillis();
        return (net.minecraft.Util.getMillis() - began) / 50F;
    }

    /** Where it is (ticks), for tests. */
    public float ageForTest() { return began < 0 ? 0 : age(0); }

    @Override
    public boolean mouseClicked(double x, double y, int b) {
        float a = age(0);
        if (a < DARK) began = net.minecraft.Util.getMillis() - DARK * 50L;   // (on to the colour coming in)
        return true;
    }

    @Override public boolean keyPressed(int key, int scan, int mods) { return true; }

    @Override
    public void tick() {
        if (age(0) >= LENGTH) onClose();
    }

    @Override
    public void onClose() {
        if (minecraft == null) return;
        net.minecraft.nbt.CompoundTag d = after;
        after = null;
        minecraft.setScreen(null);
        if (d != null) StoryClient.dialogue(d);                                        // (the scene's first lines, held till now)
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        Minecraft mc = Minecraft.getInstance();
        float a = age(pt);
        int w = width, h = height;
        float colour = Mth.clamp((a - DARK) / COLOUR, 0F, 1F);                    // 0 dark .. 1 full colour
        float listA = 1F - colour;
        float out = Mth.clamp((a - DARK - COLOUR - OPEN) / FADE, 0F, 1F);          // the whole screen fading out at the end
        boolean open = a >= DARK + COLOUR * 0.6F;
        if (open && !opened) { opened = true; openedCount++; }
        int alpha = (int) ((1F - out) * 255);
        if (alpha <= 2) return;
        RenderSystem.enableBlend();
        // the backdrop: black, smoky diagonal streaks, warming as the colour comes in
        g.fill(0, 0, w, h, (alpha << 24));
        for (int k = -4; k < 14; k++) {
            int x0 = k * w / 9 + (int) (a * 0.6F) % Math.max(1, w / 9);
            int col = (int) (alpha * (0.10F + 0.06F * (k & 1))) << 24 | (colour > 0 ? lerpRgb(0x606068, 0x8A6A48, colour) : 0x606068);
            for (int y = 0; y < h; y += 4) g.fill(x0 + y / 2, y, x0 + y / 2 + w / 22, y + 4, col);
        }
        // the character: big, on the right, from the chest up - dark and shut-eyed, then in colour, eyes open
        if (mc.player != null) {
            CharacterType type = com.xenowarriors.client.ClientCharacterData.get(mc.player);
            boolean own = type == CharacterType.YOU || type == CharacterType.NONE;
            String was = com.xenowarriors.client.render.CharacterDetailLayer.menuExpr;
            if (!own) com.xenowarriors.client.render.CharacterDetailLayer.menuExpr = open ? (a < DARK + COLOUR + 10 ? "focused" : "fierce") : "meditate";
            int s = (int) (h * 0.5F);
            int cx = (int) (w * 0.70F), feet = (int) (h * 0.14F + 1.95F * s);   // (from the chest up, the top of the head in)
            g.enableScissor(w * 2 / 5, 0, w, h);
            try {
                com.xenowarriors.client.portrait.PortraitScreen.drawCharacterCam(g, mc.player, type, cx, feet, s, -18F + Mth.sin(a * 0.05F) * 2F, 0.05F, null);
            } catch (Throwable x) {
                XenoWarriors.LOGGER.debug("Loading screen model", x);
            } finally {
                com.xenowarriors.client.render.CharacterDetailLayer.menuExpr = was;
            }
            // drained of colour: a dark veil over them that lifts as the colour floods in
            int veil = (int) ((1F - colour) * 0.72F * alpha);
            if (veil > 0) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 450);                                   // (in front of the model, not behind it)
                g.fill(w * 2 / 5, 0, w, h, veil << 24 | 0x0A0A12);
                g.pose().popPose();
            }
            g.disableScissor();
        }
        // their moves, down the left
        if (listA > 0.02F) {
            int la = (int) (listA * alpha);
            int px = 18, py = 22, pw = Math.min(250, w * 2 / 5 - 24);
            List<String[]> moves = moves();
            int ph = 14 + moves.size() * 24;
            g.fill(px - 6, py - 6, px + pw, py + ph, (la * 150 / 255) << 24 | 0x101014);
            g.fill(px - 6, py - 6, px - 4, py + ph, la << 24 | 0x9A9AA8);
            int y = py + 2;
            for (String[] m : moves) {
                g.drawString(font, m[0], px + 4, y, la << 24 | 0xE8E8EC, false);
                g.drawString(font, m[1], px + 12, y + 11, la << 24 | 0x48C8C0, false);
                y += 24;
            }
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 460);                                           // (text and the gem over everything)
        if (!mission.isEmpty()) g.drawString(font, mission, 18, h - 84, alpha << 24 | lerpRgb(0x9A9AA8, 0xFFD24A, colour), true);
        if (!line.isEmpty()) g.drawString(font, line, 18, h - 72, alpha << 24 | 0xA8A8B0, true);
        // Now Conceptualizing, by its spinning gem
        gem(g, 34, h - 30, 13, a, alpha);
        String nc = "Now Conceptualizing";
        g.pose().pushPose();
        g.pose().translate(54, h - 36, 0);
        g.pose().scale(1.4F, 1.4F, 1F);
        g.drawString(font, nc, 0, 0, alpha << 24 | 0xE6E6E6, true);
        int dots = (int) (a / 8) % 4;
        g.drawString(font, ".".repeat(dots), font.width(nc), 0, alpha << 24 | 0xE6E6E6, true);
        g.pose().popPose();
        // ready: "Let's go!"
        if (a > DARK + COLOUR + 4) {
            float la = Mth.clamp((a - DARK - COLOUR - 4) / 5F, 0F, 1F) * (1F - out);
            String go = "Let's go!";
            int tw = font.width(go) + 30, tx = (int) (w * 0.70F) - tw / 2, ty = h - 40;
            g.fill(tx, ty, tx + tw, ty + 14, ((int) (la * 170)) << 24);
            g.drawCenteredString(font, go, tx + tw / 2, ty + 3, ((int) (la * 255)) << 24 | 0xFFFFFF);
        }
        g.pose().popPose();
        RenderSystem.disableBlend();
    }

    /** A cut gem turning: its width follows the turn, its facets catching the light. */
    static void gem(GuiGraphics g, int x, int y, int r, float a, int alpha) {
        float turn = Mth.cos(a * 0.16F);
        float sx = Math.max(0.12F, Math.abs(turn));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(sx, 1F, 1F);
        g.pose().mulPose(Axis.ZP.rotationDegrees(45F));
        int glow = (alpha * 70 / 255) << 24 | 0x40F0E0;
        g.fill(-r - 3, -r - 3, r + 3, r + 3, glow);
        g.fill(-r, -r, r, r, alpha << 24 | (turn > 0 ? 0x2AB8B0 : 0x1E8E88));
        g.fill(-r + 3, -r + 3, r - 3, r - 3, alpha << 24 | 0x58E6DC);
        g.fill(-r + 3, -r + 3, 0, 0, alpha << 24 | 0xA8FFF6);
        g.pose().popPose();
    }

    /** Their skills in their slots, with the keys for them. */
    List<String[]> moves() {
        List<String[]> l = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return l;
        try {
            CharacterType type = com.xenowarriors.client.ClientCharacterData.get(mc.player);
            int[] lo = com.xenowarriors.client.ClientSkillState.fullLoadout();
            for (int slot = 0; slot < com.xenowarriors.client.ModKeyMappings.SKILLS.length && slot <= com.xenowarriors.skill.SkillManager.ULTIMATE_SLOT; slot++) {
                com.xenowarriors.skill.Skill s = com.xenowarriors.skill.SkillPool.inSlot(type, lo, slot);
                if (s == null) continue;
                String key = com.xenowarriors.client.ModKeyMappings.SKILLS[slot].getTranslatedKeyMessage().getString();
                l.add(new String[]{s.getName().getString(), (slot == com.xenowarriors.skill.SkillManager.ULTIMATE_SLOT ? "Ultimate  " : "") + "[" + key + "]"});
            }
        } catch (Throwable x) { XenoWarriors.LOGGER.debug("Loading screen moves", x); }
        if (l.isEmpty()) l.add(new String[]{"Combination Attack", "[Attack]"});
        return l;
    }

    static int lerpRgb(int a, int b, float t) {
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255), gg = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255), bb = (int) Mth.lerp(t, a & 255, b & 255);
        return r << 16 | gg << 8 | bb;
    }

    // ------------------------------------------------------------------ opening it (after a world change has settled)

    private static String[] pending;

    /** The server: a story mission's starting. */
    public static void start(String mission, String line) { pending = new String[]{mission, line}; }

    public static boolean up() { return Minecraft.getInstance().screen instanceof MissionLoadingScreen || pending != null; }

    @Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Opener {
        private Opener() {}

        @SubscribeEvent
        public static void onTick(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
            if (e.phase != net.minecraftforge.event.TickEvent.Phase.END || pending == null) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null || mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen) return;   // (still arriving)
            String[] p = pending;
            pending = null;
            net.minecraft.nbt.CompoundTag held = mc.screen instanceof StoryDialogueScreen d ? d.tagForLoading() : null;   // (its lines came first: after this)
            MissionLoadingScreen s = new MissionLoadingScreen(p[0], p[1]);
            s.after = held;
            mc.setScreen(s);
        }
    }
}
