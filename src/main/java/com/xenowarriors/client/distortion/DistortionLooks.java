package com.xenowarriors.client.distortion;

import com.mojang.blaze3d.platform.NativeImage;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.client.you.YouSkinClient;
import com.xenowarriors.you.YouSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * A made Distortion's skin, painted here from its look: pitch black by default (body, arms and legs each recoloured if
 * picked), one of the corrupted faces glowing on its head - with its expression (eyes shut, hurt, fierce, happy, from the
 * same moments as everyone's faces) - its hair preset (left off when it wears its DragonMineZ hair, so the two never
 * overlap; it's in the skin itself, so Epic Fight's animations show the same), glowing cracks when it's hurt (battle
 * damage), and White Skin's white. A Corrupted Soul in someone's body wears their skin with red eyes. Each look is
 * painted once and kept.
 */
public final class DistortionLooks {
    private DistortionLooks() {}

    private static final Map<String, YouSkinClient.Look> CACHE = new HashMap<>();
    private static int made;
    /** (Tests) skins painted. */
    public static int painted;
    /** The creator's preview: the look being made (null: the slot's own). */
    public static YouSlot preview;

    public static final int BLACK = 0x0C0B10;

    /** This Distortion's skin right now. */
    public static YouSkinClient.Look of(AbstractClientPlayer p, YouSlot s) {
        if (!s.possessing.isEmpty() && !s.possLook.isEmpty()) {
            YouSkinClient.Look l = possessed(s.possLook);
            if (l != null) return l;
        }
        String mood = mood(p);
        int dmg = damage(p);
        return look(s, mood, dmg);
    }

    /** A look by its parts (the creator's preview uses it too). */
    public static YouSkinClient.Look look(YouSlot s, String mood, int dmg) {
        boolean white = s.dform == 1;
        boolean hair = s.dHair > 0 && !(s.dmzHair && net.minecraftforge.fml.ModList.get().isLoaded("dragonminez"));
        String key = s.dface + "|" + s.dBody + "|" + s.dArms + "|" + s.dLegs + "|" + (hair ? s.dHair + ":" + s.dHairColour : "-") + "|" + s.dBodyTex + ":" + s.dArmTex + ":" + s.deye + ":" + s.deyeCol + "|" + mood + "|" + dmg + "|" + white;
        YouSkinClient.Look l = CACHE.get(key);
        if (l != null) return l;
        NativeImage img = new NativeImage(64, 64, true);
        paint(img, s, mood, dmg, white, hair);
        ResourceLocation loc = Minecraft.getInstance().getTextureManager().register("xw_distortion_" + (made++), new DynamicTexture(img));
        l = new YouSkinClient.Look(loc, false);
        CACHE.put(key, l);
        painted++;
        return l;
    }

    /** The moment's face: shut, hurt, fierce, happy or normal (from the characters' own expression picker). */
    public static String moodOf(AbstractClientPlayer p) { return mood(p); }

    static String mood(AbstractClientPlayer p) {
        String e = com.xenowarriors.client.render.CharacterDetailLayer.expressionOf(p, com.xenowarriors.character.CharacterType.YOU);
        if (e == null) return "normal";
        if (e.endsWith("_b")) e = e.substring(0, e.length() - 2);
        return switch (e) {
            case "blink", "sleep", "snore", "sense", "rest", "pod" -> "shut";
            case "hurt", "hurt_heavy", "wince", "panic", "dizzy", "sad", "starving", "starving2", "shocked" -> "hurt";
            case "shout", "fierce", "concentrate", "determined", "angry", "focused" -> "fierce";
            case "happy", "grin", "excited", "eat", "eat2", "laugh" -> "happy";
            default -> "normal";
        };
    }

