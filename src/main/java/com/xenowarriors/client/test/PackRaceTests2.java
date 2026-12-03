package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.stats.Stat;
import com.xenowarriors.story.StoryRaces;
import com.xenowarriors.story.StoryRun;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * (focus "packraces") Races and timed runs: racing Zane on the farm course (pictures of the course, the countdown and
 * the race) - beating him gives a Speed level, losing to a fast racer gives nothing; a timed run (Delivery Dash) made in
 * time moves the mission on, one out of time fails it; the bigger battle places get their parkour spots.
 */
final class PackRaceTests2 {
    private PackRaceTests2() {}

    static void build(Minecraft mc, List<Step> l) {
        int[] speed0 = {0};
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.Seasons.set(p.server, 3);
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.RHALIX);
            speed0[0] = com.xenowarriors.stats.Stats.level(p, Stat.SPEED);
            StoryRaces.testRacerSpeed = 1.0;                                      // (a slow Zane: you win)
            StoryRaces.race(p, "zane", List.of(p));
        }), 30));
        l.add(new Step(null, () -> { mc.options.hideGui = false; mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }, 5));
        l.add(new Step("race_countdown", () -> PackTests.server(p -> PackTests.check("race: on the course, the racer beside you",
                StoryRaces.courseForTest(p) != null && StoryRaces.racerForTest(p) != null, "")), 50));
        l.add(new Step("race_go", () -> {}, 40));
        l.add(new Step("race_running", () -> PackTests.server(p -> {
            var r = StoryRaces.racerForTest(p);
            var c = StoryRaces.courseForTest(p);
            PackTests.check("race: the racer runs the course", r != null && c != null && r.getZ() > c.origin().getZ() + 3, r == null ? "no racer" : "z " + PackTests.f(r.getZ() - c.origin().getZ()));
            var end = new net.minecraft.world.phys.Vec3(c.origin().getX() + 0.5, c.origin().getY() + 1, c.finishZ() + 1.5);
            p.connection.teleport(end.x, end.y, end.z, 0F, 0F);               // (straight to the finish)
        }), 20));
        l.add(new Step(null, () -> {}, 80));
        l.add(new Step("race_won", () -> PackTests.server(p -> {
            int now = com.xenowarriors.stats.Stats.level(p, Stat.SPEED);
            PackTests.check("race: beat Zane - +1 Speed level, back where you were", now == speed0[0] + 1 && !com.xenowarriors.story.SideArenas.is(p.level()) && !StoryRaces.busy(p),
                    "speed " + speed0[0] + " -> " + now + " in " + p.level().dimension().location() + " won " + StoryRaces.racesWon);
        }), 5));
        // a fast racer: you lose (nothing)
        l.add(new Step(null, () -> PackTests.server(p -> { StoryRaces.testRacerSpeed = 60.0; speed0[0] = com.xenowarriors.stats.Stats.level(p, Stat.SPEED); StoryRaces.race(p, "mikiko", List.of(p)); }), 160));
        l.add(new Step(null, () -> {}, 60));
        l.add(new Step("race_lost", () -> PackTests.server(p -> {
            PackTests.check("race: lost to a faster Mikiko - no reward", com.xenowarriors.stats.Stats.level(p, Stat.SPEED) == speed0[0] && StoryRaces.racesLost >= 1 && !StoryRaces.busy(p),
                    "lost " + StoryRaces.racesLost + " busy " + StoryRaces.busy(p));
            StoryRaces.testRacerSpeed = Double.NaN;
        }), 5));
        // a timed run: Delivery Dash's run step
        l.add(new Step(null, () -> PackTests.server(p -> { p.setGameMode(net.minecraft.world.level.GameType.CREATIVE); com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.RHALIX);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            StoryRun.testStep(p, "mikiko", "m3x", 1); }), 80));
        l.add(new Step("run_course", () -> PackTests.server(p -> {
            var c = StoryRaces.courseForTest(p);
            PackTests.check("timed run: on its course with a clock", c != null && StoryRun.stepForTest(p).startsWith("run"), StoryRun.stepForTest(p));
            if (c != null) p.connection.teleport(c.origin().getX() + 0.5, c.origin().getY() + 1, c.finishZ() + 1.5, 0F, 0F);
        }), 90));
        l.add(new Step("run_done", () -> PackTests.server(p -> PackTests.check("timed run: made it - the mission moves on", StoryRaces.runsDone >= 1 && StoryRun.stepForTest(p).startsWith("scene"),
                StoryRun.stepForTest(p) + " done " + StoryRaces.runsDone)), 5));
        l.add(new Step(null, () -> PackTests.server(p -> StoryRun.quit(p, null)), 40));
        // out of time: failed
        l.add(new Step(null, () -> PackTests.server(p -> StoryRun.testStep(p, "mikiko", "m3x", 1)), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var c = StoryRaces.courseForTest(p);
            StoryRaces.expireForTest(p);
        }), 90));
        l.add(new Step("run_failed", () -> PackTests.server(p -> PackTests.check("timed run: out of time - the mission's failed", StoryRaces.runsFailed >= 1 && !StoryRun.inRun(p),
                "failed " + StoryRaces.runsFailed + " in run " + StoryRun.inRun(p))), 5));
        // the bigger battle places: parkour spots
        l.add(new Step(null, () -> PackTests.server(p -> StoryRun.testPlace(p, "battlefield", List.of("rhalix"))), 60));
        l.add(new Step("parkour_battlefield", () -> PackTests.check("battle places: parkour spots built", com.xenowarriors.story.StoryScenes.parkourSpots > 0, "spots " + com.xenowarriors.story.StoryScenes.parkourSpots), 3));
        l.add(new Step(null, () -> { PackTests.server(p -> StoryRun.quit(p, null)); mc.options.setCameraType(CameraType.FIRST_PERSON); }, 30));
    }
}
