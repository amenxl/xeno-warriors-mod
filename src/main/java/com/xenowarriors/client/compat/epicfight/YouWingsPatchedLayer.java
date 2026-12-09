package com.xenowarriors.client.compat.epicfight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xenowarriors.client.you.YouWingsLayer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.client.world.capabilites.entitypatch.player.AbstractClientPlayerPatch;

/**
 * Your own character's wings in Epic Fight's battle mode: the same wings as out of it (YouWingsLayer), fixed to Epic
 * Fight's animated chest bone so they stay on your back through every attack, roll and step - folded back a little,
 * as the show characters' are (Epic Fight's stances turn the chest).
 */
public class YouWingsPatchedLayer extends PatchedLayer<AbstractClientPlayer, AbstractClientPlayerPatch<AbstractClientPlayer>,
        PlayerModel<AbstractClientPlayer>, RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>> {

    @Override
    protected void renderLayer(AbstractClientPlayerPatch<AbstractClientPlayer> patch, AbstractClientPlayer player,
                               RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> layer, PoseStack pose,
                               MultiBufferSource buffers, int light, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partial) {
        if (player.isInvisible()) return;
        OpenMatrix4f m = DetailPatchedLayer.chestOnVanilla(patch, poses);
        if (m == null) return;
        pose.pushPose();
        yesman.epicfight.api.utils.math.MathUtils.mulStack(pose, m);
        YouWingsLayer.draw(pose, buffers, light, player, player.tickCount + partial, DetailPatchedLayer.EF_WING_FOLD);
        pose.popPose();
    }
}