    static int damage(AbstractClientPlayer p) {
        if (!p.isAlive() || p.isCreative() || com.xenowarriors.client.ClientCharacterData.isPreviewing()) return 0;
        float hp = p.getHealth() / Math.max(1F, p.getMaxHealth());
        return hp <= 0.25F ? 2 : hp <= 0.5F ? 1 : 0;
    }

    // ------------------------------------------------------------------ painting

    private static int abgr(int rgb, int a) { return (a << 24) | ((rgb & 0xFF) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 0xFF); }

    private static int shade(int rgb, int d) {
        int r = Math.max(0, Math.min(255, ((rgb >> 16) & 255) + d)), g = Math.max(0, Math.min(255, ((rgb >> 8) & 255) + d)), b = Math.max(0, Math.min(255, (rgb & 255) + d));
        return (r << 16) | (g << 8) | b;
    }

    private static void fill(NativeImage img, int x0, int y0, int w, int h, int rgb, Random r, int side) {
        for (int x = x0; x < x0 + w; x++) for (int y = y0; y < y0 + h; y++) img.setPixelRGBA(x, y, abgr(shade(rgb, side + r.nextInt(7) - 3), 255));
    }

    private static void px(NativeImage img, int x, int y, int rgb) { img.setPixelRGBA(x, y, abgr(rgb, 255)); }

    /** One box's six faces (u, v: its texture corner; w, h, d: its size). */
    private static void box(NativeImage img, int u, int v, int w, int h, int d, int rgb, Random r) {
        fill(img, u + d, v, w, d, rgb, r, 10);                 // top
        fill(img, u + d + w, v, w, d, rgb, r, -8);             // bottom
        fill(img, u, v + d, d, h, rgb, r, -5);                 // right side
        fill(img, u + d, v + d, w, h, rgb, r, 0);              // front
        fill(img, u + d + w, v + d, d, h, rgb, r, -5);         // left side
        fill(img, u + 2 * d + w, v + d, w, h, rgb, r, -10);    // back
    }

    static void paint(NativeImage img, YouSlot s, String mood, int dmg, boolean white, boolean hair) {
        Random r = new Random((s.dface + s.dBody + s.dArms + s.dLegs).hashCode());
        for (int x = 0; x < 64; x++) for (int y = 0; y < 64; y++) img.setPixelRGBA(x, y, 0);
        int body = white ? 0xE6E6EC : s.dBody < 0 ? BLACK : s.dBody, arms = white ? 0xE6E6EC : s.dArms < 0 ? body : s.dArms, legs = white ? 0xDADAE2 : s.dLegs < 0 ? body : s.dLegs;
        int head = body;
        box(img, 0, 0, 8, 8, 8, head, r);                       // head
        box(img, 16, 16, 8, 12, 4, body, r);                    // body
        box(img, 40, 16, 4, 12, 4, arms, r);                    // right arm
        box(img, 32, 48, 4, 12, 4, arms, r);                    // left arm
        box(img, 0, 16, 4, 12, 4, legs, r);                     // right leg
        box(img, 16, 48, 4, 12, 4, legs, r);                    // left leg
        int pg = s.deyeCol >= 0 ? s.deyeCol : DistortionFaces.eyeColour(s.deye);   // (the textures' glow: the eyes' colour - or, for white eyes, Distortion purple)
        if (s.deyeCol < 0 && (pg & 0xFF) > 0xB0 && ((pg >> 8) & 0xFF) > 0xB0 && ((pg >> 16) & 0xFF) > 0xB0) pg = 0x9A4AE0;
        if (white) pg = 0x6A1AA8;
        DistortionPatterns.body(img, s.dBodyTex, body, pg, new Random(31L * s.dBodyTex + 7));
        DistortionPatterns.arms(img, s.dArmTex, arms, pg, new Random(37L * s.dArmTex + 11));
        int glow = white ? 0x15121A : faceColor(s.dface);
        face(img, s.dface, mood, glow, white ? 0x15121A : 0xF2F0FF, head);
        if (hair) hair(img, s.dHair, s.dHairColour < 0 ? 0x101014 : s.dHairColour, r);
        if (dmg > 0) cracks(img, dmg, white ? 0x6A1AA8 : 0xB85AFF, r);
    }

