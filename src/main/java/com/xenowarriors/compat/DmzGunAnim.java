package com.xenowarriors.compat;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.item.DmzGunItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * When someone last fired one of our Dragon Ball guns (Blaster Rifle, Burst Cannon, Blaster Mortar), so Epic Fight
 * can show them shooting (compat/epicfight/EfDmzGuns: Epic Arsenal's gun stances). Kept on each side: the shooter's own
 * client marks it when they fire, everyone else's when the shot appears with its owner holding one of these guns.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DmzGunAnim {
    private DmzGunAnim() {}

    /** (client side?, entity id) -> game time the shooting pose lasts until. */
    private static final Map<Integer, Long> CLIENT = new HashMap<>(), SERVER = new HashMap<>();

    private static Map<Integer, Long> map(Entity e) { return e.level().isClientSide ? CLIENT : SERVER; }

    /** Fired: in the shooting pose for the length of this gun's volley and a little after. */
    public static void mark(LivingEntity e, DmzGuns.Kind kind) {
        long until = e.level().getGameTime() + Math.max(0, kind.shots - 1) * kind.gap + 8;
        Map<Integer, Long> m = map(e);
        if (m.size() > 256) m.clear();
        m.merge(e.getId(), until, Math::max);
    }

    /** In the shooting pose now: just fired, or holding the Blaster Rifle's trigger. */
    public static boolean shooting(LivingEntity e) {
        if (e.isUsingItem() && e.getUseItem().getItem() instanceof DmzGunItem) return true;
        Long until = map(e).get(e.getId());
        return until != null && e.level().getGameTime() <= until;
    }

    public static DmzGuns.Kind held(LivingEntity e) {
        if (e.getMainHandItem().getItem() instanceof DmzGunItem g) return g.kind();
        if (e.getOffhandItem().getItem() instanceof DmzGunItem g) return g.kind();
        return null;
    }

    /** Someone else's shot appearing on your screen: they fired. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent ev) {
        if (!ev.getLevel().isClientSide() || !(ev.getEntity() instanceof Projectile pr) || !pr.getClass().getName().startsWith("com.dragonminez")) return;
        if (!(pr.getOwner() instanceof LivingEntity o)) return;
        DmzGuns.Kind k = held(o);
        if (k != null) mark(o, k);
    }
}
