package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.character.Seasons;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.client.rhythm.DojoPracticeScreen;
import com.xenowarriors.client.rhythm.RhythmScreen;
import com.xenowarriors.skill.SkillManager;
import com.xenowarriors.skill.SkillPool;
import com.xenowarriors.skill.ffr.DiscoDojo;
import com.xenowarriors.skill.ffr.DiscoTraining;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;

import java.util.List;

/** (focus "packdisco") Komatsu Norio's lessons: talk, dance, pass or fail, the Dance Kick for Mikiko early - saved, season-locked, shown right. */
final class PackDiscoTests {
    private PackDiscoTests() {}

    static int kick(List<SkillPool.Entry> l) { for (int i = 0; i < l.size(); i++) if (l.get(i).skill().getId().equals("dance_kick")) return i; return -1; }
    static boolean has(ServerPlayer p) {
        var l = SkillPool.of(p); int i = kick(l);
        return i >= 0 && SkillPool.available(l.get(i), com.xenowarriors.stats.Stats.characterLevel(p), false, Seasons.highest(p.server));
    }
    static boolean equipped(ServerPlayer p) {
        int k = kick(SkillPool.of(p));
        return p.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> { for (int v : d.loadout(CharacterType.MIKIKO)) if (v == k) return true; return false; }).orElse(false);
    }
    static void talk(ServerPlayer p) {
        var h = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(p.serverLevel());
        h.setLook("komatsu"); h.setNoAi(true); h.addTag(DiscoDojo.KOMATSU_TAG);
        h.moveTo(p.getX(), p.getY(), p.getZ() + 2, 180F, 0F);
        p.serverLevel().addFreshEntity(h);
        p.interactOn(h, InteractionHand.MAIN_HAND);
        h.discard();
    }

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.MIKIKO);
            p.setGameMode(GameType.SURVIVAL);
            DiscoTraining.testAnywhere = true;
            Seasons.set(p.server, 1);
        }), 40));
        l.add(new Step(null, () -> PackTests.server(PackDiscoTests::talk), 20));
        l.add(new Step(null, () -> PackTests.check("disco: Season 3 locked - no lessons come up", !(mc.screen instanceof DojoPracticeScreen), "screen " + mc.screen), 2));
        l.add(new Step(null, () -> PackTests.server(p -> {
            Seasons.set(p.server, 3);
            PackTests.check("disco: before the lessons the Dance Kick is locked", !has(p), "lv " + com.xenowarriors.stats.Stats.characterLevel(p));
            SkillManager.setSlot(p, 1, kick(SkillPool.of(p)));
            PackTests.check("disco: ...and can't be equipped", !equipped(p), "");
        }), 40));
        l.add(new Step(null, () -> PackTests.server(PackDiscoTests::talk), 20));
        l.add(new Step("disco_lessons_new", () -> PackTests.check("disco: talking to Komatsu brings up his lessons", mc.screen instanceof DojoPracticeScreen, "screen " + mc.screen), 10));
        l.add(new Step(null, () -> { if (mc.screen != null) mc.screen.onClose(); }, 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            int s = DiscoTraining.started;
            DiscoTraining.start(p, "2"); DiscoTraining.start(p, "9"); DiscoTraining.start(p, "-1"); DiscoTraining.start(p, "x");
            PackTests.check("disco: a lesson can't be skipped to", DiscoTraining.started == s, "started " + (DiscoTraining.started - s));
            DiscoTraining.start(p, "0");
            PackTests.check("disco: lesson 1 starts", DiscoTraining.started == s + 1, "started " + (DiscoTraining.started - s));
        }), 80));
        l.add(new Step("disco_lesson_playing", () -> PackTests.check("disco: the rhythm game is up", mc.screen instanceof RhythmScreen, "screen " + mc.screen), 10));
        l.add(new Step(null, () -> PackTests.server(com.xenowarriors.game.Rhythm::cancel), 20));
        l.add(new Step(null, () -> { if (mc.screen != null) mc.screen.onClose(); }, 20));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("disco: stopping halfway passes nothing", DiscoTraining.done(p) == 0, "done " + DiscoTraining.done(p));
            DiscoTraining.finish(p, 0, 49.9F);
            PackTests.check("disco: just short isn't a pass", DiscoTraining.done(p) == 0, "done " + DiscoTraining.done(p));
            DiscoTraining.finish(p, 0, 50F); DiscoTraining.finish(p, 0, 100F); DiscoTraining.finish(p, 1, 61F);
            PackTests.check("disco: passed in order, one again doesn't count twice", DiscoTraining.done(p) == 2 && !has(p), "done " + DiscoTraining.done(p) + " kick " + has(p));
            DiscoTraining.sync(p, true);
        }), 20));
        l.add(new Step("disco_lessons_half", () -> PackTests.check("disco: the screen knows two are passed", DiscoTraining.clientDone == 2, "client " + DiscoTraining.clientDone), 10));
        l.add(new Step(null, () -> { if (mc.screen != null) mc.screen.onClose(); }, 5));
        l.add(new Step(null, () -> PackTests.server(p -> { DiscoTraining.finish(p, 2, 80F); DiscoTraining.finish(p, 3, 75F); }), 12));
        l.add(new Step("disco_learned", () -> {}, 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("disco: all four - the Dance Kick is Mikiko's below Level 15", has(p) && com.xenowarriors.stats.Stats.characterLevel(p) < 15, "lv " + com.xenowarriors.stats.Stats.characterLevel(p));
            SkillManager.setSlot(p, 1, kick(SkillPool.of(p)));
            PackTests.check("disco: ...and it goes in a slot", equipped(p), "");
            com.xenowarriors.karma.Karma.add(p, 1000F);
            SkillManager.useSkill(p, 1);
            // saved and loaded again
            var d = p.getCapability(ModCapabilities.PLAYER_CHARACTER).resolve().orElseThrow();
            var c = new com.xenowarriors.character.PlayerCharacter(); c.load(d.save());
            PackTests.check("disco: it's saved", c.discoLessons == 4, "saved " + c.discoLessons);
            Seasons.set(p.server, 2);
            PackTests.check("disco: with Season 3 locked again it's locked too", !has(p), "");
            Seasons.set(p.server, 3);
            DiscoTraining.sync(p, true);
        }), 25));
        l.add(new Step("disco_lessons_done", () -> {
            var pool = SkillPool.of(mc.player); int i = kick(pool);
            PackTests.check("disco: your menus know it's unlocked too", i >= 0 && pool.get(i).unlockLevel() == 0, "unlock " + (i < 0 ? "-" : pool.get(i).unlockLevel()));
        }, 10));
        l.add(new Step(null, () -> mc.setScreen(new DojoPracticeScreen()), 10));
        l.add(new Step("disco_songs", () -> {}, 5));
        l.add(new Step(null, () -> { mc.setScreen(null); DiscoTraining.testAnywhere = false; }, 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            int s = DiscoTraining.started; DiscoTraining.start(p, "0");
            PackTests.check("disco: lessons only at the Disco Dojo", DiscoTraining.started == s, "");
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.RHALIX);
            PackTests.check("disco: nobody else gets the kick", kick(SkillPool.of(p)) < 0, "");
        }), 20));
    }
}
