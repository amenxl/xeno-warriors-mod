package com.xenowarriors.client.bot;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xenowarriors.bot.PartyBotEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;

/** A bot flying on its Flying Nimbus: DragonMineZ's own nimbus drawn under its feet, the bot standing on it (a stand-in cloud, never in the world). */
public final class NimbusUnder {
    private NimbusUnder() {}

    private static Entity cloud;
    private static boolean broken;
    /** (Tests) drawing it failed once (and stopped). */
    public static boolean broken() { return broken; }

    /**
     * How far under its feet the cloud is drawn: DragonMineZ's cloud is about 1.1-1.25 blocks tall (its fluffy top), so
     * at 1.0 the bot stands on top of it, feet just in the fluff (it was 0.35: the cloud came up to its knees).
     */
    public static final double DROP = 1.0;

    /** Riding the cloud right now (flying on its nimbus - not when it's back on the ground). */
    public static boolean riding(PartyBotEntity b) { return b.nimbus() && !b.isPassenger() && (b.isNoGravity() || !b.onGround()); }
    // (no gravity: while it flies; or off the ground - the server can switch gravity back on for a tick between hops of a
    //  flight, and the client then got "false" and dropped the cloud from under its feet mid-air)

    public static void render(PartyBotEntity b, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        if (broken || !riding(b)) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            if (cloud == null || cloud.level() != mc.level) {
                EntityType<?> t = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("dragonminez", "flying_nimbus"));
                cloud = t == null ? null : t.create(mc.level);
                if (cloud == null) { broken = true; return; }
            }
            cloud.setPos(b.getX(), b.getY() - DROP, b.getZ());
            cloud.xo = b.xo; cloud.yo = b.yo - DROP; cloud.zo = b.zo;
            cloud.setYRot(b.yBodyRot); cloud.yRotO = b.yBodyRotO;
            if (cloud instanceof net.minecraft.world.entity.LivingEntity l) { l.yBodyRot = b.yBodyRot; l.yBodyRotO = b.yBodyRotO; l.tickCount = b.tickCount; }
            var base = com.xenowarriors.client.PoseGuard.mark(pose);
            pose.pushPose();
            pose.translate(0, -DROP, 0);
            try { mc.getEntityRenderDispatcher().getRenderer(cloud).render(cloud, b.yBodyRot, pt, pose, buffers, light); }
            finally { com.xenowarriors.client.PoseGuard.restore(pose, base); }
        } catch (Throwable t) {
            broken = true;
            com.xenowarriors.XenoWarriors.LOGGER.warn("XW: couldn't draw a bot's Flying Nimbus", t);
        }
    }
}
