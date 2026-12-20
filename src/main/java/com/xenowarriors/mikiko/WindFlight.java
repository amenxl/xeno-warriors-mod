package com.xenowarriors.mikiko;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.character.RhalixFlight;
import com.xenowarriors.stats.Stat;
import com.xenowarriors.stats.Stats;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Mikiko masters his wind at Character Level 150: from then on he can fly in survival (double-tap jump), riding
 * the wind. (His double jump turns into flight.) Riding the wind costs Karma: while flying on it, Karma doesn't come
 * back and 1% of your max Karma drains each second - run out and the wind lets you down. (Wings cost nothing.)
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WindFlight {
    public static final int LEVEL = 150;      // (was 50: he rides the Hekublade on a triple jump until then - see BladeRideJump)
    private static final String GRANTED = "xenowarriors_wind_flight";

    private WindFlight() {}

    /** Share of max Karma a second of wind flight costs. */
    public static final float DRAIN = 0.01F;
    /** (Tests) wind-flight drains, and times it ran out. */
    public static int drains, ranOut;

    /** Your own characters with the wind (their element or a second one): they learn to ride it too, at this level. */
    public static final int YOU_LEVEL = 100;

    public static boolean canFly(ServerPlayer p) {
        CharacterType t = ModCapabilities.getType(p);
        if (t == CharacterType.YOU) return windYou(com.xenowarriors.you.You.slot(p)) && Stats.characterLevel(p) >= YOU_LEVEL;
        return t == CharacterType.MIKIKO && Stats.characterLevel(p) >= LEVEL;
    }

    /** A made character of the wind. */
    public static boolean windYou(com.xenowarriors.you.YouSlot s) {
        return s != null && (s.element == com.xenowarriors.ka.Element.WIND || s.element2 == com.xenowarriors.ka.Element.WIND);
    }

    /**
     * Going to another dimension (portals, /tp, the Hekublade) gives you a fresh player on your side that forgets it can
     * fly, while the server still thinks it can - so the flight never got sent again. Re-send it after a dimension
     * change or respawn (once right away and once a moment later, after everything settles).
     */
    private static final java.util.Map<java.util.UUID, Integer> RESYNC = new java.util.HashMap<>();

    @SubscribeEvent
    public static void onChangeDimension(net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) resync(p);
    }

    @SubscribeEvent
    public static void onRespawn(net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) resync(p);
    }

    @SubscribeEvent
    public static void onLogin(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) resync(p);
    }

    private static void resync(ServerPlayer p) {
        RESYNC.put(p.getUUID(), 10);
        grantIfAble(p);
    }

    private static void grantIfAble(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator()) return;
        if (canFly(p) || RhalixFlight.canFly(p)) p.getAbilities().mayfly = true;
        p.onUpdateAbilities();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer sp && RESYNC.containsKey(sp.getUUID())) {
            int left = RESYNC.get(sp.getUUID()) - 1;
            if (left <= 0) {
                RESYNC.remove(sp.getUUID());
                grantIfAble(sp);
            } else {
                RESYNC.put(sp.getUUID(), left);
            }
        }
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.tickCount % 5 != 0) return;
        if (p.isCreative() || p.isSpectator()) return;
        var abilities = p.getAbilities();
        boolean granted = p.getPersistentData().getBoolean(GRANTED);
        if (canFly(p)) {
            if (!abilities.mayfly) {
                abilities.mayfly = true;
                p.onUpdateAbilities();
            }
            // faster with more Speed, with Netsu burning, in Fox King mode
            float speed = 0.05F * com.xenowarriors.stats.FlightBoost.factor(p);
            if (Math.abs(abilities.getFlyingSpeed() - speed) > 0.002F) {
                abilities.setFlyingSpeed(speed);
                p.onUpdateAbilities();
            }
            if (abilities.flying && !com.xenowarriors.character.RhalixFlight.winged(p)) {   // (riding the wind: it costs Karma)
                com.xenowarriors.karma.Karma.lockRegen(p, 10);
                drains++;
                if (!com.xenowarriors.karma.Karma.trySpend(p, com.xenowarriors.karma.Karma.max(p) * DRAIN / 4F)) {   // (every 5 ticks: a quarter of a second's)
                    ranOut++;
                    abilities.flying = false;
                    p.onUpdateAbilities();
                    p.displayClientMessage(Component.literal("Out of Karma - the wind lets you down").withStyle(ChatFormatting.RED), true);
                }
            }
            if (!granted) {
                p.getPersistentData().putBoolean(GRANTED, true);
                // told only the first time ever (kept through deaths and respawns)
                var keep = p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
                if (!keep.getBoolean("xw_flight_announced")) {
                    keep.putBoolean("xw_flight_announced", true);
                    p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, keep);
                    if (ModCapabilities.getType(p) == CharacterType.YOU)
                        p.sendSystemMessage(Component.literal("The wind answers you now - you can ride it and fly!").withStyle(ChatFormatting.AQUA));
                    else p.sendSystemMessage(Component.literal("After a lot of thought and consideration, why not use my wing to fly?")
                            .withStyle(ChatFormatting.AQUA));
                    p.sendSystemMessage(Component.literal("(Double-tap jump to take off.)").withStyle(ChatFormatting.GRAY));
                    p.level().playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1F, 1.4F);
                }
            }
        } else if (granted) {
            // not Mikiko any more (or levels were reset): the wind lets go
            p.getPersistentData().remove(GRANTED);
            if (!com.xenowarriors.character.RhalixFlight.winged(p)) {
                abilities.mayfly = false;
                abilities.flying = false;
                abilities.setFlyingSpeed(0.05F);
                p.onUpdateAbilities();
            }
        }
    }
}
