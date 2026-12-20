package com.xenowarriors.client.test;

import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.bot.PartyBots;
import com.xenowarriors.character.CharacterManager;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.character.Race;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.ka.Element;
import com.xenowarriors.network.YouActionPacket;
import com.xenowarriors.race.RacePassives;
import com.xenowarriors.race.RebringerBlood;
import com.xenowarriors.you.YouSlot;
import com.xenowarriors.you.YouSlots;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.List;

/**
 * (focus "packrace") Race passives, for story and custom characters: what each hit / kill / fall / EXP does by race,
 * the Rebringer you make (no Skylander element; blood from a bonded bot), demons' wing chances and the wings wish,
 * Fox Kin's keen nose, and the Race row's tooltip.
 */
final class PackRaceTests {
    private PackRaceTests() {}

    /** What a hit of `amt` comes to after race passives (the event, as the game sends it). */
    private static float hit(net.minecraft.world.entity.LivingEntity target, net.minecraft.world.damagesource.DamageSource src, float amt) {
        var e = new LivingHurtEvent(target, src, amt);
        RacePassives.onHurt(e);
        return e.isCanceled() ? -1 : e.getAmount();
    }

    private static YouSlot make(ServerPlayer p, int slot, String name, Race race, Element el) {
        var d = p.getCapability(ModCapabilities.PLAYER_CHARACTER).orElse(null);
        d.youSlots[slot] = new YouSlot();
        YouSlot s = new YouSlot(); s.name = name; s.race = race; s.element = el;
        YouSlots.act(p, YouActionPacket.CREATE, slot, s);
        return d.youSlots[slot];
    }

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> { PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.character.Seasons.set(p.server, 5); }); }, 30));                    // (Kaeru is Season 2)

        l.add(new Step(null, () -> PackTests.server(p -> {
            var gen = p.damageSources().generic();
            // Human (Garry): grit under 30% health, +10% EXP
            CharacterManager.setCharacter(p, CharacterType.GARRY);
            p.setHealth(p.getMaxHealth());
            float full = hit(p, gen, 10F);
            p.setHealth(p.getMaxHealth() * 0.2F);
            float low = hit(p, gen, 10F);
            PackTests.check("race human: grit under 30% health (Garry)", full == 10F && Math.abs(low - 8.5F) < 0.01F, "full " + full + " low " + low);
            PackTests.check("race human: +10% EXP", RacePassives.expMult(p) == 1.10F, "" + RacePassives.expMult(p));
            // Skylander (Rhalix): Featherfall; +15% in the air
            CharacterManager.setCharacter(p, CharacterType.RHALIX);
            PackTests.check("race skylander: Rhalix has Featherfall", RacePassives.winged(p), "");
            var fall = new net.minecraftforge.event.entity.living.LivingFallEvent(p, 12F, 1F);
            RacePassives.onFall(fall);
            PackTests.check("race skylander: no fall damage", fall.getDistance() == 0F && fall.getDamageMultiplier() == 0F, "dist " + fall.getDistance());
            // Modified Human (Ultima): Government ID
            CharacterManager.setCharacter(p, CharacterType.ULTIMA);
            var agent = com.xenowarriors.gov.GovEntities.GOV_AGENT.get().create(p.serverLevel());
            PackTests.check("race modified human: Government agents leave Ultima be", agent != null && RacePassives.govIgnores(p, agent), "");
            // Rebringer (Mikiko): +5%, Rebirth once
            CharacterManager.setCharacter(p, CharacterType.MIKIKO);
            RacePassives.resetRebirth(p);
            var d1 = new LivingDeathEvent(p, gen);
            RacePassives.onDeath(d1);
            var d2 = new LivingDeathEvent(p, gen);
            RacePassives.onDeath(d2);
            PackTests.check("race rebringer: Rebirth once, then not for 10 minutes (Mikiko)", d1.isCanceled() && !d2.isCanceled() && p.getHealth() <= 2.01F, "first " + d1.isCanceled() + " second " + d2.isCanceled());
            p.setHealth(p.getMaxHealth());
            PackTests.check("race rebringer: Mikiko isn't a Fox Kin", !RacePassives.has(p, Race.FOX_KIN), "");
            // Kaeru: Rebringer and Fox Kin
            CharacterManager.setCharacter(p, CharacterType.KAERU);
            PackTests.check("race: Kaeru has Rebringer and Fox Kin passives", RacePassives.has(p, Race.REBRINGER) && RacePassives.has(p, Race.FOX_KIN), "" + RacePassives.races(p));
            // Artificial Demons (Zack): half fire
            PackTests.check("race: Zack is an Artificial Demon, Fox Girl is Human", Race.of(CharacterType.ZACK) == Race.ARTIFICIAL_DEMON && Race.of(CharacterType.FOX_GIRL) == Race.HUMAN, "");
        }), 10));

        // a Demon you make: fire / lava resistance; wings 1 in 5 (fixed here), the wish
        l.add(new Step(null, () -> PackTests.server(p -> {
            YouSlots.testWings = false;
            YouSlot s = make(p, 6, "Ashen", Race.DEMON, Element.FIRE);
            PackTests.check("race demon: made without wings this time", s.exists() && s.wingless && !s.winged(), "wingless " + s.wingless);
            float lava = hit(p, p.damageSources().lava(), 8F), plain = hit(p, p.damageSources().generic(), 8F);
            PackTests.check("race demon: half damage from lava, not immune", Math.abs(lava - 4F) < 0.01F && plain == 8F, "lava " + lava + " plain " + plain);
            int got = com.xenowarriors.you.YouKa.wingsWish(p);
            PackTests.check("race demon: the Dragon Ball wish gives wings", got == 1 && s.winged() && !s.wingless, "");
            YouSlots.testWings = true;
            YouSlot s2 = make(p, 6, "Ashen", Race.DEMON, Element.FIRE);
            PackTests.check("race demon: and sometimes born with them", !s2.wingless && s2.winged(), "");
            YouSlots.testWings = null;
        }), 20));

        // a Rebringer you make: no Skylander element; blood from a bonded bot
        PartyBotEntity[] garry = {null};
        l.add(new Step(null, () -> PackTests.server(p -> {
            YouSlot bad = make(p, 5, "Echo", Race.REBRINGER, Element.CRYSTAL);
            PackTests.check("race rebringer: can't be made with a Skylander element", !bad.exists(), "made " + bad.exists());
            YouSlot windy = make(p, 5, "Echo", Race.REBRINGER, Element.WIND);
            PackTests.check("race rebringer: can be made with Wind", windy.exists(), "made " + windy.exists());
            YouSlot s = make(p, 5, "Echo", Race.REBRINGER, Element.FIRE);
            PackTests.check("race rebringer: made with Fire", s.exists() && Race.of(p) == Race.REBRINGER, "race " + Race.of(p));
            p.getPersistentData().remove("xw_bot_rejoin_garry");
            garry[0] = PartyBots.spawn(p, CharacterType.GARRY, null);
            if (garry[0] != null) { garry[0].setNoAi(true); garry[0].moveTo(p.getX() + 2, p.getY(), p.getZ(), 0, 0); }
            com.xenowarriors.party.Bonds.set(p, CharacterType.GARRY.getId(), 40, 0);
            p.setShiftKeyDown(true);
            boolean low = garry[0] != null && RebringerBlood.tryTake(p, garry[0]);
            PackTests.check("race rebringer: bond 40 isn't enough", low && s.blood.isEmpty(), "blood '" + s.blood + "'");
            com.xenowarriors.party.Bonds.set(p, CharacterType.GARRY.getId(), 80, 0);
            if (garry[0] != null) { RebringerBlood.tryTake(p, garry[0]); RebringerBlood.tryTake(p, garry[0]); }
            p.setShiftKeyDown(false);
            PackTests.check("race rebringer: takes Garry's Human blood (sneak-click twice)", "HUMAN".equals(s.blood) && RacePassives.has(p, Race.HUMAN) && RacePassives.has(p, Race.REBRINGER),
                    "blood '" + s.blood + "' races " + RacePassives.races(p));
        }), 20));
        // a Rebringer's sneak + right-click opens the bot's menu (it only said they couldn't take the blood) - with a blood button
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (garry[0] == null) return;
            p.setShiftKeyDown(true);
            PartyBots.interact(garry[0], p);
            p.setShiftKeyDown(false);
        }), 20));
        l.add(new Step(null, () -> PackTests.client("race rebringer menu", () -> {
            boolean open = mc.screen instanceof com.xenowarriors.client.bot.BotScreen;
            boolean blood = open && ((com.xenowarriors.client.bot.BotScreen) mc.screen).offersBlood();
            PackTests.check("race rebringer: sneak + right-click opens the bot menu, with Take their blood", open && blood,
                    "screen " + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()) + ", blood button " + blood);
            mc.setScreen(null);
        }), 10));
        // Mikiko teaches Kamatsu Norio Style of Life: at bond 75, with Season 3 unlocked
        l.add(new Step(null, () -> PackTests.server(p -> {
            YouSlot s = com.xenowarriors.you.You.slot(p);
            if (s == null) { PackTests.check("race: style of life from Mikiko", false, "no slot"); return; }
            int season = com.xenowarriors.character.Seasons.highest(p.server);
            s.learned = "";
            com.xenowarriors.character.Seasons.set(p.server, 2);
            com.xenowarriors.party.Bonds.set(p, "mikiko", 80, 0);
            com.xenowarriors.you.YouLearn.check(p);
            boolean early = s.knows(com.xenowarriors.you.YouLearn.STYLE_OF_LIFE);
            com.xenowarriors.character.Seasons.set(p.server, 3);
            com.xenowarriors.party.Bonds.set(p, "mikiko", 60, 0);
            com.xenowarriors.you.YouLearn.check(p);
            boolean low = s.knows(com.xenowarriors.you.YouLearn.STYLE_OF_LIFE);
            com.xenowarriors.party.Bonds.set(p, "mikiko", 80, 0);
            com.xenowarriors.you.YouLearn.check(p);
            boolean got = s.knows(com.xenowarriors.you.YouLearn.STYLE_OF_LIFE);
            PackTests.check("race: Mikiko teaches Style of Life at bond 75 with Season 3 (not before)", !early && !low && got, "season 2 " + early + ", bond 60 " + low + ", bond 80 " + got);
            for (String c : new String[]{"mikiko", "stevie", "garry"}) com.xenowarriors.party.Bonds.set(p, c, 100, 0);
            com.xenowarriors.you.YouLearn.check(p);
            boolean endless = s.knows(com.xenowarriors.you.YouLearn.ENDLESS_STYLE) && com.xenowarriors.you.YouSkills.ultimates(s).stream()
                    .anyMatch(e -> e.skill().getId().equals(com.xenowarriors.skill.ffr.KamatsuNorio.Ultimate.ID));
            PackTests.check("race: max bond with Mikiko, Stevie and Garry - Endless Style of Life (an ultimate)", endless, "learned " + s.learned);
            com.xenowarriors.character.Seasons.set(p.server, Math.max(1, season));
        }), 10));
        // a made character never has the same skill twice (a Rebringer had two Focuses), and a loadout with both is fixed
        l.add(new Step(null, () -> PackTests.server(p -> {
            var pool = com.xenowarriors.skill.SkillPool.of(p);
            List<Integer> raw = new java.util.ArrayList<>(), shown = new java.util.ArrayList<>();
            for (int i = 0; i < pool.size(); i++) if (pool.get(i).skill().getId().equals("you_focus")) raw.add(i);
            for (int i : com.xenowarriors.skill.SkillPool.menuIndices(CharacterType.YOU, pool, 50, false)) if (pool.get(i).skill().getId().equals("you_focus")) shown.add(i);
            PackTests.check("race rebringer: Focus is listed once", shown.size() == 1, "in the pool " + raw.size() + ", listed " + shown.size());
            if (raw.size() < 2) return;
            p.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.setLoadout(CharacterType.YOU, new int[]{raw.get(0), raw.get(1), 0, 1}));
            com.xenowarriors.skill.SkillManager.upgradeTiers(p, CharacterType.YOU);
            int[] lo = p.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.loadout(CharacterType.YOU)).orElse(new int[0]);
            int focuses = 0; java.util.Set<String> ids = new java.util.HashSet<>();
            for (int i : lo) if (i >= 0 && i < pool.size()) { ids.add(pool.get(i).skill().getId()); if (pool.get(i).skill().getId().equals("you_focus")) focuses++; }
            PackTests.check("race rebringer: a loadout with both Focuses keeps one (and four different skills)", focuses == 1 && ids.size() == 4, java.util.Arrays.toString(lo) + " ids " + ids);
        }), 10));

        // Fox Kin you make: Kitsune I -> II -> III replace each other; Kitsune IV holds the target 3 s
        net.minecraft.world.entity.monster.Zombie[] dummy = {null};
        double[] zAt = new double[3];
        float[] hp0 = {0F};
        l.add(new Step(null, () -> PackTests.server(p -> {
            YouSlot s = make(p, 4, "Vix", Race.FOX_KIN, Element.FIRE);
            var pool = com.xenowarriors.skill.SkillPool.of(p);
            int k1 = -1, k2 = -1, k3 = -1, k4 = -1;
            for (int i = 0; i < pool.size(); i++) {
                var sk = pool.get(i).skill();
                if (sk instanceof com.xenowarriors.you.YouSkillSet.KitsuneTier) { if (k1 < 0) k1 = i; else if (k2 < 0) k2 = i; else k3 = i; }
                if (sk instanceof com.xenowarriors.you.YouSkillSet.KitsuneFinal) k4 = i;
            }
            var t = CharacterType.YOU;
            var at10 = com.xenowarriors.skill.SkillPool.menuIndices(t, pool, 10, false);
            var at30 = com.xenowarriors.skill.SkillPool.menuIndices(t, pool, 30, false);
            var at50 = com.xenowarriors.skill.SkillPool.menuIndices(t, pool, 50, false);
            PackTests.check("fox kin kitsune: one tier shows at a time (I at Lv 10, II at 30, III at 50)",
                    at10.contains(k1) && !at30.contains(k1) && at30.contains(k2) && !at50.contains(k2) && at50.contains(k3), "k " + k1 + "," + k2 + "," + k3 + " lists " + at10 + " | " + at30 + " | " + at50);
            int[] moved = com.xenowarriors.skill.SkillPool.upgradeLoadout(pool, new int[]{k1, 0, 1, 2}, 50, false);
            PackTests.check("fox kin kitsune: an equipped Kitsune I moves up to III at Lv 50", moved != null && moved[0] == k3, moved == null ? "no change" : "slot 0 -> " + moved[0]);
            PackTests.check("fox kin kitsune: Kitsune IV is its own skill (Lv 75)", k4 >= 0 && pool.get(k4).unlockLevel() == 75 && at50.contains(k3), "k4 " + k4);
            // Kitsune IV on a zombie in front
            var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());
            z.moveTo(p.getX(), p.getY(), p.getZ() + 5, 180F, 0F); z.addTag("xw_pack");
            z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400); z.setHealth(400);
            p.serverLevel().addFreshEntity(z);
            dummy[0] = z;
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0F, 10F);
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (dummy[0] != null) hp0[0] = dummy[0].getHealth();                 // (its health right before: other systems scale a fresh mob's)
            boolean used = new com.xenowarriors.you.YouSkillSet.KitsuneFinal().use(p);
            PackTests.check("fox kin kitsune IV: used on the zombie", used, "");
        }), 12));
        l.add(new Step(null, () -> PackTests.server(p -> { if (dummy[0] != null) { zAt[0] = dummy[0].getX(); zAt[1] = dummy[0].getZ(); }
            if (dummy[0] != null) dummy[0].setDeltaMovement(1.5, 0.3, 1.5); }), 10));                 // (shoved: it should stay put)
        l.add(new Step(null, () -> PackTests.server(p -> {
            var z = dummy[0];
            double moved = z == null ? 99 : Math.hypot(z.getX() - zAt[0], z.getZ() - zAt[1]);
            PackTests.check("fox kin kitsune IV: big damage, and the target can't move", z != null && hp0[0] - z.getHealth() >= 40 && moved < 0.5 && com.xenowarriors.you.YouSkillSet.KitsuneFinal.held > 0,
                    "dealt " + (z == null ? -1 : Math.round(hp0[0] - z.getHealth())) + " of " + Math.round(hp0[0]) + " moved " + String.format(java.util.Locale.ROOT, "%.2f", moved) + " held " + com.xenowarriors.you.YouSkillSet.KitsuneFinal.held
                    + " max " + (z == null ? -1 : Math.round(z.getMaxHealth())) + " hurt " + (z == null ? -1 : z.getLastHurtByMob() == p ? 1 : 0));
            if (z != null) z.discard();
        }), 3));

        // the Race row's passives tooltip (Kaeru: both)
        l.add(new Step(null, () -> PackTests.server(p -> CharacterManager.setCharacter(p, CharacterType.KAERU)), 20));
        l.add(new Step(null, () -> { com.xenowarriors.client.menu.CharacterCustomScreen.testRaceTip = true; mc.setScreen(new com.xenowarriors.client.menu.CharacterCustomScreen(null)); }, 25));
        l.add(new Step("race_tooltip_kaeru", () -> {}, 3));
        l.add(new Step(null, () -> { com.xenowarriors.client.menu.CharacterCustomScreen.testRaceTip = false; mc.setScreen(null); }, 5));

        // Fox Kin's keen nose (Kaeru, sneaking): the zombie nearby glows on her screen
        l.add(new Step(null, () -> PackTests.server(p -> {
            var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());
            z.moveTo(p.getX() + 4, p.getY(), p.getZ() + 4, 0, 0); z.setNoAi(true); z.addTag("xw_pack");
            p.serverLevel().addFreshEntity(z);
        }), 20));
        l.add(new Step(null, () -> { mc.options.keyShift.setDown(true); com.xenowarriors.client.RaceClient.testSneak = true; }, 10));
        l.add(new Step("race_keen_nose", () -> {
            var z = mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, mc.player.getBoundingBox().inflate(10)).stream().findFirst().orElse(null);
            PackTests.check("race fox kin: Kaeru smells the zombie while sneaking", z != null && com.xenowarriors.client.RaceClient.smells(z) && mc.shouldEntityAppearGlowing(z),
                    "zombie " + (z != null) + " sneaking " + mc.player.isShiftKeyDown() + " key " + mc.options.keyShift.isDown() + " fox " + com.xenowarriors.client.RaceClient.foxKin()
                    + " type " + com.xenowarriors.client.ClientCharacterData.getLocal() + (z == null ? "" : " dist " + Math.round(z.distanceTo(mc.player))));
        }, 3));
        l.add(new Step(null, () -> {
            mc.options.keyShift.setDown(false); com.xenowarriors.client.RaceClient.testSneak = false;
            var z = mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, mc.player.getBoundingBox().inflate(10)).stream().findFirst().orElse(null);
            PackTests.check("race fox kin: not when standing", z == null || !com.xenowarriors.client.RaceClient.smells(z), "");
            PackTests.server(p -> { PackTests.clear(p); CharacterManager.setCharacter(p, CharacterType.MIKIKO); });
        }, 10));
    }
}
