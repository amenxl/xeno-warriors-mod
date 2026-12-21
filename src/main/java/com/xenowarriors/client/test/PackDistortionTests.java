package com.xenowarriors.client.test;

import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.distortion.Distortion;
import com.xenowarriors.distortion.DistortionEffects;
import com.xenowarriors.distortion.DistortionFood;
import com.xenowarriors.distortion.DistortionForms;
import com.xenowarriors.distortion.Possession;
import com.xenowarriors.network.YouActionPacket;
import com.xenowarriors.you.YouSlot;
import com.xenowarriors.you.YouSlots;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Made Distortions (Dec 20): the creator's Distortions section and look screen; a Vessel (its attack, skills, dizzy
 * strikes, food, White Skin, Muscle Memory), a Spell Caster (no hunger - food heals, more max Karma, State of Mind) and
 * a Corrupted Soul (its ball under Lv 20, its body after, flight, possession of a person, the Dark Blade, Demon Claw,
 * eating shards); immunity to its own kind's effect; the marks over wild Distortions.
 */
final class PackDistortionTests {
    private PackDistortionTests() {}

    static YouSlot make(String name, int kind) {
        YouSlot s = new YouSlot();
        s.name = name; s.race = com.xenowarriors.character.Race.DISTORTION; s.dkind = kind; s.element = com.xenowarriors.ka.Element.FIRE;
        s.dface = kind == 0 ? "grin" : kind == 1 ? "none" : "plain"; s.deye = kind == 0 ? "hollow" : kind == 1 ? "void" : "char:kill"; s.dHair = kind == 1 ? 4 : 2; s.dHairColour = kind == 1 ? 0xE0E0F0 : -1; s.dArms = kind == 0 ? 0x5A1A2A : -1;
        return s;
    }

