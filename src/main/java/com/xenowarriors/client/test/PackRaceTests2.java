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
            StoryRaces.setBeatenForTest(p, "zane", 9);                            // (his top level: the first win there gives a Speed level)
            StoryRaces.race(p, "zane", List.of(p));
            PackTests.check("race levels: you race the next level you haven't beaten", StoryRaces.levelForTest(p) == 10, "level " + StoryRaces.levelForTest(p));
        }), 30));
        l.add(new Step(null, () -> { mc.options.hideGui = false; mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }, 5));
        l.add(new Step("race_countdown", () -> PackTests.server(p -> PackTests.check("race: on the course, the racer beside you",
                StoryRaces.courseForTest(p) != null && StoryRaces.racerForTest(p) != null, "")), 50));
        l.add(new Step("race_go", () -> {}, 40));
        l.add(new Step("race_running", () -> PackTests.server(p -> {
            var r = StoryRaces.racerForTest(p);
            var c = StoryRaces.courseForTest(p);
            PackTests.check("race: the racer runs the course", r != null && c != null && r.getZ() > c.origin().getZ() + 2, r == null ? "no racer" : "z " + PackTests.f(r.getZ() - c.origin().getZ()));
            var end = new net.minecraft.world.phys.Vec3(c.origin().getX() + 0.5, c.origin().getY() + 1, c.finishZ() + 1.5);
            p.connection.teleport(end.x, end.y, end.z, 0F, 0F);               // (straight to the finish)
        }), 20));
        l.add(new Step(null, () -> {}, 80));
        l.add(new Step("race_won", () -> PackTests.server(p -> {
            int now = com.xenowarriors.stats.Stats.level(p, Stat.SPEED);
            PackTests.check("race: beat Zane - +1 Speed level, back where you were", now == speed0[0] + 1 && !com.xenowarriors.story.SideArenas.is(p.level()) && !StoryRaces.busy(p),
                    "speed " + speed0[0] + " -> " + now + " in " + p.level().dimension().location() + " won " + StoryRaces.racesWon);
            PackTests.check("race levels: level 10 beaten - a rematch only in 10 minutes", StoryRaces.beaten(p, "zane") == 10 && StoryRaces.topWait(p, "zane") > 20 * 60 * 9, "wait " + StoryRaces.topWait(p, "zane"));
            PackTests.check("race levels: each level faster (Lv 1 80%, Lv 10 125%)", Math.abs(StoryRaces.levelMult(1) - 0.8) < 1e-6 && Math.abs(StoryRaces.levelMult(10) - 1.25) < 1e-6 && StoryRaces.levelMult(5) > StoryRaces.levelMult(4), "");
            StoryRaces.setBeatenForTest(p, "zane", 0);
        }), 5));
        l.add(new Step("race_rematch", () -> PackTests.server(p -> {
            PackTests.check("race: after it, the racer offers the next level right away (no warping back) - or, at the top level, says when", com.xenowarriors.story.StorySides.rematchOffers + com.xenowarriors.story.StorySides.rematchWaits > 0,
                    "offers " + com.xenowarriors.story.StorySides.rematchOffers + " waits " + com.xenowarriors.story.StorySides.rematchWaits);
            com.xenowarriors.story.StorySides.rematchDone(p, "rerace:zane|mikiko", 1);   // (not now)
            PackTests.check("race: 'Not now' - no race", !StoryRaces.busy(p), "");
        }), 5));
        l.add(new Step(null, () -> mc.setScreen(null), 5));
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
        // races in the other storylines: their own racers and course looks, longer against faster racers, new obstacles
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("races: every storyline has racers from its hub", StoryRaces.racesIn("sr", "senju") && StoryRaces.racesIn("rhalix", "lexy") && StoryRaces.racesIn("gov", "kyle")
                    && StoryRaces.racesIn("s2_royals", "athrea") && !StoryRaces.racesIn("sr", "zane"), "");
            PackTests.check("races: faster racers, longer courses (100 / 160 / 220)", StoryRaces.lengthFor("yuri") == 100 && StoryRaces.lengthFor("lexy") == 160 && StoryRaces.lengthFor("senju") == 220,
                    StoryRaces.lengthFor("yuri") + "/" + StoryRaces.lengthFor("lexy") + "/" + StoryRaces.lengthFor("senju"));
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.RHALIX);
            StoryRaces.testRacerSpeed = Double.NaN;
            StoryRaces.race(p, "senju", List.of(p), "sr");
        }), 60));
        l.add(new Step("race_sky_long", () -> PackTests.server(p -> {
            var c = StoryRaces.courseForTest(p);
            boolean ladder = false, ice = false, quartz = false;
            if (c != null) for (int z = 0; z <= c.length(); z++) for (int x = -4; x <= 4; x++) for (int y = 0; y <= 4; y++) {
                var st = p.serverLevel().getBlockState(c.origin().offset(x, y, z));
                if (st.is(net.minecraft.world.level.block.Blocks.LADDER)) ladder = true;
                if (st.is(net.minecraft.world.level.block.Blocks.PACKED_ICE)) ice = true;
                if (st.is(net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK) || st.is(net.minecraft.world.level.block.Blocks.QUARTZ_PILLAR)) quartz = true;
            }
            PackTests.check("races: Senju's sky course is 220 long, quartz, with the new obstacles (ladder wall, ice)", c != null && c.length() == 220 && quartz && ladder && ice,
                    c == null ? "no course" : "len " + c.length() + " quartz " + quartz + " ladder " + ladder + " ice " + ice);
            if (c != null) p.connection.teleport(c.origin().getX() + 0.5, c.origin().getY() + 1, c.finishZ() + 1.5, 0F, 0F);
        }), 80));
        l.add(new Step("race_sky_done", () -> {}, 5));

        // a zip line: climb the tower, grab the line, ride it over three obstacles; and Rhalix flies now and then
        final int[] zr = new int[4];
        l.add(new Step(null, () -> PackTests.server(p -> {
            StoryRaces.testRacerSpeed = Double.NaN;
            StoryRaces.setBeatenForTest(p, "rhalix", 0);
            zr[0] = com.xenowarriors.story.ParkourCourse.zipRides; zr[1] = StoryRaces.racerFlights;
            zr[2] = com.xenowarriors.story.ParkourCourse.caught; zr[3] = com.xenowarriors.story.ParkourCourse.unstuck;
            StoryRaces.race(p, "rhalix", List.of(p), "rhalix");
        }), 80));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var c = StoryRaces.courseForTest(p);
            if (c == null || c.zips().isEmpty()) { PackTests.check("zip lines: on the course", false, c == null ? "no course" : "no zips"); return; }
            int zs = c.zips().get(0);
            p.connection.teleport(c.origin().getX() + com.xenowarriors.story.ParkourCourse.ZIP_X + 0.5, c.origin().getY() + com.xenowarriors.story.ParkourCourse.ZIP_TOP - 0.9, c.origin().getZ() + zs + 0.5, 0F, 0F);
        }), 4));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (!net.minecraftforge.fml.ModList.get().isLoaded("parcool")) return;
            var c = StoryRaces.courseForTest(p);
            boolean hooks = c != null && !c.zips().isEmpty() && net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(p.level().getBlockState(c.origin().offset(com.xenowarriors.story.ParkourCourse.ZIP_X, com.xenowarriors.story.ParkourCourse.ZIP_Y, c.zips().get(0))).getBlock()).getPath().contains("zipline_hook");
            PackTests.check("zip lines: ParCool's own hooks and rope (it's installed)", hooks && com.xenowarriors.story.ParcoolZip.strung > 0, "hooks " + hooks + " ropes " + com.xenowarriors.story.ParcoolZip.strung);
        }), 1));
        l.add(new Step("zip_riding", () -> PackTests.server(p -> PackTests.check("zip lines: grabbed at the top of the tower - riding it", com.xenowarriors.story.ParkourCourse.zipping(p) && com.xenowarriors.story.ParkourCourse.zipRides > zr[0],
                "rides " + (com.xenowarriors.story.ParkourCourse.zipRides - zr[0]) + " y " + PackTests.f(p.getY()))), 60));      // (the ride's about 37 ticks: wait till it's over)
        l.add(new Step(null, () -> PackTests.server(p -> {
            var c = StoryRaces.courseForTest(p);
            PackTests.check("zip lines: carried well on down the course, then let go", c != null && !com.xenowarriors.story.ParkourCourse.zipping(p) && p.getZ() > c.origin().getZ() + c.zips().get(0) + 20 && !p.isNoGravity(),
                    c == null ? "" : "z " + PackTests.f(p.getZ() - c.origin().getZ()) + " zipping " + com.xenowarriors.story.ParkourCourse.zipping(p));
            // (the user got stuck in the floor at the end of one: the ride never catches, and you land on the floor, not in it)
            boolean free = p.level().noCollision(p, p.getBoundingBox());
            PackTests.check("zip lines: rode the whole line without catching on it, and landed standing on the floor (not inside it)",
                    c != null && free && com.xenowarriors.story.ParkourCourse.caught == zr[2] && com.xenowarriors.story.ParkourCourse.unstuck == zr[3],
                    "free " + free + " caught " + (com.xenowarriors.story.ParkourCourse.caught - zr[2]) + " lifted out " + (com.xenowarriors.story.ParkourCourse.unstuck - zr[3]) + " y " + (c == null ? "" : PackTests.f(p.getY() - c.origin().getY())));
        }), 120));
        l.add(new Step("race_rhalix_flies", () -> PackTests.server(p -> {
            PackTests.check("races: Rhalix flies now and then for a burst of speed", StoryRaces.racerFlights > zr[1], "flights " + (StoryRaces.racerFlights - zr[1]));
            var c = StoryRaces.courseForTest(p);
            if (c != null) p.connection.teleport(c.origin().getX() + 0.5, c.origin().getY() + 1, c.finishZ() + 1.5, 0F, 0F);
        }), 80));
        l.add(new Step(null, () -> PackTests.server(p -> StoryRaces.setBeatenForTest(p, "rhalix", 0)), 5));

        // the bigger battle places: parkour spots
        l.add(new Step(null, () -> PackTests.server(p -> StoryRun.testPlace(p, "battlefield", List.of("rhalix"))), 60));
        l.add(new Step("parkour_battlefield", () -> PackTests.check("battle places: parkour spots built", com.xenowarriors.story.StoryScenes.parkourSpots > 0, "spots " + com.xenowarriors.story.StoryScenes.parkourSpots), 3));
        l.add(new Step(null, () -> { PackTests.server(p -> StoryRun.quit(p, null)); mc.options.setCameraType(CameraType.FIRST_PERSON); }, 30));
        vehicles(mc, l);
        tricks(mc, l);
    }

    /** Racers use their abilities mid-race; Yuri's course is her VR room and she rewrites the floor ahead of you. */
    static void tricks(Minecraft mc, List<Step> l) {
        int[] u0 = {0};
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.RHALIX);
            StoryRaces.testRacerSpeed = 2.0;                                      // (slow: she stays behind you)
            u0[0] = StoryRaces.tricksUsed();
            StoryRaces.race(p, "yuri", List.of(p));
        }), 60));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var c = StoryRaces.courseForTest(p);
            if (c != null) p.connection.teleport(c.origin().getX() + 0.5, c.origin().getY() + 1, c.origin().getZ() + 4.5, 0F, 0F);
        }), 220));
        l.add(new Step("race_yuri_vr", () -> PackTests.server(p -> {
            var c = StoryRaces.courseForTest(p);
            boolean vr = c != null && (p.level().getBlockState(c.origin().offset(2, 0, 3)).is(net.minecraft.world.level.block.Blocks.CYAN_CONCRETE)
                    || p.level().getBlockState(c.origin().offset(2, 0, 3)).is(net.minecraft.world.level.block.Blocks.WHITE_CONCRETE));
            PackTests.check("races: Yuri's course is her VR room, and she uses her VR Override mid-race", vr && StoryRaces.tricksUsed() > u0[0], "vr " + vr + " tricks " + (StoryRaces.tricksUsed() - u0[0]));
            StoryRaces.expireForTest(p);
            StoryRaces.testRacerSpeed = Double.NaN;
        }), 100));
        l.add(new Step(null, () -> mc.setScreen(null), 5));
    }

    /** The story's vehicle segments: a getaway drive with Gov cars chasing, and a flight (fly / helicopter / run). */
    static void vehicles(Minecraft mc, List<Step> l) {
        int[] c0 = new int[8];
        // --- the drive: Escape Keys (gov g2), step 4
        l.add(new Step(null, () -> PackTests.server(p -> {
            StoryRun.testDiff = 2;                                                  // (Hard: faster)
            c0[0] = com.xenowarriors.story.StoryVehicles.started; c0[1] = com.xenowarriors.story.StoryVehicles.rams; c0[2] = com.xenowarriors.story.StoryVehicles.wrecks;
            c0[3] = com.xenowarriors.story.StoryVehicles.won;
            StoryRun.testStep(p, "gov", "g2", 4);
        }), 10));
        l.add(new Step("drive_countdown", () -> PackTests.server(p -> {
            var t = com.xenowarriors.story.StoryVehicles.trackForTest(p);
            boolean truck = p.getVehicle() instanceof com.xenowarriors.vehicle.VehicleEntity v && v.kind == com.xenowarriors.vehicle.VehicleKind.GOV_TRUCK && v.story();
            long lim = com.xenowarriors.story.StoryVehicles.limitForTest(p);
            PackTests.check("drive: a getaway in the patients' truck, on its own walled track", com.xenowarriors.story.StoryVehicles.started == c0[0] + 1 && t != null && !t.flight() && truck,
                    "track " + (t == null ? "-" : t.id()) + " riding " + (p.getVehicle() == null ? "-" : p.getVehicle().getType().toShortString()));
            PackTests.check("drive: harder difficulty - less time (Hard: 76% of 85s), a faster truck", lim == Math.round(85 * 20 * StoryRaces.DIFF_TIME[2])
                    && p.getVehicle() instanceof com.xenowarriors.vehicle.VehicleEntity v2 && Math.abs(v2.topSpeed() - v2.kind.maxSpeed * StoryRaces.DIFF_SPEED[2]) < 1e-4, "limit " + lim);
        }), 75));
        l.add(new Step(null, () -> {}, 50));
        l.add(new Step("drive_chasers", () -> PackTests.server(p -> {
            var t = com.xenowarriors.story.StoryVehicles.trackForTest(p);
            var cs = com.xenowarriors.story.StoryVehicles.chasersForTest(p);
            boolean gateDown = t != null && p.level().getBlockState(t.origin().offset(0, 1, com.xenowarriors.story.VehicleTrack.GATE_Z)).isAir();
            boolean driven = !cs.isEmpty() && cs.stream().allMatch(v -> v.getFirstPassenger() instanceof com.xenowarriors.gov.GovAgentEntity);
            PackTests.check("drive: GO - the wall's down and Government cars come after you", gateDown && cs.size() >= 3 && driven, "gate " + gateDown + " chasers " + cs.size() + " driven " + driven);
            // one right behind you: it rams
            if (!cs.isEmpty() && p.getVehicle() != null) { var v = cs.get(0); v.teleportTo(p.getVehicle().getX(), p.getVehicle().getY(), p.getVehicle().getZ() - 4.5); }
        }), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("drive: a chaser that catches you rams your vehicle", com.xenowarriors.story.StoryVehicles.rams > c0[1], "rams " + (com.xenowarriors.story.StoryVehicles.rams - c0[1]));
            if (p.getVehicle() instanceof com.xenowarriors.vehicle.VehicleEntity v) v.hurt(p.level().damageSources().generic(), 10000F);   // (wrecked)
        }), 60));
        l.add(new Step("drive_wrecked", () -> PackTests.server(p -> {
            var t = com.xenowarriors.story.StoryVehicles.trackForTest(p);
            long drops = p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(40)).size();
            PackTests.check("drive: wrecked - nothing drops, a fresh truck at your checkpoint", com.xenowarriors.story.StoryVehicles.wrecks > c0[2] && drops == 0
                    && p.getVehicle() instanceof com.xenowarriors.vehicle.VehicleEntity v && v.story() && v.isAlive(), "wrecks " + (com.xenowarriors.story.StoryVehicles.wrecks - c0[2]) + " drops " + drops + " riding " + (p.getVehicle() != null));
            if (t != null) { p.stopRiding(); p.connection.teleport(t.origin().getX() + 0.5, t.origin().getY() + 1, t.finishZ() + 1.5, 0F, 0F); }   // (straight to the finish)
        }), 30));
        l.add(new Step("drive_done", () -> PackTests.server(p -> {
            int vs = p.level().getEntitiesOfClass(com.xenowarriors.vehicle.VehicleEntity.class, p.getBoundingBox().inflate(800), com.xenowarriors.vehicle.VehicleEntity::story).size();
            PackTests.check("drive: got away - the mission moves on, the vehicles are gone", com.xenowarriors.story.StoryVehicles.won > c0[3] && !com.xenowarriors.story.StoryVehicles.busy(p) && vs == 0
                    && StoryRun.stepForTest(p).startsWith("scene"), "won " + (com.xenowarriors.story.StoryVehicles.won - c0[3]) + " step " + StoryRun.stepForTest(p) + " vehicles left " + vs);
            StoryRun.quit(p, null);
        }), 10));
        // --- the flight: Through the Portal (rhalix r2), step 1 - as Zane (no wings, no wind): a helicopter or run
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.ZANE);
            c0[4] = com.xenowarriors.story.StoryVehicles.padsUsed; c0[5] = com.xenowarriors.story.StoryVehicles.chosenRun; c0[6] = com.xenowarriors.story.StoryVehicles.chosenHeli;
            StoryRun.testStep(p, "rhalix", "r2", 1);
        }), 20));
        l.add(new Step("flight_ask", () -> PackTests.server(p -> {
            var t = com.xenowarriors.story.StoryVehicles.trackForTest(p);
            boolean fly = com.xenowarriors.story.StoryVehicles.canFly(p);
            PackTests.check("flight: someone who can't fly gets asked - helicopter or run", t != null && t.flight() && !fly && com.xenowarriors.story.StoryVehicles.modeForTest(p) == null,
                    "track " + (t == null ? "-" : t.id()) + " canFly " + fly + " mode " + com.xenowarriors.story.StoryVehicles.modeForTest(p));
            com.xenowarriors.story.StoryVehicles.choice(p, 1);                     // run
        }), 5));
        l.add(new Step(null, () -> mc.setScreen(null), 70));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var t = com.xenowarriors.story.StoryVehicles.trackForTest(p);
            if (t != null) p.connection.teleport(t.origin().getX() + 0.5, t.origin().getY() + 1, t.origin().getZ() + 21.5, 0F, 0F);   // (onto the first speed pad)
        }), 10));
        l.add(new Step("flight_pad", () -> PackTests.server(p -> {
            var sp = p.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED);
            PackTests.check("flight: running it - a speed pad gives a burst of speed (stronger on Hard)", "run".equals(com.xenowarriors.story.StoryVehicles.modeForTest(p)) && com.xenowarriors.story.StoryVehicles.padsUsed > c0[4]
                    && sp != null && sp.getAmplifier() == 3, "mode " + com.xenowarriors.story.StoryVehicles.modeForTest(p) + " pads " + (com.xenowarriors.story.StoryVehicles.padsUsed - c0[4]) + " speed " + (sp == null ? "-" : sp.getAmplifier()));
            com.xenowarriors.story.StoryVehicles.expireForTest(p);                // (out of time: it starts over - asked again? no: still running)
        }), 5));
        l.add(new Step(null, () -> {}, 10));
        l.add(new Step("flight_retry", () -> PackTests.server(p -> {
            var t = com.xenowarriors.story.StoryVehicles.trackForTest(p);
            PackTests.check("flight: out of time - the segment starts over (the mission doesn't fail)", com.xenowarriors.story.StoryVehicles.busy(p) && StoryRun.inRun(p) && t != null && p.getZ() < t.origin().getZ() + 6,
                    "busy " + com.xenowarriors.story.StoryVehicles.busy(p) + " z " + (t == null ? "" : PackTests.f(p.getZ() - t.origin().getZ())));
            StoryRun.quit(p, null);
            StoryRun.testStep(p, "rhalix", "r2", 1);
            com.xenowarriors.story.StoryVehicles.choice(p, 0);                     // helicopter this time
        }), 10));
        l.add(new Step(null, () -> mc.setScreen(null), 5));
        l.add(new Step("flight_heli", () -> PackTests.server(p -> {
            boolean heli = p.getVehicle() instanceof com.xenowarriors.vehicle.VehicleEntity v && v.kind == com.xenowarriors.vehicle.VehicleKind.HELICOPTER && v.story();
            PackTests.check("flight: or take a helicopter", heli && "heli".equals(com.xenowarriors.story.StoryVehicles.modeForTest(p)) && com.xenowarriors.story.StoryVehicles.chosenHeli > c0[6], "heli " + heli);
            StoryRun.quit(p, null);
            // and as Rhalix (wings): he flies it - flight lent for it, taken back after if it isn't his anyway
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.RHALIX);
            StoryRun.testStep(p, "rhalix", "r2", 1);
        }), 10));
        l.add(new Step(null, () -> {}, 70));                                  // (past the countdown: before GO you're held at the line)
        l.add(new Step("flight_fly", () -> PackTests.server(p -> {
            PackTests.check("flight: a winged character flies it (no question asked)", "fly".equals(com.xenowarriors.story.StoryVehicles.modeForTest(p)) && p.getAbilities().mayfly,
                    "mode " + com.xenowarriors.story.StoryVehicles.modeForTest(p) + " mayfly " + p.getAbilities().mayfly);
            var t = com.xenowarriors.story.StoryVehicles.trackForTest(p);
            if (t != null) p.connection.teleport(t.origin().getX() + 0.5, t.origin().getY() + 22, t.finishZ() + 1.5, 0F, 0F);   // (through the gold ring)
        }), 80));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("flight: through the gold ring - the mission moves on", !com.xenowarriors.story.StoryVehicles.busy(p) && StoryRun.stepForTest(p).startsWith("scene"), "step " + StoryRun.stepForTest(p));
            StoryRun.quit(p, null);
            StoryRun.testDiff = -1;
        }), 20));
    }
}
