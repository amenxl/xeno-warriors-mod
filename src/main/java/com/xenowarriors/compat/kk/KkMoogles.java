package com.xenowarriors.compat.kk;

import com.xenowarriors.XenoWarriors;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Kingdom Keys' Moogles (the shopkeepers - not its fake ones): much harder to kill by accident (the user). 500 health,
 * and the damage they take is cut to match the strongest player near them - their health scales with the player's
 * level: a Character Level 100 player needs about three times as many hits as a level 1 one. They heal back slowly when
 * left alone. (Players can't lock on to them either: client LockOn.)
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KkMoogles {
    private KkMoogles() {}

    public static final double HEALTH = 500;
    private static final String SCALE = "xw_moogle_scale";
    private static Class<?> moogleClass;
    private static boolean looked;

    /** A real Kingdom Keys Moogle (its fake ones - a trap - aren't). */
    public static boolean moogle(LivingEntity e) {
        if (!looked) { looked = true; try { moogleClass = Class.forName("online.kingdomkeys.kingdomkeys.entity.mob.MoogleEntity"); } catch (Throwable ignored) {} }
        if (moogleClass == null || !moogleClass.isInstance(e)) return false;
        try { return !(Boolean) moogleClass.getMethod("isFakeMoogle").invoke(e); } catch (Throwable t) { return true; }
    }

    /** How much the damage they take is cut for this level (1 at level 1; x3 at 100, x11 at 500...). */
    public static float scaleFor(int level) { return 1F + Math.max(0, level - 1) / 50F; }

    private static final String EXPECT = "xw_moogle_expect", EXPECT_T = "xw_moogle_expect_t";
    /** (Tests) health put back after something else took more than the cut allows. */
    public static int restored;

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        LivingEntity m = e.getEntity();
        if (!m.level().isClientSide && m.getPersistentData().contains(EXPECT_T)) {
            var pd = m.getPersistentData();
            if (m.level().getGameTime() - pd.getLong(EXPECT_T) <= 1 && m.isAlive() && m.getHealth() < pd.getFloat(EXPECT)) { m.setHealth(pd.getFloat(EXPECT)); restored++; }
            else if (m.level().getGameTime() - pd.getLong(EXPECT_T) > 1) { pd.remove(EXPECT_T); pd.remove(EXPECT); }
        }
        if (m.level().isClientSide || m.tickCount % 100 != 7 || !moogle(m)) return;
        var hp = m.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null && hp.getBaseValue() < HEALTH) {
            float frac = m.getHealth() / Math.max(1F, m.getMaxHealth());
            hp.setBaseValue(HEALTH);
            m.setHealth((float) HEALTH * frac);
        }
        int best = 1;                                                    // (the strongest player about)
        for (var p : m.level().players()) if (p instanceof ServerPlayer sp && sp.distanceToSqr(m) < 64 * 64) best = Math.max(best, com.xenowarriors.stats.Stats.characterLevel(sp));
        m.getPersistentData().putFloat(SCALE, Math.max(m.getPersistentData().getFloat(SCALE), scaleFor(best)));
        if (m.tickCount - m.getLastHurtByMobTimestamp() > 200 && m.getHealth() < m.getMaxHealth()) m.heal(m.getMaxHealth() * 0.05F);   // (left alone: heals back)
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)                                   // (the final damage, after everything else has had its say)
    public static void onHurt(net.minecraftforge.event.entity.living.LivingDamageEvent e) {
        LivingEntity m = e.getEntity();
        if (m.level().isClientSide || !moogle(m)) return;
        float s = m.getPersistentData().getFloat(SCALE);
        if (e.getSource().getEntity() instanceof ServerPlayer sp) s = Math.max(s, scaleFor(com.xenowarriors.stats.Stats.characterLevel(sp)));   // (whoever hit it: at least their level)
        if (s <= 1F) return;
        float left = m.getHealth() - e.getAmount() / s;
        XenoWarriors.LOGGER.info("XW moogle hit: health {} amount {} source {} scale {} -> {}", m.getHealth(), e.getAmount(), e.getSource().getMsgId(), s, left);
        if (left <= 0F) { e.setAmount(e.getAmount() / s); return; }        // (a blow that still kills: as it is, cut)
        e.setCanceled(true);                                               // (otherwise the cut damage taken here, whatever else changes the amount after us)
        m.setHealth(left);
        m.getPersistentData().putFloat(EXPECT, left);                      // (and if some other mod takes more off this tick, it's put back)
        m.getPersistentData().putLong(EXPECT_T, m.level().getGameTime());
        cut++;
    }

    /** (Tests) hits cut. */
    public static int cut;
}
