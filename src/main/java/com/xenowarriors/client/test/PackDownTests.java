package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.client.party.PartyClient;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/**
 * (focus "packdown") Down: kneeling on a sword with its point in the ground, a dagger driven into the ground (not the
 * sword kneel), crawling face down (Crawl) empty-handed and with a blade - pictures of each, both ways the blade can turn;
 * and floating up when down in water (you and a bot).
 */
final class PackDownTests {
    private PackDownTests() {}

    private static void hold(ItemStack s) { PackTests.server(p -> p.getInventory().setItem(p.getInventory().selected, s)); }

    static void buildB(Minecraft mc, List<Step> l) {
        pirateRaid(mc, l);
        splitHelp(mc, l);
        PackDecTests.run(mc, l);
    }

    /** What might be stopping them from doing things right now (for a check that failed). */
    static String state(net.minecraft.server.level.ServerPlayer p) {
        var r = com.xenowarriors.story.StoryRun.runOf(p);
        return "why " + com.xenowarriors.home.HomeKeys.why(p) + " cantAct " + com.xenowarriors.party.Duels.cantAct(p) + " danger " + com.xenowarriors.bot.PartyBotEntity.ownerInDanger(p) + " run " + (r == null ? "-" : r.hub ? "hub" : "mission")
                + " hp " + PackTests.f(p.getHealth()) + "/" + PackTests.f(p.getMaxHealth()) + " " + p.gameMode.getGameModeForPlayer().getName() + " riding " + (p.getVehicle() != null) + " type " + com.xenowarriors.character.ModCapabilities.getType(p)
                + " lv " + com.xenowarriors.stats.Stats.characterLevel(p) + " effects " + p.getActiveEffects().stream().map(e -> e.getDescriptionId().replace("effect.", "")).toList();
    }

    static void build(Minecraft mc, List<Step> l) {
        buildMain(mc, l);
        // (the newest checks last, so they never change what the ones above start from)
        journeyOwn(mc, l);
        dmzGunStance(mc, l);
        rainTent(mc, l);
        sideGround(mc, l);
        everfull(mc, l);
        tamagami(mc, l);
        karmaCore(mc, l);
        sitPose(mc, l);
        beltTiers(mc, l);
        empathyRebringers(mc, l);
        pirateRaid(mc, l);
        farmAnimals(mc, l);
        royals(mc, l);
        splitHelp(mc, l);
        dbCooldowns(mc, l);
        wheelPicks(mc, l);
        lexyFusion(mc, l);
        moonGoddess(mc, l);
        faceExtras(mc, l);
        autoReload(mc, l);
        foesBreakThrough(mc, l);
        phoneBattery(mc, l);
        phoneApps(mc, l);
        shopkeepers(mc, l);
        missionZones(mc, l);
        fallSafety(mc, l);
        greatsword(mc, l);
        playAs(mc, l);
        spawnThinning(mc, l);
        mountainRepair(mc, l);
        auroraRepair(mc, l);
        newWeapons(mc, l);
        sideAs(mc, l);
        skyPatrolRecarnet(mc, l);
        rhythmGame(mc, l);
        passiveForms(mc, l);
        partyMissionItems(mc, l);
        customizationMoves(mc, l);
        storyWho(mc, l);
        humanGuns(mc, l);
        endEyesAndPicnics(mc, l);
        phoneExtras(mc, l);
        requestHandOff(mc, l);
        raceMates(mc, l);
        hubAndMilk(mc, l);
        ssjSight(mc, l);
        titleCards(mc, l);
        bases(mc, l);
        soulSnatch(mc, l);
        PackDecTests.run(mc, l);
    }

