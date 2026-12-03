package com.xenowarriors.client.test;

import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.story.SideArenas;
import com.xenowarriors.story.StorySides;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;

import java.util.List;

/**
 * (focus "packside") Side missions in their own map: taking one takes you to its themed arena (your bot follows), its
 * enemies are there, the arena can't be broken, and beating them brings you back where you were. Pictures of every theme.
 */
final class PackSideTests {
    private PackSideTests() {}

    static void build(Minecraft mc, List<Step> l) {
        double[] home = new double[3];
        l.add(new Step(null, () -> { mc.setScreen(null); mc.options.hideGui = false; PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            home[0] = p.getX(); home[1] = p.getY(); home[2] = p.getZ();
            StorySides.readyNowForTest(p, "sam");
            StorySides.talkForTest(p, "sam");
        }); }, 20));
        l.add(new Step(null, () -> {}, 30));
        for (int k = 0; k < 6; k++) l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.story.StoryDialogueScreen d) d.testNext(0); }, 8));
        l.add(new Step(null, () -> mc.setScreen(null), 60));
        l.add(new Step("side_arena_sam", () -> PackTests.server(p -> {
            PackTests.check("side: the party is in the side missions' own map", SideArenas.is(p.level()) && StorySides.slotForTest(p) >= 0,
                    "in " + p.level().dimension().location() + " slot " + StorySides.slotForTest(p) + " active " + StorySides.testActive(p));
            List<Mob> foes = StorySides.testFoes(p);
            PackTests.check("side: its enemies are in the arena", !foes.isEmpty() && foes.stream().allMatch(m -> m.level() == p.level() && m.distanceTo(p) < SideArenas.R * 2),
                    "foes " + foes.size());
            // the arena can't be broken
            BlockPos under = p.blockPosition().below();
            var before = p.level().getBlockState(under);
            boolean broke = p.gameMode.destroyBlock(under);
            PackTests.check("side: the arena can't be broken", !broke && p.level().getBlockState(under) == before, "broke " + broke);
        }), 3));
        l.add(new Step(null, () -> PackTests.server(p -> { for (Mob m : StorySides.testFoes(p)) m.hurt(p.damageSources().playerAttack(p), 10000F); }), 50));
        l.add(new Step(null, () -> PackTests.server(p -> { for (Mob m : StorySides.testFoes(p)) m.hurt(p.damageSources().playerAttack(p), 10000F); }), 50));
        l.add(new Step(null, () -> PackTests.server(p -> { for (Mob m : StorySides.testFoes(p)) m.hurt(p.damageSources().playerAttack(p), 10000F); }), 50));
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean back = !SideArenas.is(p.level()) && Math.abs(p.getX() - home[0]) < 3 && Math.abs(p.getZ() - home[2]) < 3;
            PackTests.check("side: done - back where you were", !StorySides.testActive(p) && back, "active " + StorySides.testActive(p) + " in " + p.level().dimension().location()
                    + " at " + p.blockPosition().toShortString() + " " + StorySides.debugForTest(p));
            if (StorySides.testActive(p)) StorySides.cancel(p);
        }), 10));
        // every theme, for a look
        String[] themes = {"street", "facility", "forest", "sky", "ruins", "crystal", "yard"};
        for (int i = 0; i < themes.length; i++) {
            int slot = 40 + i; String th = themes[i];
            l.add(new Step(null, () -> PackTests.server(p -> {
                var lv = SideArenas.level(p.server);
                SideArenas.build(lv, slot, th);
                BlockPos c = SideArenas.center(slot);
                p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                p.teleportTo(lv, c.getX() + 0.5, c.getY() + 12, c.getZ() - SideArenas.R - 4, 0F, 32F);
            }), 40));
            l.add(new Step("side_theme_" + th, () -> {}, 3));
        }
        l.add(new Step(null, () -> PackTests.server(p -> {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.teleportTo(p.server.overworld(), home[0], home[1], home[2], 0F, 0F);
        }), 20));
    }
}
