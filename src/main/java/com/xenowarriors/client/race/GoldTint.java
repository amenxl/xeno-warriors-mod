package com.xenowarriors.client.race;

import com.mojang.blaze3d.platform.NativeImage;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.client.compat.DmzForms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Super Saiyan gold for tails and wings (the user, Dec 2026): a copy of a texture with every pixel turned gold, its
 * shading kept - drawn on the wings and tails while their owner is a Super Saiyan (SSJ, SSJ2, SSJ3 and their grades).
 */
public final class GoldTint {
    private GoldTint() {}

    /** Super Saiyan gold: light, the usual and the shadow. */
    public static final int GOLD = 0xFFD84A, LIGHT = 0xFFF2A8;
    private static final Map<ResourceLocation, ResourceLocation> DONE = new HashMap<>();
    /** (Tests) gold copies made. */
    public static int made;

    /** Their wings and tails go gold now. */
    public static boolean on(AbstractClientPlayer p) { return p != null && DmzForms.golden(p); }

    /** {@code tex}, in gold if {@code p}'s a Super Saiyan. */
    public static ResourceLocation maybe(ResourceLocation tex, AbstractClientPlayer p) { return tex != null && on(p) ? of(tex) : tex; }

    /** A gold copy of {@code tex} (made once). */
    public static ResourceLocation of(ResourceLocation tex) {
        if (tex == null) return null;
        tex = FormHair.origin(tex);                       // (a form-hair copy is only in memory, not a resource: gild the sheet it came from)
        ResourceLocation done = DONE.get(tex);
        if (done != null) return done;
        ResourceLocation out = tex;
        var res = Minecraft.getInstance().getResourceManager().getResource(tex);
        if (res.isPresent()) {
            try (var in = res.get().open(); NativeImage src = NativeImage.read(in)) {
                NativeImage im = new NativeImage(src.getWidth(), src.getHeight(), true);
                im.copyFrom(src);
                int cr = (GOLD >> 16) & 255, cg = (GOLD >> 8) & 255, cb = GOLD & 255;
                for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) {
                    int c = im.getPixelRGBA(x, y), a = c >>> 24;
                    if (a == 0) continue;
                    float l = (0.3F * (c & 255) + 0.59F * ((c >> 8) & 255) + 0.11F * ((c >> 16) & 255)) / 255F;
                    float k = 0.55F + 0.6F * l;                                   // (dark feathers a deeper gold, light ones nearly white-gold)
                    int nr = Math.min(255, Math.round(cr * k)), ng = Math.min(255, Math.round(cg * k)), nb = Math.min(255, Math.round(cb * k + 60 * Math.max(0F, l - 0.7F)));
                    im.setPixelRGBA(x, y, (a << 24) | (nb << 16) | (ng << 8) | nr);
                }
                out = XenoWarriors.id("goldtint/" + Integer.toHexString(tex.hashCode()));
                Minecraft.getInstance().getTextureManager().register(out, new DynamicTexture(im));
                made++;
            } catch (Exception e) {
                XenoWarriors.LOGGER.warn("Couldn't make a gold copy of {}", tex, e);
            }
        }
        DONE.put(tex, out);
        return out;
    }

    public static void clear() { DONE.clear(); }
}
