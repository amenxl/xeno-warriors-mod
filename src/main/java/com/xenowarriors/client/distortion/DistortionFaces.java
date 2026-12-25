package com.xenowarriors.client.distortion;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.you.YouSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * A made Distortion's face, drawn like the Xeno Warriors characters' faces: a 32x32 face on the front of the head
 * (the same face plane the characters wear), with eyes, brows and a mouth in their style - eye lines over the eye,
 * a coloured iris with a light, lashes below. The eyes are their own pick: painted Distortion eyes (Hollow, Void,
 * Slit, Glare, One Eye, Stitched X) or eyes like a Xeno Warriors character's, taken from that character's own face
 * for the moment's expression (shut, hurt, fierce, happy). The mouth and marks are the Face pick. The glowing parts
 * also glow in the dark. Painted once per look and kept.
 */
public final class DistortionFaces {
    private DistortionFaces() {}

    private static final Map<String, ResourceLocation[]> CACHE = new HashMap<>();
    private static int made;
    /** (Tests) faces painted, and faces drawn on a model. */
    public static int painted, drawn;

    private static ModelPart root, head;

    /** The plane the face is drawn on: just in front of the head, like the characters' (models/detail/*.json "face"). */
    private static ModelPart plane() {
        if (root == null) {
            MeshDefinition m = new MeshDefinition();
            m.getRoot().addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -8F, -4.08F, 8F, 8F, 0F), PartPose.ZERO);
            root = LayerDefinition.create(m, 16, 16).bakeRoot();
            head = root.getChild("head");
        }
        return root;
    }

    /** The eyes' own glow colour (the painted ones; a character's eyes: no tint). */
    public static int eyeColour(String eye) {
        return switch (eye) {
            case "slit", "glare", "one_eye" -> 0xFF3030;
            case "void" -> 0xB060FF;
            case "x" -> 0xC8C0D8;
            case "hollow" -> 0xF2F0FF;
            default -> 0xFFFFFF;
        };
    }

    /** Draws this Distortion's face on its head (from the layer, after the body). */
    public static void render(AbstractClientPlayer p, YouSlot s, PlayerModel<AbstractClientPlayer> parent, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        String mood = DistortionLookScreen.previewMood != null ? DistortionLookScreen.previewMood : DistortionLooks.mood(p);
        ResourceLocation[] t = textures(s, mood);
        ModelPart r = plane();
        head.copyFrom(parent.head);
        r.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(t[0])), light, overlay);
        if (t[1] != null) r.render(pose, buffers.getBuffer(RenderType.eyes(t[1])), 0xF000F0, overlay);   // (the glowing bits, bright in the dark)
        drawn++;
    }

    /**
     * A Corrupted Soul of yours in someone's body, like an enemy soul in one: their face drained dark with red eyes
     * that glow, and the body washed in a pulsing purple (the enemy-possessed look, client/corrupted/CorruptionTintLayer).
     */
    public static void renderPossessed(AbstractClientPlayer p, String look, PlayerModel<AbstractClientPlayer> parent, PoseStack pose, MultiBufferSource buffers, int light, int overlay, float pt) {
        ResourceLocation face = DistortionLooks.possessedFace(look);
        if (face != null) {
            ModelPart r = plane();
            head.copyFrom(parent.head);
            r.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(face)), light, overlay);
            r.render(pose, buffers.getBuffer(RenderType.eyes(face)), 0xF000F0, overlay);
        }
        var skin = DistortionLooks.possessed(look);
        if (skin != null) {
            float pulse = 0.30F + 0.10F * (float) Math.sin((p.tickCount + pt) * 0.12F);
            parent.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(skin.tex())), light, overlay, 0.55F, 0.12F, 0.9F, pulse);
        }
        possessedDrawn++;
    }
    public static int possessedDrawn;

    /** {face, glow (or null)} for this look and mood. */
    public static ResourceLocation[] textures(YouSlot s, String mood) {
        boolean white = s.dform == 1;
        int headCol = white ? 0xE6E6EC : s.dBody < 0 ? DistortionLooks.BLACK : s.dBody;
        String key = s.dface + "|" + s.deye + "|" + s.deyeCol + "|" + headCol + "|" + mood;
        ResourceLocation[] r = CACHE.get(key);
        if (r != null) return r;
        NativeImage face = new NativeImage(64, 64, true), glow = new NativeImage(64, 64, true);
        boolean anyGlow = paint(face, glow, s, mood, headCol, white);
        var tm = Minecraft.getInstance().getTextureManager();
        ResourceLocation f = tm.register("xw_dface_" + made, new DynamicTexture(face));
        ResourceLocation g = null;
        if (anyGlow) g = tm.register("xw_dglow_" + made, new DynamicTexture(glow));
        else glow.close();
        made++;
        painted++;
        r = new ResourceLocation[]{f, g};
        CACHE.put(key, r);
        return r;
    }

    // ------------------------------------------------------------------ painting (the face is x 2-29, y 6-29 of a 32x32 corner)

    private static int abgr(int rgb, int a) { return (a << 24) | ((rgb & 0xFF) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 0xFF); }
    private static int rgbOf(int abgr) { return ((abgr & 0xFF) << 16) | (abgr & 0xFF00) | ((abgr >> 16) & 0xFF); }
    private static int alphaOf(int abgr) { return (abgr >>> 24) & 0xFF; }
    private static int lum(int c) { return (((c >> 16) & 255) * 3 + ((c >> 8) & 255) * 6 + (c & 255)) / 10; }

    private static int shade(int rgb, int d) {
        int r = Math.max(0, Math.min(255, ((rgb >> 16) & 255) + d)), g = Math.max(0, Math.min(255, ((rgb >> 8) & 255) + d)), b = Math.max(0, Math.min(255, (rgb & 255) + d));
        return (r << 16) | (g << 8) | b;
    }

    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t), bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static NativeImage F, G;
    private static int HEAD;
    private static boolean GLOWED;

    private static void px(int x, int y, int rgb) { if (x >= 2 && x <= 29 && y >= 6 && y <= 29) F.setPixelRGBA(x, y, abgr(rgb, 255)); }
    /** A glowing pixel: on the face, and on the glow layer. */
    private static void gl(int x, int y, int rgb) { px(x, y, rgb); if (x >= 2 && x <= 29 && y >= 6 && y <= 29) { G.setPixelRGBA(x, y, abgr(rgb, 255)); GLOWED = true; } }
    private static void hline(int x0, int x1, int y, int rgb) { for (int x = x0; x <= x1; x++) px(x, y, rgb); }
    private static void ghline(int x0, int x1, int y, int rgb) { for (int x = x0; x <= x1; x++) gl(x, y, rgb); }

    static boolean paint(NativeImage face, NativeImage glow, YouSlot s, String mood, int headCol, boolean white) {
        F = face; G = glow; HEAD = headCol; GLOWED = false;
        for (int x = 0; x < 64; x++) for (int y = 0; y < 64; y++) { face.setPixelRGBA(x, y, 0); glow.setPixelRGBA(x, y, 0); }
        Random r = new Random(headCol * 31L + 7);
        for (int x = 2; x <= 29; x++) for (int y = 6; y <= 29; y++) px(x, y, shade(headCol, r.nextInt(5) - 2));
        boolean dark = lum(headCol) < 70;
        int line = dark ? 0x3A3448 : 0x15121A;                                       // eye lines and brows: a dim purple-grey on black (they'd vanish), dark on white
        int light = white ? 0x15121A : 0xE8E2F4;                                     // the mouth's colour
        String eye = s.deye;
        int ec = s.deyeCol >= 0 ? s.deyeCol : eyeColour(eye);
        if (white && s.deyeCol < 0 && !eye.startsWith("char:")) ec = 0x15121A;        // (White Skin: dark eyes)
        if (s.dface.equals("mask")) mask(white);
        if (eye.startsWith("char:")) characterEyes(eye.substring(5), mood, dark, s.deyeCol);
        else paintedEyes(eye, mood, ec, line, white);
        mouth(s.dface, mood, light, line, white);
        F = null; G = null;
        return GLOWED;
    }

    /** A bone-white mask over the upper face (eye holes cut where the eyes go). */
    private static void mask(boolean white) {
        int m = white ? 0x2A2630 : 0xE8E4EC, edge = white ? 0x151218 : 0xB8B2C4;
        for (int x = 3; x <= 28; x++) for (int y = 8; y <= 23; y++) {
            boolean round = (y == 8 || y == 23) && (x <= 4 || x >= 27);
            if (!round) px(x, y, (y == 8 || y == 23 || x == 3 || x == 28) ? edge : m);
        }
        for (int y = 14; y <= 20; y++) { hline(4, 10, y, HEAD); hline(21, 27, y, HEAD); }   // (the holes)
    }

    // the eye boxes: left x 4-10, right x 21-27; lash line rows 14-15, the eye 16-19, lower lashes 20; brows 10-11
    private static final int LX = 4, RX = 21, W = 7;

    private static void paintedEyes(String eye, String mood, int ec, int line, boolean white) {
        int hi = mix(ec, 0xFFFFFF, 0.55F), lo = shade(ec, -70), dark = white ? 0x15121A : 0x050407;
        boolean shut = mood.equals("shut"), hurt = mood.equals("hurt"), fierce = mood.equals("fierce"), happy = mood.equals("happy");
        // brows (XW style: a thin line, angled down when fierce)
        for (int[] e : new int[][]{{LX, 1}, {RX, -1}}) {
            int x0 = e[0] + 1, dir = e[1];
            for (int k = 0; k < 5; k++) {
                int y = fierce ? (dir > 0 ? 10 + k / 2 : 12 - k / 2) : 10 + (k == 0 || k == 4 ? 1 : 0);
                if (eye.equals("one_eye") && dir < 0) break;
                px(x0 + k, y, line);
            }
        }
        if (eye.equals("one_eye")) {                                                // one big eye, in the middle
            int cx = 12;
            if (shut) { ghline(cx, cx + 7, 18, ec); return; }
            for (int x = cx; x <= cx + 7; x++) px(x, 13, line);
            for (int y = 14; y <= 21; y++) for (int x = cx; x <= cx + 7; x++) {
                boolean corner = (y == 14 || y == 21) && (x == cx || x == cx + 7);
                if (!corner) gl(x, y, y <= 15 ? hi : ec);
            }
            for (int y = 15; y <= 20; y++) { px(cx + 3, y, dark); px(cx + 4, y, dark); }   // a slit pupil
            if (hurt) { for (int x = cx + 1; x <= cx + 6; x++) px(x, 17, dark); }
            gl(cx + 5, 15, 0xFFFFFF);
            return;
        }
        for (int[] e : new int[][]{{LX, 1}, {RX, -1}}) {
            int x0 = e[0], dir = e[1], x1 = x0 + W - 1;
            if (shut) {                                                             // closed: a curved lash line
                hline(x0 + 1, x1 - 1, 18, line); px(x0, 17, line); px(x1, 17, line);
                if (!eye.equals("x")) ghline(x0 + 2, x1 - 2, 19, lo);
                continue;
            }
            if (hurt) {                                                             // squeezed shut: > <
                int c = eye.equals("x") ? line : ec;
                for (int k = 0; k < 3; k++) { int xx = dir > 0 ? x0 + 1 + k : x1 - 1 - k; gl(xx, 15 + k, c); gl(xx, 19 - k, c); }
                gl(dir > 0 ? x0 + 4 : x1 - 4, 17, c);
                continue;
            }
            if (happy && !eye.equals("x")) {                                         // ^ ^
                for (int k = 0; k <= 3; k++) { gl(x0 + 3 - k, 16 + k, ec); gl(x0 + 3 + k, 16 + k, ec); }
                continue;
            }
            switch (eye) {
                case "x" -> {                                                       // stitched X eyes
                    for (int k = 0; k <= 4; k++) { gl(x0 + 1 + k, 15 + k, ec); gl(x1 - 1 - k, 15 + k, ec); }
                }
                case "void" -> {                                                    // black eyes, a glowing rim, a small white ring for the pupil
                    hline(x0, x1, 15, line);
                    for (int y = 16; y <= 19; y++) for (int x = x0; x <= x1; x++) px(x, y, dark);
                    for (int x = x0; x <= x1; x++) { gl(x, 15, lo); }
                    gl(x0, 16, lo); gl(x1, 16, lo); gl(x0, 19, lo); gl(x1, 19, lo);
                    int c = x0 + 3;
                    gl(c - 1, 17, ec); gl(c + 1, 17, ec); gl(c, 16, ec); gl(c, 18, ec);
                    gl(c, 17, 0xFFFFFF);
                }
                case "slit", "glare" -> {                                           // a glowing iris with a cat's slit; the glare's lid slants in
                    hline(x0, x1, 14, line); hline(x0 + 1, x1, 15, line);
                    for (int y = 16; y <= 19; y++) for (int x = x0 + 1; x <= x1 - 1; x++) gl(x, y, y == 16 ? hi : y == 19 ? lo : ec);
                    for (int y = 16; y <= 19; y++) px(x0 + 3, y, dark);
                    gl(x0 + 4, 16, 0xFFFFFF);
                    if (eye.equals("glare") || fierce) {                            // (the lid comes down toward the nose)
                        for (int k = 0; k < 4; k++) { int xx = dir > 0 ? x1 - k : x0 + k; for (int y = 16; y < 16 + Math.max(0, 3 - k); y++) px(xx, y, line); }
                    }
                    hline(x0 + 1, x1 - 1, 20, line);
                }
                default -> {                                                        // hollow: soft glowing eyes, no pupils (XW shape)
                    hline(x0, x1, 14, line); hline(x0 + 1, x1, 15, line);
                    for (int y = 16; y <= 19; y++) for (int x = x0 + 1; x <= x1 - 1; x++) {
                        boolean corner = y == 19 && (x == x0 + 1 || x == x1 - 1);
                        if (!corner) gl(x, y, y == 16 ? hi : ec);
                    }
                    gl(x0 + 4, 17, 0xFFFFFF);
                    if (fierce) for (int k = 0; k < 3; k++) px(dir > 0 ? x1 - 1 - k : x0 + 1 + k, 16, line);
                    hline(x0 + 2, x1 - 2, 20, line);
                }
            }
        }
    }

    /** Eyes (and brows) like that character's: from their own face for this expression, their skin left out. */
    private static void characterEyes(String id, String mood, boolean darkHead, int tint) {
        String expr = switch (mood) { case "shut" -> "blink"; case "hurt" -> "hurt"; case "fierce" -> "fierce"; case "happy" -> "happy"; default -> null; };
        NativeImage src = load(id, expr);
        if (src == null && expr != null) src = load(id, null);
        if (src == null) { paintedEyes("hollow", mood, 0xF2F0FF, darkHead ? 0x3A3448 : 0x15121A, false); return; }
        try {
            // their skin: the commonest colour of the upper face (a cheek pixel was Lexy's mask - so all her skin came along as "eyes")
            Map<Integer, Integer> seen = new HashMap<>();
            for (int y = 6; y <= 21; y++) for (int x = 2; x <= 29; x++) { int c = src.getPixelRGBA(x, y); if (alphaOf(c) >= 128) seen.merge(rgbOf(c), 1, Integer::sum); }
            int skin = 0, most = 0;
            for (var e : seen.entrySet()) if (e.getValue() > most) { most = e.getValue(); skin = e.getKey(); }
            // (nearly every face is painted with the same two whites and the same line colour: then what's what is certain -
            //  Kill's dark brown irises were taken for lines, and the pale characters' whites for skin)
            int lines = 0;
            for (int y = 14; y <= 20; y++) for (int x = 3; x <= 28; x++) if (dist(rgbOf(src.getPixelRGBA(x, y)), EYE_LINE) < 3) lines++;
            boolean painted = lines >= 8;
            int[][] eye = new int[32][32];                                           // (0: nothing; else the colour, with alpha)
            for (int y = 9; y <= 20; y++) for (int x = 3; x <= 28; x++) {
                if (x > 12 && x < 19) continue;                                       // (between the eyes: the nose)
                int c = src.getPixelRGBA(x, y);
                if (alphaOf(c) < 128) continue;
                int rgb = rgbOf(c);
                boolean sure = painted && (eyeWhite(rgb) || dist(rgb, EYE_LINE) < 6);
                if (!sure && (painted ? skinShade(rgb, skin) : skinLike(rgb, skin, y))) continue;
                eye[x][y] = 0xFF000000 | rgb;
            }
            marksOff(eye);                                                          // (tears, tattoos and scars under the eye: their marks, not their eyes)
            int lo = 255, hi = 0;                                                     // (the pupil: the darkest of the iris, when there's a lighter part)
            if (painted) for (int y = 14; y <= 20; y++) for (int x = 3; x <= 28; x++) {
                int rgb = eye[x][y] & 0xFFFFFF;
                if (eye[x][y] == 0 || eyeWhite(rgb) || dist(rgb, EYE_LINE) < 6) continue;
                lo = Math.min(lo, lum(rgb)); hi = Math.max(hi, lum(rgb));
            }
            boolean pupil = painted && lo < 45 && hi > lo * 1.6F + 8;
            for (int y = 9; y <= 20; y++) for (int x = 3; x <= 28; x++) {
                if (eye[x][y] == 0) continue;
                int rgb = eye[x][y] & 0xFFFFFF, l = lum(rgb), r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
                int max = Math.max(r, Math.max(g, b)), sat = max - Math.min(r, Math.min(g, b));
                boolean white = l > 215 && dist(rgb, 0xFFFFFF) < 60;
                boolean line = painted ? dist(rgb, EYE_LINE) < 6 : l < 60 && (sat < 34 || l < 12);
                if (line || y <= 13 && l < 110) { px(x, y, darkHead ? 0x3A3448 : rgb); continue; }   // (eye lines and brows: visible on a black head)
                if (pupil && y >= 14 && l <= lo + 2) { px(x, y, darkHead ? 0x1C1824 : rgb); continue; }
                int out = rgb;
                if (darkHead && l < 60) {                                            // (a dark iris: brighter, or it's lost on the black)
                    if (painted) {
                        float t = 78 + l, k = Math.max(1F, t * 1.35F / Math.max(1, max));
                        out = max < 24 || sat < 10 ? rgb(t, t - 6, t + 14) : rgb(r * k, g * k, b * k);
                    } else {
                        float k = Math.min(2.6F, 80F / Math.max(1, l));
                        out = rgb(r * k, g * k, b * k);
                    }
                }
                if (tint >= 0 && !white) out = mix(out, tint, 0.65F);                // (the iris, in the picked colour)
                if (darkHead) gl(x, y, out); else px(x, y, out);                     // (on a black head the eyes glow)
            }
        } finally { src.close(); }
    }

    /** The colours nearly every character's eyes are painted with: the white (shaded) and the lines. */
    private static final int EYE_WHITE = 0xF4F0EE, EYE_LINE = 0x191212;
    private static boolean eyeWhite(int c) { return dist(c, EYE_WHITE) < 7 || dist(c, 0xFFFFFF) < 7; }
    private static int rgb(float r, float g, float b) { return Math.min(255, Math.round(r)) << 16 | Math.min(255, Math.round(g)) << 8 | Math.min(255, Math.round(b)); }
    /** Skin, or barely a shade off it. */
    private static boolean skinShade(int c, int skin) {
        if (dist(c, skin) < 40) return true;
        float k = (((c >> 16) & 255) + ((c >> 8) & 255) + (c & 255) + 1F) / (((skin >> 16) & 255) + ((skin >> 8) & 255) + (skin & 255) + 1F);
        return k > 0.72F && k < 1.2F && Math.abs(((c >> 16) & 255) - ((skin >> 16) & 255) * k) < 14 && Math.abs(((c >> 8) & 255) - ((skin >> 8) & 255) * k) < 14 && Math.abs((c & 255) - (skin & 255) * k) < 14;
    }

    /** Their skin, or a shade of it (under the eye: a darker one still). */
    private static boolean skinLike(int c, int skin, int y) {
        if (dist(c, skin) < 40) return true;
        int cs = ((c >> 16) & 255) + ((c >> 8) & 255) + (c & 255), ss = ((skin >> 16) & 255) + ((skin >> 8) & 255) + (skin & 255);
        float k = (cs + 1F) / (ss + 1F);
        int off = y >= 19 ? 24 : 14;
        return k > (y >= 19 ? 0.4F : 0.6F) && k < 1.2F && Math.abs(((c >> 16) & 255) - ((skin >> 16) & 255) * k) < off
                && Math.abs(((c >> 8) & 255) - ((skin >> 8) & 255) * k) < off && Math.abs((c & 255) - (skin & 255) * k) < off;
    }

    /** Takes away every bit that's only under the eyes (joined to nothing above row 19). */
    private static void marksOff(int[][] eye) {
        boolean[][] been = new boolean[32][32];
        for (int x = 3; x <= 28; x++) for (int y = 9; y <= 20; y++) {
            if (eye[x][y] == 0 || been[x][y]) continue;
            java.util.List<int[]> bit = new java.util.ArrayList<>();
            bit.add(new int[]{x, y});
            been[x][y] = true;
            int top = 99;
            for (int i = 0; i < bit.size(); i++) {
                int[] q = bit.get(i);
                top = Math.min(top, q[1]);
                for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
                    int a = q[0] + dx, b = q[1] + dy;
                    if (a < 3 || a > 28 || b < 9 || b > 20 || eye[a][b] == 0 || been[a][b]) continue;
                    been[a][b] = true;
                    bit.add(new int[]{a, b});
                }
            }
            if (top >= 19) for (int[] q : bit) eye[q[0]][q[1]] = 0;
        }
    }

    private static int dist(int a, int b) {
        return Math.abs(((a >> 16) & 255) - ((b >> 16) & 255)) + Math.abs(((a >> 8) & 255) - ((b >> 8) & 255)) + Math.abs((a & 255) - (b & 255));
    }

    private static NativeImage load(String id, String expr) {
        ResourceLocation rl = XenoWarriors.id("textures/entity/character/" + id + "_face" + (expr == null ? "" : "_" + expr) + ".png");
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(rl);
            if (res.isEmpty()) return null;
            try (var in = res.get().open()) { return NativeImage.read(in); }
        } catch (Exception e) { return null; }
    }

    /** The mouth and marks (the Face pick), in the moment's mood. */
    private static void mouth(String f, String mood, int light, int line, boolean white) {
        boolean hurt = mood.equals("hurt"), fierce = mood.equals("fierce"), happy = mood.equals("happy");
        int purple = white ? 0x6A1AA8 : 0x9A4AE8, dark = white ? 0x2A0A10 : 0x050407, teeth = white ? 0xF4F4F8 : 0xF2F0FF;
        switch (f) {
            case "cracked" -> {                                                     // glowing cracks across the face
                int[][] c = {{3, 7}, {4, 8}, {5, 9}, {5, 10}, {6, 11}, {7, 12}, {7, 13}, {26, 21}, {25, 22}, {25, 23}, {24, 24}, {23, 25}, {22, 25}, {22, 26}, {14, 6}, {14, 7}, {15, 8}};
                for (int[] q : c) gl(q[0], q[1], purple);
            }
            case "weeping" -> {                                                     // tears running from both eyes
                for (int y = 21; y <= 28; y++) { gl(6, y, y % 3 == 0 ? shade(purple, -40) : purple); gl(25, y, y % 3 == 1 ? shade(purple, -40) : purple); }
            }
            default -> {}
        }
        if (f.equals("none") && !happy && !hurt && !fierce) return;
        if (happy && !f.equals("mask") && !f.equals("stitched")) {                    // a wide open smile
            hline(11, 20, 24, light); px(10, 23, light); px(21, 23, light);
            for (int x = 12; x <= 19; x++) px(x, 25, dark);
            hline(13, 18, 26, light);
            return;
        }
        if (fierce && !f.equals("stitched")) {                                       // teeth bared
            hline(12, 19, 24, line);
            for (int x = 12; x <= 19; x++) px(x, 25, (x % 2 == 0) ? teeth : shade(teeth, -60));
            hline(12, 19, 26, line);
            return;
        }
        if (hurt && !f.equals("stitched")) {                                         // a wavy, pained mouth
            px(12, 25, light); px(13, 24, light); px(14, 25, light); px(15, 24, light); px(16, 25, light); px(17, 24, light); px(18, 25, light);
            return;
        }
        switch (f) {
            case "plain", "cracked" -> hline(14, 17, 25, light);
            case "frown", "weeping" -> { hline(14, 17, 24, light); px(13, 25, light); px(18, 25, light); }
            case "smirk" -> { hline(14, 17, 25, light); px(18, 24, light); px(19, 24, light); }
            case "grin" -> {                                                        // a wide toothy grin (like Kill's)
                hline(9, 22, 24, line);
                for (int x = 10; x <= 21; x++) px(x, 25, (x % 2 == 0) ? teeth : shade(teeth, -70));
                hline(10, 21, 26, line);
                px(8, 23, line); px(23, 23, line);
            }
            case "fangs" -> {                                                       // a small open mouth, two fangs
                hline(12, 19, 24, line);
                for (int x = 12; x <= 19; x++) px(x, 25, dark);
                hline(13, 18, 26, line);
                px(13, 25, teeth); px(18, 25, teeth); px(13, 26, teeth); px(18, 26, teeth);
            }
            case "stitched" -> {                                                    // a stitched-shut mouth
                hline(9, 22, 25, light);
                for (int x = 10; x <= 21; x += 2) { px(x, 24, shade(light, -60)); px(x, 26, shade(light, -60)); }
            }
            case "mask" -> hline(13, 18, 26, light);
            default -> {}
        }
    }
}
