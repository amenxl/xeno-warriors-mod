package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.defense.Defense;
import com.xenowarriors.defense.DefenseItems;
import com.xenowarriors.defense.DefenseLevels;
import com.xenowarriors.defense.DefenseMaps;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Defense mode (focus "packdefense"): each of the five maps from above and from a gate (with the arrows), the menu,
 * statues / barricades / traps placed, a wave fought (frames for a GIF), each look of the crystal, and a level won:
 * the next one opens, your things come back.
 */
final class PackDefenseTests {
    private PackDefenseTests() {}

    private static final int[] CAM = {-1};

    /** The camera: an invisible armor stand put here, looking this way. */
    private static void cam(ServerPlayer p, double x, double y, double z, float yaw, float pitch) {
        var l = p.serverLevel();
        ArmorStand s = CAM[0] >= 0 && l.getEntity(CAM[0]) instanceof ArmorStand a ? a : null;
        if (s == null) {
            s = EntityType.ARMOR_STAND.create(l);
            if (s == null) return;
            s.setInvisible(true); s.setNoGravity(true); s.setInvulnerable(true);
            s.moveTo(x, y, z, yaw, pitch);
            l.addFreshEntity(s);
            CAM[0] = s.getId();
        }
        s.moveTo(x, y, z, yaw, pitch);
        s.setYHeadRot(yaw); s.setXRot(pitch);
    }

    private static Step look(Minecraft mc, int wait) {
        return new Step(null, () -> {
            mc.setScreen(null); mc.options.hideGui = true;
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            var c = mc.level == null ? null : mc.level.getEntity(CAM[0]);
            if (c != null) mc.setCameraEntity(c);
        }, wait);
    }

    private static Step back(Minecraft mc) { return new Step(null, () -> { mc.setCameraEntity(mc.player); mc.options.hideGui = false; }, 2); }

    /** yaw (Minecraft's) to look from (x, z) towards (tx, tz) */
    private static float yaw(double x, double z, double tx, double tz) { return (float) (Math.toDegrees(Math.atan2(tz - z, tx - x)) - 90.0); }

