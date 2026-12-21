package com.xenowarriors.client.distortion;

import com.mojang.blaze3d.platform.NativeImage;

import java.util.Random;

/**
 * A made Distortion's body and arm textures (the user: "more types of alternate body textures and arm textures"),
 * painted over its body / arm colour. The glowing bits use its eyes' glow colour.
 * Body: around the torso (x 16-39, y 20-31: side, front, side, back). Arms: around each arm (right x 40-55, y 20-31;
 * left x 32-47, y 52-63 - side, front, side, back) and the hands (their bottom faces).
 */
final class DistortionPatterns {
    private DistortionPatterns() {}

    private static final int BONE = 0xD6CFBF, BONE_D = 0xA8A090, METAL = 0x4A4A56, METAL_L = 0x7A7A88, CLOTH = 0x5A4A3A, CLOTH_D = 0x463A2E, WRAP = 0xD8D0C0, WRAP_D = 0xB0A898;

    private static int abgr(int rgb) { return 0xFF000000 | ((rgb & 0xFF) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 0xFF); }

    private static void px(NativeImage img, int x, int y, int rgb) { if (x >= 0 && x < 64 && y >= 0 && y < 64) img.setPixelRGBA(x, y, abgr(rgb)); }

    static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    // ------------------------------------------------------------------ the torso: u 0-23 around (0-3 right side, 4-11 front, 12-15 left side, 16-23 back), v 0-11 down

    private static void t(NativeImage img, int u, int v, int rgb) { px(img, 16 + Math.floorMod(u, 24), 20 + v, rgb); }
    /** On the front (x 0-7). */
    private static void f(NativeImage img, int x, int v, int rgb) { t(img, 4 + x, v, rgb); }
    /** On the back (x 0-7). */
    private static void b(NativeImage img, int x, int v, int rgb) { t(img, 16 + x, v, rgb); }

