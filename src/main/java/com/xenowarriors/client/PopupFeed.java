package com.xenowarriors.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.network.PartySyncPacket;
import com.xenowarriors.network.PopupPacket;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.xenowarriors.client.portrait.PortraitScreen.*;

/**
 * The pop-up feed on the left side of the screen: slanted banners with a picture of who it's about (a party member,
 * bot or pet) - someone's down, wants a team attack, joined, a pet ran away or levelled up... At most 3 at a time; a new
 * one goes on top of the last, older ones fade out sooner, and each fades away on its own after a few seconds.
 * Party ones come from the synced party list (watched here); the rest arrive as PopupPackets from the server.
 */
public final class PopupFeed implements IGuiOverlay {
    private static final long LIFE = 7000, FADE = 1500, SLIDE = 250;
    private static final int MAX = 3;

    private record Pop(int style, UUID subject, int type, int pet, String title, String text, String face, long born) {}

    private static final List<Pop> POPS = com.xenowarriors.client.ClientReset.trackAll(new ArrayList<>());     // oldest first

    /** The small news cards (DragonMineZ bot / mission news): their own little stack, so they never push the real
     *  alerts out. Up to 4, see-through, no sound. */
    private static final List<Pop> NEWS = com.xenowarriors.client.ClientReset.trackAll(new ArrayList<>());
    private static final int NEWS_MAX = 6;
    private static final long NEWS_LIFE = 6000;
    /** (tests) news cards / chat lines shown since start. */
    public static int newsCards, newsChat;
    public static String lastNewsChat = "";