    static int faceColor(String face) {
        return switch (face) { case "slit", "glare", "one_eye" -> 0xFF3030; case "void", "cracked" -> 0xB060FF; default -> 0xF2F0FF; };
    }

    /** The face, on the head's front (x 8-15, y 8-15), in its mood. */
    static void face(NativeImage img, String f, String mood, int eye, int light, int head) {
        int L = 9, R = 13, Y = 11;                               // eye corners: left eye x 9-10, right 13-14, row 11-12
        boolean shut = mood.equals("shut"), hurt = mood.equals("hurt"), fierce = mood.equals("fierce"), happy = mood.equals("happy");
        int dark = 0x050407;
        switch (f) {
            case "mask" -> { for (int x = 8; x < 16; x++) for (int y = 9; y < 13; y++) px(img, x, y, 0xE8E4EC); eye = dark; }
            case "cracked" -> { int[][] c = {{8, 9}, {9, 10}, {10, 10}, {11, 11}, {15, 13}, {14, 14}, {13, 14}, {12, 15}}; for (int[] q : c) px(img, q[0], q[1], 0x8A3AE0); }
            default -> {}
        }
        if (f.equals("one_eye")) {
            if (shut) { for (int x = 10; x < 14; x++) px(img, x, 12, eye); }
            else { for (int x = 10; x < 13; x++) for (int y = 10; y < 13; y++) px(img, x, y, eye); px(img, 11, 11, hurt ? dark : light); }
        } else if (shut) {
            for (int x : new int[]{L, L + 1, R, R + 1}) px(img, x, Y + 1, eye);
        } else if (hurt) {
            px(img, L, Y, eye); px(img, L + 1, Y + 1, eye); px(img, R + 1, Y, eye); px(img, R, Y + 1, eye);   // (squeezed shut in pain)
        } else {
            switch (f) {
                case "slit", "glare" -> { for (int x : new int[]{L, L + 1, R, R + 1}) px(img, x, Y + 1, eye); if (f.equals("glare")) { px(img, L, Y, eye); px(img, R + 1, Y, eye); } }
                case "stitched" -> { px(img, L, Y, eye); px(img, L + 1, Y + 1, eye); px(img, L + 1, Y, eye); px(img, L, Y + 1, eye); px(img, R, Y, eye); px(img, R + 1, Y + 1, eye); px(img, R + 1, Y, eye); px(img, R, Y + 1, eye); }
                case "void" -> { for (int x : new int[]{L, L + 1, R, R + 1}) for (int y = Y; y <= Y + 1; y++) px(img, x, y, eye); px(img, L, Y, light); px(img, R + 1, Y, light); }
                case "hollow" -> { for (int x : new int[]{L, L + 1, R, R + 1}) for (int y = Y; y <= Y + 1; y++) px(img, x, y, eye); px(img, L + 1, Y + 1, dark); px(img, R, Y + 1, dark); }
                default -> { for (int x : new int[]{L, L + 1, R, R + 1}) for (int y = Y; y <= Y + 1; y++) px(img, x, y, eye); }
            }
            if (fierce) { px(img, L, Y, head); px(img, R + 1, Y, head); px(img, L + 1, Y - 1, eye); px(img, R, Y - 1, eye); }   // (narrowed, brows down)
        }
        if (f.equals("weeping") && !happy) { px(img, L, Y + 2, 0x7A3AC0); px(img, L, Y + 3, 0x5A2A90); px(img, R + 1, Y + 2, 0x7A3AC0); px(img, R + 1, Y + 3, 0x5A2A90); }
        // the mouth
        int m = f.equals("mask") ? 0xE8E4EC : light;
        if (f.equals("grin") || happy) { for (int x = 9; x < 15; x++) px(img, x, 14, m); px(img, 9, 13, m); px(img, 14, 13, m); for (int x = 10; x < 14; x += 2) px(img, x, 14, dark); }
        else if (fierce) { for (int x = 10; x < 14; x++) for (int y = 13; y < 15; y++) px(img, x, y, x == 10 || x == 13 ? m : 0x7A1018); }
        else if (hurt) { px(img, 10, 14, m); px(img, 11, 13, m); px(img, 12, 14, m); px(img, 13, 13, m); }
        else if (f.equals("stitched")) { for (int x = 9; x < 15; x++) px(img, x, 14, 0x9A9AA8); for (int x = 10; x < 14; x += 2) px(img, x, 13, 0x9A9AA8); }
        else if (!f.equals("hollow") && !f.equals("void") && !f.equals("mask") && !f.equals("one_eye")) { px(img, 11, 14, m); px(img, 12, 14, m); }
    }

