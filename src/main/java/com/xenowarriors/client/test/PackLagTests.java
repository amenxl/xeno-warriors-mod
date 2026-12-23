package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.util.LagWatch;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * (focus "packlag") Where the server's time goes with a big party of bots in the real pack: standing about, in a
 * fight, in the End (the user's log: 8 s behind every 20 s there), in the Tower. Each scene: the average tick and LagWatch's list.
 */
public final class PackLagTests {
    private PackLagTests() {}

    static final CharacterType[] PARTY = {CharacterType.RHALIX, CharacterType.LEXY, CharacterType.SAM, CharacterType.GARRY, CharacterType.STEVIE, CharacterType.LOGAN};

    private static void scene(List<UiTest.Step> l, String name, int settle, Runnable setup) {
        l.add(new UiTest.Step(null, setup, settle));
        l.add(new UiTest.Step(null, () -> { LagWatch.last = ""; LagWatch.sample(10_000); }, 230));
        l.add(new UiTest.Step("lag_" + name, () -> {
            PackTests.check("lag: " + name, LagWatch.average() < 50, String.format("tick %.1f ms", LagWatch.average()));
            for (String s : LagWatch.last.split("\n")) UiTest.log("lag " + name + " | " + s.trim());
        }, 5));
    }

    private static void foes(net.minecraft.server.level.ServerPlayer p, String id, int n) {
        EntityType<?> t = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));
        if (t == null) return;
        for (int i = 0; i < n; i++) {
            var e = t.create(p.serverLevel());
            if (e == null) continue;
            e.moveTo(p.getX() + 6 * Math.cos(i), p.getY() + 1, p.getZ() + 6 * Math.sin(i), 0, 0);
            if (e instanceof Mob m) m.setPersistenceRequired();
            p.serverLevel().addFreshEntity(e);
        }
    }

    public static void build(Minecraft mc, List<UiTest.Step> l) {
        l.add(new UiTest.Step(null, () -> UiTest.character(CharacterType.MIKIKO), 60));
        scene(l, "alone", 300, () -> {});
        scene(l, "party", 400, () -> PackTests.server(p -> {
            com.xenowarriors.bot.OffDuty.setPartyLimit(p.server, 10);
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 72000, 4));
            for (CharacterType t : PARTY) com.xenowarriors.bot.PartyBots.spawn(p, t, null);
        }));
        scene(l, "fight", 120, () -> PackTests.server(p -> { foes(p, "minecraft:zombie", 14); foes(p, "minecraft:skeleton", 6); }));
        scene(l, "end", 500, () -> PackTests.server(p -> {
            ServerLevel end = p.server.getLevel(Level.END);
            if (end != null) p.teleportTo(end, 60.5, 70, 0.5, 90, 0);
        }));
        scene(l, "end_fight", 120, () -> PackTests.server(p -> { foes(p, "slu:solaire", 3); foes(p, "slu:siegmeyer", 2); foes(p, "minecraft:enderman", 6); }));
        scene(l, "nether", 500, () -> PackTests.server(p -> {
            ServerLevel n = p.server.getLevel(Level.NETHER);
            if (n != null) p.teleportTo(n, 0.5, 80, 0.5, 90, 0);
        }));
    }
}
