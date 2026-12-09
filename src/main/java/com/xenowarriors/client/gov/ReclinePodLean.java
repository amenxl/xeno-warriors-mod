package com.xenowarriors.client.gov;

import com.mojang.math.Axis;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.gov.HealingPodBlock;
import com.xenowarriors.gov.ReclinePodBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/** Whoever's in a reclining healing pod lies back in it, at the capsule's angle. */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ReclinePodLean {
    private ReclinePodLean() {}

    /** (Tests) entities drawn lying back. */
    public static int leaned;

    /** The pod's facing if this entity is lying in an occupied reclining pod, else null. */
    public static Direction podFacing(LivingEntity e) {
        if (e.level() == null) return null;
        BlockState s = e.level().getBlockState(e.blockPosition());
        if (!(s.getBlock() instanceof ReclinePodBlock) || s.getValue(HealingPodBlock.HALF) != DoubleBlockHalf.LOWER || !s.getValue(HealingPodBlock.OCCUPIED)) return null;
        double dx = e.getX() - (e.blockPosition().getX() + 0.5), dz = e.getZ() - (e.blockPosition().getZ() + 0.5);
        return dx * dx + dz * dz < 0.35 * 0.35 ? s.getValue(HealingPodBlock.FACING) : null;
    }

    /** High priority: before Epic Fight, which draws its mobs (and players) itself inside this event at normal priority. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGH)
    public static void onRender(RenderLivingEvent.Pre<?, ?> ev) {
        Direction f = podFacing(ev.getEntity());
        if (f == null) return;
        // lean back, away from the glass (the pod faces out of it): about the axis across the pod
        ev.getPoseStack().translate(0, 0.08, 0);
        ev.getPoseStack().mulPose(Axis.of(new Vector3f(-f.getStepZ(), 0, f.getStepX())).rotationDegrees(ReclinePodBlock.LEAN));
        leaned++;
    }
}
