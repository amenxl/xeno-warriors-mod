package com.xenowarriors.client.compat.epicfight;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.client.npc.NpcRenderer;
import com.xenowarriors.client.render.DetailModel;
import com.xenowarriors.npc.DarkPossessedEntity;
import com.xenowarriors.npc.HumanNpcEntity;
import com.xenowarriors.npc.NpcLooks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.HashMap;
import java.util.Map;

/** The townsfolk's 3D hair and outfits (and faces, glowing red eyes for the possessed) on Epic Fight's skinned body. */
@SuppressWarnings({"rawtypes", "unchecked"})
public class NpcDetailPatchedLayer extends PatchedLayer {
    /**
     * The ink outline shell on Epic Fight's body: off. Baked onto Epic Fight's skeleton it came out as black slabs
     * moving beside the arms (the user's videos - a dark "shadow" doing the moves). Cel-shaded textures still apply;
     * the outline is drawn as before whenever our own renderer draws them (out of battle mode).
     */
    public static boolean OUTLINE_ON_EF = false;
    private static final Map<String, SkinnedMesh[]> BAKED = new HashMap<>();
    private static final Map<String, SkinnedMesh> OUT = new HashMap<>();
    /** (tests) faces drawn on Epic Fight's body, by look; looks drawn with no face mesh. */
    public static int DEBUG_FACE = 0;
    /** How far (blocks) the face is brought forward on Epic Fight's mob body. */
    public static final float FACE_OUT = 0.06F;
    public static final Map<String, Integer> FACES = new java.util.concurrent.ConcurrentHashMap<>(), NO_FACE = new java.util.concurrent.ConcurrentHashMap<>();

    private static String look(LivingEntity e) {
        if (e instanceof HumanNpcEntity h) return h.look();
        if (e instanceof DarkPossessedEntity d) return NpcLooks.dark(d.variant());
        if (e instanceof com.xenowarriors.sr.SrMemberEntity s) return s.look();
        if (e instanceof com.xenowarriors.foes.VesselEntity v) return v.look();
        if (e instanceof com.xenowarriors.foes.SwordstressEntity w) return w.look();
        if (e instanceof com.xenowarriors.gov.GovAgentEntity g) return g.look();
        return null;
    }

