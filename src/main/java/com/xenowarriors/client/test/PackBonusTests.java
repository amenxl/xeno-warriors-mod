package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.story.BonusQuests;
import com.xenowarriors.story.BonusSends;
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
        }), 5));
        for (String kind : BonusQuests.bossesForTest()) {                              // (every boss there can be, one at a time: beaten, its drops in the bag)
            final int[] h = new int[2];
            l.add(new Step(null, () -> PackTests.server(p -> {
                h[0] = inBag(p); h[1] = 0;
                var m = BonusQuests.bossForTest(p, kind);
                if (m == null) { PackTests.log("bonus boss " + kind + ": not made"); return; }
                m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.HEART_OF_THE_SEA));
                m.setDropChance(net.minecraft.world.entity.EquipmentSlot.OFFHAND, 2F);
                h[1] = m.getId();
                m.kill();
                PackTests.log("bonus boss " + kind + ": right after, hp " + m.getHealth() + " removed " + m.isRemoved() + " bag +" + (inBag(p) - h[0]));
            }), 30));
            if (kind.endsWith("marluxia")) for (int again = 0; again < 3; again++)     // (he hangs on at 1 HP the first time: his second phase)
                l.add(new Step(null, () -> PackTests.server(p -> {
                    if (p.serverLevel().getEntity(h[1]) instanceof net.minecraft.world.entity.LivingEntity m && m.isAlive() && m.getHealth() > 0) { m.invulnerableTime = 0; m.kill(); PackTests.log("bonus boss " + kind + ": again, hp " + m.getHealth()); }
                }), 30));
            l.add(new Step(null, () -> PackTests.server(p -> {
                if (h[1] == 0) return;
                var m = p.serverLevel().getEntity(h[1]);
                int lying = p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(64)).size();
                PackTests.check("bonus missions: what " + kind + " drops goes into the Mission Bag", BonusQuests.in(p) && (inBag(p) > h[0] || kind.endsWith("marluxia")) && lying == 0,   // (Kingdom Keys gives Marluxia no drops at all)
                        "bag +" + (inBag(p) - h[0]) + " on the ground " + lying + " still there " + (m != null && m.isAlive()));
            }), 3));
        }
        l.add(new Step(null, () -> PackTests.server(p -> {
            for (var m : BonusQuests.foesForTest(p)) { PackTests.log("bonus finale: beating " + m.getName().getString()); m.kill(); }
            com.xenowarriors.compat.MissionBag.take(p, s -> s.is(net.minecraft.world.item.Items.HEART_OF_THE_SEA), 64);
        }), 60));     // (it looks once a second)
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
        sends(mc, l);
        l.add(new Step(null, () -> PackTests.log("done"), 5));
    }

    private static void level(net.minecraft.server.level.ServerPlayer p, String key, int lv) {
        p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> {
            var c = d.charStats.getCompound(key);
            c.putIntArray("lv", new int[]{lv, lv, lv});
            d.charStats.put(key, c);
        });
    }

    private static int inBag(net.minecraft.server.level.ServerPlayer p) { return com.xenowarriors.compat.MissionBag.count(p, s -> true); }

    /** Sending characters on them (story.BonusSends). */
    private static void sends(Minecraft mc, List<Step> l) {
        final int[] n = new int[4];
        final long[] m = new long[2];
        l.add(new Step(null, () -> PackTests.server(p -> {
            long need = BonusQuests.quest(10).need();
            int none = BonusSends.chance(1, 1, BonusQuests.quest(200).need()), low = BonusSends.chance(need / 4, 1, need), half = BonusSends.chance(need / 2, 1, need), even = BonusSends.chance(need, 1, need), sure = BonusSends.chance(need * 3 / 2 + 1, 1, need), two = BonusSends.chance(need / 2, 2, need);
            PackTests.check("sending: the chance goes up with Karma Level, and with more characters", none == 0 && low > 0 && low < half && half < even && even == 80 && sure == 100 && two > half, none + " " + low + " " + half + " " + even + " " + sure + " two " + two);
            boolean loot = true; int most = 0;
            for (int i : new int[]{1, 7, 60, 130, 200}) { var a = BonusSends.lootForTest(p, i); loot &= !a.isEmpty() && a.stream().noneMatch(net.minecraft.world.item.ItemStack::isEmpty); most = Math.max(most, a.size()); PackTests.log("loot " + i + ": " + a); }
            PackTests.check("sending: every kind of mission has drops, and they fit the bag", loot && most < 54, "most stacks " + most);
            for (var b : com.xenowarriors.bot.PartyBots.bots(p)) b.discard();
            level(p, "kaeru", 60); level(p, "rhalix", 40); level(p, "zane", 1);
            for (String k : new String[]{"kaeru", "rhalix", "zane"}) com.xenowarriors.bot.OffDuty.setForTest(p, CharacterType.byId(k), com.xenowarriors.bot.OffDuty.Act.NONE, p.level().getGameTime() + 100000, null);
            com.xenowarriors.bot.PartyBots.add(p, new String[]{"kaeru"});
            BonusQuests.setDoneForTest(p, 10, false);
            n[0] = inBag(p); m[0] = com.xenowarriors.economy.Money.get(p);
        }), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean me = !BonusSends.send(p, 10, List.of("mikiko")), weak = !BonusSends.send(p, 200, List.of("zane"));
            boolean ok = BonusSends.send(p, 10, List.of("kaeru", "rhalix"));
            boolean twice = !BonusSends.send(p, 11, List.of("rhalix")), same = !BonusSends.send(p, 10, List.of("zane"));
            PackTests.check("sending: not who you're playing, not with no chance, not someone already away", me && weak && ok && twice && same, me + " " + weak + " " + ok + " " + twice + " " + same + " why rhalix: " + BonusSends.why(p, "rhalix"));
            PackTests.check("sending: a teammate leaves the team, and both are away", com.xenowarriors.bot.PartyBots.bots(p).isEmpty() && BonusSends.away(p, "kaeru") && BonusSends.away(p, "rhalix")
                    && com.xenowarriors.bot.OffDuty.act(p, CharacterType.RHALIX) == com.xenowarriors.bot.OffDuty.Act.BONUS, com.xenowarriors.bot.OffDuty.status(p, CharacterType.RHALIX));
            com.xenowarriors.bot.PartyBots.add(p, new String[]{"rhalix"});
            com.xenowarriors.bot.OffDuty.simulate(p, CharacterType.RHALIX, 30, p.level().getGameTime(), p.getRandom());
            PackTests.check("sending: they can't join in the middle of it, and stay on it", com.xenowarriors.bot.PartyBots.bots(p).isEmpty() && com.xenowarriors.bot.OffDuty.act(p, CharacterType.RHALIX) == com.xenowarriors.bot.OffDuty.Act.BONUS, "");
            com.xenowarriors.story.Story.sync(p);
        }), 20));
        l.add(new Step(null, () -> { var s = new com.xenowarriors.client.story.BonusQuestScreen(null); mc.setScreen(s); s.selectForTest(10); }, 10));
        l.add(new Step("bonus_team_out", () -> {}, 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            n[1] = com.xenowarriors.bot.PartyBots.statLevel(p, CharacterType.RHALIX, com.xenowarriors.stats.Stat.ATTACK);
            BonusSends.testRoll = 0;
            BonusSends.finishForTest(p, 10);
            PackTests.check("sending: a win - Money for you and its drops in the Mission Bag", com.xenowarriors.economy.Money.get(p) - m[0] >= 2 * BonusQuests.quest(10).money() && inBag(p) > n[0], "money +" + (com.xenowarriors.economy.Money.get(p) - m[0]) + " bag +" + (inBag(p) - n[0]));
            PackTests.check("sending: the one who was with you is back with you, the other is free", com.xenowarriors.bot.PartyBots.bots(p).size() == 1 && com.xenowarriors.bot.PartyBots.bots(p).get(0).character() == CharacterType.KAERU
                    && !BonusSends.away(p, "rhalix") && com.xenowarriors.bot.OffDuty.act(p, CharacterType.RHALIX) == com.xenowarriors.bot.OffDuty.Act.NONE, "bots " + com.xenowarriors.bot.PartyBots.bots(p).size());
            PackTests.check("sending: their win is your clear", BonusQuests.done(p, 10), "");
            long had = com.xenowarriors.economy.Money.get(p);
            BonusSends.send(p, 10, List.of("rhalix")); BonusSends.finishForTest(p, 10);
            long paid = com.xenowarriors.economy.Money.get(p) - had, one = BonusQuests.quest(10).money();
            PackTests.check("sending: only the first clear pays double", paid >= one && paid < 2 * one, "second win +" + paid + ", a clear pays " + one);
            n[0] = inBag(p); m[0] = com.xenowarriors.economy.Money.get(p);
            BonusSends.testRoll = 100;                                                // (never under the chance)
            boolean ok = BonusSends.send(p, 30, List.of("rhalix"));
            BonusSends.finishForTest(p, 30);
            PackTests.check("sending: a loss - no Money, no drops, and they have to recover", ok && com.xenowarriors.economy.Money.get(p) == m[0] && inBag(p) == n[0] && "Recovering".equals(BonusSends.why(p, "rhalix")), "sent " + ok + " why " + BonusSends.why(p, "rhalix"));
            BonusSends.testRoll = null;
            boolean again = BonusSends.send(p, 10, List.of("kaeru"));
            BonusSends.recall(p, 10);
            PackTests.check("sending: called back - they're with you again, nothing earned", again && !BonusSends.away(p, "kaeru") && com.xenowarriors.bot.PartyBots.bots(p).size() == 1 && inBag(p) == n[0], "sent " + again);
            com.xenowarriors.story.Story.sync(p);
        }), 30));
        l.add(new Step(null, () -> mc.setScreen(new com.xenowarriors.client.story.BonusSendScreen(new com.xenowarriors.client.story.BonusQuestScreen(null), 30)), 20));
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.story.BonusSendScreen s) s.toggle("zane"); }, 30));
        l.add(new Step("bonus_send_weak", () -> { if (mc.screen instanceof com.xenowarriors.client.story.BonusSendScreen s) PackTests.check("sending: the screen lists everyone, and shows the chance", s.cardsForTest() > 5 && s.pickedForTest() == 1, "cards " + s.cardsForTest() + " chance " + s.chance()); }, 5));
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.story.BonusSendScreen s) { int was = s.chance(); s.bestForTest(); PackTests.check("sending: Best team has the better chance", s.chance() > was && s.pickedForTest() <= BonusSends.MAX_TEAM, was + " -> " + s.chance()); } }, 30));
        l.add(new Step("bonus_send_best", () -> {}, 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var q = BonusQuests.quest(4);                                       // (the Floating Isles: Skylanders)
            var log = com.xenowarriors.client.story.StoryClient.state.getList("sendLog", 10);
            PackTests.check("sending: a place suits some characters more", BonusSends.suitsText(q).contains("Skylanders") && BonusSends.chance(BonusSends.counts(q, q.need() / 2, 8), 1, q.need()) > BonusSends.chance(BonusSends.counts(q, q.need() / 2, 0), 1, q.need()),
                    q.area() + ": " + BonusSends.suitsText(q));
            PackTests.check("sending: the board has how the last ones went", log.size() >= 3 && log.stream().anyMatch(t -> ((net.minecraft.nbt.CompoundTag) t).getString("how").equals("win")) && log.stream().anyMatch(t -> ((net.minecraft.nbt.CompoundTag) t).getString("how").equals("loss")), "log " + log.size());
            BonusSends.send(p, 11, List.of("kaeru")); BonusSends.send(p, 12, List.of("zane", "sam", "ultima"));
            com.xenowarriors.story.Story.sync(p);
        }), 20));
        l.add(new Step(null, () -> mc.setScreen(new com.xenowarriors.client.story.MissionBoardScreen(null)), 20));
        l.add(new Step("bonus_board", () -> {}, 5));
        l.add(new Step(null, () -> PackTests.server(p -> { for (int k : new int[]{11, 12}) BonusSends.recall(p, k); }), 10));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> { for (var b : com.xenowarriors.bot.PartyBots.bots(p)) b.discard(); }); }, 5));
    }
}
