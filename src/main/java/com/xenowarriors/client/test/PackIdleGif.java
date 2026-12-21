package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest.Step;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/**
 * (focus "packidlegif1" .. "packidlegif3") Frames of the new idles, eight characters a run, seen from a three-quarter
 * front view (made into GIFs for the user to pick which to keep).
 */
final class PackIdleGif {
    private PackIdleGif() {}

    static void build(Minecraft mc, List<Step> l, int groupIn) {
        boolean redo = groupIn == 'r' - '0';                                          // ("packidlegifr": the redone ones)
        final int group = redo ? 1 : groupIn;
        final List<CharacterType> all = new ArrayList<>(redo
                ? List.of(CharacterType.ULTIMA, CharacterType.LEXY, CharacterType.MAX, CharacterType.SAM, CharacterType.TECHNICA, CharacterType.ZANE, CharacterType.LOGAN, CharacterType.KAITLYN, CharacterType.CHASE, CharacterType.SENJU)
                : com.xenowarriors.client.ShowIdles.characters());
        if (!redo) all.sort(java.util.Comparator.comparingInt(Enum::ordinal));
        final int from = (group - 1) * 8, to = redo ? all.size() : Math.min(all.size(), from + 8);
        int[] cam = {-1};
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.Seasons.set(p.server, 5);
            PackTests.arena(p); PackTests.clear(p);
            p.getAbilities().flying = false; p.onUpdateAbilities();
            p.getInventory().selected = 0;
            p.getInventory().setItem(0, net.minecraft.world.item.ItemStack.EMPTY);
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0F, 0F);
            p.setYRot(0); p.setYHeadRot(0); p.yBodyRot = 0; p.setXRot(0);
            p.serverLevel().setDayTime(6000);
            var s = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(p.serverLevel());
            if (s != null) {
                s.moveTo(p.getX() + 2.3, p.getY() - 0.25, p.getZ() + 2.6, 138F, 6F);
                s.setYHeadRot(138F);
                s.setInvisible(true); s.setNoGravity(true); s.setInvulnerable(true);
                p.serverLevel().addFreshEntity(s);
                cam[0] = s.getId();
            }
            PackTests.log("idlegif group " + group + ": " + all.subList(from, to));
        }), 20));
        for (int c = from; c < to; c++) {
            CharacterType t = all.get(c);
            l.add(new Step(null, () -> { com.xenowarriors.client.UiTest.character(t); }, 30));
            l.add(new Step(null, () -> PackTests.server(p -> { p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0F, 0F); p.setYRot(0); p.yBodyRot = 0; p.setYHeadRot(0); }), 5));
            l.add(new Step(null, () -> {
                mc.setScreen(null); mc.options.hideGui = true;
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                var cc = mc.level.getEntity(cam[0]);
                if (cc != null) mc.setCameraEntity(cc);
            }, 95));
            for (int f = 0; f < 40; f++) {
                int k = f;
                l.add(new Step(String.format("idle_%s_%02d", t.getId(), f), () -> {
                    if (k == 0 && mc.player != null) PackTests.log("idlegif " + t.getId() + " time " + com.xenowarriors.client.ShowIdles.time(mc.player) + " holder " + com.xenowarriors.client.Idles.holder(mc.player));
                }, 5));
            }
            l.add(new Step(null, () -> { mc.setCameraEntity(mc.player); }, 2));
        }
        l.add(new Step(null, () -> { mc.setCameraEntity(mc.player); mc.options.hideGui = false; }, 5));
    }
}
