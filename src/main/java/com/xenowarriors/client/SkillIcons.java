package com.xenowarriors.client;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Skill pictures (textures/gui/skill/&lt;skill id&gt;.png, made by tools/xw/skillicons): a little blocky character doing
 * the move. Shown instead of the old 2-letter short names on the skill bar, the loadout and the skill lists.
 */
public final class SkillIcons {
    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();

    private SkillIcons() {}

    /** The picture for this skill id, or null if it has none. */
    public static ResourceLocation get(String id) {
        ResourceLocation r = CACHE.get(id);
        if (r == null && !CACHE.containsKey(id)) {       // (skills without a picture are remembered too, not looked up every frame)
            // (only ids that can be a file name: a Kingdom Keys Drive Form row is "kd:kingdomkeys:form_valor", and
            // looking that up crashed the game on Windows - "Illegal char <:>" - when the Passives tab drew it)
            String path = "textures/gui/skill/" + id + ".png";
            try {
                ResourceLocation rl = id == null || id.isEmpty() || !ResourceLocation.isValidPath(path) ? null : XenoWarriors.id(path);
                r = rl != null && Minecraft.getInstance().getResourceManager().getResource(rl).isPresent() ? rl : null;
            } catch (Throwable t) { r = null; }
            CACHE.put(id, r);
        }
        return r;
    }

    /** The picture id for this skill at the tier you have it (Karma Blast Barrage has its own), falling back to its own. */
    public static String idFor(com.xenowarriors.skill.Skill sk) {
        if (sk == null) return "";
        String t = sk.iconId(ClientSkillLevels.tier(sk.getId()));
        return get(t) != null ? t : sk.getId();
    }

    /** The Xeno Blast picture for this character (Mikiko's is orange, Rhalix's purple). */
    public static ResourceLocation xenoBlast(CharacterType t) {
        return get(t == CharacterType.MIKIKO ? "xeno_blast_mikiko" : "xeno_blast");
    }

    /** Draws the skill's picture in a box; false if it has none (draw the old text then). */
    public static boolean draw(GuiGraphics g, String id, int x, int y, int size) {
        ResourceLocation rl = get(id);
        if (rl == null) return false;
        draw(g, rl, x, y, size);
        return true;
    }

    public static void draw(GuiGraphics g, ResourceLocation rl, int x, int y, int size) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(rl, x, y, size, size, 0, 0, 32, 32, 32, 32);
    }

    public static void clear() { CACHE.clear(); }
}
