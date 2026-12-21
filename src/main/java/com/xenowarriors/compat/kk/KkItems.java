package com.xenowarriors.compat.kk;

import com.xenowarriors.XenoWarriors;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

/**
 * Kingdom Keys' items: Keyblades hit as hard with Epic Fight's attacks as with plain ones ({@link #onHurt}); the Wooden
 * Keyblade swings far slower (the user: "greatly reduce the wooden keyblade's attack
 * speed") - about two fifths of its speed, never under 0.6 swings a second.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KkItems {
    private KkItems() {}

    private static final UUID SLOW_ID = UUID.fromString("3c9e5b14-7a2d-4f81-b6e0-52d8a1c4f9e7");
    public static final float WOODEN_SPEED = 0.4F, MIN_SPEED = 0.6F;

    /** (Tests) Keyblade hits Kingdom Keys didn't size, sized here. */
    public static int sized;

    /**
     * A Keyblade's hit that Kingdom Keys doesn't work out itself (it only reads plain hits: "player" / "offhand"
     * damage - Epic Fight's attacks come as its own damage, so every Keyblade but the Wooden one, which has a vanilla
     * attack value, hit for almost nothing): its damage is Kingdom Keys' own Keyblade damage (your Strength and the
     * Keyblade's), times what the attack itself did (the swing's strength, the move's multiplier).
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
        if (!Kk.loaded() || !(e.getSource().getEntity() instanceof net.minecraft.world.entity.player.Player p) || e.getSource().getDirectEntity() != p) return;
        String msg = e.getSource().getMsgId();
        if ("player".equals(msg) || "offhand".equals(msg)) return;                   // (Kingdom Keys sizes these itself)
        var st = p.getMainHandItem();
        if (!Kk.isKeyblade(st)) return;
        float kb;
        try {
            kb = ((Number) Class.forName("online.kingdomkeys.kingdomkeys.lib.DamageCalculation").getMethod("getKBStrengthDamage", net.minecraft.world.entity.player.Player.class, net.minecraft.world.item.ItemStack.class)
                    .invoke(null, p, st)).floatValue();
        } catch (Throwable t) { return; }
        var a = p.getAttribute(Attributes.ATTACK_DAMAGE);
        float base = a == null ? 1F : (float) Math.max(1.0, a.getValue());
        if (kb <= base) return;
        e.setAmount(e.getAmount() * kb / base);
        sized++;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onAttributes(ItemAttributeModifierEvent e) {
        if (e.getSlotType() != EquipmentSlot.MAINHAND || !Kk.loaded()) return;
        var id = ForgeRegistries.ITEMS.getKey(e.getItemStack().getItem());
        if (id == null || !id.getNamespace().equals(Kk.MOD) || !id.getPath().equals("wooden_keyblade")) return;
        double speed = 4.0;                                                          // (a player's base attack speed)
        for (AttributeModifier m : e.getModifiers().get(Attributes.ATTACK_SPEED))
            if (m.getOperation() == AttributeModifier.Operation.ADDITION) speed += m.getAmount();
        double target = Math.max(MIN_SPEED, speed * WOODEN_SPEED);
        if (target < speed) e.addModifier(Attributes.ATTACK_SPEED, new AttributeModifier(SLOW_ID, "Wooden Keyblade: heavy", target - speed, AttributeModifier.Operation.ADDITION));
    }
}
