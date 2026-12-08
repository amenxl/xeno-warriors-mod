package com.xenowarriors.client;

import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Your own settings from the M menu, saved in config/xenowarriors-client.properties. */
public final class ClientSettings {
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("xenowarriors-client.properties");
    private static Properties props;

    private ClientSettings() {}

    private static Properties props() {
        if (props == null) {
            props = new Properties();
            if (Files.exists(FILE)) {
                try (Reader r = Files.newBufferedReader(FILE)) {
                    props.load(r);
                } catch (IOException ignored) {}
            }
        }
        return props;
    }

    private static void save() {
        try (Writer w = Files.newBufferedWriter(FILE)) {
            props().store(w, "Xeno Warriors - your settings");
        } catch (IOException ignored) {}
    }

    /** Karma Sensing also picks up friendly life (animals, villagers...). Off = only players and threats. */
    public static boolean senseFriendly() {
        return !"false".equals(props().getProperty("sense_friendly", "true"));
    }

    public static void setSenseFriendly(boolean on) {
        props().setProperty("sense_friendly", String.valueOf(on));
        save();
    }

    /** With Epic Fight: its own animations in battle mode (off = Mikiko's and Rhalix's own moves). */
    public static boolean efWholeBattleMode() {
        return "true".equals(props().getProperty("ef_whole_battle_mode", "false"));
    }

    public static void setEfWholeBattleMode(boolean on) {
        props().setProperty("ef_whole_battle_mode", String.valueOf(on));
        save();
    }

    public static boolean efAlwaysBattle() {
        return !"false".equals(props().getProperty("ef_always_battle", "true"));
    }

    public static void setEfAlwaysBattle(boolean on) {
        props().setProperty("ef_always_battle", String.valueOf(on));
        save();
    }

    /** The Kingdom Hearts style HUD (portrait gauge, skill list, party cards). Off = the classic Xeno Warriors HUD. */
    /** The battle HUD: "blazing" (Blazing Wind, the default), "kh" (Modern) or "classic" (vanilla). */
    public static String hudStyle() {
        String s = props().getProperty("hud_style");
        if (s != null) return s;
        return "false".equals(props().getProperty("kh_hud", "true")) ? "classic" : "blazing";
    }

    public static void setHudStyle(String s) { props().setProperty("hud_style", s); props().setProperty("kh_hud", String.valueOf(!s.equals("classic"))); save(); }

    public static boolean blazingHud() { return hudStyle().equals("blazing"); }

    public static boolean khHud() { return !hudStyle().equals("classic"); }

    public static void setKhHud(boolean on) { setHudStyle(on ? "kh" : "classic"); }

    /** Also show Minecraft's own hearts, armor and hunger next to the hotbar. */
    public static boolean vanillaBars() { return "true".equals(props().getProperty("vanilla_bars", "false")); }

    public static void setVanillaBars(boolean on) { props().setProperty("vanilla_bars", String.valueOf(on)); save(); }

    /** Skill list always visible (off = only while holding Control). */
    public static boolean skillsAlways() { return "true".equals(props().getProperty("skills_always", "false")); }

    public static void setSkillsAlways(boolean on) { props().setProperty("skills_always", String.valueOf(on)); save(); }

    /** Cel-shaded look: flat-shaded textures with ink lines and a black outline around characters. Off by default. */
    /** Ultima's hand-drawn (hi-res) faces instead of the old pixel ones. */
    public static boolean drawnFaces() { return "true".equals(props().getProperty("drawn_faces", "false")); }     // (off by default: pixel faces)

    public static void setDrawnFaces(boolean on) { props().setProperty("drawn_faces", String.valueOf(on)); save(); }

    /** Speed above 100: step up blocks without jumping (one more block every 100 levels). On by default. */
    public static boolean autoStep() { return !"false".equals(props().getProperty("auto_step", "true")); }

    public static void setAutoStep(boolean on) {
        props().setProperty("auto_step", String.valueOf(on)); save();
        ClientOptions.set(com.xenowarriors.stats.PlayerOptions.AUTO_STEP, on);     // (the server applies the step height)
    }

    /** Bots without a Dragon Ball race get one when they join: Human or Saiyan, with their character's own aura colour. Off = they're left without one. */
    public static boolean botRaceAuto() { return !"false".equals(props().getProperty("bot_race_auto", "true")); }

    public static void setBotRaceAuto(boolean on) {
        props().setProperty("bot_race_auto", String.valueOf(on));
        save();
        ClientOptions.set(com.xenowarriors.stats.PlayerOptions.BOT_RACE, on);
    }

    public static boolean celShading() { return "true".equals(props().getProperty("cel_shading", "false")); }

    public static void setCelShading(boolean on) { props().setProperty("cel_shading", String.valueOf(on)); save(); }

    /** DragonMineZ bot / mission news (bots training, learning, missions...): small pop-ups (default) or chat lines. */
    /** The mod's messages in chat (as they used to be) instead of pop-ups. */
    public static boolean modMessagesInChat() { return dmzNewsInChat(); }   // (one switch for both: Stats > "Mod messages")

    public static boolean dmzNewsInChat() { return "true".equals(props().getProperty("dmz_news_chat", "false")); }

    public static void setDmzNewsInChat(boolean on) { props().setProperty("dmz_news_chat", String.valueOf(on)); save(); }
}
