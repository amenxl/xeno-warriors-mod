package com.xenowarriors.compat;

import com.xenowarriors.XenoWarriors;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Yuri's green pistol: a TACZ gun ("xenowarriors:yuri_pistol") made from TACZ's own Glock 17 - its model, animations,
 * sounds and stats - with its textures turned green. Nothing of TACZ's is shipped in this mod: at start-up, before TACZ
 * reads its gun packs, a little gun pack is written into the game's tacz folder, its green textures made from the Glock's
 * in the TACZ that's installed. (No TACZ, or something goes wrong: no pack, and Yuri summons nothing.)
 */
public final class YuriGunPack {
    private YuriGunPack() {}

    public static final String ID = "xenowarriors:yuri_pistol";
    static final String SRC = "assets/tacz/custom/tacz_default_gun/";
    static final int VERSION = 1;

    /** Writes the pack if TACZ is here (and it isn't there yet, or it's from an older version of this). */
    public static void write() {
        if (!ModList.get().isLoaded("tacz")) return;
        try {
            var file = ModList.get().getModFileById("tacz");
            if (file == null) return;
            var tacz = file.getFile();
            Path pack = FMLPaths.GAMEDIR.get().resolve("tacz").resolve("xenowarriors_guns");
            Path stamp = pack.resolve("xw_version.txt");
            if (Files.exists(stamp) && Files.readString(stamp).trim().equals(String.valueOf(VERSION))) return;
            Files.createDirectories(pack);
            put(pack.resolve("gunpack.meta.json"), "{\n  \"namespace\": \"xenowarriors\"\n}\n");
            put(pack.resolve("data/xenowarriors/index/guns/yuri_pistol.json"), """
                    {
                      "name": "xenowarriors.gun.yuri_pistol.name",
                      "display": "xenowarriors:yuri_pistol_display",
                      "data": "tacz:glock_17_data",
                      "tooltip": "xenowarriors.gun.yuri_pistol.desc",
                      "type": "pistol",
                      "sort": 1
                    }
                    """);
            String display = read(tacz.findResource(SRC + "assets/tacz/display/guns/glock_17_display.json"));
            display = display.replace("\"tacz:gun/uv/glock_17\"", "\"xenowarriors:gun/uv/yuri_pistol\"")
                    .replace("\"texture\": \"tacz:gun/lod/glock_17\"", "\"texture\": \"xenowarriors:gun/lod/yuri_pistol\"")
                    .replace("\"tacz:gun/hud/glock_17\"", "\"xenowarriors:gun/hud/yuri_pistol\"")
                    .replace("\"tacz:gun/slot/glock_17\"", "\"xenowarriors:gun/slot/yuri_pistol\"");
            put(pack.resolve("assets/xenowarriors/display/guns/yuri_pistol_display.json"), display);
            Path tag = tacz.findResource(SRC + "data/tacz/tacz_tags/attachments/allow_attachments/glock_17.json");
            if (Files.exists(tag)) put(pack.resolve("data/xenowarriors/tacz_tags/attachments/allow_attachments/yuri_pistol.json"), read(tag));
            put(pack.resolve("assets/xenowarriors/lang/en_us.json"), "{\n  \"xenowarriors.gun.yuri_pistol.name\": \"Yuri's Pistol\",\n"
                    + "  \"xenowarriors.gun.yuri_pistol.desc\": \"Yuri Tenjo's green sidearm.\"\n}\n");
            for (String kind : new String[]{"uv", "lod", "hud", "slot"}) {
                Path from = tacz.findResource(SRC + "assets/tacz/textures/gun/" + kind + "/glock_17.png");
                if (!Files.exists(from)) continue;
                BufferedImage im;
                try (InputStream in = Files.newInputStream(from)) { im = ImageIO.read(in); }
                if (im == null) continue;
                Path to = pack.resolve("assets/xenowarriors/textures/gun/" + kind + "/yuri_pistol.png");
                Files.createDirectories(to.getParent());
                ImageIO.write(green(im), "png", to.toFile());
            }
            put(stamp, String.valueOf(VERSION));
            XenoWarriors.LOGGER.info("Yuri's pistol: gun pack written to {}", pack);
        } catch (Throwable t) {
            XenoWarriors.LOGGER.warn("Yuri's pistol: couldn't write its gun pack", t);
        }
    }

    /** The Glock's colours turned green: its shade kept (dark polymer: deep green; metal: lighter green-grey). */
    static BufferedImage green(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) for (int x = 0; x < src.getWidth(); x++) {
            int c = src.getRGB(x, y), a = c >>> 24, r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
            float l = (0.3F * r + 0.59F * g + 0.11F * b) / 255F;
            int nr = Math.round(255 * (0.05F + 0.35F * l)), ng = Math.round(255 * Math.min(1F, 0.22F + 0.85F * l)), nb = Math.round(255 * (0.06F + 0.32F * l));
            out.setRGB(x, y, a << 24 | nr << 16 | ng << 8 | nb);
        }
        return out;
    }

    private static String read(Path p) throws java.io.IOException { return Files.readString(p, StandardCharsets.UTF_8); }

    private static void put(Path p, String s) throws java.io.IOException {
        Files.createDirectories(p.getParent());
        Files.writeString(p, s, StandardCharsets.UTF_8);
    }
}