    /** Creates it in this slot and plays it; each stat at {@code lv} (Character Level about the same). */
    static void become(ServerPlayer p, int slot, YouSlot s, int lv) {
        var d = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).orElse(null);
        if (d == null) return;
        d.youSlots[slot] = new YouSlot();
        YouSlots.act(p, YouActionPacket.CREATE, slot, s);
        levels(p, lv);
    }

    static void levels(ServerPlayer p, int lv) {
        p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> { for (int i = 0; i < 3; i++) d.statLevel[i] = lv; });
        com.xenowarriors.stats.Stats.reapply(p);
        com.xenowarriors.stats.Stats.syncAll(p);
    }

    static void build(Minecraft mc, List<Step> l) {
        final int[] n = new int[10];
        final float[] f = new float[4];
        l.add(new Step(null, () -> PackTests.server(p -> { com.xenowarriors.character.Seasons.set(p.server, 3); PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); }), 10));
        // the creator: the Distortions section and the look screen
        l.add(new Step("dist_creator", () -> {
            var sc = new com.xenowarriors.client.you.YouCreatorScreen(9);
            mc.setScreen(sc);
            sc.testFill("Hollow", com.xenowarriors.character.Race.HUMAN, com.xenowarriors.ka.Element.FIRE);
            sc.testDistortion(2);
        }, 25));
        l.add(new Step("dist_look_screen", () -> {
            YouSlot s = make("Hollow", 1);
            mc.setScreen(new com.xenowarriors.client.distortion.DistortionLookScreen(s, null, x -> {}));
            PackTests.check("distortion creator: its section and look screen open", mc.screen instanceof com.xenowarriors.client.distortion.DistortionLookScreen, String.valueOf(mc.screen));
        }, 25));
        l.add(new Step(null, () -> mc.setScreen(null), 5));
        // a Vessel
        l.add(new Step(null, () -> PackTests.server(p -> {
            var a = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            f[0] = a == null ? 0 : (float) a.getValue();
            become(p, 6, make("Brute", 0), 40);
        }), 30));
        l.add(new Step("dist_vessel", () -> PackTests.server(p -> {
            var s = com.xenowarriors.you.You.slot(p);
            var a = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            PackTests.check("vessel: made, and a lot of attack from the start", Distortion.kind(s) == Distortion.Kind.VESSEL && a != null && a.getValue() >= f[0] + 3.9,
                    "kind " + Distortion.kind(s) + " attack " + f[0] + " -> " + (a == null ? "-" : a.getValue()));
            var pool = com.xenowarriors.skill.SkillPool.of(p);
            boolean strikes = pool.stream().anyMatch(e -> e.skill().getId().equals("haymaker")), noEl = pool.stream().noneMatch(e -> e.skill().getId().startsWith("you_bolt") || e.skill().getId().startsWith("you_wave"));
            PackTests.check("vessel: strikes, no element skills", strikes && noEl, "strikes " + strikes + " no element " + noEl);
            PackTests.check("vessel: needs food (the only one)", !com.xenowarriors.character.BigHunger.noHunger(p), "");
            // a strike can leave the foe dizzy
            var h = PackTests.husk(p, 0, 3);
            DistortionEffects.testRoll = true;
            n[0] = DistortionEffects.dizzied;
            com.xenowarriors.combat.SkillContext.callSkill(p, "haymaker", () -> { h.invulnerableTime = 0; return h.hurt(p.damageSources().playerAttack(p), 4F); });
            PackTests.check("vessel: its strike leaves the foe dizzy", DistortionEffects.dizzied > n[0] && DistortionEffects.has(h, DistortionEffects.DIZZY), "dizzied " + (DistortionEffects.dizzied - n[0]));
            // ...but never a wild Vessel (its own kind)
            var v = com.xenowarriors.foes.Foes.VESSEL.get().create(p.serverLevel());
            if (v != null) {
                v.moveTo(p.getX() + 2, p.getY(), p.getZ() + 2, 0, 0); v.addTag("xw_pack"); v.setNoAi(true); p.serverLevel().addFreshEntity(v);
                n[1] = DistortionEffects.immuneBlocks;
                com.xenowarriors.combat.SkillContext.callSkill(p, "haymaker", () -> { v.invulnerableTime = 0; return v.hurt(p.damageSources().playerAttack(p), 2F); });
                PackTests.check("distortions: immune to their own kind's effect", DistortionEffects.immuneBlocks > n[1] && !DistortionEffects.has(v, DistortionEffects.DIZZY), "blocked " + (DistortionEffects.immuneBlocks - n[1]));
            }
            DistortionEffects.testRoll = null;
        }), 20));
        // the marks over wild Distortions
        l.add(new Step(null, () -> n[2] = com.xenowarriors.client.distortion.DistortionRender.marks, 30));
        l.add(new Step("dist_marks", () -> PackTests.check("distortions: a mark over the wild ones", com.xenowarriors.client.distortion.DistortionRender.marks > n[2], "marks " + (com.xenowarriors.client.distortion.DistortionRender.marks - n[2])), 5));
        // White Skin and Muscle Memory (Lv 120+)
        l.add(new Step(null, () -> PackTests.server(p -> { PackTests.clear(p); levels(p, 160); DistortionForms.toggle(p, DistortionForms.WHITE); }), 25));
        l.add(new Step("dist_white_skin", () -> PackTests.server(p -> {
            PackTests.check("vessel: White Skin - on, faster", DistortionForms.on(p, DistortionForms.WHITE) && p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getModifier(java.util.UUID.fromString("7b1d4e2a-9c35-4f60-8a1e-3d5c7f9b2e41")) != null,
                    "on " + DistortionForms.on(p, DistortionForms.WHITE));
            DistortionForms.toggle(p, DistortionForms.WHITE);
            com.xenowarriors.toggle.Toggles.setEnabled(p, com.xenowarriors.toggle.Toggles.Entry.MUSCLE_MEMORY, true);
            DistortionForms.muscleReadyForTest(p);
            com.xenowarriors.karma.Karma.add(p, 100F);
            var h = PackTests.husk(p, 0, 2);
            n[3] = DistortionForms.dodges;
            float hp = p.getHealth();
            p.hurt(p.damageSources().mobAttack(h), 4F);
            p.hurt(p.damageSources().mobAttack(h), 4F);
            PackTests.check("vessel: Muscle Memory dodges everything for a while", DistortionForms.dodges - n[3] >= 2 && p.getHealth() >= hp, "dodges " + (DistortionForms.dodges - n[3]) + " health " + hp + " -> " + p.getHealth());
            com.xenowarriors.toggle.Toggles.setEnabled(p, com.xenowarriors.toggle.Toggles.Entry.MUSCLE_MEMORY, false);
            PackTests.clear(p);
        }), 10));
        // a Spell Caster
        l.add(new Step(null, () -> PackTests.server(p -> become(p, 7, make("Weaver", 1), 120)), 50));
        l.add(new Step("dist_caster", () -> PackTests.server(p -> {
            PackTests.check("spell caster: no hunger, more max Karma", com.xenowarriors.character.BigHunger.noHunger(p) && com.xenowarriors.karma.Karma.max(p) >= 149F && p.getFoodData().getFoodLevel() == 19,
                    "max " + com.xenowarriors.karma.Karma.max(p) + " food " + p.getFoodData().getFoodLevel());
            p.setHealth(6F);
            n[4] = DistortionFood.heals;
            ItemStack bread = new ItemStack(Items.BREAD);
            net.minecraftforge.event.ForgeEventFactory.onItemUseFinish(p, bread, 0, bread);
            PackTests.check("spell caster: food heals it", DistortionFood.heals > n[4] && p.getHealth() > 6F, "health " + p.getHealth());
            com.xenowarriors.karma.Karma.add(p, 1000F);                               // (Karma for it)
            String whyMind = DistortionForms.why(p, DistortionForms.MIND);
            DistortionForms.toggle(p, DistortionForms.MIND);
            PackTests.check("spell caster: State of Mind", DistortionForms.on(p, DistortionForms.MIND), "why " + whyMind + " karma " + com.xenowarriors.karma.Karma.get(p));
        }), 20));
        l.add(new Step(null, () -> PackTests.server(p -> { if (DistortionForms.on(p, DistortionForms.MIND)) DistortionForms.toggle(p, DistortionForms.MIND); p.setHealth(p.getMaxHealth()); }), 5));
        // a Corrupted Soul: a ball under Lv 20
        l.add(new Step(null, () -> PackTests.server(p -> become(p, 8, make("Wisp", 2), 5)), 50));
        l.add(new Step("dist_soul_ball", () -> {
            boolean ball = com.xenowarriors.client.distortion.DistortionRender.ballNow(mc.player);
            PackTests.server(p -> PackTests.check("soul: a floating ball under Lv 20, and it can fly", com.xenowarriors.you.You.slot(p).dball && p.getAbilities().mayfly,
                    "ball " + com.xenowarriors.you.You.slot(p).dball + " fly " + p.getAbilities().mayfly));
            PackTests.check("soul: drawn as its ball", ball, "");
        }, 10));
        l.add(new Step(null, () -> PackTests.server(p -> levels(p, 160)), 30));
        l.add(new Step("dist_soul_body", () -> {
            PackTests.check("soul: its body at Lv 20", !com.xenowarriors.client.distortion.DistortionRender.ballNow(mc.player), "");
            PackTests.server(p -> {
                PackTests.check("soul: weaker - less max Karma", com.xenowarriors.karma.Karma.max(p) <= 71F, "max " + com.xenowarriors.karma.Karma.max(p));
                // eats corrupted shards for XP
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(com.xenowarriors.item.ModItems.CORRUPTED_SHARD.get(), 2));
                n[5] = DistortionFood.shards;
                net.minecraftforge.common.ForgeHooks.onItemRightClick(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                PackTests.check("distortions: eat corrupted shards for XP", DistortionFood.shards > n[5] && p.getMainHandItem().getCount() == 1, "shards " + (DistortionFood.shards - n[5]));
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            });
        }, 5));
        // the Dark Blade (Lv 80) and Demon Claw (Lv 150)
        l.add(new Step(null, () -> PackTests.server(p -> {
            new com.xenowarriors.distortion.DistortionSkills.DarkBlade().use(p);
            com.xenowarriors.karma.Karma.add(p, 1000F);
            PackTests.log("soul: Demon Claw why " + DistortionForms.why(p, DistortionForms.CLAW) + " karma " + com.xenowarriors.karma.Karma.get(p));
            DistortionForms.toggle(p, DistortionForms.CLAW);
        }), 20));
        l.add(new Step("dist_claw_blade", () -> PackTests.server(p -> {
            PackTests.check("soul: the Dark Blade in its hand", p.getMainHandItem().getItem() instanceof com.xenowarriors.distortion.DarkBladeItem, String.valueOf(p.getMainHandItem()));
            PackTests.check("soul: Demon Claw - more damage", DistortionForms.on(p, DistortionForms.CLAW) && Math.abs(com.xenowarriors.you.YouRaces.damageMult(p) - Distortion.SOUL_DAMAGE * DistortionForms.CLAW_DAMAGE) < 0.01F,
                    "mult " + com.xenowarriors.you.YouRaces.damageMult(p));
            com.xenowarriors.distortion.DarkBladeItem.unsummon(p);
        }), 5));
        // possessing a person
        final LivingEntity[] npc = new LivingEntity[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            var h = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(p.serverLevel());
            if (h == null) return;
            h.moveTo(p.getX(), p.getY(), p.getZ() + 3, 180F, 0); h.addTag("xw_pack"); h.setNoAi(true);
            p.serverLevel().addFreshEntity(h);
            h.setHealth(h.getMaxHealth() * 0.3F);
            npc[0] = h;
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            n[6] = Possession.starts;
            String why = Possession.why(p, npc[0]);
            boolean ok = why == null && Possession.start(p, npc[0]);
            PackTests.check("soul: possesses a weakened person", ok && Possession.active(p) && npc[0].isRemoved(), "why " + why);
            PackTests.check("soul: their stats on top of yours", Possession.bonus(p, com.xenowarriors.stats.Stat.ATTACK) > 0, "bonus " + Possession.bonus(p, com.xenowarriors.stats.Stat.ATTACK));
        }), 25));
        l.add(new Step("dist_possessed", () -> PackTests.server(p -> {
            int before = p.serverLevel().getEntitiesOfClass(com.xenowarriors.npc.HumanNpcEntity.class, p.getBoundingBox().inflate(8)).size();
            Possession.end(p, null);
            int after = p.serverLevel().getEntitiesOfClass(com.xenowarriors.npc.HumanNpcEntity.class, p.getBoundingBox().inflate(8)).size();
            PackTests.check("soul: out of the body, the person comes back", !Possession.active(p) && after == before + 1, before + " -> " + after);
            if (DistortionForms.on(p, DistortionForms.CLAW)) DistortionForms.toggle(p, DistortionForms.CLAW);
            PackTests.clear(p);
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.CharacterManager.setCharacter(p, com.xenowarriors.character.CharacterType.STEVIE);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        }), 30));
    }
}