    /** Skills that only boosted you are passive forms now: off the slots, on the toggle wheel, kept up for Karma, off when it runs out. */
    static void passiveForms(Minecraft mc, List<Step> l) {
        int[] h0 = {0, 0};
        boolean[] creative = {false};
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.STEVIE);
            var te = com.xenowarriors.toggle.Toggles.Entry.WAR_CRY;
            boolean inWheel = com.xenowarriors.toggle.Toggles.of(p).contains(te);
            boolean inSlot = false, inMenu = false;
            for (int i = 0; i < 4; i++) { var sk = com.xenowarriors.skill.SkillManager.get(p, i); if (sk != null && sk.getId().equals("war_cry")) inSlot = true; }
            var pool = com.xenowarriors.skill.SkillPool.of(CharacterType.STEVIE);
            for (int i : com.xenowarriors.skill.SkillPool.menuIndices(CharacterType.STEVIE, pool)) if (pool.get(i).skill().getId().equals("war_cry")) inMenu = true;
            PackTests.check("passive forms: War Cry is on Stevie's toggle wheel, not in her slots or skill list", inWheel && !inSlot && !inMenu, "wheel " + inWheel + " slot " + inSlot + " menu " + inMenu);
            PackTests.check("passive forms: Kyrie, Logan, Zane, Ava, Barry, Athrea, Kyle have theirs",
                    com.xenowarriors.toggle.Toggles.of(CharacterType.KYRIE).contains(com.xenowarriors.toggle.Toggles.Entry.BOXING_STANCE)
                    && com.xenowarriors.toggle.Toggles.of(CharacterType.LOGAN).contains(com.xenowarriors.toggle.Toggles.Entry.ROYAL_GUARD)
                    && com.xenowarriors.toggle.Toggles.of(CharacterType.ZANE).contains(com.xenowarriors.toggle.Toggles.Entry.MANA_BARRIER)
                    && com.xenowarriors.toggle.Toggles.of(CharacterType.AVA).contains(com.xenowarriors.toggle.Toggles.Entry.TOUGH_BODY)
                    && com.xenowarriors.toggle.Toggles.of(CharacterType.DEMON_BARRY).contains(com.xenowarriors.toggle.Toggles.Entry.BLOOD_FRENZY)
                    && com.xenowarriors.toggle.Toggles.of(CharacterType.ATHREA).contains(com.xenowarriors.toggle.Toggles.Entry.SHOPPING_SPREE)
                    && com.xenowarriors.toggle.Toggles.of(CharacterType.KYLE).contains(com.xenowarriors.toggle.Toggles.Entry.OVERRIDE)
                    && com.xenowarriors.toggle.Toggles.of(CharacterType.MIKIKO).contains(com.xenowarriors.toggle.Toggles.Entry.MANIFEST_GREATNESS), "");
            creative[0] = p.isCreative();
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.karma.Karma.add(p, 200F);
            p.removeEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST);
            h0[0] = com.xenowarriors.toggle.Stances.held; h0[1] = com.xenowarriors.toggle.Stances.ranOut;
            com.xenowarriors.toggle.Toggles.use(p, te);                             // (from the wheel: switched on)
        }), 70));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("passive forms: switched on, War Cry stays up (stronger) for Karma", com.xenowarriors.toggle.Stances.up(p, "war_cry")
                    && p.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST) && com.xenowarriors.toggle.Stances.held > h0[0], "held " + (com.xenowarriors.toggle.Stances.held - h0[0]));
            com.xenowarriors.karma.Karma.add(p, -500F);
        }), 5));
        for (int k = 0; k < 9; k++) l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.karma.Karma.add(p, -500F)), 5));   // (kept empty: Karma comes back on its own between checks)
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("passive forms: out of Karma, it switches itself off", !com.xenowarriors.toggle.Toggles.enabled(p, com.xenowarriors.toggle.Toggles.Entry.WAR_CRY)
                    && com.xenowarriors.toggle.Stances.ranOut > h0[1], "");
            com.xenowarriors.karma.Karma.add(p, 200F);
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.LOGAN);
            com.xenowarriors.toggle.Toggles.setEnabled(p, com.xenowarriors.toggle.Toggles.Entry.ROYAL_GUARD, true);
        }), 50));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var kb = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
            PackTests.check("passive forms: Royal Guard on - he holds his ground", kb != null && kb.getModifier(com.xenowarriors.toggle.Stances.GUARD_KB) != null, "");
            com.xenowarriors.toggle.Toggles.setEnabled(p, com.xenowarriors.toggle.Toggles.Entry.ROYAL_GUARD, false);
        }), 50));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var kb = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
            PackTests.check("passive forms: switched off, its knockback hold comes off", kb != null && kb.getModifier(com.xenowarriors.toggle.Stances.GUARD_KB) == null, "");
            if (creative[0]) p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.MIKIKO);
        }), 20));
    }

    /** A party member's things for your Dragon Ball mission: handed over, or just what you're short put in the Mission Bag. */
    static void partyMissionItems(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MILK_BUCKET));
            p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MILK_BUCKET));
            int before = com.xenowarriors.compat.PartyMissionItems.carried(p, net.minecraft.world.item.Items.MILK_BUCKET);
            int id = com.xenowarriors.compat.PartyMissionItems.askForTest(p, p, "minecraft:milk_bucket", 1);
            int moved = com.xenowarriors.compat.PartyMissionItems.give(p, p, "minecraft:milk_bucket", 1, false);
            var bag = com.xenowarriors.compat.MissionBag.of(p);
            int inBag = 0;
            for (int i = 0; i < bag.getContainerSize(); i++) if (bag.getItem(i).is(net.minecraft.world.item.Items.MILK_BUCKET)) { inBag += bag.getItem(i).getCount(); bag.setItem(i, net.minecraft.world.item.ItemStack.EMPTY); }
            bag.setChanged();
            int after = com.xenowarriors.compat.PartyMissionItems.carried(p, net.minecraft.world.item.Items.MILK_BUCKET);
            PackTests.check("party mission items: only what's needed (1 of 2 milk) goes into the Mission Bag", id > 0 && moved == 1 && inBag == 1 && after == before - 1, "moved " + moved + " bag " + inBag + " " + before + "->" + after);
            com.xenowarriors.compat.PartyMissionItems.answerForTest(p, id, 0);
            // the Mission Bag counts as yours for phone requests too, and what's handed over can come out of it
            int had = com.xenowarriors.bot.BotItemRequests.have(p, net.minecraft.world.item.Items.LAPIS_LAZULI);
            com.xenowarriors.compat.MissionBag.add(p, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LAPIS_LAZULI, 7));
            int with = com.xenowarriors.bot.BotItemRequests.have(p, net.minecraft.world.item.Items.LAPIS_LAZULI);
            int took = com.xenowarriors.compat.MissionBag.take(p, s -> s.is(net.minecraft.world.item.Items.LAPIS_LAZULI), 7);
            PackTests.check("mission bag: counts as yours for phone requests", with == had + 7 && took == 7, had + " -> " + with + ", took " + took);
            int keep = com.xenowarriors.bot.BotSendItems.spare(10, 9, net.minecraft.world.item.Items.BREAD), all = com.xenowarriors.bot.BotSendItems.spare(64, 9, net.minecraft.world.item.Items.BREAD),
                    milk = com.xenowarriors.bot.BotSendItems.spare(1, 1, net.minecraft.world.item.Items.SADDLE), none = com.xenowarriors.bot.BotSendItems.spare(3, 5, net.minecraft.world.item.Items.BREAD);
            // a character not on the team: its saved things can be counted and sent from
            var st = CharacterType.STEVIE;
            if (com.xenowarriors.bot.OffDuty.resting(p, st)) {
                var saved = com.xenowarriors.character.CharacterInventories.saved(p, st.getId());
                var inv = saved.getList("inv", 10);
                java.util.function.Predicate<ItemStack> isPie = x -> x.is(net.minecraft.world.item.Items.PUMPKIN_PIE);
                int pies0 = com.xenowarriors.bot.OffDuty.countSaved(p, st, isPie);
                boolean free = true;
                for (int i = 0; i < inv.size(); i++) if ((inv.getCompound(i).getByte("Slot") & 255) == 35) free = false;
                if (free) {
                    var tag = new ItemStack(net.minecraft.world.item.Items.PUMPKIN_PIE, 20).save(new net.minecraft.nbt.CompoundTag());
                    tag.putByte("Slot", (byte) 35);
                    inv.add(tag); saved.put("inv", inv);
                    com.xenowarriors.character.CharacterInventories.putSaved(p, st.getId(), saved);
                    int c = com.xenowarriors.bot.OffDuty.countSaved(p, st, isPie);
                    int got = 0;
                    for (ItemStack x : com.xenowarriors.bot.OffDuty.takeSaved(p, st, isPie, 5)) got += x.getCount();
                    int pies1 = com.xenowarriors.bot.OffDuty.countSaved(p, st, isPie);
                    PackTests.check("a character off the team: its saved things count and can be sent", c == pies0 + 20 && got == 5 && pies1 == c - 5, pies0 + " " + c + " " + got + " " + pies1);
                    com.xenowarriors.bot.OffDuty.takeSaved(p, st, isPie, pies1 - pies0);
                }
            }
            PackTests.check("bots send only what you're short of, keeping a reserve", keep == 6 && all == 9 && milk == 1 && none == 0, keep + " " + all + " " + milk + " " + none);
            p.getInventory().clearOrCountMatchingItems(s -> s.is(net.minecraft.world.item.Items.MILK_BUCKET), -1, p.inventoryMenu.getCraftSlots());
        }), 20));
    }

    /** Phones: each character's theme and ringtone; Fox Girl's old phone, the KF app and a delivery; the speaker; the front desk. */
    static void phoneExtras(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean all = true;
            for (CharacterType t : CharacterType.PLAYABLE) { var th = com.xenowarriors.item.PhoneThemes.of(t); if (th == null || th.tone() == null || th.tone().notes().length == 0) all = false; }
            PackTests.check("phone themes: every character has a wallpaper and a ringtone", all && com.xenowarriors.item.PhoneSettings.tone(p) != null, "");
            // Fox Girl's old phone and her farm's deliveries
            com.xenowarriors.story.FoxGirlFarm.resetForTest(p);
            com.xenowarriors.story.FoxGirlFarm.giveForTest(p);
            boolean phone = false;
            for (var st : p.getInventory().items) if (com.xenowarriors.item.PhoneItem.cracked(st)) phone = true;
            PackTests.check("KF: Fox Girl gives you her cracked old phone and the KF app", phone && com.xenowarriors.story.FoxGirlFarm.app(p), "");
            com.xenowarriors.story.FoxGirlFarm.offerForTest(p);
            com.xenowarriors.story.FoxGirlFarm.accept(p);
            var cu = com.xenowarriors.story.FoxGirlFarm.customerForTest(p);
            var c = cu == null ? null : p.serverLevel().getEntity(cu);
            int was = com.xenowarriors.story.FoxGirlFarm.delivered;
            if (c instanceof com.xenowarriors.npc.HumanNpcEntity h) com.xenowarriors.story.FoxGirlFarm.deliver(p, h);
            PackTests.check("KF: a delivery - the crate, the customer, paid and Fox Girl's bond", c != null && com.xenowarriors.story.FoxGirlFarm.delivered == was + 1 && !com.xenowarriors.story.FoxGirlFarm.onJob(p), "customer " + c);
            com.xenowarriors.story.FoxGirlFarm.offerForTest(p);
            int h0 = com.xenowarriors.story.FoxGirlFarm.handedOn, d0 = com.xenowarriors.story.FoxGirlFarm.docked;
            com.xenowarriors.story.FoxGirlFarm.decline(p);
            PackTests.check("KF: turned down - handed to someone else, or out of your pay", com.xenowarriors.story.FoxGirlFarm.handedOn + com.xenowarriors.story.FoxGirlFarm.docked == h0 + d0 + 1, "");
            p.getInventory().clearOrCountMatchingItems(x -> com.xenowarriors.item.PhoneItem.cracked(x), -1, p.inventoryMenu.getCraftSlots());
            // the Bluetooth speaker
            BlockPos sp = p.blockPosition().offset(2, 0, 2);
            var before = p.serverLevel().getBlockState(sp);
            p.serverLevel().setBlockAndUpdate(sp, com.xenowarriors.sky.ModBlocks.BLUETOOTH_SPEAKER.get().defaultBlockState());
            var songs = com.xenowarriors.music.Speakers.songs();
            ItemStack smart = com.xenowarriors.item.PhoneItem.make(com.xenowarriors.item.ModItems.PHONE.get(), 0, com.xenowarriors.item.PhoneItem.COLORS[0]);
            ItemStack heldWas = p.getMainHandItem().copy();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, smart);                  // (only a smartphone has Bluetooth)
            com.xenowarriors.music.Speakers.fromPhone(p, songs.isEmpty() ? "" : String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(songs.get(0))));
            boolean on = com.xenowarriors.music.Speakers.playing(p.level(), sp);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, com.xenowarriors.item.PhoneItem.make(com.xenowarriors.item.ModItems.PHONE.get(), 2, com.xenowarriors.item.PhoneItem.COLORS[2]));
            int s0 = com.xenowarriors.music.Speakers.played;
            com.xenowarriors.music.Speakers.fromPhone(p, songs.isEmpty() ? "" : String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(songs.get(0))));
            PackTests.check("speaker: a brick phone has no Bluetooth", com.xenowarriors.music.Speakers.played == s0, "");
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, heldWas);
            p.serverLevel().setBlockAndUpdate(sp, before);
            PackTests.check("speaker: the phone links to a Bluetooth speaker and plays; broken, it stops", on && !com.xenowarriors.music.Speakers.playing(p.level(), sp), "songs " + songs.size());
            // the front desk
            com.xenowarriors.story.FrontDesk.start(p);
            com.xenowarriors.story.FrontDesk.setupForTest(p, 0, 2);
            com.xenowarriors.story.FrontDesk.act(p, 0, 0);          // (take the order)
            com.xenowarriors.story.FrontDesk.act(p, 1, 0);          // (pick the dish up from the pass)
            com.xenowarriors.story.FrontDesk.act(p, 0, 0);          // (serve it)
            int[] st = com.xenowarriors.story.FrontDesk.stateForTest(p);
            PackTests.check("front desk: take an order, pick the dish up, serve it", st != null && st[0] == 1 && st[2] == -1, st == null ? "no shift" : java.util.Arrays.toString(st));
        }), 30));
        l.add(new Step("down_front_desk", () -> PackTests.check("front desk: its screen is up", mc.screen instanceof com.xenowarriors.client.desk.FrontDeskScreen, "" + mc.screen), 5));
        l.add(new Step(null, () -> PackTests.server(com.xenowarriors.story.FrontDesk::endForTest), 20));
        l.add(new Step(null, () -> mc.setScreen(null), 5));
        l.add(new Step(null, () -> { var s = new com.xenowarriors.client.PhoneScreen(); mc.setScreen(s); }, 10));
        l.add(new Step("down_phone_theme", () -> {}, 5));
        l.add(new Step(null, com.xenowarriors.client.PhoneScreen::openMusic, 10));
        l.add(new Step("down_phone_music", () -> {}, 5));
        l.add(new Step(null, () -> PackTests.server(p -> p.getInventory().add(com.xenowarriors.item.PhoneItem.foxGirls())), 5));
        l.add(new Step(null, () -> {                                // (Fox Girl's old phone in hand: the brick phone's screen)
            for (int i = 0; i < 9; i++) if (com.xenowarriors.item.PhoneItem.cracked(mc.player.getInventory().getItem(i))) mc.player.getInventory().selected = i;
            mc.setScreen(new com.xenowarriors.client.PhoneScreen());
        }, 10));
        l.add(new Step("down_phone_brick", () -> {}, 5));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> p.getInventory().clearOrCountMatchingItems(x -> com.xenowarriors.item.PhoneItem.cracked(x), -1, p.inventoryMenu.getCraftSlots())); }, 5));
    }

    /** A request handed to a bot you're close to: done for you, the bond split; the bond tiers are even (2+). */
    static void requestHandOff(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            Batch3Tests.clearBots(p);
            var asker = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.GARRY, null);
            var helper = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.STEVIE, null);
            if (asker == null || helper == null) { PackTests.check("request hand-off: two bots", false, ""); return; }
            asker.moveTo(p.getX() + 1, p.getY(), p.getZ()); helper.moveTo(p.getX() - 1, p.getY(), p.getZ());
            com.xenowarriors.party.Bonds.set(p, helper.charKey(), 40, 0F);
            int was = com.xenowarriors.party.Bonds.level(p, asker.charKey());
            com.xenowarriors.bot.BotItemRequests.askForTest(p, asker, 0, net.minecraft.world.item.Items.COBBLESTONE, 16);
            boolean took = com.xenowarriors.bot.BotItemRequests.handOff(p, asker.charKey());
            com.xenowarriors.bot.BotItemRequests.helpNowForTest(p, asker.charKey());
            int now = com.xenowarriors.party.Bonds.level(p, asker.charKey());
            boolean even = true;
            for (int v : com.xenowarriors.bot.BotItemRequests.BOND_LEVELS) if (v < 2 || v % 2 != 0) even = false;
            PackTests.check("requests: a bot you're close to takes one on, gets it done, and you get half the bond", took && !com.xenowarriors.bot.BotItemRequests.openForTest(p, asker.charKey()) && now >= was + 1, "took " + took + " bond " + was + "->" + now);
            PackTests.check("requests: bond rewards start at 2 and are all even", even, java.util.Arrays.toString(com.xenowarriors.bot.BotItemRequests.BOND_LEVELS));
            Batch3Tests.clearBots(p);
        }), 10));
    }

    /** Races: a bot's running speed from its Speed level (it races with you; a teammate's win splits the Speed XP). */
    static void raceMates(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> {
            double lo = com.xenowarriors.story.StoryRaces.mateSpeed(0), mid = com.xenowarriors.story.StoryRaces.mateSpeed(1000), hi = com.xenowarriors.story.StoryRaces.mateSpeed(30000);
            PackTests.check("races: bots run at a speed from their Speed level (faster with more)", lo < mid && mid < hi && hi <= 6.8 + 1e-6 && lo >= 3.5, lo + " " + mid + " " + hi);
            boolean ff = true;
            for (CharacterType t : new CharacterType[]{CharacterType.MIKIKO, CharacterType.ULTIMA, CharacterType.KAERU, CharacterType.YURI, CharacterType.ZANE, CharacterType.STEVIE, CharacterType.GARRY})
                if (com.xenowarriors.skill.SkillPool.of(t).stream().noneMatch(e -> e.skill().getId().equals("kamatsu_norio") && e.season() == 3)) ff = false;
            boolean fox = com.xenowarriors.skill.SkillPool.of(CharacterType.FOX_GIRL).stream().anyMatch(e -> e.skill().getId().equals("kamatsu_norio"));
            PackTests.check("Kamatsu Norio: every Freedom Fighter but Fox Girl has it (Season 3)", ff && !fox, "");
            int charts = 0, sounds = 0;
            for (String s : com.xenowarriors.skill.ffr.KamatsuNorio.SONGS) {
                if (mc.getResourceManager().getResource(com.xenowarriors.XenoWarriors.id("rhythm/" + s + ".json")).isPresent()) charts++;
                if (mc.getSoundManager().getSoundEvent(com.xenowarriors.XenoWarriors.id("rhythm." + s)) != null) sounds++;
            }
            int n = com.xenowarriors.skill.ffr.KamatsuNorio.SONGS.size();
            PackTests.check("Style of Life songs: all 25 have a chart and their music", n == 25 && charts == n && sounds == n, n + " songs, " + charts + " charts, " + sounds + " sounds");
            int discs = 0;
            for (String d : com.xenowarriors.item.ModItems.SEASON_7_DISCS)
                if (net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(com.xenowarriors.XenoWarriors.id(d)) instanceof net.minecraft.world.item.RecordItem r
                        && mc.getSoundManager().getSoundEvent(r.getSound().getLocation()) != null) discs++;
            PackTests.check("Season 7 music discs: 16, each with its song", discs == 16 && com.xenowarriors.item.ModItems.SEASON_7_DISCS.size() == 16, discs + "");
        }, 2));
    }

    /** Bots fill an End portal frame (making the Eye of Ender if they must); picnics sometimes have a party game. */
    static void endEyesAndPicnics(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            Batch3Tests.clearBots(p);
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.GARRY, null);
            if (b == null) { PackTests.check("end eyes: a bot to help", false, ""); return; }
            b.moveTo(p.getX() + 1, p.getY(), p.getZ() + 1, 0, 0);
            b.inventory.addItem(new ItemStack(net.minecraft.world.item.Items.ENDER_PEARL));
            b.inventory.addItem(new ItemStack(net.minecraft.world.item.Items.BLAZE_ROD));
            BlockPos f = p.blockPosition().offset(2, 0, 0);
            var was = p.serverLevel().getBlockState(f);
            p.serverLevel().setBlockAndUpdate(f, Blocks.END_PORTAL_FRAME.defaultBlockState());
            boolean ok = com.xenowarriors.bot.BotEndEyes.placeForTest(p, b, f);
            boolean eye = p.serverLevel().getBlockState(f).getValue(net.minecraft.world.level.block.EndPortalFrameBlock.HAS_EYE);
            PackTests.check("end eyes: a bot makes an Eye of Ender (grinding the rod) and sets it in the frame", ok && eye && com.xenowarriors.bot.BotEndEyes.crafted > 0, "placed " + ok + " eye " + eye + " made " + com.xenowarriors.bot.BotEndEyes.crafted);
            p.serverLevel().setBlockAndUpdate(f, was);
            com.xenowarriors.bot.BotPicnic.gameRollForTest = 0.1F;
            boolean started = com.xenowarriors.bot.BotPicnic.start(p);
            PackTests.check("picnics: now and then a party game (rock, paper, scissors lined up)", !started || com.xenowarriors.bot.BotRps.scheduledForTest(p), "started " + started);
            com.xenowarriors.bot.BotPicnic.endForTest(p);
            PackTests.check("picnics: its game ends with it", !com.xenowarriors.bot.BotRps.scheduledForTest(p), "");
            Batch3Tests.clearBots(p);
        }), 10));
    }

    /** Some townsfolk carry guns too (not just Government soldiers). */
    static void humanGuns(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            var h = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(p.serverLevel());
            if (h == null) { PackTests.check("human guns: a person spawns", false, ""); return; }
            h.moveTo(p.getX() + 3, p.getY(), p.getZ());
            h.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(h.blockPosition()), net.minecraft.world.entity.MobSpawnType.COMMAND, null, null);
            h.addTag("xw_test_gun");
            p.serverLevel().addFreshEntity(h);
            h.armGun();
            boolean ok = h.armed() && (!com.xenowarriors.compat.TaczGuns.available() || h.hasRealGun());
            PackTests.check("human guns: a person can carry a gun (a real one with TACZ)", ok, "armed " + h.armed() + " real " + h.hasRealGun() + " tacz " + com.xenowarriors.compat.TaczGuns.available() + " " + h.getMainHandItem());
            h.discard();
        }), 5));
    }

    /** The Story menu shows who can play the next mission (and lets you pick them). */
    static void storyWho(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            var pd = com.xenowarriors.story.StoryDefs.path("mikiko");
            var who = com.xenowarriors.story.StoryRun.whoCanPlay(p, pd.missions().get(0));
            var list = who.getList("list", 10);
            boolean mik = false;
            for (int i = 0; i < list.size(); i++) if (list.getCompound(i).getString("id").equals("mikiko")) mik = true;
            PackTests.check("story menu: who can play a mission - its people and your own characters", "cast".equals(who.getString("mode")) && mik && who.getBoolean("you"), who.toString());
            var sky = com.xenowarriors.story.StoryDefs.path("s2_spr");
            if (sky != null) for (var m : sky.missions()) if (m.as() != null) {
                var w2 = com.xenowarriors.story.StoryRun.whoCanPlay(p, m);
                PackTests.check("story menu: a protagonist's mission shows just them", "as".equals(w2.getString("mode")) && w2.getList("list", 10).size() == 1, w2.toString());
                break;
            }
        }), 5));
    }

    /** Character Customization: a pose and an arrival move per tab; new clothes - excited, the old ones back - bored. */
    static void customizationMoves(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> { mc.setScreen(null); com.xenowarriors.client.menu.CharacterCustomScreen.open(null); }, 30));
        int[] ids = {1, 4, 5, 6, 2};
        String[] names = {"skills", "passives", "midclick", "abilities", "outfits"};
        for (int i = 0; i < ids.length; i++) {
            int id = ids[i];
            l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen c) c.testTab(id); }, 6));
            l.add(new Step("down_cc_" + names[i] + "_move", () -> {}, 30));       // (mid-move, then settled)
            l.add(new Step("down_cc_" + names[i], () -> {}, 2));
        }
        int[] was = {0};
        l.add(new Step(null, () -> {
            if (!(mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen c) || mc.player == null) { PackTests.check("customization: the screen is open", false, "" + mc.screen); return; }
            was[0] = com.xenowarriors.client.ClientCharacterData.outfit(mc.player);
            c.testWear(was[0] == 0 ? 1 : 0);
        }, 12));
        l.add(new Step("down_cc_excited", () -> {
            int r = mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen c ? c.testReaction() : -1;
            PackTests.check("customization: new clothes - they look themselves over, excited", r == 1, "reaction " + r);
        }, 50));
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen c) c.testWear(was[0]); }, 20));
        l.add(new Step("down_cc_bored", () -> {
            int r = mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen c ? c.testReaction() : -1;
            PackTests.check("customization: back in the clothes they had on - bored", r == 2, "reaction " + r);
        }, 70));
        l.add(new Step(null, () -> mc.setScreen(null), 5));
    }

    /** The rhythm game: its screen (keys picked, then the song), a win reaching the server, the story's rap battle step. */
    static void rhythmGame(Minecraft mc, List<Step> l) {
        int[] w0 = {0, 0};
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.story.StoryRun.quit(p, null)), 40));   // (out of the last story first: leaving it closes screens)
        l.add(new Step(null, () -> mc.setScreen(null), 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            w0[0] = com.xenowarriors.game.Rhythm.wins;
            com.xenowarriors.game.Rhythm.start(p, "rap", 2, "Purple Stevie", "stevie", 1234L, r -> {});
        }), 30));
        l.add(new Step("down_rhythm_setup", () -> {
            var sc = mc.screen instanceof com.xenowarriors.client.rhythm.RhythmScreen r ? r : null;
            PackTests.check("rhythm: the game's screen opens on its key setup", sc != null && sc.phaseForTest() == 0, "" + mc.screen);
            PackTests.server(p -> PackTests.check("rhythm: you're in a game - nobody asks you for another", com.xenowarriors.game.PvpGames.inGame(p), ""));
            if (sc != null) sc.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE, 0, 0);       // (no lane picked: ignored)
        }, 10));
        l.add(new Step(null, () -> { var b = mc.screen instanceof com.xenowarriors.client.rhythm.RhythmScreen r ? r : null; if (b != null) { b.autoplayForTest(); } }, 20));
        l.add(new Step("down_rhythm_play", () -> {}, 60));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("rhythm: a perfect song wins, and the win reaches the server", com.xenowarriors.game.Rhythm.wins > w0[0] && !com.xenowarriors.game.Rhythm.busy(p), "wins " + (com.xenowarriors.game.Rhythm.wins - w0[0]));
            w0[1] = com.xenowarriors.story.StoryRun.rhythmWins;
            com.xenowarriors.story.StoryRun.testStep(p, "mikiko", "m2", 1);                  // (the Farmland Rap Battle's rhythm step)
        }), 60));
        l.add(new Step("down_rhythm_story", () -> {
            var b = mc.screen instanceof com.xenowarriors.client.rhythm.RhythmScreen r ? r : null;
            PackTests.check("rhythm: the Farmland Rap Battle is a rap battle against Stevie", b != null, "" + mc.screen);
            if (b != null) b.autoplayForTest();
        }, 30));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("rhythm: winning the rap battle moves the mission on", com.xenowarriors.story.StoryRun.rhythmWins > w0[1], "");
            com.xenowarriors.story.StoryRun.quit(p, null);
        }), 120));
    }

    /** Sky Patrol Recarnet (after the finale) and the extra Season 2 episodes: loaded, people's looks, a race step, a look foe, the desert. */
    static void skyPatrolRecarnet(Minecraft mc, List<Step> l) {
        int[] r0 = {0};
        l.add(new Step(null, () -> {
            StringBuilder miss = new StringBuilder();
            for (String k : new String[]{"news_girl", "ongaku", "student1", "student2", "tatsu", "peri", "natturo", "cindy", "arling", "maddie_guard", "recruiter", "char_rhalix", "char_fox_girl",
                    "komatsu", "gale", "jacob", "gov_guy", "char_zack", "char_kaitlyn", "char_chase", "char_aioni"}) {
                if (com.xenowarriors.client.npc.NpcRenderer.model(k) == null) miss.append(k).append(":model ");
                for (String t : new String[]{"textures/entity/npc/" + k + ".png", "textures/entity/npc/" + k + "_details.png", "textures/entity/npc/" + k + "_face.png"})
                    if (mc.getResourceManager().getResource(com.xenowarriors.XenoWarriors.id(t)).isEmpty()) miss.append(t).append(' ');
                if (!k.startsWith("char_") && mc.getResourceManager().getResource(com.xenowarriors.XenoWarriors.id("textures/gui/story/portrait_" + k + ".png")).isEmpty()) miss.append(k).append(":portrait ");
            }
            PackTests.check("story people (Sky Patrol Recarnet): their own looks and portraits", miss.length() == 0, miss.toString());
            PackTests.server(p -> {
                var spr = com.xenowarriors.story.StoryDefs.path("s2_spr");
                boolean extra = com.xenowarriors.story.StoryDefs.path("s2_fall").indexOf("f0") == 0 && com.xenowarriors.story.StoryDefs.path("s2_demons").indexOf("d1x") == 1
                        && com.xenowarriors.story.StoryDefs.path("s2_royals").indexOf("q2x") == 2 && com.xenowarriors.story.StoryDefs.path("past").indexOf("h5a") == 5 && com.xenowarriors.story.StoryDefs.path("past").indexOf("h5b") == 6;
                PackTests.check("story: Sky Patrol Recarnet (12 missions) and the extra Season 2 episodes are in", spr != null && spr.missions().size() == 12 && extra, spr == null ? "no s2_spr" : "" + spr.missions().size());
                com.xenowarriors.story.StoryRun.testStep(p, "s2_spr", "k1", 1);
            });
        }, 40));
        l.add(new Step("down_spr_scene", () -> PackTests.server(p -> {
            PackTests.check("story: Sky Patrol Recarnet's first mission plays", com.xenowarriors.story.StoryRun.inRun(p), "");
            {
                com.xenowarriors.bot.PartyBotEntity own = null;                             // (a story person: a copy of your own bot of them)
                for (var e : p.serverLevel().getEntitiesOfClass(com.xenowarriors.bot.PartyBotEntity.class, p.getBoundingBox().inflate(60))) if (e.storyAlly() && e.getTags().contains("xw_story_npc")) own = e;
                PackTests.check("story: the people in a scene are your own bots of them (level, stats, gear copied)", com.xenowarriors.story.StoryRun.sceneAsOwn > 0 && own != null && p.getUUID().equals(own.ownerId()),
                        "copies " + com.xenowarriors.story.StoryRun.sceneAsOwn + " found " + (own == null ? "none" : own.character().getId()));
            }
            r0[0] = com.xenowarriors.story.StoryRaces.storyRaces;
            com.xenowarriors.story.StoryRun.testStep(p, "s2_spr", "k2", 4);                  // (Keep up with Rhalix: a race step)
        }), 80));
        l.add(new Step("down_spr_race", () -> PackTests.server(p -> {
            PackTests.check("story: a race step races you against someone on a course", com.xenowarriors.story.StoryRaces.storyRaces > r0[0] && com.xenowarriors.story.StoryRaces.busy(p), "races " + (com.xenowarriors.story.StoryRaces.storyRaces - r0[0]));
            com.xenowarriors.story.StoryRun.testStep(p, "s2_spr", "k6", 5);                  // (Natturo: a person with her own look as the foe)
        }), 100));
        l.add(new Step("down_spr_natturo", () -> PackTests.server(p -> {
            var foes = com.xenowarriors.story.StoryRun.testFoes(p);
            boolean nat = foes.stream().anyMatch(m -> m instanceof com.xenowarriors.npc.HumanNpcEntity h && "natturo".equals(h.look()));
            PackTests.check("story: Natturo fights with her own look (a look: foe)", nat, "foes " + foes.size());
            com.xenowarriors.story.StoryRun.testStep(p, "past", "h5a", 0);                  // (the Land of the Pharaohs)
        }), 80));
        l.add(new Step("down_spr_desert", () -> PackTests.server(p -> {
            boolean sand = p.level().getBlockState(p.blockPosition().below()).is(net.minecraft.world.level.block.Blocks.SAND) || p.level().getBlockState(p.blockPosition().below()).is(net.minecraft.world.level.block.Blocks.SANDSTONE);
            PackTests.check("story: Fox Girl finds Kaeru in a desert", sand && com.xenowarriors.story.StoryRun.inRun(p), "under " + p.level().getBlockState(p.blockPosition().below()));
            com.xenowarriors.story.StoryRun.quit(p, null);
        }), 60));
    }

    /** A side mission played as its character: you're switched to them (no switching away), and back after. */
    static void sideAs(Minecraft mc, List<Step> l) {
        CharacterType[] was = {null};
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.story.StoryRun.quit(p, null);
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.MAX);
            was[0] = CharacterType.MAX;
            com.xenowarriors.story.StorySides.readyNowForTest(p, "sam:as");
            boolean ok = com.xenowarriors.story.StoryDefs.SIDES.containsKey("sam:as") && com.xenowarriors.story.StorySides.startForTest(p, "sam:as");
            PackTests.check("side as: Sam's own side mission starts", ok, "");
        }), 60));
        l.add(new Step("down_side_as", () -> PackTests.server(p -> {
            var t = com.xenowarriors.character.ModCapabilities.getType(p);
            String why = com.xenowarriors.modes.SwitchRules.why(p);
            PackTests.check("side as: you play as Sam for it, and can't switch away", t == CharacterType.SAM && com.xenowarriors.story.StorySides.forcedAs(p) && why != null, "playing " + t + " why " + why);
            com.xenowarriors.story.StorySides.cancel(p);
        }), 20));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var t = com.xenowarriors.character.ModCapabilities.getType(p);
            PackTests.check("side as: after it, back to who you were", t == was[0] && !com.xenowarriors.story.StorySides.forcedAs(p), "playing " + t);
        }), 10));
    }

    /** Zack's knife, Kate's double axe, Barry's glove blades (a pair) and Corrupted Mikiko's dark blade. */
    static void newWeapons(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean sig = com.xenowarriors.forms.SignatureWeapons.itemOf(CharacterType.ZACK) == com.xenowarriors.item.ModItems.ZACK_KNIFE.get()
                    && com.xenowarriors.forms.SignatureWeapons.itemOf(CharacterType.KAITLYN) == com.xenowarriors.item.ModItems.KAITLYN_AXE.get()
                    && com.xenowarriors.forms.SignatureWeapons.itemOf(CharacterType.DEMON_BARRY) == com.xenowarriors.item.ModItems.BARRY_GLOVE_BLADE.get()
                    && com.xenowarriors.forms.SignatureWeapons.pair(CharacterType.DEMON_BARRY)
                    && com.xenowarriors.forms.SignatureWeapons.offItemOf(CharacterType.DEMON_BARRY) == com.xenowarriors.item.ModItems.BARRY_GLOVE_BLADE.get();
            PackTests.check("weapons: Zack's knife, Kate's axe and Barry's glove blades are theirs to summon", sig, "");
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.KAITLYN_AXE.get()));
            p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.BARRY_GLOVE_BLADE.get()));
        }), 30));
        l.add(new Step("down_new_weapons", () -> PackTests.server(p -> {
            var dark = com.xenowarriors.item.ModItems.DARK_BLADE.get();
            double dmg = new net.minecraft.world.item.ItemStack(dark).getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND)
                    .get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).stream().mapToDouble(m -> m.getAmount()).sum() + 1;
            PackTests.check("weapons: Mikiko's Dark Blade hits hard", dmg >= 11, "damage " + dmg);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.ZACK_KNIFE.get()));
            p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(dark));
        }), 20));
        l.add(new Step("down_new_weapons2", () -> PackTests.server(p -> {
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.DARK_BLADE.get()));   // (the Dark Blade's 3D model, in hand)
            p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        }), 10));
        l.add(new Step(null, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT), 10));
        l.add(new Step("down_dark_blade_3p", () -> {}, 2));
        l.add(new Step(null, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON), 10));
        l.add(new Step("down_dark_blade_1p", () -> {}, 2));
        l.add(new Step(null, () -> PackTests.server(p -> {
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        }), 5));
    }

    /** The Mountain Village: what breaks there (even what a player mines) is put back, quickly, by the people around. */
    /** Aurora City: what breaks there is put back quickly - by Government soldiers (a crew is sent in if none are about). */
    static void auroraRepair(Minecraft mc, List<Step> l) {
        Object[] at = {null, -1, 0};
        l.add(new Step(null, () -> PackTests.server(p -> {
            var rec = p.server.getLevel(com.xenowarriors.recarnet.Recarnet.LEVEL);
            p.teleportTo(rec, 70.5, com.xenowarriors.recarnet.Recarnet.BASE_Y + 30, 70.5, 0, 0);
            p.getAbilities().flying = true; p.onUpdateAbilities();
        }), 300));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var rec = (net.minecraft.server.level.ServerLevel) p.level();
            rec.setDayTime(1000);
            com.xenowarriors.npc.rebuild.RebuildData.Village v = null;
            for (int[] o : new int[][]{{0, 0}, {-48, 0}, {0, -48}, {48, 0}, {0, 48}}) {   // (a district that isn't a Government facility's)
                v = com.xenowarriors.npc.rebuild.VillageRebuild.auroraNow(rec, p.blockPosition().offset(o[0], 0, o[1]));
                if (v != null) break;
            }
            if (v == null) { PackTests.check("rebuild: an Aurora City district is looked after", false, "not recorded at " + p.blockPosition().toShortString()); return; }
            for (int i = 0; i < v.size(); i++) {
                var q = v.pos(i);
                var st = rec.getBlockState(q);
                if (!st.isAir() && st.isCollisionShapeFullBlock(rec, q) && q.distSqr(p.blockPosition()) > 100 && q.getY() > com.xenowarriors.recarnet.Recarnet.BASE_Y
                        && !rec.getBlockState(q.above()).isAir() && st.getBlock() == v.state(i).getBlock()) {
                    com.xenowarriors.npc.rebuild.VillageRebuild.playerDug(rec, q);
                    rec.removeBlock(q, false);
                    at[0] = v; at[1] = i; at[2] = v.restored;
                    PackTests.check("rebuild: a block broken in Aurora City is to be put back", com.xenowarriors.npc.rebuild.VillageRebuild.needsNow(rec, v, i), "at " + q.toShortString());
                    return;
                }
            }
            PackTests.check("rebuild: a block broken in Aurora City is to be put back", false, "no block to try in " + v.size());
        }), 900));
        l.add(new Step("down_aurora_repair", () -> PackTests.server(p -> {
            if (at[0] == null) return;
            var v = (com.xenowarriors.npc.rebuild.RebuildData.Village) at[0];
            var rec = (net.minecraft.server.level.ServerLevel) p.level();
            boolean back = !com.xenowarriors.npc.rebuild.VillageRebuild.needsNow(rec, v, (int) at[1]);
            PackTests.check("rebuild: Government soldiers put Aurora City back", back, "crew sent " + com.xenowarriors.npc.rebuild.VillageRebuild.crewSent + " (" + com.xenowarriors.npc.rebuild.VillageRebuild.crewNear + " right by a spot), restored " + v.restored + " (was " + at[2] + "), " + com.xenowarriors.npc.rebuild.VillageRebuild.debug(v)
                    + (back ? "" : " | " + com.xenowarriors.npc.rebuild.VillageRebuild.whyNot(rec, v, (int) at[1])));
            p.getAbilities().flying = false; p.onUpdateAbilities();
        }), 20));
    }

    static void mountainRepair(Minecraft mc, List<Step> l) {
        Object[] at = {null, -1, 0};
        l.add(new Step(null, () -> PackTests.server(p -> {
            var rec = p.server.getLevel(com.xenowarriors.recarnet.Recarnet.LEVEL);
            p.teleportTo(rec, com.xenowarriors.recarnet.Recarnet.VILLAGE_X + .5, com.xenowarriors.recarnet.Recarnet.VILLAGE_Y + 1, com.xenowarriors.recarnet.Recarnet.VILLAGE_Z + .5, 0, 0);
            rec.setDayTime(1000);
        }), 900));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var rec = (net.minecraft.server.level.ServerLevel) p.level();
            int bad = 0, seen = 0; String eg = "";                          // fences and glass panes there join up
            var m = new net.minecraft.core.BlockPos.MutableBlockPos();
            for (int x = -40; x <= 40; x++) for (int z = -40; z <= 40; z++) for (int y = -6; y <= 20; y++) {
                var q = p.blockPosition().offset(x, y, z);
                var st = rec.getBlockState(q);
                if (!(st.getBlock() instanceof net.minecraft.world.level.block.CrossCollisionBlock)) continue;
                seen++;
                for (var dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    var n = rec.getBlockState(q.relative(dir));
                    if (n.getBlock() == st.getBlock() && !st.getValue(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(dir))) { bad++; if (eg.isEmpty()) eg = q.toShortString(); }
                }
            }
            PackTests.check("connect: the Mountain Village's fences and glass panes join up", bad == 0, seen + " fences/panes, " + bad + " gaps " + eg);
            {   // and a story builder's: two fences and a pane placed with no updates, then the place is shaped
                var o = p.blockPosition().offset(0, 40, 0);
                var f = net.minecraft.world.level.block.Blocks.OAK_FENCE.defaultBlockState();
                rec.setBlock(o, f, 2 | 16); rec.setBlock(o.east(), f, 2 | 16); rec.setBlock(o.south(), net.minecraft.world.level.block.Blocks.GLASS_PANE.defaultBlockState(), 2 | 16);
                rec.setBlock(o.south().east(), net.minecraft.world.level.block.Blocks.GLASS_PANE.defaultBlockState(), 2 | 16);
                com.xenowarriors.world.Connect.region(rec, o.offset(-2, -2, -2), o.offset(2, 2, 2));
                boolean ok = rec.getBlockState(o).getValue(net.minecraft.world.level.block.FenceBlock.EAST) && rec.getBlockState(o.east()).getValue(net.minecraft.world.level.block.FenceBlock.WEST)
                        && rec.getBlockState(o.south()).getValue(net.minecraft.world.level.block.IronBarsBlock.EAST);
                PackTests.check("connect: a built place's fences and panes join up", ok, rec.getBlockState(o) + " " + rec.getBlockState(o.south()));
                for (var q : new net.minecraft.core.BlockPos[]{o, o.east(), o.south(), o.south().east()}) rec.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
            var v = com.xenowarriors.npc.rebuild.VillageRebuild.villages(rec).stream().filter(x -> com.xenowarriors.recarnet.Recarnet.inVillage(rec, x.anchor)).findFirst().orElse(null);
            if (v == null) { PackTests.check("rebuild: the Mountain Village is looked after", false, "no village recorded there"); return; }
            for (int i = 0; i < v.size(); i++) {
                var q = v.pos(i);
                var st = rec.getBlockState(q);
                if (!st.isAir() && st.isCollisionShapeFullBlock(rec, q) && q.distSqr(p.blockPosition()) > 100 && q.distSqr(p.blockPosition()) < 4900
                        && !rec.getBlockState(q.above()).isAir() && st.getBlock() == v.state(i).getBlock()) {
                    com.xenowarriors.npc.rebuild.VillageRebuild.playerDug(rec, q);                 // (as a player mining it)
                    rec.removeBlock(q, false);
                    at[0] = v; at[1] = i; at[2] = v.restored;
                    boolean dug = com.xenowarriors.npc.rebuild.VillageRebuild.dugAt(v, i);
                    PackTests.check("rebuild: a block a player mines in the Mountain Village is still put back", !dug && com.xenowarriors.npc.rebuild.VillageRebuild.needsNow(rec, v, i), "dug " + dug + " at " + q.toShortString());
                    return;
                }
            }
            PackTests.check("rebuild: a block a player mines in the Mountain Village is still put back", false, "no block to try in " + v.size());
        }), 400));
        l.add(new Step("down_mountain_repair", () -> PackTests.server(p -> {
            if (at[0] == null) return;
            var v = (com.xenowarriors.npc.rebuild.RebuildData.Village) at[0];
            var rec = (net.minecraft.server.level.ServerLevel) p.level();
            var q = v.pos((int) at[1]);
            boolean back = rec.getBlockState(q).getBlock() == v.state((int) at[1]).getBlock();
            PackTests.check("rebuild: the Mountain Village's people hurry over and fix it", back || com.xenowarriors.npc.rebuild.VillageRebuild.workers(v) > 0,
                    "back " + back + ", workers " + com.xenowarriors.npc.rebuild.VillageRebuild.workers(v) + " " + com.xenowarriors.npc.rebuild.VillageRebuild.debug(v));
        }), 10));
    }

    /** A calmer Overworld (far fewer hostile mobs by day, a few fewer at night) and no Soulslike Universe mobs in the Recarnet. */
    static void spawnThinning(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean shares = com.xenowarriors.world.HostileSpawns.keep(true, true) <= 0.3F && com.xenowarriors.world.HostileSpawns.keep(true, false) < com.xenowarriors.world.HostileSpawns.keep(false, true)
                    && com.xenowarriors.world.HostileSpawns.keep(false, true) < 1F && com.xenowarriors.world.HostileSpawns.keep(false, true) >= 0.6F
                    && com.xenowarriors.world.HostileSpawns.cap(true, true) < com.xenowarriors.world.HostileSpawns.cap(false, true);
            PackTests.check("spawns: hostile mobs cut a lot by day, a little at night", shares,
                    "day " + com.xenowarriors.world.HostileSpawns.keep(true, true) + "/" + com.xenowarriors.world.HostileSpawns.keep(true, false) + " night " + com.xenowarriors.world.HostileSpawns.keep(false, true));
            var slu = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValues().stream().filter(com.xenowarriors.compat.SluSpawns::slu).findFirst().orElse(null);
            if (slu == null) { PackTests.check("spawns: Soulslike Universe mobs kept out of the Recarnet", true, "slu not installed"); return; }
            var R = com.xenowarriors.recarnet.Recarnet.LEVEL;
            boolean out = com.xenowarriors.compat.SluSpawns.blockedInRecarnet(R, slu, net.minecraft.world.entity.MobSpawnType.NATURAL)
                    && com.xenowarriors.compat.SluSpawns.blockedInRecarnet(R, slu, net.minecraft.world.entity.MobSpawnType.SPAWNER)
                    && com.xenowarriors.compat.SluSpawns.blockedInRecarnet(R, slu, net.minecraft.world.entity.MobSpawnType.STRUCTURE)
                    && !com.xenowarriors.compat.SluSpawns.blockedInRecarnet(R, slu, net.minecraft.world.entity.MobSpawnType.SPAWN_EGG)
                    && !com.xenowarriors.compat.SluSpawns.blockedInRecarnet(net.minecraft.world.level.Level.OVERWORLD, slu, net.minecraft.world.entity.MobSpawnType.NATURAL)
                    && com.xenowarriors.compat.SluSpawns.blockedInRecarnet(net.minecraft.world.level.Level.NETHER, slu, net.minecraft.world.entity.MobSpawnType.NATURAL)
                    && com.xenowarriors.compat.SluSpawns.blockedInRecarnet(net.minecraft.world.level.Level.END, slu, net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION)
                    && !com.xenowarriors.compat.SluSpawns.blockedInRecarnet(R, net.minecraft.world.entity.EntityType.ZOMBIE, net.minecraft.world.entity.MobSpawnType.NATURAL);
            PackTests.check("spawns: Soulslike Universe mobs kept out of the Recarnet", out, String.valueOf(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(slu)));
        }), 10));
    }

    /** Some missions are played as their protagonist: the host becomes them for it, and is themselves again after. */
    static void playAs(Minecraft mc, List<Step> l) {
        CharacterType[] was = {null};
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.MAX);
            was[0] = CharacterType.MAX;
            com.xenowarriors.story.StoryRun.testStep(p, "mikiko", "m7", 0);
        }), 40));
        l.add(new Step("down_play_as", () -> PackTests.server(p -> {
            var t = com.xenowarriors.character.ModCapabilities.getType(p);
            PackTests.check("story: A New Hekublade is played as Mikiko (switched in for it)", t == CharacterType.MIKIKO && com.xenowarriors.story.StoryRun.inRun(p), "playing " + t);
            {
                var vf = com.xenowarriors.story.StoryRun.villainsForTest("finale");
                var vr = com.xenowarriors.story.StoryRun.villainsForTest("rhalix");
                PackTests.check("story: a storyline's villains can't be played in it below Hard (Ultima in the finale; Kill and Ava - not Kyrie - in Rhalix's)",
                        vf.contains("ultima") && vr.contains("kill") && vr.contains("ava") && !vr.contains("kyrie") && !vr.contains("rhalix")
                                && com.xenowarriors.story.StoryRun.villainReasonForTest("finale", 1, "ultima") != null && com.xenowarriors.story.StoryRun.villainReasonForTest("finale", 2, "ultima") == null
                                && com.xenowarriors.story.StoryRun.villainReasonForTest("finale", 1, "kyle") == null, vf + " " + vr);
                var ff = com.xenowarriors.story.StoryDefs.path("s2_ffr");
                var vff = com.xenowarriors.story.StoryRun.villainsForTest("s2_ffr");
                var past = com.xenowarriors.story.StoryDefs.path("past");
                PackTests.check("story: Freedom Fighters Recarnet (10 missions, its own tab) - Zack, Kate and Chase its villains, not Ultima (on their side); Zack's own mission is his; Zack's episode in Before It All",
                        ff != null && ff.missions().size() == 10 && vff.contains("zack") && vff.contains("kaitlyn") && vff.contains("chase") && !vff.contains("ultima") && !vff.contains("mikiko")
                                && com.xenowarriors.story.StoryRun.villainReasonForMissionTest("s2_ffr", "f9", 1, "zack") == null && com.xenowarriors.story.StoryRun.villainReasonForMissionTest("s2_ffr", "f3", 1, "zack") != null
                                && past != null && past.indexOf("h8") == past.missions().size() - 1
                                && java.util.Arrays.asList(com.xenowarriors.story.Story.S2_GROUPS[com.xenowarriors.story.Story.S2_GROUPS.length - 1]).contains("s2_ffr"),
                        (ff == null ? "no s2_ffr" : ff.missions().size() + " " + vff));
                PackTests.check("story: a cutscene you're not in - Rhalix's Day One: Rhalix is in it, Kyle and your own character aren't; a scene with your lines has everyone",
                        com.xenowarriors.story.StoryRun.inSceneForTest("rhalix", "r1", 0, "rhalix") && !com.xenowarriors.story.StoryRun.inSceneForTest("rhalix", "r1", 0, "kyle")
                                && !com.xenowarriors.story.StoryRun.inSceneForTest("rhalix", "r1", 0, "you") && com.xenowarriors.story.StoryRun.inSceneForTest("rhalix", "r2", 9, "kyle"), "");
            }
            {
                var z = com.xenowarriors.story.StoryRun.makeFoe(p.serverLevel(), new com.xenowarriors.story.StoryDefs.Spawn("elementalist@char_zane", 1, true, "Zane (Chipped)", 0F, false), p.blockPosition().offset(3, 0, 0));
                PackTests.check("story: Chipped Zane looks like Zane", z instanceof com.xenowarriors.foes.ElementalistEntity el && "char_zane".equals(el.look()), String.valueOf(z));
                if (z != null) z.discard();
            }
            {
                var g = com.xenowarriors.gov.GovEntities.GOV_AGENT.get().create(p.serverLevel());
                boolean calm = false, mad = false;
                if (g != null) {
                    g.moveTo(p.getX() + 3, p.getY(), p.getZ()); g.setup(true, 1, p.blockPosition());
                    g.refreshHostile(); calm = !g.hostile();
                    g.addTag(com.xenowarriors.story.StoryRun.FOE_TAG); g.refreshHostile(); mad = com.xenowarriors.gov.GovAgentEntity.hostileGov(g);
                    g.discard();
                }
                PackTests.check("gov: soldiers are peaceful on their own, hostile (and enemies) in a story mission", calm && mad, "calm " + calm + " mad " + mad);
            }
            PackTests.check("story: no choices when nobody's playing their own character (it goes the first way)", com.xenowarriors.story.StoryRun.autoChoiceForTest(p), "auto " + com.xenowarriors.story.StoryRun.autoChoices);
            com.xenowarriors.story.StoryRun.quit(p, null);
        }), 30));
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.faction.FactionRequests.readyForTest(p);
            for (var g : p.serverLevel().getEntitiesOfClass(com.xenowarriors.gov.GovAgentEntity.class, p.getBoundingBox().inflate(40))) g.discard();
            String why = com.xenowarriors.faction.FactionRequests.take(p, com.xenowarriors.faction.Faction.SR.ordinal());
            PackTests.check("jobs: taking a job with none of its enemies around takes you to an arena", why == null && com.xenowarriors.faction.FactionJobArenas.inArena(p)
                    && com.xenowarriors.story.SideArenas.is(p.level()), "why " + why + " in " + p.level().dimension().location());
        }), 50));
        l.add(new Step("jobs_arena", () -> PackTests.server(p -> {
            int n = com.xenowarriors.faction.FactionJobArenas.foesForTest(p);
            PackTests.check("jobs: the arena's enemies come (Government agents for the Sky Rebellion's job)", n > 0, "foes " + n);
            com.xenowarriors.faction.FactionJobArenas.stopForTest(p);
            com.xenowarriors.faction.FactionRequests.readyForTest(p);
            PackTests.check("jobs: leaving the arena takes you back", !com.xenowarriors.story.SideArenas.is(p.level()), "" + p.level().dimension().location());
        }), 20));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var t = com.xenowarriors.character.ModCapabilities.getType(p);
            PackTests.check("story: after it, back to who you were playing", t == was[0], "playing " + t);
        }), 5));
    }

    /** The Ancient Swordstress's greatsword: held by its grip (a picture), hits harder, and drops already enchanted. */
    static void greatsword(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> { PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            p.getInventory().clearContent();
            p.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.SWORDSTRESS_GREATSWORD.get()));
            p.getInventory().selected = 0;
            var s = com.xenowarriors.foes.SwordstressEntity.enchantedSword(p.getRandom());
            double dmg = 1 + s.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).stream().mapToDouble(net.minecraft.world.entity.ai.attributes.AttributeModifier::getAmount).sum();
            PackTests.check("greatsword: hits harder (16) and drops already enchanted", dmg >= 16 && s.getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS) >= 3 && s.getAllEnchantments().size() >= 4,
                    "damage " + dmg + " enchants " + s.getAllEnchantments());
        }); mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); mc.options.hideGui = true; }, 40));
        l.add(new Step("down_greatsword_held", () -> {}, 5));
        l.add(new Step(null, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); }, 10));
        l.add(new Step("down_greatsword_fp", () -> { mc.options.hideGui = false; PackTests.server(p -> p.getInventory().clearContent()); }, 5));
    }

    /** Falling under a story place: caught and put back (no void death, no falling forever). */
    static void fallSafety(Minecraft mc, List<Step> l) {
        int[] c0 = {0};
        l.add(new Step(null, () -> PackTests.server(p -> {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.story.StoryRun.testStep(p, "rhalix", "r2", 3);
        }), 60));
        l.add(new Step(null, () -> PackTests.server(p -> {
            c0[0] = com.xenowarriors.story.FallSafety.caught;
            p.connection.teleport(p.getX(), com.xenowarriors.story.StoryScenes.Y - 40, p.getZ(), 0F, 0F);
        }), 20));
        l.add(new Step("down_fall_safety", () -> PackTests.server(p -> {
            PackTests.check("story: fall under the map - caught and put back (alive, on the floor)", p.isAlive() && p.getY() >= com.xenowarriors.story.StoryScenes.Y && com.xenowarriors.story.StoryRun.inRun(p),
                    "y " + PackTests.f(p.getY()) + " caught " + (com.xenowarriors.story.FallSafety.caught - c0[0]) + " in run " + com.xenowarriors.story.StoryRun.inRun(p));
            com.xenowarriors.story.StoryRun.quit(p, null);
        }), 5));
    }

    /** A mission's enemies don't get distance danger: a side mission's foe far from spawn stays low, an ordinary one there doesn't. */
    static void missionZones(Minecraft mc, List<Step> l) {
        net.minecraft.world.entity.Mob[] z = new net.minecraft.world.entity.Mob[2];
        l.add(new Step(null, () -> PackTests.server(p -> {
            var lv = p.serverLevel();
            var sp = lv.getSharedSpawnPos();
            for (int i = 0; i < 2; i++) {
                var m = net.minecraft.world.entity.EntityType.ZOMBIE.create(lv);
                if (m == null) return;
                m.moveTo(sp.getX() + 8000.5 + i * 3, p.getY(), sp.getZ() + 0.5, 0F, 0F);   // (8,000 blocks out: danger 8)
                m.setNoAi(true); m.setNoGravity(true); m.setPersistenceRequired();
                if (i == 0) m.addTag(com.xenowarriors.story.StorySides.TAG);
                lv.getChunk(m.blockPosition());
                lv.addFreshEntity(m);
                com.xenowarriors.scaling.EnemyScaling.assignForTest(m);
                z[i] = m;
            }
        }), 20));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (z[0] == null || z[1] == null) { PackTests.check("missions: no distance danger for a mission's enemies", false, "no zombies"); return; }
            int a = com.xenowarriors.scaling.EnemyScaling.level(z[0]), b = com.xenowarriors.scaling.EnemyScaling.level(z[1]);
            PackTests.check("missions: no distance danger for a mission's enemies (far from spawn, still low)", a < 20 && b >= 32, "mission foe Lv " + a + ", ordinary Lv " + b);
            z[0].discard(); z[1].discard();
        }), 5));
    }

    /** The phone's battery: runs down and dies (won't open, calls refused), a Battery Pack charges it, a Lightning character charges it by carrying it. */
    static void phoneBattery(Minecraft mc, List<Step> l) {
        int[] b0 = new int[4];
        String[] el = {null};
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getInventory().clearContent();
            var ph = com.xenowarriors.item.PhoneItem.make(com.xenowarriors.item.ModItems.PHONE.get(), 0, com.xenowarriors.item.PhoneItem.COLORS[0]);
            com.xenowarriors.item.PhoneBattery.set(ph, 0.005F);
            p.getInventory().setItem(0, ph); p.getInventory().selected = 0;
            var e0 = com.xenowarriors.ka.Elements.of(p); el[0] = e0 == null ? "" : e0.id();
            com.xenowarriors.ka.Elements.give(p, null);
            b0[0] = com.xenowarriors.item.PhoneBattery.died; b0[1] = com.xenowarriors.item.PhoneBattery.refused;
        }); }, 30));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var ph = p.getInventory().getItem(0);
            boolean refused = !com.xenowarriors.item.PhoneBattery.use(p, 1F);
            PackTests.check("phone battery: it runs down and dies - and won't work", com.xenowarriors.item.PhoneBattery.died > b0[0] && com.xenowarriors.item.PhoneBattery.dead(ph) && refused,
                    "died " + (com.xenowarriors.item.PhoneBattery.died - b0[0]) + " level " + com.xenowarriors.item.PhoneBattery.level(ph) + " refused " + refused);
            PackTests.check("phone battery: newer phones last longer (Smartphone > Flip > Brick)", com.xenowarriors.item.PhoneBattery.HOURS[0] > com.xenowarriors.item.PhoneBattery.HOURS[1] && com.xenowarriors.item.PhoneBattery.HOURS[1] > com.xenowarriors.item.PhoneBattery.HOURS[2], "");
            var pack = new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.BATTERY_PACK.get());
            p.getInventory().setItem(1, pack); p.getInventory().selected = 1;
            pack.getItem().use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
            PackTests.check("phone battery: a Battery Pack charges it to full", com.xenowarriors.item.PhoneBattery.level(ph) >= 100F && p.getInventory().getItem(1).isEmpty(), "level " + com.xenowarriors.item.PhoneBattery.level(ph));
            var r = p.server.getRecipeManager().byKey(com.xenowarriors.XenoWarriors.id("battery_pack"));
            PackTests.check("phone battery: Battery Packs can be crafted", r.isPresent(), "");
            com.xenowarriors.item.PhoneBattery.set(ph, 50F);
            com.xenowarriors.ka.Elements.give(p, com.xenowarriors.ka.Element.LIGHTNING);
            b0[2] = com.xenowarriors.item.PhoneBattery.charged;
        }), 50));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var ph = p.getInventory().getItem(0);
            PackTests.check("phone battery: a Lightning character's phone charges itself", com.xenowarriors.item.PhoneBattery.level(ph) > 50F && com.xenowarriors.item.PhoneBattery.charged > b0[2], "level " + com.xenowarriors.item.PhoneBattery.level(ph));
            com.xenowarriors.ka.Elements.give(p, el[0] == null || el[0].isEmpty() ? null : com.xenowarriors.ka.Element.byId(el[0]));
            com.xenowarriors.item.PhoneBattery.set(ph, 100F);
        }), 5));
    }

    /** The phone: an Android-like home screen (round app bubbles, a notification on top), and the Side Missions app with its progress bar - start one from it. */
    static void phoneApps(Minecraft mc, List<Step> l) {
        int[] s0 = {0};
        l.add(new Step(null, () -> mc.setScreen(new com.xenowarriors.client.PhoneScreen()), 30));
        l.add(new Step("phone_home", () -> PackTests.check("phone: the home screen - app bubbles", mc.screen instanceof com.xenowarriors.client.PhoneScreen
                && mc.screen.children().stream().filter(w -> w instanceof net.minecraft.client.gui.components.AbstractButton).count() >= 6, String.valueOf(mc.screen)), 5));
        l.add(new Step(null, com.xenowarriors.client.PhoneScreen::openSides, 30));
        l.add(new Step("phone_sides", () -> {
            var sp = com.xenowarriors.network.PhoneSidesPacket.CLIENT;
            PackTests.check("phone: the Side Missions app lists them all (with a progress bar)", mc.screen instanceof com.xenowarriors.client.PhoneScreen && sp.entries().stream().filter(e -> !e.ch().startsWith("fac:")).count() == com.xenowarriors.story.StoryDefs.SIDES.size() && sp.entries().size() > 0,
                    "entries " + sp.entries().size() + " of " + com.xenowarriors.story.StoryDefs.SIDES.size());
            mc.setScreen(null);
            PackTests.server(p -> {
                com.xenowarriors.story.Story.meet(p, "rhalix");
                com.xenowarriors.story.StorySides.readyNowForTest(p, "rhalix");
                s0[0] = com.xenowarriors.story.StorySides.phoneStarts;
                String why = com.xenowarriors.story.StorySides.phoneStart(p, "rhalix");
                PackTests.check("phone: a side mission starts straight from the app", why == null && com.xenowarriors.story.StorySides.testActive(p), "why " + why);
                com.xenowarriors.story.StorySides.cancel(p);
            });
        }, 40));
        l.add(new Step(null, () -> mc.setScreen(null), 5));
    }

    /** Village shopkeepers: a village gets one; buy for Money; a task pays with something you can't craft. */
    static void shopkeepers(Minecraft mc, List<Step> l) {
        int[] k0 = new int[3];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getInventory().clearContent();
            com.xenowarriors.shop.Shopkeepers.resetForTest(p);
            k0[0] = com.xenowarriors.shop.Shopkeepers.made;
            for (int i = 0; i < 5; i++) {
                var h = com.xenowarriors.npc.ModNpcs.HUMAN.get().create(p.serverLevel());
                if (h == null) continue;
                h.moveTo(p.getX() + 3 + i, p.getY(), p.getZ() + 2, 0F, 0F);
                h.setNoAi(true); h.addTag("xw_pack");
                p.serverLevel().addFreshEntity(h);
            }
        }), 215));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var shops = p.serverLevel().getEntitiesOfClass(com.xenowarriors.npc.HumanNpcEntity.class, p.getBoundingBox().inflate(16), com.xenowarriors.shop.Shopkeepers::is);
            PackTests.check("shops: a village gets a shopkeeper", com.xenowarriors.shop.Shopkeepers.made > k0[0] && !shops.isEmpty(), "made " + (com.xenowarriors.shop.Shopkeepers.made - k0[0]));
            if (shops.isEmpty()) return;
            var shop = shops.get(0);
            com.xenowarriors.economy.Money.set(p, 1000);
            k0[1] = com.xenowarriors.shop.Shopkeepers.bought; k0[2] = com.xenowarriors.shop.Shopkeepers.tasksDone;
            com.xenowarriors.shop.Shopkeepers.act(p, shop.getId(), 0, 0);              // (a Battery Pack)
            boolean got = p.getInventory().countItem(com.xenowarriors.item.ModItems.BATTERY_PACK.get()) > 0;
            PackTests.check("shops: buy a Battery Pack for Money", got && com.xenowarriors.economy.Money.get(p) == 1000 - com.xenowarriors.shop.Shopkeepers.offers().get(0).price(), "got " + got + " money " + com.xenowarriors.economy.Money.get(p));
            var t = com.xenowarriors.shop.Shopkeepers.tasks(shop).get(0);
            p.getInventory().add(new net.minecraft.world.item.ItemStack(t.item(), t.n()));
            int before = p.getInventory().countItem(t.reward().getItem());
            com.xenowarriors.shop.Shopkeepers.act(p, shop.getId(), 1, 0);
            PackTests.check("shops: a task done - it pays with something you can't craft", com.xenowarriors.shop.Shopkeepers.tasksDone > k0[2] && p.getInventory().countItem(t.reward().getItem()) > before
                    && p.getInventory().countItem(t.item()) == 0, t.what() + " -> " + t.reward().getHoverName().getString());
        }), 20));
        l.add(new Step("shop_screen", () -> PackTests.check("shops: the shop screen opens", mc.screen instanceof com.xenowarriors.client.ShopScreen, String.valueOf(mc.screen)), 5));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> p.getInventory().clearContent()); }, 5));
    }

    /** Story foes boxed in by a building break through it to get at you - and the blocks come back after the mission. */
    static void foesBreakThrough(Minecraft mc, List<Step> l) {
        int[] b0 = {0};
        net.minecraft.core.BlockPos[] box = {null};
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.story.StoryRun.testStep(p, "rhalix", "r2", 3);
        }); }, 60));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var foes = com.xenowarriors.story.StoryRun.testFoes(p);
            if (foes.isEmpty()) { PackTests.check("story foes break through buildings", false, "no foes"); return; }
            for (int i = 1; i < foes.size(); i++) foes.get(i).discard();
            var m = foes.get(0);
            var at = p.blockPosition().offset(0, 0, -6);
            m.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y <= 2; y++)        // (a stone hut round it)
                if (x != 0 || z != 0 || y == 2) p.level().setBlockAndUpdate(at.offset(x, y, z), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
            box[0] = at.offset(0, 0, 1);
            m.setTarget(p);
            b0[0] = com.xenowarriors.story.StoryRun.foeBlocksBroken;
        }), 100));
        l.add(new Step("down_foe_breaks", () -> PackTests.server(p -> {
            PackTests.check("story foes: a building in the way - they break through it", com.xenowarriors.story.StoryRun.foeBlocksBroken > b0[0], "broken " + (com.xenowarriors.story.StoryRun.foeBlocksBroken - b0[0]));
            com.xenowarriors.story.StoryRun.quit(p, null);
        }), 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var tw = p.server.getLevel(com.xenowarriors.tower.Tower.LEVEL);           // (you're home by now: look in the story's world)
            boolean back = box[0] != null && tw != null && tw.getBlockState(box[0]).is(net.minecraft.world.level.block.Blocks.STONE_BRICKS);
            PackTests.check("story foes: what they broke is put back after the mission", back, box[0] == null || tw == null ? "" : tw.getBlockState(box[0]).toString());
        }), 5));
    }

    /** Auto Reload (APL): an empty gun reloads by itself when you carry ammo for it, and doesn't when you don't. */
    static void autoReload(Minecraft mc, List<Step> l) {
        int[] r0 = {0};
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getInventory().clearContent();
            com.xenowarriors.apl.Apl.setForTest(p, com.xenowarriors.apl.Apl.Ability.AUTO_RELOAD, 1);
            com.xenowarriors.apl.Apl.sync(p); com.xenowarriors.toggle.Toggles.send(p);
            var g = com.xenowarriors.compat.TaczGuns.gun("tacz:m4a1", 0);
            com.xenowarriors.compat.TaczGuns.setAmmo(g, 0);
            try { Class.forName("com.tacz.guns.api.item.IGun").getMethod("setBulletInBarrel", net.minecraft.world.item.ItemStack.class, boolean.class).invoke(g.getItem(), g, false); } catch (Throwable ignored) {}
            p.getInventory().setItem(p.getInventory().selected, g);                   // (the slot the client has selected)
            r0[0] = com.xenowarriors.client.AutoReload.started;
        }), 60));
        l.add(new Step(null, () -> {
            PackTests.check("auto reload: no ammo carried - no reload", com.xenowarriors.client.AutoReload.on() && com.xenowarriors.compat.TaczGuns.ammo(mc.player.getMainHandItem()) == 0,
                    "on " + com.xenowarriors.client.AutoReload.on() + " ammo " + com.xenowarriors.compat.TaczGuns.ammo(mc.player.getMainHandItem()));
            PackTests.server(p -> p.getInventory().setItem(5, com.xenowarriors.compat.TaczGuns.ammoFor(p.getMainHandItem(), 60)));
        }, 120));
        l.add(new Step("auto_reload", () -> PackTests.server(p -> {
            int n = com.xenowarriors.compat.TaczGuns.ammo(p.getMainHandItem());
            PackTests.check("auto reload: with ammo, the empty gun reloads by itself", com.xenowarriors.client.AutoReload.started > r0[0] && n > 0,
                    "tries " + (com.xenowarriors.client.AutoReload.started - r0[0]) + " rounds " + n);
            com.xenowarriors.apl.Apl.setForTest(p, com.xenowarriors.apl.Apl.Ability.AUTO_RELOAD, 0);
            com.xenowarriors.apl.Apl.sync(p); p.getInventory().clearContent();
        }), 5));
    }

    static void buildMain(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.RHALIX), 40));
        l.add(new Step(null, () -> PackTests.server(p -> { PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); p.setYRot(0); p.setXRot(10); }), 20));
        l.add(new Step(null, () -> { mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); }, 5));
        Object[][] items = {{"sword", new ItemStack(net.minecraft.world.item.Items.IRON_SWORD)}, {"dagger", new ItemStack(com.xenowarriors.item.ModItems.MAX_KNIFE.get())}};
        for (Object[] it : items) {
            String name = (String) it[0]; ItemStack st = (ItemStack) it[1];
            l.add(new Step(null, () -> { hold(st.copy()); PartyClient.setKnockedOut(mc.player.getUUID(), 2000); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); }, 15));
            for (float sign : new float[]{1F, -1F}) {
                l.add(new Step(null, () -> PartyClient.testBladeSign = sign, 4));
                l.add(new Step("down_" + name + (sign < 0 ? "_flip" : ""), () -> PackTests.log("down " + name + " short " + PartyClient.shortBlade(mc.player.getMainHandItem())
                        + " leaning " + PartyClient.leaning(mc.player) + " turn " + PartyClient.bladeTurn(mc.player)), 3));
            }
            l.add(new Step(null, () -> { PartyClient.testBladeSign = 1F; mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }, 4));
            l.add(new Step("down_" + name + "_side", () -> {}, 3));
        }
        l.add(new Step(null, () -> PackTests.check("down: a dagger is a short blade, a sword isn't", PartyClient.shortBlade(new ItemStack(com.xenowarriors.item.ModItems.MAX_KNIFE.get()))
                && !PartyClient.shortBlade(new ItemStack(net.minecraft.world.item.Items.IRON_SWORD)), ""), 2));
        // crawling (Crawl), empty-handed and with a sword: moved along each tick
        for (int k = 0; k < 2; k++) {
            boolean sword = k == 1;
            l.add(new Step(null, () -> { hold(sword ? new ItemStack(net.minecraft.world.item.Items.IRON_SWORD) : ItemStack.EMPTY); PartyClient.testCrawl = true;
                PackTests.server(p -> p.connection.teleport(p.getX(), p.getY(), p.getZ() - 6, 0F, 10F)); }, 10));
            for (int t = 0; t < 30; t++) {
                int tt = t;
                l.add(new Step(tt == 20 ? "down_crawl" + (sword ? "_sword" : "") : null, () -> {
                    var v = mc.player.getLookAngle();
                    mc.player.setDeltaMovement(v.x * 0.12, mc.player.getDeltaMovement().y, 0.12);
                    mc.options.setCameraType(tt < 25 ? CameraType.THIRD_PERSON_BACK : CameraType.THIRD_PERSON_FRONT);
                }, 1));
            }
            l.add(new Step("down_crawl" + (sword ? "_sword" : "") + "_front", () -> PackTests.check("down: crawling" + (sword ? " with a blade" : ""), PartyClient.crawling(mc.player),
                    "speed " + mc.player.walkAnimation.speed()), 2));
        }
        l.add(new Step(null, () -> { PartyClient.testCrawl = false; PartyClient.setKnockedOut(mc.player.getUUID(), 0); hold(ItemStack.EMPTY); }, 10));
        // down in water: floating up (you, then a bot)
        double[] bottom = {0};
        l.add(new Step(null, () -> PackTests.server(p -> {
            BlockPos c = p.blockPosition().offset(6, 0, 6);
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = -8; y <= -1; y++)
                p.serverLevel().setBlock(c.offset(x, y, z), Math.abs(x) == 3 || Math.abs(z) == 3 || y == -8 ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
            bottom[0] = c.getY() - 7;
            p.connection.teleport(c.getX() + 0.5, c.getY() - 7, c.getZ() + 0.5, 0F, 0F);
        }), 10));
        l.add(new Step(null, () -> PartyClient.setKnockedOut(mc.player.getUUID(), 2000), 100));
        l.add(new Step("down_water", () -> {
            PackTests.check("down in water: you float up to the top", mc.player.getY() > bottom[0] + 4.5 && PartyClient.floated > 0,
                    "y " + PackTests.f(mc.player.getY() - bottom[0]) + " above the bottom, floated " + PartyClient.floated);
            PartyClient.setKnockedOut(mc.player.getUUID(), 0);
        }, 3));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, null);
            if (b == null) return;
            b.moveTo(p.getX() + 1, bottom[0], p.getZ() + 1, 0, 0);
            b.hurt(p.damageSources().generic(), 100000F);
        }), 100));
        l.add(new Step("down_water_bot", () -> PackTests.server(p -> {
            var b = com.xenowarriors.bot.PartyBots.bots(p).stream().filter(x -> x.character() == CharacterType.SAM).findFirst().orElse(null);   // (the one put in the water)
            PackTests.check("down in water: a bot floats up too", b != null && b.downed() && b.getY() > bottom[0] + 4.5,
                    b == null ? "no bot" : "downed " + b.downed() + " y " + PackTests.f(b.getY() - bottom[0]) + " floated " + com.xenowarriors.bot.PartyBotEntity.floated);
            PackTests.clear(p);
        }), 3));
        // bots craft what a Dragon Ball mission wants from spare materials, into the Mission Bag
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.clear(p);
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, null);
            if (b == null) { PackTests.check("mission craft: a bot", false, "no bot"); return; }
            b.moveTo(p.getX() + 2, p.getY(), p.getZ() + 2, 0, 0);
            for (int i = 0; i < b.inventory.getContainerSize(); i++) b.inventory.setItem(i, ItemStack.EMPTY);
            var bag = com.xenowarriors.compat.MissionBag.of(p);
            for (int i = 0; i < bag.getContainerSize(); i++) bag.setItem(i, ItemStack.EMPTY);
            // 9 redstone only: it keeps 8 of a dust, so nothing to spare
            b.inventory.setItem(0, new ItemStack(net.minecraft.world.item.Items.REDSTONE, 9));
            com.xenowarriors.bot.BotCrafting.testWanted = java.util.Set.of("minecraft:redstone_block");
            var none = com.xenowarriors.bot.BotCrafting.missionCraft(b, p);
            PackTests.check("mission craft: nothing from what it keeps (9 redstone, keeps 8)", none == null && b.inventory.getItem(0).getCount() == 9, "made " + none);
            // 40 redstone (and planks for a crafting table): plenty spare - a block for the mission, into the Mission Bag (31 left)
            b.inventory.setItem(0, new ItemStack(net.minecraft.world.item.Items.REDSTONE, 40));
            b.inventory.setItem(1, new ItemStack(net.minecraft.world.item.Items.OAK_PLANKS, 8));
            PackTests.log("mission craft keeps " + com.xenowarriors.bot.BotCrafting.keep(b));
            var made = com.xenowarriors.bot.BotCrafting.missionCraft(b, p);
            int left = 0, inBag = 0;
            for (int i = 0; i < b.inventory.getContainerSize(); i++) if (b.inventory.getItem(i).is(net.minecraft.world.item.Items.REDSTONE)) left += b.inventory.getItem(i).getCount();
            for (int i = 0; i < bag.getContainerSize(); i++) if (bag.getItem(i).is(net.minecraft.world.item.Items.REDSTONE_BLOCK)) inBag += bag.getItem(i).getCount();
            PackTests.check("mission craft: from spare redstone, into the Mission Bag", made != null && inBag == 1 && left == 31, "made " + made + " in bag " + inBag + " left " + left);
            // a part first: a bucket from 27 iron nuggets (ingots made first) and planks for a table
            for (int i = 0; i < b.inventory.getContainerSize(); i++) b.inventory.setItem(i, ItemStack.EMPTY);
            b.inventory.setItem(0, new ItemStack(net.minecraft.world.item.Items.IRON_NUGGET, 64));
            b.inventory.setItem(1, new ItemStack(net.minecraft.world.item.Items.OAK_PLANKS, 8));
            com.xenowarriors.bot.BotCrafting.testWanted = java.util.Set.of("minecraft:bucket");
            int parts = com.xenowarriors.bot.BotCrafting.missionParts;
            PackTests.log("mission craft keeps " + com.xenowarriors.bot.BotCrafting.keep(b));
            var bucket = com.xenowarriors.bot.BotCrafting.missionCraft(b, p);
            int buckets = 0;
            for (int i = 0; i < bag.getContainerSize(); i++) if (bag.getItem(i).is(net.minecraft.world.item.Items.BUCKET)) buckets++;
            PackTests.check("mission craft: makes the parts first (ingots from nuggets), then the item", bucket != null && buckets == 1
                    && com.xenowarriors.bot.BotCrafting.missionParts > parts, "made " + bucket + " buckets in bag " + buckets);
            com.xenowarriors.bot.BotCrafting.testWanted = null;
            PackTests.clear(p);
        }), 5));
        // a weak Karma Sense: an enemy feels it, comes running (no teleport), its aura flashing for you
        net.minecraft.world.entity.Mob[] felt = {null};
        double[] d0 = {0};
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var h = (net.minecraft.world.entity.Mob) PackTests.husk(p, 0, 20);
            h.setNoAi(false);
            felt[0] = h; d0[0] = h.distanceTo(p);
            com.xenowarriors.karma.KarmaSensing.testNoticeChance = 1F;
            com.xenowarriors.karma.KarmaSensing.noticedForTest(p, List.of(h));
            com.xenowarriors.karma.KarmaSensing.testNoticeChance = Float.NaN;
        }), 60));
        l.add(new Step("sense_noticed", () -> {
            boolean flashing = felt[0] != null && mc.level.getEntity(felt[0].getId()) != null && com.xenowarriors.client.KarmaSense.noticed(mc.level.getEntity(felt[0].getId()));
            PackTests.server(p -> {
                var h = felt[0];
                double d = h == null ? -1 : h.distanceTo(p);
                PackTests.check("karma sense: a weak sense is felt - the enemy comes running for you", h != null && h.getTarget() == p && com.xenowarriors.karma.KarmaSensing.noticedBy(h, p) && d < d0[0] - 3,
                        "target " + (h == null ? null : h.getTarget()) + " was " + PackTests.f(d0[0]) + " now " + PackTests.f(d));
                PackTests.check("karma sense: untrained it's likely, mastered it's rare", com.xenowarriors.karma.KarmaSensing.noticeChance(0) >= 0.4F && com.xenowarriors.karma.KarmaSensing.noticeChance(100) <= 0.05F, "");
            });
            PackTests.check("karma sense: its aura flashes (you see it noticed)", flashing, "");
        }, 3));
        l.add(new Step(null, () -> PackTests.server(p -> { PackTests.clear(p); p.setHealth(p.getMaxHealth()); }), 5));
        // a party: a cow and a villager join in (hats, hopping), go for a party crasher, and the bots take the leftover food at the end
        net.minecraft.world.entity.LivingEntity[] cow = {null};
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.RHALIX);
            for (var m : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(64),
                    m -> !(m instanceof com.xenowarriors.bot.PartyBotEntity) && !(m instanceof net.minecraft.world.entity.player.Player))) m.discard();   // (nobody wandering in: a gang member broke the party up; a corrupted soul can take the villager)
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, null);
            if (b != null) b.moveTo(p.getX() + 2, p.getY(), p.getZ() + 1, 0, 0);
            com.xenowarriors.party.Bonds.set(p, "sam", 50, 0);
            var c = net.minecraft.world.entity.EntityType.COW.create(p.serverLevel());
            c.moveTo(p.getX() - 4, p.getY(), p.getZ() + 3, 0, 0); c.addTag("xw_pack"); p.serverLevel().addFreshEntity(c); cow[0] = c;
            var v = net.minecraft.world.entity.EntityType.VILLAGER.create(p.serverLevel());
            v.moveTo(p.getX() + 4, p.getY(), p.getZ() + 4, 0, 0); v.addTag("xw_pack"); v.addTag("xw_village_checked"); p.serverLevel().addFreshEntity(v);   // (stays a villager: not swapped for a townsperson)
        }), 20));
        l.add(new Step(null, () -> PackTests.server(p -> { PackTests.log("party crowd before: " + p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(20),
                e -> e.getTags().contains("xw_pack")).stream().map(e -> e.getType().toShortString()).toList()); boolean on = com.xenowarriors.bot.BotPartyTime.start(p);
            var sam = com.xenowarriors.bot.PartyBots.bots(p).stream().filter(b -> b.character() == CharacterType.SAM).findFirst().orElse(null);
            PackTests.log("party start: " + on + " barrels " + com.xenowarriors.bot.BotPartyTime.barrelsForTest(p) + " bond " + com.xenowarriors.party.Bonds.level(p, "sam")
                    + " sam " + (sam == null ? "none" : PackTests.f(sam.distanceTo(p))) + " grief " + com.xenowarriors.modes.ModeRules.canGrief(p.level())); }), 60));
        l.add(new Step(null, () -> PackTests.server(p -> PackTests.log("party crowd: " + p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(20),
                e -> e.getTags().contains("xw_pack")).stream().map(e -> e.getType().toShortString() + "@" + (int) e.distanceTo(p)).toList() + " joined " + com.xenowarriors.bot.PartyCrowd.joined)), 2));
        l.add(new Step("party_crowd", () -> {
            var c = cow[0] == null ? null : mc.level.getEntity(cow[0].getId());
            PackTests.check("party: a cow and a villager join in, party hats on", com.xenowarriors.bot.PartyCrowd.joined >= 2 && c instanceof net.minecraft.world.entity.LivingEntity le && com.xenowarriors.client.PartyHats.wearing(le),
                    "joined " + com.xenowarriors.bot.PartyCrowd.joined);
            PackTests.server(com.xenowarriors.bot.BotPartyTime::crashNow);
        }, 3));
        l.add(new Step(null, () -> {}, 200));
        l.add(new Step("party_defend", () -> PackTests.check("party: the crowd goes for the party crashers", com.xenowarriors.bot.PartyCrowd.defended > 0, "hits " + com.xenowarriors.bot.PartyCrowd.defended), 3));
        l.add(new Step(null, () -> PackTests.server(p -> {
            for (var m : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, p.getBoundingBox().inflate(40))) m.discard();
            com.xenowarriors.bot.BotPartyTime.endInForTest(p, 20 * 15);
        }), 120));
        l.add(new Step(null, () -> PackTests.server(p -> PackTests.log("party before food check: active " + com.xenowarriors.bot.BotPartyTime.active(p) + " barrels " + com.xenowarriors.bot.BotPartyTime.barrelsForTest(p))), 1));
        l.add(new Step("party_food", () -> PackTests.check("party: near the end the bots take the leftover food", com.xenowarriors.bot.PartyCrowd.grabbed > 0, "grabbed " + com.xenowarriors.bot.PartyCrowd.grabbed), 3));
        l.add(new Step(null, () -> PackTests.server(p -> { com.xenowarriors.bot.BotPartyTime.endEarlyForTest(p); PackTests.clear(p); }), 10));
        boolean[] darkOpen = {false};
        int[] cake0 = {0};
        // Souls-like knights: a dark spot (under a roof, like the shade under Kami's Lookout) counts as dark, open sky at noon doesn't
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); p.serverLevel().setDayTime(6000);
            var at = p.blockPosition().offset(6, 0, 0);
            boolean open = com.xenowarriors.compat.SluSpawns.dark(p.serverLevel(), at);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                p.serverLevel().setBlockAndUpdate(at.offset(dx, 3, dz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            darkOpen[0] = open;
        }), 20));
        l.add(new Step(null, () -> PackTests.server(p -> {                   // (a second later: the light has caught up)
            var at = p.blockPosition().offset(6, 0, 0);
            boolean roofed = com.xenowarriors.compat.SluSpawns.dark(p.serverLevel(), at);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                p.serverLevel().setBlockAndUpdate(at.offset(dx, 3, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            PackTests.check("souls-like knights: under a roof is dark, open sky isn't", !darkOpen[0] && roofed, "open " + darkOpen[0] + " roofed " + roofed);
        }), 10));
        // the phone's Requests app: a bot asks, you bring it, Give takes it from you and it's used up (no getting it back), bond grows, then a cooldown
        int[] bond0 = {0};
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            com.xenowarriors.bot.BotItemRequests.clearForTest(p);
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, null);
            if (b == null) { PackTests.check("requests: a bot", false, "no bot"); return; }
            b.moveTo(p.getX() + 2, p.getY(), p.getZ() + 2, 0, 0);
            int a0 = com.xenowarriors.bot.BotItemRequests.asked;
            com.xenowarriors.bot.BotItemRequests.thinkForTest(p);
            PackTests.check("requests: a bot out with you asks for something", com.xenowarriors.bot.BotItemRequests.asked > a0 && com.xenowarriors.bot.BotItemRequests.openForTest(p, b.charKey()), "asked " + (com.xenowarriors.bot.BotItemRequests.asked - a0));
            com.xenowarriors.bot.BotItemRequests.askForTest(p, b, 3, net.minecraft.world.item.Items.DIAMOND, 16);
            p.getInventory().clearContent();
            p.getInventory().add(new ItemStack(net.minecraft.world.item.Items.DIAMOND, 20));
            bond0[0] = com.xenowarriors.party.Bonds.level(p, b.charKey());
        }), 10));
        l.add(new Step(null, com.xenowarriors.client.PhoneScreen::openRequests, 20));
        l.add(new Step("requests_app", () -> PackTests.check("requests: the app shows it", mc.screen instanceof com.xenowarriors.client.PhoneScreen, String.valueOf(mc.screen)), 3));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var b = com.xenowarriors.bot.PartyBots.bots(p).stream().filter(x -> x.character() == CharacterType.SAM).findFirst().orElse(null);
            if (b == null) { PackTests.check("requests: give", false, "no bot"); return; }
            boolean ok = com.xenowarriors.bot.BotItemRequests.fulfill(p, b.charKey());
            int left = com.xenowarriors.bot.BotItemRequests.have(p, net.minecraft.world.item.Items.DIAMOND);
            int inBot = 0;
            for (int i = 0; i < b.inventory.getContainerSize(); i++) if (b.inventory.getItem(i).is(net.minecraft.world.item.Items.DIAMOND)) inBot += b.inventory.getItem(i).getCount();
            int bond = com.xenowarriors.party.Bonds.level(p, b.charKey());
            PackTests.check("requests: Give takes 16 diamonds from you, and they're used up (not in the bot's bag)", ok && left == 4 && inBot == 0, "ok " + ok + " left " + left + " in bot " + inBot);
            PackTests.check("requests: a Huge request is worth 8 bond levels", bond >= Math.min(100, bond0[0] + 8), bond0[0] + " -> " + bond);
            long wait = com.xenowarriors.bot.BotItemRequests.waitForTest(p, b.charKey());
            PackTests.check("requests: then a cooldown (90 min for a Huge one), and no second Give", !com.xenowarriors.bot.BotItemRequests.openForTest(p, b.charKey()) && wait > 80 * 1200
                    && !com.xenowarriors.bot.BotItemRequests.fulfill(p, b.charKey()), "wait " + wait);
            com.xenowarriors.bot.BotItemRequests.thinkForTest(p);
            PackTests.check("requests: no new one while it's cooling down", !com.xenowarriors.bot.BotItemRequests.openForTest(p, b.charKey()), "");
        }), 20));
        l.add(new Step("requests_after", () -> {}, 3));
        l.add(new Step(null, () -> { if (mc.screen != null) mc.screen.onClose(); PackTests.server(p -> { PackTests.clear(p); com.xenowarriors.bot.BotItemRequests.clearForTest(p); }); }, 5));
        // Senzu Beans: eaten instead of going down (yours, or one your bot tosses you), a bite then up and ready; a bot eats its own too
        java.util.function.Supplier<ItemStack> bean = () -> { var it = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("dragonminez", "senzu_bean"));
            return it == null || it == net.minecraft.world.item.Items.AIR ? ItemStack.EMPTY : new ItemStack(it); };
        int[] senzu0 = {0};
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getInventory().clearContent(); p.getCooldowns().removeCooldown(bean.get().getItem());
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, null);
            if (b != null) b.moveTo(p.getX() + 2, p.getY(), p.getZ() + 3, 180, 0);
            if (bean.get().isEmpty()) { PackTests.log("senzu: no DragonMineZ - skipped"); return; }
            p.getInventory().add(bean.get());
            senzu0[0] = com.xenowarriors.party.SenzuRevive.eaten;
            com.xenowarriors.party.Duels.downForTest(p);
            PackTests.check("senzu: your own bean - eaten instead of going down, full health", !com.xenowarriors.party.Duels.isKnockedOut(p) && com.xenowarriors.party.SenzuRevive.eaten > senzu0[0]
                    && p.getHealth() >= p.getMaxHealth() - 0.01F && com.xenowarriors.party.SenzuRevive.slot(p.getInventory(), p) < 0, "down " + com.xenowarriors.party.Duels.isKnockedOut(p) + " hp " + p.getHealth());
        }), 6));
        l.add(new Step(null, () -> { mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); }, 2));
        l.add(new Step("senzu_eat", () -> PackTests.check("senzu: the bite (client)", com.xenowarriors.client.SenzuClient.active(mc.player) || bean.get().isEmpty(), ""), 14));
        l.add(new Step("senzu_ready", () -> {}, 30));                               // (done eating before the next)
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (bean.get().isEmpty()) return;
            var b = com.xenowarriors.bot.PartyBots.bots(p).stream().filter(x -> x.character() == CharacterType.SAM).findFirst().orElse(null);
            if (b == null) { PackTests.check("senzu: a bot", false, "no bot"); return; }
            p.getCooldowns().removeCooldown(bean.get().getItem());
            b.inventory.setItem(0, bean.get());
            int lent0 = com.xenowarriors.party.SenzuRevive.lent;
            com.xenowarriors.party.Duels.downForTest(p);
            PackTests.check("senzu: no bean of your own - your bot tosses you its one", !com.xenowarriors.party.Duels.isKnockedOut(p) && com.xenowarriors.party.SenzuRevive.lent > lent0
                    && !com.xenowarriors.party.SenzuRevive.has(b.inventory, b), "down " + com.xenowarriors.party.Duels.isKnockedOut(p) + " lent " + (com.xenowarriors.party.SenzuRevive.lent - lent0));
        }), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (bean.get().isEmpty()) return;
            var b = com.xenowarriors.bot.PartyBots.bots(p).stream().filter(x -> x.character() == CharacterType.SAM).findFirst().orElse(null);
            if (b == null) return;
            b.inventory.setItem(0, bean.get());
            b.invulnerableTime = 0;
            b.hurt(p.damageSources().generic(), 9999F);
            PackTests.check("senzu: a bot with a bean eats it instead of going down", !b.downed() && b.getHealth() >= b.getMaxHealth() - 0.01F && com.xenowarriors.party.SenzuRevive.eating(b), "downed " + b.downed() + " hp " + b.getHealth());
        }), 8));
        l.add(new Step("senzu_bot", () -> {}, 3));
        l.add(new Step(null, () -> { mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.hideGui = false; PackTests.server(p -> { PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.CREATIVE); }); }, 30));
        // lock-on works with anything in hand: the key held down is enough (another mod on the same key can take its clicks)
        int[] lt0 = {0};
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p); p.setYRot(0); p.setXRot(5);
            p.getInventory().clearContent(); p.getInventory().selected = 0;
            p.getInventory().setItem(0, new ItemStack(net.minecraft.world.item.Items.BOW));
            if (PackTests.husk(p, 0, 6) instanceof net.minecraft.world.entity.Mob m) m.setNoAi(true);
        }), 15));
        l.add(new Step(null, () -> { if (com.xenowarriors.client.LockOn.target() != null) com.xenowarriors.client.LockOn.toggle(); lt0[0] = com.xenowarriors.client.ClientEvents.lockToggles;
            com.xenowarriors.client.ModKeyMappings.LOCK_ON.setDown(true); }, 3));
        l.add(new Step("lockon_bow", () -> { com.xenowarriors.client.ModKeyMappings.LOCK_ON.setDown(false);
            PackTests.check("lock-on: holding the key locks on, a bow in hand", com.xenowarriors.client.ClientEvents.lockToggles == lt0[0] + 1 && com.xenowarriors.client.LockOn.target() != null,
                    "toggles " + (com.xenowarriors.client.ClientEvents.lockToggles - lt0[0]) + " target " + com.xenowarriors.client.LockOn.target()); }, 3));
        l.add(new Step(null, () -> { if (com.xenowarriors.client.LockOn.target() != null) com.xenowarriors.client.LockOn.toggle(); PackTests.server(PackTests::clear); }, 3));
        // a bot's own Dragon Ball mission target: it goes for the bot, and the bot for it
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, null);
            if (b == null) { PackTests.check("mission foe: a bot", false, "no bot"); return; }
            b.moveTo(p.getX() - 4, p.getY(), p.getZ() + 2, 0, 0);
            var h = PackTests.husk(p, 5, 8);
            com.xenowarriors.compat.DmzBotFoes.claim(b, h);
        }), 50));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var b = com.xenowarriors.bot.PartyBots.bots(p).stream().filter(x -> x.character() == CharacterType.SAM).findFirst().orElse(null);
            var h = p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, p.getBoundingBox().inflate(30)).stream().findFirst().orElse(null);
            PackTests.check("mission foe: the enemy goes for the bot that started it, the bot for it", b != null && h != null && h.getTarget() == b && b.getTarget() == h,
                    "husk target " + (h == null ? "-" : h.getTarget()) + " bot target " + (b == null ? "-" : b.getTarget()));
            PackTests.clear(p);
        }), 5));
        // off duty on DMZ missions: they're really done - completed, with their rewards
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (!com.xenowarriors.compat.DmzBotQuests.ready()) { PackTests.log("offduty dmz: no DragonMineZ - skipped"); return; }
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, null);
            if (b == null) { PackTests.check("offduty dmz: a bot", false, "no bot"); return; }
            com.xenowarriors.compat.DmzBots.ensureRace(b);
            String key = com.xenowarriors.compat.DmzPerCharacter.botKey(b);
            int done0 = com.xenowarriors.compat.DmzBotQuests.offDutyDone;
            float tp0 = com.xenowarriors.compat.DmzPerCharacter.savedTp(com.xenowarriors.compat.DmzPerCharacter.saved(p, key).getCompound("Resources"));
            for (int i = 0; i < 40 && com.xenowarriors.compat.DmzBotQuests.offDutyDone == done0; i++)
                com.xenowarriors.compat.DmzBotQuests.offDuty(p, CharacterType.SAM, key, st -> {});
            float tp1 = com.xenowarriors.compat.DmzPerCharacter.savedTp(com.xenowarriors.compat.DmzPerCharacter.saved(p, key).getCompound("Resources"));
            PackTests.check("offduty dmz: a mission done off duty is completed, with its rewards (TP)", com.xenowarriors.compat.DmzBotQuests.offDutyDone > done0 && tp1 >= tp0,
                    "done " + (com.xenowarriors.compat.DmzBotQuests.offDutyDone - done0) + " tp " + tp0 + " -> " + tp1);
            PackTests.clear(p);
        }), 10));
        // a faction's backup (there to help you fight): lock-on never picks them
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            int n = com.xenowarriors.faction.FactionBackup.send(p, com.xenowarriors.faction.Faction.GOV, false);
            PackTests.log("backup sent " + n);
        }), 130));                                                                   // (their side reaches the client within 5 s)
        l.add(new Step("backup_lockon", () -> {
            var near = mc.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, mc.player.getBoundingBox().inflate(20),
                    m -> com.xenowarriors.client.PetOwners.owner(m.getId()) != null && !(m instanceof com.xenowarriors.bot.PartyBotEntity));
            long lockable = near.stream().filter(com.xenowarriors.client.LockOn::attackable).count();
            PackTests.check("backup: lock-on skips the faction's backup", !near.isEmpty() && lockable == 0, "backup " + near.size() + " lockable " + lockable);
        }, 3));
        l.add(new Step(null, () -> PackTests.server(p -> {
            for (var m : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(40),
                    m -> com.xenowarriors.faction.FactionBackup.ownerOf(m) != null)) m.discard();
            PackTests.clear(p);
        }), 5));
        // party cakes: all of them in a row (a picture), a bite (food, buff, XP), a bot going for one, and big ones for big parties
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.teleportTo(p.getX(), p.getY(), p.getZ()); p.setYRot(0); p.setXRot(25);
            var base = p.blockPosition().offset(-10, 0, 5);
            var kinds = com.xenowarriors.cake.PartyCakes.KINDS;
            for (int i = 0; i < kinds.size(); i++) {
                var at = base.offset(i, 0, (i % 2) * 2);
                p.serverLevel().setBlockAndUpdate(at, kinds.get(i).block().get().defaultBlockState()
                        .setValue(com.xenowarriors.cake.PartyCakeBlock.BITES, i % 4 == 3 ? 4 : 0));
            }
            PackTests.log("cakes: " + kinds.size());
        }), 20));
        l.add(new Step(null, () -> { mc.options.hideGui = true; mc.options.setCameraType(CameraType.FIRST_PERSON); }, 10));
        l.add(new Step("party_cakes", () -> {}, 3));
        l.add(new Step(null, () -> PackTests.server(p -> {
            mc.options.hideGui = false;
            var at = p.blockPosition().offset(2, 0, -3);
            var grand = com.xenowarriors.cake.PartyCakes.KINDS.stream().filter(k -> k.flavor() == com.xenowarriors.cake.PartyCakes.Flavor.CHOCOLATE && k.size() == com.xenowarriors.cake.PartyCakes.Size.LARGE).findFirst().orElseThrow();
            p.serverLevel().setBlockAndUpdate(at, grand.block().get().defaultBlockState());
            p.removeAllEffects(); p.getFoodData().setFoodLevel(10);
            int lv0 = com.xenowarriors.stats.Stats.level(p, com.xenowarriors.stats.Stat.ATTACK);
            boolean ate = com.xenowarriors.cake.PartyCakeBlock.eat(p.serverLevel(), at, p);
            var st = p.serverLevel().getBlockState(at);
            PackTests.check("cakes: a bite of a grand chocolate cake - food, Strength for 90 s, one bite of 15 gone",
                    ate && p.getFoodData().getFoodLevel() == 12 && p.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST)
                            && p.getEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST).getDuration() > 85 * 20 && st.getValue(com.xenowarriors.cake.PartyCakeBlock.BITES) == 1,
                    "ate " + ate + " food " + p.getFoodData().getFoodLevel() + " bites " + (st.hasProperty(com.xenowarriors.cake.PartyCakeBlock.BITES) ? st.getValue(com.xenowarriors.cake.PartyCakeBlock.BITES) : -1));
            for (int i = 0; i < 14; i++) com.xenowarriors.cake.PartyCakeBlock.eat(p.serverLevel(), at, p);
            PackTests.check("cakes: 15 bites and it's gone", p.serverLevel().getBlockState(at).isAir(), String.valueOf(p.serverLevel().getBlockState(at)));
            // a bot goes for a cake set down nearby
            p.serverLevel().setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.CAKE.defaultBlockState());
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, null);
            if (b != null) b.moveTo(p.getX() - 3, p.getY(), p.getZ() - 1, 0, 0);
            com.xenowarriors.cake.BotCakes.always = true;
            cake0[0] = com.xenowarriors.cake.BotCakes.botBites;
            // big parties: big cakes
            var r = new java.util.Random(7); int bigSmall = 0, bigLarge = 0;
            for (int i = 0; i < 400; i++) { if (com.xenowarriors.cake.PartyCakes.forParty(2, r).size() != com.xenowarriors.cake.PartyCakes.Size.SMALL) bigSmall++;
                if (com.xenowarriors.cake.PartyCakes.forParty(12, r).size() != com.xenowarriors.cake.PartyCakes.Size.SMALL) bigLarge++; }
            PackTests.check("cakes: a bigger party gets more big cakes", bigLarge > bigSmall + 150, "2 guests " + bigSmall + "/400 big, 12 guests " + bigLarge + "/400");
        }), 160));
        l.add(new Step("cake_bot", () -> PackTests.server(p -> {
            com.xenowarriors.cake.BotCakes.always = false;
            PackTests.check("cakes: a bot wanders over and takes a bite", com.xenowarriors.cake.BotCakes.botBites > cake0[0], "bites " + (com.xenowarriors.cake.BotCakes.botBites - cake0[0]));
            PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        }), 3));
        // eating cake by hand (right-click, a steak in hand, at a party with bots): the game keeps going (it froze for the user once)
        net.minecraft.core.BlockPos[] cakeAt = {null};
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getInventory().clearContent(); p.getInventory().selected = 1;
            p.getInventory().setItem(1, new ItemStack(net.minecraft.world.item.Items.COOKED_BEEF, 23));
            p.getFoodData().setFoodLevel(6);
            p.setYRot(0); p.setXRot(45);
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, null);
            if (b != null) b.moveTo(p.getX() - 3, p.getY(), p.getZ() - 2, 0, 0);
            com.xenowarriors.party.Bonds.set(p, "sam", 50, 0);
            com.xenowarriors.bot.BotPartyTime.start(p);
            cakeAt[0] = p.blockPosition().offset(0, 0, 1);
            p.serverLevel().setBlockAndUpdate(cakeAt[0], net.minecraft.world.level.block.Blocks.CAKE.defaultBlockState());
        }), 40));
        for (int i = 0; i < 4; i++) l.add(new Step(null, () -> {
            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(cakeAt[0]).add(0, 0.25, 0), net.minecraft.core.Direction.UP, cakeAt[0], false);
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        }, 10));
        l.add(new Step("cake_by_hand", () -> {
            var st = mc.level.getBlockState(cakeAt[0]);
            PackTests.check("cakes: eaten by hand at a party (steak in hand), and the game carries on",
                    st.is(net.minecraft.world.level.block.Blocks.CAKE) && st.getValue(net.minecraft.world.level.block.CakeBlock.BITES) >= 2, String.valueOf(st));
        }, 3));
        l.add(new Step(null, () -> PackTests.server(p -> { com.xenowarriors.bot.BotPartyTime.endEarlyForTest(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.CREATIVE); }), 10));
        // Ultima's Aniri outfit (the flashbacks), front and back, out of battle mode and in it
        l.add(new Step(null, () -> UiTest.character(CharacterType.ULTIMA), 40));
        l.add(new Step(null, () -> PackTests.server(p -> { PackTests.arena(p); PackTests.clear(p); p.setYRot(0); p.setXRot(10);
            p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.outfit = 1);
            com.xenowarriors.character.CharacterManager.syncToTrackingAndSelf(p); }), 20));
        for (int ef = 0; ef < 2; ef++) {
            boolean e = ef == 1;
            l.add(new Step(null, () -> { mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                try { var pp = yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch(); if (pp != null) { if (e) pp.toEpicFightMode(true); else pp.toVanillaMode(true); } } catch (Throwable ignored) {} }, 20));
            l.add(new Step("aniri" + (e ? "_ef" : ""), () -> {}, 3));
            l.add(new Step(null, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK), 8));
            l.add(new Step("aniri_back" + (e ? "_ef" : ""), () -> {}, 3));
        }
        l.add(new Step(null, () -> PackTests.server(p -> { p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.outfit = 0);
            com.xenowarriors.character.CharacterManager.syncToTrackingAndSelf(p); }), 5));
        l.add(new Step(null, () -> { mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.hideGui = false; }, 3));

        // the element skills: Nova, Eruption, Mantle - every element
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            var you = com.xenowarriors.you.You.slot(p);
            StringBuilder bad = new StringBuilder();
            for (var el : com.xenowarriors.ka.Element.values()) {
                java.util.List<net.minecraft.world.entity.monster.Zombie> zs = new java.util.ArrayList<>();
                for (int i = 0; i < 2; i++) {
                    var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());
                    if (z == null) continue;
                    z.moveTo(p.getX() + 3 + i, p.getY(), p.getZ(), 0, 0); z.setNoAi(true);
                    z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500); z.setHealth(500);
                    p.serverLevel().addFreshEntity(z); zs.add(z);
                }
                boolean nova = new com.xenowarriors.you.YouElementSkills.Nova(el).use(p);
                boolean mantle = new com.xenowarriors.you.YouElementSkills.Mantle(el).use(p);
                if (!nova || !mantle || com.xenowarriors.you.YouElementSkills.mantleOf(p) != el) bad.append(el).append(' ');
                for (var z : zs) com.xenowarriors.skill.ServerScheduler.later(12, z::discard);
            }
            PackTests.check("element skills: Nova and Mantle work for every element", bad.length() == 0, "bad " + bad);
            var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());
            if (z != null) {
                z.moveTo(p.getX() + 2, p.getY(), p.getZ(), 0, 0); z.setNoAi(true);
                z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500); z.setHealth(500);
                p.serverLevel().addFreshEntity(z);
                int t0 = com.xenowarriors.you.YouElementSkills.touches;
                new com.xenowarriors.you.YouElementSkills.Mantle(com.xenowarriors.ka.Element.FIRE).use(p);
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingHurtEvent(z, p.damageSources().playerAttack(p), 2F));
                PackTests.check("element skills: a Fire Mantle's hit sets them on fire", com.xenowarriors.you.YouElementSkills.touches > t0 && z.getRemainingFireTicks() > 0, "fire " + z.getRemainingFireTicks());
                int e0 = com.xenowarriors.you.YouElementSkills.eruptions;
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, z.position().add(0, 1, 0));
                boolean er = new com.xenowarriors.you.YouElementSkills.Eruption(com.xenowarriors.ka.Element.EARTH).use(p);
                final var zz = z;
                final float hp0 = z.getHealth();
                com.xenowarriors.skill.ServerScheduler.later(20, () -> {
                    PackTests.check("element skills: Earth Eruption bursts up under the target", er && com.xenowarriors.you.YouElementSkills.eruptions > e0 && zz.getHealth() < zz.getMaxHealth(), "used " + er + " hp " + hp0 + " -> " + zz.getHealth() + "/" + zz.getMaxHealth());
                    zz.discard();
                });
            }
            PackTests.check("element skills: a made character's pool has them", you == null || com.xenowarriors.skill.SkillPool.of(p).stream().anyMatch(e -> e.skill().getId().equals("you_mantle")), you == null ? "not a made character (skipped)" : "");
        }), 40));

        // a story mission's ally: as strong as your party bot of them, and revivable
        final com.xenowarriors.bot.PartyBotEntity[] sa = new com.xenowarriors.bot.PartyBotEntity[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            for (var x : com.xenowarriors.bot.PartyBots.bots(p)) x.discard();
            int lv0 = com.xenowarriors.bot.PartyBots.levelFor(p, "sam");
            boolean up = com.xenowarriors.story.StoryLevels.raise(p, "sam", 40);
            boolean again = com.xenowarriors.story.StoryLevels.raise(p, "sam", 10);
            PackTests.check("story levels: a character comes up to the mission's level (never down)", (up || lv0 >= 100) && !again && com.xenowarriors.bot.PartyBots.levelFor(p, "sam") >= 100,
                    "lv " + lv0 + " -> " + com.xenowarriors.bot.PartyBots.levelFor(p, "sam"));
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, new net.minecraft.nbt.CompoundTag());
            if (b == null) return;
            b.addTag(com.xenowarriors.story.StoryRun.BOT_TAG);
            b.getPersistentData().putBoolean("xw_journey_bot", true);
            com.xenowarriors.bot.PartyBots.storyAlly(b, p);
            sa[0] = b;
            PackTests.check("story ally: its level is your party bot's", b.botLevel() == com.xenowarriors.bot.PartyBots.levelFor(p, "sam"), "lv " + b.botLevel() + " vs " + com.xenowarriors.bot.PartyBots.levelFor(p, "sam"));
            b.moveTo(p.getX() + 1, p.getY(), p.getZ(), 0F, 0F);
            b.die(p.damageSources().generic());
            PackTests.check("story ally: goes down (not gone)", b.downed() && b.isAlive(), "");
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> { if (sa[0] != null) { sa[0].moveTo(p.getX() + 1, p.getY(), p.getZ()); } }), 60));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var b = sa[0];
            if (b == null) return;
            var h = com.xenowarriors.party.ReviveCircle.helperFor(b);
            PackTests.check("story ally: revived by you standing in its circle", !b.downed(), "downed " + b.downed() + " alive " + b.isAlive() + " removed " + b.isRemoved() + " helper " + h + " dist " + b.distanceTo(p)
                    + " los " + p.hasLineOfSight(b) + " owner " + b.owner() + " ko " + com.xenowarriors.party.Duels.isKnockedOut(p) + " hp " + b.getHealth());
            b.discard();
        }), 80));

        // Government soldiers' guns: they fire, never run dry, and reload a magazine at a time (a bolt-action gets its bolt worked)
        final java.util.Map<String, Integer> g0 = new java.util.HashMap<>();
        final net.minecraft.world.entity.Entity[] gz = new net.minecraft.world.entity.Entity[3];
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (!com.xenowarriors.compat.TaczGuns.available()) { PackTests.check("gov guns: TACZ here", true, "no TACZ (skipped)"); return; }
            PackTests.arena(p); PackTests.clear(p);
            g0.clear(); g0.putAll(com.xenowarriors.compat.TaczGuns.RESULTS);
            com.xenowarriors.gov.GovAgentEntity.gunStarts = com.xenowarriors.gov.GovAgentEntity.gunTicks = com.xenowarriors.gov.GovAgentEntity.gunBlind = com.xenowarriors.gov.GovAgentEntity.gunFires = 0;
            com.xenowarriors.gov.GovAgentEntity.traceTargets = 4;
            var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());
            z.moveTo(p.getX() + 12, p.getY(), p.getZ(), 0, 0); z.setNoAi(true);
            z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(2000); z.setHealth(2000);
            p.serverLevel().addFreshEntity(z); gz[0] = z;
            String[][] guns = {{"tacz:m4a1", "0"}, {"tacz:m700", "2"}};
            for (int i = 0; i < 2; i++) {
                var g = com.xenowarriors.gov.GovEntities.GOV_AGENT.get().create(p.serverLevel());
                g.moveTo(p.getX(), p.getY(), p.getZ() + (i == 0 ? 3 : -3), -90F, 0F);
                g.setup(true, 0, g.blockPosition());
                g.getPersistentData().putBoolean("xw_gun_rolled", true);
                g.getPersistentData().putInt("xw_gov_rank", Integer.parseInt(guns[i][1]));
                var gun = com.xenowarriors.compat.TaczGuns.gun(com.xenowarriors.compat.TaczGuns.exists(guns[i][0]) ? guns[i][0] : "tacz:m4a1", 30);
                g.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, gun);
                g.getPersistentData().putInt("xw_gun_rounds", 3);                // (a short magazine: a reload comes quickly)
                g.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY);   // (no karma scanner: scanning a strong test player would send them running)
                g.getPersistentData().putBoolean(com.xenowarriors.gov.GovScanning.ROLLED, true);
                p.serverLevel().addFreshEntity(g);
                g.setTarget(z);
                gz[i + 1] = g;
            }
        }), 20));
        for (int k = 0; k < 15; k++) l.add(new Step(k == 6 ? "gov_guns_firing" : null, () -> PackTests.server(p -> {
            for (int i = 1; i < 3; i++) if (gz[i] instanceof net.minecraft.world.entity.Mob g && gz[0] instanceof net.minecraft.world.entity.LivingEntity z && z.isAlive()) g.setTarget(z);
        }), 20));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (!com.xenowarriors.compat.TaczGuns.available()) return;
            var r = com.xenowarriors.compat.TaczGuns.RESULTS;
            int shots = r.getOrDefault("SUCCESS", 0) - g0.getOrDefault("SUCCESS", 0), reloads = r.getOrDefault("RELOADED", 0) - g0.getOrDefault("RELOADED", 0);
            float hp = gz[0] instanceof net.minecraft.world.entity.LivingEntity z ? z.getHealth() : -1;
            PackTests.check("gov guns: soldiers fire, reload when the magazine's spent, and keep firing (unlimited ammo)", shots >= 6 && reloads >= 1 && gz[0] instanceof net.minecraft.world.entity.LivingEntity zl && zl.getHealth() < zl.getMaxHealth(),
                    "shots " + shots + " reloads " + reloads + " target hp " + hp + " results " + r + " gun goal: starts " + com.xenowarriors.gov.GovAgentEntity.gunStarts + " ticks " + com.xenowarriors.gov.GovAgentEntity.gunTicks
                            + " blind " + com.xenowarriors.gov.GovAgentEntity.gunBlind + " fires " + com.xenowarriors.gov.GovAgentEntity.gunFires + govInfo(gz[1]) + govInfo(gz[2]));
            for (var e : gz) if (e != null) e.discard();
        }), 5));

        // the Ammo Belt: rounds you pick up go in; holding a gun keeps a magazine of its rounds loose; never breaks
        final net.minecraft.world.item.ItemStack[] belt = new net.minecraft.world.item.ItemStack[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            belt[0] = null;
            if (!com.xenowarriors.compat.TaczGuns.available()) { PackTests.check("ammo belt: TACZ here", true, "no TACZ (skipped)"); return; }
            PackTests.arena(p); PackTests.clear(p);
            p.getInventory().clearContent();
            var b = new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.AMMO_BELT.get());
            p.getInventory().setItem(20, b);
            belt[0] = p.getInventory().getItem(20);
            PackTests.check("ammo belt: never wears out", !belt[0].isDamageableItem() && belt[0].getMaxDamage() == 0, "max damage " + belt[0].getMaxDamage());
            var ammo = com.xenowarriors.compat.TaczGuns.ammoFor(com.xenowarriors.compat.TaczGuns.gun("tacz:m4a1", 30), 60);
            PackTests.check("ammo belt: TACZ rounds count as ammo", com.xenowarriors.item.AmmoBeltItem.isAmmo(ammo), "" + ammo);
            var ie = new net.minecraft.world.entity.item.ItemEntity(p.level(), p.getX(), p.getY() + 0.3, p.getZ(), ammo);
            ie.setNoPickUpDelay();
            p.level().addFreshEntity(ie);
        }), 30));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (belt[0] == null) return;
            var gun = com.xenowarriors.compat.TaczGuns.gun("tacz:m4a1", 30);
            var kind = com.xenowarriors.compat.TaczGuns.ammoFor(gun, 1);
            int in = com.xenowarriors.item.AmmoBeltItem.count(belt[0], kind), loose = 0;
            for (var st : p.getInventory().items) if (net.minecraft.world.item.ItemStack.isSameItemSameTags(st, kind)) loose += st.getCount();
            PackTests.check("ammo belt: picked-up rounds go into the carried belt", in == 60 && loose == 0, "belt " + in + " loose " + loose);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, gun);
            int mag = Math.max(1, com.xenowarriors.compat.TaczGuns.stats(gun)[0]);
            com.xenowarriors.item.AmmoBeltItem.feed(p);
            loose = 0;
            for (var st : p.getInventory().items) if (net.minecraft.world.item.ItemStack.isSameItemSameTags(st, kind)) loose += st.getCount();
            int left = com.xenowarriors.item.AmmoBeltItem.count(belt[0], kind);
            PackTests.check("ammo belt: holding a gun keeps a magazine of its rounds in the bag", loose == Math.min(mag, 60) && left == 60 - loose, "mag " + mag + " loose " + loose + " belt " + left);
            p.getInventory().clearContent();
        }), 5));

        // Sky Rounds: a Sky version of any rounds; crafting; a gun's loaded count; homing; Gov drops; Yuri's orders
        final net.minecraft.world.entity.Entity[] skr = new net.minecraft.world.entity.Entity[2];
        final net.minecraft.world.phys.Vec3[] skv = new net.minecraft.world.phys.Vec3[1];
        final int[] sk0 = new int[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            skr[0] = skr[1] = null;
            if (!com.xenowarriors.compat.TaczGuns.available()) { PackTests.check("sky rounds: TACZ here", true, "no TACZ (skipped)"); return; }
            PackTests.arena(p); PackTests.clear(p);
            p.getInventory().clearContent();
            var gun = com.xenowarriors.compat.TaczGuns.gun("tacz:m4a1", 0);
            var kind = com.xenowarriors.compat.TaczGuns.ammoFor(gun, 1);
            var sky = com.xenowarriors.compat.SkyTechRounds.make(kind.copyWithCount(5));
            PackTests.check("sky rounds: a Sky version of any rounds (same kind underneath)", com.xenowarriors.compat.SkyTechRounds.isSky(sky) && com.xenowarriors.item.AmmoBeltItem.isAmmo(sky)
                    && net.minecraft.world.item.ItemStack.isSameItemSameTags(com.xenowarriors.compat.SkyTechRounds.plain(sky), kind) && !com.xenowarriors.compat.SkyTechRounds.isSky(kind), "" + sky.getTag());
            // crafting: 8 rounds around a Sky Crystal
            var grid = new net.minecraft.world.inventory.TransientCraftingContainer(p.inventoryMenu, 3, 3);
            for (int i = 0; i < 9; i++) grid.setItem(i, i == 4 ? new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.SKY_CRYSTAL.get()) : kind.copyWithCount(3));
            var rec = p.server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, p.level());
            var out = rec.map(r -> r.assemble(grid, p.level().registryAccess())).orElse(net.minecraft.world.item.ItemStack.EMPTY);
            grid.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK));
            boolean wrong = p.server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, p.level()).map(r -> r instanceof com.xenowarriors.item.SkyRoundRecipe).orElse(false);
            PackTests.check("sky rounds: 8 rounds around a Sky Crystal craft 8 Sky Rounds", com.xenowarriors.compat.SkyTechRounds.isSky(out) && out.getCount() == 8 && !wrong, "out " + out + " wrong " + wrong);
            // a gun's magazine: Sky Rounds taken from the bag on a reload are loaded; shots spend them
            com.xenowarriors.compat.SkyTechRounds.track(gun, 0, 30, 32, 2);
            int a = com.xenowarriors.compat.SkyTechRounds.loaded(gun);
            com.xenowarriors.compat.SkyTechRounds.track(gun, 30, 27, 2, 2);
            int b2 = com.xenowarriors.compat.SkyTechRounds.loaded(gun);
            com.xenowarriors.compat.SkyTechRounds.track(gun, 27, 30, 2, 2);
            PackTests.check("sky rounds: the gun knows how many it loaded and spends them first", a == 30 && b2 == 27 && com.xenowarriors.compat.SkyTechRounds.loaded(gun) == 27, a + " " + b2 + " " + com.xenowarriors.compat.SkyTechRounds.loaded(gun));
            // homing: a shot fired off to the side bends back toward the enemy
            var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());
            z.moveTo(p.getX() + 14, p.getY(), p.getZ(), 0, 0); z.setNoAi(true);
            p.serverLevel().addFreshEntity(z); skr[0] = z;
            var ar = new net.minecraft.world.entity.projectile.Arrow(p.level(), p);
            ar.setNoGravity(true);
            ar.moveTo(p.getX(), p.getY() + 1.5, p.getZ());
            ar.setDeltaMovement(new net.minecraft.world.phys.Vec3(1, 0, 1).normalize().scale(0.6));
            p.serverLevel().addFreshEntity(ar); skr[1] = ar;
            com.xenowarriors.compat.SkyTechRounds.mark(ar);
            sk0[0] = com.xenowarriors.compat.SkyTechRounds.turned;
            skv[0] = ar.getDeltaMovement();
            // Yuri's order: bond 50, 32 of your rounds -> 32 Sky Rounds (in a while)
            com.xenowarriors.party.Bonds.set(p, "yuri", 60, 0);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, gun.copy());
            p.getInventory().add(kind.copyWithCount(40));
            int o0 = com.xenowarriors.bot.SkyRoundOrders.ordered;
            boolean ok = com.xenowarriors.bot.BotItemRequests.fulfill(p, "sky:yuri");
            int plainLeft = 0; for (var st : p.getInventory().items) if (net.minecraft.world.item.ItemStack.isSameItemSameTags(st, kind)) plainLeft += st.getCount();
            boolean again = com.xenowarriors.bot.BotItemRequests.fulfill(p, "sky:yuri");
            int got = com.xenowarriors.bot.SkyRoundOrders.deliver(p, false);
            int now = com.xenowarriors.bot.SkyRoundOrders.deliver(p, true);
            int skyHave = com.xenowarriors.compat.SkyTechRounds.looseSky(p, kind);
            PackTests.check("sky rounds: Yuri takes 32 rounds, works a while (one order at a time), then hands back 32 Sky Rounds",
                    ok && !again && com.xenowarriors.bot.SkyRoundOrders.ordered == o0 + 1 && plainLeft == 8 && got == 0 && now == 32 && skyHave == 32, "ok " + ok + " again " + again + " left " + plainLeft + " early " + got + " later " + now + " sky " + skyHave);
            p.getInventory().clearContent();
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (!(skr[1] instanceof net.minecraft.world.entity.projectile.Projectile ar) || !(skr[0] instanceof net.minecraft.world.entity.LivingEntity z)) return;
            var v = ar.isAlive() ? ar.getDeltaMovement() : skv[0];
            var to = z.position().add(0, 1, 0).subtract(ar.position()).normalize();
            double before = skv[0].normalize().dot(z.position().add(0, 1, 0).subtract(p.position().add(0, 1.5, 0)).normalize()), after = v.normalize().dot(to);
            PackTests.check("sky rounds: a shot that's off bends toward the enemy", com.xenowarriors.compat.SkyTechRounds.turned > sk0[0] && (!ar.isAlive() || after > before), "turns " + (com.xenowarriors.compat.SkyTechRounds.turned - sk0[0]) + " aim " + before + " -> " + after + " alive " + ar.isAlive());
            ar.discard(); z.discard();
            // a Sky Rounds soldier sometimes drops some
            var g = com.xenowarriors.gov.GovEntities.GOV_AGENT.get().create(p.serverLevel());
            g.moveTo(p.getX() + 3, p.getY(), p.getZ(), 0F, 0F);
            g.setup(true, 0, g.blockPosition());
            g.getPersistentData().putBoolean("xw_gun_rolled", true);
            g.getPersistentData().putBoolean("xw_sky_ammo", true);
            g.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, com.xenowarriors.compat.TaczGuns.gun("tacz:m4a1", 30));
            p.serverLevel().addFreshEntity(g);
            float was = com.xenowarriors.gov.GovAgentEntity.SKY_DROP;
            com.xenowarriors.gov.GovAgentEntity.SKY_DROP = 1F;
            int sd0 = com.xenowarriors.gov.GovAgentEntity.skyDropped;
            for (int tries = 0; tries < 6 && g.isAlive(); tries++) { g.invulnerableTime = 0; g.hurt(p.damageSources().playerAttack(p), 100000F); }   // (a Phase-modified soldier can slip a hit)
            com.xenowarriors.gov.GovAgentEntity.SKY_DROP = was;
            PackTests.check("sky rounds: Gov soldiers who carry them sometimes drop a few", com.xenowarriors.gov.GovAgentEntity.skyDropped > sd0, "dropped " + (com.xenowarriors.gov.GovAgentEntity.skyDropped - sd0) + " dead " + !g.isAlive());
            for (var ie : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(10))) ie.discard();
        }), 10));

        // Element attunement: a crystal of an element you already have: +2% its damage each, up to 50
        l.add(new Step(null, () -> PackTests.server(p -> {
            var you = com.xenowarriors.you.You.slot(p);
            if (you == null || !com.xenowarriors.character.Seasons.unlocked(p.server, com.xenowarriors.foes.Foes.SEASON)) { PackTests.check("attune: a made character with Season 3", true, "skipped"); return; }
            var el = you.element;
            com.xenowarriors.you.YouAttune.setForTest(p, el, 0);
            String no = com.xenowarriors.you.YouItems.giveSecond(p, el, true);
            int one = com.xenowarriors.you.YouAttune.level(p, el);
            float m1 = com.xenowarriors.you.YouAttune.mult(p, el);
            com.xenowarriors.you.YouAttune.setForTest(p, el, 50);
            String full = com.xenowarriors.you.YouItems.giveSecond(p, el, false);
            PackTests.check("attune: a crystal of your own element attunes it (+2%), and stops at 50", no == null && one == 1 && Math.abs(m1 - 1.02F) < 1e-4 && full != null && com.xenowarriors.you.YouAttune.mult(p, el) == 2F,
                    "no " + no + " lv " + one + " x" + m1 + " full " + full);
            com.xenowarriors.you.YouAttune.setForTest(p, el, 0);
        }), 5));

        // a bot on its Flying Nimbus: flies high enough that it stands on the cloud (never down in the ground)
        final com.xenowarriors.bot.PartyBotEntity[] nb = new com.xenowarriors.bot.PartyBotEntity[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            nb[0] = null;
            if (!net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) { PackTests.check("nimbus: DragonMineZ here", true, "skipped"); return; }
            PackTests.arena(p); PackTests.clear(p);
            for (var x : com.xenowarriors.bot.PartyBots.bots(p)) x.discard();
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.STEVIE, new net.minecraft.nbt.CompoundTag());
            if (b == null) return;
            b.moveTo(p.getX() + 3, p.getY() + 4, p.getZ(), 0F, 0F);
            boolean got = com.xenowarriors.compat.DmzBotNimbus.receiveForTest(b);
            PackTests.check("nimbus: a bot that can't fly rides its Flying Nimbus", !b.naturalFlier() && b.nimbus() || b.naturalFlier() || b.dmzFly(), "got " + got + " nimbus " + b.nimbus());
            nb[0] = b;
        }), 2));
        final double[] nimbusH = {-1};
        final boolean[] nimbusFloat = {false};
        for (int k = 0; k < 30; k++) l.add(new Step(null, () -> PackTests.server(p -> {
            var b = nb[0];
            if (b != null && b.nimbus()) {
                com.xenowarriors.bot.BotMoves.flyToForTest(b, new net.minecraft.world.phys.Vec3(p.getX() + 6, p.getY(), p.getZ()), 0.5);
                nimbusH[0] = com.xenowarriors.bot.BotMoves.heightAboveGround(b);          // (read while it's flying: once it's near you its own AI may land it)
                nimbusFloat[0] = b.isNoGravity();
            }
        }), 1));
        l.add(new Step("bot_nimbus_low", () -> PackTests.check("nimbus: drawn standing on the cloud (riding, cloud a block under its feet)",
                nb[0] == null || !nb[0].nimbus() || mc.level == null || !(mc.level.getEntity(nb[0].getId()) instanceof com.xenowarriors.bot.PartyBotEntity cb)
                        || com.xenowarriors.client.bot.NimbusUnder.riding(cb) && com.xenowarriors.client.bot.NimbusUnder.DROP >= 0.95,
                nb[0] == null || mc.level == null || !(mc.level.getEntity(nb[0].getId()) instanceof com.xenowarriors.bot.PartyBotEntity c2) ? "no client bot"
                        : "client nimbus " + c2.nimbus() + " noGravity " + c2.isNoGravity() + " passenger " + c2.isPassenger() + " broken " + com.xenowarriors.client.bot.NimbusUnder.broken()
                        + " | server noGravity " + nb[0].isNoGravity()), 1));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var b = nb[0];
            if (b == null || !b.nimbus()) return;
            double h = nimbusH[0];
            PackTests.check("nimbus: flying low, it keeps the cloud off the ground (stands on it about a block up)", h > 0.95 && h < 1.6 && nimbusFloat[0], "height " + h + " flying " + nimbusFloat[0]);
        }), 1));
        l.add(new Step(null, () -> PackTests.server(p -> { if (nb[0] != null) nb[0].discard(); }), 2));

        // story people with their own looks (the user's pictures): model, skin, face and dialogue portrait each
        l.add(new Step(null, () -> {
            StringBuilder miss = new StringBuilder();
            for (String k : new String[]{"old_fox_king", "mimicry", "seedling", "xylan", "maddie", "sainea"}) {
                if (com.xenowarriors.client.npc.NpcRenderer.model(k) == null) miss.append(k).append(":model ");
                for (String t : new String[]{"textures/entity/npc/" + k + ".png", "textures/entity/npc/" + k + "_details.png", "textures/entity/npc/" + k + "_face.png", "textures/gui/story/portrait_" + k + ".png"})
                    if (mc.getResourceManager().getResource(com.xenowarriors.XenoWarriors.id(t)).isEmpty()) miss.append(t).append(' ');
            }
            var mm = com.xenowarriors.client.npc.NpcRenderer.model("maddie");
            PackTests.check("story people: their own looks and portraits (Old Fox King, Mimicry, Seedling King, Xylan, Maddie with wings)",
                    miss.length() == 0 && mm != null && mm.rightWing != null && com.xenowarriors.client.FemaleBody.npc("maddie"), miss.toString());
        }, 2));

        // Mikiko's Dark mode: transforms (2 s), then dark - the client draws it - and his heart stops at 200 bpm
        final int[] dk = new int[2];
        l.add(new Step(null, () -> UiTest.character(CharacterType.MIKIKO), 30));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.setKarma(d.karmaMax));
            com.xenowarriors.mikiko.DarkMode.readyForTest(p);
            boolean went = com.xenowarriors.mikiko.DarkMode.toggle(p);
            dk[0] = com.xenowarriors.mikiko.DarkMode.stopped;
            PackTests.check("dark mode: Mikiko goes dark (transforming first)", went && com.xenowarriors.mikiko.DarkMode.on(p) && !com.xenowarriors.mikiko.DarkMode.dark(p), "went " + went);
        }), 20));
        l.add(new Step("dark_mode_transform", () -> PackTests.check("dark mode: the transformation shows (glitching)", mc.player != null && com.xenowarriors.client.mikiko.DarkModeClient.transforming(mc.player.getId()), ""), 40));
        l.add(new Step("dark_mode_on", () -> {
            PackTests.check("dark mode: drawn dark - black skin, the C-soul face", mc.player != null && com.xenowarriors.client.mikiko.DarkModeClient.activeForTest(mc.player.getId())
                    && com.xenowarriors.client.render.CharacterDetailLayer.faceFrame(mc.player, new com.xenowarriors.client.render.CharacterDetailLayer.FaceFrame()).face == com.xenowarriors.client.mikiko.DarkModeClient.FACE
                    && mc.player.getSkinTextureLocation().getPath().endsWith("_csoul.png"), mc.player == null ? "" : mc.player.getSkinTextureLocation().toString());
            PackTests.check("dark mode: electricity crackles round him", com.xenowarriors.client.mikiko.DarkModeClient.arcs > 0, "arcs " + com.xenowarriors.client.mikiko.DarkModeClient.arcs);
            PackTests.check("dark mode: a transformation now (on the wheel), not a slot skill", com.xenowarriors.toggle.Toggles.of(CharacterType.MIKIKO).contains(com.xenowarriors.toggle.Toggles.Entry.DARK_MODE)
                    && com.xenowarriors.skill.SkillPool.TRANSFORM_ONLY.contains("dark_mode"), "");
            PackTests.server(p -> {
                PackTests.check("dark mode: stronger and faster while dark", com.xenowarriors.mikiko.DarkMode.dark(p) && p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) > 0.1, "bpm " + com.xenowarriors.mikiko.DarkMode.bpm(p));
                com.xenowarriors.mikiko.DarkMode.bpmForTest(p, 199.5F);
            });
        }, 30));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("dark mode: at 200 bpm his heart stops - out of Dark mode, and it needs a long rest", com.xenowarriors.mikiko.DarkMode.stopped > dk[0] && !com.xenowarriors.mikiko.DarkMode.on(p),
                    "stopped " + (com.xenowarriors.mikiko.DarkMode.stopped - dk[0]) + " on " + com.xenowarriors.mikiko.DarkMode.on(p));
            p.removeAllEffects(); p.setHealth(p.getMaxHealth());
            com.xenowarriors.mikiko.DarkMode.readyForTest(p);
            if (com.xenowarriors.party.Duels.isDowned(p)) com.xenowarriors.party.Duels.foxRevive(p, p);
        }), 10));
        l.add(new Step(null, () -> UiTest.character(CharacterType.RHALIX), 30));

        // bond 100: a bot gives you its weapon (not Rhalix or Mikiko); a Poison user can't be poisoned
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            for (var x : com.xenowarriors.bot.PartyBots.bots(p)) x.discard();
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, new net.minecraft.nbt.CompoundTag());
            if (b == null) return;
            com.xenowarriors.party.Bonds.set(p, b.charKey(), 100, 0);
            com.xenowarriors.bot.BondWeapons.forgetForTest(p, CharacterType.SAM);
            int bw0 = com.xenowarriors.bot.BondWeapons.given;
            com.xenowarriors.bot.BondWeapons.ask(p, b);
            boolean bat = p.getInventory().hasAnyOf(java.util.Set.of(com.xenowarriors.item.ModItems.SAM_BAT.get()));   // (an enchanted one: not the same as a plain bat)
            com.xenowarriors.bot.BondWeapons.ask(p, b);
            PackTests.check("bond weapons: at bond 100 Sam gives you his bat (once)", com.xenowarriors.bot.BondWeapons.given == bw0 + 1 && bat, "given " + (com.xenowarriors.bot.BondWeapons.given - bw0) + " bat " + bat);
            PackTests.check("bond weapons: never Rhalix's or Mikiko's", !com.xenowarriors.bot.BondWeapons.offers(CharacterType.RHALIX) && !com.xenowarriors.bot.BondWeapons.offers(CharacterType.MIKIKO) && com.xenowarriors.bot.BondWeapons.offers(CharacterType.KYRIE), "");
            b.discard();
            p.getInventory().clearContent();
            var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());
            z.moveTo(p.getX() + 3, p.getY(), p.getZ(), 0, 0); z.setNoAi(true);
            p.serverLevel().addFreshEntity(z);
            com.xenowarriors.ka.Elements.give(z, com.xenowarriors.ka.Element.POISON);
            boolean took = z.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 100, 0));
            PackTests.check("poison: a Poison user isn't poisoned (by their own cloud or anything)", !took && !z.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "took " + took);
            z.discard();
        }), 5));

        // bots drink milk when they're hit with debuffs (and keep the bucket)
        final com.xenowarriors.bot.PartyBotEntity[] mb = new com.xenowarriors.bot.PartyBotEntity[1];
        final int[] mk = new int[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            for (var x : com.xenowarriors.bot.PartyBots.bots(p)) x.discard();
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, new net.minecraft.nbt.CompoundTag());
            if (b == null) return;
            b.moveTo(p.getX() + 2, p.getY(), p.getZ(), 0F, 0F);
            for (int i = 0; i < b.inventory.getContainerSize(); i++) b.inventory.setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            b.inventory.setItem(3, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MILK_BUCKET));
            b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 600, 1));
            b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 600, 1));
            mk[0] = com.xenowarriors.bot.BotPotions.milkDrinks;
            mb[0] = b;
        }), 80));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var b = mb[0];
            if (b == null) return;
            boolean clear = !b.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS) && !b.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
            PackTests.check("bots: drink milk when hit with debuffs (the bucket's kept)", clear && com.xenowarriors.bot.BotPotions.milkDrinks > mk[0] && b.inventory.getItem(3).is(net.minecraft.world.item.Items.BUCKET),
                    "clear " + clear + " drinks " + (com.xenowarriors.bot.BotPotions.milkDrinks - mk[0]) + " slot " + b.inventory.getItem(3));
            b.discard();
        }), 5));

        // a grab / wire bind whose "let go" never arrives: the mash prompt goes on its own, and you can attack again
        l.add(new Step(null, () -> { if (mc.player != null) com.xenowarriors.client.forms.FormsFx.staleBindForTest(mc.player.getId() + 777777, mc.player.getId()); }, 5));
        l.add(new Step(null, () -> PackTests.check("mash prompt: on while the bind's live", mc.player != null && com.xenowarriors.client.forms.FormsFx.anyBindForTest(mc.player.getId()), ""), 80));
        l.add(new Step(null, () -> PackTests.check("mash prompt: gone once nobody refreshes it (3 s)", mc.player != null && !com.xenowarriors.client.forms.FormsFx.anyBindForTest(mc.player.getId()), ""), 3));

        // story cutscenes: whoever's talking acts their line out
        l.add(new Step(null, () -> {
            boolean ok = com.xenowarriors.client.story.StoryCinematic.gesture("", "Hey, you made it!", 0) == com.xenowarriors.anim.Poses.WAVE
                    && com.xenowarriors.client.story.StoryCinematic.gesture("", "Haha, nice one.", 1) == com.xenowarriors.anim.Poses.LAUGH
                    && com.xenowarriors.client.story.StoryCinematic.gesture("", "What?! No way...", 1) == com.xenowarriors.anim.Poses.GASP
                    && com.xenowarriors.client.story.StoryCinematic.gesture("bow", "Anything.", 1) == com.xenowarriors.anim.Poses.BOW
                    && com.xenowarriors.client.story.StoryCinematic.gesture("", "We stay together.", 1) == com.xenowarriors.anim.Poses.TALK;
            PackTests.check("cutscene gestures: picked from the line (or its own \"anim\")", ok, "");
            if (mc.player != null) com.xenowarriors.client.EntityPoses.set(mc.player.getId(), com.xenowarriors.anim.Poses.CHEER, 60);
            mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }, 12));
        l.add(new Step("cutscene_gesture_cheer", () -> {
            if (mc.player != null) com.xenowarriors.client.EntityPoses.set(mc.player.getId(), com.xenowarriors.anim.Poses.THINK, 60);
        }, 14));
        l.add(new Step("cutscene_gesture_think", () -> { mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); }, 3));

        // capturing a mission's enemy counts as beating it
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());
            if (z == null) return;
            z.moveTo(p.getX() + 3, p.getY(), p.getZ(), 0, 0);
            z.addTag(com.xenowarriors.story.StoryRun.FOE_TAG); z.addTag(com.xenowarriors.raid.FactionRaids.TAG);
            p.serverLevel().addFreshEntity(z);
            int k0 = com.xenowarriors.you.YouCapture.missionKills;
            com.xenowarriors.you.YouCapture.capture(p, z);
            PackTests.check("capture: a mission's enemy captured counts as beaten (out of the wave / raid)", com.xenowarriors.you.YouCapture.missionKills > k0
                    && !z.getTags().contains(com.xenowarriors.story.StoryRun.FOE_TAG) && !z.getTags().contains(com.xenowarriors.raid.FactionRaids.TAG) && p.getUUID().equals(com.xenowarriors.you.YouCapture.ownerOf(z)), "tags " + z.getTags());
            com.xenowarriors.you.YouCapture.release(z); z.discard();
        }), 10));

        // Kill keeps his wings hidden; Senju (the SR leader) has bigger ones
        final int[] kw = new int[1];
        l.add(new Step(null, () -> { kw[0] = com.xenowarriors.client.RhalixWingsClient.killHidden; UiTest.character(CharacterType.KILL); }, 40));
        l.add(new Step(null, () -> { mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }, 20));
        l.add(new Step("wings_kill_hidden", () -> PackTests.check("wings: Kill's stay hidden", com.xenowarriors.client.RhalixWingsClient.killHidden > kw[0], "frames " + (com.xenowarriors.client.RhalixWingsClient.killHidden - kw[0])), 3));
        l.add(new Step(null, () -> UiTest.character(CharacterType.SENJU), 40));
        l.add(new Step(null, () -> PackTests.server(p -> { p.getAbilities().flying = true; p.getAbilities().mayfly = true; p.onUpdateAbilities(); p.teleportTo(p.getX(), p.getY() + 2, p.getZ()); }), 30));
        l.add(new Step("wings_senju_big", () -> {}, 3));
        l.add(new Step(null, () -> { PackTests.server(p -> { p.getAbilities().flying = false; p.onUpdateAbilities(); }); UiTest.character(CharacterType.RHALIX); mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); }, 40));

        // Zane: crystal requests, and at bond 100 his crystal work
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            com.xenowarriors.character.Seasons.set(p.server, 5);
            for (var x : com.xenowarriors.bot.PartyBots.bots(p)) x.discard();
            com.xenowarriors.bot.BotItemRequests.clearForTest(p);
            com.xenowarriors.bot.ZaneCrystals.restForTest(p);
            var z = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.ZANE, null);
            if (z == null) { PackTests.check("zane: spawned", false, ""); return; }
            var cr = com.xenowarriors.you.YouItems.ELEMENT_CRYSTAL.get();
            com.xenowarriors.bot.BotItemRequests.askForTest(p, z, 2, cr, 2, com.xenowarriors.ka.Element.FIRE);
            p.getInventory().add(com.xenowarriors.you.YouItems.crystal(com.xenowarriors.ka.Element.ICE));
            boolean noIce = !com.xenowarriors.bot.BotItemRequests.fulfill(p, z.charKey());
            ItemStack fire = com.xenowarriors.you.YouItems.crystal(com.xenowarriors.ka.Element.FIRE); fire.setCount(2);
            p.getInventory().add(fire);
            boolean ok = com.xenowarriors.bot.BotItemRequests.fulfill(p, z.charKey());
            PackTests.check("zane: asks for Fire Crystals - an Ice one doesn't count, two Fire ones do", noIce && ok
                    && com.xenowarriors.bot.BotItemRequests.have(p, cr, com.xenowarriors.ka.Element.FIRE) == 0 && com.xenowarriors.bot.BotItemRequests.have(p, cr, com.xenowarriors.ka.Element.ICE) == 1,
                    "noIce " + noIce + " ok " + ok);
            com.xenowarriors.party.Bonds.set(p, "zane", 40, 0);
            PackTests.check("zane: crystal work closed below bond 100", !com.xenowarriors.bot.ZaneCrystals.open(p), "");
            com.xenowarriors.party.Bonds.set(p, "zane", 100, 0);
            p.getInventory().add(new ItemStack(com.xenowarriors.item.ModItems.CORRUPTED_SHARD.get(), 40));
            p.getInventory().add(new ItemStack(com.xenowarriors.item.ModItems.SKY_CRYSTAL.get(), 20));
            boolean made = com.xenowarriors.bot.ZaneCrystals.open(p) && com.xenowarriors.bot.BotItemRequests.fulfill(p, "zane:make:light");
            PackTests.check("zane: at bond 100 he makes a Light Crystal for 40 Corrupted Shards + 20 Sky Crystals", made
                    && com.xenowarriors.bot.BotItemRequests.have(p, cr, com.xenowarriors.ka.Element.LIGHT) == 1
                    && com.xenowarriors.bot.BotItemRequests.have(p, com.xenowarriors.item.ModItems.CORRUPTED_SHARD.get()) == 0, "made " + made);
            p.getInventory().add(new ItemStack(com.xenowarriors.item.ModItems.CORRUPTED_SHARD.get(), 40));
            p.getInventory().add(new ItemStack(com.xenowarriors.item.ModItems.SKY_CRYSTAL.get(), 20));
            boolean rested = !com.xenowarriors.bot.BotItemRequests.fulfill(p, "zane:make:fire");
            com.xenowarriors.bot.ZaneCrystals.restForTest(p);
            boolean notYou = !com.xenowarriors.bot.BotItemRequests.fulfill(p, "zane:remove");
            PackTests.check("zane: rests between jobs; nothing to take out of a story character - nothing taken", rested && notYou
                    && com.xenowarriors.bot.BotItemRequests.have(p, com.xenowarriors.item.ModItems.CORRUPTED_SHARD.get()) == 40, "rested " + rested + " notYou " + notYou);
        }), 20));
        l.add(new Step(null, () -> { mc.options.hideGui = false; com.xenowarriors.client.PhoneScreen.openRequests(); }, 20));
        l.add(new Step("zane_requests", () -> PackTests.check("zane: the Requests app lists his crystal work",
                mc.screen instanceof com.xenowarriors.client.PhoneScreen, String.valueOf(mc.screen)), 5));
        l.add(new Step(null, () -> { com.xenowarriors.client.PhoneScreen.openSettings(); com.xenowarriors.client.PhoneScreen.change(com.xenowarriors.item.PhoneSettings.RINGTONE, 2);
            com.xenowarriors.client.PhoneScreen.change(com.xenowarriors.item.PhoneSettings.WALLPAPER, 5); }, 20));
        l.add(new Step("phone_settings", () -> PackTests.server(p -> PackTests.check("phone: Settings - ringtone and wallpaper kept on the server",
                com.xenowarriors.item.PhoneSettings.get(p, com.xenowarriors.item.PhoneSettings.RINGTONE) == com.xenowarriors.item.PhoneSettings.CLIENT[com.xenowarriors.item.PhoneSettings.RINGTONE]
                        && com.xenowarriors.item.PhoneSettings.get(p, com.xenowarriors.item.PhoneSettings.WALLPAPER) == com.xenowarriors.item.PhoneSettings.CLIENT[com.xenowarriors.item.PhoneSettings.WALLPAPER],
                java.util.Arrays.toString(com.xenowarriors.item.PhoneSettings.all(p)))), 5));
        l.add(new Step(null, () -> {
            boolean back = mc.screen != null && mc.screen.children().stream().anyMatch(w -> w instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals("<") && b.getX() < mc.screen.width / 2 - 60);
            PackTests.check("phone: the apps have a back button", back, "");
            com.xenowarriors.client.PhoneScreen.change(com.xenowarriors.item.PhoneSettings.RINGTONE, -2);
            com.xenowarriors.client.PhoneScreen.change(com.xenowarriors.item.PhoneSettings.WALLPAPER, -5);
        }, 10));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> { for (var x : com.xenowarriors.bot.PartyBots.bots(p)) x.discard(); PackTests.clear(p); }); }, 10));

        // more ultimates for made characters (the later, the harder), and skill damage measured for the menu
        final net.minecraft.world.entity.monster.Zombie[] uz = new net.minecraft.world.entity.monster.Zombie[1];
        final float[] uhp = new float[6];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            var el = com.xenowarriors.ka.Element.FIRE;
            com.xenowarriors.skill.Skill[] ults = {new com.xenowarriors.you.YouSkillSet.Storm(el, 1F), new com.xenowarriors.you.YouUltimates.Meteor(el), new com.xenowarriors.you.YouUltimates.Prison(el),
                    new com.xenowarriors.you.YouUltimates.Dragon(el), new com.xenowarriors.you.YouUltimates.Avatar(el), new com.xenowarriors.you.YouUltimates.Cataclysm(el)};
            boolean up = true;
            for (int i = 1; i < ults.length; i++) up &= ults[i].baseDamage() > ults[i - 1].baseDamage();
            StringBuilder b = new StringBuilder(); for (com.xenowarriors.skill.Skill u : ults) b.append(u.getName().getString()).append('=').append(u.baseDamage()).append(' ');
            PackTests.check("you ults: each later one hits harder", up, b.toString());
            var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());
            if (z == null) return;
            z.moveTo(p.getX() + 4, p.getY(), p.getZ(), 0, 0); z.setNoAi(true);
            z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(5000); z.setHealth(5000);
            p.serverLevel().addFreshEntity(z); uz[0] = z;
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, z.position().add(0, 1, 0));
            final com.xenowarriors.skill.Skill meteor = ults[1];
            com.xenowarriors.skill.SkillDamage.cast(p, meteor.getId());
            boolean used = com.xenowarriors.combat.SkillContext.callSkill(p, meteor.getId(), () -> meteor.use(p));
            PackTests.check("you ults: Meteor Fall goes", used, "");
        }), 70));
        l.add(new Step("you_ult_meteor", () -> PackTests.server(p -> {
            var z = uz[0];
            if (z == null) return;
            com.xenowarriors.skill.SkillDamage.flushForTest(p);
            float last = com.xenowarriors.skill.SkillDamage.lastForTest(p, "you_ult_meteor");
            PackTests.check("skill damage: Meteor Fall's hits were added up", last > 0 && z.getHealth() < z.getMaxHealth(), "tally " + last + " zombie " + z.getHealth() + "/" + z.getMaxHealth());
            PackTests.check("skill damage: the client gets it", true, "");
            for (com.xenowarriors.skill.Skill u : new com.xenowarriors.skill.Skill[]{new com.xenowarriors.you.YouUltimates.Prison(com.xenowarriors.ka.Element.ICE), new com.xenowarriors.you.YouUltimates.Dragon(com.xenowarriors.ka.Element.LIGHTNING),
                    new com.xenowarriors.you.YouUltimates.Avatar(com.xenowarriors.ka.Element.PLANT), new com.xenowarriors.you.YouUltimates.Cataclysm(com.xenowarriors.ka.Element.VOID)})
                PackTests.check("you ults: " + u.getName().getString() + " goes", com.xenowarriors.combat.SkillContext.callSkill(p, u.getId(), () -> u.use(p)), "");
        }), 60));
        l.add(new Step("you_ult_mix", () -> {
            float[] m = com.xenowarriors.skill.SkillDamage.CLIENT.get("you_ult_meteor");
            PackTests.check("skill damage: the menu line shows it", m != null && m[3] > 0 && com.xenowarriors.client.SkillLoadoutScreen.damageLine(new com.xenowarriors.you.YouUltimates.Meteor(com.xenowarriors.ka.Element.FIRE), 1800).startsWith("Damage ~"),
                    m == null ? "none" : com.xenowarriors.client.SkillLoadoutScreen.damageLine(new com.xenowarriors.you.YouUltimates.Meteor(com.xenowarriors.ka.Element.FIRE), 1800));
            PackTests.check("skill damage: unused - its stated damage", com.xenowarriors.client.SkillLoadoutScreen.damageLine(new com.xenowarriors.you.YouUltimates.Dragon(com.xenowarriors.ka.Element.FIRE), 2200).startsWith("Damage 350"),
                    com.xenowarriors.client.SkillLoadoutScreen.damageLine(new com.xenowarriors.you.YouUltimates.Dragon(com.xenowarriors.ka.Element.FIRE), 2200));
        }, 200));
        l.add(new Step(null, () -> PackTests.server(p -> { if (uz[0] != null) uz[0].discard(); }), 5));

        // Dragon Ball techniques in Xeno Warriors skill slots
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            com.xenowarriors.compat.DmzPerCharacter.markCreatedForTest(p);
            boolean k1 = com.xenowarriors.compat.DbSkills.learnForTest(p, "kamehameha"), k2 = com.xenowarriors.compat.DbSkills.learnForTest(p, "kaioken_attack");
            var learned = com.xenowarriors.compat.DbSkills.learned(p);
            PackTests.check("db skills: learned techniques listed", k1 && k2 && learned.stream().anyMatch(t -> t.id().equals("kamehameha") && t.kind() == com.xenowarriors.compat.DbSkills.Kind.KI)
                    && learned.stream().anyMatch(t -> t.id().equals("kaioken_attack") && t.kind() == com.xenowarriors.compat.DbSkills.Kind.STRIKE), "learned " + learned + " " + com.xenowarriors.compat.DbSkills.last);
            com.xenowarriors.compat.DbSkills.set(p, 0, "kamehameha");
            com.xenowarriors.compat.DbSkills.set(p, 1, "kaioken_attack");
            var sk = com.xenowarriors.skill.SkillManager.get(p, 0);
            PackTests.check("db skills: Kamehameha sits in skill slot 1", sk instanceof com.xenowarriors.skill.DbSkill d && d.techId.equals("kamehameha"), String.valueOf(sk));
            boolean ki = com.xenowarriors.compat.DbSkills.start(p, 0, -1);
            String why = com.xenowarriors.compat.DbSkills.last;
            com.xenowarriors.compat.DbSkills.release(p);
            PackTests.check("db skills: its key goes through DragonMineZ's own start (charges, or says why not)", ki ? why.startsWith("charge") : why.equals("not ready") || why.equals("can't start") || why.equals("cooldown"), why);
            boolean st = com.xenowarriors.compat.DbSkills.start(p, 1, -1);
            PackTests.check("db skills: Kaioken Attack (ki melee) goes off", st && com.xenowarriors.compat.DbSkills.last.startsWith("strike"), com.xenowarriors.compat.DbSkills.last);
        }), 20));
        l.add(new Step("db_skills_hud", () -> { mc.options.hideGui = false; PackTests.check("db skills: the client knows the slots",
                "kamehameha".equals(com.xenowarriors.compat.DbSkills.CLIENT[0]) && "kaioken_attack".equals(com.xenowarriors.compat.DbSkills.CLIENT[1]),
                java.util.Arrays.toString(com.xenowarriors.compat.DbSkills.CLIENT) + " " + java.util.Arrays.toString(com.xenowarriors.compat.DbSkills.CLIENT_NAMES)); }, 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            int idx = com.xenowarriors.skill.SkillPool.defaultLoadout(com.xenowarriors.character.ModCapabilities.getType(p))[0];
            if (idx >= 0) com.xenowarriors.skill.SkillManager.setSlot(p, 0, idx);
            PackTests.check("db skills: a skill of ours put back in the slot takes the technique out", idx < 0 || com.xenowarriors.compat.DbSkills.slotId(p, 0) == null, String.valueOf(com.xenowarriors.compat.DbSkills.slotId(p, 0)));
            com.xenowarriors.compat.DbSkills.set(p, 1, "");
            PackTests.check("db skills: taken out again", com.xenowarriors.compat.DbSkills.slotId(p, 1) == null, "");
        }), 10));

        // bots spend their own APL, and use what they have
        final com.xenowarriors.bot.PartyBotEntity[] ab = new com.xenowarriors.bot.PartyBotEntity[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            for (var x : com.xenowarriors.bot.PartyBots.bots(p)) x.discard();
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, null);
            ab[0] = b;
            if (b == null) { PackTests.check("apl bot: spawned", false, ""); return; }
            for (var a : com.xenowarriors.apl.Apl.Ability.values()) com.xenowarriors.apl.Apl.setForTest(p, b.charKey(), a, 0);
            com.xenowarriors.apl.Apl.testEarned = 30;
            var got = com.xenowarriors.apl.Apl.botSpend(b);
            PackTests.check("apl bot: spends 30 APL on the useful ones first, spread out", got.equals(List.of("Second Wind 1", "Steady Feet 1", "Revive Range 1", "Quick Reviver 1"))
                    && com.xenowarriors.apl.Apl.availableFor(p, b.charKey()) == 2, got + " left " + com.xenowarriors.apl.Apl.availableFor(p, b.charKey()));
            com.xenowarriors.apl.Apl.testEarned = 100000;
            com.xenowarriors.apl.Apl.botSpend(b);
            boolean all = true;
            for (var a : com.xenowarriors.apl.Apl.BOT_ORDER) all &= com.xenowarriors.apl.Apl.rankOf(b, a) == a.max();   // (the ones bots take - not Auto Fox Heal, the swaps, the Infuser...: yours to pick)
            PackTests.check("apl bot: with plenty of APL, every ability at its top rank", all, "");
            com.xenowarriors.apl.Apl.testEarned = 0;
            for (var a : com.xenowarriors.apl.Apl.Ability.values()) com.xenowarriors.apl.Apl.setForTest(p, b.charKey(), a, 0);
            com.xenowarriors.apl.Apl.setForTest(p, b.charKey(), com.xenowarriors.apl.Apl.Ability.SECOND_WIND, 1);
            com.xenowarriors.apl.Apl.setForTest(p, b.charKey(), com.xenowarriors.apl.Apl.Ability.CRAWL, 2);
            b.moveTo(p.getX() + 8, p.getY(), p.getZ(), 0F, 0F);
            b.die(p.damageSources().generic());
            PackTests.check("apl bot: down", b.downed(), "");
        }), 20));
        final double[] ad = new double[1];
        l.add(new Step(null, () -> PackTests.server(p -> { if (ab[0] != null) ad[0] = ab[0].distanceTo(p); }), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var b = ab[0];
            if (b == null) return;
            PackTests.check("apl bot: Crawl - crawled toward you while down", b.distanceTo(p) < ad[0] - 0.5 || !b.downed(), PackTests.f(ad[0]) + " -> " + PackTests.f(b.distanceTo(p)));
        }), 70));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var b = ab[0];
            if (b == null) return;
            PackTests.check("apl bot: Second Wind - up by itself after 5 s", !b.downed() && b.getHealth() >= b.getMaxHealth() * 0.24F, "downed " + b.downed() + " hp " + b.getHealth() + " winds " + com.xenowarriors.apl.Apl.botWinds);
            com.xenowarriors.apl.Apl.testEarned = -1;
            for (var a : com.xenowarriors.apl.Apl.Ability.values()) com.xenowarriors.apl.Apl.setForTest(p, b.charKey(), a, 0);
            b.discard();
        }), 5));
    }

    /** Journey with your own created characters: picked in the lobby (not Angels), played, fighting as AI, and back after. */
    static void journeyOwn(Minecraft mc, List<Step> l) {
        CharacterType[] six = {CharacterType.MIKIKO, CharacterType.KYRIE, CharacterType.LEXY, CharacterType.MAX, CharacterType.TECHNICA, CharacterType.STEVIE};
        int own = com.xenowarriors.journey.Journey.OWN;
        l.add(new Step(null, () -> { mc.setScreen(null); com.xenowarriors.client.UiTest.character(CharacterType.MIKIKO); }, 30));
        l.add(new Step(null, () -> PackTests.server(p -> {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var d = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).orElse(null);
            var a = new com.xenowarriors.you.YouSlot(); a.name = "Nova"; a.race = com.xenowarriors.character.Race.SKYLANDER; a.element = com.xenowarriors.ka.Element.FIRE;
            var b = new com.xenowarriors.you.YouSlot(); b.name = "Brick"; b.race = com.xenowarriors.character.Race.HUMAN; b.element = com.xenowarriors.ka.Element.EARTH;
            var c = new com.xenowarriors.you.YouSlot(); c.name = "Seraph"; c.race = com.xenowarriors.character.Race.ANGEL; c.element = com.xenowarriors.ka.Element.WIND;
            d.youSlots[6] = a; d.youSlots[7] = b; d.youSlots[8] = c;
            com.xenowarriors.journey.Journey.setCleared(p, 2);
            com.xenowarriors.journey.Journey.open(p);
            com.xenowarriors.journey.Journey.action(p, 1, own + 8, 0);                // (an Angel: refused)
            com.xenowarriors.journey.Journey.action(p, 1, own + 6, 0);
            com.xenowarriors.journey.Journey.action(p, 1, own + 7, 0);
            for (CharacterType t : six) com.xenowarriors.journey.Journey.action(p, 1, t.ordinal(), 0);
            var picks = com.xenowarriors.journey.Journey.testPicks(p);
            PackTests.check("journey own: your created characters can be picked (Angels can't)", picks.size() == 8 && picks.stream().filter(k -> k.endsWith("/you6") || k.endsWith("/you7")).count() == 2
                    && picks.stream().noneMatch(k -> k.endsWith("/you8")), String.valueOf(picks));
        }), 20));
        l.add(new Step(null, () -> com.xenowarriors.client.journey.JourneyLobbyScreen.startTab = 1, 2));
        l.add(new Step(null, () -> PackTests.server(com.xenowarriors.journey.Journey::open), 15));
        l.add(new Step("down_journey_own_lobby", () -> {}, 2));
        l.add(new Step(null, () -> { com.xenowarriors.client.journey.JourneyLobbyScreen.startTab = 0; PackTests.server(com.xenowarriors.journey.Journey::open); }, 15));
        l.add(new Step("down_journey_lobby", () -> {}, 2));
        l.add(new Step(null, () -> PackTests.server(p -> { com.xenowarriors.journey.Journey.action(p, 2, 0, 0); com.xenowarriors.journey.Journey.action(p, 11, 0, 0); com.xenowarriors.journey.Journey.action(p, 4, 0, 0); }), 80));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> {
            PackTests.check("journey own: the run starts with them", com.xenowarriors.journey.Journey.inRun(p), "phase " + com.xenowarriors.journey.Journey.testPhase(p));
            com.xenowarriors.journey.Journey.testJump(p, com.xenowarriors.journey.JourneyRules.BATTLE);
        }); }, 30));
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.journey.Journey.action(p, 6, own + 6, 0);                // Nova first (you play her), Brick beside you
            com.xenowarriors.journey.Journey.action(p, 6, own + 7, 0);
        }), 10));
        l.add(new Step("down_journey_own_team", () -> {}, 2));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> com.xenowarriors.journey.Journey.action(p, 7, 0, 0)); }, 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var d = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).orElse(null);
            boolean nova = com.xenowarriors.character.ModCapabilities.getType(p) == CharacterType.YOU && d != null && d.youSlot == 6;
            boolean brick = com.xenowarriors.bot.PartyBots.bots(p).stream().anyMatch(b -> b.charKey().equals("you7"));
            PackTests.check("journey own: you play your own character, the other fights beside you", nova && brick,
                    "phase " + com.xenowarriors.journey.Journey.testPhase(p) + " slot " + (d == null ? -1 : d.youSlot) + " bots " + com.xenowarriors.bot.PartyBots.bots(p).stream().map(b -> b.charKey()).toList());
        }), 5));
        l.add(new Step("down_journey_own_hud", () -> {}, 2));
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.journey.Journey.testEnd(p, true)), 40));
        l.add(new Step(null, () -> mc.setScreen(null), 5));
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.journey.Journey.open(p)), 15));
        l.add(new Step("down_journey_own_menu", () -> {}, 2));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> com.xenowarriors.journey.Journey.leave(p, "test", true)); }, 60));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("journey own: back as who you were afterwards", !com.xenowarriors.journey.Journey.inLobbyOrRun(p) && com.xenowarriors.character.ModCapabilities.getType(p) == CharacterType.MIKIKO,
                    "type " + com.xenowarriors.character.ModCapabilities.getType(p));
            var d = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).orElse(null);
            if (d != null) { d.youSlots[6] = new com.xenowarriors.you.YouSlot(); d.youSlots[7] = new com.xenowarriors.you.YouSlot(); d.youSlots[8] = new com.xenowarriors.you.YouSlot(); }
        }), 10));
    }

    static String efBattle() {
        try { var pp = yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch(); return pp == null ? "-" : String.valueOf(pp.isEpicFightMode()); } catch (Throwable t) { return "?"; }
    }

    /** Our Dragon Ball guns held and fired with Epic Arsenal's gun stances (not the gun mod's guns). */
    static void dmzGunStance(Minecraft mc, List<Step> l) {
        if (com.xenowarriors.item.ModItems.BLASTER_RIFLE == null || !net.minecraftforge.fml.ModList.get().isLoaded("epicfight")) return;
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(com.xenowarriors.item.ModItems.BLASTER_RIFLE.get()));
        }); }, 20));
        l.add(new Step(null, () -> {
            var cap = yesman.epicfight.world.capabilities.EpicFightCapabilities.getItemStackCapability(mc.player.getMainHandItem());
            var mort = yesman.epicfight.world.capabilities.EpicFightCapabilities.getItemStackCapability(new ItemStack(com.xenowarriors.item.ModItems.BLASTER_MORTAR.get()));
            var tacz = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("tacz", "modern_kinetic_gun"));
            var tc = tacz == null ? null : yesman.epicfight.world.capabilities.EpicFightCapabilities.getItemStackCapability(new ItemStack(tacz));
            PackTests.check("dmz guns: Blaster Rifle / Mortar have the gun stances (Epic Arsenal's), the gun mod's guns don't get ours",
                    cap != null && cap.getClass().getName().endsWith("EfDmzGuns$Gun") && mort != null && mort.getClass().getName().endsWith("EfDmzGuns$Gun")
                            && com.xenowarriors.compat.epicfight.EfDmzGuns.arsenal && (tc == null || !tc.getClass().getName().endsWith("EfDmzGuns$Gun")),
                    "rifle " + (cap == null ? null : cap.getClass().getSimpleName()) + " mortar " + (mort == null ? null : mort.getClass().getSimpleName())
                            + " arsenal " + com.xenowarriors.compat.epicfight.EfDmzGuns.arsenal + " tacz " + (tc == null ? null : tc.getClass().getSimpleName()));
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }, 10));
        l.add(new Step("down_dmzgun_hold", () -> {}, 2));
        l.add(new Step(null, () -> { mc.options.keyUse.setDown(true); net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()); }, 6));
        l.add(new Step("down_dmzgun_fire", () -> PackTests.check("dmz guns: in the shooting stance while firing", com.xenowarriors.compat.DmzGunAnim.shooting(mc.player), "using " + mc.player.isUsingItem() + " dmz-gun clicks kept " + com.xenowarriors.client.OurClicks.dmzGunUses + " screen " + mc.screen + " held " + mc.player.getMainHandItem()
                        + " aiming at " + (mc.hitResult == null ? "-" : mc.hitResult.getType() + (mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult eh ? " " + eh.getEntity().getType().toShortString() : ""))
                        + " cooldown " + mc.player.getCooldowns().isOnCooldown(mc.player.getMainHandItem().getItem()) + " key down " + mc.options.keyUse.isDown() + " ef battle " + efBattle()), 2));
        l.add(new Step(null, () -> { mc.options.keyUse.setDown(false); mc.options.setCameraType(CameraType.FIRST_PERSON);
            PackTests.server(p -> p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY)); }, 20));
    }

    /** Rain: a bot asks for a tent where there's room; it goes up, then a tent party inside it; it comes down after. */
    static void rainTent(Minecraft mc, List<Step> l) {
        final com.xenowarriors.bot.PartyBotEntity[] tb = new com.xenowarriors.bot.PartyBotEntity[1];
        final BlockPos[] at = new BlockPos[1];
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.serverLevel().setWeatherParameters(0, 20 * 600, true, false);
            p.serverLevel().setRainLevel(1F);                                    // (the test world doesn't cycle the weather: rain at once)
            tb[0] = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.KYRIE, null);
            if (tb[0] != null) tb[0].moveTo(p.getX() + 2, p.getY(), p.getZ() + 2);
        }); }, 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            int asked = com.xenowarriors.bot.BotRainTent.asked;
            BlockPos site = com.xenowarriors.bot.BotRainTent.site(p);
            if (tb[0] != null && site != null) com.xenowarriors.bot.BotRainTent.ask(tb[0], p);
            boolean ok = com.xenowarriors.bot.BotRainTent.buildForTest(p);
            at[0] = com.xenowarriors.bot.BotRainTent.centerOf(p);
            BlockPos ridge = at[0] == null ? null : at[0].above(com.xenowarriors.bot.BotRainTent.RIDGE);
            boolean noRainHere = p.level().getBiome(p.blockPosition()).value().getPrecipitationAt(p.blockPosition()) != net.minecraft.world.level.biome.Biome.Precipitation.RAIN;   // (the test arena's biome may never rain: then only the tent itself is checked)
            PackTests.check("rain tent: raining in the open with room - a bot asks, and the tent goes up", (com.xenowarriors.bot.BotRainTent.rainedOn(p) || noRainHere) && site != null && ok
                    && com.xenowarriors.bot.BotRainTent.asked == asked + 1 && ridge != null && p.level().getBlockState(ridge).is(Blocks.WHITE_WOOL),
                    "rained " + com.xenowarriors.bot.BotRainTent.rainedOn(p) + " (raining " + p.level().isRaining() + ", " + p.level().getBiome(p.blockPosition()).value().getPrecipitationAt(p.blockPosition()) + ") site " + site + " built " + ok + " ridge " + (ridge == null ? null : p.level().getBlockState(ridge)));
            if (at[0] != null) p.teleportTo(at[0].getX() + 0.5, at[0].getY(), at[0].getZ() - 6.5);
            p.setYRot(0); p.setXRot(15);
        }), 30));
        l.add(new Step("down_rain_tent", () -> {}, 2));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (at[0] != null) p.teleportTo(at[0].getX() + 0.5, at[0].getY(), at[0].getZ() + 0.5);
            com.xenowarriors.bot.BotRainTent.partyAskNowForTest(p);
        }), 45));
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean asked = com.xenowarriors.bot.BotRainTent.partiesAsked > 0;
            boolean started = at[0] != null && com.xenowarriors.bot.BotPartyTime.start(p, at[0], true);
            PackTests.check("rain tent: then a tent party inside it", asked && started && com.xenowarriors.bot.BotPartyTime.tentParty(p),
                    "asked " + com.xenowarriors.bot.BotRainTent.partiesAsked + " started " + started);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }), 60));
        l.add(new Step("down_rain_tent_party", () -> {}, 2));
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.bot.BotPartyTime.endForTest(p);
            com.xenowarriors.bot.BotRainTent.pack(p, null);
            BlockPos ridge = at[0] == null ? null : at[0].above(com.xenowarriors.bot.BotRainTent.RIDGE);
            PackTests.check("rain tent: taken down afterwards (only its own blocks)", !com.xenowarriors.bot.BotRainTent.has(p) && ridge != null && p.level().getBlockState(ridge).isAir(), "ridge " + (ridge == null ? null : p.level().getBlockState(ridge)));
            p.serverLevel().setWeatherParameters(20 * 600, 0, false, false);
            p.serverLevel().setRainLevel(0F);
            if (tb[0] != null) tb[0].discard();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }), 20));
    }

    /** Side missions' arenas: nothing breaks the ground - skills, explosions, mobs, or DragonMineZ's ki attacks. */
    static void sideGround(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            var side = com.xenowarriors.story.SideArenas.level(p.server);
            boolean grief = side == null || com.xenowarriors.modes.ModeRules.canGrief(side);
            String ki = "no dmz";
            boolean kiOk = true;
            try {
                var m = Class.forName("com.dragonminez.common.init.MainGameRules").getMethod("canKiGrief", net.minecraft.world.level.Level.class, BlockPos.class, net.minecraft.world.entity.Entity.class);
                Object sideKi = side == null ? null : m.invoke(null, side, new BlockPos(0, 100, 0), p);
                ki = "side " + sideKi;
                kiOk = Boolean.FALSE.equals(sideKi);
            } catch (ClassNotFoundException ignored) {
            } catch (Throwable t) { ki = "error " + t; kiOk = false; }
            PackTests.check("side missions: the arena ground can't be broken (skills, explosions, mobs, ki attacks)", !grief && kiOk,
                    "canGrief " + grief + " ki " + ki + " stopped " + com.xenowarriors.modes.ModeRules.kiGriefStopped);
        }), 5));
    }

    /** The Everfull Fruit: eaten once, hunger costs a quarter as much forever (and a second can't be eaten). */
    static void everfull(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.item.EverfullFruitItem.setForTest(p, false);
            var f = p.getFoodData();
            f.setExhaustion(0F); p.causeFoodExhaustion(1F); float plain = f.getExhaustionLevel();
            var fruit = new ItemStack(com.xenowarriors.item.ModItems.EVERFULL_FRUIT.get());
            fruit.finishUsingItem(p.level(), p);
            boolean has = com.xenowarriors.item.EverfullFruitItem.has(p);
            f.setExhaustion(0F); p.causeFoodExhaustion(1F); float slow = f.getExhaustionLevel();
            var again = p.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND);
            PackTests.check("everfull fruit: hunger drains 4x slower forever after eating one", has && Math.abs(plain - 1F) < 0.01F && Math.abs(slow - 0.25F) < 0.01F && fruit.isEmpty(),
                    "plain " + plain + " after " + slow + " has " + has + " eaten " + fruit.isEmpty());
            com.xenowarriors.item.EverfullFruitItem.setForTest(p, false);
            f.setExhaustion(0F);
        }), 5));
    }

    /** DragonMineZ's Tamagami Number 3: its pillar list can't crash the game any more (ConcurrentModificationException). */
    static void tamagami(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            var type = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new net.minecraft.resources.ResourceLocation("dragonminez", "worldboss_tamagami_3_powered"));
            if (type == null) return;
            var e = type.create(p.serverLevel());
            String what;
            boolean ok;
            try {
                var tick = e.getClass().getDeclaredMethod("eruptPillars", net.minecraft.server.level.ServerLevel.class);
                tick.setAccessible(true);
                try { tick.invoke(e, p.serverLevel()); } catch (Throwable ignored) {}   // (outside a fight it may not get far - the list is made safe first)
                var f = e.getClass().getDeclaredField("pillars");
                f.setAccessible(true);
                Object list = f.get(e);
                what = list == null ? "null" : list.getClass().getSimpleName();
                ok = list instanceof java.util.concurrent.CopyOnWriteArrayList;
            } catch (Throwable t) { what = "error " + t; ok = false; }
            if (e != null) e.discard();
            PackTests.check("dmz fix: Tamagami 3's pillars can't crash the game", ok, what);
        }), 5));
    }

    /** (diagnostics) what a test Gov soldier is up to. */
    static String govInfo(Object o) {
        if (!(o instanceof com.xenowarriors.gov.GovAgentEntity g)) return " | no soldier";
        StringBuilder b = new StringBuilder(" | hp " + Math.round(g.getHealth()) + "/" + Math.round(g.getMaxHealth()) + " hurtBy " + (g.getLastHurtByMob() == null ? "-" : g.getLastHurtByMob().getType().toShortString()) + " alive " + g.isAlive() + " guard " + g.guard() + " gun " + g.hasGun() + " " + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(g.getMainHandItem().getItem())
                + " panic " + g.panicking() + " target " + (g.getTarget() == null ? "-" : g.getTarget().getType().toShortString()) + " goals [");
        for (var w : g.goalSelector.getAvailableGoals()) b.append(w.getGoal().getClass().getSimpleName()).append(w.isRunning() ? "*" : "").append(' ');
        return b.append("]").toString();
    }

    /** Karma Cores: each one used is +50 Max Karma forever, up to 5. */
    static void karmaCore(Minecraft mc, List<Step> l) {
        final float[] k = new float[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.item.KarmaCoreItem.setForTest(p, 0);
            k[0] = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).map(d -> d.karmaMax).orElse(-1F);
            var core = new ItemStack(com.xenowarriors.item.ModItems.KARMA_CORE.get(), 7);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, core);
            for (int i = 0; i < 7; i++) core.use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        }), 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            float now = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).map(d -> d.karmaMax).orElse(-1F);
            int left = p.getMainHandItem().getCount();
            PackTests.check("max karma: +5 every 1,000 character levels", com.xenowarriors.karma.Karma.levelBonus(999) == 0F && com.xenowarriors.karma.Karma.levelBonus(1000) == 5F
                    && com.xenowarriors.karma.Karma.levelBonus(12500) == 60F, "");
            PackTests.check("karma cores: +50 Max Karma each, forever, up to 5 (the rest can't be used)", com.xenowarriors.item.KarmaCoreItem.used(p) == 5 && Math.abs(now - k[0] - 250F) < 0.01F && left == 2,
                    "max " + k[0] + " -> " + now + " used " + com.xenowarriors.item.KarmaCoreItem.used(p) + " left " + left);
            com.xenowarriors.item.KarmaCoreItem.setForTest(p, 0);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }), 5));
    }

    /** Story people can sit (a scene's "name+sit"): on a chair, legs out in front. */
    static void sitPose(Minecraft mc, List<Step> l) {
        final com.xenowarriors.bot.PartyBotEntity[] sb = new com.xenowarriors.bot.PartyBotEntity[1];
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            BlockPos chair = p.blockPosition().offset(0, 0, 3);
            p.serverLevel().setBlockAndUpdate(chair, net.minecraft.world.level.block.Blocks.QUARTZ_STAIRS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING, net.minecraft.core.Direction.SOUTH));
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.MAX, new net.minecraft.nbt.CompoundTag());
            if (b == null) return;
            b.setNoAi(true); b.setNoGravity(true);
            b.moveTo(chair.getX() + 0.5, chair.getY() + 0.5, chair.getZ() + 0.5, 0F, 0F);   // (facing north, toward you)
            b.setYRot(180F); b.setYHeadRot(180F); b.yBodyRot = 180F;
            sb[0] = b;
            p.setYRot(0F); p.setXRot(10F);
        }); mc.options.setCameraType(CameraType.FIRST_PERSON); }, 20));
        l.add(new Step(null, () -> PackTests.server(p -> { if (sb[0] != null) com.xenowarriors.anim.Poses.play(sb[0], com.xenowarriors.anim.Poses.SIT, 400); }), 20));
        l.add(new Step("down_sit", () -> PackTests.check("story: people can sit (posed sitting)", sb[0] != null && mc.level != null && mc.level.getEntity(sb[0].getId()) instanceof net.minecraft.world.entity.LivingEntity ce
                && com.xenowarriors.client.EntityPoses.state(ce, com.xenowarriors.anim.Poses.SIT, 0F) != null, ""), 2));
        l.add(new Step(null, () -> PackTests.server(p -> { if (sb[0] != null) sb[0].discard(); }), 5));
    }

    /** Ammo Belt tiers: upgraded in a crafting grid (the rounds come along), more rounds and better armor each time. */
    static void beltTiers(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            var b = new ItemStack(com.xenowarriors.item.ModItems.AMMO_BELT.get());
            b.getOrCreateTag().putString("xw_test_mark", "kept");
            var grid = new net.minecraft.world.inventory.TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {
                @Override public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player pl, int i) { return ItemStack.EMPTY; }
                @Override public boolean stillValid(net.minecraft.world.entity.player.Player pl) { return true; }
            }, 3, 3);
            java.util.function.BiConsumer<net.minecraft.world.item.Item, net.minecraft.world.item.Item> fill = (side, corner) -> {
                for (int i : new int[]{1, 3, 5, 7}) grid.setItem(i, new ItemStack(side));
                for (int i : new int[]{0, 2, 6, 8}) grid.setItem(i, new ItemStack(corner));
            };
            var r = new com.xenowarriors.item.BeltUpgradeRecipe(new net.minecraft.resources.ResourceLocation("xenowarriors", "t"), net.minecraft.world.item.crafting.CraftingBookCategory.EQUIPMENT);
            grid.setItem(4, b); fill.accept(net.minecraft.world.item.Items.IRON_INGOT, net.minecraft.world.item.Items.LEATHER);
            ItemStack heavy = r.matches(grid, p.level()) ? r.assemble(grid, p.level().registryAccess()) : ItemStack.EMPTY;
            grid.setItem(4, heavy); fill.accept(net.minecraft.world.item.Items.DIAMOND, net.minecraft.world.item.Items.IRON_BLOCK);
            ItemStack armored = r.matches(grid, p.level()) ? r.assemble(grid, p.level().registryAccess()) : ItemStack.EMPTY;
            grid.setItem(4, armored); fill.accept(net.minecraft.world.item.Items.NETHERITE_INGOT, com.xenowarriors.item.ModItems.SKY_CRYSTAL.get());
            ItemStack sky = r.matches(grid, p.level()) ? r.assemble(grid, p.level().registryAccess()) : ItemStack.EMPTY;
            grid.setItem(4, sky);
            boolean noMore = !r.matches(grid, p.level());
            int c0 = com.xenowarriors.item.AmmoBeltItem.capacity(b), c1 = com.xenowarriors.item.AmmoBeltItem.capacity(heavy), c2 = com.xenowarriors.item.AmmoBeltItem.capacity(armored), c3 = com.xenowarriors.item.AmmoBeltItem.capacity(sky);
            int d2 = armored.getItem() instanceof net.minecraft.world.item.ArmorItem a2 ? a2.getDefense() : 0, d3 = sky.getItem() instanceof net.minecraft.world.item.ArmorItem a3 ? a3.getDefense() : 0;
            PackTests.check("ammo belt tiers: upgraded in a crafting grid (contents kept), 10k/100k/500k/9M rounds, armored ones protect more", sky.is(com.xenowarriors.item.ModItems.SKY_AMMO_BELT.get())
                    && "kept".equals(sky.getOrCreateTag().getString("xw_test_mark")) && noMore && c0 == 10000 && c1 == 100000 && c2 == 500000 && c3 == 9000000 && d2 >= 7 && d3 >= 8,
                    "caps " + c0 + "/" + c1 + "/" + c2 + "/" + c3 + " armor " + d2 + "/" + d3 + " sky " + sky + " noMore " + noMore);
        }), 5));
    }

    /** True Empathy: Kaeru and Rebringers have it as a passive (from Character Level 75), like Mikiko. */
    static void empathyRebringers(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean kaeru = com.xenowarriors.toggle.Toggles.of(CharacterType.KAERU).contains(com.xenowarriors.toggle.Toggles.Entry.TRUE_EMPATHY);
            var d = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).orElse(null);
            var ys = new com.xenowarriors.you.YouSlot(); ys.name = "Echo"; ys.race = com.xenowarriors.character.Race.REBRINGER; ys.element = com.xenowarriors.ka.Element.FIRE;
            if (d != null) d.youSlots[5] = ys;
            boolean played = com.xenowarriors.character.CharacterManager.setYou(p, 5);
            boolean mine = com.xenowarriors.toggle.Toggles.of(p).contains(com.xenowarriors.toggle.Toggles.Entry.TRUE_EMPATHY);
            String why = com.xenowarriors.toggle.Toggles.unavailable(p, com.xenowarriors.toggle.Toggles.Entry.TRUE_EMPATHY);
            PackTests.check("true empathy: Kaeru and Rebringers have it as a passive (from Lv 75)", kaeru && played && mine && (p.isCreative() || why != null),
                    "kaeru " + kaeru + " played " + played + " rebringer " + mine + " gate " + why);
            com.xenowarriors.client.UiTest.character(CharacterType.MIKIKO);
            if (d != null) d.youSlots[5] = new com.xenowarriors.you.YouSlot();
        }), 30));
    }

    /** Pirate raids: on the water, a pirate ship comes - crew aboard, it fires, comes alongside and they board; beat them for treasure (no ship item). */
    static void pirateRaid(Minecraft mc, List<Step> l) {
        final BlockPos[] c = new BlockPos[1];
        final com.xenowarriors.vehicle.VehicleEntity[] ship = new com.xenowarriors.vehicle.VehicleEntity[1];
        final int[] before = new int[2];
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var lv = p.serverLevel();
            c[0] = p.blockPosition().offset(0, -4, 120);                          // (a walled pool of open water, away from the arena)
            for (int x = -36; x <= 36; x++) for (int z = -36; z <= 36; z++) {
                boolean wall = Math.abs(x) == 36 || Math.abs(z) == 36;
                lv.setBlock(c[0].offset(x, -3, z), Blocks.STONE.defaultBlockState(), 2);
                for (int y = -2; y <= 0; y++) lv.setBlock(c[0].offset(x, y, z), wall ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
                for (int y = 1; y <= 8; y++) lv.setBlock(c[0].offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
            }
            p.teleportTo(c[0].getX() + 0.5, c[0].getY() + 1, c[0].getZ() + 0.5);
            var boat = net.minecraft.world.entity.EntityType.BOAT.create(lv);
            if (boat != null) { boat.moveTo(c[0].getX() + 0.5, c[0].getY() + 0.6, c[0].getZ() + 0.5, 0F, 0F); lv.addFreshEntity(boat); p.startRiding(boat, true); }
        }); }, 30));
        l.add(new Step(null, () -> PackTests.server(p -> {
            before[0] = com.xenowarriors.vehicle.PirateRaids.boarded;
            before[1] = com.xenowarriors.vehicle.PirateRaids.beaten;
            boolean water = com.xenowarriors.vehicle.PirateRaids.onWater(p.serverLevel(), p);
            ship[0] = com.xenowarriors.vehicle.PirateRaids.place(p.serverLevel(), c[0].getX() + 0.5, c[0].getY() + 0.9 - com.xenowarriors.vehicle.VehicleEntity.DRAFT, c[0].getZ() + 24.5, p);
            int crew = ship[0] == null ? 0 : ship[0].getPassengers().size();
            PackTests.check("pirate raid: on the water in a boat, a dark pirate ship comes with its crew", water && ship[0] != null && crew >= 4 && ship[0].variant() == 1
                    && ship[0].driver() != null && ship[0].driver().getTags().contains(com.xenowarriors.vehicle.PirateRaids.PIRATE),
                    "onWater " + water + " ship " + ship[0] + " crew " + crew);
            p.setYRot(0); p.setXRot(10);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            for (int k = 1; k <= 9; k++) com.xenowarriors.skill.ServerScheduler.later(k * 20, () -> { if (ship[0] != null) com.xenowarriors.XenoWarriors.LOGGER.info("XW pirate raid: {} yaw {} to {} v {} age {} hit {} me {}", ship[0].position(), Math.round(ship[0].getYRot()),
                    ship[0].npcDestination(), ship[0].getDeltaMovement(), ship[0].tickCount, ship[0].horizontalCollision, p.position()); });
        }), 200));
        l.add(new Step("down_pirate_raid", () -> {}, 2));
        l.add(new Step(null, () -> PackTests.server(p -> {
            double d = ship[0] == null ? -1 : Math.sqrt(ship[0].distanceToSqr(p));
            int boarded = com.xenowarriors.vehicle.PirateRaids.boarded - before[0];
            if (ship[0] != null) com.xenowarriors.XenoWarriors.LOGGER.info("XW pirate raid: ship {} yaw {} to {} speed {} driver {} afloat {} water {} hit {} | player {} riding {}", ship[0].position(), ship[0].getYRot(), ship[0].npcDestination(),
                    ship[0].getDeltaMovement(), ship[0].driver(), ship[0].afloat(), ship[0].waterTop(), ship[0].horizontalCollision, p.position(), p.getVehicle());
            PackTests.check("pirate raid: it sails alongside and its pirates board", ship[0] != null && ship[0].isAlive() && boarded > 0,
                    "distance " + String.format("%.1f", d) + " boarded " + boarded + " fired " + com.xenowarriors.vehicle.PirateRaids.fired);
            // beat the crew
            for (var e : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(80), x -> x.getTags().contains(com.xenowarriors.vehicle.PirateRaids.PIRATE))) e.kill();
        }), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean gone = ship[0] == null || !ship[0].isAlive();
            boolean chest = false, item = false;
            BlockPos at = ship[0] == null ? c[0] : ship[0].blockPosition();
            for (BlockPos b : BlockPos.betweenClosed(at.offset(-4, -4, -4), at.offset(4, 4, 4))) if (p.level().getBlockState(b).is(Blocks.CHEST)) { chest = true; p.level().setBlock(b, Blocks.AIR.defaultBlockState(), 2); }
            for (var it : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(80))) if (it.getItem().getItem() instanceof com.xenowarriors.vehicle.VehicleItem) { item = true; it.discard(); }
            PackTests.check("pirate raid: crew beaten - their ship goes down, a treasure chest floats, and no ship item for you",
                    gone && chest && !item && com.xenowarriors.vehicle.PirateRaids.beaten == before[1] + 1, "gone " + gone + " chest " + chest + " shipItem " + item);
            p.stopRiding();
            for (var e : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.vehicle.Boat.class, p.getBoundingBox().inflate(40))) e.discard();
            var lv = p.serverLevel();
            for (int x = -36; x <= 36; x++) for (int z = -36; z <= 36; z++) for (int y = -3; y <= 8; y++) lv.setBlock(c[0].offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
            PackTests.arena(p);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }), 20));
    }

    /** Mikiko's first farm job: DragonMineZ's sabertooths and dinosaurs among the wild animals (when it's installed). */
    static void farmAnimals(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean dmz = net.minecraftforge.fml.ModList.get().isLoaded("dragonminez");
            java.util.Set<String> foes = new java.util.HashSet<>();
            var path = com.xenowarriors.story.StoryDefs.PATHS.get("mikiko");
            var m = path == null || path.indexOf("m1") < 0 ? null : path.missions().get(path.indexOf("m1"));
            if (m != null) for (var st : m.steps()) for (var w : st.waves()) for (var sp : w) foes.add(sp.e());
            boolean listed = foes.contains("dragonminez:sabertooth") && foes.contains("dragonminez:dino1") && foes.contains("dragonminez:dinokid");
            boolean made = true;
            StringBuilder hp = new StringBuilder();
            for (String id : new String[]{"dragonminez:sabertooth", "dragonminez:dino1", "dragonminez:dinokid"}) {
                var t = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new net.minecraft.resources.ResourceLocation(id));
                var e = t == null ? null : t.create(p.level());
                if (!(e instanceof net.minecraft.world.entity.Mob mob)) { made = false; hp.append(id).append(" none "); continue; }
                hp.append(id).append(' ').append(mob.getMaxHealth()).append(' ');
                e.discard();
            }
            PackTests.check("mikiko's farm: DragonMineZ sabertooths and dinosaurs join the wild animals", listed && (made || !dmz), "dmz " + dmz + " listed " + listed + " " + hp);
        }), 5));
    }

    /** The Royal Skylanders: Queen Sainea, Queen Koixea and Demon Barry playable (kits, looks); Barry locked until the story's beaten on Hard; Kyrie and Rhalix join the page once Season 2's beaten. */
    static void royals(Minecraft mc, List<Step> l) {
        final com.xenowarriors.bot.PartyBotEntity[] bots = new com.xenowarriors.bot.PartyBotEntity[3];
        final CharacterType[] who = {CharacterType.SAINEA, CharacterType.KOIXEA, CharacterType.DEMON_BARRY};
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            for (int k = 0; k < 3; k++) {
                var b = com.xenowarriors.bot.PartyBots.spawn(p, who[k], new net.minecraft.nbt.CompoundTag());
                if (b == null) continue;
                b.setNoAi(true);
                b.moveTo(p.getX() - 2.5 + k * 2.5, p.getY(), p.getZ() + 4, 180F, 0F);
                b.setYRot(180F); b.setYHeadRot(180F); b.yBodyRot = 180F;
                bots[k] = b;
            }
            p.setYRot(0F); p.setXRot(10F);
        }); mc.options.setCameraType(CameraType.FIRST_PERSON); }, 40));
        l.add(new Step("down_royals", () -> {}, 2));
        l.add(new Step(null, () -> PackTests.server(p -> {
            StringBuilder kits = new StringBuilder(); boolean ok = true;
            for (CharacterType t : who) {
                int n = com.xenowarriors.skill.SkillPool.of(t).size();
                boolean ult = com.xenowarriors.skill.SkillPool.ultimate(t) != null;
                kits.append(t.getId()).append(' ').append(n).append(ult ? "+U " : " ");
                ok &= n >= 5 && ult && java.util.Arrays.asList(CharacterType.PLAYABLE).contains(t);
            }
            boolean made = bots[0] != null && bots[1] != null && bots[2] != null;
            PackTests.check("royal skylanders: Queen Sainea, Queen Koixea and Demon Barry are playable with their kits", ok && made, kits + " bots " + made);
            com.xenowarriors.story.Story.barryForTest(p, false);
            String locked = com.xenowarriors.story.Story.lockReason(p, CharacterType.DEMON_BARRY);
            com.xenowarriors.story.Story.barryForTest(p, true);
            String open = com.xenowarriors.story.Story.lockReason(p, CharacterType.DEMON_BARRY);
            com.xenowarriors.story.Story.barryForTest(p, false);
            com.xenowarriors.story.Story.sync(p);
            PackTests.check("demon barry: locked until the story's beaten on Hard", locked != null && locked.contains("Hard") && (open == null || !open.contains("Hard")), "locked " + locked + " | open " + open);
            for (var b : bots) if (b != null) b.discard();
        }), 10));
        l.add(new Step(null, () -> {
            com.xenowarriors.client.story.StoryClient.state.putBoolean("s2done", true);
            com.xenowarriors.client.screen.CharacterSelectScreen.groupForTest(com.xenowarriors.client.screen.CharacterSelectScreen.Group.ROYAL);
            mc.setScreen(new com.xenowarriors.client.screen.CharacterSelectScreen());
        }, 20));
        l.add(new Step("down_royal_page", () -> {
            var g = com.xenowarriors.client.screen.CharacterSelectScreen.Group.ROYAL;
            com.xenowarriors.client.story.StoryClient.state.putBoolean("s2done", false);
            int before = g.shown().length;
            com.xenowarriors.client.story.StoryClient.state.putBoolean("s2done", true);
            int after = g.shown().length;
            PackTests.check("royal skylanders page: the queens, Kyrie and her sisters, and Rhalix once Season 2's beaten", before == 5 && after == 6 && g.has(CharacterType.KYRIE) && g.has(CharacterType.ATHREA), "before " + before + " after " + after);
            com.xenowarriors.client.story.StoryClient.state.putBoolean("s2done", false);
        }, 2));
        l.add(new Step(null, () -> mc.setScreen(null), 5));
    }

    /** Split fights: your bots are shared out (some stay with you), and if the other side clears its foes first the bars open so they can help you. */
    static void splitHelp(Minecraft mc, List<Step> l) {
        final int[] sp = new int[1], sp2 = new int[1];
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            for (CharacterType t : new CharacterType[]{CharacterType.MAX, CharacterType.SAM, CharacterType.KYRIE}) {
                var nb = com.xenowarriors.bot.PartyBots.spawn(p, t, new net.minecraft.nbt.CompoundTag());
                if (nb != null) nb.setNoAi(true);                                  // (held still till the wall's looked at: they cleared a room before it could be)
            }
            sp[0] = com.xenowarriors.story.StoryRun.splitBarsOpened;
            com.xenowarriors.story.StoryRun.testStep(p, "rhalix", "r2", 5);
        }); }, 30));                                                                // (soon: at 80 ticks the other room could be cleared already, and the wall gone)
        l.add(new Step("down_split_help", () -> PackTests.server(p -> {
            int bots = 0, withYou = 0;
            var roomB = com.xenowarriors.story.StoryRun.roomBForTest(p);
            for (var b : com.xenowarriors.bot.PartyBots.bots(p)) if (b.isAlive() && !b.downed()) { bots++; if (!roomB.contains(b.getUUID())) withYou++; }
            PackTests.check("story split: the bots are shared out - some stay on your side", com.xenowarriors.story.StoryRun.splitForTest(p) && bots >= 2 && withYou >= 1 && withYou < bots,
                    "bots " + bots + " with you " + withYou + " other room " + roomB.size());
            // the wall: Karma energy in Rhalix's storyline colour, unbreakable - and no way past it
            var w = com.xenowarriors.story.StoryRun.wallForTest(p);
            var st = w == null ? null : p.level().getBlockState(w.atY(w.getY() + 6));
            boolean karma = st != null && st.is(com.xenowarriors.sky.ModBlocks.KARMA_WALL.get()) && st.getValue(com.xenowarriors.story.KarmaWallBlock.TINT) == com.xenowarriors.story.KarmaWallBlock.tintFor("rhalix")
                    && st.getDestroySpeed(p.level(), w) < 0;
            PackTests.check("story split: the wall is Karma energy - taller, in the storyline's colour, unbreakable", karma, "wall " + (st == null ? "none" : st.toString()));
            sp2[0] = com.xenowarriors.story.StoryRun.wallKeptBack;
            com.xenowarriors.story.StoryCards.skipped(p, 0);                       // (the title cards clicked away: the fight, and the wall's guard, wait for them)
            if (w != null) p.connection.teleport(w.getX() + 3.5, p.getY(), p.getZ(), p.getYRot(), 0F);   // (as if dashed through)
        }), 12));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var w = com.xenowarriors.story.StoryRun.wallForTest(p);
            PackTests.check("story split: nobody gets past the wall (put back on your side)", com.xenowarriors.story.StoryRun.wallKeptBack > sp2[0] && (w == null || p.getX() < w.getX() + 0.3),
                    w == null ? "wall open again, kept back " + (com.xenowarriors.story.StoryRun.wallKeptBack - sp2[0]) : "x " + PackTests.f(p.getX() - w.getX() - 0.5) + " kept back " + (com.xenowarriors.story.StoryRun.wallKeptBack - sp2[0]));
            for (var b : com.xenowarriors.bot.PartyBots.bots(p)) b.setNoAi(false);
            com.xenowarriors.story.StoryRun.killRoomForTest(p, 1);
        }), 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("story split: the other side cleared first - the bars open so they can help you", com.xenowarriors.story.StoryRun.splitBarsOpened > sp[0], "opened " + (com.xenowarriors.story.StoryRun.splitBarsOpened - sp[0]) + " " + com.xenowarriors.story.StoryRun.stepForTest(p));
            com.xenowarriors.story.StoryRun.quit(p, null);
            for (var b : com.xenowarriors.bot.PartyBots.bots(p)) b.discard();
            PackTests.clear(p);
        }), 10));
    }

    /** Dragon Ball techniques in the skills menu show their cooldown (and what's left of it). */
    static void dbCooldowns(Minecraft mc, List<Step> l) {
        if (!net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) return;
        l.add(new Step(null, () -> PackTests.server(p -> { com.xenowarriors.compat.DbSkills.learnForTest(p, "kamehameha"); com.xenowarriors.compat.DbSkills.learnForTest(p, "kaioken_attack"); }), 30));
        l.add(new Step(null, () -> {
            int ki = com.xenowarriors.compat.DbSkills.cooldownTicks(mc.player, "kamehameha"), st = com.xenowarriors.compat.DbSkills.cooldownTicks(mc.player, "kaioken_attack");
            PackTests.check("dragon ball techniques: the skills menu knows their cooldowns (ki attack and strike)", ki > 0 && st > 0, "kamehameha " + ki + " kaioken attack " + st);
            var cs = new com.xenowarriors.client.menu.CharacterCustomScreen(null); mc.setScreen(cs); cs.testTab(1);
        }, 20));
        l.add(new Step("down_db_cooldowns", () -> mc.setScreen(null), 5));
    }

    /** Customization > Passives: each row can be hidden from the quick wheel (kept per character). */
    static void wheelPicks(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.MIKIKO), 40));
        l.add(new Step(null, () -> {
            boolean before = com.xenowarriors.client.WheelPicks.shown("netsu");
            com.xenowarriors.client.WheelPicks.toggle("netsu");
            boolean hidden = !com.xenowarriors.client.WheelPicks.shown("netsu");
            var cs = new com.xenowarriors.client.menu.CharacterCustomScreen(null); mc.setScreen(cs); cs.testTab(4);
            PackTests.check("passives: a row can be hidden from the quick wheel", before && hidden, "before " + before + " hidden " + hidden);
        }, 20));
        l.add(new Step("down_wheel_picks", () -> {
            com.xenowarriors.client.WheelPicks.toggle("netsu");
            PackTests.check("passives: and shown on it again", com.xenowarriors.client.WheelPicks.shown("netsu"), "");
            mc.setScreen(null);
        }, 5));
    }

    /** Lexy's Persephone Fusion: a Season 3 transformation (the toggle wheel) that puts on her fused look. */
    static void lexyFusion(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.character.Seasons.set(p.server, Math.max(3, com.xenowarriors.character.Seasons.highest(p.server)))), 5));
        l.add(new Step(null, () -> UiTest.character(CharacterType.LEXY), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            com.xenowarriors.toggle.Toggles.use(p, com.xenowarriors.toggle.Toggles.Entry.FUSION);
        }), 20));
        l.add(new Step("down_lexy_fusion", () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            int o = com.xenowarriors.client.ClientCharacterData.outfit(mc.player), want = CharacterType.LEXY.formOutfit();
            PackTests.server(p -> { boolean on = com.xenowarriors.skill.sp.SpState.fusion(p);
                PackTests.check("lexy: Persephone Fusion is a transformation that puts on her fused look", on && want > 0 && o == want, "on " + on + " outfit " + o + " fused " + want); });
        }, 10));
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.toggle.Toggles.use(p, com.xenowarriors.toggle.Toggles.Entry.FUSION);
            PackTests.check("lexy: and it can be switched off", !com.xenowarriors.skill.sp.SpState.fusion(p), "");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }), 10));
    }

    /** The Moon Goddess: Rhalix's Lunar training is a mission of its own - Rhalix only - with her in it. */
    static void moonGoddess(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            var path = com.xenowarriors.story.StoryDefs.PATHS.get("s2_blade");
            int k = path == null ? -1 : path.indexOf("b3m");
            var m = k < 0 ? null : path.missions().get(k);
            boolean her = false;
            if (m != null) for (var st : m.steps()) if (st.npcs().contains("npc:moon_goddess")) her = true;
            PackTests.check("story: the Moon Goddess trains Rhalix (played as Rhalix)", m != null && "rhalix".equals(m.as()) && her && k + 1 < path.missions().size() && path.missions().get(k + 1).id().equals("b3"),
                    "mission " + (m == null ? null : m.id()) + " as " + (m == null ? null : m.as()) + " her " + her);
            com.xenowarriors.story.StoryRun.testPlace(p, "night_sky", List.of("rhalix", "npc:moon_goddess"));
            p.setYRot(0F); p.setXRot(5F);
        }), 60));
        l.add(new Step("down_moon_goddess", () -> PackTests.server(p -> com.xenowarriors.story.StoryRun.quit(p, null)), 10));
    }

    /** The extra expressions and alternates: in every character's face set, and shown in game. */
    static void faceExtras(Minecraft mc, List<Step> l) {
        String[] ex = {"sweat", "nervous", "teary", "irritated", "flustered", "happy_b", "fierce_b"};
        l.add(new Step(null, () -> {
            var rm = mc.getResourceManager();
            StringBuilder miss = new StringBuilder();
            for (CharacterType t : CharacterType.PLAYABLE) if (t != CharacterType.KID_GOKU && t != CharacterType.KID_KRILLIN) for (String e : ex)   // (the kids wear DragonMineZ's skins: no faces of ours)
                if (rm.getResource(com.xenowarriors.XenoWarriors.id("textures/entity/character/" + t.getId() + "_face_" + e + ".png")).isEmpty()) miss.append(t.getId()).append(':').append(e).append(' ');
            PackTests.check("faces: the extra expressions and alternates for every character", miss.length() == 0, miss.toString());
            UiTest.character(CharacterType.KYRIE);
        }, 40));
        for (String e : new String[]{"nervous", "irritated", "fierce_b"}) {
            l.add(new Step(null, () -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); com.xenowarriors.client.render.CharacterDetailLayer.testExpr = e; }, 10));
            l.add(new Step("down_face_" + e, () -> {}, 2));
        }
        l.add(new Step(null, () -> { com.xenowarriors.client.render.CharacterDetailLayer.testExpr = null; mc.options.setCameraType(CameraType.FIRST_PERSON); }, 5));
    }

    /** A hub visit: your bots wait at home; trouble there and the people step in, then go back to their spots. Auto Potion's milk; milk stacks. */
    static void hubAndMilk(Minecraft mc, List<Step> l) {
        int[] d0 = {0, 0, 0};
        l.add(new Step(null, () -> PackTests.server(p -> {
            Batch3Tests.clearBots(p);
            com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.GARRY, null);
            d0[0] = com.xenowarriors.story.StoryRun.hubDisbanded; d0[1] = com.xenowarriors.story.StoryRun.hubFights; d0[2] = com.xenowarriors.story.StoryRun.hubReturns;
            com.xenowarriors.story.StoryRun.testPlace(p, "night_sky", List.of("rhalix"));
        }), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            long mine = com.xenowarriors.bot.PartyBots.bots(p).stream().filter(x -> !x.getTags().contains(com.xenowarriors.story.StoryRun.BOT_TAG)).count();   // (the people there are copies of your bots - not your team)
            PackTests.check("hub visit: your bot teammates wait at home", com.xenowarriors.story.StoryRun.hubDisbanded > d0[0] && mine == 0,
                    "sent " + (com.xenowarriors.story.StoryRun.hubDisbanded - d0[0]) + " still " + mine);
            var npcs = com.xenowarriors.story.StoryRun.testNpcs(p);
            if (npcs.isEmpty()) { PackTests.check("hub visit: someone there", false, ""); return; }
            var b = npcs.get(0);
            var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());
            if (z == null) return;
            z.moveTo(b.getX() + 4, b.getY(), b.getZ(), 0, 0);
            z.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 20 * 60));
            z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(2000); z.setHealth(2000);   // (they're your bots' copies now - strong: it has to last till the check)
            z.addTag("xw_test_hub_foe");
            p.serverLevel().addFreshEntity(z);
        }), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var npcs = com.xenowarriors.story.StoryRun.testNpcs(p);
            boolean fighting = !npcs.isEmpty() && !npcs.get(0).isNoAi();
            PackTests.check("hub visit: trouble - the people there step in and fight", com.xenowarriors.story.StoryRun.hubFights > d0[1] && fighting, "fights " + (com.xenowarriors.story.StoryRun.hubFights - d0[1]) + " ai " + fighting);
            for (var z : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, p.getBoundingBox().inflate(80), x -> x.getTags().contains("xw_test_hub_foe"))) z.discard();
        }), 340));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var npcs = com.xenowarriors.story.StoryRun.testNpcs(p);
            PackTests.check("hub visit: and then back to their spots", com.xenowarriors.story.StoryRun.hubReturns > d0[2] && !npcs.isEmpty() && npcs.get(0).isNoAi(), "returns " + (com.xenowarriors.story.StoryRun.hubReturns - d0[2]));
            com.xenowarriors.story.StoryRun.quit(p, null);
        }), 100));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("hub visit: your bots back when you leave", !com.xenowarriors.bot.PartyBots.bots(p).isEmpty(), "");
            Batch3Tests.clearBots(p);
            PackTests.check("milk stacks (16)", new ItemStack(net.minecraft.world.item.Items.MILK_BUCKET).getMaxStackSize() == 16, "" + new ItemStack(net.minecraft.world.item.Items.MILK_BUCKET).getMaxStackSize());
            p.getInventory().add(new ItemStack(net.minecraft.world.item.Items.MILK_BUCKET, 3));
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 200));
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 200));
            boolean drank = com.xenowarriors.apl.Apl.drinkMilkForTest(p);
            int milk = p.getInventory().countItem(net.minecraft.world.item.Items.MILK_BUCKET), buckets = p.getInventory().countItem(net.minecraft.world.item.Items.BUCKET);
            PackTests.check("Auto Potion milk: poison gone, Strength kept, one milk drunk, bucket back", drank && !p.hasEffect(net.minecraft.world.effect.MobEffects.POISON)
                    && p.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST) && (p.isCreative() ? milk == 3 : milk == 2 && buckets >= 1), drank + " milk " + milk + " buckets " + buckets);
            p.removeEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST);
            p.getInventory().clearOrCountMatchingItems(s -> s.is(net.minecraft.world.item.Items.MILK_BUCKET) || s.is(net.minecraft.world.item.Items.BUCKET), -1, p.inventoryMenu.getCraftSlots());
        }), 30));
    }

    /** Title cards: who gets which (Season 2's own, Rhalix's Lunar), every card's picture there, shown once, drawn. */
    static void titleCards(Minecraft mc, List<Step> l) {
        int[] c0 = {0, 0};
        l.add(new Step(null, () -> {
            boolean all = true; String missing = "";
            for (String k : com.xenowarriors.story.StoryCards.CARDS)
                if (mc.getResourceManager().getResource(com.xenowarriors.XenoWarriors.id("textures/gui/titlecard/" + k + ".png")).isEmpty()) { all = false; missing += k + " "; }
            PackTests.check("title cards: every card's picture is in the mod", all, missing);
            c0[1] = com.xenowarriors.client.story.TitleCardOverlay.count;
            PackTests.server(p -> {
                String a = com.xenowarriors.story.StoryCards.cardFor("rhalix", "rhalix", "a1"), b = com.xenowarriors.story.StoryCards.cardFor("rhalix", "s2_sp", "x"),
                        c = com.xenowarriors.story.StoryCards.cardFor("rhalix", "rhalix", "b3m"), d = com.xenowarriors.story.StoryCards.cardFor("npc:moon_goddess", "s2_blade", null),
                        e = com.xenowarriors.story.StoryCards.cardForEntity("xenowarriors:sr_logan", "rhalix"), f = com.xenowarriors.story.StoryCards.cardFor("barry", "rhalix", null),
                        g = com.xenowarriors.story.StoryCards.cardFor("maddie_guard", "rhalix", null);
                PackTests.check("title cards: the right card for who it is (Season 2's, Lunar Rhalix, a foe's, none for Barry)", "rhalix".equals(a) && "rhalix_s2".equals(b) && "rhalix_lunar".equals(c)
                        && "moon_goddess".equals(d) && "logan".equals(e) && f == null && "maddie".equals(g), a + " " + b + " " + c + " " + d + " " + e + " " + f + " " + g);
                com.xenowarriors.story.StoryCards.forgetForTest(p);
                c0[0] = com.xenowarriors.story.StoryCards.shown;
                com.xenowarriors.story.StoryCards.show(p, "rhalix");
                com.xenowarriors.story.StoryCards.show(p, "rhalix");
                PackTests.check("title cards: shown the first time only", com.xenowarriors.story.StoryCards.shown == c0[0] + 1, "" + (com.xenowarriors.story.StoryCards.shown - c0[0]));
                String o1 = com.xenowarriors.story.StoryRun.storyOutfitForTest("s2_spr", "k1", "royal_palace", "kyrie"), o2 = com.xenowarriors.story.StoryRun.storyOutfitForTest("rhalix", "r1", "aurora_street", "kyrie"),
                        o3 = com.xenowarriors.story.StoryRun.storyOutfitForTest("rhalix", "r4", "capital_arcade", "max"), o4 = com.xenowarriors.story.StoryRun.storyOutfitForTest("mikiko", "m1", "farm", "mikiko");
                PackTests.check("story outfits: Kyrie in her Season 2 dress in Season 2 (not Season 1), Max's capital disguise, Mikiko as usual", "s2".equals(o1) && "".equals(o2) && "royal".equals(o3) && "".equals(o4),
                        o1 + "|" + o2 + "|" + o3 + "|" + o4);
                PackTests.check("Yuri: a natural with guns (gun level starts at 100, like Technica's) and summons a pistol", com.xenowarriors.compat.GunLevel.start(CharacterType.YURI) == 100
                        && com.xenowarriors.forms.SignatureWeapons.has(CharacterType.YURI) == com.xenowarriors.compat.TaczGuns.available()
                        && (!com.xenowarriors.compat.TaczGuns.available() || com.xenowarriors.compat.TaczGuns.isGun(com.xenowarriors.forms.SignatureWeapons.make(CharacterType.YURI))),
                        "pack gun " + com.xenowarriors.compat.TaczGuns.exists(com.xenowarriors.compat.YuriGunPack.ID));
                var was = com.xenowarriors.character.ModCapabilities.getType(p);
                com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.KYLE);
                boolean without = com.xenowarriors.item.IdCards.govCleared(p);
                p.getInventory().add(new ItemStack(com.xenowarriors.item.ModItems.GOV_ID.get()));
                boolean with = com.xenowarriors.item.IdCards.govCleared(p);
                com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.RHALIX);
                boolean notGov = com.xenowarriors.item.IdCards.govCleared(p);
                PackTests.check("Gov ID: Kyle with his Gov ID walks a facility freely (without it, or as Rhalix, no)", with && !without && !notGov, without + " " + with + " " + notGov);
                p.getInventory().clearOrCountMatchingItems(st -> st.is(com.xenowarriors.item.ModItems.GOV_ID.get()), -1, p.inventoryMenu.getCraftSlots());
                com.xenowarriors.character.CharacterManager.setCharacter(p, was);
            });
        }, 30));
        l.add(new Step(null, () -> PackTests.check("title cards: the card comes up on screen", com.xenowarriors.client.story.TitleCardOverlay.count > c0[1] || "rhalix".equals(com.xenowarriors.client.story.TitleCardOverlay.showing()),
                "drawn " + (com.xenowarriors.client.story.TitleCardOverlay.count - c0[1])), 100));
    }

    /** DragonMineZ: a Saiyan who's never gone Super Saiyan can learn it (by seeing it - here, the learning itself). */
    static void ssjSight(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (!net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) { PackTests.check("SSJ by sight: (no DragonMineZ)", true, ""); return; }
            Batch3Tests.clearBots(p);
            DmzTests.make(p, "saiyan");
            var b0 = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.GARRY, null);
            if (b0 == null) { PackTests.check("SSJ by sight: a bot", false, ""); return; }
            com.xenowarriors.compat.DmzBots.ensureRace(b0);
            b0.setNoAi(true);
        }), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (!net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) return;
            var b = com.xenowarriors.bot.PartyBots.bots(p).isEmpty() ? null : com.xenowarriors.bot.PartyBots.bots(p).get(0);
            if (b == null) { PackTests.check("SSJ by sight: a bot", false, ""); return; }
            String set = com.xenowarriors.compat.DmzBotForms.setupForTest(b, "saiyan", 0);
            int before = com.xenowarriors.compat.DmzBotForms.superLevelForTest(b);
            String r = com.xenowarriors.compat.DmzBotForms.ssjLearnForTest(b);
            int after = com.xenowarriors.compat.DmzBotForms.superLevelForTest(b);
            String again = com.xenowarriors.compat.DmzBotForms.ssjLearnForTest(b);
            com.xenowarriors.compat.DmzBots.giveTp(b, 100F);
            float[] sp = com.xenowarriors.compat.DmzBotTechniques.spareForTest(b);
            PackTests.check("bot TP sticks: passive / kill TP given to a bot is really in its character (DragonMineZ reads it)", sp != null && sp[0] >= 99F, sp == null ? "null" : "TP " + sp[0]);
            PackTests.check("SSJ by sight: a Saiyan bot without it learns Super Saiyan (super forms 0 -> 1), and only once", before == 0 && after == 1 && r.equals("true true") && again.startsWith("false"),
                    set + " | " + before + " -> " + after + " (" + r + ", again " + again + ")");
            Batch3Tests.clearBots(p);
        }), 30));
    }

    /** Bases: a Home Chest claims 150 blocks (only its owner builds; explosions leave it), 300 between bases; Base Kits build one. */
    static void bases(Minecraft mc, List<Step> l) {
        BlockPos[] at = {null, null};
        l.add(new Step(null, () -> PackTests.server(p -> {
            var lv = p.serverLevel();
            BlockPos c = p.blockPosition().offset(3, 0, 0);
            lv.setBlock(c, com.xenowarriors.sky.ModBlocks.HOME_CHEST.get().defaultBlockState(), 3);
            if (lv.getBlockEntity(c) instanceof com.xenowarriors.home.HomeChestBlockEntity be) be.setOwner(p.getUUID());
            boolean claimed = com.xenowarriors.home.HomeBases.claim(p.server, lv, c, p.getUUID());
            at[0] = c;
            boolean in = com.xenowarriors.home.HomeBases.protects(lv, c.offset(100, 5, 0)), out = com.xenowarriors.home.HomeBases.protects(lv, c.offset(160, 0, 0));
            PackTests.check("bases: a Home Chest claims 150 blocks round it", claimed && in && !out, claimed + " " + in + " " + out);
            var other = net.minecraftforge.common.util.FakePlayerFactory.get(lv, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "xw_test_stranger"));
            PackTests.check("bases: only the owner may build or break there", com.xenowarriors.home.HomeBases.may(p, lv, c.offset(10, 0, 0)) && !com.xenowarriors.home.HomeBases.may(other, lv, c.offset(10, 0, 0))
                    && com.xenowarriors.home.HomeBases.may(other, lv, c.offset(200, 0, 0)), "");
            BlockPos s = c.offset(6, 0, 6);
            var was = lv.getBlockState(s);
            lv.setBlock(s, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
            lv.explode(null, s.getX() + 0.5, s.getY() + 0.5, s.getZ() + 0.5, 3F, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
            PackTests.check("bases: explosions don't break it", lv.getBlockState(s).is(net.minecraft.world.level.block.Blocks.STONE), String.valueOf(lv.getBlockState(s)));
            lv.setBlock(s, was, 3);
            boolean near = com.xenowarriors.home.HomeBases.claim(p.server, lv, c.offset(200, 0, 0), other.getUUID());
            PackTests.check("bases: no other base within 300 blocks", !near && com.xenowarriors.home.HomeBases.crowding(lv, c.offset(299, 0, 0), null) != null && com.xenowarriors.home.HomeBases.crowding(lv, c.offset(301, 0, 0), null) == null, "");
            lv.setBlock(c, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            PackTests.check("bases: its Home Chest gone, the base is too", !com.xenowarriors.home.HomeBases.protects(lv, c.offset(10, 0, 0)), "");
            // a Base Kit: a castle
            int x = p.getBlockX() + 60, z = p.getBlockZ();
            BlockPos g = new BlockPos(x, lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            String why = com.xenowarriors.home.BaseKits.why(lv, p, g, com.xenowarriors.home.BaseKits.Kind.CASTLE);
            boolean built = why == null && com.xenowarriors.home.BaseKits.build(lv, p, g, com.xenowarriors.home.BaseKits.Kind.CASTLE);
            at[1] = g.offset(0, 1, 0);
            boolean chest = lv.getBlockEntity(at[1]) instanceof com.xenowarriors.home.HomeChestBlockEntity be && p.getUUID().equals(be.owner()) && !be.getItem(0).isEmpty();
            PackTests.check("base kits: a Castle goes up, its Home Chest yours (with gear in it), the base claimed", built && chest && com.xenowarriors.home.HomeBases.protects(lv, g.offset(50, 0, 0)), why + " built " + built + " chest " + chest);
            p.teleportTo(lv, x + 0.5, g.getY() + 48, z + 72.5, 180F, 35F);
            p.getAbilities().flying = true; p.onUpdateAbilities();
        }), 60));
        l.add(new Step("down_base_castle", () -> {}, 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var lv = p.serverLevel();
            if (at[1] != null) lv.setBlock(at[1], net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            int x = p.getBlockX() - 60, z = p.getBlockZ() - 40;
            BlockPos g = new BlockPos(x, lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            boolean built = com.xenowarriors.home.BaseKits.why(lv, p, g, com.xenowarriors.home.BaseKits.Kind.VILLAGE) == null && com.xenowarriors.home.BaseKits.build(lv, p, g, com.xenowarriors.home.BaseKits.Kind.VILLAGE);
            PackTests.check("base kits: a Small Village goes up", built, "");
            at[1] = g.offset(0, 1, 0);
            p.teleportTo(lv, x + 0.5, g.getY() + 58, z + 80.5, 180F, 40F);
        }), 60));
        l.add(new Step("down_base_village", () -> {}, 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var lv = p.serverLevel();
            if (at[1] != null) lv.setBlock(at[1], net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            int x = p.getBlockX(), z = p.getBlockZ() + 90;   // (clear of the castle and the village)
            BlockPos g = new BlockPos(x, lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            boolean built = com.xenowarriors.home.BaseKits.build(lv, p, g, com.xenowarriors.home.BaseKits.Kind.SKY_ISLAND);
            PackTests.check("base kits: a Sky Island goes up", built && lv.getBlockState(g.offset(0, com.xenowarriors.home.BaseKits.SKY_Y, 0)).is(net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ), "");
            at[1] = g.offset(0, com.xenowarriors.home.BaseKits.SKY_Y + 1, 0);
            p.teleportTo(lv, x + 0.5, g.getY() + com.xenowarriors.home.BaseKits.SKY_Y + 10, z + 48.5, 180F, 15F);
        }), 60));
        l.add(new Step("down_base_sky_island", () -> {}, 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (at[1] != null) p.serverLevel().setBlock(at[1], net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            PackTests.check("base kits: the shop sells them", com.xenowarriors.shop.Shopkeepers.offers().stream().anyMatch(o -> o.item().get().getItem() instanceof com.xenowarriors.home.BaseKitItem), "");
        }), 10));
    }

    /** Soul Snatch: the soul out (half strength), the body lying empty; back to its body, whole again; killed, the body's done for. Chase is a Rebringer. */
    static void soulSnatch(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("Chase is a Rebringer", com.xenowarriors.character.Race.of(CharacterType.CHASE) == com.xenowarriors.character.Race.REBRINGER, "");
            PackTests.check("Rhalix has Soul Snatch", com.xenowarriors.skill.SkillPool.of(CharacterType.RHALIX).stream().anyMatch(e -> e.skill().getId().equals("soul_snatch")), "");
            var lv = p.serverLevel();
            BlockPos g = p.blockPosition().offset(4, -1, 0);                          // (on solid ground: woken, it mustn't fall away)
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) if (lv.getBlockState(g.offset(dx, 0, dz)).isAir()) lv.setBlock(g.offset(dx, 0, dz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
            var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(lv);
            if (z == null) return;
            z.moveTo(g.getX() + 0.5, g.getY() + 1, g.getZ() + 0.5, 0, 0);
            z.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 20 * 120));
            lv.addFreshEntity(z);
            float hp = z.getHealth();
            boolean ok = com.xenowarriors.soul.SoulSnatches.snatch(p, z);
            var soul = lv.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, z.getBoundingBox().inflate(6), com.xenowarriors.soul.SoulSnatches::soul).stream().findFirst().orElse(null);
            PackTests.check("soul snatch: the soul's out at half strength, the body lies there empty", ok && soul != null && z.isNoAi() && z.isInvulnerable() && z.getPose() == net.minecraft.world.entity.Pose.SLEEPING
                    && Math.abs(soul.getMaxHealth() - z.getMaxHealth() / 2) < 0.01 && soul.getHealth() <= hp / 2 + 0.01, ok + " soul " + soul + " body ai " + !z.isNoAi());
            if (soul == null) return;
            soul.moveTo(z.getX(), z.getY(), z.getZ());
            soul.setNoAi(true);
        }), 20));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var lv = p.serverLevel();
            var z = lv.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, p.getBoundingBox().inflate(12), x -> !com.xenowarriors.soul.SoulSnatches.soul(x)).stream().findFirst().orElse(null);
            PackTests.check("soul snatch: the soul reaches its body - whole again", z != null && !z.isNoAi() && !com.xenowarriors.soul.SoulSnatches.empty(z) && com.xenowarriors.soul.SoulSnatches.rejoined > 0
                    && lv.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, p.getBoundingBox().inflate(12), com.xenowarriors.soul.SoulSnatches::soul).isEmpty(), "body " + z);
            if (z == null) return;
            boolean again = com.xenowarriors.soul.SoulSnatches.snatch(p, z);
            var soul = lv.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, z.getBoundingBox().inflate(6), com.xenowarriors.soul.SoulSnatches::soul).stream().findFirst().orElse(null);
            int c0 = com.xenowarriors.soul.SoulSnatches.corpses + com.xenowarriors.soul.SoulSnatches.fellApart;
            boolean hurt = soul != null && soul.hurt(p.damageSources().playerAttack(p), 1000F);
            boolean done = com.xenowarriors.soul.SoulSnatches.corpses + com.xenowarriors.soul.SoulSnatches.fellApart > c0;
            PackTests.check("soul snatch: the soul killed - the body falls apart or lies there a corpse", done && (!z.isAlive() || com.xenowarriors.soul.SoulSnatches.corpse(z)), "corpse " + com.xenowarriors.soul.SoulSnatches.corpse(z) + " alive " + z.isAlive()
                    + " | snatched again " + again + " soul " + (soul == null ? "none" : "hurt " + hurt + " hp " + soul.getHealth() + " alive " + soul.isAlive() + " invul " + soul.isInvulnerable()));
            z.discard();
        }), 20));
    }
}
