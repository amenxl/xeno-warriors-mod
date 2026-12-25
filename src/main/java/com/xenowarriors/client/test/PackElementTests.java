package com.xenowarriors.client.test;

import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.character.Race;
import com.xenowarriors.client.ElementFx;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.client.UltShowClient;
import com.xenowarriors.ka.Element;
import com.xenowarriors.network.ElementFxPacket;
import com.xenowarriors.skill.Skill;
import com.xenowarriors.skill.UltShow;
import com.xenowarriors.you.YouElementSkills;
import com.xenowarriors.you.YouSkillSet;
import com.xenowarriors.you.YouSlot;
import com.xenowarriors.you.YouUltimates;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** (focus "packelement") The elements' solid shapes (pictures of each), and the custom characters' skills and ultimates with them: they still hit, nothing breaks. */
final class PackElementTests {
    private PackElementTests() {}

    private static final LivingEntity[] HUSK = new LivingEntity[3];

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.Seasons.set(p.server, 3);
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(GameType.SURVIVAL);
            YouSlot s = new YouSlot(); s.name = "Ember"; s.race = Race.HUMAN; s.element = Element.FIRE;
            PackDistortionTests.become(p, 7, s, 120);
            p.serverLevel().setDayTime(6000);
        }), 60));
        l.add(new Step(null, () -> { mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }, 10));
        // each shape in front of you
        Object[][] show = {{ElementFxPacket.METEOR, Element.FIRE, 1.6F, 40, 26}, {ElementFxPacket.BLAST, Element.FIRE, 4F, 24, 8}, {ElementFxPacket.NOVA, Element.ICE, 7F, 24, 9}, {ElementFxPacket.ERUPT, Element.LIGHTNING, 3F, 60, 10},
                {ElementFxPacket.ERUPT, Element.PLANT, 3F, 60, 24}, {ElementFxPacket.PILLAR, Element.LIGHT, 1.5F, 30, 10}, {ElementFxPacket.DOME, Element.VOID, 4F, 114, 30}, {ElementFxPacket.DOME, Element.WATER, 4F, 114, 30},
                {ElementFxPacket.GATHER, Element.EARTH, 2.5F, 60, 50}, {ElementFxPacket.SLASH, Element.CORRUPTION, 3F, 20, 5}, {ElementFxPacket.BEAM, Element.LIGHTNING, 0.8F, 40, 16}, {ElementFxPacket.CIRCLE, Element.MOON, 3.5F, 60, 20},
                {ElementFxPacket.SPIKES, Element.CRYSTAL, 1.3F, 40, 12}, {ElementFxPacket.BLAST, Element.SHADOW, 4F, 24, 8}};
        for (Object[] o : show) {
            int kind = (int) o[0]; Element el = (Element) o[1];
            int photo = (int) o[4];
            l.add(new Step(null, () -> PackTests.server(p -> {
                p.setYRot(0); p.setXRot(8); p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0F, 8F);
                Vec3 at = p.position().add(0, 0, 8), b = switch (kind) { case ElementFxPacket.METEOR -> at.add(3, 0, 0); case ElementFxPacket.SLASH -> new Vec3(0, 0.4, 1); case ElementFxPacket.BEAM -> new Vec3(12, 0, 4); case ElementFxPacket.SPIKES -> new Vec3(10, 0, 3); default -> Vec3.ZERO; };
                Vec3 a = switch (kind) { case ElementFxPacket.METEOR -> at.add(-6, 9, 2); case ElementFxPacket.BEAM -> at.add(-6, 1.5, 0); case ElementFxPacket.SPIKES -> at.add(-5, 0, 0); case ElementFxPacket.SLASH -> at.add(0, 1.2, -3); default -> at; };
                ElementFxPacket.to(p.serverLevel(), kind, el, a, b, (float) o[2], (int) o[3]);
            }), Math.max(1, photo - 4)));
            l.add(new Step("elem_" + kind + "_" + el.id(), () -> {}, 2));
            l.add(new Step(null, () -> {}, 60));
        }
        // the real thing: skills and ultimates on dummies
        Skill[] kit = {new YouSkillSet.Bolt(Element.ICE), new YouSkillSet.Wave(Element.FIRE), new YouElementSkills.Nova(Element.WATER), new YouElementSkills.Eruption(Element.EARTH), new YouElementSkills.Mantle(Element.FIRE),
                new YouSkillSet.Storm(Element.LIGHTNING, 1F), new YouUltimates.Meteor(Element.FIRE), new YouUltimates.Prison(Element.SHADOW), new YouUltimates.Dragon(Element.WATER), new YouUltimates.Avatar(Element.LIGHTNING), new YouUltimates.Cataclysm(Element.FIRE),
                new com.xenowarriors.distortion.DistortionSkills.SoulRend(), new YouSkillSet.KarmaStrike()};
        int[] at = {3, 3, 3, 18, 8, 8, 10, 20, 8, 20, 30, 3, 2}, more = {0, 0, 0, 0, 0, 12, 16, 30, 12, 0, 30, 6, 0};
        float[] hp = new float[1];
        for (int i = 0; i < kit.length; i++) {
            Skill s = kit[i];
            boolean hits = !(s instanceof YouElementSkills.Mantle);
            l.add(new Step(null, () -> PackTests.server(p -> {
                PackTests.clear(p);
                for (int h = 0; h < 3; h++) {
                    HUSK[h] = PackTests.husk(p, (h - 1) * 2.2, s instanceof YouSkillSet.KarmaStrike ? 3 : 5);
                    HUSK[h].getPersistentData().putInt("xw_lvl", 1);                 // (no level from EnemyScaling after we set its health)
                    var a = HUSK[h].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
                    if (a != null) a.setBaseValue(1024); HUSK[h].setHealth(1024);
                }
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0F, 6F);
            }), 12));
            l.add(new Step(null, () -> PackTests.server(p -> {
                for (LivingEntity h : HUSK) { var tag = h.saveWithoutId(new net.minecraft.nbt.CompoundTag()); PackTests.log("element: dummy " + tag.getCompound("ForgeData") + " " + tag.getCompound("ForgeCaps").getAllKeys() + " " + tag.getList("ActiveEffects", 10)); }
                PackTests.log("element: " + s.getId() + " used " + s.use(p));
            }), at[i]));
            l.add(new Step("elemkit_" + i + "_" + s.getId(), () -> {}, more[i] > 0 ? more[i] : 2));
            if (more[i] > 0) l.add(new Step("elemkit_" + i + "_" + s.getId() + "_b", () -> {}, 2));
            l.add(new Step(null, () -> {}, s instanceof YouUltimates.Avatar ? 210 : 70));
            if (hits) l.add(new Step(null, () -> PackTests.server(p -> {
                hp[0] = 0; for (LivingEntity h : HUSK) hp[0] += 1024 - (h.isAlive() ? h.getHealth() : 0);
                PackTests.check("element: " + s.getId() + " hits", hp[0] > 0, "damage " + Math.round(hp[0]));
            }), 3));
        }
        // the show round everyone else's ultimates, each style
        String[] names = {"burst", "slash", "beam", "rain", "summon", "power"};
        int[] cols = {0x3AD0A0, 0xE03040, 0x30E0FF, 0xFF60C0, 0x8A4AE8, 0xFFC030};
        for (int k = 0; k < 6; k++) {
            int kk = k;
            l.add(new Step(null, () -> { PackTests.server(PackTests::clear); UltShowClient.testStart(kk, cols[kk], names[kk]); }, 10));
            l.add(new Step("ultshow_" + names[k] + "_a", () -> {}, 10));
            l.add(new Step("ultshow_" + names[k] + "_b", () -> {}, 14));
            l.add(new Step("ultshow_" + names[k] + "_c", () -> {}, 40));
        }
        l.add(new Step(null, () -> { PackTests.check("element: shapes arrived and were drawn", ElementFx.got > 60 && ElementFx.drawn > 200, "got " + ElementFx.got + " drawn " + ElementFx.drawn); mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); }, 5));
        l.add(new Step(null, () -> PackTests.server(p -> p.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.youSlots[7] = new YouSlot())), 5));
    }

    /** (focus "packshowults") Every show character's ultimate on three dummies: it hits, how hard, and pictures of it going off. */
    static void ultimates(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> { com.xenowarriors.character.Seasons.set(p.server, 3); PackTests.arena(p); PackTests.clear(p); p.setGameMode(GameType.SURVIVAL); p.serverLevel().setDayTime(13500); }), 20));
        l.add(new Step(null, () -> { mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }, 5));
        for (var t : com.xenowarriors.character.CharacterType.PLAYABLE) {
            if (t == com.xenowarriors.character.CharacterType.YOU || t == com.xenowarriors.character.CharacterType.MIKIKO) continue;
            Skill s = com.xenowarriors.skill.SkillPool.ultimate(t);
            if (s == null) continue;
            l.add(new Step(null, () -> PackTests.server(p -> { PackTests.clear(p); PackTests.arena(p); com.xenowarriors.character.CharacterManager.setCharacter(p, t); }), 25));
            l.add(new Step(null, () -> PackTests.server(p -> {
                for (int h = 0; h < 3; h++) {
                    HUSK[h] = PackTests.husk(p, (h - 1) * 2, 4.5);
                    HUSK[h].getPersistentData().putInt("xw_lvl", 1);                 // (no level from EnemyScaling after we set its health)
                    var a = HUSK[h].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
                    if (a != null) a.setBaseValue(1024); HUSK[h].setHealth(1024);
                }
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0F, 8F);
            }), 10));
            l.add(new Step(null, () -> PackTests.server(p -> {
                boolean ok = s.use(p);
                com.xenowarriors.skill.UltShow.play(p, s, t);
                if (!ok) PackTests.log("ult " + t.getId() + " refused");
            }), 18));
            for (int k = 0; k < 6; k++) l.add(new Step("ult_" + t.getId() + "_" + k, () -> {}, k == 5 ? 60 : 14));
            l.add(new Step(null, () -> PackTests.server(p -> {
                float d = 0, one = 0;
                for (LivingEntity h : HUSK) { float x = 1024 - (h.isAlive() ? h.getHealth() : 0); d += x; one = Math.max(one, x); }
                PackTests.check("ult: " + t.getId() + " " + s.getId() + " hits", d > 0, "most on one " + Math.round(one) + ", all " + Math.round(d));
                p.removeAllEffects(); p.setHealth(p.getMaxHealth());
            }), 5));
        }
        l.add(new Step(null, () -> { mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); }, 5));
    }
}
