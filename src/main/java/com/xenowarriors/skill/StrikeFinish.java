package com.xenowarriors.skill;

import com.xenowarriors.XenoWarriors;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Every strike skill (SkillTypes) ends with a Karma finisher: a moment after its last hit, the one it hit last takes
 * one more - {@link #SHARE} of what the strike did to them (before stats), as Karma Damage (so it grows with the Karma
 * Damage stat - the strike itself grows with Attack). It doesn't level Karma Damage.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StrikeFinish {
    private StrikeFinish() {}

    public static final float SHARE = 0.10F;
    public static final int AFTER = 10;
    /** player -> {target id, raw damage, last hit time, serial} */
    private static final Map<UUID, Object[]> OPEN = new HashMap<>();
    /** (Tests) finishers landed, and the last one's damage. */
    public static int finishers;
    public static float last;
    private static int serials;

    /** A strike's hit (before the stats scale it): remembered for its finisher. */
    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onHurt(LivingHurtEvent e) {
        if (e.isCanceled() || e.getAmount() <= 0 || !(e.getSource().getEntity() instanceof ServerPlayer p) || e.getEntity() == p) return;
        if (p instanceof net.minecraftforge.common.util.FakePlayer || com.xenowarriors.combat.SkillContext.caster() != p) return;
        String sk = com.xenowarriors.combat.SkillContext.skill();
        if (!SkillTypes.strike(sk)) return;
        LivingEntity t = e.getEntity();
        Object[] o = OPEN.get(p.getUUID());
        float raw = e.getAmount() + (o != null && (Integer) o[0] == t.getId() ? (Float) o[1] : 0F);
        int serial = ++serials;
        OPEN.put(p.getUUID(), new Object[]{t.getId(), raw, p.level().getGameTime(), serial});
        if (OPEN.size() > 200) OPEN.clear();
        ServerScheduler.later(AFTER, () -> finish(p, serial));
    }

    private static void finish(ServerPlayer p, int serial) {
        Object[] o = OPEN.get(p.getUUID());
        if (o == null || (Integer) o[3] != serial) return;                       // (it hit again since: wait for that one)
        OPEN.remove(p.getUUID());
        if (!p.isAlive() || !(p.level().getEntity((Integer) o[0]) instanceof LivingEntity t) || !t.isAlive()) return;
        float dmg = (Float) o[1] * SHARE;
        if (dmg < 0.25F) return;
        com.xenowarriors.combat.SkillContext.callSkill(p, SkillTypes.FINISHER, () -> {
            t.invulnerableTime = 0;
            t.hurt(p.damageSources().indirectMagic(p, p), dmg);
            return true;
        });
        finishers++;
        last = dmg;
        int rgb = com.xenowarriors.you.You.color(p) & 0xFFFFFF;
        ((net.minecraft.server.level.ServerLevel) p.level()).sendParticles(new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F), 1.5F),
                t.getX(), t.getY() + t.getBbHeight() * 0.6, t.getZ(), 14, 0.3, 0.4, 0.3, 0.05);
        p.level().playSound(null, t.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.9F, 1.4F);
    }
}
