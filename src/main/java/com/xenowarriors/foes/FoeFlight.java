package com.xenowarriors.foes;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.corrupted.SoulAltitude;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Distortions' foes that walk (Vessels and Spell Casters): past level 100, when whoever they're fighting - or a
 * player near them - is flying, they take to the air after them (floating up and across to them, gravity off), and
 * drop back down once that's over. Corrupted souls already float: SoulAltitude lets them up.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FoeFlight {
    private static final String FLYING = "xw_foe_flying";
    /** (Tests) ticks spent flying after someone. */
    public static int flyTicks;

    private FoeFlight() {}

    public static boolean flies(LivingEntity e) { return e instanceof VesselEntity || e instanceof ElementalistEntity; }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Mob m) || m.level().isClientSide || !flies(m) || !m.isAlive()) return;
        LivingEntity t = SoulAltitude.flyTarget(m);
        var tag = m.getPersistentData();
        if (t == null) {
            if (tag.getBoolean(FLYING)) { tag.remove(FLYING); m.setNoGravity(false); }   // (back down: gravity takes it)
            return;
        }
        if (!tag.getBoolean(FLYING)) { tag.putBoolean(FLYING, true); m.setNoGravity(true); }
        flyTicks++;
        if (m.getTarget() != t && t instanceof net.minecraft.world.entity.player.Player) m.setTarget(t);
        Vec3 to = t.position().add(0, t.getBbHeight() * 0.3, 0).subtract(m.position());
        double d = to.length();
        double speed = 0.25 + 0.15 * Math.min(1, d / 16);
        Vec3 v = d < 1.8 ? m.getDeltaMovement().scale(0.5) : to.normalize().scale(speed);
        m.setDeltaMovement(v);
        m.hurtMarked = true;
        m.fallDistance = 0;
        m.getLookControl().setLookAt(t);
        m.getNavigation().stop();
    }
}
