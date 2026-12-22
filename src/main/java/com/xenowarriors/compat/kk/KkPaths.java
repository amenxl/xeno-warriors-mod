package com.xenowarriors.compat.kk;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import net.minecraft.server.level.ServerPlayer;

/**
 * The Dive to the Heart path, once per character (the plan: "the path choice - sword, wand or shield - is made once per
 * character, like DragonMineZ race selection"). Each character keeps its own path with its Kingdom Hearts level
 * ({@link KkPerCharacter}). A character new to Kingdom Keys gets the path that suits them straight away (so nothing
 * stops a story mission), and - unless a story mission is lending them - you're asked once whether to keep it or pick
 * another (KkPathScreen). Bots don't have Kingdom Keys data; their character's path is just what it would be.
 * <p>Paths are Kingdom Keys' own: WARRIOR (sword - Strength), GUARDIAN (shield - Defense), MYSTIC (staff - Magic), one
 * chosen and one given up.
 */
public final class KkPaths {
    private KkPaths() {}

    public static final String[] PATHS = {"WARRIOR", "GUARDIAN", "MYSTIC"};
    public static final String[] NAMES = {"Sword (Warrior)", "Shield (Guardian)", "Staff (Mystic)"};
    /** (Tests) paths set, pickers sent. */
    public static int set, asked;

    /** The path that suits this character, and the one it gives up. */
    public static String[] suits(String key) {
        CharacterType t = CharacterType.byId(key);
        String chosen = switch (t) {
            case ZANE, KYRIE, TECHNICA, AIONI, ATHREA, SAINEA, KAITLYN, PERSEPHONE, KAERU -> "MYSTIC";
            case ULTIMA, KYLE, LOGAN, KOIXEA, MAX, AVA -> "GUARDIAN";
            default -> "WARRIOR";
        };
        String given = chosen.equals("MYSTIC") ? "WARRIOR" : "MYSTIC";
        return new String[]{chosen, given};
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static Object state(String name) {
        try { return Enum.valueOf((Class) Class.forName("online.kingdomkeys.kingdomkeys.lib.SoAState"), name); } catch (Throwable t) { return null; }
    }

    static String name(Object st) { return st instanceof Enum<?> e ? e.name() : ""; }

    static Class<?> soa() throws ClassNotFoundException { return Class.forName("online.kingdomkeys.kingdomkeys.lib.SoAState"); }

    /** Takes the current path's stat changes off (before switching away), if it has one. */
    static void strip(ServerPlayer p, Object cap) {
        try {
            if (!"COMPLETE".equals(name(Kk.call(cap, "getSoAState", new Class<?>[0])))) return;
            soa().getMethod("applyStatsForChoices", net.minecraft.world.entity.player.Player.class, Kk.capClass(), boolean.class).invoke(null, p, cap, true);
        } catch (Throwable t) { XenoWarriors.LOGGER.debug("KK path strip", t); }
    }

    /** Sets this path (chosen, given up) and puts its stat changes on, as Kingdom Keys' own Dive to the Heart does. */
    public static boolean apply(ServerPlayer p, Object cap, String chosen, String given) {
        Object c = state(chosen), g = state(given), done = state("COMPLETE");
        if (c == null || g == null || done == null || chosen.equals(given)) return false;
        try {
            Class<?> s = soa();
            Kk.call(cap, "setChoice", new Class<?>[]{s}, c);
            Kk.call(cap, "setSacrifice", new Class<?>[]{s}, g);
            Kk.call(cap, "setSoAState", new Class<?>[]{s}, done);
            s.getMethod("applyStatsForChoices", net.minecraft.world.entity.player.Player.class, Kk.capClass(), boolean.class).invoke(null, p, cap, false);
            set++;
            return true;
        } catch (Throwable t) {
            XenoWarriors.LOGGER.warn("Couldn't set a Kingdom Keys path", t);
            return false;
        }
    }

    /** (Server, from KkPathPacket) The player picked this path for the character they're playing - once. */
    public static void picked(ServerPlayer p, String chosen, String given) {
        if (!Kk.loaded() || !KkPerCharacter.mayPick(p)) return;
        if (!java.util.Arrays.asList(PATHS).contains(chosen) || !java.util.Arrays.asList(PATHS).contains(given) || chosen.equals(given)) return;
        Object cap = Kk.cap(p);
        if (cap == null) return;
        strip(p, cap);
        if (apply(p, cap, chosen, given)) {
            KkPerCharacter.pickedPath(p);
            Kk.sync(p);
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Path chosen: " + NAMES[java.util.Arrays.asList(PATHS).indexOf(chosen)]
                    + " (given up: " + NAMES[java.util.Arrays.asList(PATHS).indexOf(given)] + ")").withStyle(net.minecraft.ChatFormatting.AQUA), true);
        }
    }

    /** Asks the player (once) whether to keep the path given to this character. */
    static void ask(ServerPlayer p, String key, String chosen, String given) {
        asked++;
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.KkPathPacket(CharacterType.byId(key).getDisplayName().getString(), chosen, given), p);
    }
}
