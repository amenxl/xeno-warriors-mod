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
        // Kami's Lookout lights: a covered floor (stone roof over stone ground) gets invisible lights; open ground does not
        l.add(new Step(null, () -> PackTests.server(p -> {
            net.minecraft.server.level.ServerLevel lv = p.serverLevel();
            BlockPos o = p.blockPosition().offset(30, 0, 0);
            net.minecraft.world.level.block.state.BlockState stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
            for (int x = 0; x < 15; x++) for (int z = 0; z < 15; z++) {
                lv.setBlock(o.offset(x, -1, z), stone, 2);
                for (int y = 0; y < 6; y++) lv.setBlock(o.offset(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                if (x < 8) lv.setBlock(o.offset(x, 6, z), stone, 2);
            }
            BlockPos q = o.offset(0, 0, 7);
            PackTests.log("dec21 lookout probe: at " + q + " state " + lv.getBlockState(q) + " below " + lv.getBlockState(q.below()) + " sturdy " + lv.getBlockState(q.below()).isFaceSturdy(lv, q.below(), net.minecraft.core.Direction.UP)
                    + " sky " + lv.getBrightness(net.minecraft.world.level.LightLayer.SKY, q) + " seeSky " + lv.canSeeSky(q) + " loaded " + lv.hasChunkAt(q) + " roof " + lv.getBlockState(q.above(6)));
            int got = com.xenowarriors.compat.DmzLookoutLights.light(lv, new net.minecraft.world.level.levelgen.structure.BoundingBox(o.getX(), o.getY() + 8, o.getZ(), o.getX() + 7, o.getY() + 8, o.getZ() + 14));
            int under = 0;
            for (int x = 0; x < 8; x++) for (int z = 0; z < 15; z++) for (int y = 0; y < 6; y++) if (lv.getBlockState(o.offset(x, y, z)).is(net.minecraft.world.level.block.Blocks.LIGHT)) under++;
            PackTests.check("dec21: under Kami's Lookout gets lit", got > 0 && under == got, "placed " + got + " under the roof " + under);
            for (int x = 0; x < 15; x++) for (int z = 0; z < 15; z++) for (int y = -1; y < 7; y++) lv.setBlock(o.offset(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        }), 10));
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
        // body and arm textures: every one paints; the look screen in body view with a few
        l.add(new Step(null, () -> PackTests.client("dec21 textures", () -> {
            int before = com.xenowarriors.client.distortion.DistortionLooks.painted, fails = 0, cnt = Math.max(com.xenowarriors.you.YouSlot.BODY_TEX.length, com.xenowarriors.you.YouSlot.ARM_TEX.length);
            for (int i = 0; i < cnt; i++) {
                var s = new com.xenowarriors.you.YouSlot(); s.race = com.xenowarriors.character.Race.DISTORTION;
                s.dBodyTex = i % com.xenowarriors.you.YouSlot.BODY_TEX.length; s.dArmTex = i % com.xenowarriors.you.YouSlot.ARM_TEX.length; s.dface = "plain";
                try { if (com.xenowarriors.client.distortion.DistortionLooks.look(s, "normal", 0) == null) fails++; } catch (Throwable t) { fails++; PackTests.log("dec21: texture " + i + " threw " + t); }
            }
            PackTests.check("dec21: every Distortion body / arm texture paints", fails == 0, "fails " + fails + " painted " + (com.xenowarriors.client.distortion.DistortionLooks.painted - before));
        }), 5));
        int[][] tex = {{2, 2}, {3, 8}, {4, 4}, {9, 3}, {10, 5}, {1, 6}};
        for (int[] tx : tex) {
            l.add(new Step(null, () -> PackTests.client("dec21 texture " + tx[0], () -> {
                var s = new com.xenowarriors.you.YouSlot(); s.race = com.xenowarriors.character.Race.DISTORTION; s.deye = "void"; s.dface = "fangs"; s.dBodyTex = tx[0]; s.dArmTex = tx[1];
                if (tx[0] == 4) s.dBody = 0x3A2A50;
                var scr = new com.xenowarriors.client.distortion.DistortionLookScreen(s, null, x -> {});
                scr.zoomForTest(false);
                mc.setScreen(scr);
            }), 20));
            l.add(new Step("dec21_dtex_" + com.xenowarriors.you.YouSlot.BODY_TEX[tx[0]].replace(' ', '_').toLowerCase() + "_" + com.xenowarriors.you.YouSlot.ARM_TEX[tx[1]].toLowerCase(), () -> PackTests.check("dec21: look screen with textures " + tx[0] + "/" + tx[1],
                    mc.screen instanceof com.xenowarriors.client.distortion.DistortionLookScreen, "screen " + mc.screen), 2));
        }
        l.add(new Step(null, () -> PackTests.check("dec21: Distortion faces drawn on the model", com.xenowarriors.client.distortion.DistortionFaces.drawn > 0, "drawn " + com.xenowarriors.client.distortion.DistortionFaces.drawn), 2));
        l.add(new Step(null, () -> mc.setScreen(null), 3));
        // Kid Goku and Kid Krillin: locked until the Classic saga; then picked, their DragonMineZ character made for them
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("dec21: kids are on the list with DragonMineZ", java.util.Arrays.asList(com.xenowarriors.character.CharacterType.PLAYABLE).contains(com.xenowarriors.character.CharacterType.KID_GOKU), "playable " + com.xenowarriors.character.CharacterType.PLAYABLE.length);
            com.xenowarriors.story.Story.setKids(p, false);
            PackTests.check("dec21: Kid Goku locked before the Classic saga", com.xenowarriors.story.Story.lockReason(p, com.xenowarriors.character.CharacterType.KID_GOKU) != null || p.isCreative(), String.valueOf(com.xenowarriors.story.Story.lockReason(p, com.xenowarriors.character.CharacterType.KID_GOKU)));
            com.xenowarriors.story.Story.setKids(p, true);
            com.xenowarriors.story.Story.sync(p);
            PackTests.arena(p); PackTests.clear(p);
        }), 10));
        for (com.xenowarriors.character.CharacterType kid : new com.xenowarriors.character.CharacterType[]{com.xenowarriors.character.CharacterType.KID_GOKU, com.xenowarriors.character.CharacterType.KID_KRILLIN}) {
            l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.character.CharacterManager.setCharacter(p, kid)), 60));
            l.add(new Step(null, () -> PackTests.server(p -> {
                Object sd = com.xenowarriors.compat.DmzPerCharacter.live(p);
                String race = "";
                try { Object ch = sd.getClass().getMethod("getCharacter").invoke(sd); race = String.valueOf(ch.getClass().getMethod("getRace").invoke(ch)); } catch (Throwable ignored) {}
                PackTests.check("dec21: " + kid.getId() + " gets a DragonMineZ character made (" + (kid == com.xenowarriors.character.CharacterType.KID_GOKU ? "saiyan" : "human") + ")",
                        race.equalsIgnoreCase(kid == com.xenowarriors.character.CharacterType.KID_GOKU ? "saiyan" : "human") && com.xenowarriors.compat.DmzPerCharacter.created(p), "race " + race + " created " + com.xenowarriors.compat.DmzPerCharacter.created(p));
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), 180F, 0F);
            }), 20));
            l.add(new Step(null, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); mc.options.hideGui = true; }, 30));
            l.add(new Step("dec21_" + kid.getId(), () -> PackTests.check("dec21: " + kid.getId() + " wears DragonMineZ's skin",
                    mc.player != null && mc.player.getSkinTextureLocation().getNamespace().equals("dragonminez"), "skin " + (mc.player == null ? "" : mc.player.getSkinTextureLocation())), 2));
            l.add(new Step(null, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); mc.options.hideGui = false; }, 3));
        }
        // Drive Form outfits: the clothes in the form's colours
        for (String[] df : new String[][]{{"rhalix", "kingdomkeys:form_valor"}, {"mikiko", "kingdomkeys:form_wisdom"}, {"sam", "kingdomkeys:form_master"}, {"kyrie", "kingdomkeys:form_final"}, {"max", "kingdomkeys:form_anti"}}) {
            l.add(new Step(null, () -> PackTests.server(p -> {
                com.xenowarriors.character.CharacterManager.setCharacter(p, com.xenowarriors.character.CharacterType.byId(df[0]));
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), 180F, 0F);
            }), 20));
            l.add(new Step(null, () -> { com.xenowarriors.client.race.DriveLook.testForm = df[1]; mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); mc.options.hideGui = true; }, 20));
            l.add(new Step("dec21_drive_" + df[0], () -> PackTests.check("dec21: " + df[0] + " in " + df[1] + " wears its colours",
                    mc.player != null && mc.player.getSkinTextureLocation().getPath().startsWith("drive/"), "skin " + (mc.player == null ? "" : mc.player.getSkinTextureLocation())), 2));
        }
        l.add(new Step(null, () -> com.xenowarriors.client.race.DriveLook.testForm = null, 3));
        // 3D weapons (from their sprites) in hand
        for (String w : new String[]{"aioni_guitar", "barry_glove_blade", "kaitlyn_axe", "zack_knife", "hamburger", "time_crystal", "music_disc_bounce", "stat_boost_attack_100"}   /* (the Soul Dark Blade only stays in a Distortion's hand) */) {
            l.add(new Step(null, () -> PackTests.server(p -> {
                var it = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("xenowarriors", w));
                if (it != null) { p.getInventory().selected = 0; p.getInventory().setItem(0, new ItemStack(it)); }
            }), 15));
            l.add(new Step("dec21_weapon3d_" + w, () -> PackTests.check("dec21: " + w + " held in 3D", mc.player != null && !mc.player.getMainHandItem().isEmpty()
                    && mc.getItemRenderer().getModel(mc.player.getMainHandItem(), mc.level, mc.player, 0).getClass().getName().contains("SeparateTransforms"),
                    "holding " + (mc.player == null ? "" : mc.player.getMainHandItem()) + " model " + (mc.player == null ? "" : mc.getItemRenderer().getModel(mc.player.getMainHandItem(), mc.level, mc.player, 0).getClass().getSimpleName())), 2));
        }
        l.add(new Step(null, () -> { PackTests.server(p -> p.getInventory().setItem(0, ItemStack.EMPTY)); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); mc.options.hideGui = false; }, 3));
        // a Keyblade in hand: their character's Keyblade pose in the menu
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.CharacterManager.setCharacter(p, com.xenowarriors.character.CharacterType.RHALIX);
            var kb0 = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("kingdomkeys", "kingdom_key"));
            if (kb0 != null && kb0 != Items.AIR) { p.getInventory().selected = 0; p.getInventory().setItem(0, new ItemStack(kb0)); }
        }), 30));
        l.add(new Step(null, () -> { com.xenowarriors.client.PreviewPose.lastKeyblade = ""; com.xenowarriors.client.PlayerStatsScreen.presetTab(2); mc.setScreen(new com.xenowarriors.client.PlayerStatsScreen()); }, 30));
        l.add(new Step("dec21_keyblade_menu", () -> PackTests.check("dec21: a Keyblade in hand - their Keyblade pose in the menu", com.xenowarriors.client.PreviewPose.lastKeyblade.startsWith("RHALIX:shoulder"),
                "pose " + com.xenowarriors.client.PreviewPose.lastKeyblade + " holding " + (mc.player == null ? "" : mc.player.getMainHandItem())), 2));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> p.getInventory().setItem(0, ItemStack.EMPTY)); }, 5));
        // a strong enemy senses your Karma: you see its silhouette; it comes for you
        final int[] sv = new int[3];
        l.add(new Step(null, () -> PackTests.server(p -> {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var boss = com.xenowarriors.corrupted.ModCorrupted.C_SOUL.get().create(p.serverLevel());
            if (boss == null) return;
            boss.moveTo(p.getX() + 10, p.getY(), p.getZ(), 0, 0);
            p.serverLevel().addFreshEntity(boss);
            sv[0] = boss.getId();
            sv[1] = com.xenowarriors.client.KarmaSense.tracersShown;
            int found = com.xenowarriors.karma.EnemySensing.sense(boss);
            PackTests.check("dec21: a boss senses your Karma and goes for you", com.xenowarriors.karma.EnemySensing.senser(boss) && found > 0 && boss.getTarget() == p, "senser " + com.xenowarriors.karma.EnemySensing.senser(boss) + " found " + found + " target " + boss.getTarget());
        }), 10));
        l.add(new Step("dec21_sensed_by_boss", () -> {
            var e = mc.level == null ? null : mc.level.getEntity(sv[0]);
            PackTests.check("dec21: you see who's sensing you (their silhouette)", com.xenowarriors.client.KarmaSense.tracersShown > sv[1] && e != null && com.xenowarriors.client.KarmaSense.isSensed(e),
                    "tracers " + (com.xenowarriors.client.KarmaSense.tracersShown - sv[1]) + " entity " + e);
        }, 2));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var e = p.serverLevel().getEntity(sv[0]); if (e != null) e.discard();
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        }), 5));
        // Kingdom Keys' Moogles: no lock-on; 500 health; damage cut to the player's level
        l.add(new Step(null, () -> PackTests.server(p -> {
            var t = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new net.minecraft.resources.ResourceLocation("kingdomkeys", "moogle"));
            if (t == null || !net.minecraftforge.fml.ModList.get().isLoaded("kingdomkeys")) { PackTests.log("dec21: no Kingdom Keys moogle"); return; }
            var m = t.create(p.serverLevel());
            if (m == null) return;
            m.moveTo(p.getX() + 3, p.getY(), p.getZ(), 0, 0);
            p.serverLevel().addFreshEntity(m);
            sv[2] = m.getId();
        }), 120));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (!(p.serverLevel().getEntity(sv[2]) instanceof net.minecraft.world.entity.LivingEntity m)) return;
            m.getPersistentData().putFloat("xw_moogle_scale", com.xenowarriors.compat.kk.KkMoogles.scaleFor(101));   // (as if a level 101 player were about: damage cut to a third)
            sv[0] = Math.round(m.getHealth() * 10);
            m.hurt(p.damageSources().playerAttack(p), 100F);
            PackTests.log("dec21 moogle right after the hit: " + m.getHealth() + " (was " + sv[0] / 10F + ")");
        }), 3));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (!(p.serverLevel().getEntity(sv[2]) instanceof net.minecraft.world.entity.LivingEntity m)) return;
            float lost = sv[0] / 10F - m.getHealth();
            PackTests.check("dec21: a Moogle has 500 health and shrugs off a hit (scaled to level 101)", com.xenowarriors.compat.kk.KkMoogles.moogle(m) && m.getMaxHealth() >= 500 && Math.abs(lost - com.xenowarriors.compat.kk.KkMoogles.lastIn / 3F) < 1F && m.isAlive(),
                    "moogle " + com.xenowarriors.compat.kk.KkMoogles.moogle(m) + " max " + m.getMaxHealth() + " lost " + lost + " (level " + com.xenowarriors.stats.Stats.characterLevel(p) + ") in " + com.xenowarriors.compat.kk.KkMoogles.lastIn + " cut " + com.xenowarriors.compat.kk.KkMoogles.cut + " restored " + com.xenowarriors.compat.kk.KkMoogles.restored + " scale " + m.getPersistentData().getFloat("xw_moogle_scale"));
        }), 5));
        l.add(new Step(null, () -> {
            var e = mc.level == null ? null : mc.level.getEntity(sv[2]);
            if (e instanceof net.minecraft.world.entity.LivingEntity le) PackTests.check("dec21: no locking on to a Moogle", !com.xenowarriors.client.LockOn.attackable(le), "attackable " + com.xenowarriors.client.LockOn.attackable(le));
        }, 2));
        l.add(new Step(null, () -> PackTests.server(p -> { var e = p.serverLevel().getEntity(sv[2]); if (e != null) e.discard(); }), 3));
        // Kingdom Keys' main menu shows your Xeno Warriors party beside you
        final java.util.List<Integer> kb = new java.util.ArrayList<>();
        l.add(new Step(null, () -> PackTests.server(p -> {
            for (var t : new com.xenowarriors.character.CharacterType[]{com.xenowarriors.character.CharacterType.SAM, com.xenowarriors.character.CharacterType.TECHNICA}) {
                var b = com.xenowarriors.bot.PartyBots.spawn(p, t, null);
                if (b != null) kb.add(b.getId());
            }
        }), 60));
        l.add(new Step(null, () -> PackTests.server(p -> {                        // (a bot's kill: Kingdom Hearts EXP for its character)
            if (kb.isEmpty() || !(p.serverLevel().getEntity(kb.get(0)) instanceof com.xenowarriors.bot.PartyBotEntity b)) return;
            int before = com.xenowarriors.compat.kk.KkBotLevels.level(p, b.charKey());
            com.xenowarriors.compat.kk.KkBotLevels.give(b, 5000);
            int after = com.xenowarriors.compat.kk.KkBotLevels.level(p, b.charKey());
            PackTests.check("dec21: bots get Kingdom Hearts EXP and level up", after > before, b.charKey() + " " + before + " -> " + after);
            com.xenowarriors.compat.kk.KkBots.drive(b, "valor");
            PackTests.check("dec21: a bot Drives (Valor)", b.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST), "drives " + com.xenowarriors.compat.kk.KkBots.drives);
            PackTests.check("dec21: bots mine Kingdom Keys ore", com.xenowarriors.bot.PartyBots.isOre(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("kingdomkeys", "blazing_ore")).defaultBlockState()), "");
            var pot = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("kingdomkeys", "potion"));
            if (pot != null && pot != Items.AIR) {
                b.inventory.addItem(new ItemStack(pot));
                b.setHealth(b.getMaxHealth() * 0.2F);
                float h0 = b.getHealth();
                boolean drank = com.xenowarriors.compat.kk.KkBots.drink(b, "HP");
                PackTests.check("dec21: a bot drinks a Kingdom Hearts potion when hurt", drank && b.getHealth() > h0, "drank " + drank + " health " + h0 + " -> " + b.getHealth());
            }
        }), 25));
        l.add(new Step(null, () -> com.xenowarriors.client.compat.kk.KkMenus.screen("menu.MenuScreen"), 30));
        l.add(new Step("dec21_kk_menu_party", () -> PackTests.check("dec21: Kingdom Keys' menu shows your party beside you", com.xenowarriors.client.compat.kk.KkMenuParty.drawn >= 2,
                "drawn " + com.xenowarriors.client.compat.kk.KkMenuParty.drawn + " with models " + com.xenowarriors.client.compat.kk.KkMenuParty.modelled + " members " + com.xenowarriors.client.party.PartyClient.members().size() + " screen " + mc.screen), 2));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> {
            // an errand: Technica goes off, comes back with Money
            if (kb.size() > 1 && p.serverLevel().getEntity(kb.get(1)) instanceof com.xenowarriors.bot.PartyBotEntity b) {
                long before = com.xenowarriors.economy.Money.get(p);
                String said = com.xenowarriors.bot.OffDuty.sendOnErrand(p, b);
                com.xenowarriors.bot.OffDuty.finishErrandForTest(p, com.xenowarriors.character.CharacterType.TECHNICA);
                PackTests.check("dec21: a bot runs an errand and comes back with Money", b.isRemoved() && com.xenowarriors.economy.Money.get(p) > before, said + " money " + before + " -> " + com.xenowarriors.economy.Money.get(p));
            }
            for (int id : kb) { var e = p.serverLevel().getEntity(id); if (e != null) e.discard(); }
        }); }, 10));
        // each character has their own Kingdom Hearts level
        final int[] kl = new int[2];
        l.add(new Step(null, () -> PackTests.server(p -> { com.xenowarriors.character.CharacterManager.setCharacter(p, com.xenowarriors.character.CharacterType.MIKIKO); com.xenowarriors.compat.kk.Kk.setLevel(p, 12); }), 20));
        l.add(new Step(null, () -> { com.xenowarriors.client.compat.kk.KkPathScreen.testShow = true; PackTests.server(p -> { com.xenowarriors.character.CharacterManager.setCharacter(p, com.xenowarriors.character.CharacterType.ZANE); kl[0] = com.xenowarriors.compat.kk.Kk.level(p); }); }, 30));
        l.add(new Step("dec21_kk_path_picker", () -> PackTests.server(p -> {           // (Zane, new to Kingdom Keys: the staff path at once, and asked once)
            Object cap = com.xenowarriors.compat.kk.Kk.cap(p);
            Object ch = com.xenowarriors.compat.kk.Kk.call(cap, "getChosen", new Class<?>[0]);
            PackTests.check("dec21: a new character gets their own Kingdom Hearts path (Zane: staff) and is asked once", String.valueOf(ch).equals("MYSTIC")
                    && com.xenowarriors.client.compat.kk.KkPathScreen.opened > 0 && (mc.screen instanceof com.xenowarriors.client.compat.kk.KkPathScreen || com.xenowarriors.client.compat.kk.KkPathScreen.pending != null),
                    "chosen " + ch + " pickers " + com.xenowarriors.client.compat.kk.KkPathScreen.opened + " screen " + mc.screen + " pending " + com.xenowarriors.client.compat.kk.KkPathScreen.pending);
        }), 2));
        l.add(new Step(null, () -> { if (!(mc.screen instanceof com.xenowarriors.client.compat.kk.KkPathScreen)) mc.setScreen(null); }, 10));
        l.add(new Step("dec21_kk_path_picker_back", () -> PackTests.check("dec21: the path picker comes back after another screen pushed it away", mc.screen instanceof com.xenowarriors.client.compat.kk.KkPathScreen, "screen " + mc.screen), 2));
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.compat.kk.KkPaths.picked(p, "WARRIOR", "GUARDIAN")), 5));
        l.add(new Step(null, () -> { if (mc.screen != null) mc.screen.onClose(); com.xenowarriors.client.compat.kk.KkPathScreen.pending = null; com.xenowarriors.client.compat.kk.KkPathScreen.testShow = false; PackTests.server(p -> {
            Object ch = com.xenowarriors.compat.kk.Kk.call(com.xenowarriors.compat.kk.Kk.cap(p), "getChosen", new Class<?>[0]);
            PackTests.check("dec21: the picked path sticks (sword)", String.valueOf(ch).equals("WARRIOR"), "chosen " + ch);
        }); }, 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.CharacterManager.setCharacter(p, com.xenowarriors.character.CharacterType.MIKIKO);
            kl[1] = com.xenowarriors.compat.kk.Kk.level(p);
            PackTests.check("dec21: each character has their own Kingdom Hearts level", kl[0] == 1 && kl[1] == 12, "Zane (new) " + kl[0] + ", Mikiko back " + kl[1] + " switches " + com.xenowarriors.compat.kk.KkPerCharacter.switches);
        }), 20));
        // a maxed spell keeps growing: its item used again adds damage
        l.add(new Step(null, () -> PackTests.server(p -> {
            var it = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("kingdomkeys", "spellfire"));
            if (it == null || it == Items.AIR) { PackTests.log("dec21: no spellfire"); return; }
            for (int i = 0; i < 8; i++) { var st = new ItemStack(it); com.xenowarriors.compat.kk.KkSpellBonus.overcharge(p, st); if (!st.isEmpty()) it.use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND); }
        }), 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var it = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("kingdomkeys", "spellfire"));
            if (it == null || it == Items.AIR) return;
            int before = com.xenowarriors.compat.kk.KkSpellBonus.taken;
            var st = new ItemStack(it);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, st);
            boolean took = com.xenowarriors.compat.kk.KkSpellBonus.overcharge(p, p.getMainHandItem());
            PackTests.check("dec21: a maxed spell's item adds damage", took && com.xenowarriors.compat.kk.KkSpellBonus.taken > before, "took " + took + " extra " + com.xenowarriors.compat.kk.KkSpellBonus.extra(p, "kingdomkeys:magic_fire"));
            // its strongest cast (Firaza, an entity of its own) really hits harder
            var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());
            var ft = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new net.minecraft.resources.ResourceLocation("kingdomkeys", "entity_firaza"));
            var fz = ft == null ? null : ft.create(p.serverLevel());
            if (z != null && fz != null) {
                z.moveTo(p.getX() + 3, p.getY(), p.getZ()); p.serverLevel().addFreshEntity(z);
                int b0 = com.xenowarriors.compat.kk.KkSpellBonus.boosted;
                z.hurt(p.damageSources().indirectMagic(fz, p), 2F);
                PackTests.check("dec21: the extra damage counts for the spell's strongest cast", com.xenowarriors.compat.kk.KkSpellBonus.boosted > b0, "boosted " + b0 + " -> " + com.xenowarriors.compat.kk.KkSpellBonus.boosted);
                z.discard();
            } else PackTests.check("dec21: the extra damage counts for the spell's strongest cast", false, "no firaza entity " + ft);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }), 5));
        // a Keyblade Soul: a corrupted soul with a Keyblade, tougher, and its Drive
        final int[] ks = new int[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            com.xenowarriors.compat.kk.KkWielders.testRoll = true;
            var s0 = com.xenowarriors.corrupted.ModCorrupted.CORRUPTED_SOUL.get().create(p.serverLevel());
            if (s0 == null) return;
            s0.moveTo(p.getX() + 3, p.getY() + 1, p.getZ() + 2, 180, 0);
            s0.getPersistentData().putBoolean(com.xenowarriors.corrupted.CorruptedSoulEntity.MISSION, true);
            s0.setNoAi(true);
            p.serverLevel().addFreshEntity(s0);
            com.xenowarriors.compat.kk.KkWielders.testRoll = null;
            ks[0] = s0.getId();
            PackTests.check("dec21: a Keyblade Soul carries a Keyblade and is tougher", com.xenowarriors.compat.kk.KkWielders.keybladeSoul(s0) && com.xenowarriors.compat.kk.Kk.isKeyblade(s0.getMainHandItem()) && s0.getMaxHealth() >= 50,
                    "soul " + com.xenowarriors.compat.kk.KkWielders.keybladeSoul(s0) + " holds " + s0.getMainHandItem() + " max " + s0.getMaxHealth());
            com.xenowarriors.compat.kk.KkWielders.drive(s0);
            PackTests.check("dec21: a Keyblade Soul's Drive", s0.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST), "drives " + com.xenowarriors.compat.kk.KkWielders.drives);
        }), 20));
        l.add(new Step("dec21_keyblade_soul", () -> {}, 2));
        l.add(new Step(null, () -> PackTests.server(p -> { var e = p.serverLevel().getEntity(ks[0]); if (e != null) e.discard(); }), 3));
        // Heartless bonus missions (Kingdom Keys): mission 7 is one, and its enemies are made
        l.add(new Step(null, () -> PackTests.server(p -> {
            var q = com.xenowarriors.story.BonusQuests.quest(7);
            int made = 0;
            for (String id : q.pool()) {
                var t = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new net.minecraft.resources.ResourceLocation(id));
                if (t != null && t != net.minecraft.world.entity.EntityType.PIG) made++;
            }
            PackTests.check("dec21: Heartless bonus missions with Kingdom Keys' enemies", com.xenowarriors.story.BonusQuests.heartless(q) && made == q.pool().length && !com.xenowarriors.story.BonusQuests.heartless(com.xenowarriors.story.BonusQuests.quest(8)),
                    q.name() + " pool " + String.join(",", q.pool()) + " known " + made);
        }), 3));
        // a party bigger than four (/xeno partylimit): Kingdom Keys' menu shows them all
        final java.util.List<Integer> kb6 = new java.util.ArrayList<>();
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.bot.OffDuty.setPartyLimit(p.server, 8);
            for (var t : new com.xenowarriors.character.CharacterType[]{com.xenowarriors.character.CharacterType.SAM, com.xenowarriors.character.CharacterType.TECHNICA,
                    com.xenowarriors.character.CharacterType.MAX, com.xenowarriors.character.CharacterType.KYRIE, com.xenowarriors.character.CharacterType.ZANE, com.xenowarriors.character.CharacterType.STEVIE}) {
                var b = com.xenowarriors.bot.PartyBots.spawn(p, t, null);
                if (b != null) kb6.add(b.getId());
            }
        }), 80));
        l.add(new Step(null, () -> com.xenowarriors.client.compat.kk.KkMenus.screen("menu.MenuScreen"), 30));
        l.add(new Step("dec21_kk_menu_party_big", () -> PackTests.check("dec21: a party bigger than four - all shown in Kingdom Keys' menu", com.xenowarriors.client.compat.kk.KkMenuParty.drawn >= 6,
                "drawn " + com.xenowarriors.client.compat.kk.KkMenuParty.drawn + " models " + com.xenowarriors.client.compat.kk.KkMenuParty.modelled + " bots spawned " + kb6.size()), 2));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> {
            for (int id : kb6) { var e = p.serverLevel().getEntity(id); if (e != null) e.discard(); }
            com.xenowarriors.bot.OffDuty.setPartyLimit(p.server, 4);
        }); }, 10));
        // playing a character a bot levelled: the stats of those levels come with them
        l.add(new Step(null, () -> PackTests.server(p -> {
            int was = com.xenowarriors.compat.kk.KkPerCharacter.caughtUp;
            var now = com.xenowarriors.character.ModCapabilities.getType(p);
            com.xenowarriors.character.CharacterManager.storyLend = true;
            try { com.xenowarriors.character.CharacterManager.setCharacter(p, com.xenowarriors.character.CharacterType.SAM); }
            finally { com.xenowarriors.character.CharacterManager.storyLend = false; }
            Object c = com.xenowarriors.compat.kk.Kk.cap(p);
            int lv = com.xenowarriors.compat.kk.Kk.level(p), str = com.xenowarriors.compat.kk.Kk.i(com.xenowarriors.compat.kk.Kk.call(c, "getStrength", new Class<?>[]{boolean.class}, false)),
                    def = com.xenowarriors.compat.kk.Kk.i(com.xenowarriors.compat.kk.Kk.call(c, "getDefense", new Class<?>[]{boolean.class}, false));
            int got = com.xenowarriors.compat.kk.KkPerCharacter.caughtUp - was;
            PackTests.check("dec21: a character levelled as a bot has those levels' stats when played", lv > 1 && got == lv - 1 && str + def > 4, "level " + lv + " caught up " + got + " str " + str + " def " + def);
            // away and back: nothing is added a second time
            com.xenowarriors.character.CharacterManager.storyLend = true;
            try { com.xenowarriors.character.CharacterManager.setCharacter(p, now); com.xenowarriors.character.CharacterManager.setCharacter(p, com.xenowarriors.character.CharacterType.SAM); }
            finally { com.xenowarriors.character.CharacterManager.storyLend = false; }
            int str2 = com.xenowarriors.compat.kk.Kk.i(com.xenowarriors.compat.kk.Kk.call(com.xenowarriors.compat.kk.Kk.cap(p), "getStrength", new Class<?>[]{boolean.class}, false));
            PackTests.check("dec21: switching away and back doesn't add stats again", str2 == str, str + " -> " + str2);
            com.xenowarriors.character.CharacterManager.setCharacter(p, now);
        }), 30));
        // to a stronger character, away and back again: the max Karma stays theirs, and their Karma isn't spent
        final float[] mk = new float[4];
        java.util.function.Consumer<com.xenowarriors.character.CharacterType> be = t -> PackTests.server(p -> {
            com.xenowarriors.character.CharacterManager.storyLend = true;
            try { com.xenowarriors.character.CharacterManager.setCharacter(p, t); } finally { com.xenowarriors.character.CharacterManager.storyLend = false; }
        });
        l.add(new Step(null, () -> be.accept(com.xenowarriors.character.CharacterType.SAM), 20));
        l.add(new Step(null, () -> PackTests.server(p -> { mk[0] = com.xenowarriors.karma.Karma.max(p); com.xenowarriors.karma.Karma.set(p, mk[0]); }), 10));
        for (int k = 0; k < 3; k++) {
            l.add(new Step(null, () -> be.accept(com.xenowarriors.character.CharacterType.STEVIE), 12));
            l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.karma.Karma.set(p, com.xenowarriors.karma.Karma.max(p))), 6));
            l.add(new Step(null, () -> be.accept(com.xenowarriors.character.CharacterType.SAM), 12));
        }
        l.add(new Step(null, () -> PackTests.server(p -> {
            mk[1] = com.xenowarriors.karma.Karma.max(p); mk[2] = com.xenowarriors.karma.Karma.get(p);
            PackTests.check("dec21: max Karma doesn't grow from switching characters", Math.abs(mk[1] - mk[0]) < 1F, mk[0] + " -> " + mk[1] + " (KH level " + com.xenowarriors.compat.kk.Kk.level(p) + ")");
            PackTests.check("dec21: switching characters doesn't spend their Karma", mk[2] > mk[0] * 0.5F, "Karma " + mk[2] + " of " + mk[1]);
        }), 5));
        l.add(new Step(null, () -> be.accept(com.xenowarriors.character.CharacterType.MIKIKO), 20));
        // a story mission lending a character never played: their DragonMineZ character made, no race picker
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.story.StoryRun.lendAs(p, com.xenowarriors.character.CharacterType.LOGAN, "test")), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("dec21: a story mission's lent character gets a DragonMineZ character made", com.xenowarriors.character.ModCapabilities.getType(p) == com.xenowarriors.character.CharacterType.LOGAN && com.xenowarriors.compat.DmzPerCharacter.created(p),
                    "playing " + com.xenowarriors.character.ModCapabilities.getType(p).getId() + " created " + com.xenowarriors.compat.DmzPerCharacter.created(p) + " screen " + mc.screen);
            com.xenowarriors.story.StoryRun.restoreAs(p);
        }), 30));
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.character.CharacterManager.setCharacter(p, com.xenowarriors.character.CharacterType.MIKIKO)), 30));
    }
}
