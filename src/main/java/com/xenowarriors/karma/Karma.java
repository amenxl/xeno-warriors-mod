package com.xenowarriors.karma;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.character.PlayerCharacter;
import com.xenowarriors.network.KarmaSyncPacket;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Karma, the energy people in the show turn into their elements and abilities.
 * Every skill costs Karma (on top of its cooldown). It refills slowly on its own, much faster
 * while you crouch and stand still to focus, all the way after a night's sleep, and with
 * Karma Potions.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Karma {
    public static final float MAX = 100F;
    /** Per second. */
    public static final float REGEN = 1.5F;
    public static final float FOCUS_REGEN = 6F;
    private static final boolean DMZ = net.minecraftforge.fml.ModList.get() != null && net.minecraftforge.fml.ModList.get().isLoaded("dragonminez");

    private Karma() {}

    /** Max Karma from the character's level: +{@link #PER_THOUSAND} for every 1,000 levels. */
    public static final float PER_THOUSAND = 5F;
    public static float levelBonus(int characterLevel) { return (characterLevel / 1000) * PER_THOUSAND; }

    public static float get(ServerPlayer player) {
        return player.getCapability(ModCapabilities.PLAYER_CHARACTER).map(PlayerCharacter::getKarma).orElse(0F);
    }

    /** Their Karma cap right now. */
    public static float max(ServerPlayer player) {
        return player.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.karmaMax).orElse(MAX);
    }

    public static boolean has(ServerPlayer player, float amount) {
        return player.isCreative() || get(player) >= amount;
    }

    /** Takes Karma if the player has enough; otherwise tells them they're out and returns false. */
    public static boolean trySpend(ServerPlayer player, float amount) {
        if (player.isCreative()) return true;
        if (!has(player, amount)) {
            notEnough(player, amount);
            return false;
        }
        add(player, -amount);
        return true;
    }

    public static void notEnough(ServerPlayer player, float amount) {
        if (com.xenowarriors.character.ModCapabilities.getType(player) == com.xenowarriors.character.CharacterType.ULTIMA)
            player.displayClientMessage(Component.literal("Not enough Data (" + Math.round(get(player)) + "/" + Math.round(amount) + ")").withStyle(net.minecraft.ChatFormatting.RED), true);
        else if (com.xenowarriors.character.ModCapabilities.getType(player) == com.xenowarriors.character.CharacterType.ZANE)
            player.displayClientMessage(Component.literal("Not enough Mana (" + Math.round(get(player)) + "/" + Math.round(amount) + ") - hold your Magical Orb to draw on it").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), true);
        else player.displayClientMessage(Component.translatable("message.xenowarriors.no_karma",
                Math.round(amount), Math.round(get(player))), true);
    }

    private static final String LOCK = "xw_karma_lock_until";

    /** Stops Karma from coming back on its own for a while (Xeno Blast). */
    public static void lockRegen(ServerPlayer player, int ticks) {
        player.getPersistentData().putLong(LOCK, player.server.overworld().getGameTime() + ticks);
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.KarmaLockPacket(ticks), player);
    }

    /** (Tests) lifts the lock. */
    public static void unlockForTest(ServerPlayer player) { player.getPersistentData().remove(LOCK); }

    public static boolean regenLocked(ServerPlayer player) {
        return player.getPersistentData().getLong(LOCK) > player.server.overworld().getGameTime();
    }

    public static void add(ServerPlayer player, float amount) {
        if (amount < 0) com.xenowarriors.compat.DmzKiTraining.karmaSpent(player, -amount);
        player.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(data -> {
            data.setKarma(data.getKarma() + amount);
            sync(player, data);
        });
    }

    public static void sync(ServerPlayer player, PlayerCharacter data) {
        data.lastSyncedKarma = data.getKarma();
        ModNetwork.sendToPlayer(new KarmaSyncPacket(data.getKarma(), data.karmaMax), player);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        player.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(data -> {
            if (data.getType() == CharacterType.NONE || !player.isAlive()) return;
            // charging Karma: with DragonMineZ, its Ki charge key charges Karma too (crouching does nothing then);
            // without it, hold crouch standing still
            boolean focusing = DMZ ? com.xenowarriors.client.compat.DmzCompat.charging(player)
                    : player.isShiftKeyDown() && player.onGround() && player.getDeltaMovement().horizontalDistanceSqr() < 1.0E-4;
            // Sky Helmet: +100 max Karma (on top of Fox King's bonus)
            float max = (com.xenowarriors.mikiko.FoxKing.active(player) ? MAX * (1 + com.xenowarriors.mikiko.FoxKing.KARMA_MAX_BONUS) : MAX)
                    + (com.xenowarriors.sky.SkyArmorItem.wearing(player, net.minecraft.world.entity.EquipmentSlot.HEAD) ? 100F : 0F)
                    + (com.xenowarriors.sky.CorruptedArmorItem.wearing(player, net.minecraft.world.entity.EquipmentSlot.HEAD) ? 50F : 0F)
                    + com.xenowarriors.item.KarmaCoreItem.bonus(player)                     // (Karma Cores used: for good)
                    + levelBonus(com.xenowarriors.stats.Stats.characterLevel(player))         // (+5 every 1,000 character levels)
                    + com.xenowarriors.compat.kk.KkMerge.karmaBonus(player);                // (Kingdom Keys: the max MP its levels gave)
            max *= com.xenowarriors.distortion.Distortion.karmaMult(player);           // (a Distortion: Spell Casters more, Corrupted Souls less)
            if (data.karmaMax != max) {
                data.karmaMax = max;
                if (data.getKarma() > max) data.setKarma(max);
                sync(player, data);
            }
            if (data.getKarma() < data.karmaMax && !regenLocked(player)) {
                float rate = (focusing ? FOCUS_REGEN : REGEN) / 20F;
                if (com.xenowarriors.item.HoodieItem.wearing(player)) rate *= 0.5F;   // it suppresses your Karma
                // Zane's Mana: his Magical Orb stores it - holding the orb draws it back twice as fast
                if (data.getType() == CharacterType.ZANE && (player.getMainHandItem().getItem() instanceof com.xenowarriors.item.recarnet.MagicalOrbItem
                        || player.getOffhandItem().getItem() instanceof com.xenowarriors.item.recarnet.MagicalOrbItem)) rate *= 2F;
                if (com.xenowarriors.party.Synergy.has(player, com.xenowarriors.party.Synergy.OLD_FRIENDS)) rate += 0.5F / 20F;
                // Sky Leggings: walking slowly brings Karma back
                if (com.xenowarriors.sky.SkyArmorItem.wearing(player, net.minecraft.world.entity.EquipmentSlot.LEGS) && player.onGround()
                        && Math.abs(player.getX() - player.xo) + Math.abs(player.getZ() - player.zo) > 0.03) rate += 1.5F / 20F;
                data.setKarma(data.getKarma() + rate);
            }
            // send to the HUD when it has changed by a whole point, or right away the first time
            if (data.lastSyncedKarma < 0 || Math.abs(data.getKarma() - data.lastSyncedKarma) >= 1F
                    || (data.getKarma() >= data.karmaMax && data.lastSyncedKarma < data.karmaMax)) {
                sync(player, data);
            }
        });
    }

    /** "I couldn't get any sleep" - a full night's sleep restores all your Karma. */
    @SubscribeEvent
    public static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.wakeImmediately()
                && player.level().isDay()) {
            player.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(data -> {
                data.setKarma(data.karmaMax);
                sync(player, data);
            });
        }
    }
}