    static void build(Minecraft mc, List<Step> l) {
        final int[] n = new int[8];
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.MIKIKO);
            PackTests.arena(p); PackTests.clear(p);
            p.server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);            // (creative: every level opens, builds cost nothing)
            Defense.testBeaten(p, 0);
            PackTests.log("defense: maps " + DefenseMaps.MAPS.size() + " levels " + DefenseLevels.LEVELS);
        }), 20));

        // the menu
        l.add(new Step(null, () -> PackTests.client("defense menu", () -> { mc.setScreen(null); com.xenowarriors.client.defense.DefenseScreen.open(null); }), 30));
        l.add(new Step(null, () -> PackTests.client("defense menu again", () -> {        // (a DragonMineZ race picker for the test's fresh character can pop up over it first)
            if (!(mc.screen instanceof com.xenowarriors.client.defense.DefenseScreen)) com.xenowarriors.client.defense.DefenseScreen.open(null);
        }), 20));
        l.add(new Step("pack_defense_menu", () -> PackTests.check("defense: the menu opens and gets its state",
                mc.screen instanceof com.xenowarriors.client.defense.DefenseScreen && com.xenowarriors.client.defense.DefenseScreen.last != null,
                "screen " + mc.screen + " state " + com.xenowarriors.client.defense.DefenseScreen.last), 2));
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.defense.DefenseScreen s) s.select(15); }, 4));
        l.add(new Step("pack_defense_menu_15", () -> {}, 2));
        l.add(new Step(null, () -> mc.setScreen(null), 4));

        // every map: levels 16-20 (the most lanes each one opens), from above and from a gate
        for (int k = 0; k < 5; k++) {
            final int level = 16 + k;
            l.add(new Step(null, () -> PackTests.server(p -> {
                Defense.start(p, level);
                PackTests.check("defense: level " + level + " starts", Defense.in(p) && Defense.testCenter(p) != null, "in " + Defense.in(p) + " map " + Defense.testMap(p));
            }), 80));
            l.add(new Step(null, () -> PackTests.server(p -> {
                BlockPos c = Defense.testCenter(p);
                if (c != null) cam(p, c.getX() + 0.5, Defense.Y + 52, c.getZ() + 0.5, 0F, 90F);
            }), 5));
            l.add(look(mc, 40));
            l.add(new Step(String.format("pack_defense_map%d_above", k + 1), () -> {}, 2));
            // from behind the first gate, looking in along its lane (arrows running down it)
            l.add(new Step(null, () -> PackTests.server(p -> {
                BlockPos c = Defense.testCenter(p);
                if (c == null) return;
                DefenseMaps.Map m = DefenseLevels.map(level);
                DefenseMaps.P g = m.gate(0);
                double gx = c.getX() + 0.5 + g.x() * 1.12, gz = c.getZ() + 0.5 + g.z() * 1.12;
                cam(p, gx, Defense.Y + 9, gz, yaw(gx, gz, c.getX() + 0.5, c.getZ() + 0.5), 28F);
            }), 5));
            l.add(look(mc, 20));
            l.add(new Step(String.format("pack_defense_map%d_gate", k + 1), () -> {}, 3));
            l.add(new Step(String.format("pack_defense_map%d_gate_b", k + 1), () -> {}, 3));
            l.add(back(mc));
            if (k > 0) l.add(new Step(null, () -> PackTests.server(p -> Defense.leave(p, null)), 30));
            else buildAndFight(mc, l, n);
        }
        // a whole level won: level 1 (3 waves), the horn and every enemy gone, each wave
        l.add(new Step(null, () -> PackTests.server(p -> {
            Defense.testBeaten(p, 0);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getInventory().clearContent();
            ItemStack mark = new ItemStack(Items.DIAMOND, 7);
            mark.setHoverName(net.minecraft.network.chat.Component.literal("XW test diamonds"));
            p.getInventory().setItem(3, mark);
            n[4] = (int) Math.min(Integer.MAX_VALUE, com.xenowarriors.economy.Money.get(p));
            Defense.start(p, 2);                                                       // (locked: level 1 not beaten)
            n[5] = Defense.in(p) ? 1 : 0;
            if (Defense.in(p)) Defense.leave(p, null);
            Defense.start(p, 1);
            boolean kit = false, diamonds = false;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.is(DefenseItems.TOKEN.get())) kit = true;
                if (s.is(Items.DIAMOND)) diamonds = true;
            }
            PackTests.check("defense: a locked level doesn't start", n[5] == 0, "started " + n[5]);
            PackTests.check("defense: build time puts your things away and hands out the kit", Defense.in(p) && kit && !diamonds, "in " + Defense.in(p) + " kit " + kit + " diamonds " + diamonds);
        }), 60));
        for (int w = 1; w <= 3; w++) {
            final int wave = w;
            l.add(new Step(null, () -> PackTests.server(p -> {
                if (!Defense.in(p)) return;
                ItemStack horn = new ItemStack(DefenseItems.HORN.get());
                horn.use(p.serverLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
            }), 40));
            l.add(new Step(null, () -> PackTests.server(p -> {
                boolean diamonds = false;
                for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Items.DIAMOND)) diamonds = true;
                if (wave == 1) PackTests.check("defense: in the wave your own things are back", Defense.testPhase(p) == Defense.WAVE && diamonds, "phase " + Defense.testPhase(p) + " diamonds " + diamonds);
            }), 60));
            l.add(new Step(null, () -> PackTests.server(p -> Defense.testKillAll(p)), 25));
            l.add(new Step(null, () -> PackTests.server(p -> PackTests.log("defense: after wave " + wave + " phase " + Defense.testPhase(p) + " wave " + Defense.testWave(p) + " in " + Defense.in(p))), 2));
        }
        l.add(new Step(null, () -> {}, 230));                                          // (the run ends 10s after the win)
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean diamonds = false;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (s.is(Items.DIAMOND) && s.getCount() == 7) diamonds = true; }
            boolean kitLeft = false;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (DefenseItems.is(p.getInventory().getItem(i))) kitLeft = true;
            PackTests.check("defense: level 1 won opens level 2", Defense.beaten(p) >= 1, "beaten " + Defense.beaten(p) + " levelsWon " + Defense.levelsWon);
            PackTests.check("defense: back out, your things back, no kit left", !Defense.in(p) && !Defense.is(p.level()) && diamonds && !kitLeft,
                    "in " + Defense.in(p) + " dim " + p.level().dimension().location() + " diamonds " + diamonds + " kit " + kitLeft);
            PackTests.check("defense: the win paid Money", com.xenowarriors.economy.Money.get(p) > n[4], n[4] + " -> " + com.xenowarriors.economy.Money.get(p));
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        }), 5));
    }

    /** On the first map: statues, a barricade, traps; a wave fought (frames); the crystal's looks. */
    private static void buildAndFight(Minecraft mc, List<Step> l, int[] n) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            BlockPos c = Defense.testCenter(p);
            if (c == null) return;
            DefenseMaps.Map m = DefenseLevels.map(16);
            // statues: by the lanes, a few cells in from the crystal
            List<ItemStack> tokens = new ArrayList<>();
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(DefenseItems.TOKEN.get())) tokens.add(p.getInventory().getItem(i));
            int placed = 0;
            for (int lane = 0; lane < Math.min(4, m.gates()) && placed < tokens.size(); lane++) {
                DefenseMaps.P g = m.gate(lane);
                double len = Math.hypot(g.x(), g.z());
                double ux = g.x() / len, uz = g.z() / len;
                for (int side = -1; side <= 1; side += 2) {
                    if (placed >= tokens.size() || placed >= 6) break;
                    int x = (int) Math.round(ux * 8 - uz * 4 * side), z = (int) Math.round(uz * 8 + ux * 4 * side);
                    BlockPos at = open(m, c, x, z);
                    if (at == null) continue;
                    int before = Defense.testStatues(p);
                    Defense.place(p, DefenseItems.Kind.STATUE, at, tokens.get(placed), Direction.NORTH);
                    if (Defense.testStatues(p) > before) placed++;
                    else PackTests.log("defense: statue not placed at " + x + "," + z);
                }
                // a barricade across the lane, traps before it
                BlockPos wall = open(m, c, (int) Math.round(ux * 13), (int) Math.round(uz * 13));
                Direction face = Math.abs(ux) > Math.abs(uz) ? (ux > 0 ? Direction.EAST : Direction.WEST) : (uz > 0 ? Direction.SOUTH : Direction.NORTH);
                if (wall != null && lane < 2) Defense.place(p, DefenseItems.Kind.BARRICADE, wall, new ItemStack(DefenseItems.BARRICADE.get(), 4), face);
                DefenseItems.Kind[] kinds = {DefenseItems.Kind.SPIKE, DefenseItems.Kind.FIRE, DefenseItems.Kind.FROST};
                for (int t = 0; t < 3; t++) {
                    BlockPos trap = open(m, c, (int) Math.round(ux * (17 + t * 2)), (int) Math.round(uz * (17 + t * 2)));
                    if (trap != null) Defense.place(p, kinds[t], trap, new ItemStack(DefenseItems.SPIKE_TRAP.get(), 4), face);
                }
            }
            n[0] = placed;
            PackTests.check("defense: statues placed (tokens for your characters)", placed >= 2 && Defense.testStatues(p) == placed, "tokens " + tokens.size() + " placed " + placed);
            PackTests.check("defense: nothing breaks the arena (ki attacks blew holes in it)", !com.xenowarriors.modes.ModeRules.canGrief(p.serverLevel()), "");
            PackTests.check("defense: every character has a Statue Token or can be reached by changing one", Defense.testTokens(p), "");
            PackTests.check("defense: barricades and traps built", Defense.testBuilt(p) >= 6, "built " + Defense.testBuilt(p));
            // the picture: from high behind the crystal, over the statues
            DefenseMaps.P g = m.gate(0);
            double len = Math.hypot(g.x(), g.z());
            double cx = c.getX() + 0.5 - g.x() / len * 6, cz = c.getZ() + 0.5 - g.z() / len * 6;
            cam(p, cx, Defense.Y + 14, cz, yaw(cx, cz, c.getX() + 0.5 + g.x() * 0.6, c.getZ() + 0.5 + g.z() * 0.6), 35F);
        }), 30));
        l.add(look(mc, 25));
        l.add(new Step("pack_defense_built", () -> PackTests.check("defense: statues look like stone on the client",
                mc.level != null && mc.level.getEntitiesOfClass(com.xenowarriors.bot.PartyBotEntity.class, mc.player.getBoundingBox().inflate(80), b -> b.statue()).size() >= 2,
                "client statues " + (mc.level == null ? 0 : mc.level.getEntitiesOfClass(com.xenowarriors.bot.PartyBotEntity.class, mc.player.getBoundingBox().inflate(80), b -> b.statue()).size())), 2));
        // a statue up close (stone)
        l.add(new Step(null, () -> PackTests.server(p -> {
            var st = p.serverLevel().getEntitiesOfClass(com.xenowarriors.bot.PartyBotEntity.class, p.getBoundingBox().inflate(80), bb -> bb.statue());
            if (st.isEmpty()) return;
            var b0 = st.get(0);
            float yr = b0.getYRot();
            double cx = b0.getX() - Math.sin(Math.toRadians(yr)) * 3.2, cz = b0.getZ() + Math.cos(Math.toRadians(yr)) * 3.2;
            cam(p, cx, b0.getY() + 1.6, cz, yaw(cx, cz, b0.getX(), b0.getZ()), 8F);
        }), 10));
        l.add(look(mc, 15));
        l.add(new Step("pack_defense_statue", () -> PackTests.check("defense: statues drawn in stone", com.xenowarriors.client.defense.StatueRender.drawn > 0, "drawn " + com.xenowarriors.client.defense.StatueRender.drawn), 2));
        // the wave
        l.add(new Step(null, () -> PackTests.server(p -> {
            n[1] = Defense.enemiesSpawned; n[2] = Defense.shots; n[3] = Defense.trapsHit;
            Defense.ready(p);
        }), 40));
        for (int f = 0; f < 70; f++) l.add(new Step(String.format("defgif_%03d", f), () -> {}, 4));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("defense: the wave started and enemies came out of the gates", Defense.testPhase(p) == Defense.WAVE && Defense.enemiesSpawned > n[1],
                    "phase " + Defense.testPhase(p) + " spawned " + (Defense.enemiesSpawned - n[1]) + " left " + Defense.testEnemies(p));
            PackTests.log("defense: shots " + (Defense.shots - n[2]) + " skills " + Defense.skillsUsed + " traps " + (Defense.trapsHit - n[3]) + " barricade hits " + Defense.barricadeHits + " crystal " + Defense.testCrystal(p));
        }), 2));
        l.add(new Step(null, () -> {}, 200));
        l.add(new Step("pack_defense_wave_late", () -> PackTests.server(p -> {
            PackTests.check("defense: statues fight (blasts at enemies)", Defense.shots > n[2], "shots " + (Defense.shots - n[2]) + " skills " + Defense.skillsUsed);
            PackTests.check("defense: traps hit enemies", Defense.trapsHit > n[3], "trap hits " + (Defense.trapsHit - n[3]));
            PackTests.log("defense: crystal " + Defense.testCrystal(p) + " barricade hits " + Defense.barricadeHits + " enemies left " + Defense.testEnemies(p));
        }), 2));
        l.add(new Step(null, () -> PackTests.server(p -> Defense.testKillAll(p)), 30));
        l.add(new Step(null, () -> PackTests.server(p -> PackTests.check("defense: wave cleared, back to build time for wave 2",
                Defense.testPhase(p) == Defense.BUILD && Defense.testWave(p) == 2, "phase " + Defense.testPhase(p) + " wave " + Defense.testWave(p))), 3));
        // the crystal's looks
        for (int k = 0; k < Defense.LOOKS.length; k++) {
            final int i = k;
            l.add(new Step(null, () -> PackTests.server(p -> {
                BlockPos c = Defense.testCenter(p);
                if (c == null) return;
                if (i > 0) Defense.cycleLook(p);
                cam(p, c.getX() + 0.5, Defense.Y + 4.5, c.getZ() + 9.5, 180F, 12F);
                PackTests.log("defense: look " + Defense.look(p));
            }), 25));
            l.add(new Step(String.format("pack_defense_look%d", k), () -> {}, 2));
        }
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean kk = net.minecraftforge.fml.ModList.get().isLoaded("kingdomkeys"), dmz = net.minecraftforge.fml.ModList.get().isLoaded("dragonminez");
            PackTests.check("defense: the crystal's looks cycle (Heart with KK, Shenron / Dragon Balls with DMZ)", !kk || !dmz || Defense.lookAvailable("heart") && Defense.lookAvailable("shenron"), "kk " + kk + " dmz " + dmz);
            while (!Defense.look(p).equals("crystal")) Defense.cycleLook(p);
        }), 3));
        l.add(back(mc));
        l.add(new Step(null, () -> PackTests.server(p -> Defense.leave(p, null)), 30));
    }

    /** An open floor cell at or near (x, z) from the crystal (as the block clicked), or null. */
    private static BlockPos open(DefenseMaps.Map m, BlockPos c, int x, int z) {
        for (int r = 0; r <= 3; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    int gx = x + dx, gz = z + dz;
                    if (Math.abs(gx) > DefenseMaps.R || Math.abs(gz) > DefenseMaps.R || gx * gx + gz * gz <= 9) continue;
                    if (m.open[gx + DefenseMaps.R][gz + DefenseMaps.R]) return new BlockPos(c.getX() + gx, Defense.Y, c.getZ() + gz);
                }
        return null;
    }
}
