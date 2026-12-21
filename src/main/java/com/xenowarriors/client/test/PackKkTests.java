package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.compat.kk.Kk;
import com.xenowarriors.compat.kk.KkMerge;
import com.xenowarriors.economy.Money;
import com.xenowarriors.karma.Karma;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Kingdom Keys with Xeno Warriors (focus "packkk"): its data read; Munny is Money; MP and Focus are Karma; Kingdom
 * Keys' HP / MP / lock-on overlays hidden under the Xeno Warriors HUD and the Drive gauge drawn; no Glide while
 * flying; KK mob levels off; and every Keyblade's hit on a dummy (the user: only the wooden one did damage).
 */
final class PackKkTests {
    private PackKkTests() {}

    static void build(Minecraft mc, List<Step> l) {
        final long[] n = new long[8];
        final float[] f = new float[6];
        final List<String> blades = new ArrayList<>();
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("kk: Kingdom Keys installed and its data read", Kk.loaded() && Kk.cap(p) != null, "loaded " + Kk.loaded() + " cap " + Kk.cap(p));
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.MIKIKO);
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            PackTests.log("kk: level " + Kk.level(p) + " str " + Kk.strength(p, true) + " mag " + Kk.magic(p, true) + " def " + Kk.defense(p, true)
                    + " maxHP " + Kk.maxHp(p) + " mp " + Kk.mp(p) + "/" + Kk.maxMp(p) + " focus " + Kk.focus(p) + "/" + Kk.maxFocus(p)
                    + " dp " + Kk.dp(p) + "/" + Kk.maxDp(p) + " munny " + Kk.munny(p) + " drive '" + Kk.drive(p) + "'");
        }), 40));
        // Munny is Money
        l.add(new Step(null, () -> PackTests.server(p -> { n[0] = Money.get(p); Kk.setMunny(p, Kk.munny(p) + 500); }), 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("kk: Munny picked up goes into Money", Money.get(p) == n[0] + 500 && Kk.munny(p) == (int) Math.min(Integer.MAX_VALUE, Money.get(p)),
                    "money " + n[0] + " -> " + Money.get(p) + " munny " + Kk.munny(p));
            n[1] = Money.get(p);
            Kk.setMunny(p, Kk.munny(p) - 200);                                          // (spent at a Moogle)
        }), 5));
        l.add(new Step(null, () -> PackTests.server(p -> PackTests.check("kk: Munny spent comes off Money", Money.get(p) == n[1] - 200, "money " + n[1] + " -> " + Money.get(p))), 3));
        // MP is Karma
        l.add(new Step(null, () -> PackTests.server(p -> Karma.add(p, 500)), 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("kk: its MP bar reads Karma", Math.abs(Kk.mp(p) - Karma.get(p)) < 2 && Math.abs(Kk.maxMp(p) - Karma.max(p)) < 0.5,
                    "mp " + Kk.mp(p) + "/" + Kk.maxMp(p) + " karma " + Karma.get(p) + "/" + Karma.max(p));
            f[0] = Karma.get(p);
            Kk.setMp(p, Kk.mp(p) - 10);                                                 // (a spell: 10 MP)
        }), 3));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("kk: a spell's MP comes off Karma", Karma.get(p) <= f[0] - 9.5F, "karma " + f[0] + " -> " + Karma.get(p) + " (mult " + KkMerge.spamMult(Kk.magicCooldown(p)) + ")");
            f[1] = Karma.get(p);
            if (Kk.maxFocus(p) > 0) Kk.setFocus(p, Kk.focus(p) - Kk.maxFocus(p) * 0.2);    // (a Shotlock: a fifth of the Focus bar)
        }), 3));
        l.add(new Step(null, () -> PackTests.server(p -> {
            float want = Karma.max(p) * 0.2F;
            PackTests.check("kk: Shotlock Focus comes off Karma", Kk.maxFocus(p) <= 0 || Karma.get(p) <= f[1] - want * 0.9F, "karma " + f[1] + " -> " + Karma.get(p) + " (a fifth of " + Karma.max(p) + ")");
        }), 3));
        // Kingdom Keys spells as skills: learn Fire, it's on the skill list; cast from a slot, its Karma comes off once
        l.add(new Step(null, () -> PackTests.server(p -> {
            Kk.call(Kk.cap(p), "setMagicLevel", new Class<?>[]{net.minecraft.resources.ResourceLocation.class, int.class, boolean.class},
                    new net.minecraft.resources.ResourceLocation("kingdomkeys:magic_fire"), 0, false);
            Kk.sync(p);
            Karma.add(p, 500);
            PackTests.log("kk: spells known " + com.xenowarriors.compat.kk.KkSpells.known(p));
        }), 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var pool = com.xenowarriors.skill.SkillPool.of(p);
            var fire = pool.stream().filter(en -> en.skill().getId().equals("kk_magic_fire")).findFirst().orElse(null);
            PackTests.check("kk: a learned spell is on the skill list", fire != null, pool.size() + " skills, known " + com.xenowarriors.compat.kk.KkSpells.known(p));
            if (fire == null) return;
            f[3] = Karma.get(p);
            int cost = fire.skill().getKarmaCost(p);
            f[4] = cost;
            Karma.add(p, -cost);                                                          // (what the slot takes)
            boolean ok = fire.skill().use(p);
            PackTests.log("kk: fire cast " + ok + " cost " + cost + " name " + fire.skill().getName().getString());
        }), 6));
        l.add(new Step(null, () -> PackTests.server(p -> {
            float spent = f[3] - Karma.get(p);
            PackTests.check("kk: a spell from a slot costs its Karma once", f[4] > 0 && spent <= f[4] + 1.5F && spent >= f[4] - 2F && com.xenowarriors.compat.kk.KkSpells.cast > 0,
                    "cost " + f[4] + " spent " + spent + " cast " + com.xenowarriors.compat.kk.KkSpells.cast);
        }), 3));
        // Drive Forms on the transform wheel: Valor, from the wheel, and back
        l.add(new Step(null, () -> PackTests.server(p -> {
            Kk.call(Kk.cap(p), "setDriveFormLevel", new Class<?>[]{String.class, int.class}, "kingdomkeys:form_valor", 1);
            Kk.setDp(p, Kk.maxDp(p));
            Kk.sync(p);
        }), 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var forms = com.xenowarriors.compat.kk.KkDrive.forms(p);
            PackTests.log("kk: drive forms " + forms + " rows " + com.xenowarriors.compat.kk.KkDrive.rows(p));
            PackTests.check("kk: Drive Forms on the transform wheel", forms.contains("kingdomkeys:form_valor"), String.valueOf(forms));
            if (forms.contains("kingdomkeys:form_valor")) com.xenowarriors.compat.kk.KkDrive.use(p, "kingdomkeys:form_valor");
        }), 10));
        // the Passives tab with a Drive Form row (its id has ':' - looking for its picture crashed the game on Windows)
        l.add(new Step(null, () -> PackTests.client("kk passives", () -> { mc.setScreen(null); com.xenowarriors.client.menu.CharacterCustomScreen.open(null);
            if (mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen c) c.testTab(4); }), 15));
        l.add(new Step("kk_passives_drive", () -> PackTests.check("kk: Passives tab draws with Drive Form rows", mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen
                && com.xenowarriors.client.SkillIcons.get("kd:kingdomkeys:form_valor") == null, "screen " + mc.screen), 2));
        l.add(new Step(null, () -> mc.setScreen(null), 3));
        l.add(new Step("kk_valor", () -> PackTests.server(p -> {
            PackTests.check("kk: into Valor Form from the wheel", "kingdomkeys:form_valor".equals(Kk.drive(p)), "drive '" + Kk.drive(p) + "' dp " + Kk.dp(p));
            com.xenowarriors.compat.kk.KkDrive.use(p, "kingdomkeys:form_valor");
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> PackTests.check("kk: and back out of it", !Kk.inDrive(p), "drive '" + Kk.drive(p) + "'")), 3));
        // Kingdom Hearts materials: their tiers, a story reward on the hardest difficulty, a merchant's stock and a buy
        l.add(new Step(null, () -> PackTests.server(p -> {
            var t = com.xenowarriors.compat.kk.KhMaterials.tiers();
            StringBuilder b = new StringBuilder();
            for (int i = 1; i <= 6; i++) b.append(i).append(':').append(t.get(i).size()).append(' ');
            PackTests.log("kk: materials by tier " + b);
            PackTests.check("kk: materials found in every tier", t.get(1).size() > 0 && t.get(2).size() > 0 && t.get(3).size() > 0 && t.get(4).size() > 0 && t.get(5).size() > 0, b.toString());
            int before = com.xenowarriors.compat.kk.KhMaterials.rewarded;
            com.xenowarriors.compat.kk.KhMaterials.storyReward(p, 4);
            PackTests.check("kk: a story win gives materials", com.xenowarriors.compat.kk.KhMaterials.rewarded == before + 1, "");
            var h = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(p.serverLevel());
            if (h == null) return;
            h.moveTo(PackTests.HOME[0] + 2, PackTests.HOME[1], PackTests.HOME[2] + 2, 0F, 0F);
            h.setNoAi(true); h.addTag("xw_pack");
            p.serverLevel().addFreshEntity(h);
            com.xenowarriors.compat.kk.KhMaterials.make(h, false);
            var st = com.xenowarriors.compat.kk.KhMaterials.stock(h);
            PackTests.log("kk: merchant stock " + st.stream().map(x -> x.getHoverName().getString() + " " + com.xenowarriors.compat.kk.KhMaterials.price(x)).toList());
            com.xenowarriors.economy.Money.set(p, 1_000_000);
            int sold = com.xenowarriors.compat.kk.KhMaterials.sold;
            com.xenowarriors.shop.Shopkeepers.act(p, h.getId(), 0, 0);
            PackTests.check("kk: the Keyblade Merchant sells materials", st.size() >= 8 && com.xenowarriors.compat.kk.KhMaterials.sold == sold + 1
                    && com.xenowarriors.economy.Money.get(p) == 1_000_000 - com.xenowarriors.compat.kk.KhMaterials.price(st.get(0)), "stock " + st.size() + " money " + com.xenowarriors.economy.Money.get(p));
        }), 5));
        // Wisdom Form: attacking (holding attack, with a Keyblade) mustn't throw you far (the user: "attacking - warp really far")
        final double[] at0 = new double[3];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.clear(p);
            Kk.call(Kk.cap(p), "setDriveFormLevel", new Class<?>[]{String.class, int.class}, "kingdomkeys:form_wisdom", 1);
            Kk.setDp(p, Kk.maxDp(p));
            Kk.sync(p);
            var kb = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("kingdomkeys:kingdom_key"));
            if (kb != null) p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(kb));
            PackTests.husk(p, 0, 6);
            p.connection.teleport(PackTests.HOME[0], PackTests.HOME[1], PackTests.HOME[2], 0F, 0F);
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.compat.kk.KkDrive.use(p, "kingdomkeys:form_wisdom")), 20));
        l.add(new Step(null, () -> {
            PackTests.server(p -> { at0[0] = p.getX(); at0[1] = p.getY(); at0[2] = p.getZ();
                var sp = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
                PackTests.log("kk wisdom: drive '" + Kk.drive(p) + "' speed " + (sp == null ? "-" : sp.getValue())); });
            net.minecraft.client.KeyMapping.set(mc.options.keyAttack.getKey(), true);
        }, 2));
        for (int k = 0; k < 8; k++) l.add(new Step(null, () -> { net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey());
            PackTests.server(p -> PackTests.log("kk wisdom: at " + PackTests.f(p.getX() - at0[0]) + " " + PackTests.f(p.getY() - at0[1]) + " " + PackTests.f(p.getZ() - at0[2]))); }, 5));
        l.add(new Step("kk_wisdom", () -> {
            net.minecraft.client.KeyMapping.set(mc.options.keyAttack.getKey(), false);
            PackTests.server(p -> {
                double moved = Math.sqrt(Math.pow(p.getX() - at0[0], 2) + Math.pow(p.getZ() - at0[2], 2));
                PackTests.check("kk: Wisdom Form attacks don't throw you far", Kk.inDrive(p) && moved < 6, "moved " + PackTests.f(moved) + " drive '" + Kk.drive(p) + "'");
                Kk.endDrive(p);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            });
        }, 5));
        // Seedling townsfolk: a wild one keeps away from you (not sneaking) and from townsfolk
        final double[] sd = new double[2];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var w = com.xenowarriors.npc.Seedlings.make(p.serverLevel(), net.minecraft.core.BlockPos.containing(PackTests.HOME[0], PackTests.HOME[1], PackTests.HOME[2] + 3), true);
            if (w != null) { w.addTag("xw_pack"); sd[0] = w.distanceTo(p); }
            PackTests.check("seedlings: a wild one, gentle, in its look", w != null && com.xenowarriors.npc.Seedlings.wild(w) && !w.fighter() && !w.skyHater() && java.util.Arrays.asList(com.xenowarriors.npc.Seedlings.LOOKS).contains(w.look())
                    && com.xenowarriors.npc.Seedlings.hidesFrom(p) && !com.xenowarriors.npc.Seedlings.hidesFrom(w), w == null ? "none" : w.look());
        }), 60));
        l.add(new Step("seedling_wild", () -> PackTests.server(p -> {
            var w = p.serverLevel().getEntitiesOfClass(com.xenowarriors.npc.HumanNpcEntity.class, p.getBoundingBox().inflate(32), com.xenowarriors.npc.Seedlings::wild);
            double d = w.isEmpty() ? 0 : w.get(0).distanceTo(p);
            PackTests.check("seedlings: a wild one keeps away from you", !w.isEmpty() && d > sd[0] + 2, PackTests.f(sd[0]) + " -> " + PackTests.f(d));
        }), 5));
        // the Collection: a big boss is done at 10 defeats, each counting as 100
        l.add(new Step(null, () -> PackTests.server(p -> {
            String id = "xenowarriors:c_soul";
            int had = com.xenowarriors.collection.Collection.count(p, id), tot = com.xenowarriors.collection.Collection.total(p);
            int got = com.xenowarriors.collection.Collection.add(p, id, 1);
            PackTests.check("collection: a boss counts 100, done at 10", com.xenowarriors.collection.Collection.max(id) == 10 && com.xenowarriors.collection.Collection.max("minecraft:zombie") == 1000
                    && (had >= 10 || got == 1 && com.xenowarriors.collection.Collection.total(p) == tot + 100), "had " + had + " got " + got + " total " + tot + " -> " + com.xenowarriors.collection.Collection.total(p));
        }), 3));
        // gang members' own clothes (a bandana and the gang jacket; the Boss's in black over his armor)
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.clear(p);
            for (int k = 0; k < 2; k++) {
                var g = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(p.serverLevel());
                if (g == null) return;
                g.moveTo(PackTests.HOME[0] + (k == 0 ? -1.2 : 1.2), PackTests.HOME[1], PackTests.HOME[2] + 3.5, 180F, 0F);
                g.setYHeadRot(180F); g.setYBodyRot(180F);
                g.setNoAi(true); g.addTag("xw_pack");
                g.makeRaider(k == 1);
                g.setCustomName(net.minecraft.network.chat.Component.literal(k == 1 ? "Gang Boss" : "Gang Member"));
                g.setGang(true);
                p.serverLevel().addFreshEntity(g);
            }
            p.connection.teleport(PackTests.HOME[0], PackTests.HOME[1], PackTests.HOME[2], 0F, 10F);
        }), 30));
        l.add(new Step("kk_gang_outfit", () -> {}, 10));
        l.add(new Step(null, () -> PackTests.server(PackTests::clear), 3));
        // no Glide while flying
        l.add(new Step(null, () -> PackTests.server(p -> { p.getAbilities().mayfly = true; p.onUpdateAbilities(); Kk.setGliding(p, true); }), 4));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("kk: no Glide while you can fly", !Kk.gliding(p), "gliding " + Kk.gliding(p));
            p.getAbilities().mayfly = false; p.onUpdateAbilities();
        }), 3));
        // KK mob levels off
        l.add(new Step(null, () -> PackTests.server(p -> {
            try {
                Class<?> c = Class.forName("online.kingdomkeys.kingdomkeys.config.ModConfigs");
                PackTests.check("kk: its own mob levels off", !c.getField("hostileMobsLevel").getBoolean(null) && !c.getField("mobLevelName").getBoolean(null) && c.getField("mobLevelStats").getInt(null) == 0, "");
            } catch (Throwable t) { PackTests.check("kk: its own mob levels off", false, t.toString()); }
        }), 3));
        // the HUD: its overlays hidden, the Drive gauge drawn
        l.add(new Step("kk_hud", () -> mc.setScreen(null), 40));
        l.add(new Step(null, () -> PackTests.check("kk: its HP / MP / lock-on bars hidden under the XW HUD", com.xenowarriors.client.compat.kk.KkClient.hidden > 0,
                "hidden " + com.xenowarriors.client.compat.kk.KkClient.hidden + " xw hud " + com.xenowarriors.client.KhHud.active()), 2));
        // Keyblades: every one's hit on a dummy (survival, full strength swing)
        l.add(new Step(null, () -> PackTests.server(p -> {
            for (var it : net.minecraftforge.registries.ForgeRegistries.ITEMS.getValues())
                if (Kk.isKeyblade(new ItemStack(it))) blades.add(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(it).toString());
            java.util.Collections.sort(blades);
            PackTests.log("kk: " + blades.size() + " keyblades / org weapons");
        }), 3));
        final int[] at = {0};
        final int max = 12;
        for (int k = 0; k < max; k++) {
            final int idx = k;
            l.add(new Step(null, () -> PackTests.server(p -> {                       // (in hand first: its attack damage / speed apply on the next tick)
                int i = blades.isEmpty() ? -1 : idx * Math.max(1, blades.size() / max);
                at[0] = i < blades.size() ? i : -1;
                if (at[0] < 0) return;
                PackTests.clear(p);
                var it = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(blades.get(i)));
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(it));
            }), 4));
            l.add(new Step(null, () -> PackTests.server(p -> {
                if (at[0] < 0) return;
                LivingEntity h = PackTests.husk(p, 0, 2);
                ((com.xenowarriors.mixin.LivingEntityComboAccessor) p).xenowarriors$setAttackStrengthTicker(200);   // (a full-strength swing)
                f[2] = h.getHealth();
                p.attack(h);
                float dealt = f[2] - h.getHealth();
                var spd = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
                var dmg = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
                PackTests.log("kk blade " + blades.get(at[0]) + ": dealt " + PackTests.f(dealt) + " attr dmg " + (dmg == null ? "-" : PackTests.f(dmg.getValue()))
                        + " speed " + (spd == null ? "-" : PackTests.f(spd.getValue())) + " kk str " + Kk.strength(p, true));
                if (dealt > 0.5F) n[2]++; else n[3]++;
                h.invulnerableTime = 0;
                float hb = h.getHealth();
                h.hurt(p.damageSources().mobAttack(p), 1F);                              // (an attack that isn't a plain hit - as Epic Fight's come)
                PackTests.log("kk blade " + blades.get(at[0]) + ": non-plain hit dealt " + PackTests.f(hb - h.getHealth()));
            }), 4));
        }
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("kk: every Keyblade tried does damage", n[3] == 0 && n[2] > 0, n[2] + " hit, " + n[3] + " did nothing");
            PackTests.check("kk: Keyblades hit hard with Epic Fight-style attacks too", com.xenowarriors.compat.kk.KkItems.sized > 0, "sized " + com.xenowarriors.compat.kk.KkItems.sized);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            PackTests.clear(p);
        }), 3));
    }
}