    public static void push(int style, UUID subject, int type, int pet, String title, String text, String face) {
        long now = Util.getMillis();
        if (style == PopupPacket.NEWS || style == PopupPacket.MSG) {
            Minecraft mc = Minecraft.getInstance();
            if (style == PopupPacket.NEWS && ClientSettings.dmzNewsInChat() || style == PopupPacket.MSG && ClientSettings.modMessagesInChat()) {             // (the setting: in chat, as it used to be)
                net.minecraft.ChatFormatting c = net.minecraft.ChatFormatting.getByName(face);
                mc.gui.getChat().addMessage(net.minecraft.network.chat.Component.literal(text).withStyle(c == null || !c.isColor() ? net.minecraft.ChatFormatting.AQUA : c));
                newsChat++;
                lastNewsChat = text;
                return;
            }
            for (Pop p : NEWS) if (p.text.equals(text) && now - p.born < 3000) return;
            NEWS.add(new Pop(style, subject, type, pet, title, text, face, now));
            while (NEWS.size() > NEWS_MAX) NEWS.remove(0);
            newsCards++;
            return;
        }
        // the same news twice in a row (e.g. a re-sync): skip
        for (Pop p : POPS) if (p.subject.equals(subject) && p.title.equals(title) && now - p.born < 3000) return;
        POPS.add(new Pop(style, subject, type, pet, title, text, face, now));
        while (POPS.size() > MAX) POPS.remove(0);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && style != PopupPacket.INFO)
            mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    style == PopupPacket.DANGER ? net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value() : net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(),
                    style == PopupPacket.DANGER ? 0.7F : 1.5F, 0.5F));
    }

    // ------------------------------------------------------------------ party news (from the synced party list)

    private record Seen(boolean down, boolean low, String name, int type, boolean bot) {}
    private static final Map<UUID, Seen> SEEN = com.xenowarriors.client.ClientReset.track(new HashMap<>());
    private static boolean primed;

    /** Called whenever the party list arrives. */
    public static void party(List<PartySyncPacket.Member> list) {
        Minecraft mc = Minecraft.getInstance();
        UUID me = mc.player == null ? null : mc.player.getUUID();
        Map<UUID, Seen> now = new HashMap<>();
        for (PartySyncPacket.Member m : list) {
            boolean low = m.maxHealth() > 0 && m.health() / m.maxHealth() < 0.3F && !m.knockedOut();
            now.put(m.id(), new Seen(m.knockedOut(), low, m.name(), m.type(), m.bot()));
            if (m.id().equals(me) || !primed) continue;
            Seen was = SEEN.get(m.id());
            if (was == null) push(PopupPacket.GOOD, m.id(), m.type(), -1, m.bot() ? "Bot joined" : "Joined the party", m.name() + (m.bot() ? " is fighting with you." : " joined your party."), "normal");
            else {
                if (m.knockedOut() && !was.down) push(PopupPacket.DANGER, m.id(), m.type(), -1, "Down!", m.name() + " is down! Get to them.", "exhausted");
                else if (!m.knockedOut() && was.down) push(PopupPacket.GOOD, m.id(), m.type(), -1, "Back up", m.name() + " is back on their feet.", "normal");
                else if (low && !was.low) push(PopupPacket.DANGER, m.id(), m.type(), -1, "Low health", m.name() + " needs help!", "hurt");
            }
        }
        if (primed) for (Map.Entry<UUID, Seen> e : SEEN.entrySet())
            if (!now.containsKey(e.getKey()) && !e.getKey().equals(me) && !list.isEmpty())
                push(PopupPacket.INFO, e.getKey(), e.getValue().type(), -1, "Left the party", e.getValue().name() + (e.getValue().bot() ? " was sent home." : " left the party."), "normal");
        SEEN.clear();
        SEEN.putAll(now);
        primed = true;
    }

    public static void reset() { SEEN.clear(); POPS.clear(); NEWS.clear(); primed = false; }

    /** (tests) how many news cards are up right now. */
    public static int newsShown() { return NEWS.size(); }

    // ------------------------------------------------------------------ drawing

    private static float[] colors(int style) {   // top-left rgb, bottom-right rgb
        return switch (style) {
            case PopupPacket.DANGER -> new float[]{0.95F, 0.35F, 0.35F, 0.55F, 0.08F, 0.18F};
            case PopupPacket.REQUEST -> new float[]{1F, 0.72F, 0.3F, 0.85F, 0.3F, 0.35F};
            case PopupPacket.GOOD -> new float[]{0.3F, 0.85F, 0.6F, 0.15F, 0.45F, 0.7F};
            case PopupPacket.PET -> new float[]{1F, 0.6F, 0.25F, 0.65F, 0.35F, 0.85F};
            default -> new float[]{0.2F, 0.7F, 0.95F, 0.42F, 0.3F, 0.85F};
        };
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partial, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (POPS.isEmpty() && NEWS.isEmpty() || mc.player == null || mc.options.hideGui) return;
        if (com.xenowarriors.client.rhythm.RhythmScreen.quiet()) return;          // (not over a Style of Life's note lanes - they'll show after)
        long now = Util.getMillis();
        Font font = mc.font;
        int w = 150, h = 26, gap = 9;
        float baseY = height * 0.47F;                         // left side, above the chat area
        int party = com.xenowarriors.client.party.PartyHud.shownTop();
        if (party > 0) baseY = Math.max(h + gap + 4, Math.min(baseY, party - 2));   // (and above the classic party frames)
        boolean journey = com.xenowarriors.client.journey.JourneyClient.active() && com.xenowarriors.client.journey.JourneyClient.phase() != 0;
        if (journey) { baseY = Math.max(baseY, 140F); while (POPS.size() > 1) POPS.remove(0); }   // (on a Journey: one at a time, under its info)
        int floor = com.xenowarriors.client.story.StoryHud.bottom;                   // (a mission's objective, top left: never over it)
        if (floor > 0) baseY = Math.max(baseY, floor + 8 + POPS.size() * (h + gap));
        int n = POPS.size();
        for (int i = n - 1; i >= 0; i--) {
            Pop p = POPS.get(i);
            int age = (int) (now - p.born), depth = n - 1 - i;    // 0 = newest
            long life = LIFE - depth * 1800L;                     // older ones go sooner
            if (age > life) { POPS.remove(i); continue; }
            float alpha = Mth.clamp((life - age) / (float) FADE, 0F, 1F) * (depth == 0 ? 1F : depth == 1 ? 0.85F : 0.65F);
            float slide = ease(Mth.clamp(age / (float) SLIDE, 0F, 1F));
            int x = Math.round(6 - (1F - slide) * (w + 20));
            int y = Math.round(baseY - (i + 1) * (h + gap));          // oldest at the bottom, each new one above the last
            drawPop(g, font, p, x, y, w, h, alpha);
        }
        // the news cards: smaller and see-through, stacked above the alerts
        int top = Math.round(baseY - POPS.size() * (h + gap)) - 4;
        int ngap = 3, nw = 168;
        int m = NEWS.size(), y = top;
        for (int i = m - 1; i >= 0; i--) {
            Pop p = NEWS.get(i);
            boolean msg = p.style == PopupPacket.MSG;
            int nh = msg ? 27 : 17, cw = msg ? 196 : nw;
            int age = (int) (now - p.born), depth = m - 1 - i;
            long life = (msg ? 4500 + p.text.length() * 45L : NEWS_LIFE) - depth * 900L;
            if (age > life) { NEWS.remove(i); continue; }
            float alpha = Mth.clamp((life - age) / (float) FADE, 0F, 1F) * (msg ? (depth == 0 ? 0.85F : 0.7F) : depth == 0 ? 0.62F : 0.5F);
            float slide = ease(Mth.clamp(age / (float) SLIDE, 0F, 1F));
            int x = Math.round(4 - (1F - slide) * (cw + 10));
            y -= nh + ngap;
            if (y < Math.max(2, floor)) continue;
            drawNews(g, font, p, x, y, cw, nh, alpha);
        }
    }

    /** A compact news card: thin translucent strip, a little face, the title and up to two small lines. */
    private static void drawNews(GuiGraphics g, Font font, Pop p, int x, int y, int w, int h, float a) {
        if (p.style == PopupPacket.MSG) { drawMsg(g, font, p, x, y, w, h, a); return; }
        int back = Math.round(a * 0.7F * 255) << 24;
        g.fill(x, y, x + w, y + h, back | 0x0C1420);
        g.fill(x, y, x + 2, y + h, Math.round(a * 255) << 24 | 0x5FC8FF);
        int ta = Math.max(5, Math.round(a * 255)) << 24;
        int tx = x + 4;
        CharacterType t = CharacterType.values()[Mth.clamp(p.type, 0, CharacterType.values().length - 1)];
        if (t != CharacterType.NONE && a > 0.25F) {
            try {
                if (HudFaces.hasArt(t)) KhHud.portrait(g, HudFaces.texture(t, "normal"), x + 3, y + 1, h - 2, false);
                else HudHead.draw(g, HudHead.find(p.subject), t, x + 3, y + 1, h - 2, false);
            } catch (Throwable ignored) {}
            tx = x + h + 3;
        }
        int avail = x + w - 3 - tx;
        g.pose().pushPose();
        g.pose().translate(tx, y + 2F, 0);
        g.pose().scale(0.5F, 0.5F, 1F);
        g.drawString(font, p.title.toUpperCase(java.util.Locale.ROOT), 0, 0, ta | 0xFFE7A0, false);
        g.pose().popPose();
        var lines = font.getSplitter().splitLines(p.text, (int) (avail / 0.55F), net.minecraft.network.chat.Style.EMPTY);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            String s = lines.get(i).getString();
            if (i == 1 && lines.size() > 2) s = font.plainSubstrByWidth(s, (int) (avail / 0.55F) - font.width("\u2026")).stripTrailing() + "\u2026";
            g.pose().pushPose();
            g.pose().translate(tx, y + 7F + i * 5F, 0);
            g.pose().scale(0.55F, 0.55F, 1F);
            g.drawString(font, s, 0, 0, ta | 0xFFFFFF, false);
            g.pose().popPose();
        }
    }

    /** A message card: its colour down the side, a face, up to three lines of text a bit bigger than the news. */
    private static void drawMsg(GuiGraphics g, Font font, Pop p, int x, int y, int w, int h, float a) {
        net.minecraft.ChatFormatting f = net.minecraft.ChatFormatting.getByName(p.face);
        int col = f != null && f.getColor() != null ? f.getColor() : 0x5FC8FF;
        g.fill(x, y, x + w, y + h, Math.round(a * 0.75F * 255) << 24 | 0x0C1420);
        g.fill(x, y, x + 2, y + h, Math.round(a * 255) << 24 | col);
        int ta = Math.max(5, Math.round(a * 255)) << 24;
        int tx = x + 5;
        CharacterType t = CharacterType.values()[Mth.clamp(p.type, 0, CharacterType.values().length - 1)];
        if (t != CharacterType.NONE && a > 0.25F) {
            try {
                if (HudFaces.hasArt(t)) KhHud.portrait(g, HudFaces.texture(t, "normal"), x + 4, y + 3, 14, false);
                else HudHead.draw(g, HudHead.find(p.subject), t, x + 4, y + 3, 14, false);
            } catch (Throwable ignored) {}
            tx = x + 21;
        }
        float k = 0.68F;
        int avail = x + w - 3 - tx;
        var lines = font.getSplitter().splitLines(p.text, (int) (avail / k), net.minecraft.network.chat.Style.EMPTY);
        for (int i = 0; i < Math.min(3, lines.size()); i++) {
            String s = lines.get(i).getString();
            if (i == 2 && lines.size() > 3) s = font.plainSubstrByWidth(s, (int) (avail / k) - font.width("\u2026")).stripTrailing() + "\u2026";
            g.pose().pushPose();
            g.pose().translate(tx, y + 3F + i * 7.5F, 0);
            g.pose().scale(k, k, 1F);
            g.drawString(font, s, 0, 0, ta | (i == 0 ? lighten(col) : 0xFFFFFF), false);
            g.pose().popPose();
        }
    }

    private static int lighten(int c) { return Math.min(255, (c >> 16 & 255) + 60) << 16 | Math.min(255, (c >> 8 & 255) + 60) << 8 | Math.min(255, (c & 255) + 60); }

    private static float ease(float t) { return 1F - (1F - t) * (1F - t) * (1F - t); }

    private static void drawPop(GuiGraphics g, Font font, Pop p, int x, int y, int w, int h, float a) {
        float[] c = colors(p.style);
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder bb = begin();
        float sk = 6;
        // tech lines above and below, offset like the reference
        quad(bb, m, x + 10, y - 3, x + w * 0.62F, y - 3, x + w * 0.62F - 1, y - 2, x + 9, y - 2, c[0], c[1], c[2], 0.9F * a, c[3], c[4], c[5], 0.5F * a);
        quad(bb, m, x + w * 0.35F, y + h + 2, x + w - 4, y + h + 2, x + w - 5, y + h + 3, x + w * 0.35F - 1, y + h + 3, c[3], c[4], c[5], 0.5F * a, c[0], c[1], c[2], 0.9F * a);
        // dark backing, then the colour gradient banner (slanted ends)
        quad(bb, m, x + sk - 1, y - 1, x + w + 1, y - 1, x + w - sk + 1, y + h + 1, x - 1, y + h + 1, 0F, 0F, 0F, 0.55F * a, 0F, 0F, 0F, 0.55F * a);
        quad(bb, m, x + sk, y, x + w, y, x + w - sk, y + h, x, y + h, c[0], c[1], c[2], 0.92F * a, c[3], c[4], c[5], 0.92F * a);
        // a lighter top band and little star specks
        quad(bb, m, x + sk, y, x + w, y, x + w - 1.5F, y + 4, x + sk - 1.5F, y + 4, 1F, 1F, 1F, 0.22F * a, 1F, 1F, 1F, 0.08F * a);
        long seed = p.born;
        for (int i = 0; i < 9; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            float sx = x + 10 + ((seed >>> 33) % (w - 50)), sy = y + 6 + ((seed >>> 20) % (h - 9));
            quad(bb, m, sx, sy, sx + 1, sy, sx + 1, sy + 1, sx, sy + 1, 1F, 1F, 1F, 0.7F * a, 1F, 1F, 1F, 0.7F * a);
        }
        // the left edge accent
        quad(bb, m, x - 4, y + 3, x - 2, y + 3, x - 2, y + h - 3, x - 4, y + h - 3, c[0], c[1], c[2], a, c[0], c[1], c[2], a);
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.enableCull();

        int ta = Math.max(5, Math.round(a * 255)) << 24;
        g.pose().pushPose();
        g.pose().translate(x + 7, y + 3.5F, 0);
        g.pose().scale(0.75F, 0.75F, 1F);
        g.drawString(font, p.title.toUpperCase(java.util.Locale.ROOT), 0, 0, ta | 0xFFF6D8, true);
        g.pose().popPose();
        int avail = w - 44;
        if (font.width(p.text) * 0.8F <= avail) {
            g.pose().pushPose();
            g.pose().translate(x + 7, y + 13.5F, 0);
            g.pose().scale(0.8F, 0.8F, 1F);
            g.drawString(font, p.text, 0, 0, ta | 0xFFFFFF, true);
            g.pose().popPose();
        } else {                                              // too long for one line: two smaller lines (it used to just cut off)
            var lines = font.getSplitter().splitLines(p.text, (int) (avail / 0.6F), net.minecraft.network.chat.Style.EMPTY);
            for (int i = 0; i < Math.min(2, lines.size()); i++) {
                String s = lines.get(i).getString();
                if (i == 1 && lines.size() > 2) s = font.plainSubstrByWidth(s, (int) (avail / 0.6F) - font.width("…")).stripTrailing() + "…";
                g.pose().pushPose();
                g.pose().translate(x + 7, y + 12F + i * 6.5F, 0);
                g.pose().scale(0.6F, 0.6F, 1F);
                g.drawString(font, s, 0, 0, ta | 0xFFFFFF, true);
                g.pose().popPose();
            }
        }

        // the picture: overlapping the right end, poking out above the banner
        if (a > 0.25F) picture(g, p, x + w - 34, y - 6, 32);
    }

    private static void picture(GuiGraphics g, Pop p, int x, int y, int size) {
        if (p.pet >= 0) {
            LivingEntity e = HudHead.find(p.subject);
            if (e != null) {
                float bh = Math.max(0.4F, e.getBbHeight());
                int scale = p.pet == 2 ? Math.round(size * 1.2F / Math.max(0.8F, bh * 0.55F)) : Math.round(size * (p.pet == 0 ? 1.15F : 1.4F));
                g.fill(x, y, x + size, y + size, 0x90000000);
                g.enableScissor(x, y, x + size, y + size + 6);
                try {
                    InventoryScreen.renderEntityInInventory(g, x + size / 2, Math.round(y + size * (p.pet == 2 ? 0.45F : 0.62F) + bh * 0.8F * scale), scale,
                            new Quaternionf().rotateZ((float) Math.PI).mul(new Quaternionf().rotateY(-0.6F)), null, e);
                } finally { g.disableScissor(); }
            } else {
                g.pose().pushPose();
                g.pose().translate(x + 4, y + 8, 0);
                g.pose().scale(1.5F, 1.5F, 1F);
                g.renderItem(new ItemStack(p.pet == 0 ? Items.FOX_SPAWN_EGG : p.pet == 1 ? Items.BAT_SPAWN_EGG : Items.WITHER_SKELETON_SKULL), 0, 0);
                g.pose().popPose();
            }
            return;
        }
        CharacterType t = CharacterType.values()[Mth.clamp(p.type, 0, CharacterType.values().length - 1)];
        if (t == CharacterType.NONE) return;
        if (HudFaces.hasArt(t)) KhHud.portrait(g, HudFaces.texture(t, p.face.isEmpty() ? "normal" : p.face), x, y, size, p.style == PopupPacket.DANGER);
        else HudHead.draw(g, HudHead.find(p.subject), t, x, y, size, p.style == PopupPacket.DANGER);
    }

    static { XenoWarriors.LOGGER.debug("PopupFeed ready"); }
}
