package com.xenowarriors.client.test;

import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.client.story.StoryCinematic;
import com.xenowarriors.client.story.StoryDialogueScreen;
import com.xenowarriors.compat.epicfight.EfRage;
import com.xenowarriors.story.Story;
import com.xenowarriors.story.StoryRun;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * (focus "packcine") Story cutscenes: the camera on whoever's talking, black bars, no HUD, a picture of each shot; holding
 * Backspace skips it and gives the camera back. A warrior named Sam gets Sam's reaction (the namesake Easter egg). And
 * Rage: hit by two enemies at once.
 */
final class PackCineTests {
    private PackCineTests() {}

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.Seasons.set(p.server, 3);
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            var d = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).orElse(null);
            var s = new com.xenowarriors.you.YouSlot(); s.name = "Sam"; s.race = com.xenowarriors.character.Race.HUMAN; s.element = com.xenowarriors.ka.Element.FIRE;
            d.youSlots[6] = s;
            com.xenowarriors.character.CharacterManager.setYou(p, 6);
            com.xenowarriors.you.YouRaces.apply(p);
            Story.reset(p);
        }), 30));
        l.add(new Step(null, () -> { mc.setScreen(null); mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.hideGui = false;
            StoryRun.testCine = true; PackTests.server(p -> { Story.start(p); Story.pick(p, "rhalix"); }); }, 20));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(StoryRun::begin); }, 60));
        l.add(new Step("cine_open", () -> PackTests.check("cine: a story scene plays as a cutscene", StoryCinematic.active() && mc.screen instanceof StoryDialogueScreen
                && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK, "active " + StoryCinematic.active() + " screen " + mc.screen + " shot " + StoryCinematic.lastShot), 3));
        for (int k = 1; k <= 6; k++) {
            l.add(new Step(null, () -> { if (mc.screen instanceof StoryDialogueScreen d) d.testNext(0); }, 25));
            int kk = k;
            l.add(new Step("cine_line" + kk, () -> PackTests.log("cine line " + kk + " shot " + StoryCinematic.lastShot + " speaker " + StoryCinematic.lastSpeaker), 2));
        }
        l.add(new Step(null, () -> {
            PackTests.check("cine: the camera changes shots with the speakers", StoryCinematic.shots >= 5, "shots " + StoryCinematic.shots);
            PackTests.check("egg: a warrior named Sam gets Sam's reaction", com.xenowarriors.story.StoryNamesakes.shown >= 1, "shown " + com.xenowarriors.story.StoryNamesakes.shown);
            StoryDialogueScreen.testSkip = true;
        }, 30));
        l.add(new Step("cine_skipped", () -> {
            StoryDialogueScreen.testSkip = false;
            PackTests.check("cine: holding Backspace skips it (your camera's back)", !StoryCinematic.active() && StoryCinematic.skipped >= 1
                    && mc.options.getCameraType() == CameraType.FIRST_PERSON, "active " + StoryCinematic.active() + " skipped " + StoryCinematic.skipped + " cam " + mc.options.getCameraType());
        }, 3));
        // the mission's awards: MVP (you) with bonus XP; story enemies have the mission's set level
        l.add(new Step("cine_awards", () -> PackTests.server(p -> {
            var foes = StoryRun.testFoes(p);
            int lv = foes.isEmpty() ? -1 : com.xenowarriors.scaling.EnemyScaling.level(foes.get(0));
            com.xenowarriors.story.StoryAwards.addForTest(p, p, "dealt", 500F);
            com.xenowarriors.story.StoryAwards.addForTest(p, p, "taken", 40F);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.story.StoryAwards.awardForTest(p);
            PackTests.check("awards: MVP and Most Damage Taken, with bonus XP", "Sam".equals(com.xenowarriors.story.StoryAwards.LAST.get("MVP"))
                    && com.xenowarriors.story.StoryAwards.LAST.containsKey("Most Damage Taken") && com.xenowarriors.story.StoryAwards.lastXp > 0,
                    "" + com.xenowarriors.story.StoryAwards.LAST + " xp " + com.xenowarriors.story.StoryAwards.lastXp);
            PackTests.log("story foe level " + lv + " (foes " + foes.size() + ")");
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        }), 5));
        l.add(new Step(null, () -> { mc.setScreen(null); StoryRun.testCine = false; PackTests.server(p -> StoryRun.quit(p, null)); }, 40));
        l.add(new Step(null, () -> PackTests.check("cine: everything's back after (HUD, camera)", !StoryCinematic.active() && !mc.options.hideGui
                && mc.options.getCameraType() == CameraType.FIRST_PERSON, "hide " + mc.options.hideGui + " cam " + mc.options.getCameraType()), 3));
        // Rage
        l.add(new Step(null, () -> { PackTests.log("rage: starting, screen " + mc.screen); mc.setScreen(null); }, 100));   // (a pause screen would hold the server; and 3 s of spawn protection after leaving the story place)
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); EfRage.resetForTest(p);
            var a = PackTests.husk(p, 2, 0); var b = PackTests.husk(p, -2, 0);
            PackTests.log("rage: difficulty " + p.level().getDifficulty() + " invulnerable " + p.getAbilities().invulnerable + " story " + (com.xenowarriors.story.StoryRun.runOf(p) != null));
            p.server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);   // (peaceful: a mob's hit does nothing)
            p.getAbilities().invulnerable = false;
            p.removeAllEffects(); p.invulnerableTime = 0;
            // (in the test world every hit on the tester is called off before it lands - another mod, not ours - so the
            // hits are handed to Rage the way the game does: as the hurt events they are)
            var s1 = p.damageSources().mobAttack(a); var s2 = p.damageSources().mobAttack(b);
            boolean h1 = !net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingHurtEvent(p, s1, 1F));
            boolean h2 = !net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingHurtEvent(p, s2, 1F));
            PackTests.log("rage: zane " + com.xenowarriors.skill.ffr.ZaneProjection.active(p) + " journey " + com.xenowarriors.journey.Journey.inRun(p));
            PackTests.log("rage hits " + h1 + " " + h2 + " creative " + p.isCreative() + " rages " + EfRage.rages);
        }), 30));
        l.add(new Step("rage", () -> PackTests.server(p -> {
            PackTests.check("rage: hit by two at once", EfRage.raging(p) && EfRage.cooldownLeft(p) > EfRage.COOLDOWN_TICKS, "raging " + EfRage.raging(p) + " cool " + EfRage.cooldownLeft(p) + " rages " + EfRage.rages);
            PackTests.clear(p); p.setHealth(p.getMaxHealth());
        }), 3));
        l.add(new Step(null, () -> PackTests.log("rage: done"), 60));
    }
}
