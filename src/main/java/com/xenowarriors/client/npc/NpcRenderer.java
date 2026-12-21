package com.xenowarriors.client.npc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.client.render.DetailModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Townsfolk and the possessed: the player-shaped body in their skin, their 3D hair and outfit on top, and their face.
 * The possessed version is drained dark with red eyes that glow.
 */
public class NpcRenderer<T extends Mob> extends HumanoidMobRenderer<T, PlayerModel<T>> {
    private static final Map<String, DetailModel> MODELS = new HashMap<>();
    private final Function<T, String> look;
    private final Predicate<T> dark;

    /** The wide body, and the slim girls' body (see FemaleBody) for girl NPCs. */
    private final PlayerModel<T> wide, girl;

    public NpcRenderer(EntityRendererProvider.Context ctx, PlayerModel<T> model, Function<T, String> look, Predicate<T> dark) {
        this(ctx, model, null, look, dark);
    }

    public NpcRenderer(EntityRendererProvider.Context ctx, PlayerModel<T> model, PlayerModel<T> girl, Function<T, String> look, Predicate<T> dark) {
        super(ctx, model, 0.5F);
        this.wide = model;
        this.girl = girl;
        this.look = look;
        this.dark = dark;
        addLayer(new Details(this));
        // whatever armor they've made themselves (townsfolk iron, Skylander sky crystal)
        addLayer(new net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<>(this,
                new net.minecraft.client.model.HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new net.minecraft.client.model.HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), ctx.getModelManager()));
    }

    public static <T extends Mob> NpcRenderer<T> plain(EntityRendererProvider.Context ctx, Function<T, String> look, Predicate<T> dark) {
        return new NpcRenderer<>(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false),
                new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true), look, dark);
    }

    /** Like plain, with glowing eyes. */
    public static <T extends Mob> NpcRenderer<T> glowing(EntityRendererProvider.Context ctx, Function<T, String> look) {
        return new NpcRenderer<>(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false),
                new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true), look, e -> false) {
            @Override protected boolean glow(T e) { return true; }
        };
    }

    private static final ResourceLocation ARMBAND_TEX = XenoWarriors.id("textures/entity/npc/armband.png");
    private static final ResourceLocation PATCH_TEX = XenoWarriors.id("textures/entity/npc/sky_haters_patch.png");
    /** Which Sky Haters wear the logo on their back: about half, and everyone in armor (the raid captains). */
    public static boolean backPatch(com.xenowarriors.npc.HumanNpcEntity h) {
        return !h.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty() || (h.getUUID().getLeastSignificantBits() & 1L) == 0L;
    }
    private static net.minecraft.client.model.geom.ModelPart armband;

    private static net.minecraft.client.model.geom.ModelPart armband() {
        if (armband == null) {
            var mesh = new net.minecraft.client.model.geom.builders.MeshDefinition();
            mesh.getRoot().addOrReplaceChild("band", net.minecraft.client.model.geom.builders.CubeListBuilder.create().texOffs(0, 0)
                    .addBox(-1.35F, 2.6F, -2.35F, 4.7F, 1.8F, 4.7F), net.minecraft.client.model.geom.PartPose.ZERO);
            armband = net.minecraft.client.model.geom.builders.LayerDefinition.create(mesh, 32, 16).bakeRoot();
        }
        return armband;
    }

    /** Wing style models (models/detail/npc/wing_<style>.json), see tools/xw/wings/wing_styles.py. */
    public static final String[] WING_STYLES = {"angel", "hawk", "falcon", "bat", "butterfly", "crystal", "seraph", "tattered"};

    /** This one's wings: {scale, r, g, b, extra spread, extra sweep[, style index or -1 for its own]}, or null to draw them as modelled. */
    protected float[] wingLook(T e) { return null; }

    /** Per-entity tweaks before the details are drawn (wings etc.). */
    protected void prepare(T e, DetailModel m, float age) {}

    /** Glowing eyes (the possessed; the Season 3 enemies). */
    protected boolean glow(T e) { return false; }

    /** "_face", or another expression. */
    protected String faceSuffix(T e) { return "_face"; }

    public static ResourceLocation tex(String name) {
        return XenoWarriors.id("textures/entity/npc/" + name + ".png");
    }

    private boolean darkened(T e) {
        return dark.test(e) && !look.apply(e).startsWith("dark_");      // (the permanently possessed are dark already)
    }

    @Override
    public void render(T e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean g = girl != null && com.xenowarriors.client.FemaleBody.npc(look.apply(e));
        this.model = g ? girl : wide;
        com.xenowarriors.client.FemaleBody.npcGirl = g;
        try { super.render(e, yaw, pt, pose, buffers, light); }
        finally { com.xenowarriors.client.FemaleBody.npcGirl = false; this.model = wide; }
    }

    /** A parkour move (NpcParkour): the body leans, tips or tumbles with it. */
    @Override
    protected void setupRotations(T e, PoseStack pose, float bob, float yaw, float pt) {
        super.setupRotations(e, pose, bob, yaw, pt);
        NpcParkourClient.rotate(e, pose, pt);
    }

    @Override
    public ResourceLocation getTextureLocation(T e) {
        return com.xenowarriors.client.cel.Cel.tex(tex(look.apply(e) + (darkened(e) ? "_dark" : "")));
    }

    public static DetailModel model(String key) {
        DetailModel m = MODELS.get(key);
        if (m == null && !MODELS.containsKey(key)) {    // (a missing model is remembered too - not looked up again every frame)
            m = DetailModel.loadPath("/assets/" + XenoWarriors.MOD_ID + "/models/detail/npc/" + key + ".json");
            MODELS.put(key, m);
        }
        return m;
    }

    private class Details extends RenderLayer<T, PlayerModel<T>> {
        Details(RenderLayerParent<T, PlayerModel<T>> parent) { super(parent); }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T e, float limbSwing, float limbSwingAmount,
                           float partialTick, float age, float yaw, float pitch) {
            if (e.isInvisible()) return;
            String key = look.apply(e);
            DetailModel m = model(key);
            if (m == null) return;
            prepare(e, m, age);
            PlayerModel<T> p = getParentModel();
            m.head.copyFrom(p.head); m.body.copyFrom(p.body);
            m.rightArm.copyFrom(p.rightArm); m.leftArm.copyFrom(p.leftArm);
            m.rightLeg.copyFrom(p.rightLeg); m.leftLeg.copyFrom(p.leftLeg);
            com.xenowarriors.client.LimbBend.copy(p.rightArm, m.rightArm);
            com.xenowarriors.client.LimbBend.copy(p.leftArm, m.leftArm);
            com.xenowarriors.client.LimbBend.copy(p.rightLeg, m.rightLeg);
            com.xenowarriors.client.LimbBend.copy(p.leftLeg, m.leftLeg);
            boolean d = darkened(e), possessedLook = dark.test(e) || key.startsWith("dark_");
            int overlay = LivingEntityRenderer.getOverlayCoords(e, 0F);
            var detailVc = buffers.getBuffer(RenderType.entityCutoutNoCull(com.xenowarriors.client.cel.Cel.tex(tex(key + (d ? "_dark_details" : "_details")))));
            if (com.xenowarriors.client.cel.Cel.outline()) {                     // cel-shading: ink outline (body + details)
                com.xenowarriors.client.cel.CelOutline.body(p, pose, buffers, light, overlay);
                com.xenowarriors.client.cel.CelOutline.details(m, pose, buffers, light, overlay);
            }
            float[] wing = wingLook(e);
            if (wing != null && m.rightWing != null && m.leftWing != null && m.rightWing.visible) {
                // this one's own wings: drawn on their own, sized and tinted
                m.rightWing.visible = false;
                m.leftWing.visible = false;
                m.root.render(pose, detailVc, light, overlay);
                m.rightWing.visible = true;
                m.leftWing.visible = true;
                pose.pushPose();
                m.body.translateAndRotate(pose);
                // a wing style of its own: that model's wings, posed like these
                DetailModel styled = wing.length > 6 && wing[6] >= 0 ? model("wing_" + WING_STYLES[(int) wing[6] % WING_STYLES.length]) : null;
                var wingVc = detailVc;
                var parts = new net.minecraft.client.model.geom.ModelPart[]{m.rightWing, m.leftWing};
                if (styled != null && styled.rightWing != null && styled.leftWing != null) {
                    styled.rightWing.copyFrom(m.rightWing);
                    styled.leftWing.copyFrom(m.leftWing);
                    parts = new net.minecraft.client.model.geom.ModelPart[]{styled.rightWing, styled.leftWing};
                    wingVc = buffers.getBuffer(RenderType.entityCutoutNoCull(tex("wing_" + WING_STYLES[(int) wing[6] % WING_STYLES.length] + "_details")));
                }
                for (var w : parts) {
                    float zr = w.zRot, xr = w.xRot;
                    w.xScale = w.yScale = w.zScale = wing[0];
                    w.zRot += (w == parts[0] ? 1 : -1) * wing[4];         // spread
                    w.xRot += wing[5];                                     // swept back
                    w.render(pose, wingVc, light, overlay, wing[1], wing[2], wing[3], 1F);
                    w.xScale = w.yScale = w.zScale = 1F;
                    w.zRot = zr;
                    w.xRot = xr;
                }
                pose.popPose();
            } else {
                m.root.render(pose, detailVc, light, overlay);
            }
            if (m.faceRoot != null) {
                m.faceHead.copyFrom(p.head);
                ResourceLocation face = tex(key + (d ? "_face_dark" : faceSuffix(e)));
                m.faceRoot.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(face)), light, overlay);
                if (possessedLook || glow(e)) m.faceRoot.render(pose, buffers.getBuffer(RenderType.eyes(face)), light, overlay);    // glowing red eyes
            }
            // gang members: a bandana and the gang's jacket (with its sleeves) - easy to tell from Sky Haters
            if (e instanceof com.xenowarriors.npc.HumanNpcEntity h && h.gang()) {
                GangOutfit.render(p, pose, buffers, light, overlay, !h.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty(), h.getCustomName() != null && h.getCustomName().getString().contains("Boss"));
                return;
            }
            // Sky Haters wear a red armband
            if (e instanceof com.xenowarriors.npc.HumanNpcEntity h && h.skyHater()) {
                pose.pushPose();
                p.leftArm.translateAndRotate(pose);
                armband().render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(ARMBAND_TEX)), light, overlay);
                pose.popPose();
                if (backPatch(h)) {                                                    // and some the Sky Haters' logo on their back
                    pose.pushPose();
                    p.body.translateAndRotate(pose);
                    float z = (h.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty() ? 2.05F : 3.1F) / 16F,
                            hw = 3.7F / 16F, y0 = 1.4F / 16F, y1 = y0 + hw;              // (logo 2:1, across the shoulders)
                    var vc = buffers.getBuffer(RenderType.entityCutoutNoCull(PATCH_TEX));
                    var last = pose.last();
                    var m4 = last.pose(); var n3 = last.normal();
                    vc.vertex(m4, hw, y0, z).color(255, 255, 255, 255).uv(0F, 0F).overlayCoords(overlay).uv2(light).normal(n3, 0, 0, 1).endVertex();
                    vc.vertex(m4, hw, y1, z).color(255, 255, 255, 255).uv(0F, 1F).overlayCoords(overlay).uv2(light).normal(n3, 0, 0, 1).endVertex();
                    vc.vertex(m4, -hw, y1, z).color(255, 255, 255, 255).uv(1F, 1F).overlayCoords(overlay).uv2(light).normal(n3, 0, 0, 1).endVertex();
                    vc.vertex(m4, -hw, y0, z).color(255, 255, 255, 255).uv(1F, 0F).overlayCoords(overlay).uv2(light).normal(n3, 0, 0, 1).endVertex();
                    pose.popPose();
                }
            }
        }
    }
}
