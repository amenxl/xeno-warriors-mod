package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * December 10th's batch: Netsu a wheel buff, the Dark Blade's model, Style of Life empty-handed with faces, its floor
 * (lure, laps, hurt, auto-stop, Esc), rap battles' songs and turns, title cards (unlocked, skip, the fight waits),
 * the mission loading screen, travel rules, bigger healing pods, Mikiko's room and Fox Girl's counter, pets for sale and
 * the Pet Dealer, raiders outlined, a stale clash let go, the Karma aura on the Stats tab.
 */
final class PackDec10Tests {
    private PackDec10Tests() {}

    static void build(Minecraft mc, List<Step> l) {
        creativePick(mc, l);
        movedAway(mc, l);
        noPitDash(mc, l);
        netsuAndBlade(mc, l);
        emptyHands(mc, l);
        floorStops(mc, l);
        rapSong(mc, l);
        titleCards(mc, l);
        loadingScreen(mc, l);
        travel(mc, l);
        pods(mc, l);
        farmRoom(mc, l);
        pets(mc, l);
        clashAndAura(mc, l);
        founders(mc, l);
    }

    /** Creative: any character can be picked - in story mode too (not met yet, a mission's cast); survival keeps the locks. */
    static void creativePick(Minecraft mc, List<Step> l) {
        final String[] got = new String[6];
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.CharacterLock.strictForTest = false;
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.network.SelectCharacterPacket.select(p, CharacterType.MIKIKO);
            com.xenowarriors.story.Story.reset(p);
            com.xenowarriors.story.Story.start(p);                                  // (survival: Mikiko's not yours - dropped)
            got[0] = String.valueOf(com.xenowarriors.story.Story.lockReason(p, CharacterType.RHALIX));
            got[1] = com.xenowarriors.character.ModCapabilities.getType(p).getId();
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            got[2] = String.valueOf(com.xenowarriors.story.Story.lockReason(p, CharacterType.RHALIX));
            com.xenowarriors.network.SelectCharacterPacket.select(p, CharacterType.RHALIX);
            got[3] = com.xenowarriors.character.ModCapabilities.getType(p).getId();
            com.xenowarriors.story.Story.pick(p, "mikiko");
            var m = com.xenowarriors.story.Story.mission(p);
            got[4] = m == null ? "no mission" : com.xenowarriors.story.StoryRun.whoCanPlay(p, m).getString("mode");
            com.xenowarriors.story.Story.start(p);                                  // (creative: you keep who you're playing)
            got[5] = com.xenowarriors.character.ModCapabilities.getType(p).getId();
            com.xenowarriors.story.Story.sync(p);
        }), 20));
        l.add(new Step(null, () -> {
            boolean clientOpen = !com.xenowarriors.client.story.StoryClient.locked(CharacterType.GARRY);
            PackTests.server(p -> {
                PackTests.check("survival story mode: characters you haven't met stay locked (and someone not yours is dropped)", !"null".equals(got[0]) && !"mikiko".equals(got[1]), got[0] + " | playing " + got[1]);
                PackTests.check("creative: any character can be picked in story mode", "null".equals(got[2]) && "rhalix".equals(got[3]) && clientOpen, "lock " + got[2] + " playing " + got[3] + " client open " + clientOpen);
                PackTests.check("creative: a mission can be played as anyone, and story mode keeps who you're playing", "any".equals(got[4]) && "rhalix".equals(got[5]), "mode " + got[4] + " playing " + got[5]);
                com.xenowarriors.story.Story.reset(p);
                com.xenowarriors.character.CharacterLock.strictForTest = true;
            });
            mc.setScreen(null);
        }, 10));
    }

    /** Style of Life: taken somewhere else mid-dance (a mission's next place) - the dance ends, no dancing back to the old floor. */
    static void movedAway(Minecraft mc, List<Step> l) {
        final int[] n = new int[2];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var foe = PackTests.husk(p, 0, 4);
            if (foe instanceof net.minecraft.world.entity.Mob m) m.setNoAi(true);
            n[0] = com.xenowarriors.skill.ffr.KamatsuNorio.movedStops;
            n[1] = com.xenowarriors.skill.ffr.KamatsuNorio.dances;
            new com.xenowarriors.skill.ffr.KamatsuNorio().use(p);
        }), 60));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("style of life moved: it was dancing", com.xenowarriors.skill.ffr.KamatsuNorio.dancing(p), "dances " + (com.xenowarriors.skill.ffr.KamatsuNorio.dances - n[1]));
            p.teleportTo(p.getX() + 80, p.getY(), p.getZ());
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("style of life: taken somewhere else mid-dance (a mission's next place), it ends", com.xenowarriors.skill.ffr.KamatsuNorio.movedStops > n[0] && !com.xenowarriors.skill.ffr.KamatsuNorio.dancing(p) && !com.xenowarriors.game.Rhythm.busy(p),
                    "stops " + (com.xenowarriors.skill.ffr.KamatsuNorio.movedStops - n[0]) + " dancing " + com.xenowarriors.skill.ffr.KamatsuNorio.dancing(p) + " rhythm " + com.xenowarriors.game.Rhythm.busy(p));
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        }), 10));
    }

    /** Style of Life: someone down a hole, seen through it - no dashing in under the ground after them (stuck in a cave). */
    static void noPitDash(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            var lv = p.serverLevel();
            BlockPos base = BlockPos.containing(PackTests.HOME[0], PackTests.HOME[1], PackTests.HOME[2]);
            for (int x = -1; x <= 1; x++) for (int z = 3; z <= 7; z++) lv.setBlock(base.offset(x, -4, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
            for (int z = 3; z <= 6; z++) lv.setBlock(base.offset(0, -1, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);   // (the hole)
            var t = PackTests.husk(p, 0, 6);
            t.teleportTo(t.getX(), PackTests.HOME[1] - 3, t.getZ());
            if (t instanceof net.minecraft.world.entity.Mob m) m.setNoAi(true);
            boolean los = p.hasLineOfSight(t);
            int before = com.xenowarriors.skill.ffr.KamatsuNorio.pitDashes;
            double y0 = p.getY();
            boolean dashed = com.xenowarriors.skill.ffr.KamatsuNorio.dashForTest(p, t);
            PackTests.check("style of life: an enemy seen down a hole - no dashing in under the ground (you'd be stuck in a cave)", los && !dashed && p.getY() >= y0 - 0.01 && com.xenowarriors.skill.ffr.KamatsuNorio.pitDashes > before,
                    "sees it " + los + " dashed " + dashed + " y " + y0 + " -> " + p.getY() + " refused " + (com.xenowarriors.skill.ffr.KamatsuNorio.pitDashes - before));
            for (int x = -1; x <= 1; x++) for (int z = 3; z <= 7; z++) lv.setBlock(base.offset(x, -4, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            PackTests.arena(p); PackTests.clear(p);
        }), 20));
    }

    /** Two village founders: no turning on each other, no hurting each other. */
    static void founders(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p);
            var lv = p.serverLevel();
            var a = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(lv);
            var b = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(lv);
            a.moveTo(p.getX() + 3, p.getY(), p.getZ(), 0F, 0F); b.moveTo(p.getX() + 4, p.getY(), p.getZ(), 0F, 0F);
            a.addTag(com.xenowarriors.npc.VillageFounders.TAG); b.addTag(com.xenowarriors.npc.VillageFounders.TAG);
            a.addTag("xw_pack"); b.addTag("xw_pack");
            lv.addFreshEntity(a); lv.addFreshEntity(b);
            a.setTarget(b);
            float hp = b.getHealth();
            b.hurt(lv.damageSources().mobAttack(a), 6F);
            PackTests.check("village founders: they don't turn on each other", a.getTarget() == null, "target " + a.getTarget());
            PackTests.check("village founders: nor hurt each other (a stray hit does nothing)", b.getHealth() >= hp, "health " + hp + " -> " + b.getHealth());
            a.discard(); b.discard();
        }), 5));
    }

    static void netsuAndBlade(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.MIKIKO), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            var pool = com.xenowarriors.skill.SkillPool.of(p);
            boolean listed = false, slotted = false;
            for (int i : com.xenowarriors.skill.SkillPool.menuIndices(CharacterType.MIKIKO, pool)) if (pool.get(i).skill().getId().equals("netsu")) listed = true;
            int[] lo = com.xenowarriors.skill.SkillPool.defaultLoadout(CharacterType.MIKIKO);
            for (int i : lo) if (i >= 0 && i < pool.size() && pool.get(i).skill().getId().equals("netsu")) slotted = true;
            PackTests.check("netsu: not one of Mikiko's slot skills any more (not listed, not in a loadout)", !listed && !slotted, "listed " + listed + " slotted " + slotted);
            boolean was = com.xenowarriors.mikiko.Netsu.active(p);
            com.xenowarriors.toggle.Toggles.use(p, com.xenowarriors.toggle.Toggles.Entry.NETSU);
            PackTests.check("netsu: still lit as a buff from the wheel", !was && com.xenowarriors.mikiko.Netsu.active(p), "active " + com.xenowarriors.mikiko.Netsu.active(p));
            if (com.xenowarriors.mikiko.Netsu.active(p)) com.xenowarriors.mikiko.Netsu.stop(p);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(com.xenowarriors.item.ModItems.DARK_BLADE.get()));
        }), 20));
        l.add(new Step(null, () -> {
            var stack = new ItemStack(com.xenowarriors.item.ModItems.DARK_BLADE.get());
            var model = mc.getItemRenderer().getModel(stack, mc.level, mc.player, 0);
            var hand = model.applyTransform(net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, new com.mojang.blaze3d.vertex.PoseStack(), false);
            int quads = 0;
            var rand = net.minecraft.util.RandomSource.create(1);
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) quads += hand.getQuads(null, d, rand).size();
            quads += hand.getQuads(null, null, rand).size();
            PackTests.check("dark blade: its 3D model has something to draw in hand", quads > 300, "quads " + quads);
        }, 2));
        l.add(new Step("dec10_dark_blade_1p", () -> {}, 4));
    }

    /** Kamatsu Norio danced empty-handed - full inventory or not - things back after; nothing picked up meanwhile; a dance face. */
    static void emptyHands(Minecraft mc, List<Step> l) {
        final int[] n = new int[4];
        final net.minecraft.world.entity.item.ItemEntity[] drop = new net.minecraft.world.entity.item.ItemEntity[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.recarnet.AuroraSecurity.testOff = true;
            com.xenowarriors.skill.ffr.KamatsuNorio.testAnySeason = true;
            for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));   // (a full inventory)
            p.getInventory().selected = 2;
            p.getInventory().setItem(2, new ItemStack(Items.DIAMOND_SWORD));
            p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            PackTests.husk(p, 0, 5);
            n[0] = com.xenowarriors.skill.ffr.StyleHands.emptied; n[1] = com.xenowarriors.skill.ffr.StyleHands.returned;
            boolean on = new com.xenowarriors.skill.ffr.KamatsuNorio().use(p);
            PackTests.check("style of life (hands): it starts", on, "");
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("style of life: danced empty-handed (both hands), even with a full inventory",
                    p.getMainHandItem().isEmpty() && p.getOffhandItem().isEmpty() && com.xenowarriors.skill.ffr.StyleHands.emptied > n[0],
                    "main " + p.getMainHandItem() + " off " + p.getOffhandItem());
            drop[0] = new net.minecraft.world.entity.item.ItemEntity(p.level(), p.getX(), p.getY(), p.getZ(), new ItemStack(Items.APPLE));
            drop[0].setNoPickUpDelay();
            p.level().addFreshEntity(drop[0]);
        }), 20));
        l.add(new Step(null, () -> {
            String face = com.xenowarriors.client.StyleFace.face(mc.player);
            PackTests.check("style of life: a dance face", face != null, "face " + face + " pose " + com.xenowarriors.client.EntityPoses.action(mc.player));
        }, 1));
        l.add(new Step("dec10_dance_face", () -> {}, 2));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("style of life: nothing picked up while dancing", drop[0] != null && drop[0].isAlive(), "drop " + (drop[0] == null ? "-" : drop[0].isAlive()));
            if (drop[0] != null) drop[0].discard();
            com.xenowarriors.game.Rhythm.cancel(p);
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("style of life: afterwards your things are back - the sword in its slot, the shield in your off hand",
                    p.getInventory().getItem(2).is(Items.DIAMOND_SWORD) && p.getOffhandItem().is(Items.SHIELD) && !com.xenowarriors.skill.ffr.StyleHands.holding(p),
                    "slot2 " + p.getInventory().getItem(2) + " off " + p.getOffhandItem());
            PackTests.clear(p);
        }), 5));
    }

    /** The floor: it hurts who's on it; the dance stops with nobody about; Esc stops it. */
    static void floorStops(Minecraft mc, List<Step> l) {
        final int[] n = new int[4];
        final net.minecraft.world.entity.LivingEntity[] foe = new net.minecraft.world.entity.LivingEntity[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            foe[0] = PackTests.husk(p, 0, 3);
            if (foe[0] instanceof net.minecraft.world.entity.Mob m) m.setNoAi(true);
            boolean on = new com.xenowarriors.skill.ffr.KamatsuNorio().use(p);
            boolean laid = com.xenowarriors.skill.ffr.DanceFloor.lay(p);
            n[0] = com.xenowarriors.skill.ffr.DanceFloor.floorHits; n[1] = com.xenowarriors.skill.ffr.KamatsuNorio.laps;
            n[2] = com.xenowarriors.skill.ffr.KamatsuNorio.aloneStops;             // (it may stop itself as soon as the one on the floor's beaten)
            PackTests.check("style of life floor: laid", on && laid, "on " + on + " laid " + laid);
        }), 130));
        l.add(new Step("dec10_floor_lap", () -> PackTests.server(p -> {
            PackTests.check("style of life floor: an enemy on it keeps getting hurt", com.xenowarriors.skill.ffr.DanceFloor.floorHits > n[0], "hits " + (com.xenowarriors.skill.ffr.DanceFloor.floorHits - n[0]));
            PackTests.check("style of life floor: now and then a lap round its edge (gathering them in)", com.xenowarriors.skill.ffr.KamatsuNorio.laps > n[1], "laps " + (com.xenowarriors.skill.ffr.KamatsuNorio.laps - n[1]));
            com.xenowarriors.game.Rhythm.cancel(p);
        }), 20));
        // a fresh one: the enemy gone a few seconds in - it stops by itself (well before its song ends)
        l.add(new Step(null, () -> PackTests.server(p -> {
            for (var x : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(40), m -> m instanceof net.minecraft.world.entity.monster.Enemy)) x.discard();
            foe[0] = PackTests.husk(p, 0, 4);
            if (foe[0] instanceof net.minecraft.world.entity.Mob m) m.setNoAi(true);
            n[2] = com.xenowarriors.skill.ffr.KamatsuNorio.aloneStops;
            new com.xenowarriors.skill.ffr.KamatsuNorio().use(p);
        }), 80));
        l.add(new Step(null, () -> PackTests.server(p -> {
            for (var x : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(40), m -> m instanceof net.minecraft.world.entity.monster.Enemy)) x.discard();
        }), 7 * 20));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("style of life: with nobody left to fight about, it stops by itself", com.xenowarriors.skill.ffr.KamatsuNorio.aloneStops > n[2] && !com.xenowarriors.skill.ffr.KamatsuNorio.dancing(p),
                    "stops " + (com.xenowarriors.skill.ffr.KamatsuNorio.aloneStops - n[2]) + " dancing " + com.xenowarriors.skill.ffr.KamatsuNorio.dancing(p));
            com.xenowarriors.game.Rhythm.cancel(p);
            // and one more, stopped by hand with Esc
            foe[0] = PackTests.husk(p, 0, 4);
            if (foe[0] instanceof net.minecraft.world.entity.Mob m) m.setNoAi(true);
            n[3] = com.xenowarriors.client.rhythm.RhythmScreen.stopped;
            new com.xenowarriors.skill.ffr.KamatsuNorio().use(p);
        }), 60));
        l.add(new Step(null, () -> {
            if (mc.screen instanceof com.xenowarriors.client.rhythm.RhythmScreen r) r.keyPressed(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE, 0, 0);
        }, 20));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("style of life: Esc stops it", com.xenowarriors.client.rhythm.RhythmScreen.stopped > n[3] && !com.xenowarriors.skill.ffr.KamatsuNorio.dancing(p),
                    "stopped " + (com.xenowarriors.client.rhythm.RhythmScreen.stopped - n[3]) + " dancing " + com.xenowarriors.skill.ffr.KamatsuNorio.dancing(p));
            PackTests.clear(p);
        }), 5));
    }

    /** A rap battle gets a backing song, its turns on the song's beat - and who's rapping shows on you. */
    static void rapSong(Minecraft mc, List<Step> l) {
        final int[] n = new int[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            String m = com.xenowarriors.game.Rhythm.withSong("rap", 42L), d = com.xenowarriors.game.Rhythm.withSong("dance", 42L);
            PackTests.check("rap battles and dance-offs: a backing song (the same for both sides)", m.startsWith("rap:") && d.startsWith("dance:")
                    && m.equals(com.xenowarriors.game.Rhythm.withSong("rap", 42L)), m + " " + d);
            n[0] = com.xenowarriors.game.Rhythm.turnsShown;
            com.xenowarriors.game.Rhythm.start(p, "rap", 2, "Garry", "garry", 7L, r -> {});
        }), 10));
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.rhythm.RhythmScreen r) r.testBegin(); }, 20 * 9));
        l.add(new Step("dec10_rap", () -> {
            var r = mc.screen instanceof com.xenowarriors.client.rhythm.RhythmScreen s ? s : null;
            PackTests.check("rap battle: its song is playing (or tried: no sound device in tests)", r != null && r.songForTest() != null && r.musicTriedForTest(),
                    "screen " + mc.screen + (r == null ? "" : " song " + r.songForTest()));
            PackTests.check("rap battle: whose turn it is shows on you (a rap or arms crossed)", com.xenowarriors.game.Rhythm.turnsShown > n[0],
                    "turns " + (com.xenowarriors.game.Rhythm.turnsShown - n[0]) + " pose " + com.xenowarriors.client.EntityPoses.action(mc.player));
        }, 2));
        l.add(new Step(null, () -> PackTests.server(com.xenowarriors.game.Rhythm::cancel), 10));
    }

    /** A title card: says it's unlocked, a click skips it, and a story fight waits while it's up. */
    static void titleCards(Minecraft mc, List<Step> l) {
        final int[] n = new int[3];
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.story.StoryCards.forgetForTest(p);
            com.xenowarriors.story.StoryCards.show(p, "garry");
            PackTests.check("title cards: the server knows one's up", com.xenowarriors.story.StoryCards.showing(p), "");
            n[0] = com.xenowarriors.story.StoryCards.skips;
        }), 15));
        l.add(new Step("dec10_titlecard", () -> {
            PackTests.check("title cards: it's on screen, and says it's unlocked", "garry".equals(com.xenowarriors.client.story.TitleCardOverlay.showing())
                    && com.xenowarriors.client.story.TitleCardOverlay.name("garry").equals("Garry"), "showing " + com.xenowarriors.client.story.TitleCardOverlay.showing());
            n[1] = com.xenowarriors.client.story.TitleCardOverlay.skipped;
            com.xenowarriors.client.story.TitleCardOverlay.skip();
        }, 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("title cards: a click skips it (and the server hears)", com.xenowarriors.client.story.TitleCardOverlay.skipped > n[1]
                    && com.xenowarriors.story.StoryCards.skips > n[0] && !com.xenowarriors.story.StoryCards.showing(p),
                    "client " + (com.xenowarriors.client.story.TitleCardOverlay.skipped - n[1]) + " server " + (com.xenowarriors.story.StoryCards.skips - n[0]) + " showing " + com.xenowarriors.story.StoryCards.showing(p));
        }), 5));
    }

    /** The mission loading screen: dark, eyes shut - then the colour and the eyes open - then gone. */
    static void loadingScreen(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.RHALIX), 30));
        l.add(new Step(null, () -> com.xenowarriors.client.story.MissionLoadingScreen.start("The Test Mission", "Sky Patrol"), 15));
        l.add(new Step("dec10_loading_dark", () -> PackTests.check("mission loading screen: up", mc.screen instanceof com.xenowarriors.client.story.MissionLoadingScreen, "screen " + mc.screen), 40));
        l.add(new Step(null, () -> {}, 45));
        l.add(new Step("dec10_loading_open", () -> PackTests.check("mission loading screen: the colour's in, eyes open", com.xenowarriors.client.story.MissionLoadingScreen.openedCount > 0, "opened " + com.xenowarriors.client.story.MissionLoadingScreen.openedCount), 60));
        l.add(new Step(null, () -> PackTests.check("mission loading screen: gone by itself", !(mc.screen instanceof com.xenowarriors.client.story.MissionLoadingScreen), "screen " + mc.screen), 2));
    }

    /** Not from inside a Room (in survival) - in creative you may. */
    static void travel(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            PackTests.husk(p, 0, 6);                                                   // (a Room only opens with an enemy to pull in)
            com.xenowarriors.karma.Karma.add(p, 1000F);
            boolean in = com.xenowarriors.room.RoomTech.use(p, 1);
            PackTests.check("travel: into a Room (to test from)", in, "");
        }), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            String why = com.xenowarriors.modes.Travel.why(p);
            String side = com.xenowarriors.story.StorySides.phoneStart(p, com.xenowarriors.story.StoryDefs.SIDES.keySet().iterator().next());
            PackTests.check("travel: no side mission (or story) from inside a Room", why != null && side != null && side.contains("Room"), "why " + why + " phone " + side);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            PackTests.check("travel: in creative you may (and nothing says so)", com.xenowarriors.modes.Travel.why(p) == null, "why " + com.xenowarriors.modes.Travel.why(p));
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.room.RoomTech.use(p, 1);                              // (out again)
        }), 40));
    }

    /** The bigger pods: someone tall still fits, something taller doesn't. */
    static void pods(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            var lv = p.serverLevel();
            BlockPos a = p.blockPosition().offset(3, 0, 3), b = p.blockPosition().offset(-3, 0, 3);
            for (BlockPos q : new BlockPos[]{a, b}) for (int y = 0; y <= 3; y++) lv.setBlock(q.above(y), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            var up = com.xenowarriors.sky.ModBlocks.HEALING_POD.get().defaultBlockState().setValue(com.xenowarriors.gov.HealingPodBlock.FACING, net.minecraft.core.Direction.NORTH);
            lv.setBlock(a, up, 3); lv.setBlock(a.above(), up.setValue(com.xenowarriors.gov.HealingPodBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
            var rc = com.xenowarriors.sky.ModBlocks.HEALING_POD_RECLINE.get().defaultBlockState().setValue(com.xenowarriors.gov.HealingPodBlock.FACING, net.minecraft.core.Direction.NORTH);
            lv.setBlock(b, rc, 3); lv.setBlock(b.above(), rc.setValue(com.xenowarriors.gov.HealingPodBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
            var golem = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(lv);
            golem.moveTo(a.getX() + 0.5, a.getY(), a.getZ() - 2, 0F, 0F); lv.addFreshEntity(golem);
            String fits = com.xenowarriors.gov.HealingPods.start(lv, a, golem, 40, null);
            PackTests.check("pods: someone 2.7 blocks tall fits in the upright pod", fits == null, "why " + fits + " height " + golem.getBbHeight());
            var tall = net.minecraft.world.entity.EntityType.ENDERMAN.create(lv);
            tall.moveTo(b.getX() + 0.5, b.getY(), b.getZ() - 2, 0F, 0F); lv.addFreshEntity(tall);
            tall.setNoAi(true);
            String no = com.xenowarriors.gov.HealingPods.start(lv, b, tall, 40, null);
            PackTests.check("pods: someone taller doesn't (a giant form: told to change back)", no != null && com.xenowarriors.gov.HealingPods.tooBigCount > 0, "why " + no + " height " + tall.getBbHeight());
            p.connection.teleport(a.getX() + 3.5, a.getY() + 1.5, a.getZ() + 3.5, 135F, 15F);
        }), 30));
        l.add(new Step("dec10_pods", () -> {}, 2));
        l.add(new Step(null, () -> PackTests.server(p -> {
            for (var e : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(12), m -> m instanceof net.minecraft.world.entity.animal.IronGolem || m instanceof net.minecraft.world.entity.monster.EnderMan)) e.discard();
        }), 2));
    }

    /** Mikiko's room: the stairs reach the floor, no fence in it, the bed whole; Fox Girl behind her counter. */
    static void farmRoom(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.story.StoryRun.testPlace(p, "farm", List.of("fox_girl"))), 80));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var lv = p.serverLevel();
            BlockPos c = com.xenowarriors.story.StoryScenes.center(com.xenowarriors.story.StoryRun.slotForTest(p), "farm");
            var top = lv.getBlockState(c.offset(5, 5, -12));
            var rail = lv.getBlockState(c.offset(6, 5, -11));
            var head = lv.getBlockState(c.offset(7, 6, -17));
            var foot = lv.getBlockState(c.offset(7, 6, -16));
            PackTests.check("mikiko's room: the stairs go all the way up", top.getBlock() == net.minecraft.world.level.block.Blocks.SPRUCE_STAIRS, "top " + top);
            PackTests.check("mikiko's room: no fence in the floor", !(rail.getBlock() instanceof net.minecraft.world.level.block.FenceBlock), "floor " + rail);
            PackTests.check("mikiko's room: the bed is whole, the right way round",
                    head.getBlock() instanceof net.minecraft.world.level.block.BedBlock && foot.getBlock() instanceof net.minecraft.world.level.block.BedBlock
                            && head.getValue(net.minecraft.world.level.block.BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD, "head " + head + " foot " + foot);
            var fg = com.xenowarriors.story.StoryRun.foxGirlAtCounter(com.xenowarriors.story.StoryRun.slotForTest(p));
            boolean there = !lv.getEntitiesOfClass(com.xenowarriors.bot.PartyBotEntity.class, new net.minecraft.world.phys.AABB(fg, fg).inflate(1.5, 2, 1.5),
                    b -> b.character() == CharacterType.FOX_GIRL).isEmpty();
            PackTests.check("the farm: Fox Girl behind her store's counter", there, "at " + fg);
            p.connection.teleport(c.getX() + 12.5, c.getY() + 6, c.getZ() - 8.5, 160F, 20F);
        }), 10));
        l.add(new Step("dec10_mikiko_room", () -> {}, 10));
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.story.StoryRun.quit(p, null)), 20));
    }

    /** Pets: a rare fox costs more; no room in the Pets menu - no sale; the Pet Dealer stocks the mod's own pets. */
    static void pets(Minecraft mc, List<Step> l) {
        final Object[] h = new Object[2];
        l.add(new Step(null, () -> UiTest.character(CharacterType.MIKIKO), 30));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            var lv = p.serverLevel();
            var hn = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(lv);
            hn.moveTo(p.getX() + 2, p.getY(), p.getZ(), 0F, 0F); hn.setNoAi(true); hn.addTag("xw_pack"); lv.addFreshEntity(hn);
            var plain = com.xenowarriors.npc.HumanPets.give(hn, net.minecraft.world.entity.EntityType.FOX, true, 0);
            var rare = com.xenowarriors.npc.HumanPets.give(hn, net.minecraft.world.entity.EntityType.FOX, true, 1);
            PackTests.check("pets: a rare fox comes grown strong, and costs more", plain != null && rare != null && com.xenowarriors.npc.HumanPets.level(rare) >= 120
                    && com.xenowarriors.npc.HumanPets.price(rare) > com.xenowarriors.npc.HumanPets.price(plain) * 2,
                    "levels " + (plain == null ? "-" : com.xenowarriors.npc.HumanPets.level(plain)) + "/" + (rare == null ? "-" : com.xenowarriors.npc.HumanPets.level(rare)));
            com.xenowarriors.economy.Money.set(p, 100000);
            boolean got = com.xenowarriors.npc.HumanPets.buy(p, hn, plain);
            int foxes = com.xenowarriors.fox.FoxPets.records(p).size();
            PackTests.check("pets: bought - a fox of yours now, at its level", got && foxes >= 1, "got " + got + " foxes " + foxes);
            while (com.xenowarriors.fox.FoxPets.records(p).size() < com.xenowarriors.fox.FoxPets.MAX_FOXES) {
                var more = com.xenowarriors.npc.HumanPets.give(hn, net.minecraft.world.entity.EntityType.FOX, true, 0);
                if (more == null || !com.xenowarriors.npc.HumanPets.buy(p, hn, more)) break;
            }
            int nr = com.xenowarriors.npc.HumanPets.noRoom;
            boolean full = com.xenowarriors.npc.HumanPets.buy(p, hn, rare);
            PackTests.check("pets: no room in your Pets menu - no sale", !full && com.xenowarriors.npc.HumanPets.noRoom > nr, "bought " + full);
            com.xenowarriors.npc.PetDealers.make(hn);
            h[0] = hn;
        }), 20));
        l.add(new Step("dec10_pet_dealer", () -> PackTests.server(p -> {
            var hn = (com.xenowarriors.npc.HumanNpcEntity) h[0];
            var stock = com.xenowarriors.npc.PetDealers.stock(hn);
            boolean mod = !stock.isEmpty();
            for (var m : stock) mod &= m instanceof net.minecraft.world.entity.animal.Fox || com.xenowarriors.wing.WingPets.winged(m);
            PackTests.check("pet dealer: stocks only the mod's pets (foxes, winged companions)", mod, "stock " + stock.size());
            for (var m : stock) m.discard();
            hn.discard();
            com.xenowarriors.fox.FoxPets.records(p).clear();
            for (var f : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Fox.class, p.getBoundingBox().inflate(32))) f.discard();
        }), 4 * 20));
    }

    /** A clash's state that's no longer heard of lets go; the Karma aura on the Stats tab at a high Karma Level. */
    static void clashAndAura(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> {
            com.xenowarriors.client.ClashClient.staleForTest();
            PackTests.check("attacks after a Room trip: a clash nobody's heard from lets go (attacks aren't swallowed)", !com.xenowarriors.client.ClashClient.active(), "");
        }, 2));
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.karma.KarmaLevel.testLevel = 1_500_000L), 10));
        final int[] n = new int[1];
        l.add(new Step(null, () -> { n[0] = com.xenowarriors.client.menu.CharacterCustomScreen.auraDrawn; mc.setScreen(new com.xenowarriors.client.menu.CharacterCustomScreen(null)); }, 100));   // (its stats come from the server first)
        l.add(new Step("dec10_karma_aura", () -> PackTests.check("customization: Stats tab, a million Karma Level - their aura charging round them",
                com.xenowarriors.client.menu.CharacterCustomScreen.auraDrawn > n[0], "drawn " + (com.xenowarriors.client.menu.CharacterCustomScreen.auraDrawn - n[0])), 2));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> com.xenowarriors.karma.KarmaLevel.testLevel = -1); }, 5));
    }
}
