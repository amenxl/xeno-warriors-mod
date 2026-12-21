package com.xenowarriors.client.test;

import com.xenowarriors.client.UiTest.Step;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** (focus "packdec21") Vein Miner on our ores and Kingdom Keys', and the made Distortions' new faces and eyes (pictures). */
final class PackDec21Tests {
    private PackDec21Tests() {}

    static void build(Minecraft mc, List<Step> l) {
        final int[] n = new int[4];
        // Vein Miner: a vein of Karma Crystal Ore and one of Kingdom Keys' Blazing Ore, mined with an iron pickaxe
        for (String id : new String[]{"xenowarriors:karma_crystal_ore", "kingdomkeys:blazing_ore"}) {
            l.add(new Step(null, () -> PackTests.server(p -> {
                PackTests.arena(p); PackTests.clear(p);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                Block b = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation(id));
                if (b == null || b == net.minecraft.world.level.block.Blocks.AIR) { PackTests.log("dec21: no block " + id); n[0] = -1; return; }
                BlockPos o = p.blockPosition().offset(3, 0, 0);
                BlockPos[] vein = {o, o.above(), o.east(), o.east().above(), o.north()};
                for (BlockPos v : vein) p.serverLevel().setBlock(v, b.defaultBlockState(), 3);
                p.getInventory().setItem(0, new ItemStack(Items.IRON_PICKAXE)); p.getInventory().selected = 0;
                n[1] = com.xenowarriors.compat.VeinMinerOres.extra;
                p.gameMode.destroyBlock(o);
                int left = 0;
                for (BlockPos v : vein) if (p.serverLevel().getBlockState(v).is(b)) left++;
                PackTests.check("dec21: Vein Miner takes the whole vein of " + id, left == 0 && com.xenowarriors.compat.VeinMinerOres.extra - n[1] == 4,
                        "left " + left + " extra " + (com.xenowarriors.compat.VeinMinerOres.extra - n[1]) + " (veinminer loaded " + net.minecraftforge.fml.ModList.get().isLoaded("mr_veinminer") + ")");
            }), 20));
        }
        l.add(new Step(null, () -> PackTests.server(p -> p.setGameMode(net.minecraft.world.level.GameType.CREATIVE)), 3));
        // Distortion faces: every eye with a few faces and moods painted; the look screen with some of them
        l.add(new Step(null, () -> PackTests.client("dec21 faces", () -> {
            int before = com.xenowarriors.client.distortion.DistortionFaces.painted, fails = 0;
            for (String eye : com.xenowarriors.you.YouSlot.EYES)
                for (String mood : new String[]{"normal", "shut", "hurt", "fierce", "happy"}) {
                    var s = new com.xenowarriors.you.YouSlot(); s.race = com.xenowarriors.character.Race.DISTORTION; s.deye = eye; s.dface = "grin";
                    try { if (com.xenowarriors.client.distortion.DistortionFaces.textures(s, mood)[0] == null) fails++; } catch (Throwable t) { fails++; PackTests.log("dec21: face " + eye + "/" + mood + " threw " + t); }
                }
            PackTests.check("dec21: every Distortion eye paints in every mood", fails == 0 && com.xenowarriors.client.distortion.DistortionFaces.painted - before == com.xenowarriors.you.YouSlot.EYES.length * 5,
                    "fails " + fails + " painted " + (com.xenowarriors.client.distortion.DistortionFaces.painted - before));
        }), 5));
        String[][] shots = {{"hollow", "none"}, {"void", "fangs"}, {"slit", "grin"}, {"char:kill", "plain"}, {"char:kyrie", "smirk"}, {"char:mikiko", "cracked"}, {"one_eye", "stitched"}, {"char:aioni", "weeping"}};
        for (String[] sh : shots) {
            l.add(new Step(null, () -> PackTests.client("dec21 look " + sh[0], () -> {
                var s = new com.xenowarriors.you.YouSlot(); s.race = com.xenowarriors.character.Race.DISTORTION; s.deye = sh[0]; s.dface = sh[1];
                mc.setScreen(new com.xenowarriors.client.distortion.DistortionLookScreen(s, null, x -> {}));
            }), 20));
            l.add(new Step("dec21_dlook_" + sh[0].replace("char:", "c_") + "_" + sh[1], () -> PackTests.check("dec21: look screen with eyes " + sh[0],
                    mc.screen instanceof com.xenowarriors.client.distortion.DistortionLookScreen, "screen " + mc.screen), 2));
        }
        l.add(new Step(null, () -> PackTests.check("dec21: Distortion faces drawn on the model", com.xenowarriors.client.distortion.DistortionFaces.drawn > 0, "drawn " + com.xenowarriors.client.distortion.DistortionFaces.drawn), 2));
        l.add(new Step(null, () -> mc.setScreen(null), 3));
    }
}