    /** Hair: on the head's top and upper sides, and the hat layer for its shape. */
    static void hair(NativeImage img, int style, int col, Random r) {
        int hi = shade(col, 18);
        for (int x = 8; x < 16; x++) for (int y = 0; y < 8; y++) px(img, x, y, (x + y) % 3 == 0 ? hi : col);     // top of the head
        int rows = switch (style) { case 1, 6 -> 1; case 2, 3 -> 2; case 7 -> 3; default -> 2; };
        for (int x = 0; x < 32; x++) for (int y = 8; y < 8 + rows; y++) { if (x >= 8 && x < 16 && (style == 1 || style == 6)) continue; px(img, x, y, r.nextInt(4) == 0 ? hi : col); }   // fringe and sides
        if (style == 4 || style == 5) for (int x = 24; x < 32; x++) for (int y = 8; y < 16; y++) px(img, x, y, r.nextInt(4) == 0 ? hi : col);   // long: down the back
        if (style == 4) for (int y = 8; y < 15; y++) { px(img, 0, y, col); px(img, 7, y, col); px(img, 16, y, col); px(img, 23, y, col); }   // and down the sides
        if (style == 7) for (int y = 8; y < 14; y++) { for (int x = 0; x < 3; x++) px(img, x, y, col); for (int x = 21; x < 24; x++) px(img, x, y, col); }   // bob
        // the hat layer: spikes, a messy top, a mohawk, a ponytail
        switch (style) {
            case 2 -> { for (int x = 40; x < 48; x += 2) { px(img, x, 0 + (x / 2) % 3, col); } for (int x = 40; x < 48; x++) for (int y = 0; y < 8; y++) if ((x + y) % 2 == 0) px(img, x, y, hi); }
            case 3 -> { for (int x = 40; x < 48; x++) for (int y = 0; y < 8; y++) if (r.nextInt(3) > 0) px(img, x, y, r.nextBoolean() ? col : hi); for (int x = 40; x < 48; x++) if (r.nextBoolean()) px(img, x, 8, col); }
            case 5 -> { for (int x = 58; x < 62; x++) for (int y = 8; y < 16; y++) px(img, x, y, (y % 2 == 0) ? hi : col); }
            case 6 -> { for (int x = 43; x < 45; x++) for (int y = 0; y < 8; y++) px(img, x, y, hi); for (int y = 8; y < 11; y++) { px(img, 43, y, col); px(img, 44, y, col); } }
            default -> {}
        }
    }

