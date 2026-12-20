package com.xenowarriors.client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Which of a character's transformations and passives show up on the quick wheel (hold N): Character Customization >
 * Passives has a WHEEL switch on each row. A character's own transformations and passives show until you hide them;
 * the APL abilities' switches (Auto Eat, Second Wind, Orb Magnet...) start off the wheel until you put them on. Kept
 * per character on this computer (config/xenowarriors-wheel.json: hidden ones, and "<character>#shown" for abilities
 * put on); off the wheel it still works and still switches on/off from the Passives tab.
 */
public final class WheelPicks {
    private WheelPicks() {}

    private static Map<String, Set<String>> hidden;

    private static Path file() { return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("xenowarriors-wheel.json"); }

    private static Map<String, Set<String>> data() {
        if (hidden != null) return hidden;
        hidden = new HashMap<>();
        try {
            Path f = file();
            if (Files.exists(f)) try (Reader r = Files.newBufferedReader(f)) {
                Map<String, List<String>> m = new Gson().fromJson(r, new TypeToken<Map<String, List<String>>>() {}.getType());
                if (m != null) m.forEach((k, v) -> hidden.put(k, new HashSet<>(v)));
            }
        } catch (Throwable ignored) {}
        return hidden;
    }

    private static void save() {
        try {
            Path f = file();
            Files.createDirectories(f.getParent());
            Map<String, List<String>> m = new TreeMap<>();
            data().forEach((k, v) -> { if (!v.isEmpty()) m.put(k, new ArrayList<>(new TreeSet<>(v))); });
            try (Writer w = Files.newBufferedWriter(f)) { new Gson().toJson(m, w); }
        } catch (Throwable ignored) {}
    }

    /** The character played now (each You slot is its own). */
    private static String who() {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return "none";
        var t = ClientCharacterData.get(mc.player);
        if (t == null) return "none";
        if (t != com.xenowarriors.character.CharacterType.YOU) return t.getId();
        var y = ClientCharacterData.you(mc.player);
        return "you_" + (y == null ? "" : y.name);
    }

    private static Set<String> abilities;

    /** The APL abilities' switches: off the wheel until put on. */
    static boolean offByDefault(String id) {
        if (abilities == null) {
            Set<String> a = new HashSet<>();
            for (com.xenowarriors.apl.Apl.Ability ab : com.xenowarriors.apl.Apl.Ability.values()) if (ab.toggle != null) a.add(ab.toggle);
            abilities = a;
        }
        return abilities.contains(id);
    }

    public static boolean shown(String id) {
        if (offByDefault(id)) { Set<String> on = data().get(who() + "#shown"); return on != null && on.contains(id); }
        Set<String> s = data().get(who()); return s == null || !s.contains(id);
    }

    public static void toggle(String id) {
        Set<String> s = data().computeIfAbsent(offByDefault(id) ? who() + "#shown" : who(), k -> new HashSet<>());
        if (!s.remove(id)) s.add(id);
        save();
    }
}
