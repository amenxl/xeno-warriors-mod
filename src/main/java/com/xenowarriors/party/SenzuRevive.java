package com.xenowarriors.party;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.bot.PartyBots;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.SenzuPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * A Senzu Bean (DragonMineZ) instead of going down: a player or bot with one in their inventory who'd be knocked down
 * eats it on the spot - a quick bite, then they jump up ready to fight, at full health. A player with none gets one from
 * a bot of theirs nearby that has one (the bot tosses it over). The plain bean first, else the red one.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SenzuRevive {
    private SenzuRevive() {}

    /** The bite (kneeling, chewing), then the jump up into a fighting stance. */
    public static final int EAT = 18, READY = 14;
    /** A bot this close can lend you its bean. */
    public static final double LEND_RANGE = 32;
    static final String[] BEANS = {"senzu_bean", "senzu_bean_red"};

    private record Eating(LivingEntity who, long start) {}
    private static final Map<UUID, Eating> EATING = new HashMap<>();
    /** (Tests) */
    public static int eaten, lent;

    /** The first usable bean's slot in this inventory, or -1. */
    public static int slot(Container inv, LivingEntity eater) {
        for (String which : BEANS)
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (s.isEmpty()) continue;
                var id = ForgeRegistries.ITEMS.getKey(s.getItem());
                if (id == null || !id.getNamespace().equals("dragonminez") || !id.getPath().equals(which)) continue;
                if (eater instanceof ServerPlayer p && p.getCooldowns().isOnCooldown(s.getItem())) continue;
                return i;
            }
        return -1;
    }

    /** Has a bean it could eat (tests, and the bots). */
    public static boolean has(Container inv, LivingEntity eater) { return slot(inv, eater) >= 0; }

    /** A player about to go down: eats their own bean, or one a bot of theirs lends them. True = saved (not down). */
    public static boolean tryPlayer(ServerPlayer p) {
        if (EATING.containsKey(p.getUUID())) return true;                      // (already chewing: up in a moment)
        ItemStack bean = ItemStack.EMPTY;
        int i = slot(p.getInventory(), p);
        PartyBotEntity from = null;
        if (i >= 0) bean = p.getInventory().removeItem(i, 1);
        else {
            for (PartyBotEntity b : PartyBots.bots(p)) {
                if (b.downed() || b.level() != p.level() || b.distanceTo(p) > LEND_RANGE) continue;
                int j = slot(b.inventory, p);
                if (j < 0) continue;
                bean = b.inventory.removeItem(j, 1);
                from = b;
                break;
            }
        }
        if (bean.isEmpty()) return false;
        if (from != null) {
            lent++;
            from.getLookControl().setLookAt(p);
            from.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            if (from.level() instanceof ServerLevel l) {                       // (the bean flying over)
                Vec3 a = from.getEyePosition(), b = p.getEyePosition();
                for (int k = 0; k <= 8; k++) { Vec3 at = a.lerp(b, k / 8.0); l.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, bean), at.x, at.y, at.z, 1, 0, 0, 0, 0); }
            }
            p.displayClientMessage(Component.empty().append(from.label()).append(" tosses you a Senzu Bean!").withStyle(ChatFormatting.GREEN), false);
            Bonds.revived(p, from);                                            // (it got you back up: closer for it)
        }
        // eaten the way eating finishes: DragonMineZ restores health, Ki and stamina when it hears a senzu's been eaten
        ItemStack copy = bean.copy();
        ItemStack left = bean.getItem().finishUsingItem(bean, p.level(), p);
        net.minecraftforge.event.ForgeEventFactory.onItemUseFinish(p, copy, 0, left);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().eat(20, 1F);
        p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN); p.removeEffect(MobEffects.JUMP); p.removeEffect(MobEffects.WEAKNESS);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, EAT, 6, false, false));   // (still for the bite)
        com.xenowarriors.bot.ReviveAftermath.revived(p);                        // (a moment's cover, like any revive)
        begin(p, copy);
        p.displayClientMessage(Component.literal("SENZU BEAN!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), true);
        return true;
    }

    /** A bot about to go down: eats a bean from its bag. True = saved. */
    public static boolean tryBot(PartyBotEntity b) {
        if (EATING.containsKey(b.getUUID())) return true;
        int i = slot(b.inventory, b);
        if (i < 0) return false;
        ItemStack bean = b.inventory.removeItem(i, 1);
        b.setHealth(b.getMaxHealth());
        b.getNavigation().stop();
        com.xenowarriors.bot.ReviveAftermath.revived(b);
        begin(b, bean);
        ServerPlayer o = b.owner();
        if (o != null) o.displayClientMessage(Component.empty().append(b.label()).append(" eats a Senzu Bean and jumps back up!").withStyle(ChatFormatting.GREEN), true);
        return true;
    }

    private static void begin(LivingEntity e, ItemStack bean) {
        eaten++;
        EATING.put(e.getUUID(), new Eating(e, e.level().getGameTime()));
        ModNetwork.sendToTrackingEntityAndSelf(new SenzuPacket(e.getId()), e);
        e.getPersistentData().put("xw_senzu", bean.save(new net.minecraft.nbt.CompoundTag()));   // (for the crumbs)
    }

    public static boolean eating(LivingEntity e) { return EATING.containsKey(e.getUUID()); }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || EATING.isEmpty()) return;
        for (Iterator<Eating> it = EATING.values().iterator(); it.hasNext(); ) {
            Eating x = it.next();
            LivingEntity e = x.who();
            if (e.isRemoved() || !e.isAlive()) { it.remove(); continue; }
            long t = e.level().getGameTime() - x.start();
            ServerLevel l = (ServerLevel) e.level();
            if (t < EAT) {
                if (e instanceof PartyBotEntity b) { b.getNavigation().stop(); b.setDeltaMovement(0, Math.min(0, b.getDeltaMovement().y), 0); }
                if (t % 4 == 1) {
                    l.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8F, 1.0F + l.random.nextFloat() * 0.3F);
                    ItemStack bean = ItemStack.of(e.getPersistentData().getCompound("xw_senzu"));
                    if (!bean.isEmpty()) {
                        Vec3 m = e.getEyePosition().add(e.getLookAngle().scale(0.3)).add(0, -0.25, 0);
                        l.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, bean), m.x, m.y, m.z, 3, 0.05, 0.05, 0.05, 0.05);
                    }
                }
            } else if (t == EAT) {                                              // up!
                e.setDeltaMovement(e.getDeltaMovement().x, 0.55, e.getDeltaMovement().z);
                e.hurtMarked = true;
                l.sendParticles(ParticleTypes.HAPPY_VILLAGER, e.getX(), e.getY() + 1, e.getZ(), 16, 0.5, 0.6, 0.5, 0.1);
                l.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 0.1, e.getZ(), 10, 0.4, 0.05, 0.4, 0.04);
                l.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.3F);
            } else if (t >= EAT + READY) {
                e.getPersistentData().remove("xw_senzu");
                it.remove();
            }
        }
    }

    public static void serverReset() { EATING.clear(); }
}