    /** Battle damage: glowing cracks over the body and limbs (more when badly hurt). */
    static void cracks(NativeImage img, int dmg, int col, Random r) {
        int[][] zones = {{20, 20, 8, 12}, {32, 20, 8, 12}, {44, 20, 4, 12}, {36, 52, 4, 12}, {4, 20, 4, 12}, {20, 52, 4, 12}, {8, 8, 8, 8}};
        int n = dmg == 1 ? 3 : 7;
        Random cr = new Random(77);
        for (int k = 0; k < n; k++) {
            int[] z = zones[k % zones.length];
            int x = z[0] + cr.nextInt(z[2]), y = z[1] + cr.nextInt(z[3]);
            for (int step = 0; step < 4 + dmg * 2; step++) {
                if (x < z[0] || x >= z[0] + z[2] || y < z[1] || y >= z[1] + z[3]) break;
                if (!(z[0] == 8 && y >= 10 && y <= 15 && x >= 9 && x <= 14)) px(img, x, y, step % 2 == 0 ? col : shade(col, -50));   // (never over the eyes and mouth)
                x += cr.nextInt(3) - 1; y += 1;
            }
        }
    }

    // ------------------------------------------------------------------ possessed: their skin, red eyes

    /** A body it's in: "char:<id>" a show character, "skin:<key>" one of your own, "npc:<look>" a person. */
    static YouSkinClient.Look possessed(String look) {
        YouSkinClient.Look l = CACHE.get("poss|" + look);
        if (l != null) return l;
        if (look.startsWith("skin:")) {
            YouSkinClient.Look sk = YouSkinClient.look(look.substring(5));
            return sk;                                                          // (their own skin as it is; null: still loading)
        }
        String[] p = paths(look);
        if (p == null) return null;
        try {
            var rm = Minecraft.getInstance().getResourceManager();
            // the body drained dark, like a body an enemy Corrupted Soul has taken: the ready-made dark skin if there is one
            boolean ready = p[2] != null && rm.getResource(XenoWarriors.id(p[2])).isPresent();
            var res = rm.getResource(XenoWarriors.id(ready ? p[2] : p[0]));
            if (res.isEmpty()) return null;
            NativeImage img;
            try (var in = res.get().open()) { img = NativeImage.read(in); }
            if (img.getWidth() != 64 || img.getHeight() != 64) { img.close(); return null; }
            if (!ready) drain(img, true);
            // (the face is drawn on the face plane, not pasted into the skin - pasting its 32x32 layout over the skin's
            //  head was the garbled red band on a possessed person's face; only a skin with its own painted face gets red eyes)
            if (!hasFace(look)) redEyes(img);
            ResourceLocation loc = Minecraft.getInstance().getTextureManager().register("xw_possessed_" + look.replaceAll("[^a-z0-9_]", "_").toLowerCase(Locale.ROOT), new DynamicTexture(img));
            l = new YouSkinClient.Look(loc, false);
            CACHE.put("poss|" + look, l);
            painted++;
            return l;
        } catch (Throwable t) { XenoWarriors.LOGGER.warn("Couldn't paint a possessed look {}", look, t); return null; }
    }

    /** {skin, HD face, ready-made dark skin (or null), ready-made dark face (or null)} for a possessed look. */
    static String[] paths(String look) {
        String id;
        if (look.startsWith("char:")) id = "char_" + look.substring(5);
        else if (look.startsWith("npc:")) id = look.substring(4);
        else return null;
        if (id.startsWith("char_")) {
            String c = id.substring(5), ch = "textures/entity/character/";
            return new String[]{ch + c + ".png", ch + c + "_face.png", "textures/entity/npc/char_" + c + "_dark.png", ch + c + "_possessed_face.png"};
        }
        String n = "textures/entity/npc/";
        return new String[]{n + id + ".png", n + id + "_face.png", n + id + "_dark.png", n + id + "_face_dark.png"};
    }

    private static final Map<String, Boolean> HAS_FACE = new HashMap<>();
    static boolean hasFace(String look) {
        return HAS_FACE.computeIfAbsent(look, k -> {
            String[] p = paths(k);
            var rm = Minecraft.getInstance().getResourceManager();
            return p != null && (rm.getResource(XenoWarriors.id(p[1])).isPresent() || rm.getResource(XenoWarriors.id(p[3])).isPresent());
        });
    }

