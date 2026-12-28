package com.xenowarriors.client.test;

import com.xenowarriors.bot.PartyBots;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.client.story.EpisodesScreen;
import com.xenowarriors.client.story.StoryDialogueScreen;
import com.xenowarriors.recarnet.Recarnet;
import com.xenowarriors.recarnet.Residents;
import com.xenowarriors.story.Episodes;
import com.xenowarriors.story.Story;
import com.xenowarriors.story.StoryDefs;
import com.xenowarriors.story.StoryRun;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.List;

/**
 * Focus "packeps": the show's people at home in the Recarnet (all of them there, not doubled with a bot, talking), the
 * character episodes' rules and menu, and every one of the 27 played through ("packepshome": without the playthrough).
 */
final class PackEpisodeTests {
    private PackEpisodeTests() {}

    private static final List<String> LEFT = new ArrayList<>(), OK = new ArrayList<>(), BAD = new ArrayList<>();
    private static String now;
    private static int rounds, wait;
    private static final java.util.Set<String> SEEN = new java.util.LinkedHashSet<>();

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.LOGAN), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.Seasons.set(p.server, 5);
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            StoryDefs.Path pd = StoryDefs.path(StoryDefs.EPISODES);
            StringBuilder bad = new StringBuilder();
            if (pd != null) for (StoryDefs.Mission m : pd.missions()) {
                if (CharacterType.byId(m.id()) == CharacterType.NONE || !m.id().equals(m.as())) bad.append(m.id()).append(" who; ");
                for (StoryDefs.Step st : m.steps()) {
                    if (!st.type().equals("flight") && !com.xenowarriors.story.StoryScenes.PLACES.contains(st.place())) bad.append(m.id()).append(" place ").append(st.place()).append("; ");
                    for (var w : st.waves()) for (var sp : w) {
                        Mob x = StoryRun.makeFoe(p.serverLevel(), sp, p.blockPosition());
                        if (x == null) bad.append(m.id()).append(" foe ").append(sp.e()).append("; "); else x.discard();
                    }
                }
            }
            PackTests.check("episodes: 27, each one's places and enemies are real", pd != null && pd.missions().size() == 27 && bad.isEmpty(), (pd == null ? 0 : pd.missions().size()) + " " + bad);
            PackTests.check("episodes: not one of the storylines", !StoryDefs.PATHS.containsKey(StoryDefs.EPISODES), "");
            com.xenowarriors.party.Bonds.set(p, "sam", 10, 0);
            String low = Episodes.why(p, "sam");
            com.xenowarriors.party.Bonds.set(p, "sam", 50, 0);
            PackTests.check("episodes: bond 50 opens one", low != null && Episodes.why(p, "sam") == null, "at 10: " + low + " | at 50: " + Episodes.why(p, "sam"));
            com.xenowarriors.karma.KarmaLevel.testLevel = 1_000_000_000;
            Story.sync(p);
        }), 20));
        home(mc, l);
        l.add(new Step(null, () -> mc.setScreen(new EpisodesScreen(null)), 20));
        l.add(new Step(null, () -> { if (mc.screen instanceof EpisodesScreen s) s.selectForTest("sam"); }, 20));
        l.add(new Step("eps_menu", () -> PackTests.check("episodes: the menu lists them", mc.screen instanceof EpisodesScreen s && s.countForTest() == 27, ""), 5));
        l.add(new Step(null, () -> { if (mc.screen instanceof EpisodesScreen s) s.selectForTest("kaeru"); }, 10));
        l.add(new Step("eps_menu_closed", () -> {}, 5));
        l.add(new Step(null, () -> mc.setScreen(new com.xenowarriors.client.menu.MainMenuScreen()), 20));
        l.add(new Step("eps_main_menu", () -> {}, 5));
        l.add(new Step(null, () -> PackTests.server(StoryRun::openMenu), 20));
        l.add(new Step("eps_story_menu", () -> {}, 5));
        l.add(new Step(null, () -> mc.setScreen(null), 5));
        perk(l);
        if (!String.valueOf(System.getenv("XW_UITEST_FOCUS")).startsWith("packepshome")) play(mc, l);
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.karma.KarmaLevel.testLevel = -1), 5));
        l.add(new Step(null, () -> PackTests.log("done"), 5));
    }

    // ------------------------------------------------------------------ at home

    private static void home(Minecraft mc, List<Step> l) {
        // place, where to stand, who should be there
        Object[][] at = {
                {"farm_store", Recarnet.VILLAGE_X + 43, Recarnet.VILLAGE_Y + 1, Recarnet.VILLAGE_Z + 7, 0F, "fox_girl,mikiko,kaeru,zane,chase"},
                {"farm_yard", Recarnet.VILLAGE_X + 48, Recarnet.VILLAGE_Y + 1, Recarnet.VILLAGE_Z + 20, 20F, "fox_girl,mikiko,kaeru,zane,chase"},
                {"dojo", Recarnet.VILLAGE_X - 46, Recarnet.VILLAGE_Y + 1, Recarnet.VILLAGE_Z + 24, 180F, "garry,stevie"},
                {"yuri_hq", -165, Recarnet.BASE_Y - 24, 160, 90F, "yuri,ultima"},
                {"hotel", 48 + 27, Recarnet.BASE_Y + 1, -2 * 48 + 27 + 3, 0F, "npc:gale"},
                {"sp_hideout", -1, 253, -100, 180F, "rhalix,sam,max,technica,kyrie"},
                {"palace", 0, 253, -9, 180F, "athrea,ranrea,sainea,koixea"}};
        for (Object[] a : at) {
            double x = (Integer) a[1] + 0.5, y = (Integer) a[2], z = (Integer) a[3] + 0.5;
            float yaw = (Float) a[4];
            l.add(new Step(null, () -> PackTests.server(p -> {
                var rec = p.server.getLevel(Recarnet.LEVEL);
                p.setInvulnerable(true);
                if (rec != null) { rec.setDayTime(5000); p.teleportTo(rec, x, y, z, yaw, 6F); }
            }), 200));
            l.add(new Step(null, () -> { mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(CameraType.FIRST_PERSON); mc.player.setYRot(yaw); mc.player.setXRot(6F); }, 60));
            l.add(new Step("home_" + a[0], () -> PackTests.server(p -> {
                StringBuilder s = new StringBuilder();
                boolean all = true;
                for (String w : ((String) a[5]).split(",")) {
                    var e = Residents.hereForTest(p.serverLevel(), w);
                    all &= e != null && e.isAlive();
                    s.append(w).append(e == null ? " -" : " " + e.blockPosition().toShortString()).append("; ");
                }
                PackTests.check("at home: " + a[0], all, s.toString());
            }), 5));
            l.add(new Step(null, () -> {
                if (mc.level != null) for (var e : mc.level.entitiesForRendering()) if (e instanceof com.xenowarriors.bot.PartyBotEntity b && b.distanceTo(mc.player) < 9)
                    PackTests.log("facing " + b.character().getId() + " yaw " + (int) b.getYRot() + " head " + (int) b.getYHeadRot() + " body " + (int) b.yBodyRot + " to you " + (int) Math.toDegrees(Math.atan2(-(mc.player.getX() - b.getX()), mc.player.getZ() - b.getZ())));
            }, 2));
        }
        final int[] n = new int[2];
        // a bot of someone: not at home; then back
        l.add(new Step(null, () -> PackTests.server(p -> {
            var rec = p.server.getLevel(Recarnet.LEVEL);
            if (rec != null) p.teleportTo(rec, Recarnet.VILLAGE_X + 48.5, Recarnet.VILLAGE_Y + 1, Recarnet.VILLAGE_Z + 20.5, 0F, 0F);
            for (String k : new String[]{"kaeru"}) com.xenowarriors.bot.OffDuty.setForTest(p, CharacterType.byId(k), com.xenowarriors.bot.OffDuty.Act.NONE, p.level().getGameTime() + 100000, null);
            PartyBots.add(p, new String[]{"kaeru"});
        }), 60));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("at home: someone in your party isn't", PartyBots.bots(p).size() == 1 && Residents.hereForTest(p.serverLevel(), "kaeru") == null && Residents.hereForTest(p.serverLevel(), "mikiko") != null, "bots " + PartyBots.bots(p).size());
            for (var b : PartyBots.bots(p)) b.discard();
        }), 60));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("at home: and back once they've left it", Residents.hereForTest(p.serverLevel(), "kaeru") != null, "");
            com.xenowarriors.party.Bonds.set(p, "fox_girl", 60, 0);
            Residents.talkForTest(p, "fox_girl");
        }), 20));
        l.add(new Step("home_talk", () -> PackTests.check("at home: Fox Girl offers her episode", mc.screen instanceof StoryDialogueScreen, "" + mc.screen), 5));
        l.add(new Step(null, () -> { mc.setScreen(null); mc.options.hideGui = false; PackTests.server(PackTests::arena); }, 40));
    }

    // ------------------------------------------------------------------ the reward

    private static void perk(List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            var foe = net.minecraft.world.entity.EntityType.HUSK.create(p.serverLevel());
            if (foe == null) return;
            foe.getPersistentData().putInt("xw_lvl", 1);
            foe.moveTo(p.getX() + 3, p.getY(), p.getZ());
            foe.setNoAi(true);
            p.serverLevel().addFreshEntity(foe);
            String ult = com.xenowarriors.skill.SkillPool.ultimates(CharacterType.LOGAN).get(0).skill().getId();
            int b0 = Episodes.boosted;
            com.xenowarriors.combat.SkillContext.callSkill(p, ult, () -> foe.hurt(p.damageSources().playerAttack(p), 2F));
            int before = Episodes.boosted - b0;
            Episodes.finishForTest(p, "logan");
            foe.invulnerableTime = 0;
            com.xenowarriors.combat.SkillContext.callSkill(p, ult, () -> foe.hurt(p.damageSources().playerAttack(p), 2F));
            foe.invulnerableTime = 0;
            int ultHits = Episodes.boosted - b0;
            com.xenowarriors.combat.SkillContext.callSkill(p, "some_other_skill", () -> foe.hurt(p.damageSources().playerAttack(p), 2F));
            PackTests.check("episodes: once it's done their ultimate hits harder - and only that", before == 0 && ultHits == 1 && Episodes.boosted - b0 == 1, ult + " before " + before + " after " + ultHits + " other " + (Episodes.boosted - b0 - ultHits));
            foe.discard();
        }), 10));
    }

    // ------------------------------------------------------------------ all of them, played

    private static void play(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            LEFT.clear(); OK.clear(); BAD.clear(); now = null;
            for (StoryDefs.Mission m : StoryDefs.path(StoryDefs.EPISODES).missions()) { LEFT.add(m.id()); com.xenowarriors.party.Bonds.set(p, m.id(), 60, 0); }
        }), 10));
        for (int i = 0; i < 2300; i++) l.add(new Step(null, () -> {
            if (LEFT.isEmpty() && now == null) return;
            if (mc.screen instanceof StoryDialogueScreen d) { d.testNext(now != null && now.length() % 2 == 0 ? 1 : 0); return; }
            PackTests.server(PackEpisodeTests::tick);
        }, 4));
        l.add(new Step(null, () -> PackTests.check("episodes: every one of them can be played to its end", OK.size() == 27 && BAD.isEmpty(), "done " + OK.size() + " stuck " + BAD + " left " + LEFT), 5));
    }

    private static void tick(ServerPlayer p) {
        com.xenowarriors.story.StoryCards.skipped(p, 0);
        p.setInvulnerable(true);
        if (now == null) {
            if (LEFT.isEmpty() || wait-- > 0) return;
            now = LEFT.remove(0); rounds = 0; SEEN.clear();
            p.setHealth(p.getMaxHealth());
            Episodes.start(p, now);
            boolean as = ModCapabilities.getType(p) == CharacterType.byId(now);
            if (!StoryRun.inRun(p) || !as) { PackTests.log("episode " + now + ": didn't start (as " + ModCapabilities.getType(p) + ", why " + Episodes.why(p, now) + ")"); BAD.add(now); StoryRun.quit(p, null); now = null; wait = 10; }
            return;
        }
        rounds++;
        String step = StoryRun.stepForTest(p);
        if (step.length() > 1) SEEN.add(step.replaceAll(" wave.*", ""));
        if (!StoryRun.inRun(p)) {
            boolean ok = Episodes.done(p, now);
            PackTests.log("episode " + now + ": " + (ok ? "finished" : "ENDED WITHOUT FINISHING") + " after " + rounds + " - " + SEEN);
            (ok ? OK : BAD).add(now);
            now = null; wait = 10;
            return;
        }
        if (rounds > 260) { PackTests.log("episode " + now + ": STUCK at " + step + " foes " + StoryRun.testFoes(p).size() + " - " + SEEN); BAD.add(now); StoryRun.quit(p, null); now = null; wait = 10; return; }
        if (step.startsWith("rhythm")) { com.xenowarriors.game.Rhythm.cancel(p); StoryRun.skipStepForTest(p); return; }
        if (step.startsWith("run")) {
            var c = com.xenowarriors.story.StoryRaces.courseForTest(p);
            if (c != null) p.connection.teleport(c.origin().getX() + 0.5, c.origin().getY() + 1, c.finishZ() + 1.5, 0F, 0F);
            return;
        }
        var t = com.xenowarriors.story.StoryVehicles.trackForTest(p);
        if (t != null) { if (com.xenowarriors.story.StoryVehicles.goneForTest(p)) p.connection.teleport(t.origin().getX() + 0.5, t.origin().getY() + 22, t.finishZ() + 1.5, 0F, 0F); return; }
        for (Mob m : StoryRun.testFoes(p)) m.hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
    }
}
