package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Dec 20 (late): the overworld's enemy level caps, the new Karma Level curve and the rescaled mission requirements,
 * the story menu's enemy level, achievements (XP, Collection points, the Collection's Achievements side), bots not
 * asking while you're in a menu, and Go Fish's face-up cards for Ultima.
 */
final class PackWorldTests {
    private PackWorldTests() {}

    static void build(Minecraft mc, List<Step> l) {
        final int[] n = new int[8];
        l.add(new Step(null, () -> UiTest.character(CharacterType.STEVIE), 40));
        // level caps
        l.add(new Step(null, () -> PackTests.server(p -> {
            var lv = p.serverLevel();
            BlockPos s = lv.getSharedSpawnPos();
            int c0 = com.xenowarriors.scaling.EnemyScaling.cap(lv, s), c150 = com.xenowarriors.scaling.EnemyScaling.cap(lv, s.offset(150, 0, 0)),
                    c1000 = com.xenowarriors.scaling.EnemyScaling.cap(lv, s.offset(1000, 0, 0)), c10k = com.xenowarriors.scaling.EnemyScaling.cap(lv, s.offset(0, 0, 10000));
            PackTests.check("level cap: Lv 100 near spawn", c0 == 100 && c150 == 100, c0 + " / " + c150);
            PackTests.check("level cap: Lv 300 at 1,000 blocks, Lv 2,100 at 10,000", c1000 == 300 && c10k == 2100, c1000 + " / " + c10k);
            var nether = p.server.getLevel(net.minecraft.world.level.Level.NETHER);
            PackTests.check("level cap: none outside the overworld", nether == null || com.xenowarriors.scaling.EnemyScaling.cap(nether, BlockPos.ZERO) == Integer.MAX_VALUE, "nether");
        }), 5));
        // the Karma Level curve
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("karma level: Lv 1,000 reads 1,000,000", Math.round(com.xenowarriors.karma.KarmaLevel.curve(1000)) == 1_000_000L
                    && Math.round(com.xenowarriors.karma.KarmaLevel.curve(100)) == 10_000L, "" + com.xenowarriors.karma.KarmaLevel.curve(1000));
            long r = com.xenowarriors.karma.KarmaLevel.requirement(47_500), r0 = com.xenowarriors.karma.KarmaLevel.requirement(0);
            PackTests.check("karma level: the hardest story number rescaled (~Lv 73)", r > 4_500 && r < 6_500 && r0 == 0, r + " / " + r0);
            long you = com.xenowarriors.karma.KarmaLevel.of(p);
            int lvl = com.xenowarriors.stats.Stats.characterLevel(p);
            PackTests.check("karma level: yours follows your level", you >= Math.round(com.xenowarriors.karma.KarmaLevel.curve(lvl)) - 1, "Lv " + lvl + " -> " + you);
            var path = com.xenowarriors.story.StoryDefs.PATHS.values().iterator().next();
            var m = path.missions().get(path.missions().size() - 1);
            int fl = com.xenowarriors.story.Story.avgFoeLevel(p, m);
            PackTests.check("story: a mission's enemies' average level", fl >= 1, m.title() + " -> Lv " + fl);
            var q = com.xenowarriors.story.BonusQuests.quest(200);
            PackTests.check("bonus missions: the requirement rescaled", q.need() > 0 && q.need() < q.karma(), q.karma() + " -> " + q.need());
        }), 5));
        // achievements: earning one counts it once, with its points
        l.add(new Step(null, () -> PackTests.server(p -> {
            var a = p.server.getAdvancements().getAdvancement(new ResourceLocation("minecraft", "story/mine_stone"));
            var ch = p.server.getAdvancements().getAdvancement(new ResourceLocation("minecraft", "adventure/kill_all_mobs"));
            PackTests.check("achievements: tiers (a task is Easy, a challenge Very Hard)", com.xenowarriors.collection.Achievements.tier(a) == 0
                    && com.xenowarriors.collection.Achievements.tier(ch) == 3, com.xenowarriors.collection.Achievements.tier(a) + " / " + com.xenowarriors.collection.Achievements.tier(ch));
            if (a == null) return;
            p.getAdvancements().revoke(a, "get_stone");
            p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getCompound(com.xenowarriors.collection.Achievements.KEY).remove(a.getId().toString());
            n[0] = com.xenowarriors.collection.Achievements.points(p);
            n[1] = com.xenowarriors.collection.Achievements.earned;
            List<String> left = new ArrayList<>();
            for (String c : p.getAdvancements().getOrStartProgress(a).getRemainingCriteria()) left.add(c);
            for (String c : left) p.getAdvancements().award(a, c);
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var a = p.server.getAdvancements().getAdvancement(new ResourceLocation("minecraft", "story/mine_stone"));
            PackTests.check("achievements: earning one counts it", a != null && com.xenowarriors.collection.Achievements.credited(p, a.getId().toString())
                    && com.xenowarriors.collection.Achievements.points(p) == n[0] + 1, "points " + n[0] + " -> " + com.xenowarriors.collection.Achievements.points(p) + ", earned +" + (com.xenowarriors.collection.Achievements.earned - n[1]));
            int again = a == null ? -1 : com.xenowarriors.collection.Achievements.credit(p, a, false);
            PackTests.check("achievements: ...only once", again == 0, "again " + again);
            n[2] = com.xenowarriors.collection.Achievements.list(p).size();
            PackTests.check("achievements: listed for the Collection", n[2] > 20, "listed " + n[2]);
        }), 5));
        l.add(new Step("collection_achievements", () -> {
            List<com.xenowarriors.collection.Achievements.Entry> es = new ArrayList<>();
            for (int i = 0; i < 14; i++)
                es.add(new com.xenowarriors.collection.Achievements.Entry(net.minecraft.network.chat.Component.literal("Achievement " + (i + 1)),
                        net.minecraft.network.chat.Component.literal("Do the thing number " + (i + 1)), i % 4, i % 3 == 0));
            var sc = new com.xenowarriors.client.screen.CollectionScreen(new com.xenowarriors.network.CollectionPacket(new String[0], new int[0], 0, true, true, 0, 0, es, 17));
            mc.setScreen(sc);
            if (!sc.achModeForTest()) sc.toggleMode();
            PackTests.check("collection: the Achievements side", sc.achModeForTest() && sc.achShownForTest() == 14, "shown " + sc.achShownForTest());
        }, 20));
        l.add(new Step(null, () -> {
            if (mc.screen instanceof com.xenowarriors.client.screen.CollectionScreen sc && sc.achModeForTest()) sc.toggleMode();   // (back to enemies for next time)
            mc.setScreen(null);
        }, 10));
        // no bot asks while you're in a menu
        l.add(new Step(null, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)), 20));
        l.add(new Step(null, () -> PackTests.server(p -> {
            n[3] = com.xenowarriors.bot.BotRequests.menuHeld;
            PackTests.check("menus: the server knows you're in one", com.xenowarriors.mikiko.InMenu.open(p), "open " + com.xenowarriors.mikiko.InMenu.open(p));
            PackTests.check("menus: bots hold their asks", com.xenowarriors.bot.BotRequests.inMenu(p) && com.xenowarriors.bot.BotRequests.menuHeld == n[3] + 1, "held " + (com.xenowarriors.bot.BotRequests.menuHeld - n[3]));
        }), 5));
        l.add(new Step(null, () -> mc.setScreen(null), 20));
        l.add(new Step(null, () -> PackTests.server(p ->
                PackTests.check("menus: out of it, bots may ask again", !com.xenowarriors.bot.BotRequests.inMenu(p), "open " + com.xenowarriors.mikiko.InMenu.open(p))), 5));
        // Go Fish: Ultima sees their cards
        l.add(new Step(null, () -> PackTests.server(p -> PackTests.check("go fish: Stevie can't see their cards", !com.xenowarriors.bot.BotPartyGames.seesCards(p), "sees")), 5));
        l.add(new Step(null, () -> UiTest.character(CharacterType.ULTIMA), 40));
        l.add(new Step(null, () -> PackTests.server(p -> PackTests.check("go fish: Ultima can", com.xenowarriors.bot.BotPartyGames.seesCards(p), "doesn't")), 5));
        l.add(new Step("gofish_see", () -> {
            com.xenowarriors.client.party.PartyGameScreens.received(new com.xenowarriors.network.PartyGamePacket(3, -1, "Purple Stevie", 0.5F,
                    String.join(",", java.util.Arrays.asList(com.xenowarriors.bot.BotPartyGames.FACES).subList(0, 10)) + ";12345;1"));
            PackTests.check("go fish: their hand face up on screen", mc.screen instanceof com.xenowarriors.client.party.PartyGameScreens.GoFish g && g.seesForTest(), "screen " + mc.screen);
        }, 20));
        l.add(new Step(null, () -> mc.setScreen(null), 10));
        l.add(new Step(null, () -> UiTest.character(CharacterType.STEVIE), 40));
        // Ammo Scavenger
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.clear(p);
            p.getInventory().clearContent();
            var gun = com.xenowarriors.compat.TaczGuns.gun("tacz:m1911", 0);
            if (!gun.isEmpty()) p.getInventory().add(gun);
            n[4] = com.xenowarriors.pickup.AmmoScavenger.given;
            com.xenowarriors.apl.Apl.setForTest(p, com.xenowarriors.apl.Apl.Ability.AMMO_SCAVENGER, 5);
            com.xenowarriors.pickup.AmmoScavenger.testChance = 1F;
            var h = PackTests.husk(p, 0, 3);
            h.hurt(p.damageSources().playerAttack(p), 100000F);
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.pickup.AmmoScavenger.testChance = -1;
            com.xenowarriors.apl.Apl.setForTest(p, com.xenowarriors.apl.Apl.Ability.AMMO_SCAVENGER, 0);
            int ammo = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) { var st = p.getInventory().getItem(i); if (!st.isEmpty() && !com.xenowarriors.compat.TaczGuns.isGun(st)) ammo += st.getCount(); }
            PackTests.check("ammo scavenger: a kill gives ammo for your gun", com.xenowarriors.pickup.AmmoScavenger.given > n[4] && ammo > 0, "given " + (com.xenowarriors.pickup.AmmoScavenger.given - n[4]) + " rounds " + ammo);
            PackTests.check("ammo scavenger: 60% at the top rank", Math.abs(com.xenowarriors.apl.Apl.Ability.AMMO_CHANCE[5] - 0.6F) < 0.001F && com.xenowarriors.apl.Apl.Ability.AMMO_SCAVENGER.max() == 5, "");
            p.getInventory().clearContent();
            PackTests.clear(p);
        }), 5));
        // abilities start off the wheel
        l.add(new Step(null, () -> PackTests.check("wheel: abilities start off it, a character's own passives on it",
                !com.xenowarriors.client.WheelPicks.shown("auto_eat") && !com.xenowarriors.client.WheelPicks.shown("second_wind") && com.xenowarriors.client.WheelPicks.shown("netsu"), ""), 5));
        // the universal bond
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.party.Bonds.setUniversalForTest(p, "kaeru", 30);
            int lv = com.xenowarriors.party.Bonds.level(p, "kaeru");
            PackTests.check("universal bond: the lowest your character's bond can be", lv >= 30, "bond " + lv);
            float before = com.xenowarriors.party.Bonds.universalProgress(p, "kaeru");
            com.xenowarriors.party.Bonds.addXp(p, "kaeru", 20F);
            PackTests.check("universal bond: grows from bond XP (slower)", com.xenowarriors.party.Bonds.universalProgress(p, "kaeru") > before, before + " -> " + com.xenowarriors.party.Bonds.universalProgress(p, "kaeru"));
            com.xenowarriors.party.Bonds.setUniversalForTest(p, "kaeru", 0);
        }), 5));
        // Vessels past Lv 100 fly after someone flying
        final net.minecraft.world.entity.Mob[] vs = new net.minecraft.world.entity.Mob[1];
        final double[] vy = new double[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            var lv = p.serverLevel();
            var flyer = PackTests.husk(p, 0, 6);
            flyer.setNoGravity(true);
            flyer.teleportTo(flyer.getX(), flyer.getY() + 8, flyer.getZ());
            var v = com.xenowarriors.foes.Foes.VESSEL.get().create(lv);
            if (v == null) return;
            v.moveTo(p.getX() + 4, p.getY(), p.getZ() + 2, 0, 0);
            v.getPersistentData().putInt("xw_lvl", 150);
            v.addTag("xw_pack");
            lv.addFreshEntity(v);
            v.setTarget(flyer);
            vs[0] = v; vy[0] = v.getY();
            n[5] = com.xenowarriors.foes.FoeFlight.flyTicks;
        }), 50));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var v = vs[0];
            PackTests.check("distortion foes: past Lv 100 they fly after a flyer", v != null && com.xenowarriors.foes.FoeFlight.flyTicks > n[5] && v.getY() > vy[0] + 2,
                    v == null ? "no vessel" : "rose " + PackTests.f(v.getY() - vy[0]) + " ticks " + (com.xenowarriors.foes.FoeFlight.flyTicks - n[5]));
            PackTests.clear(p);
        }), 5));
        // locked on to something in the air: off after it
        final LivingEntity[] air = new LivingEntity[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            var f = PackTests.husk(p, 0, 7);
            f.setNoGravity(true);
            f.teleportTo(f.getX(), f.getY() + 7, f.getZ());
            n[6] = f.getId();
        }), 20));
        l.add(new Step(null, () -> {
            var e = mc.level.getEntity(n[6]);
            int before = com.xenowarriors.client.AirChase.leaps + com.xenowarriors.client.AirChase.takeoffs;
            boolean went = e instanceof net.minecraft.world.entity.LivingEntity le && com.xenowarriors.client.AirChase.chase(mc.player, le);
            PackTests.check("air chase: locked on to a flyer, you go up after it", went && com.xenowarriors.client.AirChase.leaps + com.xenowarriors.client.AirChase.takeoffs > before,
                    "entity " + e + " leaps " + com.xenowarriors.client.AirChase.leaps + " takeoffs " + com.xenowarriors.client.AirChase.takeoffs);
        }, 30));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (p.getAbilities().flying && p.isCreative()) { p.getAbilities().flying = false; p.onUpdateAbilities(); }
            PackTests.clear(p);
        }), 10));
        // the Sleeping Dog: snot bubbles asleep, wakes after a while ENRAGED (no knockback, dashing), then calms down
        final com.xenowarriors.foes.SleepingDogEntity[] dog = new com.xenowarriors.foes.SleepingDogEntity[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            var lv = p.serverLevel();
            var d = com.xenowarriors.foes.Foes.SLEEPING_DOG.get().create(lv);
            if (d == null) return;
            d.moveTo(p.getX() + 3, p.getY(), p.getZ() + 5, 180F, 0);
            d.getPersistentData().putInt("xw_lvl", 1);
            d.addTag("xw_pack");
            lv.addFreshEntity(d);
            var bait = PackTests.husk(p, -3, 9);
            d.setTarget(bait);
            dog[0] = d;
            n[7] = com.xenowarriors.foes.SleepingDogEntity.bubbles;
            com.xenowarriors.foes.SleepingDogEntity.testWakeAfter = 100;
        }), 90));
        l.add(new Step("sleeping_dog_asleep", () -> PackTests.server(p -> {
            var d = dog[0];
            PackTests.check("sleeping dog: asleep, it only blows snot bubbles", d != null && d.asleep() && com.xenowarriors.foes.SleepingDogEntity.bubbles > n[7],
                    d == null ? "no dog" : "asleep " + d.asleep() + " bubbles " + (com.xenowarriors.foes.SleepingDogEntity.bubbles - n[7]));
            n[7] = com.xenowarriors.foes.SleepingDogEntity.dashes;
        }), 60));
        l.add(new Step("sleeping_dog_enraged", () -> PackTests.server(p -> {
            var d = dog[0];
            if (d == null) return;
            PackTests.check("sleeping dog: after a while it wakes ENRAGED", d.enraged(), "state " + d.state());
            var before = d.getDeltaMovement();
            d.knockback(3, 1, 0);
            PackTests.check("sleeping dog: enraged, no knockback", d.getDeltaMovement().equals(before), before + " -> " + d.getDeltaMovement());
            PackTests.check("sleeping dog: ...and it dashes at them", com.xenowarriors.foes.SleepingDogEntity.dashes > n[7], "dashes " + (com.xenowarriors.foes.SleepingDogEntity.dashes - n[7]));
            d.rageEndForTest();
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var d = dog[0];
            com.xenowarriors.foes.SleepingDogEntity.testWakeAfter = -1;
            PackTests.check("sleeping dog: the rage wears off - an ordinary enemy", d != null && d.state() == com.xenowarriors.foes.SleepingDogEntity.NORMAL, d == null ? "" : "state " + d.state());
            PackTests.clear(p);
        }), 5));
        // the Full Moon Crystal
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("full moon crystal: the next full-moon midnight", com.xenowarriors.item.FullMoonCrystalItem.nextFullMoon(1000) == 18000
                    && com.xenowarriors.item.FullMoonCrystalItem.nextFullMoon(19000) == 8 * 24000 + 18000, "");
            var st = new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.FULL_MOON_CRYSTAL.get());
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, st);
            p.serverLevel().setDayTime(3 * 24000 + 6000);                     // (a day, not a full moon's)
            st.getItem().use(p.serverLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
            long t = p.serverLevel().getDayTime();
            PackTests.check("full moon crystal: it's midnight under a full moon", t % 24000 == 18000 && (t / 24000) % 8 == 0 && p.serverLevel().getMoonBrightness() >= 1F, "time " + t);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            p.serverLevel().setDayTime(t + 6000 + 1000);                       // (morning again for the rest)
        }), 5));
        // Spell Casters keep their distance, more so with company
        final net.minecraft.world.entity.Mob[] sc = new net.minecraft.world.entity.Mob[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.clear(p);
            var lv = p.serverLevel();
            var foe = PackTests.husk(p, 0, 4);
            var buddy = PackTests.husk(p, 2, 4);
            if (buddy instanceof net.minecraft.world.entity.Mob bm) bm.setTarget(foe);
            var e = com.xenowarriors.foes.Foes.ELEMENTALIST.get().create(lv);
            if (e == null) return;
            e.moveTo(foe.getX() + 1.5, foe.getY(), foe.getZ() + 1.5, 0, 0);
            e.getPersistentData().putInt("xw_lvl", 1);
            e.addTag("xw_pack");
            lv.addFreshEntity(e);
            e.setTarget(foe);
            sc[0] = e;
            n[7] = com.xenowarriors.foes.ElementalistEntity.backedOff;
        }), 80));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var e = sc[0];
            double d = e == null || e.getTarget() == null ? -1 : e.distanceTo(e.getTarget());
            PackTests.check("spell casters: they back off to fight from range", e != null && com.xenowarriors.foes.ElementalistEntity.backedOff > n[7] && d > 5,
                    "distance " + PackTests.f(d) + " backed off " + (com.xenowarriors.foes.ElementalistEntity.backedOff - n[7]));
            PackTests.clear(p);
        }), 5));
    }
}
