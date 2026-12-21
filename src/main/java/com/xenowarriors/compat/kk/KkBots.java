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
        else if (b.karma < 25F) drink(b, "MP");
        keyblade(b);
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
