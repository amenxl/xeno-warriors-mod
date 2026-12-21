package com.xenowarriors.client.defense;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xenowarriors.defense.DefenseCrystalEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The Defense crystal, drawn as its look: a huge turning Karma Crystal, a Heart (Kingdom Keys), Shenron or a Dragon Ball
 * (DragonMineZ) - bobbing over its spot, glowing.
 */
public class DefenseCrystalRenderer extends EntityRenderer<DefenseCrystalEntity> {
    private Entity shenron;

    public DefenseCrystalRenderer(EntityRendererProvider.Context ctx) { super(ctx); shadowRadius = 1.4F; }

    @Override
    public void render(DefenseCrystalEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.tickCount + pt;
        String look = e.look();
        pose.pushPose();
        pose.translate(0, 2.2 + Math.sin(t / 20.0) * 0.15, 0);
        if (look.equals("shenron") && drawShenron(e, pt, pose, buffers)) { pose.popPose(); super.render(e, yaw, pt, pose, buffers, light); return; }
        if (look.startsWith("dball") && look.length() == 6 && Character.isDigit(look.charAt(5))) {
            // a Dragon Ball: a glossy orange sphere, its stars turned to whoever's looking
            pose.mulPose(Axis.YP.rotation(faceCamera(e, pt)));
            pose.mulPose(Axis.XP.rotationDegrees((float) Math.sin(t / 30.0) * 8F));
            sphere(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(DBALL[look.charAt(5) - '1'])), 1.35F);
        } else if (look.equals("heart")) {
            // a Heart (Kingdom Keys): the Proof of the Heart, huge, always facing you
            pose.mulPose(Axis.YP.rotation(faceCamera(e, pt) + (float) Math.PI));
            pose.scale(4.5F, 4.5F, 4.5F);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack(look), ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
        } else {
            // the Crystal: a tall six-sided crystal of light, turning
            pose.mulPose(Axis.YP.rotationDegrees(t * 1.2F));
            crystal(pose, buffers.getBuffer(RenderType.entityTranslucent(CRYSTAL)));
        }
        pose.popPose();
        super.render(e, yaw, pt, pose, buffers, light);
    }

    private boolean drawShenron(DefenseCrystalEntity e, float pt, PoseStack pose, MultiBufferSource buffers) {
        var type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("dragonminez", "shenron"));
        if (type == null) return false;
        try {
            if (shenron == null || shenron.level() != e.level()) shenron = type.create(e.level());
            if (shenron == null) return false;
            shenron.setPos(e.getX(), e.getY(), e.getZ());
            pose.translate(0, -2.2, 0);
            pose.scale(0.45F, 0.45F, 0.45F);
            Minecraft.getInstance().getEntityRenderDispatcher().render(shenron, 0, 0, 0, 0F, pt, pose, buffers, 0xF000F0);
            return true;
        } catch (Throwable t) { shenron = null; return false; }
    }

    private static final ResourceLocation CRYSTAL = com.xenowarriors.XenoWarriors.id("textures/entity/defense/crystal.png");
    private static final ResourceLocation[] DBALL = new ResourceLocation[7];
    static { for (int i = 0; i < 7; i++) DBALL[i] = com.xenowarriors.XenoWarriors.id("textures/entity/defense/dball" + (i + 1) + ".png"); }

    /** The turn (radians, about Y) that points local +Z at the camera. */
    private float faceCamera(DefenseCrystalEntity e, float pt) {
        var cam = entityRenderDispatcher.camera.getPosition();
        double dx = cam.x - net.minecraft.util.Mth.lerp(pt, e.xo, e.getX()), dz = cam.z - net.minecraft.util.Mth.lerp(pt, e.zo, e.getZ());
        return (float) Math.atan2(dx, dz);
    }

    private static void v(com.mojang.blaze3d.vertex.VertexConsumer c, org.joml.Matrix4f m, org.joml.Matrix3f n, float x, float y, float z, float u, float w, float nx, float ny, float nz) {
        c.vertex(m, x, y, z).color(255, 255, 255, 255).uv(u, w).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, nx, ny, nz).endVertex();
    }

    /** A sphere of this radius (texture wrapped round it: u the way round, v top to bottom; u = 0.5 faces +Z). */
    private static void sphere(PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer c, float r) {
        org.joml.Matrix4f m = pose.last().pose();
        org.joml.Matrix3f n = pose.last().normal();
        int stacks = 14, slices = 24;
        for (int i = 0; i < stacks; i++) for (int j = 0; j < slices; j++) {
            float v0 = i / (float) stacks, v1 = (i + 1) / (float) stacks, u0 = j / (float) slices, u1 = (j + 1) / (float) slices;
            float[][] q = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
            for (float[] k : q) {
                double th = k[0] * Math.PI * 2, ph = k[1] * Math.PI;
                float nx = (float) (Math.sin(ph) * Math.sin(th)), ny = (float) Math.cos(ph), nz = (float) (-Math.sin(ph) * Math.cos(th));
                v(c, m, n, nx * r, ny * r, nz * r, k[0], k[1], nx, ny, nz);
            }
        }
    }

    /** A tall six-sided crystal: a point on top, a shorter one below. */
    private static void crystal(PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer c) {
        org.joml.Matrix4f m = pose.last().pose();
        org.joml.Matrix3f n = pose.last().normal();
        float top = 2.4F, bottom = -1.5F, r = 1.1F;
        for (int i = 0; i < 6; i++) {
            double a0 = i / 6.0 * Math.PI * 2, a1 = (i + 1) / 6.0 * Math.PI * 2, am = (a0 + a1) / 2;
            float x0 = (float) Math.cos(a0) * r, z0 = (float) Math.sin(a0) * r, x1 = (float) Math.cos(a1) * r, z1 = (float) Math.sin(a1) * r;
            float nx = (float) Math.cos(am), nz = (float) Math.sin(am);
            // upper face (the last corner twice: a quad that's a triangle)
            v(c, m, n, 0, top, 0, 0.5F, 0F, nx * 0.6F, 0.8F, nz * 0.6F);
            v(c, m, n, x0, 0, z0, 0F, 1F, nx * 0.6F, 0.8F, nz * 0.6F);
            v(c, m, n, x1, 0, z1, 1F, 1F, nx * 0.6F, 0.8F, nz * 0.6F);
            v(c, m, n, x1, 0, z1, 1F, 1F, nx * 0.6F, 0.8F, nz * 0.6F);
            // lower face
            v(c, m, n, x0, 0, z0, 0F, 0F, nx * 0.6F, -0.8F, nz * 0.6F);
            v(c, m, n, 0, bottom, 0, 0.5F, 1F, nx * 0.6F, -0.8F, nz * 0.6F);
            v(c, m, n, x1, 0, z1, 1F, 0F, nx * 0.6F, -0.8F, nz * 0.6F);
            v(c, m, n, x1, 0, z1, 1F, 0F, nx * 0.6F, -0.8F, nz * 0.6F);
        }
    }

    static ItemStack stack(String look) {
        ResourceLocation id = look.equals("heart") ? new ResourceLocation("kingdomkeys", "proof_of_heart")
                : look.startsWith("dball") ? new ResourceLocation("dragonminez", look) : null;
        if (id != null) {
            var it = ForgeRegistries.ITEMS.getValue(id);
            if (it != null && it != Items.AIR) return new ItemStack(it);
        }
        return new ItemStack(com.xenowarriors.item.ModItems.KARMA_CRYSTAL.get());
    }

    @Override public ResourceLocation getTextureLocation(DefenseCrystalEntity e) { return new ResourceLocation("minecraft", "textures/misc/white.png"); }
    @Override public boolean shouldRender(DefenseCrystalEntity e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) { return true; }
}
