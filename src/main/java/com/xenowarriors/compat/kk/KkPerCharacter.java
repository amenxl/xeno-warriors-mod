package com.xenowarriors.compat.kk;

import com.xenowarriors.XenoWarriors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Each character has their own Kingdom Hearts level (the user's pick: level, EXP and stats per character - Munny,
 * Keyblades, materials, spells, abilities and Drive Forms stay shared). On a switch the one being put away keeps its
 * level, EXP, Strength, Magic, Defense, max HP, max MP and max AP (in persisted data); the one coming in gets theirs
 * back - or, never played in Kingdom Keys, starts at level 1 with Kingdom Keys' starting stats. The very first
 * character keeps what the player already had. Not in a Journey (its tag-ins are for battles only).
 */
public final class KkPerCharacter {
    private KkPerCharacter() {}

    private static final String ROOT = "xw_kk_chars", LIVE = "xw_kk_live";
    /** (Tests) switches done, characters started fresh. */
    public static int switches, fresh;

    private static CompoundTag persisted(Player p) {
        CompoundTag pd = p.getPersistentData();
        if (!pd.contains(Player.PERSISTED_NBT_TAG)) pd.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return pd.getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** The stored characters' levels (not the live one's). */
    static CompoundTag root(Player p) { return persisted(p).getCompound(ROOT); }
    static void saveRoot(Player p, CompoundTag all) { persisted(p).put(ROOT, all); }
    /** Whose level is live on the player now ("" not known yet). */
    static String live(Player p) { return persisted(p).getString(LIVE); }

    static CompoundTag read(Object c) {
        CompoundTag t = new CompoundTag();
        t.putInt("level", Kk.i(Kk.call(c, "getLevel", new Class<?>[0])));
        t.putInt("exp", Kk.i(Kk.call(c, "getExperience", new Class<?>[0])));
        t.putInt("exp_given", Kk.i(Kk.call(c, "getExperienceGiven", new Class<?>[0])));
        t.putInt("str", Kk.i(Kk.call(c, "getStrength", new Class<?>[]{boolean.class}, false)));
        t.putInt("mag", Kk.i(Kk.call(c, "getMagic", new Class<?>[]{boolean.class}, false)));
        t.putInt("def", Kk.i(Kk.call(c, "getDefense", new Class<?>[]{boolean.class}, false)));
        t.putInt("hp", Kk.i(Kk.call(c, "getMaxHP", new Class<?>[0])));
        t.putDouble("mp", Kk.d(Kk.call(c, "getMaxMP", new Class<?>[0])));
        t.putInt("ap", Kk.i(Kk.call(c, "getMaxAP", new Class<?>[]{boolean.class}, false)));
        return t;
    }

    static void write(Object c, CompoundTag t) {
        Kk.call(c, "setLevel", new Class<?>[]{int.class}, Math.max(1, t.getInt("level")));
        Kk.call(c, "setExperience", new Class<?>[]{int.class}, Math.max(0, t.getInt("exp")));
        Kk.call(c, "setExperienceGiven", new Class<?>[]{int.class}, Math.max(0, t.getInt("exp_given")));
        Kk.call(c, "setStrength", new Class<?>[]{int.class}, t.getInt("str"));
        Kk.call(c, "setMagic", new Class<?>[]{int.class}, t.getInt("mag"));
        Kk.call(c, "setDefense", new Class<?>[]{int.class}, t.getInt("def"));
        Kk.call(c, "setMaxHP", new Class<?>[]{int.class}, Math.max(1, t.getInt("hp")));
        double mp = Math.max(0, t.getDouble("mp"));
        Kk.call(c, "setMaxMP", new Class<?>[]{double.class}, mp);
        if (Kk.d(Kk.call(c, "getMP", new Class<?>[0])) > mp) Kk.call(c, "setMP", new Class<?>[]{double.class}, mp);
        Kk.call(c, "setMaxAP", new Class<?>[]{int.class}, Math.max(0, t.getInt("ap")));
    }

    /** Kingdom Keys' starting stats (a new player's). */
    static CompoundTag starting() {
        try { return read(Class.forName("online.kingdomkeys.kingdomkeys.capability.PlayerCapabilities").getConstructor().newInstance()); }
        catch (Throwable t) {
            CompoundTag d = new CompoundTag();
            d.putInt("level", 1); d.putInt("hp", 20); d.putDouble("mp", 10); d.putInt("str", 1); d.putInt("mag", 1); d.putInt("def", 1); d.putInt("ap", 10);
            return d;
        }
    }

    /** Puts away {@code from}'s Kingdom Hearts level and stats and brings out {@code to}'s. */
    public static void switchTo(ServerPlayer p, String from, String to) {
        if (!Kk.loaded() || p instanceof net.minecraftforge.common.util.FakePlayer || to == null || to.isEmpty()) return;
        if (com.xenowarriors.journey.Journey.inLobbyOrRun(p)) return;
        Object c = Kk.cap(p);
        if (c == null) return;
        try {
            CompoundTag keep = persisted(p);
            String live = keep.getString(LIVE);
            if (live.isEmpty() && from != null && !from.isEmpty() && !from.equals(com.xenowarriors.character.CharacterType.NONE.getId())) live = from;
            if (live.isEmpty()) { keep.putString(LIVE, to); return; }               // (the first character: what they have goes with them)
            if (live.equals(to)) return;
            CompoundTag all = keep.getCompound(ROOT);
            all.put(live, read(c));
            CompoundTag next = all.contains(to) ? all.getCompound(to) : null;
            if (next == null) { next = starting(); fresh++; }
            write(c, next);
            keep.put(ROOT, all);
            keep.putString(LIVE, to);
            if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
            Kk.sync(p);
            switches++;
        } catch (Throwable t) {
            XenoWarriors.LOGGER.warn("Couldn't switch Kingdom Keys levels between characters", t);
        }
    }
}
