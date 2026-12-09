package com.xenowarriors.client.you;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xenowarriors.character.Race;
import com.xenowarriors.client.ClientCharacterData;
import com.xenowarriors.client.FlightTracker;
import com.xenowarriors.client.RhalixWingsClient;
import com.xenowarriors.client.npc.NpcRenderer;
import com.xenowarriors.client.render.DetailModel;
import com.xenowarriors.you.YouSlot;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/**
 * Wings for You characters of a winged race: angel wings for Skylanders, seraph wings for Angels, demon wings for
 * Demons (none in human form). Drawn from the NPC wing models, posed like the show Skylanders' wings, tinted
 * towards the character's element.
 */
public class YouWingsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** (Tests) wings drawn. */
    public static int wingsDrawn;

    public YouWingsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, float limb, float limbAmt, float pt, float age, float yaw, float pitch) {
        if (p.isInvisible()) return;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        draw(pose, buffers, light, p, age, 1F);
        pose.popPose();
    }

    /** (Tests) wings drawn on Epic Fight's skeleton (battle mode). */
    public static int efDrawn;

    /**
     * The wings, with the pose stack already on the body (vanilla body space - out of battle mode the model's body
     * part, in Epic Fight's battle mode its chest bone). {@code fold} &lt; 1 folds them further back (battle mode's
     * stances turn the chest; see DetailPatchedLayer). True if drawn.
     */
    public static boolean draw(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, float age, float fold) {
        if (p.isInvisible()) return false;
        boolean pv = com.xenowarriors.client.you.YouFeatures.previewing(p);
        if (!pv && !ClientCharacterData.winged(p)) return false;
        YouSlot s = com.xenowarriors.client.you.YouFeatures.of(p);
        if (s == null || pv && !s.wingsNow()) return false;
        String style = s.skyWings() && s.wings >= 0 ? YouSlot.WINGS[s.wings] : s.angel() ? "seraph" : s.demon() ? "demon" : s.path == YouSlot.PATH_SKYLANDER ? "tech"      // (made Skylanders: Technica's kind of wings)
                : s.element == com.xenowarriors.ka.Element.CRYSTAL ? "crystal" : "angel";
        DetailModel m = NpcRenderer.model("wing_" + style);
        if (m == null || m.rightWing == null || m.leftWing == null) return false;
        boolean preview = ClientCharacterData.isPreviewing();
        boolean flying = FlightTracker.isFlying(p);
        boolean falling = !p.onGround() && !p.isInWater() && p.fallDistance > 1.5F;
        boolean ef = fold < 1F;
        RhalixWingsClient.onEfSkeleton = ef;
        try { RhalixWingsClient.pose(m, p, preview, flying, falling, false, 0F, age); }
        finally { RhalixWingsClient.onEfSkeleton = false; }
        if (!m.rightWing.visible && !m.leftWing.visible) return false;
        float ry = m.rightWing.yRot, ly = m.leftWing.yRot;
        if (ef && !flying) { m.rightWing.yRot = ry * fold; m.leftWing.yRot = ly * fold; }
        var vc = buffers.getBuffer(RenderType.entityCutoutNoCull(NpcRenderer.tex("wing_" + style + "_details")));
        int overlay = LivingEntityRenderer.getOverlayCoords(p, 0F);
        float r, g, b;
        if (s.angel()) { r = 1F; g = 0.97F; b = 0.85F; }
        else if (s.devil) { r = 0.3F; g = 0.05F; b = 0.08F; }
        else if (s.demon()) { r = 0.45F; g = 0.12F; b = 0.14F; }
        else if (s.path == YouSlot.PATH_SKYLANDER) { r = 0.92F; g = 0.92F; b = 0.96F; }
        else {                                                             // Skylander: white, warmed towards the element
            int c = s.element.color;
            r = 0.7F + 0.3F * ((c >> 16 & 255) / 255F); g = 0.7F + 0.3F * ((c >> 8 & 255) / 255F); b = 0.7F + 0.3F * ((c & 255) / 255F);
        }
        String form = YouClient.form;
        if (p == net.minecraft.client.Minecraft.getInstance().player && !form.isEmpty()) {     // Lunar: silver-blue, Solar: gold
            if (form.equals("lunar")) { r = 0.75F; g = 0.85F; b = 1F; } else { r = 1F; g = 0.85F; b = 0.45F; }
        }
        boolean gold = com.xenowarriors.client.race.GoldTint.on(p);               // Super Saiyan: gold wings
        if (gold) { r = 1F; g = 0.85F; b = 0.3F; }
        float sc = s.devil ? 1.3F : 1F;                                    // (a Devil's are bigger)
        m.rightWing.xScale = m.rightWing.yScale = m.rightWing.zScale = sc;
        m.leftWing.xScale = m.leftWing.yScale = m.leftWing.zScale = sc;
        boolean own = s.skyWings();                                       // (a Skylander's own colour for each wing)
        int cr = own && !gold ? s.wingR : -1, cl = own && !gold ? s.wingL : -1;
        if (cr >= 0) m.rightWing.render(pose, vc, light, overlay, (cr >> 16 & 255) / 255F, (cr >> 8 & 255) / 255F, (cr & 255) / 255F, 1F);
        else m.rightWing.render(pose, vc, light, overlay, r, g, b, 1F);
        if (cl >= 0) m.leftWing.render(pose, vc, light, overlay, (cl >> 16 & 255) / 255F, (cl >> 8 & 255) / 255F, (cl & 255) / 255F, 1F);
        else m.leftWing.render(pose, vc, light, overlay, r, g, b, 1F);
        wingsDrawn++;
        if (ef) efDrawn++;
        m.rightWing.xScale = m.rightWing.yScale = m.rightWing.zScale = 1F;
        m.leftWing.xScale = m.leftWing.yScale = m.leftWing.zScale = 1F;
        m.rightWing.yRot = ry; m.leftWing.yRot = ly;
        return true;
    }
}
