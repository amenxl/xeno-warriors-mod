package com.xenowarriors.race;

import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.character.Race;
import com.xenowarriors.you.You;
import com.xenowarriors.you.YouSlot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.joml.Vector3f;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * A Rebringer you made takes the blood of a character of another race they're bonded with (75): the "Take their blood"
 * button in their bot's menu (click it twice, to be sure) - they gain that race's passives (as Kaeru did with Fox Girl's).
 * One race at a time; a different blood can be taken after a Minecraft day. (Sneak + right-click always opens the menu:
 * it used to try for blood first, so a Rebringer could never open a bot's menu.)
 */
public final class RebringerBlood {
    private RebringerBlood() {}

    public static final int BOND = 75, SWAP_TICKS = 24000;
    private static final Map<UUID, Long> ASKED = new java.util.HashMap<>();
    private static final Map<UUID, Integer> ASKED_BOT = new java.util.HashMap<>();
    /** (Tests) bloods taken. */
    public static int taken;

    /** The race a character's blood carries (Kaeru's: Fox Kin, from Fox Girl; a Rebringer's own: none). */
    public static Race bloodOf(CharacterType t) {
        if (t == CharacterType.KAERU) return Race.FOX_KIN;
        Race r = Race.of(t);
        return r == Race.REBRINGER ? null : r;
    }

    /** Playing a Rebringer you made (their bot menus get a "Take their blood" button). */
    public static boolean isRebringer(ServerPlayer p) {
        if (ModCapabilities.getType(p) != CharacterType.YOU) return false;
        YouSlot s = You.slot(p);
        return s != null && s.race == Race.REBRINGER;
    }

    /** (Tests) asks first, the second call takes - as two clicks did. True when it was about blood. */
    public static boolean tryTake(ServerPlayer p, PartyBotEntity b) { return take(p, b, false); }

    /** Take this bot's blood (confirmed: the menu already asked "sure?"). False when they're not a Rebringer. */
    public static boolean take(ServerPlayer p, PartyBotEntity b, boolean confirmed) {
        if (!isRebringer(p)) return false;
        YouSlot s = You.slot(p);
        Race r = bloodOf(b.character());
        String who = b.label().getString();
        if (r == null) { say(p, who + " is a Rebringer too - no other race's blood to give", ChatFormatting.GRAY); return true; }
        if (r.name().equals(s.blood)) { say(p, s.name + " already has " + r.title + " blood", ChatFormatting.GRAY); return true; }
        int bond = com.xenowarriors.party.Bonds.level(p, b);
        if (bond < BOND) { say(p, "Bond " + BOND + " with " + who + " to take their blood (now " + bond + ")", ChatFormatting.RED); return true; }
        long now = p.level().getGameTime();
        if (!s.blood.isEmpty() && now - s.bloodAt < SWAP_TICKS && now >= s.bloodAt) {
            say(p, s.name + "'s " + s.bloodRace().title + " blood is still settling - another blood in " + (SWAP_TICKS - (now - s.bloodAt)) / 1200 + " min", ChatFormatting.RED);
            return true;
        }
        Long asked = ASKED.get(p.getUUID());
        if (!confirmed && (asked == null || now - asked > 100 || ASKED_BOT.getOrDefault(p.getUUID(), -1) != b.getId())) {
            ASKED.put(p.getUUID(), now); ASKED_BOT.put(p.getUUID(), b.getId());
            say(p, "Take " + who + "'s " + r.title + " blood? Ask again" + (s.blood.isEmpty() ? "" : " (it replaces " + s.bloodRace().title + ")"), ChatFormatting.GOLD);
            return true;
        }
        ASKED.remove(p.getUUID());
        s.blood = r.name();
        s.bloodAt = now;
        taken++;
        int c = r.color;
        p.serverLevel().sendParticles(new DustParticleOptions(new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), 1.4F),
                p.getX(), p.getY() + 1, p.getZ(), 50, 0.5, 0.9, 0.5, 0.02);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8F, 1.4F);
        p.sendSystemMessage(Component.literal(s.name + " takes " + who + "'s blood - and with it the " + r.title + " race's passives."
                + (r.skylanderKind() || r == Race.ANGEL ? " Skylander elements are open to them now (an Element Crystal)." : "")).withStyle(st -> st.withColor(c)));
        com.xenowarriors.character.CharacterManager.syncToTrackingAndSelf(p);
        return true;
    }

    private static void say(ServerPlayer p, String m, ChatFormatting f) { p.displayClientMessage(Component.literal(m).withStyle(f), true); }
}
