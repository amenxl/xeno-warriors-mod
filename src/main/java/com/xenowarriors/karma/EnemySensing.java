package com.xenowarriors.karma;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.item.HoodieItem;
import com.xenowarriors.network.KarmaTracerPacket;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Strong Xeno Warriors enemies and bosses sense your Karma now and then (the user: only high-level ones tend to). Every
 * second each one rolls - a boss 1 in 15, another strong enemy (strength {@link #STRONG}+) 1 in 45, with half a minute
 * between tries. When one senses you: you feel it ("Something is tracing your Karma...") and see its silhouette
 * through walls; it knows where you are, and comes for you. A Karma-reducing hoodie or a Devil's Karma Mask hides you.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class EnemySensing {
    private EnemySensing() {}

    public static final float STRONG = 60F;
    public static final double RADIUS = 48;
    public static final int SHOW = 8 * 20, COOLDOWN = 30 * 20;
    private static final String NEXT = "xw_sense_next";
    /** (Tests) times an enemy sensed someone. */
    public static int sensed;

    /** One of ours, hostile, and strong enough to sense Karma. */
    public static boolean senser(Mob m) {
        if (m instanceof com.xenowarriors.bot.PartyBotEntity || m instanceof com.xenowarriors.foes.SleepingDogEntity d && d.asleep()) return false;
        var id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(m.getType());
        if (id == null || !id.getNamespace().equals(XenoWarriors.MOD_ID)) return false;
        boolean boss = KarmaSensing.boss(m);
        return boss || (m instanceof Enemy && KarmaSensing.strength(m) >= STRONG);
    }

    /** It has no quarrel with them: the Sky Rebellion leaves its friends alone. */
    static boolean peaceful(Mob m, ServerPlayer p) {
        return m instanceof com.xenowarriors.sr.SrMemberEntity && m.getTarget() != p && com.xenowarriors.faction.Reputation.friendly(p, com.xenowarriors.faction.Faction.SR);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Mob m) || m.level().isClientSide || (m.tickCount + m.getId()) % 20 != 0 || !m.isAlive() || m.isNoAi()) return;
        long now = m.level().getGameTime();
        if (now < m.getPersistentData().getLong(NEXT) || !senser(m)) return;
        boolean boss = KarmaSensing.boss(m);
        if (m.getRandom().nextInt(boss ? 15 : 45) != 0) return;
        m.getPersistentData().putLong(NEXT, now + COOLDOWN);
        sense(m);
    }

    /** It reaches out: every player in reach (not hidden) feels it; it goes after the nearest. Returns how many it found. */
    public static int sense(Mob m) {
        ServerPlayer near = null;
        int found = 0;
        for (var pl : m.level().players()) {
            if (!(pl instanceof ServerPlayer p) || p.isSpectator() || p.isCreative() || p.distanceToSqr(m) > RADIUS * RADIUS) continue;
            if (HoodieItem.wearing(p) || com.xenowarriors.you.YouDevil.masked(p) || peaceful(m, p)) continue;
            found++;
            ModNetwork.sendToPlayer(new KarmaTracerPacket(m.getId(), SHOW), p);
            p.displayClientMessage(Component.literal("Something strong is tracing your Karma... (").append(m.getDisplayName()).append(")").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            p.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 0.8F, 0.6F);
            if (near == null || p.distanceToSqr(m) < near.distanceToSqr(m)) near = p;
        }
        if (near == null) return 0;
        sensed++;
        if (m.getTarget() == null || !m.getTarget().isAlive()) m.setTarget(near);   // (it knows where you are now)
        m.getNavigation().moveTo(near, 1.0);
        ((net.minecraft.server.level.ServerLevel) m.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, m.getX(), m.getY() + m.getBbHeight() * 0.6, m.getZ(), 20, 0.4, 0.5, 0.4, 0.05);
        return found;
    }
}
