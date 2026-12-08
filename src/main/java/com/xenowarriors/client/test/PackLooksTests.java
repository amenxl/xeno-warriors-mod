package com.xenowarriors.client.test;

import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.bot.PartyBots;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.client.compat.DmzForms;
import com.xenowarriors.client.compat.epicfight.EfBotBodies;
import com.xenowarriors.client.race.RaceLook;
import com.xenowarriors.client.render.CharacterDetailLayer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * (Pack test, focus "packlooks", pictures for the user) Every character in a line-up: Super Saiyan 1 / 3 / 4 and
 * Legendary, Buffed (tops off, muscle), each DragonMineZ race (Namekian, Majin, Frost Demon, Bio-Android, Glind, Saiyan
 * tail), and the new DragonMineZ-moment faces. Out of battle mode, then the races again on Epic Fight's body.
 */
final class PackLooksTests {
    private PackLooksTests() {}

    static final CharacterType[][] LINEUPS = {
            {CharacterType.MIKIKO, CharacterType.RHALIX, CharacterType.KYRIE, CharacterType.YURI, CharacterType.KAERU, CharacterType.KEITA},
            {CharacterType.SAM, CharacterType.MAX, CharacterType.LEXY, CharacterType.TECHNICA, CharacterType.LOGAN, CharacterType.GARRY},
            {CharacterType.ZANE, CharacterType.KILL, CharacterType.STEVIE, CharacterType.AIONI, CharacterType.ULTIMA}};