    static void body(NativeImage img, int pat, int base, int glow, Random r) {
        int dim = mix(base, glow, 0.55F);
        switch (pat) {
            case 1 -> {                                                       // Veins: glowing veins spreading from the chest
                for (int k = 0; k < 7; k++) {
                    int u = 6 + r.nextInt(4) + (k >= 4 ? 12 : 0), v = 4 + r.nextInt(3);
                    for (int s = 0; s < 9; s++) { t(img, u, v, s < 2 ? glow : dim); u += r.nextInt(3) - 1; v += r.nextBoolean() ? 1 : -1; if (v < 0 || v > 11) break; }
                }
            }
            case 2 -> {                                                       // Ribcage: bones showing through
                for (int v = 1; v < 10; v++) { f(img, 3, v, BONE); f(img, 4, v, BONE_D); }
                for (int v : new int[]{3, 5, 7}) for (int x = 0; x < 8; x++) if (x != 3 && x != 4) f(img, x, v, x == 0 || x == 7 ? BONE_D : BONE);
                for (int v : new int[]{3, 5, 7}) { t(img, 3, v, BONE_D); t(img, 12, v, BONE_D); }
                for (int v = 0; v < 12; v++) b(img, 3, v, v % 2 == 0 ? BONE : BONE_D);   // (the spine)
            }
            case 3 -> {                                                       // Core: a glowing heart in the chest
                for (int x = 2; x < 6; x++) for (int v = 3; v < 7; v++) f(img, x, v, dim);
                for (int x = 3; x < 5; x++) for (int v = 4; v < 6; v++) f(img, x, v, glow);
                int[][] rays = {{1, 2}, {6, 2}, {1, 7}, {6, 7}, {0, 1}, {7, 1}, {0, 8}, {7, 8}, {3, 8}, {4, 9}};
                for (int[] q : rays) f(img, q[0], q[1], mix(base, glow, 0.35F));
                for (int x = 3; x < 5; x++) for (int v = 4; v < 6; v++) b(img, x, v, mix(base, glow, 0.3F));   // (shining through)
            }
            case 4 -> {                                                       // Cracked Shell: dark plates, glow in the cracks
                int plate = mix(base, 0x3A3640, 0.6F);
                for (int u = 0; u < 24; u++) for (int v = 0; v < 12; v++) t(img, u, v, r.nextInt(5) == 0 ? mix(plate, 0x000000, 0.25F) : plate);
                for (int k = 0; k < 5; k++) {
                    int u = r.nextInt(24), v = r.nextInt(12);
                    for (int s = 0; s < 7; s++) { t(img, u, v, s % 3 == 0 ? glow : dim); u += r.nextBoolean() ? 1 : 0; v += r.nextInt(3) - 1; if (v < 0 || v > 11) break; }
                }
            }
            case 5 -> {                                                       // Tendrils: dark tendrils winding up, glowing at the tips
                int dark = mix(base, 0x000000, 0.5F), lite = mix(base, 0xFFFFFF, 0.12F);
                for (int k = 0; k < 6; k++) {
                    int u = k * 4 + r.nextInt(3), v = 11;
                    int len = 6 + r.nextInt(5);
                    for (int s = 0; s < len; s++) { t(img, u, v, s == len - 1 ? glow : s % 2 == 0 ? dark : lite); v--; if (s % 2 == 1) u += r.nextBoolean() ? 1 : -1; if (v < 0) break; }
                }
            }
            case 6 -> {                                                       // Chains: a chain across the chest and back
                for (int s = 0; s < 12; s++) { f(img, Math.min(7, s * 8 / 12), s, s % 2 == 0 ? 0x8A8A94 : 0x55555E); b(img, 7 - Math.min(7, s * 8 / 12), s, s % 2 == 0 ? 0x8A8A94 : 0x55555E); }
                for (int x = 0; x < 8; x++) { f(img, x, 9, x % 2 == 0 ? 0x8A8A94 : 0x55555E); b(img, x, 9, x % 2 == 0 ? 0x8A8A94 : 0x55555E); }
                t(img, 3, 9, 0x6A6A74); t(img, 12, 9, 0x6A6A74);
            }
            case 7 -> {                                                       // Stitches: sewn together down the middle and across
                int st = 0x9A9AA8;
                for (int v = 0; v < 12; v++) { f(img, 3, v, mix(base, 0x000000, 0.4F)); if (v % 2 == 0) { f(img, 2, v, st); f(img, 4, v, st); } }
                for (int x = 0; x < 8; x++) { b(img, x, 6, mix(base, 0x000000, 0.4F)); if (x % 2 == 1) { b(img, x, 5, st); b(img, x, 7, st); } }
                for (int u = 0; u < 4; u++) if (u % 2 == 0) { t(img, u, 4, st); t(img, 12 + u, 8, st); }
            }
            case 8 -> {                                                       // Runes: glowing marks
                int[][][] glyphs = {{{0, 0}, {1, 0}, {2, 0}, {1, 1}, {1, 2}}, {{0, 0}, {0, 1}, {0, 2}, {1, 1}, {2, 0}, {2, 2}}, {{1, 0}, {0, 1}, {2, 1}, {1, 2}}, {{0, 0}, {2, 0}, {1, 1}, {0, 2}, {2, 2}}};
                int[][] at = {{2, 1}, {0, 6}, {5, 7}, {18, 2}, {21, 7}, {1, 4}, {13, 6}};
                for (int k = 0; k < at.length; k++) for (int[] q : glyphs[k % glyphs.length]) t(img, at[k][0] + q[0], at[k][1] + q[1], k < 3 ? glow : dim);
            }
            case 9 -> {                                                       // Tattered Wrap: torn cloth bound around it
                for (int u = 0; u < 24; u++) for (int v : new int[]{2, 3, 4, 7, 8, 9}) {
                    boolean edge = (v == 2 || v == 7) ? r.nextInt(3) == 0 : (v == 4 || v == 9) && r.nextInt(3) == 0;
                    if (!edge) t(img, u, v, (u + v) % 4 == 0 ? CLOTH_D : CLOTH);
                }
                for (int v = 9; v < 12; v++) if (r.nextBoolean()) f(img, 5, v, CLOTH_D);   // (a loose end)
            }
            case 10 -> {                                                      // Hollow Chest: a hole right through
                for (int x = 2; x < 6; x++) for (int v = 3; v < 8; v++) f(img, x, v, 0x000000);
                for (int x = 1; x < 7; x++) { f(img, x, 2, dim); f(img, x, 8, dim); }
                for (int v = 3; v < 8; v++) { f(img, 1, v, dim); f(img, 6, v, dim); }
                f(img, 2, 3, glow); f(img, 5, 7, glow);
                for (int x = 2; x < 6; x++) for (int v = 3; v < 8; v++) b(img, x, v, 0x000000);
                for (int x = 1; x < 7; x++) { b(img, x, 2, dim); b(img, x, 8, dim); }
            }
            default -> {}
        }
    }

    // ------------------------------------------------------------------ an arm: u 0-15 around (0-3 outer side, 4-7 front, 8-11 inner side, 12-15 back), v 0-11 down; and its hand

    private static void a(NativeImage img, boolean left, int u, int v, int rgb) {
        u = Math.floorMod(u, 16);
        if (left) {                                   // (the left arm's outer side is its texture's left side: x 40-43)
            int x = u < 4 ? 40 + u : u < 8 ? 36 + (u - 4) : u < 12 ? 32 + (u - 8) : 44 + (u - 12);
            px(img, x, 52 + v, rgb);
        } else px(img, 40 + u, 20 + v, rgb);
    }

    private static void hand(NativeImage img, boolean left, int x, int y, int rgb) { px(img, (left ? 40 : 48) + x, (left ? 48 : 16) + y, rgb); }

    static void arms(NativeImage img, int pat, int base, int glow, Random r) {
        for (boolean left : new boolean[]{false, true}) arm(img, left, pat, base, glow, new Random(r.nextLong()));
    }

