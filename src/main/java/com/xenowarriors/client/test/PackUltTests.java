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
        h.getPersistentData().putInt("xw_lvl", 1);           // (no level from EnemyScaling: it raised their health after the "before" reading)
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
                p.setYRot(-23F); p.setXRot(25F);                     // (aim at it: the client's own look comes back otherwise)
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
        // the Aurora Trader: one of a village's townsfolk; vehicles, Government supplies (counts as a terminal), a Recarnet Pass
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.clear(p);
            var lv = p.serverLevel();
            com.xenowarriors.npc.HumanNpcEntity shop = null;
            for (int i = 0; i < 4; i++) {
                var hn = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(lv);
                if (hn == null) continue;
                hn.moveTo(p.getX() + 3 + i, p.getY(), p.getZ() + 3, 0, 0);
                hn.setNoAi(true);
                lv.addFreshEntity(hn);
                if (i == 0) { com.xenowarriors.shop.Shopkeepers.make(hn); shop = hn; }
            }
            var t = shop == null ? null : com.xenowarriors.shop.AuroraTraders.settle(lv, shop);
            PackTests.check("aurora trader: a village's townsperson becomes one", t != null && com.xenowarriors.shop.AuroraTraders.is(t) && !com.xenowarriors.shop.Shopkeepers.is(t),
                    t == null ? "none" : t.getCustomName().getString());
            if (t == null) return;
            com.xenowarriors.economy.Money.set(p, 5000);
            int passes = com.xenowarriors.shop.AuroraTraders.passes;
            com.xenowarriors.shop.AuroraTraders.act(p, t, 2);
            boolean has = p.getInventory().contains(new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.RECARNET_PASS.get()));
            PackTests.check("aurora trader: sells a Recarnet Pass for Money", com.xenowarriors.shop.AuroraTraders.passes > passes && has
                    && (p.isCreative() || com.xenowarriors.economy.Money.get(p) == 5000 - com.xenowarriors.shop.AuroraTraders.PASS_PRICE), "money " + com.xenowarriors.economy.Money.get(p) + " pass " + has);
            p.teleportTo(t.getX() + 2, t.getY(), t.getZ());
            com.xenowarriors.shop.AuroraTraders.act(p, t, 1);
            PackTests.check("aurora trader: counts as a Government Supply Terminal", com.xenowarriors.gov.GovShop.atTerminalForC2(p), "at terminal " + com.xenowarriors.gov.GovShop.atTerminalForC2(p));
        }), 20));
        l.add(new Step("aurora_trader_menu", () -> PackTests.server(p -> {
            var t = p.serverLevel().getEntitiesOfClass(com.xenowarriors.npc.HumanNpcEntity.class, p.getBoundingBox().inflate(16), com.xenowarriors.shop.AuroraTraders::is);
            if (!t.isEmpty()) com.xenowarriors.shop.AuroraTraders.open(p, t.get(0));
        }), 30));
        l.add(new Step("aurora_trader_screen", () -> PackTests.client("aurora trader screen", () -> {
            PackTests.check("aurora trader: their menu opens (the shop screen, three rows)", mc.screen instanceof com.xenowarriors.client.ShopScreen, mc.screen == null ? "none" : mc.screen.getClass().getSimpleName());
            mc.setScreen(null);
        }), 5));
        // a sword swing cuts the grass in front (an orb and a Money note out of it, at a test chance of 1)
        l.add(new Step(null, () -> PackTests.server(p -> {
            var lv = p.serverLevel();
            p.setYRot(0F); p.setXRot(0F);
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0F, 0F);
            net.minecraft.core.BlockPos f = p.blockPosition();
            for (int dx = -1; dx <= 1; dx++) for (int dz = 1; dz <= 2; dz++) {
                lv.setBlock(f.offset(dx, -1, dz), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                lv.setBlock(f.offset(dx, 0, dz), net.minecraft.world.level.block.Blocks.GRASS.defaultBlockState(), 2);
            }
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
            int c0 = com.xenowarriors.world.GrassCutting.cut, o0 = com.xenowarriors.world.GrassCutting.orbs, n0 = com.xenowarriors.world.GrassCutting.notes;
            com.xenowarriors.world.GrassCutting.testChance = 1F;
            com.xenowarriors.world.GrassCutting.swing(p);
            com.xenowarriors.world.GrassCutting.testChance = -1F;
            boolean gone = lv.getBlockState(f.offset(0, 0, 1)).isAir();
            PackTests.check("grass: a sword swing cuts the grass in front", com.xenowarriors.world.GrassCutting.cut - c0 >= 4 && gone, "cut " + (com.xenowarriors.world.GrassCutting.cut - c0) + " gone " + gone);
            PackTests.check("grass: health orbs and Money can come out of it", com.xenowarriors.world.GrassCutting.orbs > o0 && com.xenowarriors.world.GrassCutting.notes > n0,
                    "orbs " + (com.xenowarriors.world.GrassCutting.orbs - o0) + " notes " + (com.xenowarriors.world.GrassCutting.notes - n0));
            lv.setBlock(f.offset(0, -1, -1), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            lv.setBlock(f.offset(0, 0, -1), net.minecraft.world.level.block.Blocks.GRASS.defaultBlockState(), 2);
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var lv = p.serverLevel();
            net.minecraft.core.BlockPos f = p.blockPosition();
            com.xenowarriors.world.GrassCutting.swing(p);
            PackTests.check("grass: ...not behind them", lv.getBlockState(f.offset(0, 0, -1)).is(net.minecraft.world.level.block.Blocks.GRASS), "behind " + lv.getBlockState(f.offset(0, 0, -1)));
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        }), 10));
        // the party menu with a big party: two rows, pages past that - everyone on screen
        final int[] lim0 = new int[1];
        l.add(new Step(null, () -> { PackTests.server(p -> { lim0[0] = com.xenowarriors.bot.OffDuty.partyLimit(); com.xenowarriors.bot.OffDuty.setPartyLimit(p.server, 12); }); }, 5));
        l.add(new Step(null, () -> mc.setScreen(new com.xenowarriors.client.party.PartySetupScreen()), 40));
        l.add(new Step("party_12", () -> PackTests.client("party 12", () -> {
            boolean ok = mc.screen instanceof com.xenowarriors.client.party.PartySetupScreen s && s.testFits() && com.xenowarriors.client.party.PartySetupScreen.lastCards() != null
                    && com.xenowarriors.client.party.PartySetupScreen.lastCards().limit() == 12;
            PackTests.check("party menu: a party of 12 - every slot on screen", ok, "limit " + (com.xenowarriors.client.party.PartySetupScreen.lastCards() == null ? "?" : com.xenowarriors.client.party.PartySetupScreen.lastCards().limit()));
        }), 2));
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.bot.OffDuty.setPartyLimit(p.server, 30)), 60));
        l.add(new Step("party_30", () -> PackTests.client("party 30", () -> {
            if (!(mc.screen instanceof com.xenowarriors.client.party.PartySetupScreen s)) { PackTests.check("party menu: 30", false, "no screen"); return; }
            boolean fits = s.testFits();
            s.testPage(1);
            boolean fits2 = s.testFits() && s.testPage() == 1;
            PackTests.check("party menu: a party of 30 - pages, each one fits", fits && fits2, "page 1 " + fits + " page 2 " + fits2);
        }), 2));
        l.add(new Step("party_30_page2", () -> {}, 5));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> com.xenowarriors.bot.OffDuty.setPartyLimit(p.server, Math.max(1, lim0[0]))); }, 5));
        // Endless Style of Life: song after song, Karma draining, gold Karma notes; the Freedom Fighters' at Lv 500
        final int[] u0 = new int[4];
        l.add(new Step(null, () -> PackTests.server(p -> {
            var stevie = com.xenowarriors.skill.SkillPool.ultimates(CharacterType.STEVIE);
            var lastUlt = stevie.isEmpty() ? null : stevie.get(stevie.size() - 1);
            PackTests.check("endless style: a Freedom Fighter's ultimate at Lv 500", lastUlt != null && lastUlt.skill().getId().equals(com.xenowarriors.skill.ffr.KamatsuNorio.Ultimate.ID) && lastUlt.unlockLevel() == 500,
                    lastUlt == null ? "none" : lastUlt.skill().getId() + " at " + lastUlt.unlockLevel());
            var rhalix = com.xenowarriors.skill.SkillPool.ultimates(CharacterType.RHALIX);
            PackTests.check("endless style: ...not for others (Rhalix)", rhalix.stream().noneMatch(e -> e.skill().getId().equals(com.xenowarriors.skill.ffr.KamatsuNorio.Ultimate.ID)), "");
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.recarnet.AuroraSecurity.testOff = true;
            com.xenowarriors.skill.ffr.KamatsuNorio.testAnySeason = true;
            for (int i = 0; i < 3; i++) PackTests.husk(p, -3 + i * 3, 4);
            com.xenowarriors.karma.Karma.add(p, 500F);
            u0[0] = com.xenowarriors.skill.ffr.KamatsuNorio.songChanges; u0[1] = com.xenowarriors.skill.ffr.KamatsuNorio.karmaNotesHit; u0[2] = com.xenowarriors.skill.ffr.KamatsuNorio.karmaOuts;
            boolean on = new com.xenowarriors.skill.ffr.KamatsuNorio.Ultimate().use(p);
            PackTests.check("endless style: it starts", on && com.xenowarriors.skill.ffr.KamatsuNorio.ultForTest(p).startsWith("ult true"), com.xenowarriors.skill.ffr.KamatsuNorio.ultForTest(p));
        }), 40));
        l.add(new Step(null, () -> { if (com.xenowarriors.client.rhythm.RhythmScreen.last != null) com.xenowarriors.client.rhythm.RhythmScreen.last.autoplayForTest(); }, 60));
        l.add(new Step("endless_next_song", () -> PackTests.server(p -> {
            PackTests.check("endless style: the song's done - the next one starts", com.xenowarriors.skill.ffr.KamatsuNorio.songChanges > u0[0] && com.xenowarriors.skill.ffr.KamatsuNorio.dancing(p),
                    com.xenowarriors.skill.ffr.KamatsuNorio.ultForTest(p));
            u0[3] = com.xenowarriors.client.rhythm.RhythmScreen.karmaShown;
            com.xenowarriors.skill.ffr.KamatsuNorio.karmaNoteForTest(p);
        }), 8));                                                 // (soon: a note reaches the receptors in under a second and goes by)
        l.add(new Step("endless_karma_note", () -> PackTests.client("endless karma note", () -> {
            var rs = com.xenowarriors.client.rhythm.RhythmScreen.last;
            boolean shown = com.xenowarriors.client.rhythm.RhythmScreen.karmaShown > u0[3];
            if (rs != null && rs.karmaForTest() > 0) rs.karmaHitForTest();
            PackTests.check("endless style: a gold Karma note comes up", shown, "shown " + (com.xenowarriors.client.rhythm.RhythmScreen.karmaShown - u0[3]) + " screen " + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()));
        }), 20));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("endless style: hitting it gives Karma back", com.xenowarriors.skill.ffr.KamatsuNorio.karmaNotesHit > u0[1], "hit " + (com.xenowarriors.skill.ffr.KamatsuNorio.karmaNotesHit - u0[1]));
            com.xenowarriors.karma.Karma.add(p, -com.xenowarriors.karma.Karma.get(p) + 3F);      // (nearly out)
        }), 60));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("endless style: out of Karma - it ends", com.xenowarriors.skill.ffr.KamatsuNorio.karmaOuts > u0[2] && !com.xenowarriors.skill.ffr.KamatsuNorio.dancing(p),
                    "outs " + (com.xenowarriors.skill.ffr.KamatsuNorio.karmaOuts - u0[2]) + " " + com.xenowarriors.skill.ffr.KamatsuNorio.ultForTest(p));
            com.xenowarriors.skill.ffr.KamatsuNorio.testAnySeason = false;
            PackTests.clear(p);
        }), 5));
        // Karma Blast's tiers (as Stevie): tier 2 Barrage overheats after a tenth of the Karma; tier 3 keeps firing held down
        final int[] kb = new int[4];
        final LivingEntity[] dummy = new LivingEntity[1];
        l.add(new Step(null, () -> UiTest.character(CharacterType.STEVIE), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            com.xenowarriors.recarnet.AuroraSecurity.testOff = true;
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.setYRot(0F); p.setXRot(0F); p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0F, 0F);
            dummy[0] = PackTests.husk(p, 0, 6);
            com.xenowarriors.karma.Karma.add(p, 500F);
            com.xenowarriors.skill.SkillLevels.setForTest(p, "karma_blast", 2, 1);
            com.xenowarriors.skill.SkillManager.resetCooldowns(p);
            kb[0] = com.xenowarriors.skill.sp.DojoSkills.KarmaBlast.shots; kb[1] = com.xenowarriors.skill.sp.DojoSkills.KarmaBlast.overheats;
            var blast = new com.xenowarriors.skill.sp.DojoSkills.KarmaBlast(0x6A4AE0);
            for (int i = 0; i < 16; i++) com.xenowarriors.skill.ServerScheduler.later(i * 6, () -> com.xenowarriors.skill.SkillManager.useFree(p, blast, com.xenowarriors.toggle.Toggles.RL_COOLDOWN));
        }), 110));
        l.add(new Step(null, () -> PackTests.server(p -> {
            int shots = com.xenowarriors.skill.sp.DojoSkills.KarmaBlast.shots - kb[0], heats = com.xenowarriors.skill.sp.DojoSkills.KarmaBlast.overheats - kb[1];
            long left = com.xenowarriors.skill.SkillManager.freeCooldownLeft(p, new com.xenowarriors.skill.sp.DojoSkills.KarmaBlast(0x6A4AE0));
            PackTests.check("karma blast barrage (tier 2): shot after shot, then it overheats", shots >= 8 && heats >= 1, "shots " + shots + " overheats " + heats + " cooldown left " + left);
            PackTests.check("karma blast: reaches further each tier", com.xenowarriors.skill.sp.DojoSkills.KarmaBlast.range(10) > com.xenowarriors.skill.sp.DojoSkills.KarmaBlast.range(1) + 20, "");
            PackTests.check("karma blast: the overheat shortens from tier 4", com.xenowarriors.skill.sp.DojoSkills.KarmaBlast.overheat(10) < com.xenowarriors.skill.sp.DojoSkills.KarmaBlast.overheat(3) / 3, "t3 " + com.xenowarriors.skill.sp.DojoSkills.KarmaBlast.overheat(3) + " t10 " + com.xenowarriors.skill.sp.DojoSkills.KarmaBlast.overheat(10));
            com.xenowarriors.skill.SkillLevels.setForTest(p, "karma_blast", 3, 1);
            com.xenowarriors.skill.SkillManager.resetCooldowns(p);
            com.xenowarriors.karma.Karma.add(p, 500F);
            com.xenowarriors.toggle.Toggles.setRl(p, "karma_blast");
            kb[2] = com.xenowarriors.skill.sp.DojoSkills.KarmaBlast.shots; kb[3] = com.xenowarriors.client.TransformKeyClient.heldSent;
        }), 10));
        l.add(new Step(null, () -> com.xenowarriors.client.TransformKeyClient.testHold = true, 40));
        l.add(new Step(null, () -> {
            com.xenowarriors.client.TransformKeyClient.testHold = false;
            PackTests.server(p -> PackTests.check("karma blast (tier 3): holding the middle click keeps it firing",
                    com.xenowarriors.skill.sp.DojoSkills.KarmaBlast.shots - kb[2] >= 3, "held sends " + (com.xenowarriors.client.TransformKeyClient.heldSent - kb[3]) + " shots " + (com.xenowarriors.skill.sp.DojoSkills.KarmaBlast.shots - kb[2])));
        }, 10));
        // Karma Strike: tier 2's Barrage at who you're locked on to
        final int[] ks = new int[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.skill.SkillLevels.setForTest(p, "you_strike", 4, 1);
            if (dummy[0] != null) com.xenowarriors.toggle.Passives.lockedOn(p, dummy[0].getId());
            ks[0] = com.xenowarriors.you.YouSkillSet.KarmaStrike.barrageDashes;
            new com.xenowarriors.you.YouSkillSet.KarmaStrike().use(p);
        }), 40));
        l.add(new Step("strike_barrage", () -> PackTests.server(p -> {
            int n = com.xenowarriors.you.YouSkillSet.KarmaStrike.barrageDashes - ks[0];
            PackTests.check("karma strike barrage (tier 4): dash after dash at the locked-on target", n >= com.xenowarriors.you.YouSkillSet.KarmaStrike.barrageHits(4) - 1, "dashes " + n);
            PackTests.check("karma strike: the dash grows each tier", com.xenowarriors.you.YouSkillSet.KarmaStrike.dashTicks(10) > com.xenowarriors.you.YouSkillSet.KarmaStrike.dashTicks(1) * 2, "");
            PackTests.clear(p);
        }), 5));
        l.add(new Step(null, () -> UiTest.character(CharacterType.RHALIX), 40));
        // the passives' page arrows: a real click on the arrow turns the page
        final String[] arrow = {""};
        l.add(new Step(null, () -> PackTests.server(p -> {                // (enough passives for a second page: every ability's)
            for (com.xenowarriors.apl.Apl.Ability a : com.xenowarriors.apl.Apl.Ability.values()) com.xenowarriors.apl.Apl.setForTest(p, a, 1);
            com.xenowarriors.toggle.Toggles.send(p);
        }), 20));
        l.add(new Step(null, () -> { com.xenowarriors.client.menu.CharacterCustomScreen.open(null); if (mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen c) c.testTab(4); }, 60));
        l.add(new Step(null, () -> PackTests.client("passive arrows", () -> {
            if (!(mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen c)) { arrow[0] = "no screen"; return; }
            int pages = c.testPassivePages(), before = c.testPassivePageNow();
            double[] at = c.testPassiveArrow(true);
            boolean took = c.mouseClicked(at[0], at[1], 0);
            arrow[0] = "pages " + pages + " page " + before + " -> " + c.testPassivePageNow() + " (clicked at " + (int) at[0] + "," + (int) at[1] + " took " + took + ")";
            PackTests.check("passives: clicking the next-page arrow turns the page", pages >= 2 && c.testPassivePageNow() == before + 1, arrow[0]);
        }), 30));
        l.add(new Step("passives_page2", () -> PackTests.client("passive arrows back", () -> {
            if (!(mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen c)) return;
            int before = c.testPassivePageNow();
            double[] at = c.testPassiveArrow(false);
            c.mouseClicked(at[0], at[1], 0);
            PackTests.check("passives: ...and the back arrow turns it back", c.testPassivePages() < 2 || before == 0 || c.testPassivePageNow() == before - 1, "page " + before + " -> " + c.testPassivePageNow());
            mc.setScreen(null);
        }), 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            for (com.xenowarriors.apl.Apl.Ability a : com.xenowarriors.apl.Apl.Ability.values()) com.xenowarriors.apl.Apl.setForTest(p, a, 0);
            com.xenowarriors.recarnet.AuroraSecurity.testOff = false;
            PackTests.clear(p);
        }), 5));
    }
}
