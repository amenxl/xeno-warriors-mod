package com.xenowarriors.compat.kk;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Bots and Kingdom Keys' things in their bags (the plan's bot features):
 * <ul>
 *   <li><b>Potions</b>: hurt below 40% health, a bot drinks a Kingdom Hearts healing potion from its bag (Potion a
 *   third of its health, Hi-Potion two thirds, Mega-Potion / Elixir all of it); low on Karma (under 25), an Ether.</li>
 *   <li><b>Keyblades</b>: with no weapon in hand - or its weapon about to break - it takes a Keyblade from its bag.</li>
 *   <li><b>Drive Forms</b>: hurt below half, or fighting a boss, it Drives into one of the forms you've unlocked (30 s, then 3 min before
 *   another): the form's boosts and its outfit colours.</li>
 *   <li>(Shotlocks: not for bots - Kingdom Keys' Shotlocks need a player's own aim and focus.)</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KkBots {
    private KkBots() {}

    /** (Tests) potions and ethers drunk, Keyblades taken up. */
    public static int potions, ethers, keyblades;

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof PartyBotEntity b) || b.level().isClientSide || (b.tickCount + b.getId()) % 20 != 0 || !b.isAlive() || b.statue() || b.downed() || !Kk.loaded()) return;
        if (b.getHealth() < b.getMaxHealth() * 0.4F) drink(b, "HP");
        else if (b.karma < 25F && b.getTarget() != null) drink(b, "MP");       // (only in a fight: standing about, Karma comes back by itself)
        keyblade(b);
        if (b.getTarget() != null && b.getTarget().isAlive() && (b.getHealth() < b.getMaxHealth() * 0.5F || com.xenowarriors.karma.KarmaSensing.boss(b.getTarget()))) tryDrive(b);
    }

    // ---------------------------------------------------------------- Drive Forms for bots

    /** A bot's Drive lasts this long; then it can't again for DRIVE_COOLDOWN. */
    public static final int DRIVE_TICKS = 30 * 20, DRIVE_COOLDOWN = 3 * 60 * 20;
    public static int drives;
    private static final String NEXT_DRIVE = "xw_kk_bot_next_drive";

    /** Forms its owner has unlocked (a bot goes into one of those - your party shares your Drive Forms). */
    static java.util.List<String> unlocked(net.minecraft.server.level.ServerPlayer o) {
        java.util.List<String> out = new java.util.ArrayList<>();
        Object cap = Kk.cap(o);
        if (cap == null) return out;
        for (String f : new String[]{"valor", "wisdom", "limit", "master", "final"}) {
            Object lv = Kk.call(cap, "getDriveFormLevel", new Class<?>[]{String.class}, Kk.MOD + ":form_" + f);
            if (Kk.i(lv) >= 1) out.add(f);
        }
        return out;
    }

    /** In a hard fight (hurt, or a boss), now and then a bot Drives into a form you've unlocked. */
    public static boolean tryDrive(PartyBotEntity b) {
        long now = b.level().getGameTime();
        if (now < b.getPersistentData().getLong(NEXT_DRIVE) || b.owner() == null) return false;
        java.util.List<String> forms = unlocked(b.owner());
        if (forms.isEmpty()) return false;
        return drive(b, forms.get(b.getRandom().nextInt(forms.size())));
    }

    /** A bot Drives: its form's boosts for 30 s, a burst in the form's colour, and its outfit takes the colour. */
    public static boolean drive(PartyBotEntity b, String form) {
        int t = DRIVE_TICKS;
        switch (form) {
            case "valor" -> { b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, t, 1)); b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, t, 0)); }
            case "wisdom" -> { b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, t, 0)); b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, t, 1)); b.karma = 100F; }
            case "limit" -> { b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, t, 1)); b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, t, 0)); }
            case "master" -> { b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, t, 1)); b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, t, 0)); b.karma = 100F; }
            default -> { b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, t, 2)); b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, t, 1)); b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, t, 0)); }
        }
        b.getPersistentData().putLong(NEXT_DRIVE, b.level().getGameTime() + t + DRIVE_COOLDOWN);
        b.getPersistentData().putString("xw_kk_bot_form", Kk.MOD + ":form_" + form);
        b.getPersistentData().putLong("xw_kk_bot_form_until", b.level().getGameTime() + t);
        com.xenowarriors.network.ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY.with(() -> b),
                new com.xenowarriors.network.KkBotDrivePacket(b.getId(), Kk.MOD + ":form_" + form, t));
        if (b.level() instanceof ServerLevel l) {
            l.sendParticles(ParticleTypes.END_ROD, b.getX(), b.getY() + 1, b.getZ(), 40, 0.4, 0.6, 0.4, 0.15);
            l.sendParticles(ParticleTypes.FLASH, b.getX(), b.getY() + 1, b.getZ(), 1, 0, 0, 0, 0);
            l.playSound(null, b.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.NEUTRAL, 1F, 1.2F);
        }
        drives++;
        return true;
    }

    /** How much of its health a healing potion gives back. */
    static float heals(ItemStack s) {
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem());
        String p = id == null ? "" : id.getPath();
        if (p.contains("mega") || p.contains("elixir")) return 1F;
        if (p.contains("hi")) return 0.66F;
        return 0.33F;
    }

    /** Drinks the first potion in its bag that does this ("HP" or "MP"; a both-at-once one if that's all). */
    public static boolean drink(PartyBotEntity b, String what) {
        for (int pass = 0; pass < 2; pass++)
            for (int i = 0; i < b.inventory.getContainerSize(); i++) {
                ItemStack s = b.inventory.getItem(i);
                String t = KkPotions.type(s);
                if (t == null) continue;
                if (!(pass == 0 ? t.equals(what) : t.equals("HPMP"))) continue;
                if (what.equals("HP") || t.equals("HPMP")) b.heal(b.getMaxHealth() * heals(s));
                if (what.equals("MP") || t.equals("HPMP")) b.karma = Math.min(100F, b.karma + 50F);
                s.shrink(1);
                if (what.equals("HP")) potions++; else ethers++;
                if (b.level() instanceof ServerLevel l) {
                    l.sendParticles(what.equals("HP") ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.GLOW, b.getX(), b.getY() + 1, b.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
                    l.playSound(null, b.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL, 0.8F, 1.2F);
                }
                return true;
            }
        return false;
    }

    /** No weapon (or one about to break): a Keyblade from its bag. */
    public static boolean keyblade(PartyBotEntity b) {
        ItemStack hand = b.getMainHandItem();
        boolean breaking = !hand.isEmpty() && hand.isDamageableItem() && hand.getMaxDamage() - hand.getDamageValue() <= 2;
        if (!hand.isEmpty() && !breaking) return false;
        for (int i = 0; i < b.inventory.getContainerSize(); i++) {
            ItemStack s = b.inventory.getItem(i);
            if (!Kk.isKeyblade(s)) continue;
            b.inventory.setItem(i, hand.copy());                                  // (what it held goes back in the bag)
            b.setItemSlot(EquipmentSlot.MAINHAND, s.copy());
            keyblades++;
            return true;
        }
        return false;
    }
}
