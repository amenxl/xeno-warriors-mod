package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.ka.Element;
import com.xenowarriors.skill.ServerScheduler;
import com.xenowarriors.you.YouDomains;
import com.xenowarriors.you.YouSkillSet;
import com.xenowarriors.you.YouUltimates;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Made characters' ultimates do what they're called (Dec 20): Cyclone spins them round and lifts them, then flings
 * them out; the whirlpool and the black hole move them; Storm, Meteor Fall, Prison, Dragon, Avatar and Cataclysm all
 * land (each on a fresh husk).
 */
final class PackUltTests {
    private PackUltTests() {}

    /** A husk that can be moved about (PackTests.husk's have no AI - they don't budge for anything), and stands still. */
    static Husk husk(ServerPlayer p, double dx, double dz) {
        Husk h = (Husk) PackTests.husk(p, dx, dz);
        h.setNoAi(false);
        h.goalSelector.removeAllGoals(g -> true);
        h.targetSelector.removeAllGoals(g -> true);
        return h;
    }

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.RHALIX), 40));
        // Cyclone: a funnel that spins them round it and lifts them, then flings them out
        final LivingEntity[] h = new LivingEntity[1];
        final double[] path = new double[3];             // (distance travelled sideways, highest above where it stood, start y)
        final Vec3[] last = new Vec3[1];
        final int[] moved0 = new int[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            com.xenowarriors.recarnet.AuroraSecurity.testOff = true;
            h[0] = husk(p, 0, 6);
            p.setYRot(0F); p.setXRot(20F);
            last[0] = h[0].position(); path[0] = 0; path[1] = 0; path[2] = h[0].getY();
            moved0[0] = YouDomains.moved;
            new YouDomains.Domain(Element.WIND).use(p);
            for (int t = 30; t < 230; t += 2) ServerScheduler.later(t, () -> {
                if (h[0] == null || !h[0].isAlive()) return;
                Vec3 now = h[0].position();
                path[0] += Math.hypot(now.x - last[0].x, now.z - last[0].z);
                path[1] = Math.max(path[1], now.y - path[2]);
                last[0] = now;
            });
        }), 245));
        l.add(new Step("ult_cyclone", () -> PackTests.server(p -> {
            PackTests.check("ultimates: Cyclone spins them round its funnel (blocks travelled sideways)", path[0] > 25, PackTests.f(path[0]));
            PackTests.check("ultimates: Cyclone lifts them off their feet", path[1] > 1.2, "highest " + PackTests.f(path[1]));
            PackTests.check("ultimates: ...moved every other tick, not once a second", YouDomains.moved - moved0[0] > 60, "moves " + (YouDomains.moved - moved0[0]));
            PackTests.clear(p);
        }), 10));
        // the whirlpool and the black hole move them too
        for (Element el : new Element[]{Element.WATER, Element.VOID}) {
            l.add(new Step(null, () -> PackTests.server(p -> {
                h[0] = husk(p, 3, 7);
                last[0] = h[0].position(); path[0] = 0;
                moved0[0] = YouDomains.moved;
                new YouDomains.Domain(el).use(p);
                for (int t = 30; t < 130; t += 2) ServerScheduler.later(t, () -> {
                    if (h[0] == null || !h[0].isAlive()) return;
                    Vec3 now = h[0].position();
                    path[0] += Math.hypot(now.x - last[0].x, now.z - last[0].z);
                    last[0] = now;
                });
            }), 140));
            l.add(new Step(null, () -> PackTests.server(p -> {
                PackTests.check("ultimates: " + YouDomains.title(el) + " moves them", YouDomains.moved - moved0[0] > 20 && path[0] > 1.5,
                        "moves " + (YouDomains.moved - moved0[0]) + " travelled " + PackTests.f(path[0]));
                PackTests.clear(p);
            }), 110));
        }
        // each of the others lands (a fresh husk each, its health checked after)
        String[] names = {"Storm", "Meteor Fall", "Prison", "Dragon", "Avatar", "Cataclysm"};
        int[] waits = {60, 70, 100, 60, 260, 100};
        for (int i = 0; i < names.length; i++) {
            final int k = i;
            final float[] hp = new float[1];
            l.add(new Step(null, () -> PackTests.server(p -> {
                PackTests.clear(p);
                h[0] = husk(p, 0, 5);
                hp[0] = h[0].getHealth();
                p.setYRot(0F); p.setXRot(25F);
                Element el = Element.FIRE;
                com.xenowarriors.skill.Skill u = switch (k) {
                    case 0 -> new YouSkillSet.Storm(el, 1F);
                    case 1 -> new YouUltimates.Meteor(el);
                    case 2 -> new YouUltimates.Prison(el);
                    case 3 -> new YouUltimates.Dragon(el);
                    case 4 -> new YouUltimates.Avatar(el);
                    default -> new YouUltimates.Cataclysm(el);
                };
                boolean used = u.use(p);
                PackTests.log("ultimates: " + names[k] + " used " + used);
            }), waits[k]));
            l.add(new Step("ult_" + i, () -> PackTests.server(p -> {
                float now = h[0] == null ? hp[0] : h[0].isAlive() ? h[0].getHealth() : 0F;
                PackTests.check("ultimates: " + names[k] + " lands", now < hp[0], "health " + PackTests.f(hp[0]) + " -> " + PackTests.f(now));
            }), 5));
        }
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.recarnet.AuroraSecurity.testOff = false;
            PackTests.clear(p);
        }), 5));
    }
}
