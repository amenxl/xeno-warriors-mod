package com.xenowarriors.client.story;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.ClientCharacterData;
import com.xenowarriors.network.StoryActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * A story scene's lines, one at a time at the bottom of the screen: the speaker's portrait and name, the line typing
 * out. Click (or Space / Enter) for the next line; at a choice, pick one. Only the party's host moves the story on -
 * everyone else reads along. Lines by "you" are your own character's (they don't say much).
 */
public class StoryDialogueScreen extends Screen {
    /** How much of the screen's foot the dialogue box takes. */
    static final int BOX = 74 + 12;
    private final CompoundTag tag;
    private final List<CompoundTag> lines = new ArrayList<>();
    private final boolean host;
    private final String ctx;
    private int i;
    private long shown = net.minecraft.Util.getMillis();
    private boolean sent;

    public StoryDialogueScreen(CompoundTag tag) {
        super(Component.literal("Story"));
        this.tag = tag;
        for (Tag t : tag.getList("lines", Tag.TAG_COMPOUND)) lines.add((CompoundTag) t);
        host = tag.getBoolean("host");
        ctx = tag.getString("ctx");
        cine = tag.getBoolean("cine");
        i = Math.max(0, Math.min(lines.size() - 1, tag.getInt("at")));            // (brought back mid-scene: where the host is)
    }

    /** Its lines, to open again after a mission's loading screen (where it is). */
    public net.minecraft.nbt.CompoundTag tagForLoading() { net.minecraft.nbt.CompoundTag t = tag.copy(); t.putInt("at", i); return t; }

    /** (Tests) lines followed from the host. */
    public static int followed;

    /** The host moved on to line {@code to}: here too (everyone on the same line). */
    public void follow(String c, int to) {
        if (host || !ctx.equals(c) || lines.isEmpty()) return;
        int n = Math.max(0, Math.min(lines.size() - 1, to));
        if (n == i) return;
        i = n; shown = net.minecraft.Util.getMillis();
        followed++;
        init();
    }

    /** The host: tell everyone else which line they're on. */
    private void tell() { if (host && !ctx.isEmpty()) StoryClient.act(StoryActionPacket.LINE, ctx, i); }

    /** a story cutscene: the camera on whoever's talking, black bars (StoryCinematic) */
    private final boolean cine;
    private int skipHeld;
    private boolean begun;

    private void shoot() {
        if (cine && StoryCinematic.active()) StoryCinematic.line(i, line(), i > 0 ? lines.get(Math.min(i, lines.size()) - 1) : null);
    }

    @Override public boolean isPauseScreen() { return false; }

    private CompoundTag line() { return lines.isEmpty() ? new CompoundTag() : lines.get(Math.min(i, lines.size() - 1)); }
    private boolean last() { return i >= lines.size() - 1; }
    private boolean choosing() { return last() && line().contains("choice") && typed(); }
    private int chars() { return (int) ((net.minecraft.Util.getMillis() - shown) / 18); }
    private boolean typed() { return chars() >= line().getString("t").length(); }