    /** The possessed body's face for the face plane: their ready-made dark face, or their face drained with red eyes (null: none). */
    public static ResourceLocation possessedFace(String look) {
        ResourceLocation[] c = FACES.get(look);
        if (c != null) return c[0];
        ResourceLocation out = null;
        String[] p = paths(look);
        if (p != null) try {
            var rm = Minecraft.getInstance().getResourceManager();
            if (rm.getResource(XenoWarriors.id(p[3])).isPresent()) out = XenoWarriors.id(p[3]);
            else {
                var res = rm.getResource(XenoWarriors.id(p[1]));
                if (res.isPresent()) {
                    NativeImage f;
                    try (var in = res.get().open()) { f = NativeImage.read(in); }
                    drain(f, false);
                    out = Minecraft.getInstance().getTextureManager().register("xw_possface_" + look.replaceAll("[^a-z0-9_]", "_").toLowerCase(Locale.ROOT), new DynamicTexture(f));
                }
            }
        } catch (Throwable t) { XenoWarriors.LOGGER.warn("Couldn't paint a possessed face {}", look, t); }
        FACES.put(look, new ResourceLocation[]{out});
        return out;
    }
    private static final Map<String, ResourceLocation[]> FACES = new HashMap<>();

    /**
     * Drained toward black-purple, the way enemy-possessed bodies look (tools/xw/npcs darken()). On a face (not
     * {@code skin}): the irises turn glowing red and the whites dark, so the eyes burn red out of the dark face.
     */
    static void drain(NativeImage img, boolean skin) {
        int w = img.getWidth(), h = img.getHeight();
        for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) {
            int c = img.getPixelRGBA(x, y), a = c >>> 24;
            if (a == 0) continue;
            int r = c & 255, g = (c >> 8) & 255, b = (c >> 16) & 255;
            boolean eyeRows = !skin && y >= 14 * h / 64 && y <= 20 * h / 64 && x < w / 2;
            int lum = (r * 3 + g * 5 + b * 2) / 10, sat = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
            if (eyeRows && lum > 200 && sat < 40) { img.setPixelRGBA(x, y, abgr(0x3A0A10, a)); continue; }              // (the whites, dark)
            if (eyeRows && lum > 35 && sat > 30) { img.setPixelRGBA(x, y, abgr(lum > 120 ? 0xFF4040 : 0xD01020, a)); continue; }   // (the irises, burning red)
            img.setPixelRGBA(x, y, abgr(((int) (lum * 0.16F + 10) << 16) | ((int) (lum * 0.12F + 6) << 8) | (int) (lum * 0.18F + 12), a));
        }
    }

    /** The eyes on a skin's own painted face (the pixels in the eye rows unlike the skin around them) turn glowing red. */
    static void redEyes(NativeImage img) {
        int sr = 0, sg = 0, sb = 0, n = 0;
        for (int x = 9; x < 15; x++) { int c = img.getPixelRGBA(x, 14); sr += c & 255; sg += (c >> 8) & 255; sb += (c >> 16) & 255; n++; }   // (the cheeks' tone)
        sr /= n; sg /= n; sb /= n;
        for (int x = 8; x < 16; x++) for (int y = 11; y <= 13; y++) {
            int c = img.getPixelRGBA(x, y);
            int dr = (c & 255) - sr, dg = ((c >> 8) & 255) - sg, db = ((c >> 16) & 255) - sb;
            if (dr * dr + dg * dg + db * db > 2400) img.setPixelRGBA(x, y, abgr((c & 255) + ((c >> 8) & 255) + ((c >> 16) & 255) > 450 ? 0xFF5050 : 0xC81020, 255));
        }
    }

    /** Resources reloaded: paint them again when next needed. */
    public static void forget() { CACHE.clear(); FACES.clear(); HAS_FACE.clear(); }
}
