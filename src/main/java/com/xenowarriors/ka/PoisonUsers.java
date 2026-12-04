package com.xenowarriors.ka;

import com.xenowarriors.XenoWarriors;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Poison element doesn't poison whoever wields it: its cloud (Element Bolt / Wave, Nova, the Mantle's touch...)
 * hangs where it hit, and a Poison user fighting up close used to stand in their own cloud and get poisoned. Anyone with
 * Poison as an element (their own or their second, a Poison Mantle on, a Poison Elementalist) can't be poisoned.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PoisonUsers {
    private PoisonUsers() {}

    /** (Tests) poisonings turned away. */
    public static int blocked;

    public static boolean poisonUser(LivingEntity e) {
        if (Elements.of(e) == Element.POISON) return true;
        if (com.xenowarriors.you.YouElementSkills.mantleOf(e) == Element.POISON) return true;
        com.xenowarriors.you.YouSlot s = e instanceof Player p ? com.xenowarriors.you.You.slot(p)
                : e instanceof com.xenowarriors.bot.PartyBotEntity b ? b.you() : null;
        return s != null && (s.element == Element.POISON || s.element2 == Element.POISON);
    }

    @SubscribeEvent
    public static void onApply(MobEffectEvent.Applicable e) {
        if (e.getEffectInstance().getEffect() != MobEffects.POISON || e.getEntity().level().isClientSide) return;
        if (poisonUser(e.getEntity())) { e.setResult(Event.Result.DENY); blocked++; }
    }
}