    @Override
    protected void init() {
        if (cine && !begun) { begun = true; StoryCinematic.begin(); }
        shoot();
        clearWidgets();
        if (choosing() && host) {
            ListTag ch = line().getList("choice", Tag.TAG_STRING);
            int bw = Math.min(360, width - 40), y = height - 96 - ch.size() * 24;
            for (int k = 0; k < ch.size(); k++) {
                int kk = k;
                addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal((k + 1) + ". " + ch.getString(k)), b -> finish(kk)).bounds((width - bw) / 2, y + k * 24, bw, 20).build());
            }
        }
    }

    /** (Tests) holding the skip key. */
    public static boolean testSkip;

    /** (Tests) pick a choice / move on. */
    public void testNext(int choice) { if (choosing()) finish(choice); else advance(); }

    private void advance() {
        if (!typed()) { shown = 0; return; }                          // (first click: show the whole line)
        if (!last()) {
            if (!host) return;                                       // (the host moves the scene on - you follow them, line by line)
            i++; shown = net.minecraft.Util.getMillis(); init(); tell(); return;
        }
        if (line().contains("choice") && host) return;              // (pick one)
        finish(-1);
    }

    private void finish(int choice) {
        if (sent) return;
        sent = true;
        if (host && !ctx.isEmpty()) StoryClient.act(StoryActionPacket.DONE, ctx, choice);
        if (minecraft != null && minecraft.screen == this) minecraft.setScreen(null);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) return true;
        if (!choosing() || !host) advance();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE || key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER) { if (!choosing()) advance(); return true; }
        if (choosing() && host && key >= org.lwjgl.glfw.GLFW.GLFW_KEY_1 && key <= org.lwjgl.glfw.GLFW.GLFW_KEY_9) {
            int k = key - org.lwjgl.glfw.GLFW.GLFW_KEY_1;
            if (k < line().getList("choice", Tag.TAG_STRING).size()) finish(k);
            return true;
        }
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {                  // (the story waits on the host: Story menu > Resume scene brings the lines back)
            if (host && minecraft.player != null) minecraft.player.displayClientMessage(Component.literal("Story paused - Main Menu > Story > Resume scene").withStyle(net.minecraft.ChatFormatting.GOLD), true);
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void tick() {
        if (choosing() && host && children().isEmpty()) init();
        if (cine && StoryCinematic.active()) {                                     // hold Backspace: skip the cutscene
            boolean down = com.mojang.blaze3d.platform.InputConstants.isKeyDown(minecraft.getWindow().getWindow(), StoryCinematic.SKIP_KEY) || testSkip;
            skipHeld = down ? skipHeld + 1 : 0;
            if (skipHeld >= StoryCinematic.SKIP_HOLD) {
                skipHeld = 0;
                StoryCinematic.skip();
                if (host && !last()) { i = lines.size() - 1; shown = 0; init(); tell(); }   // (the host: on to the scene's last line - and its choice, if it has one)
            }
        }
    }

    /** A picture for the name a line's speaker goes by ("Aniri Tenjo" -> textures/gui/story/portrait_aniri.png), if there is one. */
    /** The portraits' ring round a live face: the panel's colour outside the circle, a dark rim, a band of their colour. */
    static void ringFrame(GuiGraphics g, int x, int y, int size, int color) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.blit(com.xenowarriors.XenoWarriors.id("textures/gui/story/ring_mask.png"), x, y, 0, 0, size, size, size, size);
        g.setColor(((color >> 16) & 255) / 255F, ((color >> 8) & 255) / 255F, (color & 255) / 255F, 1F);
        g.blit(com.xenowarriors.XenoWarriors.id("textures/gui/story/ring_band.png"), x, y, 0, 0, size, size, size, size);
        g.setColor(1F, 1F, 1F, 1F);
        g.pose().popPose();
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    private ResourceLocation named(CompoundTag l) {
        if (!l.contains("n")) return null;
        String n = l.getString("n").trim().toLowerCase(java.util.Locale.ROOT);
        int sp = n.indexOf(' ');
        if (sp > 0) n = n.substring(0, sp);
        if (n.isEmpty() || !n.chars().allMatch(c -> c >= 'a' && c <= 'z')) return null;
        ResourceLocation r = com.xenowarriors.XenoWarriors.id("textures/gui/story/portrait_" + n + ".png");
        return minecraft.getResourceManager().getResource(r).isPresent() ? r : null;
    }

    private String speakerName(CompoundTag l) {
        if (l.contains("n")) return l.getString("n");
        String s = l.getString("s");
        if (s.equals("you")) return ClientCharacterData.name(minecraft.player);
        if (s.equals("narrator")) return "Narrator";
        if (s.contains(":")) {                                                            // "lexy:persephone": Persephone in Lexy's body
            CharacterType b = CharacterType.byId(s.substring(0, s.indexOf(':'))), so = CharacterType.byId(s.substring(s.indexOf(':') + 1));
            return b.getDisplayName().getString() + " (" + so.getDisplayName().getString() + ")";
        }
        CharacterType t = CharacterType.byId(s);
        if (t != CharacterType.NONE) return t.getDisplayName().getString();
        return switch (s) { case "fox_girl" -> "Fox Girl"; case "num3602" -> "3-6-0-2"; case "c_soul" -> "C-Soul"; default -> Character.toUpperCase(s.charAt(0)) + s.substring(1); };
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        if (cine && StoryCinematic.active()) {                                     // the cutscene's black bars (and a white flash)
            float fl = StoryCinematic.flash();
            if (fl > 0) g.fill(0, 0, width, height, ((int) (fl * 200) << 24) | StoryCinematic.flashColor);
            int bar = Math.round(height * 0.11F * StoryCinematic.bars());
            g.fill(0, 0, width, bar, 0xFF000000);
            g.fill(0, height - bar, width, height, 0xFF000000);
            String sk = "Hold BACKSPACE to skip";
            int sw = font.width(sk), sx = width - sw - 8;
            g.drawString(font, sk, sx, Math.max(4, bar / 2 - 4), 0xFF8890A0, false);
            if (skipHeld > 0) g.fill(sx, Math.max(4, bar / 2 - 4) + 10, sx + sw * skipHeld / StoryCinematic.SKIP_HOLD, Math.max(4, bar / 2 - 4) + 11, 0xFFE8B030);
        }
        CompoundTag l = line();
        String s = l.getString("s");
        int bw = Math.min(440, width - 24), bh = 74, bx = (width - bw) / 2, by = height - bh - 12;
        g.fillGradient(0, height - bh - 40, width, height, 0x00000000, 0xC0000000);
        g.fill(bx, by, bx + bw, by + bh, 0xE0141420);
        boolean narr = s.equals("narrator");
        String body = s.contains(":") ? s.substring(0, s.indexOf(':')) : null;            // (someone in another's body: their face, red eyes)
        if (body != null) s = s.substring(s.indexOf(':') + 1);
        CharacterType t = s.equals("you") ? ClientCharacterData.getLocal() : CharacterType.byId(body != null ? body : s);
        int col = narr ? 0xFFB0B0C0 : t != CharacterType.NONE ? 0xFF000000 | ClientCharacterData.color(minecraft.player) : 0xFFE8B030;
        if (!s.equals("you") && t != CharacterType.NONE) col = 0xFF000000 | ((body != null ? CharacterType.byId(s) : t).getColor() & 0xFFFFFF);
        g.fill(bx, by, bx + bw, by + 2, col);
        int tx = bx + 10;
        // the portrait
        if (!narr) {
            int ps = 58, px = bx + 8, py = by + 8;
            ResourceLocation pr = t != CharacterType.NONE && t != CharacterType.YOU ? com.xenowarriors.XenoWarriors.id("textures/gui/hud/portrait_" + t.getId() + (body != null ? "_possessed" : "") + "_normal.png") : null;
            ResourceLocation named = named(l);                                    // (someone shown by another name with a picture of their own: Aniri, before he was Ultima)
            if (named != null) g.blit(named, px, py, 0, 0, ps, ps, ps, ps);
            else if (pr != null && minecraft.getResourceManager().getResource(pr).isPresent()) g.blit(pr, px, py, 0, 0, ps, ps, ps, ps);
            else if (t != CharacterType.NONE) {                                    // (your own character - no picture made for it: their face, live, in the same ring as everyone's)
                com.xenowarriors.client.journey.JourneyScreen.face(g, t, px, py, ps);
                ringFrame(g, px, py, ps, t == CharacterType.YOU ? ClientCharacterData.color(minecraft.player) : t.getColor());
            }
            else if (minecraft.getResourceManager().getResource(com.xenowarriors.XenoWarriors.id("textures/gui/story/portrait_" + s + ".png")).isPresent())   // (someone who isn't a character: Henery)
                g.blit(com.xenowarriors.XenoWarriors.id("textures/gui/story/portrait_" + s + ".png"), px, py, 0, 0, ps, ps, ps, ps);
            else { g.fill(px, py, px + ps, py + ps, 0xFF2A2A38); g.drawCenteredString(font, speakerName(l).substring(0, 1), px + ps / 2, py + ps / 2 - 4, col); }
            tx = px + ps + 10;
        }
        g.drawString(font, speakerName(l), tx, by + 8, col, true);
        String text = l.getString("t");
        String vis = text.substring(0, Math.min(text.length(), Math.max(0, chars())));
        List<FormattedCharSequence> wrapped = font.split(Component.literal(vis).withStyle(narr ? net.minecraft.ChatFormatting.ITALIC : net.minecraft.ChatFormatting.RESET), bx + bw - tx - 10);
        int ty = by + 22;
        for (FormattedCharSequence w : wrapped) { g.drawString(font, w, tx, ty, narr ? 0xFFC8C8D8 : 0xFFF0F0F0, false); ty += 10; if (ty > by + bh - 10) break; }
        String hint = choosing() ? (host ? "Pick one" : "Waiting for whoever's playing their own character to choose...") : !typed() ? "" : last() ? (host ? "Click to continue" : "Click to close - the host moves the story on") : host ? "Click / Space" : "The host moves the story on";
        g.drawString(font, hint, bx + bw - font.width(hint) - 6, by + bh - 11, 0xFF8890A0, false);
        if (!tag.getString("place").isEmpty()) g.drawString(font, tag.getString("place"), 8, 8, 0xFFE8B030, true);
        super.render(g, mx, my, pt);
    }
}
