package com.xenowarriors.client.defense;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xenowarriors.defense.DefenseCrystalEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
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
        pose.mulPose(Axis.YP.rotationDegrees(t * 1.5F));
        float s = look.startsWith("dball") ? 3.2F : look.equals("heart") ? 4.5F : 5F;
        pose.scale(s, s, s);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack(look), ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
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
