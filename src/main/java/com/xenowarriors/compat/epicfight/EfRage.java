package com.xenowarriors.compat.epicfight;

import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.bot.PartyBots;
import com.xenowarriors.stats.Stat;
import com.xenowarriors.stats.Stats;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import yesman.epicfight.api.forgeevent.EntityStunEvent;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Holding your attack through hits (Epic Fight): a hit only knocks a player out of the middle of their attack if the
 * attacker's Attack is above their Defense - and even then, the higher their Defense, the less likely. And RAGE: hit by
 * two or more enemies at once, a player gets super armor for 10 seconds (no hit stops their attacks), then a 15-second
 * cooldown before it can happen again.
 */
public final class EfRage {
    private EfRage() {}

    public static final int RAGE_TICKS = 200, COOLDOWN_TICKS = 300;
    /** Hits from different attackers this close together count as "at once". */
    static final int AT_ONCE = 20;
    /** A mob's attack damage, as an Attack level to set against your Defense (a zombie's 3 is 15, an iron golem's 15ish is 75). */
    static final float MOB_LEVEL_PER_DAMAGE = 5F;

    private static final class S { final ArrayDeque<long[]> hits = new ArrayDeque<>(); final ArrayDeque<UUID> who = new ArrayDeque<>(); long rageUntil, coolUntil; }
    private static final Map<UUID, S> STATE = new HashMap<>();
    /** (Tests) */
    public static int rages, heldThrough, knockedOut;

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(EfRage::onStun);
        MinecraftForge.EVENT_BUS.addListener(EfRage::onHurt);
        MinecraftForge.EVENT_BUS.addListener(EfRage::onTick);
        MinecraftForge.EVENT_BUS.addListener(EfRage::onLogout);
    }

    private static S s(ServerPlayer p) { return STATE.computeIfAbsent(p.getUUID(), k -> new S()); }

    public static boolean raging(ServerPlayer p) { S s = STATE.get(p.getUUID()); return s != null && p.level().getGameTime() < s.rageUntil; }
    public static long cooldownLeft(ServerPlayer p) { S s = STATE.get(p.getUUID()); return s == null ? 0 : Math.max(0, s.coolUntil - p.level().getGameTime()); }

    /** Who hit them, and when: two different attackers at once sets off Rage. */
    static void onHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getAmount() <= 0) return;
        Entity src = e.getSource().getEntity();
        if (!(src instanceof LivingEntity) || src == p) return;
        S s = s(p);
        long now = p.level().getGameTime();
        s.hits.addLast(new long[]{now}); s.who.addLast(src.getUUID());
        while (!s.hits.isEmpty() && now - s.hits.peekFirst()[0] > AT_ONCE) { s.hits.pollFirst(); s.who.pollFirst(); }
        Set<UUID> distinct = new HashSet<>(s.who);
        if (distinct.size() >= 2 && now >= s.rageUntil && now >= s.coolUntil) rage(p, s, now);
    }

    static void rage(ServerPlayer p, S s, long now) {
        s.rageUntil = now + RAGE_TICKS;
        s.coolUntil = s.rageUntil + COOLDOWN_TICKS;                                   // (the cooldown starts when the Rage ends)
        rages++;
        p.displayClientMessage(Component.literal("RAGE!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.8F, 1.3F);
        if (p.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.ANGRY_VILLAGER, p.getX(), p.getY() + 1.2, p.getZ(), 10, 0.6, 0.7, 0.6, 0.05);
    }

    /** Epic Fight is about to stagger someone: a raging player isn't; one mid-attack holds it if their Defense is up to it. */
    static void onStun(EntityStunEvent e) {
        if (!(e.getStunnedEntityPatch() instanceof LivingEntityPatch<?> lp) || !(lp.getOriginal() instanceof ServerPlayer p)) return;
        if (raging(p)) { e.setCanceled(true); heldThrough++; return; }
        if (!lp.getEntityState().attacking()) return;
        Entity atk = e.getDamageSource() == null ? null : e.getDamageSource().getEntity();
        float def = Stats.level(p, Stat.DEFENSE), att = attackLevel(atk);
        boolean hold = def > att || p.getRandom().nextFloat() < (att <= 0 ? 1F : def / att);
        if (hold) { e.setCanceled(true); heldThrough++; }
        else knockedOut++;
    }

    /** An attacker's Attack, as a level: a player's or a bot's Attack stat, else a mob's attack damage scaled. */
    static float attackLevel(Entity e) {
        if (e instanceof ServerPlayer sp) return Stats.level(sp, Stat.ATTACK);
        if (e instanceof PartyBotEntity b) return PartyBots.statLevel(b, Stat.ATTACK);
        if (e instanceof LivingEntity le && le.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE))
            return (float) le.getAttributeValue(Attributes.ATTACK_DAMAGE) * MOB_LEVEL_PER_DAMAGE;
        return 5F;
    }

    static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        S s = STATE.get(p.getUUID());
        if (s == null) return;
        long now = p.level().getGameTime();
        if (now < s.rageUntil) {
            long left = s.rageUntil - now;
            if (left % 20 == 0) {
                p.displayClientMessage(Component.literal("RAGE " + (left / 20) + "s").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
                if (p.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.ANGRY_VILLAGER, p.getX(), p.getY() + 1.2, p.getZ(), 2, 0.5, 0.6, 0.5, 0.02);
            }
        } else if (now == s.rageUntil) {
            p.displayClientMessage(Component.literal("Rage wore off").withStyle(ChatFormatting.GRAY), true);
        }
    }

    static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) { STATE.remove(e.getEntity().getUUID()); }

    /** (Tests) sets it off now / clears it. */
    public static void rageForTest(ServerPlayer p) { rage(p, s(p), p.level().getGameTime()); }
    public static void resetForTest(ServerPlayer p) { STATE.remove(p.getUUID()); }
}
