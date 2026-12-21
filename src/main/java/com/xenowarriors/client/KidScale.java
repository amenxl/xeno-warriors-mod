package com.xenowarriors.client;

import com.xenowarriors.XenoWarriors;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;

/**
 * Kid Goku and Kid Krillin are drawn kid-sized (players and bots): the whole body scaled down from the feet before
 * anyone draws it - Epic Fight included (it draws from inside the same event, at normal priority) - and put back after
 * (or when the drawing was cancelled, since no Post comes then; see PoseGuard).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class KidScale {
    private KidScale() {}

    public static final float SCALE = 0.78F;
    private static final Set<Integer> PUSHED = new HashSet<>();

    public static boolean kid(net.minecraft.world.entity.LivingEntity e) {
        return e instanceof AbstractClientPlayer p && ClientCharacterData.get(p).kid();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPre(RenderLivingEvent.Pre<?, ?> e) {
        if (!kid(e.getEntity()) || PUSHED.contains(e.getEntity().getId())) return;
        PoseGuard.push(e.getPoseStack());
        e.getPoseStack().scale(SCALE, SCALE, SCALE);
        PUSHED.add(e.getEntity().getId());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onPreDone(RenderLivingEvent.Pre<?, ?> e) {
        if (e.isCanceled() && PUSHED.remove(e.getEntity().getId())) PoseGuard.pop(e.getPoseStack());
    }

    @SubscribeEvent
    public static void onPost(RenderLivingEvent.Post<?, ?> e) {
        if (PUSHED.remove(e.getEntity().getId())) PoseGuard.pop(e.getPoseStack());
    }
}
