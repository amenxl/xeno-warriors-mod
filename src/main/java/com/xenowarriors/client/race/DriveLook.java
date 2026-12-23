package com.xenowarriors.client.race;

import com.mojang.blaze3d.platform.NativeImage;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Drive Form outfits (the user's pick: "recoloured outfit", as in Kingdom Hearts 2): in one of Kingdom Keys' Drive Forms
 * a character's clothes take the form's colours - Valor red, Wisdom blue, Limit slate, Master gold, Final silver-white,
 * Anti black - their skin, face and hair as they are. Works on every outfit: the clothes are told from the skin by the
 * character's own skin tone (from their face), and the head (hair, face) is left alone. Very dark lines stay dark.
 */
public final class DriveLook {
    private DriveLook() {}

    private static final Map<String, ResourceLocation> DONE = new HashMap<>();
    /** (Tests) outfits recoloured; a form to show on everyone instead (null = off). */
    public static int recoloured;
    public static String testForm;

    /** The colour a Drive Form turns clothes (-1: none / not one we colour). */
    public static int color(String form) {
        if (form == null || form.isEmpty() || form.endsWith(":none")) return -1;
        String f = form.toLowerCase();
        if (f.contains("valor")) return 0xC4202C;
        if (f.contains("wisdom")) return 0x2C50D4;
        if (f.contains("limit")) return 0x5C6A9C;
        if (f.contains("master")) return 0xE6B420;
        if (f.contains("final")) return 0xE8EAF4;
        if (f.contains("anti")) return 0x16141C;
        return -1;
    }

    private static final Map<Integer, Object[]> BOTS = com.xenowarriors.client.ClientReset.track(new HashMap<>());   // (forgotten on logout: entity ids start over in the next world)

    /** (KkBotDrivePacket) A bot Drove: its avatar wears the form's colours till it ends. */
    public static void botDrove(int id, String form, int ticks) {
        var mc = Minecraft.getInstance();
        if (mc.level != null) BOTS.put(id, new Object[]{form, mc.level.getGameTime() + ticks});
    }

    public static String form(AbstractClientPlayer p) {
        if (testForm != null) return testForm;
        if (p instanceof com.xenowarriors.client.bot.BotAvatar av && av.bot() != null) {       // (a bot's avatar: its own Drive, if any)
            Object[] d = BOTS.get(av.bot().getId());
            var mc = Minecraft.getInstance();
            return d != null && mc.level != null && mc.level.getGameTime() < (Long) d[1] ? (String) d[0] : null;
        }
        if (!com.xenowarriors.compat.kk.Kk.loaded()) return null;
        try { return com.xenowarriors.compat.kk.Kk.drive(p); } catch (Throwable t) { return null; }
    }

    /** The skin (the head - face and hair - left alone). */
    public static ResourceLocation tint(ResourceLocation tex, AbstractClientPlayer p, CharacterType type) { return tint(tex, p, type, true); }

    /** A skin, or (skin false) a detail sheet - the 3D clothes and hair: everything but the hair (its mask) and skin. */
    public static ResourceLocation tint(ResourceLocation tex, AbstractClientPlayer p, CharacterType type, boolean skin) {
        if (tex == null || type == CharacterType.NONE || type == CharacterType.YOU) return tex;
        int col = color(form(p));
        if (col < 0) return tex;
        int[] ref = RaceLook.ref(type);
        if (ref == null) return tex;
        String key = tex + "|" + Integer.toHexString(col) + "|" + type.getId() + "|" + skin;
        ResourceLocation done = DONE.get(key);
        if (done != null) return done;
        ResourceLocation out = tex;
        ResourceLocation base = FormHair.origin(tex);
        ResourceLocation maskId = FormHair.maskFor(base);
        try (NativeImage src = RaceLook.load(base); NativeImage mask = maskId == null ? null : FormHair.load(maskId)) {
            if (src != null && (!skin || src.getWidth() == 64 && src.getHeight() == 64)) {
                NativeImage im = new NativeImage(src.getWidth(), src.getHeight(), true);
                im.copyFrom(src);
                recolor(im, ref, col, skin ? 16 * src.getHeight() / 64 : 0, mask != null && mask.getWidth() == src.getWidth() && mask.getHeight() == src.getHeight() ? mask : null);
                out = XenoWarriors.id("drive/" + Integer.toHexString(key.hashCode()));
                Minecraft.getInstance().getTextureManager().register(out, new DynamicTexture(im));
                recoloured++;
            }
        } catch (Exception e) {
            XenoWarriors.LOGGER.warn("Couldn't recolour {} for a Drive Form", tex, e);
        }
        DONE.put(key, out);
        return out;
    }

    public static void clear() { DONE.clear(); }

    private static float lum(int r, int g, int b) { return 0.3F * r + 0.59F * g + 0.11F * b; }

    static void recolor(NativeImage im, int[] ref, int col, int fromY, NativeImage hair) {
        float rl = lum(ref[0], ref[1], ref[2]);
        float[] rn = {ref[0] / Math.max(1F, rl), ref[1] / Math.max(1F, rl), ref[2] / Math.max(1F, rl)};
        int cr = (col >> 16) & 255, cg = (col >> 8) & 255, cb = col & 255;
        float cl = Math.max(1F, lum(cr, cg, cb));
        boolean dark = cl < 40;                                                  // (Anti: everything worn goes near black)
        for (int y = fromY; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) {   // (a skin: below the head - body, arms, legs and their outer layers)
            if (hair != null && (hair.getPixelRGBA(x, y) >>> 24) > 100) continue;   // (their hair: as it is)
            int c = im.getPixelRGBA(x, y);
            int a = c >>> 24;
            if (a == 0) continue;
            int r = c & 255, g = (c >> 8) & 255, b = (c >> 16) & 255;
            float l = lum(r, g, b);
            if (l < 22) continue;                                                // (outlines stay)
            float k = l / Math.max(1F, rl);
            float d = Math.abs(r / l - rn[0]) + Math.abs(g / l - rn[1]) + Math.abs(b / l - rn[2]);
            if (k >= 0.55F && k <= 1.3F && d <= 0.22F) continue;                 // (their skin: as it is)
            float s = dark ? 0.25F + l / 255F * 0.6F : l / 150F;                // (keep the shading: light parts light, dark parts dark)
            int nr = Math.min(255, Math.round(cr * s + (dark ? l * 0.18F : 0))), ng = Math.min(255, Math.round(cg * s + (dark ? l * 0.18F : 0))), nb = Math.min(255, Math.round(cb * s + (dark ? l * 0.2F : 0)));
            if (!dark && col == 0xE8EAF4) { nr = ng = nb = Math.min(255, Math.round(120 + l * 0.55F)); nb = Math.min(255, nb + 8); }   // (Final: silver to white)
            im.setPixelRGBA(x, y, (a << 24) | (nb << 16) | (ng << 8) | nr);
        }
    }
}
