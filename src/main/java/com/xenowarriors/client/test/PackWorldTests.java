package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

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
    }
}
