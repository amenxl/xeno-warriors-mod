package com.xenowarriors.mixin.compat;

import com.xenowarriors.compat.OwnHits;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Map;

/** This mod's own blows aren't swings of the item in hand: DragonMineZ's two rules for swings leave them be (see OwnHits). */
@Pseudo
@Mixin(targets = "com.dragonminez.server.events.players.combat.CombatEvent", remap = false)
public abstract class DragonMineZOwnHitsMixin {
    /** The 35 ms guard between two hits on one target. */
    @Redirect(method = "onLivingHurt", remap = false, require = 0,
            at = @At(value = "INVOKE", target = "Ljava/util/Map;getOrDefault(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", remap = false))
    private static Object xenowarriors$noGuard(Map<Object, Object> map, Object key, Object def, LivingHurtEvent event) {
        Object last = map.getOrDefault(key, def);
        if (!(last instanceof Long at) || System.currentTimeMillis() - at > 35L || !OwnHits.ours(event.getSource())) return last;
        OwnHits.soon++;
        return 0L;
    }

    /** "Something in the hand that isn't a weapon": as if the hand were empty (it only decides whether the hit counts; the weapon's own damage stays). */
    @Redirect(method = "lambda$onLivingHurt$3", remap = false, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;m_41619_()Z", ordinal = 0, remap = false))
    private static boolean xenowarriors$anyHand(ItemStack held, LivingHurtEvent event) {
        if (held.isEmpty()) return true;
        if (OwnHits.weapon(held)) { OwnHits.weapons++; return true; }
        if (!OwnHits.ours(event.getSource())) return false;
        OwnHits.hand++;
        return true;
    }
}
