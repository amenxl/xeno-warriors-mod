package com.xenowarriors.stats;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Karma Damage: a stat of its own (like Mining or Building - it doesn't change the Character Level), per character.
 * It levels from the damage your Karma skills do - blasts, beams, elements, magic, ultimates, and DragonMineZ's ki
 * attacks - never from strikes
 * (punches, kicks, dashes, slashes: those level Attack - skill/SkillTypes). Each level makes Karma skills hit harder
 * the way Attack does for strikes (+6% a level, tapering like the other stats). It also powers every strike's Karma
 * finisher (StrikeFinish).
 * <p>A character that had none yet starts at its Attack level (Karma skills used to grow with Attack - nobody's
 * blasts get weaker).
 */
public final class KarmaPower {
    private KarmaPower() {}

    private static final String ROOT = "xw_karma_power";
    public static final float PER_LEVEL = 0.06F;

    private static String key(Player p) { return p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).map(d -> d.key()).orElse(""); }

    private static CompoundTag rec(ServerPlayer p) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = pers.getCompound(ROOT);
        String k = key(p);
        if (!root.contains(k)) {                                                 // (first time: from its Attack, so no Karma skill gets weaker)
            CompoundTag t = new CompoundTag();
            t.putInt("lv", Stats.level(p, Stat.ATTACK));
            t.putFloat("xp", 0F);
            root.put(k, t);
            pers.put(ROOT, root);
            p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
        }
        return root.getCompound(k);
    }

    private static void save(ServerPlayer p, CompoundTag t) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = pers.getCompound(ROOT);
        root.put(key(p), t);
        pers.put(ROOT, root);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
    }

    public static int level(ServerPlayer p) { return rec(p).getInt("lv"); }

    /** 0..1 toward the next level. */
    public static float progress(ServerPlayer p) {
        CompoundTag t = rec(p);
        int lv = t.getInt("lv");
        return lv >= Stat.MAX_LEVEL ? 1F : Math.min(1F, t.getFloat("xp") / needed(lv));
    }

    /** XP to the next level (as Attack's). */
    public static float needed(int level) { return 20F + 10F * level; }

    /** How much harder Karma skills hit at this level (as Attack does for strikes, capped the same). */
    public static float mult(int level) { return 1F + Math.min(15F, Stat.effective(level) * PER_LEVEL); }
    public static float mult(ServerPlayer p) { return mult(level(p)); }

    /** (Tests) levels gained. */
    public static int ups;

    public static void addXp(ServerPlayer p, float xp) {
        if (xp <= 0 || p instanceof net.minecraftforge.common.util.FakePlayer) return;
        CompoundTag t = rec(p).copy();
        int lv = t.getInt("lv");
        float x = t.getFloat("xp") + xp;
        while (lv < Stat.MAX_LEVEL && x >= needed(lv)) { x -= needed(lv); lv++; ups++; }
        if (lv >= Stat.MAX_LEVEL) x = 0;
        t.putInt("lv", lv); t.putFloat("xp", x);
        save(p, t);
    }

    /** (Tests) */
    public static void setForTest(ServerPlayer p, int lv) { CompoundTag t = rec(p).copy(); t.putInt("lv", lv); t.putFloat("xp", 0); save(p, t); }
}
