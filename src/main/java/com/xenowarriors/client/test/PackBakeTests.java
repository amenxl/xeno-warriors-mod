package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.client.efbake.PoseRecorder;
import com.xenowarriors.client.mikiko.Move;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * (Pack test, focus "packbake") Records our own animations so they can be rebuilt as Epic Fight animations: each
 * one is played on the player (Epic Fight's vanilla mode, third person) and every frame of the pose is written to the
 * log as "XW-BAKE name frames" (tools/xw/ef/bake.py turns them into Epic Fight json).
 */
final class PackBakeTests {
    private PackBakeTests() {}

    private static void battle(boolean on) {
        try {
            var p = yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch();
            if (p == null) return;
            if (on && !p.isEpicFightMode()) p.toEpicFightMode(true);
            if (!on && p.isEpicFightMode()) p.toVanillaMode(true);
        } catch (Throwable t) { PackTests.log("bake: battle " + t); }
    }

    static void dump(String name, List<float[]> frames) {
        StringBuilder sb = new StringBuilder();
        for (float[] f : frames) {
            sb.append('[');
            for (int i = 0; i < f.length; i++) { if (i > 0) sb.append(','); sb.append(Math.round(f[i] * 10000F) / 10000F); }
            sb.append(']');
        }
        com.xenowarriors.XenoWarriors.LOGGER.info("XW-BAKE {} {} {}", name, frames.size(), sb);
    }

    /** Mikiko's fighting moves (bare hands and blade), each played once from the start. */
    static final Move[] MIKIKO = {Move.JAB_R, Move.JAB_L, Move.HOOK_R, Move.UPPERCUT_L, Move.CHONG_CHUI_R, Move.DING_ZHOU_R, Move.TIAO_ZHANG_L,
            Move.SHUANG_ZHANG, Move.TIE_SHAN_KAO, Move.FLIP_KICK, Move.KICK_FRONT, Move.KICK_ROUNDHOUSE, Move.KICK_SPIN, Move.KICK_SIDE,
            Move.KNEE_FLYING, Move.LUNGE_PUNCH_R, Move.LUNGE_PUNCH_L};

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.MIKIKO), 30));
        l.add(new Step(null, () -> { battle(false); PackTests.server(p -> { PackTests.arena(p); PackTests.clear(p);
            p.getInventory().selected = 0; p.getInventory().setItem(0, net.minecraft.world.item.ItemStack.EMPTY);
            p.setYRot(0); p.setYHeadRot(0); p.yBodyRot = 0; p.setXRot(0); });
            mc.options.hideGui = true; mc.setScreen(null); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); }, 30));
        for (Move m : MIKIKO) {
            l.add(new Step(null, () -> { mc.player.setXRot(0); mc.player.xRotO = 0;
                com.xenowarriors.client.mikiko.MikikoAnimations.forceMoveForTest(mc.player, m); PoseRecorder.start(mc.player); }, m.duration + 3));
            l.add(new Step(null, () -> dump("mikiko_" + m.name().toLowerCase(java.util.Locale.ROOT), PoseRecorder.stop()), 6));
        }
        // Rhalix's ground combo (8 hits), its heavy, Gravity Burst and the leap
        l.add(new Step(null, () -> UiTest.character(CharacterType.RHALIX), 30));
        l.add(new Step(null, () -> PackTests.server(p -> { p.setYRot(0); p.setYHeadRot(0); p.yBodyRot = 0; p.setXRot(0); }), 20));
        com.xenowarriors.combat.ComboStyle R = com.xenowarriors.combat.ComboStyle.RHALIX;
        java.util.List<Object[]> rh = new java.util.ArrayList<>();
        for (int h = 0; h < 8; h++) rh.add(new Object[]{"rhalix_hit" + h, h, false});
        rh.add(new Object[]{"rhalix_heavy", 0, true});
        rh.add(new Object[]{"rhalix_burst", com.xenowarriors.combat.ComboStyle.BURST, false});
        rh.add(new Object[]{"rhalix_leap", com.xenowarriors.combat.ComboStyle.LEAP, false});
        for (Object[] r : rh) {
            String name = (String) r[0]; int hit = (Integer) r[1]; boolean heavy = (Boolean) r[2];
            int dur = R.duration(hit, heavy);
            l.add(new Step(null, () -> { mc.player.setXRot(0); mc.player.xRotO = 0;
                com.xenowarriors.client.combo.ComboClient.forceForTest(mc.player, R, hit, heavy); PoseRecorder.start(mc.player); }, dur + 4));
            l.add(new Step(null, () -> dump(name, PoseRecorder.stop()), 8));
        }
        // skill and ultimate poses (SkillAnimPacket ids): Rhalix's on Rhalix, Mikiko's and the shared ones on Mikiko
        skills(mc, l, CharacterType.RHALIX, new int[]{0, 1, 2, 3, 4, 5, 10});
        skills(mc, l, CharacterType.MIKIKO, new int[]{6, 7, 8, 9, 11, 12, 13, 14, 15, 16, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31});
        l.add(new Step(null, () -> { mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON);
            PackTests.log("bake: done"); }, 2));
    }

    /** (focus "packbakeyou") The made characters' moves: pictures of each from the side and front, and recorded for Epic Fight. */
    static void you(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.KYLE), 30));
        l.add(new Step(null, () -> { battle(false); PackTests.server(p -> { PackTests.arena(p); PackTests.clear(p); p.getInventory().selected = 0; p.getInventory().setItem(0, net.minecraft.world.item.ItemStack.EMPTY); p.serverLevel().setDayTime(6000);
            p.setYRot(0); p.setYHeadRot(0); p.yBodyRot = 0; p.setXRot(0); }); mc.options.hideGui = true; mc.setScreen(null); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); }, 30));
        int[] ids = new int[com.xenowarriors.network.SkillAnimPacket.YOU_LAST - com.xenowarriors.network.SkillAnimPacket.YOU_FIRST + 1];
        for (int i = 0; i < ids.length; i++) ids[i] = com.xenowarriors.network.SkillAnimPacket.YOU_FIRST + i;
        for (int id : ids) {
            int dur = com.xenowarriors.client.SkillAnimations.duration(id), n = 6;
            l.add(new Step(null, () -> { mc.player.setXRot(0); mc.player.xRotO = 0; com.xenowarriors.client.ClientSkillState.startAnim(mc.player.getId(), id, false); }, 1));
            int at = 1;
            for (int k = 0; k < n; k++) { int next = Math.max(at + 1, Math.round(dur * (k + 0.6F) / n)); l.add(new Step("youmove_" + id + "_" + k, () -> {}, next - at)); at = next; }
            l.add(new Step(null, () -> {}, 12));
        }
        skills(mc, l, CharacterType.KYLE, ids);
        skills(mc, l, CharacterType.MIKIKO, new int[]{14, 24});
        l.add(new Step(null, () -> { mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); PackTests.log("bake: done"); }, 2));
    }

    static void skills(Minecraft mc, List<Step> l, CharacterType who, int[] ids) {
        l.add(new Step(null, () -> UiTest.character(who), 30));
        l.add(new Step(null, () -> PackTests.server(p -> { p.setYRot(0); p.setYHeadRot(0); p.yBodyRot = 0; p.setXRot(0); }), 20));
        for (int id : ids) {
            int dur = com.xenowarriors.client.SkillAnimations.duration(id);
            l.add(new Step(null, () -> { mc.player.setXRot(0); mc.player.xRotO = 0;
                com.xenowarriors.client.ClientSkillState.startAnim(mc.player.getId(), id, false); PoseRecorder.start(mc.player); }, dur + 2));
            l.add(new Step(null, () -> dump("skill_" + id, PoseRecorder.stop()), 10));
        }
    }

    /**
     * (focus "packbakecheck") Each rebuilt move side by side with the original: the original in vanilla mode, then the
     * Epic Fight version in battle mode, both shot from the front at the strike (and once a third of the way in).
     */
    static boolean rhalixOnly;

    static void checkRhalix(Minecraft mc, List<Step> l) { rhalixOnly = true; check(mc, l); }

    static void check(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.MIKIKO), 30));
        l.add(new Step(null, () -> { PackTests.server(p -> { PackTests.arena(p); PackTests.clear(p);
            p.getInventory().selected = 0; p.getInventory().setItem(0, net.minecraft.world.item.ItemStack.EMPTY);
            p.setYRot(0); p.setYHeadRot(0); p.yBodyRot = 0; p.setXRot(0); });
            mc.options.hideGui = true; mc.setScreen(null); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); }, 30));
        for (String name : rhalixOnly ? new String[0] : new String[]{"jab_r", "jab_l", "chong_chui_r", "ding_zhou_r", "tiao_zhang_l", "shuang_zhang", "tie_shan_kao", "flip_kick", "kick_roundhouse"}) {
            Move m = Move.valueOf(name.toUpperCase(java.util.Locale.ROOT));
            int at = Math.round(m.duration * 0.4F);
            l.add(new Step(null, () -> battle(false), 12));
            // (a named step's shot is taken once its wait is over)
            l.add(new Step("pack_bake_" + name + "_old", () -> { mc.player.setXRot(0); com.xenowarriors.client.mikiko.MikikoAnimations.forceMoveForTest(mc.player, m); }, at));
            l.add(new Step(null, () -> {}, m.duration + 6));
            l.add(new Step(null, () -> battle(true), 15));
            l.add(new Step("pack_bake_" + name + "_ef", () -> PackTests.server(p -> {
                var acc = com.xenowarriors.compat.epicfight.EfAnimations.MIKIKO.get(name);
                var patch = yesman.epicfight.world.capabilities.EpicFightCapabilities.getServerPlayerPatch(p);
                if (acc != null && patch != null) patch.playAnimationSynchronized(acc, 0F);
                else PackTests.log("bake check: no animation " + name);
            }), at));
            l.add(new Step(null, () -> PackTests.log("bake check " + name + ": " + com.xenowarriors.client.compat.epicfight.EpicFightCompat.debugDraw(mc.player)), m.duration + 6));
        }
        // Rhalix's combo, the same way
        l.add(new Step(null, () -> { battle(false); UiTest.character(CharacterType.RHALIX); }, 30));
        l.add(new Step(null, () -> PackTests.server(p -> { p.setYRot(0); p.setYHeadRot(0); p.yBodyRot = 0; p.setXRot(0); }), 15));
        com.xenowarriors.combat.ComboStyle R = com.xenowarriors.combat.ComboStyle.RHALIX;
        for (int h : new int[]{0, 2, 4, 6, 7}) {
            String name = "hit" + h;
            int dur = R.duration(h, false), at = Math.round(dur * 0.45F);
            l.add(new Step(null, () -> battle(false), 12));
            l.add(new Step("pack_bake_rhalix_" + name + "_old", () -> { mc.player.setXRot(0); com.xenowarriors.client.combo.ComboClient.forceForTest(mc.player, R, h, false); }, at));
            l.add(new Step(null, () -> {}, dur + 6));
            l.add(new Step(null, () -> battle(true), 15));
            l.add(new Step("pack_bake_rhalix_" + name + "_ef", () -> PackTests.server(p -> {
                var acc = com.xenowarriors.compat.epicfight.EfAnimations.RHALIX.get(name);
                var patch = yesman.epicfight.world.capabilities.EpicFightCapabilities.getServerPlayerPatch(p);
                if (acc != null && patch != null) patch.playAnimationSynchronized(acc, 0F); else PackTests.log("bake check: no animation rhalix " + name);
            }), at));
            l.add(new Step(null, () -> PackTests.log("bake check rhalix " + name + ": " + com.xenowarriors.client.compat.epicfight.EpicFightCompat.debugDraw(mc.player)
                    + " skill " + com.xenowarriors.client.ClientSkillState.currentAnim(mc.player) + " posed " + com.xenowarriors.client.EntityPoses.posed(mc.player)), dur + 6));
        }
        l.add(new Step(null, () -> PackTests.server(p -> {
            var patch = yesman.epicfight.world.capabilities.EpicFightCapabilities.getServerPlayerPatch(p);
            var c = patch == null ? null : patch.getHoldingItemCapability(net.minecraft.world.InteractionHand.MAIN_HAND).getAutoAttackMotion(patch);
            PackTests.check("bake: Rhalix's battle-mode combo is his own rebuilt moves", c != null && !c.isEmpty()
                    && c.get(0) == com.xenowarriors.compat.epicfight.EfAnimations.RHALIX.get("hit0"), "combo " + c);
        }), 3));
        l.add(new Step(null, () -> UiTest.character(CharacterType.MIKIKO), 30));
        // the real thing: Mikiko's bare-hand combo in battle mode is now his own moves, drawn by Epic Fight
        l.add(new Step(null, () -> PackTests.server(p -> {
            var patch = yesman.epicfight.world.capabilities.EpicFightCapabilities.getServerPlayerPatch(p);
            var c = patch == null ? null : patch.getHoldingItemCapability(net.minecraft.world.InteractionHand.MAIN_HAND).getAutoAttackMotion(patch);
            PackTests.check("bake: Mikiko's battle-mode combo is his own rebuilt moves", c != null && !c.isEmpty()
                    && c.get(0) == com.xenowarriors.compat.epicfight.EfAnimations.MIKIKO.get("jab_r"), "combo " + c);
        }), 3));
        l.add(new Step(null, () -> { battle(false); mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); }, 5));
    }

    /** (focus "packbakechecks") A few skill poses: the original (vanilla mode) and the Epic Fight version (battle mode). */
    static void checkSkills(Minecraft mc, List<Step> l) {
        int[][] who = {{3, 1}, {1, 1}, {6, 0}, {9, 0}, {20, 0}, {24, 0}, {25, 0}, {29, 0}, {40, 2}, {42, 2}, {44, 2}, {47, 2}, {49, 2}, {50, 2}, {51, 2}};   // {skill, 0 Mikiko / 1 Rhalix / 2 Kyle (made characters' moves)}
        for (int[] w : who) {
            int id = w[0], dur = com.xenowarriors.client.SkillAnimations.duration(id), at = Math.max(4, Math.round(dur * 0.45F));
            l.add(new Step(null, () -> { battle(false); UiTest.character(w[1] == 0 ? CharacterType.MIKIKO : w[1] == 2 ? CharacterType.KYLE : CharacterType.RHALIX); }, 30));
            l.add(new Step(null, () -> { PackTests.server(p -> { PackTests.arena(p); PackTests.clear(p); p.getInventory().setItem(0, net.minecraft.world.item.ItemStack.EMPTY);
                p.setYRot(0); p.setYHeadRot(0); p.yBodyRot = 0; p.setXRot(0); });
                mc.options.hideGui = true; mc.setScreen(null); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); }, 20));
            l.add(new Step("pack_bakes_" + id + "_old", () -> com.xenowarriors.client.ClientSkillState.startAnim(mc.player.getId(), id, false), at));
            l.add(new Step(null, () -> {}, dur - at + 8));
            l.add(new Step(null, () -> battle(true), 15));
            l.add(new Step("pack_bakes_" + id + "_ef", () -> com.xenowarriors.client.ClientSkillState.startAnim(mc.player.getId(), id, false), at));
            l.add(new Step(null, () -> PackTests.log("bake skill " + id + ": " + com.xenowarriors.client.compat.epicfight.EpicFightCompat.debugDraw(mc.player)
                    + " plays " + com.xenowarriors.client.compat.epicfight.EpicFightCompat.skillPlays + " err " + com.xenowarriors.client.compat.epicfight.EpicFightCompat.skillError), dur - at + 8));
        }
        l.add(new Step(null, () -> { battle(false); mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); }, 5));
    }
}
