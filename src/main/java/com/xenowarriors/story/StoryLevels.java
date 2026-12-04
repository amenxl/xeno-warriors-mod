package com.xenowarriors.story;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * Story mode keeps the characters you meet up with the story: when a mission starts, every character you've met (and
 * the allies who fight beside you) is brought up to that mission's level - each of their stats at least as high as the
 * mission's enemies' level, so their bots can handle the fight. Only ever raised (what you've trained them to stays);
 * the character you're playing yourself isn't touched. So someone you unlock partway through isn't level 1.
 */
public final class StoryLevels {
    private StoryLevels() {}

    /** Each stat at least this, for a mission: its enemies' level, and a little over. */
    public static int floor(StoryDefs.Mission m) {
        if (m == null) return 1;
        return Math.min(com.xenowarriors.stats.Stat.MAX_LEVEL, Math.max(1, m.karma() / StoryRun.KL_PER_LEVEL + 1) + 2);
    }

    /** (Tests) characters raised. */
    public static int raised;

    /** Raises one of this player's characters (by save key) to at least {@code floor} in each stat. Returns true if it went up. */
    public static boolean raise(ServerPlayer p, String key, int floor) {
        if (key == null || floor <= 1) return false;
        return p.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> {
            if (key.equals(d.key())) return false;                               // (the one you're playing: yours to train)
            CompoundTag t = d.charStats.getCompound(key);
            int[] lv = t.getIntArray("lv");
            if (lv.length < 3) lv = java.util.Arrays.copyOf(lv, 3);
            boolean up = false;
            for (int i = 0; i < 3; i++) if (lv[i] < floor) { lv[i] = floor; up = true; }
            if (!up) return false;
            t.putIntArray("lv", lv);
            d.charStats.put(key, t);
            raised++;
            return true;
        }).orElse(false);
    }

    /**
     * A mission starts: everyone this player has met comes up to its level, and their bots out now get it at once.
     */
    public static void missionStarted(ServerPlayer p, StoryDefs.Mission m) {
        int f = floor(m);
        if (f <= 1) return;
        boolean any = false;
        for (CharacterType t : CharacterType.PLAYABLE) if (Story.met(p, t.getId()) && raise(p, t.getId(), f)) any = true;
        for (var b : com.xenowarriors.bot.PartyBots.bots(p)) {
            if (b.character() == CharacterType.YOU) continue;
            raise(p, b.charKey(), f);
            int lv = com.xenowarriors.bot.PartyBots.levelFor(p, b.charKey());
            if (lv > b.botLevel()) b.applyLevel(lv);
        }
        if (any) p.displayClientMessage(net.minecraft.network.chat.Component.literal("The people you've met are keeping up with the story (stats at least " + f + ")").withStyle(net.minecraft.ChatFormatting.GRAY), true);
    }
}
