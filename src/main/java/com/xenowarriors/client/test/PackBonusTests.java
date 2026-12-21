package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.story.BonusQuests;
import net.minecraft.client.Minecraft;

import java.util.List;

/** Bonus missions (focus "packbonus"): the 200, their Karma Levels, one played through - its finale's Parallel character - and the menu. */
final class PackBonusTests {
    private PackBonusTests() {}

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.MIKIKO), 40));
        final long[] money = new long[1];
        final int[] n = new int[4];
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean rising = true, named = true;
            for (int i = 2; i <= BonusQuests.COUNT; i++) rising &= BonusQuests.karma(i) > BonusQuests.karma(i - 1);
            for (int i = 1; i <= BonusQuests.COUNT; i++) named &= BonusQuests.quest(i) != null && !BonusQuests.quest(i).name().isBlank();
            PackTests.check("bonus missions: 200 of them, Karma Level 5,000 up to 1,000,000,000, always rising, every one named",
                    BonusQuests.karma(1) == 5_000L && BonusQuests.karma(200) == 1_000_000_000L && rising && named && BonusQuests.quest(201) == null,
                    "first " + BonusQuests.karma(1) + " 100th " + BonusQuests.karma(100) + " last " + BonusQuests.karma(200) + " rising " + rising);
            PackTests.check("bonus missions: every 5th has a Parallel character, every 25th three", BonusQuests.quest(5).rivals() == 1 && BonusQuests.quest(25).rivals() == 3 && BonusQuests.quest(7).rivals() == 0, "");
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.karma.KarmaLevel.testLevel = Math.max(0, BonusQuests.quest(1).need() - 1);   // (just under what mission 1 needs)
            String why1 = BonusQuests.why(p, 1);
            boolean refused = !BonusQuests.start(p, 1) && !BonusQuests.in(p);
            if (!refused) { PackTests.log("bonus: mission 1 started at Karma Level 1000 - why " + why1 + " creative " + p.isCreative() + " kl " + com.xenowarriors.karma.KarmaLevel.of(p) + " need " + BonusQuests.quest(1).need()); BonusQuests.quit(p); }
            com.xenowarriors.karma.KarmaLevel.testLevel = 1_000_000;
            boolean tooHigh = !BonusQuests.start(p, 200);
            BonusQuests.setDoneForTest(p, 5, false);
            money[0] = com.xenowarriors.economy.Money.get(p);
            n[0] = BonusQuests.made; n[1] = BonusQuests.rivalsMade; n[2] = BonusQuests.cleared;
            boolean ok = BonusQuests.start(p, 5);
            PackTests.check("bonus missions: not without the Karma Level for it, and they start with it", refused && tooHigh && ok && BonusQuests.in(p), "refused " + refused + " 200 refused " + tooHigh + " started " + ok);
        }), 60));
        l.add(new Step("bonus_arena", () -> PackTests.server(p -> {
            PackTests.check("bonus missions: taken to its arena, random enemies coming", com.xenowarriors.story.SideArenas.is(p.level()) && BonusQuests.made > n[0] && !BonusQuests.foesForTest(p).isEmpty(),
                    "in arena " + com.xenowarriors.story.SideArenas.is(p.level()) + " made " + (BonusQuests.made - n[0]) + " foes " + BonusQuests.foesForTest(p).size());
            for (var m : BonusQuests.foesForTest(p)) PackTests.log("bonus foe: " + m.getType() + " " + m.getName().getString() + " lvl " + m.getPersistentData().getInt(com.xenowarriors.story.StoryRun.FOE_LEVEL));
            BonusQuests.skipToFinaleForTest(p);
        }), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var foes = BonusQuests.foesForTest(p);
            var rival = foes.stream().filter(BonusQuests::rival).findFirst().orElse(null);
            PackTests.check("bonus missions: the finale - a boss and a Parallel character after you", BonusQuests.finaleForTest(p) && rival instanceof com.xenowarriors.bot.PartyBotEntity && BonusQuests.rivalsMade > n[1] && foes.size() >= 2,
                    "finale " + BonusQuests.finaleForTest(p) + " foes " + foes.size() + " rival " + (rival == null ? "none" : rival.getName().getString()));
            if (rival != null) { p.teleportTo(rival.getX() + 3, rival.getY(), rival.getZ()); p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, rival.getEyePosition()); }
        }), 140));
        l.add(new Step("bonus_parallel", () -> PackTests.server(p -> {
            var rival = BonusQuests.foesForTest(p).stream().filter(BonusQuests::rival).findFirst().orElse(null);
            PackTests.check("bonus missions: a Parallel character stays (nobody's bot, it isn't sent away) and goes for you", rival != null && rival.isAlive() && rival.tickCount > 100 && rival.getTarget() == p,
                    rival == null ? "gone" : "alive " + rival.isAlive() + " ticks " + rival.tickCount + " target " + rival.getTarget());
            n[3] = rival == null ? 0 : 1;
            for (var m : BonusQuests.foesForTest(p)) m.kill();
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("bonus missions: beat the finale and it's cleared - first time double pay, back where you were",
                    !BonusQuests.in(p) && BonusQuests.cleared > n[2] && BonusQuests.done(p, 5) && com.xenowarriors.economy.Money.get(p) - money[0] >= 2 * BonusQuests.quest(5).money() && !com.xenowarriors.story.SideArenas.is(p.level()),
                    "in " + BonusQuests.in(p) + " cleared " + (BonusQuests.cleared - n[2]) + " done " + BonusQuests.done(p, 5) + " money +" + (com.xenowarriors.economy.Money.get(p) - money[0]) + " arena " + com.xenowarriors.story.SideArenas.is(p.level()));
            com.xenowarriors.story.Story.sync(p);
        }), 60));
        l.add(new Step(null, () -> { var s = new com.xenowarriors.client.story.BonusQuestScreen(null); mc.setScreen(s); }, 10));
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.story.BonusQuestScreen b) b.selectForTest(5); }, 10));
        l.add(new Step("bonus_menu", () -> PackTests.check("bonus missions: the menu is up", mc.screen instanceof com.xenowarriors.client.story.BonusQuestScreen, "" + mc.screen), 5));
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.story.BonusQuestScreen b) b.selectForTest(200); }, 10));
        l.add(new Step("bonus_menu_200", () -> {}, 5));
        l.add(new Step(null, () -> {
            mc.setScreen(null);
            PackTests.server(p -> { com.xenowarriors.karma.KarmaLevel.testLevel = -1; BonusQuests.setDoneForTest(p, 5, false); PackTests.arena(p); });
        }, 10));
        l.add(new Step(null, () -> PackTests.log("done"), 5));
    }
}