    private static void arm(NativeImage img, boolean L, int pat, int base, int glow, Random r) {
        int dim = mix(base, glow, 0.55F);
        switch (pat) {
            case 1 -> {                                                       // Veins: glowing up from the hand
                for (int k = 0; k < 4; k++) {
                    int u = k * 4 + 1, v = 11;
                    for (int s = 0; s < 10; s++) { a(img, L, u, v, s < 3 ? glow : dim); v--; if (r.nextInt(3) == 0) u += r.nextBoolean() ? 1 : -1; }
                }
                for (int x = 0; x < 4; x++) for (int y = 0; y < 4; y++) if ((x + y) % 2 == 0) hand(img, L, x, y, dim);
            }
            case 2 -> {                                                       // Claws: dark hands with pale claws
                int dark = mix(base, 0x000000, 0.5F);
                for (int u = 0; u < 16; u++) for (int v = 8; v < 12; v++) a(img, L, u, v, dark);
                for (int u = 4; u < 8; u++) a(img, L, u, 11, u % 2 == 0 ? 0xE6E2EC : dark);
                for (int u : new int[]{4, 6}) a(img, L, u, 10, 0xB8B4C4);
                a(img, L, 9, 11, 0xE6E2EC);
                for (int x = 0; x < 4; x++) for (int y = 0; y < 4; y++) hand(img, L, x, y, y == 0 && x % 2 == 0 ? 0xE6E2EC : dark);
            }
            case 3 -> {                                                       // Bandages: wrapped all the way down
                for (int u = 0; u < 16; u++) for (int v = 0; v < 12; v++) {
                    int band = Math.floorMod(v * 2 - u / 2, 5);
                    if (band < 3 && !(v < 2 && r.nextInt(3) == 0)) a(img, L, u, v, band == 0 ? WRAP_D : WRAP);
                }
                for (int x = 0; x < 4; x++) for (int y = 0; y < 4; y++) hand(img, L, x, y, (x + y) % 2 == 0 ? WRAP : WRAP_D);
            }
            case 4 -> {                                                       // Shards: crystals growing out of the shoulder and arm
                int[][] sh = {{1, 0}, {2, 0}, {1, 1}, {2, 1}, {2, 2}, {0, 2}, {1, 3}, {5, 1}, {6, 2}, {13, 0}, {14, 1}, {1, 6}, {2, 7}, {6, 7}};
                for (int[] q : sh) a(img, L, q[0], q[1], (q[0] + q[1]) % 3 == 0 ? mix(glow, 0xFFFFFF, 0.4F) : (q[0] + q[1]) % 3 == 1 ? glow : dim);
                for (int x = 0; x < 4; x++) px(img, (L ? 36 : 44) + x, L ? 48 : 16, dim);   // (the shoulder's top)
                px(img, L ? 37 : 45, L ? 49 : 17, glow);
            }
            case 5 -> {                                                       // Bone: the forearm's bone showing
                for (int v = 4; v < 12; v++) { a(img, L, 1, v, BONE); a(img, L, 2, v, BONE_D); a(img, L, 5, v, v % 3 == 0 ? BONE_D : BONE); }
                a(img, L, 1, 3, BONE_D); a(img, L, 5, 3, BONE_D);
                for (int x = 0; x < 4; x++) hand(img, L, x, 0, BONE);
            }
            case 6 -> {                                                       // Tendrils: winding down the arm, glowing at the fingers
                int dark = mix(base, 0x000000, 0.5F), lite = mix(base, 0xFFFFFF, 0.12F);
                for (int k = 0; k < 3; k++) {
                    int u = k * 5 + r.nextInt(3);
                    for (int v = 0; v < 12; v++) { a(img, L, u, v, v == 11 ? glow : v % 2 == 0 ? dark : lite); if (v % 3 == 2) u += r.nextBoolean() ? 1 : -1; }
                }
                hand(img, L, 1, 1, glow); hand(img, L, 2, 2, glow);
            }
            case 7 -> {                                                       // Runes: glowing bands
                for (int u = 0; u < 16; u++) { a(img, L, u, 3, u % 3 == 0 ? dim : glow); a(img, L, u, 8, u % 3 == 1 ? dim : glow); }
                a(img, L, 5, 5, glow); a(img, L, 6, 5, glow); a(img, L, 5, 6, dim); a(img, L, 1, 5, dim); a(img, L, 13, 6, dim);
            }
            case 8 -> {                                                       // Gauntlets: armoured forearms and hands
                for (int u = 0; u < 16; u++) for (int v = 6; v < 12; v++) a(img, L, u, v, v == 6 || v == 9 ? METAL_L : METAL);
                for (int u = 4; u < 8; u++) a(img, L, u, 11, u % 2 == 0 ? 0x9A9AAA : METAL_L);
                a(img, L, 5, 7, glow); a(img, L, 6, 7, glow);
                for (int x = 0; x < 4; x++) for (int y = 0; y < 4; y++) hand(img, L, x, y, (x + y) % 3 == 0 ? METAL_L : METAL);
            }
            default -> {}
        }
    }
}