    private static void clear(net.minecraft.server.level.ServerPlayer p) {
        for (PartyBotEntity b : PartyBots.bots(p)) b.discard();
    }

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> { UiTest.character(CharacterType.MIKIKO); EfBotBodies.off = true; }, 40));
        l.add(new Step(null, () -> {                                                     // Super Saiyan 2 stands up more than Super Saiyan; each character's own SSJ2
            int ok = 0, n = 0; StringBuilder bad = new StringBuilder();
            java.util.Set<String> looks = new java.util.HashSet<>();
            for (CharacterType t : CharacterType.PLAYABLE) {
                var m = com.xenowarriors.client.render.DetailModel.load(t);
                if (m == null) continue;
                float[] up = m.ssjUprightForTest();
                if (up[0] == 0F && up[1] == 0F) continue;                               // (no styled hair)
                n++;
                if (up[1] > up[0] + 0.1F) ok++; else bad.append(t.getId()).append(String.format(" %.2f/%.2f ", up[0], up[1]));
                String look = com.xenowarriors.client.render.DetailModel.SSJ2_LOOKS.get(t.getId());
                if (look != null) looks.add(look);
            }
            PackTests.check("ssj hair: Super Saiyan 2 stands up more than Super Saiyan, for everyone", n > 5 && ok == n, ok + "/" + n + " " + bad);
            PackTests.check("ssj hair: each character's Super Saiyan 2 is their own", looks.size() >= n - 1, looks.size() + " looks for " + n);
            {
                com.xenowarriors.client.render.DetailModel ai = com.xenowarriors.client.render.DetailModel.load(CharacterType.AIONI), yu = com.xenowarriors.client.render.DetailModel.load(CharacterType.YURI),
                        ka = com.xenowarriors.client.render.DetailModel.load(CharacterType.KAITLYN), mx = com.xenowarriors.client.render.DetailModel.load(CharacterType.MAX);
                PackTests.check("ssj hair: everyone's head locks style (not Ai Oni's horns or Yuri's hair clip; all of Kate's two-tone hair)",
                        ai != null && yu != null && ka != null && mx != null && ai.headLocks > 0 && ai.headLeftOut > 0 && yu.headLeftOut > 0 && ka.headLocks > 0 && ka.headLeftOut == 0 && mx.ownHair(),
                        (ai == null ? "-" : ai.headLocks + "/" + ai.headLeftOut) + " " + (yu == null ? "-" : yu.headLocks + "/" + yu.headLeftOut) + " " + (ka == null ? "-" : ka.headLocks + "/" + ka.headLeftOut));
            }
            var tex = com.xenowarriors.XenoWarriors.id("textures/entity/character/max_details.png");
            PackTests.check("ssj gold: wings and tails get a gold copy of their texture", !com.xenowarriors.client.race.GoldTint.of(tex).equals(tex), "");
        }, 5));
        for (int li = 0; li < LINEUPS.length; li++) {
            CharacterType[] who = LINEUPS[li];
            int n = li;
            l.add(new Step(null, () -> PackTests.server(p -> {
                PackTests.arena(p); clear(p);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                for (int i = 0; i < who.length; i++) {
                    PartyBotEntity b = PartyBots.spawn(p, who[i], null);
                    if (b == null) continue;
                    b.setNoAi(true);
                    b.moveTo(p.getX() + (i - (who.length - 1) / 2.0) * 1.7, p.getY(), p.getZ() + 4.2, 180F, 0F);
                    b.setYHeadRot(180F); b.yBodyRot = 180F;
                }
                p.setYRot(0); p.setXRot(8);
            }), 60));
            l.add(new Step(null, () -> { mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(CameraType.FIRST_PERSON);
                if (mc.player != null) { mc.player.setYRot(0); mc.player.setXRot(8); } }, 10));
            String[][] forms = {{"base", ""}, {"ssj", "supersaiyan"}, {"ssj2", "supersaiyan2"}, {"ssj3", "supersaiyan3"}, {"ssj4", "supersaiyan4"},
                    {"lssj", "ssjfullpower"}, {"buffed", "buffed"}};
            for (String[] f : forms) {
                l.add(new Step(null, () -> { DmzForms.testForm = f[1]; RaceLook.testRace = ""; CharacterDetailLayer.testExpr = null; }, 12));
                l.add(new Step("looks_" + n + "_form_" + f[0], () -> {
                    if (!f[0].startsWith("ssj") || f[0].equals("ssj4")) return;
                    StringBuilder g = new StringBuilder();                                       // (Super Saiyan gold: who's gold, what drew it)
                    if (mc.level != null) for (var en : mc.level.entitiesForRendering()) if (en instanceof PartyBotEntity b) {
                        var a = com.xenowarriors.client.bot.BotAvatars.of(b);
                        g.append(b.character().getId()).append('=').append(a != null && com.xenowarriors.client.race.GoldTint.on(a)).append(' ');
                    }
                    int ef = net.minecraftforge.fml.ModList.get().isLoaded("epicfight") ? com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.wingDraws : -1;
                    PackTests.log("looks ssj gold " + f[0] + ": " + g + "| gold wing draws " + com.xenowarriors.client.render.CharacterDetailLayer.goldWingDraws
                            + ", EF wing draws " + ef + ", gold copies " + com.xenowarriors.client.race.GoldTint.made);
                    PackTests.log("looks ssj gold detail " + f[0] + ": " + com.xenowarriors.client.render.CharacterDetailLayer.GOLD_DEBUG);
                }, 3));
            }
            for (String r : new String[]{RaceLook.NAMEK, RaceLook.MAJIN, RaceLook.FROST, RaceLook.BIO, RaceLook.GLIND, RaceLook.SAIYAN}) {
                l.add(new Step(null, () -> { DmzForms.testForm = ""; RaceLook.testRace = r; CharacterDetailLayer.testExpr = null; }, 12));
                l.add(new Step("looks_" + n + "_race_" + r, () -> {
                    PackTests.log("looks race " + r + ": recoloured textures " + RaceLook.tinted + ", parts drawn " + RaceLook.partsDrawn);
                    if (n == 0 && mc.player != null) PackTests.check("looks: HUD portrait shows the face as a " + r, com.xenowarriors.client.HudPortrait.faceShown(mc.player, CharacterType.MIKIKO), r);
                }, 3));
            }
            for (String e : new String[]{"powerup", "beam", "strain", "meditate", "rhythm", "transform"}) {
                l.add(new Step(null, () -> { DmzForms.testForm = ""; RaceLook.testRace = ""; CharacterDetailLayer.testExpr = e; }, 8));
                l.add(new Step("looks_" + n + "_face_" + e, () -> {}, 3));
            }
            // the other races' forms on our characters (DragonMineZ would otherwise draw its own body)
            String[][] raceForms = {{RaceLook.MAJIN, "evil"}, {RaceLook.MAJIN, "kid"}, {RaceLook.FROST, "final"}, {RaceLook.FROST, "metal"},
                    {RaceLook.BIO, "perfect"}, {RaceLook.GLIND, "darkking"}, {RaceLook.SAIYAN, "supersaiyangodritual"}};
            for (String[] rf : raceForms) {
                l.add(new Step(null, () -> { DmzForms.testForm = rf[1]; RaceLook.testRace = rf[0]; CharacterDetailLayer.testExpr = null; }, 12));
                l.add(new Step("looks_" + n + "_raceform_" + rf[0] + "_" + rf[1], () -> PackTests.check("looks: " + rf[1] + " drawn on our characters, not DragonMineZ's",
                        mc.player != null && !DmzForms.dmzDraws(mc.player), rf[0] + " " + rf[1]), 3));
            }
            // a race and a form together
            l.add(new Step(null, () -> { DmzForms.testForm = "supersaiyan"; RaceLook.testRace = RaceLook.NAMEK; CharacterDetailLayer.testExpr = "powerup"; }, 12));
            l.add(new Step("looks_" + n + "_namek_ssj_powerup", () -> {}, 3));
            if (n == 0) {                                                       // on Epic Fight's body
                l.add(new Step(null, () -> { EfBotBodies.off = false; DmzForms.testForm = ""; CharacterDetailLayer.testExpr = null; }, 30));
                for (String r : new String[]{RaceLook.NAMEK, RaceLook.FROST, RaceLook.SAIYAN}) {
                    l.add(new Step(null, () -> RaceLook.testRace = r, 12));
                    l.add(new Step("looks_ef_race_" + r, () -> {}, 3));
                }
                l.add(new Step(null, () -> { RaceLook.testRace = ""; DmzForms.testForm = "buffed"; }, 12));
                l.add(new Step("looks_ef_buffed", () -> {}, 3));
                l.add(new Step(null, () -> EfBotBodies.off = true, 10));
            }
        }
        l.add(new Step(null, () -> {
            DmzForms.testForm = null; RaceLook.testRace = null; CharacterDetailLayer.testExpr = null; EfBotBodies.off = false;
            PackTests.check("looks: race skins recoloured and race parts drawn", RaceLook.tinted > 0 && RaceLook.partsDrawn > 0, "tinted " + RaceLook.tinted + " parts " + RaceLook.partsDrawn);
            PackTests.check("looks: their own hair recoloured for the forms", com.xenowarriors.client.race.FormHair.recoloured > 0, "hair sheets recoloured " + com.xenowarriors.client.race.FormHair.recoloured);
            PackTests.server(PackLooksTests::clear);
            mc.options.hideGui = false;
        }, 5));
    }

    /** (focus "packoutfits") Rhalix in each outfit, from the front: out of battle mode and in it. */
    static void outfits(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.RHALIX), 40));
        l.add(new Step(null, () -> PackTests.server(p -> { PackTests.arena(p); clear(p); p.setGameMode(net.minecraft.world.level.GameType.CREATIVE); p.setYRot(0); p.setXRot(10); }), 20));
        for (int battle = 0; battle < 3; battle++) {
            boolean ef = battle == 1, cel = battle == 2;
            l.add(new Step(null, () -> { com.xenowarriors.client.cel.Cel.force = cel; com.xenowarriors.client.cel.Cel.clear(); }, 2));
            l.add(new Step(null, () -> {
                mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                try { var pp = yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch(); if (pp != null) { if (ef) pp.toEpicFightMode(true); else pp.toVanillaMode(true); } } catch (Throwable ignored) {}
            }, 20));
            for (int o = 0; o < 4; o++) {
                int oo = o;
                l.add(new Step(null, () -> PackTests.server(p -> {
                    p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.outfit = oo);
                    com.xenowarriors.character.CharacterManager.syncToTrackingAndSelf(p);
                }), 20));
                l.add(new Step("outfits_rhalix_" + oo + (ef ? "_ef" : cel ? "_cel" : ""), () -> {}, 3));
            }
        }
        l.add(new Step(null, () -> { com.xenowarriors.client.cel.Cel.force = false; com.xenowarriors.client.cel.Cel.clear();
            PackTests.server(p -> p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.outfit = 0));
            mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.hideGui = false; }, 5));
    }

    /** (focus "packallmodels") Every character in every outfit, front and back, out of battle mode and in it. */
    static void allModels(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> { PackTests.arena(p); clear(p); p.setGameMode(net.minecraft.world.level.GameType.CREATIVE); p.setYRot(0); p.setXRot(10); }), 20));
        for (CharacterType t : CharacterType.PLAYABLE) {
            int outfits = Math.max(1, t.outfitKeys().length);
            l.add(new Step(null, () -> UiTest.character(t), 30));
            for (int o = 0; o < outfits; o++) {
                int oo = o;
                l.add(new Step(null, () -> PackTests.server(p -> {
                    p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.outfit = oo);
                    com.xenowarriors.character.CharacterManager.syncToTrackingAndSelf(p);
                }), 15));
                for (int battle = 0; battle < 2; battle++) {
                    boolean ef = battle == 1;
                    l.add(new Step(null, () -> {
                        mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                        try { var pp = yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch(); if (pp != null) { if (ef) pp.toEpicFightMode(true); else pp.toVanillaMode(true); } } catch (Throwable ignored) {}
                    }, 14));
                    l.add(new Step("models_" + t.getId() + "_" + oo + (ef ? "_ef" : "") + "_front", () -> {}, 2));
                    l.add(new Step(null, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK), 8));
                    l.add(new Step("models_" + t.getId() + "_" + oo + (ef ? "_ef" : "") + "_back", () -> {}, 2));
                }
            }
            l.add(new Step(null, () -> PackTests.server(p -> p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.outfit = 0)), 5));
        }
        l.add(new Step(null, () -> { mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.hideGui = false; }, 5));
    }

    /** (focus "packmotion") Every character mid-walk, mid-run and mid-attack in battle mode, from the front. */
    static void motion(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> { PackTests.arena(p); clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getAbilities().flying = false; p.onUpdateAbilities(); p.setYRot(0); p.setXRot(10); }), 20));
        for (CharacterType t : CharacterType.PLAYABLE) {
            String n = t.getId();
            l.add(new Step(null, () -> { UiTest.character(t); PackTests.server(p -> { PackTests.arena(p); p.getInventory().selected = 0; p.getInventory().setItem(0, net.minecraft.world.item.ItemStack.EMPTY); p.setYRot(0); }); }, 30));
            l.add(new Step(null, () -> {
                mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                try { var pp = yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch(); if (pp != null && !pp.isEpicFightMode()) pp.toEpicFightMode(true); } catch (Throwable ignored) {}
            }, 12));
            // (the test game's window has no keyboard focus, so pressing W did nothing: walk by swapping in an input that holds forward)
            double[] from = new double[3];
            l.add(new Step(null, () -> { from[0] = mc.player.getX(); from[2] = mc.player.getZ(); mc.player.input = new Forward(); }, 10));
            l.add(new Step("motion_" + n + "_walk", () -> PackTests.check("motion " + n + ": walks forward", mc.player.distanceToSqr(from[0], mc.player.getY(), from[2]) > 1,
                    String.format(java.util.Locale.ROOT, "moved %.2f", Math.sqrt(mc.player.distanceToSqr(from[0], mc.player.getY(), from[2])))), 2));
            for (int k = 0; k < 10; k++) l.add(new Step(null, () -> mc.player.setSprinting(true), 1));
            l.add(new Step("motion_" + n + "_run", () -> PackTests.check("motion " + n + ": runs", mc.player.isSprinting(), "sprinting " + mc.player.isSprinting()), 2));
            l.add(new Step(null, () -> { mc.player.setSprinting(false); mc.player.input = new net.minecraft.client.player.KeyboardInput(mc.options); }, 12));
            l.add(new Step(null, () -> net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey()), 4));
            l.add(new Step("motion_" + n + "_attack", () -> {}, 2));
            l.add(new Step(null, () -> net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey()), 6));
            l.add(new Step("motion_" + n + "_attack2", () -> {}, 10));
        }
        l.add(new Step(null, () -> { mc.options.keyUp.setDown(false); mc.options.keySprint.setDown(false); mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.hideGui = false; }, 5));
    }

    /** Holds forward every tick (stands in for the W key, which the unfocused test window never sees). */
    static final class Forward extends net.minecraft.client.player.Input {
        @Override public void tick(boolean slow, float factor) {
            up = true; down = false; left = false; right = false; jumping = false; shiftKeyDown = false;
            forwardImpulse = slow ? factor : 1F; leftImpulse = 0F;
        }
    }
}