    @Override
    protected void renderLayer(LivingEntityPatch patch, LivingEntity entity, net.minecraft.client.renderer.entity.layers.RenderLayer layer,
                               PoseStack pose, MultiBufferSource buffers, int light, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partial) {
        if (entity.isInvisible()) return;
        String key = look(entity);
        if (key == null) return;
        SkinnedMesh[] mesh = BAKED.computeIfAbsent(key, k -> {
            DetailModel m = DetailModel.loadWhole("/assets/" + XenoWarriors.MOD_ID + "/models/detail/npc/" + k + ".json");
            return m == null ? new SkinnedMesh[2] : DetailPatchedLayer.bakeModel(m);
        });
        if (mesh == null) return;
        boolean foe = entity instanceof com.xenowarriors.foes.SwordstressEntity || entity instanceof com.xenowarriors.foes.VesselEntity v && v.state() != com.xenowarriors.foes.VesselEntity.FUSED;
        boolean possessed = entity instanceof DarkPossessedEntity || (entity instanceof HumanNpcEntity h && h.possessed());
        boolean darkened = possessed && !key.startsWith("dark_");
        int overlay = OverlayTexture.NO_OVERLAY;
        if (mesh[0] != null) mesh[0].draw(pose, buffers, RenderType.entityCutoutNoCull(NpcRenderer.tex(key + (darkened ? "_dark_details" : "_details"))),
                light, 1F, 1F, 1F, 1F, overlay, patch.getArmature(), poses);
        if (mesh[1] == null) NO_FACE.merge(key, 1, Integer::sum);
        if (mesh[1] != null) {
            ResourceLocation face = NpcRenderer.tex(key + (darkened ? "_face_dark" : "_face"));
            switch (DEBUG_FACE) {                                                             // (tests: finding why faces don't show on Epic Fight's NPCs)
                case 1 -> mesh[1].draw(pose, buffers, RenderType.entitySolid(face), light, 1F, 0.2F, 0.2F, 1F, overlay, patch.getArmature(), poses);
                case 2 -> { pose.pushPose(); pose.translate(0, 0, -0.06); mesh[1].draw(pose, buffers, RenderType.entityCutoutNoCull(face), light, 1F, 1F, 1F, 1F, overlay, patch.getArmature(), poses); pose.popPose(); }
                case 3 -> { pose.pushPose(); pose.translate(0, 0, 0.06); mesh[1].draw(pose, buffers, RenderType.entityCutoutNoCull(face), light, 1F, 1F, 1F, 1F, overlay, patch.getArmature(), poses); pose.popPose(); }
                case 4 -> mesh[0].draw(pose, buffers, RenderType.entitySolid(face), light, 1F, 1F, 1F, 1F, overlay, patch.getArmature(), poses);
                default -> {
                    // Epic Fight's mob head sits a touch further out than the player's: the face (a flat sheet just in
                    // front of a player's head) ended up inside it, hidden. Brought forward a little, it shows.
                    pose.pushPose();
                    pose.translate(0, 0, -FACE_OUT);
                    mesh[1].draw(pose, buffers, RenderType.entityCutoutNoCull(face), light, 1F, 1F, 1F, 1F, overlay, patch.getArmature(), poses);
                    if (possessed || foe) mesh[1].draw(pose, buffers, RenderType.eyes(face), light, 1F, 1F, 1F, 1F, overlay, patch.getArmature(), poses);   // (glowing eyes)
                    pose.popPose();
                }
            }
            FACES.merge(key, 1, Integer::sum);
        }
        if (com.xenowarriors.client.cel.Cel.outline() && OUTLINE_ON_EF) {                              // cel-shading: the ink outline, as without Epic Fight
            float ink = com.xenowarriors.client.cel.CelOutline.INK;
            var rt = com.xenowarriors.client.cel.CelRenderTypes.OUTLINE;
            SkinnedMesh body = DetailPatchedLayer.bodyOutline(DetailPatchedLayer.slim(entity));
            if (body != null) body.draw(pose, buffers, rt, light, ink, ink, ink, 1F, overlay, patch.getArmature(), poses);
            if (!OUT.containsKey(key)) OUT.put(key, ((java.util.function.Function<String, SkinnedMesh>) k -> {
                DetailModel m = DetailModel.loadWhole("/assets/" + XenoWarriors.MOD_ID + "/models/detail/npc/" + k + ".json");
                DetailModel o = m == null ? null : m.outlineCopy();
                SkinnedMesh[] b = o == null ? null : DetailPatchedLayer.bakeModel(o);
                return b == null ? null : b[0];
            }).apply(key));
            SkinnedMesh det = OUT.get(key);
            if (det != null) det.draw(pose, buffers, rt, light, ink, ink, ink, 1F, overlay, patch.getArmature(), poses);
        }
        // SR members' wings (only while they've summoned them to fly)
        if (entity instanceof com.xenowarriors.sr.SrMemberEntity sr && sr.wings()) {
            String k = sr.key();
            if (k.equals("persephone") || k.equals("ava") || k.equals("kill")) return;   // (Kill keeps his wings hidden)
            String style = switch (k) { case "senju" -> "falcon"; case "logan" -> "hawk"; case "keita" -> "bat"; case "maddie" -> "angel_maddie"; default -> "tattered"; };
            float[] c = switch (k) { case "senju" -> new float[]{0.16F, 0.13F, 0.15F}; case "logan" -> new float[]{1F, 0.86F, 0.3F};
                case "keita" -> new float[]{0.18F, 0.2F, 0.42F}; case "maddie" -> new float[]{1F, 1F, 1F};
                default -> sr.demon() ? new float[]{0.55F, 0.26F, 0.3F} : new float[]{0.3F, 0.26F, 0.34F}; };
            SkinnedMesh[] w = BAKED.computeIfAbsent("wing_" + style, kk -> {
                DetailModel m = DetailModel.loadWhole("/assets/" + XenoWarriors.MOD_ID + "/models/detail/npc/" + kk + ".json");
                return m == null ? new SkinnedMesh[2] : DetailPatchedLayer.bakeModel(m);
            });
            if (w != null && w[0] != null) w[0].draw(pose, buffers, RenderType.entityCutoutNoCull(NpcRenderer.tex("wing_" + style + "_details")),
                    light, c[0], c[1], c[2], 1F, overlay, patch.getArmature(), poses);
        }
    }
}
