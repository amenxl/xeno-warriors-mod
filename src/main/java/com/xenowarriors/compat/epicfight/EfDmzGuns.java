package com.xenowarriors.compat.epicfight;

import com.xenowarriors.XenoWarriors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.Style;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

import java.util.Map;
import java.util.function.Function;

/**
 * Our Dragon Ball guns (Blaster Rifle, Burst Cannon, Blaster Mortar - not the gun mod's guns) in Epic Fight: held,
 * aimed and fired with Epic Arsenal's gun stances - the rifle's for the Blaster Rifle and Burst Cannon, the launcher's
 * for the Blaster Mortar - so you're seen holding a gun, and shooting it when you fire (compat/DmzGunAnim says when).
 * Left-click swings it (the gun's melee hit). Without Epic Arsenal: Epic Fight's own crossbow stances.
 * Item files: data/xenowarriors/capabilities/weapons/{blaster_rifle,burst_cannon,blaster_mortar}.json.
 */
public final class EfDmzGuns {
    private EfDmzGuns() {}

    private static final String EA = "org.merlin204.epicarsenal.epicfight.EpicArsenalAnimations";

    public static void presets(Map<ResourceLocation, Function<Item, CapabilityItem.Builder>> types) {
        types.put(XenoWarriors.id("dmz_gun_rifle"), item -> build("RIFLE"));
        types.put(XenoWarriors.id("dmz_gun_launcher"), item -> build("LAUNCHER"));
    }

    /** Epic Arsenal's animation (e.g. RIFLE_HOLD), or null without it. */
    @SuppressWarnings("rawtypes")
    static AnimationManager.AnimationAccessor ea(String field) {
        try {
            Object o = Class.forName(EA).getField(field).get(null);
            return o instanceof AnimationManager.AnimationAccessor a ? a : null;
        } catch (Throwable t) { return null; }
    }

    /** (Tests) built with Epic Arsenal's stances (not the crossbow fallback). */
    public static boolean arsenal;

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static CapabilityItem.Builder build(String kind) {
        Style style = CapabilityItem.Styles.TWO_HAND;
        WeaponCapability.Builder b = WeaponCapability.builder();
        b.newStyleCombo(style);                                                 // (no combo: a left-click is the gun's melee swing)
        b.styleProvider(p -> style);
        AnimationManager.AnimationAccessor hold = ea(kind + "_HOLD"), idle = ea(kind + "_IDLE"), aim = ea(kind + "_AIM"), shoot = ea(kind + "_SHOOT"),
                kneel = ea(kind + "_KNEEL"), sneak = ea(kind + "_SNEAK"), melee = ea(kind + "_MELEE");
        arsenal = hold != null && shoot != null;
        if (!arsenal) {                                                         // (no Epic Arsenal: held like a crossbow)
            hold = Animations.BIPED_HOLD_CROSSBOW; idle = hold; aim = Animations.BIPED_CROSSBOW_AIM; shoot = Animations.BIPED_CROSSBOW_SHOT;
            kneel = null; sneak = null; melee = null;
        }
        put(b, style, LivingMotions.IDLE, idle != null ? idle : hold);
        put(b, style, LivingMotions.WALK, hold);
        put(b, style, LivingMotions.RUN, hold);
        put(b, style, LivingMotions.JUMP, hold);
        put(b, style, LivingMotions.KNEEL, kneel);
        put(b, style, LivingMotions.SNEAK, sneak);
        put(b, style, LivingMotions.AIM, aim);
        put(b, style, LivingMotions.SHOT, shoot);
        put(b, style, LivingMotions.DIGGING, melee);
        b.constructor(Gun::new);
        return b;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void put(WeaponCapability.Builder b, Style style, LivingMotion m, AnimationManager.AnimationAccessor a) {
        if (a != null) b.livingMotionModifier(style, m, a);
    }

    /** Shooting while you fire (or hold the rifle's trigger); otherwise Epic Fight's usual motions. */
    static final class Gun extends WeaponCapability {
        Gun(CapabilityItem.Builder b) { super(b); }

        @Override
        public LivingMotion getLivingMotion(LivingEntityPatch<?> patch, InteractionHand hand) {
            if (patch.getOriginal() != null && com.xenowarriors.compat.DmzGunAnim.shooting(patch.getOriginal())) return LivingMotions.SHOT;
            return super.getLivingMotion(patch, hand);
        }
    }
}
