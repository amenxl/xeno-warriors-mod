package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * Dec 20's skill systems: fatigue and Middle Click Cooldown Change (as Stevie), Ultimate Cooldown Change (as Mikiko),
 * the Party Popper and Picnic Basket, the Karma Damage stat and a strike's Karma finisher.
 */
final class PackSkillTests {
    private PackSkillTests() {}

    static void build(Minecraft mc, List<Step> l) {
        final int[] n = new int[6];
        // fatigue: the middle click skill used 8 times in 20 s rests; with the ability the middle click moves on
        l.add(new Step(null, () -> UiTest.character(CharacterType.STEVIE), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            com.xenowarriors.recarnet.AuroraSecurity.testOff = true;
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            p.setYRot(0F); p.setXRot(0F); p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0F, 0F);
            PackTests.husk(p, 0, 5);
            com.xenowarriors.apl.Apl.setForTest(p, com.xenowarriors.apl.Apl.Ability.MID_SWAP, 1);
            com.xenowarriors.skill.SkillLevels.setForTest(p, "karma_blast", 1, 1);
            com.xenowarriors.skill.SkillManager.resetCooldowns(p);
            com.xenowarriors.toggle.Toggles.setRl(p, "karma_blast");
            n[0] = com.xenowarriors.skill.Fatigue.fatigued; n[1] = com.xenowarriors.skill.Fatigue.midSwaps;
            for (int i = 0; i < 8; i++) com.xenowarriors.skill.ServerScheduler.later(i * 40, () -> com.xenowarriors.toggle.Toggles.useRl(p));
        }), 340));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("fatigue: 8 middle clicks in 20 s - it rests", com.xenowarriors.skill.Fatigue.fatigued > n[0], "fatigued " + (com.xenowarriors.skill.Fatigue.fatigued - n[0]));
            PackTests.check("middle click cooldown change: it moves on to the other one", com.xenowarriors.skill.Fatigue.midSwaps > n[1] && "disco_kick".equals(com.xenowarriors.toggle.Toggles.rlSkill(p)),
                    "now " + com.xenowarriors.toggle.Toggles.rlSkill(p));
            com.xenowarriors.toggle.Toggles.setRl(p, "karma_blast");
        }), 10));
        // Ultimate Cooldown Change (Mikiko: Blazing Wind, then Hekublade Rain)
        l.add(new Step(null, () -> UiTest.character(CharacterType.MIKIKO), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.apl.Apl.setForTest(p, com.xenowarriors.apl.Apl.Ability.ULT_SWAP, 1);
            com.xenowarriors.skill.SkillManager.resetCooldowns(p);
            com.xenowarriors.skill.SkillManager.setUltimate(p, 0);
            n[2] = com.xenowarriors.skill.Fatigue.ultSwaps;
            com.xenowarriors.skill.SkillManager.useSkill(p, com.xenowarriors.skill.SkillManager.ULTIMATE_SLOT);
        }), 60));
        l.add(new Step(null, () -> PackTests.server(p -> {
            int choice = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).map(d -> d.ultChoice(CharacterType.MIKIKO)).orElse(-1);
            PackTests.check("ultimate cooldown change: used, the next ultimate takes the slot", com.xenowarriors.skill.Fatigue.ultSwaps > n[2] && choice != 0,
                    "swaps " + (com.xenowarriors.skill.Fatigue.ultSwaps - n[2]) + " choice " + choice);
            com.xenowarriors.skill.SkillManager.resetCooldowns(p);
            com.xenowarriors.apl.Apl.setForTest(p, com.xenowarriors.apl.Apl.Ability.ULT_SWAP, 0);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        }), 80));
        // the Party Popper and the Picnic Basket: an event with your bots, right now
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.clear(p);
            p.getPersistentData().remove("xw_bot_rejoin_garry");
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.GARRY, null);
            if (b != null) b.moveTo(p.getX() + 2, p.getY(), p.getZ(), 0, 0);
            n[3] = com.xenowarriors.bot.EventItems.started;
            String no = com.xenowarriors.bot.EventItems.start(p, true);
            PackTests.check("party popper: a party starts right away", no == null && com.xenowarriors.bot.BotPartyTime.active(p), "why " + no);
        }), 20));
        l.add(new Step("event_party", () -> PackTests.server(p -> {
            com.xenowarriors.bot.BotPartyTime.endForTest(p);
            String no = com.xenowarriors.bot.EventItems.start(p, false);
            PackTests.check("picnic basket: a picnic starts right away", no == null && com.xenowarriors.bot.BotPicnic.active(p), "why " + no);
        }), 20));
        l.add(new Step("event_picnic", () -> PackTests.server(p -> {
            com.xenowarriors.bot.BotPicnic.endForTest(p);
            PackTests.check("event items: both counted", com.xenowarriors.bot.EventItems.started - n[3] == 2, "started " + (com.xenowarriors.bot.EventItems.started - n[3]));
        }), 10));
        // Karma Damage: Karma skills level it, strikes don't; a strike's Karma finisher
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.clear(p);
            var h = PackTests.husk(p, 0, 3);
            com.xenowarriors.stats.KarmaPower.setForTest(p, 5);
            n[4] = com.xenowarriors.stats.KarmaPower.ups; n[5] = com.xenowarriors.skill.StrikeFinish.finishers;
            for (int i = 0; i < 40; i++) com.xenowarriors.combat.SkillContext.callSkill(p, "karma_blast", () -> { h.invulnerableTime = 0; return h.hurt(p.damageSources().indirectMagic(p, p), 30F); });
            int afterKarma = com.xenowarriors.stats.KarmaPower.ups - n[4];
            int lv0 = com.xenowarriors.stats.KarmaPower.level(p);
            var h2 = PackTests.husk(p, 2, 3);                                    // (a fresh one: the Karma blasts may have finished the first)
            h2.getPersistentData().putInt("xw_lvl", 1);
            for (int i = 0; i < 10; i++) com.xenowarriors.combat.SkillContext.callSkill(p, "haymaker", () -> { h2.invulnerableTime = 0; return h2.hurt(p.damageSources().playerAttack(p), 30F); });
            PackTests.check("karma damage: Karma skills level it", afterKarma > 0, "ups " + afterKarma);
            PackTests.check("karma damage: ...strikes don't", com.xenowarriors.stats.KarmaPower.level(p) == lv0, "level " + lv0 + " -> " + com.xenowarriors.stats.KarmaPower.level(p));
        }), 25));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("strikes: a Karma finisher at the end", com.xenowarriors.skill.StrikeFinish.finishers > n[5], "finishers " + (com.xenowarriors.skill.StrikeFinish.finishers - n[5]) + " last " + com.xenowarriors.skill.StrikeFinish.last);
            com.xenowarriors.recarnet.AuroraSecurity.testOff = false;
            PackTests.clear(p);
        }), 5));
    }
}
