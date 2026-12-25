package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest.Step;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * December's batch: factions forgiving the tasks you do for them, Totems stacking, the Garage (your own vehicles) and
 * the Delivery app, the four new Base Kits, Auto Fox Heal, a Dragon Ball technique on the middle click, DragonMineZ's
 * creatures left alone by our boosts, Nightfall's nameless guardian out of the Tower.
 */
final class PackDecTests {
    private PackDecTests() {}

    static void run(Minecraft mc, List<Step> l) {
        factionsAndBits(mc, l);
        garage(mc, l);
        delivery(mc, l);
        autoFoxHeal(mc, l);
        newBaseKits(mc, l);
        botsAtBase(mc, l);
        hardAnyone(mc, l);
        styleOfLifeSkulls(mc, l);
        styleOfLifeTeam(mc, l);
        danceFloor(mc, l);
        customFaces(mc, l);
        sidesLearnLunar(mc, l);
        youDomains(mc, l);
        partyRequestsAndNeck(mc, l);
        storyRebuilt(mc, l);
        youWingsBattle(mc, l);
        gunToSword(mc, l);
        uno(mc, l);
    }

    /** Kamatsu Norio together: bots of yours with it join (more than one - up to six dancing), back to back round you; the turns go round all of you (theirs on your screen's left), and their turns land hits. */
    static void styleOfLifeTeam(Minecraft mc, List<Step> l) {
        final com.xenowarriors.bot.PartyBotEntity[] bot = new com.xenowarriors.bot.PartyBotEntity[3];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.removeEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE);
            p.setHealth(p.getMaxHealth());
            com.xenowarriors.recarnet.AuroraSecurity.testOff = true;
            CharacterType[] who = {CharacterType.STEVIE, CharacterType.GARRY, CharacterType.YURI};
            for (int i = 0; i < 3; i++) {
                bot[i] = com.xenowarriors.bot.PartyBots.spawn(p, who[i], new net.minecraft.nbt.CompoundTag());
                if (bot[i] != null) bot[i].moveTo(p.getX() + 3, p.getY(), p.getZ() + i - 1, 0F, 0F);
            }
            PackTests.husk(p, 0, 5); PackTests.husk(p, 0, -5);
            p.setYRot(0F);
            com.xenowarriors.skill.ffr.KamatsuNorio.testAnySeason = true;
            int t0 = com.xenowarriors.skill.ffr.KamatsuNorio.botTeamUps;
            boolean on = new com.xenowarriors.skill.ffr.KamatsuNorio().use(p);
            com.xenowarriors.skill.ffr.KamatsuNorio.testAnySeason = false;
            double back = bot[0] == null ? -1 : bot[0].distanceTo(p);
            double far = 0, close = 99;                                     // (each round you, none on top of another)
            for (int i = 0; i < 3; i++) {
                far = Math.max(far, bot[i] == null ? 99 : bot[i].distanceTo(p));
                for (int j = i + 1; j < 3; j++) if (bot[i] != null && bot[j] != null) close = Math.min(close, bot[i].distanceTo(bot[j]));
            }
            PackTests.check("style of life together: all your bots that have it join (more than one) - back to back round you", on && com.xenowarriors.skill.ffr.KamatsuNorio.botTeamUps == t0 + 3
                    && com.xenowarriors.skill.ffr.KamatsuNorio.teamSizeForTest(p) == 3 && back >= 0 && back < 1.5 && far < 1.6 && close > 0.5,
                    "on " + on + " joined " + (com.xenowarriors.skill.ffr.KamatsuNorio.botTeamUps - t0) + " apart " + PackTests.f(back) + " furthest " + PackTests.f(far) + " closest pair " + PackTests.f(close) + " | " + com.xenowarriors.skill.ffr.KamatsuNorio.teamForTest(p));
        }), 60));
        l.add(new Step("dec_style_team", () -> {
            var sc = mc.screen instanceof com.xenowarriors.client.rhythm.RhythmScreen r ? r : null;
            PackTests.check("style of life together: the turns go round all four of you - theirs on the left, played for them",
                    sc != null && sc.teamForTest() == 0 && sc.teamSizeForTest() == 4 && sc.partnerNotesForTest() > 0, sc == null ? "screen " + mc.screen : "turns " + sc.teamForTest() + " of " + sc.teamSizeForTest() + " partner notes " + sc.partnerNotesForTest());
        }, 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            int id = com.xenowarriors.game.Rhythm.fightId(p);
            int h0 = com.xenowarriors.skill.ffr.KamatsuNorio.partnerHits;
            for (int i = 0; i < 6 && id >= 0; i++) com.xenowarriors.game.Rhythm.note(p, id, 6);
            double back = bot[0] == null ? -1 : bot[0].distanceTo(p);
            PackTests.check("style of life together: on its turns your partner bot lands hits on the enemies round you, staying back to back",
                    com.xenowarriors.skill.ffr.KamatsuNorio.partnerHits > h0 && back >= 0 && back < 1.5, "hits " + (com.xenowarriors.skill.ffr.KamatsuNorio.partnerHits - h0) + " apart " + PackTests.f(back));
            com.xenowarriors.game.Rhythm.cancel(p);
            for (var b : bot) if (b != null) b.discard();
            PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            p.setHealth(p.getMaxHealth());
        }), 20));
    }

    /** On a roll (a long streak of good notes): the floor turns into a dance floor nobody can break, enemies come for you; afterwards it's put back. */
    static void danceFloor(Minecraft mc, List<Step> l) {
        final net.minecraft.world.entity.LivingEntity[] foe = new net.minecraft.world.entity.LivingEntity[1];
        final BlockPos[] tile = new BlockPos[1];
        final net.minecraft.world.level.block.state.BlockState[] was = new net.minecraft.world.level.block.state.BlockState[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.removeEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE);
            p.setHealth(p.getMaxHealth());
            com.xenowarriors.recarnet.AuroraSecurity.testOff = true;
            foe[0] = PackTests.husk(p, 6, 12);
            p.setYRot(0F);
            new com.xenowarriors.skill.ffr.KamatsuNorio().use(p);
        }), 60));
        l.add(new Step("dec_dance_floor", () -> PackTests.server(p -> {
            int id = com.xenowarriors.game.Rhythm.fightId(p);
            for (int i = 0; i < com.xenowarriors.skill.ffr.DanceFloor.STREAK + 2 && id >= 0; i++) com.xenowarriors.game.Rhythm.note(p, id, 3);
            var lv = p.serverLevel();
            tile[0] = com.xenowarriors.skill.ffr.DanceFloor.aTileForTest(p);
            was[0] = tile[0] == null ? null : com.xenowarriors.skill.ffr.DanceFloor.wasForTest(p, tile[0]);
            boolean disco = tile[0] != null && net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(lv.getBlockState(tile[0]).getBlock()).getPath().endsWith("_concrete");
            PackTests.check("dance floor: on a roll, the floor round you turns into a dance floor", com.xenowarriors.skill.ffr.DanceFloor.active(p) && com.xenowarriors.skill.ffr.DanceFloor.tilesForTest(p) > 50 && disco,
                    "active " + com.xenowarriors.skill.ffr.DanceFloor.active(p) + " tiles " + com.xenowarriors.skill.ffr.DanceFloor.tilesForTest(p) + " at " + (tile[0] == null ? "-" : lv.getBlockState(tile[0]).toString()));
            boolean broke = tile[0] != null && p.gameMode.destroyBlock(tile[0]);
            PackTests.check("dance floor: nobody can break it", tile[0] != null && !broke && !lv.getBlockState(tile[0]).isAir(), "broke " + broke);
        }), 25));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("dance floor: the enemies round about all come for the dancer", foe[0] instanceof net.minecraft.world.entity.Mob m && m.getTarget() == p,
                    "target " + (foe[0] instanceof net.minecraft.world.entity.Mob m ? m.getTarget() : null));
            com.xenowarriors.game.Rhythm.cancel(p);
        }), com.xenowarriors.skill.ffr.DanceFloor.LINGER + 30));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var now = tile[0] == null ? null : p.serverLevel().getBlockState(tile[0]);
            PackTests.check("dance floor: when the dance is over, the ground's put back as it was", !com.xenowarriors.skill.ffr.DanceFloor.active(p) && was[0] != null && was[0].equals(now),
                    "was " + was[0] + " now " + now);
            com.xenowarriors.recarnet.AuroraSecurity.testOff = false;
            PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            p.setHealth(p.getMaxHealth());
        }), 5));
    }

    /** Character Customization: a face for every pose (and for each tab's arrival move), a spin on every tab change. */
    static void customFaces(Minecraft mc, List<Step> l) {
        final com.xenowarriors.client.menu.CharacterCustomScreen[] cs = new com.xenowarriors.client.menu.CharacterCustomScreen[1];
        l.add(new Step(null, () -> { cs[0] = new com.xenowarriors.client.menu.CharacterCustomScreen(null); mc.setScreen(cs[0]); }, 40));
        l.add(new Step(null, () -> {
            String f = cs[0].lastFace;
            PackTests.check("custom menu: the Stats pose wears its own face (proud)", "smug".equals(f) || "blink".equals(f), "face " + f);
            cs[0].testTab(1);
        }, 4));
        l.add(new Step("dec_custom_spin", () -> PackTests.check("custom menu: arriving on a tab, a spin and the arrival move's face (Skills: a grin)", "grin".equals(cs[0].lastFace), "face " + cs[0].lastFace), 30));
        l.add(new Step(null, () -> {
            String f = cs[0].lastFace;
            PackTests.check("custom menu: then the Skills pose's own face (determined)", "determined".equals(f) || "blink".equals(f), "face " + f);
            mc.setScreen(null);
        }, 5));
    }

    /** Side missions done once and for good; rap practice; your own character taught skills; Rhalix's Lunar Form on the transform key. */
    static void sidesLearnLunar(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            var sides = com.xenowarriors.story.StoryDefs.SIDES;
            boolean added = sides.containsKey("garry:rap") && sides.containsKey("stevie:rap") && sides.containsKey("ultima") && sides.containsKey("kaeru")
                    && sides.containsKey("athrea") && sides.containsKey("ranrea") && sides.containsKey("aioni") && sides.get("garry:rap").rap();
            PackTests.check("side missions: rap practice for Garry and Stevie, and new ones for Ultima, Kaeru, Athrea, Ranrea and Aioni", added, "sides " + sides.size());
            // your own character: a Skylander, Gravity and Moon, on the Lunar path
            var d = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).orElse(null);
            var old = d.youSlots[2];
            int season0 = com.xenowarriors.character.Seasons.highest(p.server);
            var y = new com.xenowarriors.you.YouSlot(); y.name = "Luna"; y.race = com.xenowarriors.character.Race.SKYLANDER; y.element = com.xenowarriors.ka.Element.GRAVITY;
            y.element2 = com.xenowarriors.ka.Element.MOON; y.form = com.xenowarriors.you.YouSlot.FORM_LUNAR;
            d.youSlots[2] = y;
            com.xenowarriors.character.CharacterManager.setYou(p, 2);
            com.xenowarriors.you.YouRaces.apply(p);
            // rap practice: won (both), done for good - and the brothers teach the Style of Life
            for (String id : new String[]{"garry:rap", "stevie:rap"}) com.xenowarriors.story.StorySides.readyNowForTest(p, id);
            com.xenowarriors.story.StorySides.testRapWin = true;
            boolean g = com.xenowarriors.story.StorySides.startForTest(p, "garry:rap");
            boolean st = com.xenowarriors.story.StorySides.startForTest(p, "stevie:rap");
            com.xenowarriors.story.StorySides.testRapWin = false;
            boolean again = com.xenowarriors.story.StorySides.startForTest(p, "garry:rap");
            var you = com.xenowarriors.you.You.slot(p);
            PackTests.check("side missions: rap practice won is done for good (not offered again)", g && st && !again && com.xenowarriors.story.StorySides.doneOnce(p, "garry:rap"),
                    "garry " + g + " stevie " + st + " again " + again);
            PackTests.check("custom characters: Garry's and Stevie's rap practice done - they teach Kamatsu Norio Style of Life", you != null && you.knows(com.xenowarriors.you.YouLearn.STYLE_OF_LIFE)
                    && com.xenowarriors.skill.SkillPool.of(p).stream().anyMatch(e -> e.skill().getId().equals("kamatsu_norio")), "learned " + (you == null ? "-" : you.learned));
            // Moon Fall: Gravity + Moon, Lunar, a Skylander - the moon answers
            com.xenowarriors.you.YouLearn.check(p);
            you = com.xenowarriors.you.You.slot(p);
            PackTests.check("custom characters: a Lunar Skylander with Gravity and Moon learns Moon Fall", you != null && you.knows(com.xenowarriors.you.YouLearn.MOONFALL)
                    && com.xenowarriors.skill.SkillPool.of(p).stream().anyMatch(e -> e.skill().getId().equals("moon_fall")), "learned " + (you == null ? "-" : you.learned));
            // Blazing Wind: Wind and Fire, close to Mikiko
            you.element = com.xenowarriors.ka.Element.WIND; you.element2 = com.xenowarriors.ka.Element.FIRE;
            int b0 = com.xenowarriors.party.Bonds.level(p, "mikiko");
            com.xenowarriors.party.Bonds.set(p, "mikiko", 10, 0);
            com.xenowarriors.you.YouLearn.check(p);
            boolean early = com.xenowarriors.you.You.slot(p).knows(com.xenowarriors.you.YouLearn.BLAZING_WIND);
            com.xenowarriors.party.Bonds.set(p, "mikiko", com.xenowarriors.you.YouLearn.MIKIKO_BOND, 0);
            com.xenowarriors.you.YouLearn.check(p);
            you = com.xenowarriors.you.You.slot(p);
            boolean ult = com.xenowarriors.you.YouSkills.ultimates(you).stream().anyMatch(e -> e.skill().getId().equals("blazing_wind"));
            PackTests.check("custom characters: Wind and Fire, close to Mikiko - he teaches Blazing Wind (an ultimate); not before", !early && you.knows(com.xenowarriors.you.YouLearn.BLAZING_WIND) && ult,
                    "early " + early + " learned " + you.learned + " in ultimates " + ult);
            com.xenowarriors.party.Bonds.set(p, "mikiko", b0, 0);
            // Moon Fall comes down
            int f0 = com.xenowarriors.lunar.MoonFall.fell;
            new com.xenowarriors.lunar.MoonFallSkill().use(p);
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.RHALIX);
            d.youSlots[2] = old;
            // Rhalix: the Moon Goddess's training done (story) - Lunar Form on the transform key
            com.xenowarriors.lunar.LunarForm.setUnlocked(p, false);
            com.xenowarriors.character.Seasons.set(p.server, 2);
            boolean before = com.xenowarriors.lunar.LunarForm.unlocked(p);
            com.xenowarriors.lunar.LunarForm.unlockFromStory(p);
            com.xenowarriors.network.FoxKingTogglePacket.press(p);
            boolean on = com.xenowarriors.lunar.LunarForm.active(p);
            com.xenowarriors.network.FoxKingTogglePacket.press(p);
            boolean off = !com.xenowarriors.lunar.LunarForm.active(p);
            com.xenowarriors.lunar.LunarForm.setUnlocked(p, false);
            com.xenowarriors.character.Seasons.set(p.server, 3);
            boolean s3 = com.xenowarriors.lunar.LunarForm.unlocked(p);
            com.xenowarriors.character.Seasons.set(p.server, season0);
            PackTests.check("Rhalix: Lunar Form unlocks with the story's training (or Season 3) - the transform key turns him and back", !before && on && off && s3,
                    "locked before " + !before + " on " + on + " off " + off + " season 3 " + s3);
            com.xenowarriors.skill.ServerScheduler.later(45, () -> PackTests.check("Moon Fall: a giant moon comes down", com.xenowarriors.lunar.MoonFall.fell > f0, "fell " + (com.xenowarriors.lunar.MoonFall.fell - f0)));
        }), 60));
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.MIKIKO)), 5));
    }

    /** A made character's own ultimate: its element's Domain - Smoke's choking cloud (coughing fits), Ice's frozen floor (put back after). */
    static void youDomains(Minecraft mc, List<Step> l) {
        final int[] n0 = new int[4];
        final BlockPos[] under = new BlockPos[1];
        final net.minecraft.world.level.block.state.BlockState[] was = new net.minecraft.world.level.block.state.BlockState[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            com.xenowarriors.recarnet.AuroraSecurity.testOff = true;      // (the arena's in Aurora City: its first hit would move the fight to a Room)
            for (int i = 0; i < 3; i++) PackTests.husk(p, -2 + i * 2, 6);
            p.setYRot(0F); p.setXRot(20F);
            n0[0] = com.xenowarriors.you.YouDomains.opened; n0[1] = com.xenowarriors.you.YouDomains.pulsesHit; n0[2] = com.xenowarriors.you.YouDomains.coughs;
            new com.xenowarriors.you.YouDomains.Domain(com.xenowarriors.ka.Element.SMOKE).use(p);
        }), 20 + 10 + 20 * 6));
        l.add(new Step("dec_domain_smoke", () -> PackTests.server(p -> {
            PackTests.check("custom ultimates: Smoke's Domain - a choking cloud that hurts over time, and they double over coughing (stunned)",
                    com.xenowarriors.you.YouDomains.opened > n0[0] && com.xenowarriors.you.YouDomains.pulsesHit - n0[1] >= 4 && com.xenowarriors.you.YouDomains.coughs > n0[2],
                    "opened " + (com.xenowarriors.you.YouDomains.opened - n0[0]) + " pulses " + (com.xenowarriors.you.YouDomains.pulsesHit - n0[1]) + " coughs " + (com.xenowarriors.you.YouDomains.coughs - n0[2]));
            PackTests.clear(p);
            PackTests.husk(p, 0, 6);
            under[0] = p.blockPosition().offset(0, -1, 6);
            was[0] = p.serverLevel().getBlockState(under[0]);
            n0[3] = com.xenowarriors.you.YouDomains.iceTiles;
            new com.xenowarriors.you.YouDomains.Domain(com.xenowarriors.ka.Element.ICE).use(p);
        }), 50));
        l.add(new Step("dec_domain_ice", () -> PackTests.server(p -> {
            var now = p.serverLevel().getBlockState(under[0]);
            PackTests.check("custom ultimates: Ice's Domain - the floor turns to solid ice (frostbite on them)", com.xenowarriors.you.YouDomains.iceTiles - n0[3] > 50 && now.is(Blocks.PACKED_ICE),
                    "tiles " + (com.xenowarriors.you.YouDomains.iceTiles - n0[3]) + " under them " + now);
        }), 20 * 12));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var now = p.serverLevel().getBlockState(under[0]);
            PackTests.check("custom ultimates: ...and when it's over the ground's put back as it was", was[0] != null && was[0].equals(now), "was " + was[0] + " now " + now);
            com.xenowarriors.recarnet.AuroraSecurity.testOff = false;
            PackTests.clear(p);
        }), 5));
    }

    private static void battleMode(boolean on) {
        try {
            var pp = yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch();
            if (pp == null) return;
            if (on && !pp.isEpicFightMode()) pp.toEpicFightMode(true);
            if (!on && pp.isEpicFightMode()) pp.toVanillaMode(true);
        } catch (Throwable t) { PackTests.log("battle mode: couldn't switch " + t); }
    }

    private static void click(Minecraft mc, boolean down) {
        for (net.minecraft.client.KeyMapping k : mc.options.keyMappings) {
            if (!k.getKey().equals(mc.options.keyAttack.getKey())) continue;
            k.setDown(down);
            if (down) try {                                                     // one click queued (clickCount: KeyMapping's only int field)
                for (var fld : net.minecraft.client.KeyMapping.class.getDeclaredFields())
                    if (fld.getType() == int.class && !java.lang.reflect.Modifier.isStatic(fld.getModifiers())) { fld.setAccessible(true); fld.setInt(k, fld.getInt(k) + 1); }
            } catch (Throwable t) { PackTests.log("click: " + t); }
        }
    }

    /** The server's side: the weapon Epic Fight thinks is in hand, its combo, and who's listening in on attacks (they can cancel one). */
    private static String serverAttackState(net.minecraft.server.level.ServerPlayer p) {
        try {
            var sp = yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(p, yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch.class);
            var cap = sp.getHoldingItemCapability(net.minecraft.world.InteractionHand.MAIN_HAND);
            var motions = cap.getAutoAttackMotion(sp);
            StringBuilder b = new StringBuilder("cap " + cap.getClass().getSimpleName() + " " + cap.getWeaponCategory() + " style " + cap.getStyle(sp) + " motions " + (motions == null ? null : motions.size()));
            var listener = sp.getEventListener();
            var f = listener.getClass().getDeclaredField("events");
            f.setAccessible(true);
            var map = (java.util.Map<?, ?>) f.get(listener);
            for (var e : map.entrySet()) {
                String k = String.valueOf(e.getKey());
                if (!(e.getValue() instanceof com.google.common.collect.Multimap<?, ?> mm) || mm.isEmpty()) continue;
                if (!k.contains("BASIC") && !k.contains("CONSUME") && !k.contains("CAST") && !k.contains("ATTACK") && !k.contains("COMBO")) continue;
                b.append(" | ").append(k).append(':');
                for (Object trig : mm.values()) {
                    String who = "?";
                    for (var tf : trig.getClass().getDeclaredFields()) {
                        tf.setAccessible(true);
                        Object v = tf.get(trig);
                        if (v instanceof java.util.function.Consumer<?> c) who = c.getClass().getName();
                    }
                    b.append(' ').append(who);
                }
            }
            return b.toString();
        } catch (Throwable t) { return "err " + t; }
    }

    /** Would Epic Fight let this player's basic attack go now, and if not, which check says no (client or server side). */
    private static String execState(yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch<?> pp) {
        try {
            var c = pp.getSkill(yesman.epicfight.skill.SkillSlots.BASIC_ATTACK);
            var sk = c.getSkill();
            var ev = new yesman.epicfight.world.entity.eventlistener.SkillCastEvent(pp, c, null);
            boolean use = c.canUse(pp, ev);
            return "canExecute " + sk.canExecute(c) + " cond " + sk.checkExecuteCondition(c) + " state " + sk.isExecutableState(pp) + " holding " + pp.isHoldingSkill(sk)
                    + " -> canUse " + use + " (canceled " + ev.isCanceled() + " skillOk " + ev.isSkillExecutable() + " stateOk " + ev.isStateExecutable() + ") activated " + c.isActivated();
        } catch (Throwable t) { return "err " + t; }
    }

    /** Epic Fight's packets waiting to go to the server. */
    private static String queued() {
        try {
            Object ce = yesman.epicfight.client.ClientEngine.getInstance().controlEngine;
            var f = ce.getClass().getDeclaredField("packets");
            f.setAccessible(true);
            var set = (java.util.Set<?>) f.get(ce);
            StringBuilder b = new StringBuilder(String.valueOf(set.size()));
            for (Object o : set) b.append(' ').append(o.getClass().getSimpleName());
            return b.toString();
        } catch (Throwable t) { return "err " + t; }
    }

    /** Epic Fight's input state (its private fields): what it thinks is held or waiting. */
    private static String controlState() {
        try {
            Object ce = yesman.epicfight.client.ClientEngine.getInstance().controlEngine;
            StringBuilder b = new StringBuilder();
            for (String n : new String[]{"currentHoldingKey", "reservedKey", "reservedOrHoldingSkillSlot", "reserveCounter", "holdingFinished", "attackLightPressToggle",
                    "weaponInnatePressToggle", "hotbarLocked", "lastHotbarLockedTime"}) {
                var f = ce.getClass().getDeclaredField(n);
                f.setAccessible(true);
                Object v = f.get(ce);
                b.append(n).append('=').append(v instanceof net.minecraft.client.KeyMapping k ? k.getName() : v).append(' ');
            }
            var lp = yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch();
            var basic = lp.getSkill(yesman.epicfight.skill.SkillSlots.BASIC_ATTACK);
            b.append("basic=").append(basic == null ? null : basic.getSkill() == null ? "none" : basic.getSkill().getRegistryName());
            return b.toString();
        } catch (Throwable t) { return "err " + t; }
    }

    /** What Epic Fight is playing on someone and its state (client or server patch). */
    private static String efNow(yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch<?> patch) {
        if (patch == null) return "no patch";
        try {
            var pl = patch.getAnimator().getPlayerFor(null);
            String anim = pl == null || pl.isEmpty() ? "none" : String.valueOf(pl.getRealAnimation() == null ? null : pl.getRealAnimation().get());
            var st = patch.getEntityState();
            return anim + (pl == null ? "" : " t=" + String.format("%.2f", pl.getElapsedTime()) + (pl.isEnd() ? " end" : ""))
                    + " inaction=" + st.inaction() + " attacking=" + st.attacking() + " canBasic=" + st.canBasicAttack()
                    + (patch instanceof yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch<?> pp ? " battle=" + pp.isEpicFightMode() : "");
        } catch (Throwable t) { return "err " + t; }
    }

    /** Uno at a party: a table with the party's bots, your hand on screen, the bots play their turns; winning pays well. */
    static void uno(Minecraft mc, List<Step> l) {
        final long[] money = new long[1];
        final int[] w0 = new int[2];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.MIKIKO);
            for (CharacterType t : new CharacterType[]{CharacterType.SAM, CharacterType.STEVIE, CharacterType.GARRY}) {
                var b = com.xenowarriors.bot.PartyBots.spawn(p, t, null);
                if (b != null) b.moveTo(p.getX() + 2, p.getY(), p.getZ() + 1, 0, 0);
            }
            boolean party = com.xenowarriors.bot.BotPartyTime.start(p);
            com.xenowarriors.game.Uno.testFast = true;
            int got = com.xenowarriors.bot.BotPartyGames.requestForTest(p, 7);
            PackTests.check("uno: on the party games menu - asking for it sits you down at a table", party && got == 1 && com.xenowarriors.game.Uno.atTableForTest(p), "party " + party + " got " + got);
        }), 10));
        l.add(new Step("dec_uno", () -> {
            var st = com.xenowarriors.client.party.UnoScreen.state;
            PackTests.check("uno: dealt - seven cards each, the party's bots at the table, your hand on screen", mc.screen instanceof com.xenowarriors.client.party.UnoScreen && st != null
                    && st.names().length >= 3 && st.top() >= 0, st == null ? "screen " + mc.screen : "seats " + st.names().length + " hand " + st.hand().length + " log " + st.log());
            PackTests.server(p -> PackTests.log("uno: " + com.xenowarriors.game.Uno.stateForTest(p)));
        }, 3));
        l.add(new Step(null, () -> PackTests.server(p -> {
            money[0] = com.xenowarriors.economy.Money.get(p);
            w0[0] = com.xenowarriors.game.Uno.wins; w0[1] = com.xenowarriors.game.Uno.played;
            com.xenowarriors.game.Uno.almostWonForTest(p);
        }), 2));
        for (int i = 0; i < 30; i++) l.add(new Step(null, () -> PackTests.server(p -> { if (com.xenowarriors.game.Uno.wins == w0[0]) { com.xenowarriors.game.Uno.almostWonForTest(p); com.xenowarriors.game.Uno.autoTurnForTest(p); } }), 3));   // (a bot's +2 on you before your turn: still just the one card)
        l.add(new Step("dec_uno_win", () -> PackTests.server(p -> {
            long gained = com.xenowarriors.economy.Money.get(p) - money[0];
            PackTests.check("uno: the bots play their turns, and playing your last card wins - a lot of Money (and XP)", com.xenowarriors.game.Uno.wins == w0[0] + 1 && gained >= com.xenowarriors.game.Uno.WIN_MONEY
                    && com.xenowarriors.game.Uno.played > w0[1], "wins " + (com.xenowarriors.game.Uno.wins - w0[0]) + " money +" + gained + " cards played " + (com.xenowarriors.game.Uno.played - w0[1]) + " | " + com.xenowarriors.game.Uno.stateForTest(p));
            com.xenowarriors.game.Uno.testFast = false;
            com.xenowarriors.bot.BotPartyTime.endEarlyForTest(p);
        }), 5));
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.party.UnoScreen) mc.setScreen(null); PackTests.server(PackTests::clear); }, 5));
    }

    /** The user's report: after shooting a TACZ gun, switching to a sword, clicks sometimes do nothing at all. */
    static void gunToSword(Minecraft mc, List<Step> l) {
        if (!com.xenowarriors.compat.TaczGuns.available()) { l.add(new Step(null, () -> PackTests.log("gun to sword: no TACZ here - skipped"), 1)); return; }
        final int[] n = new int[4];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getInventory().setItem(0, com.xenowarriors.compat.TaczGuns.gun("tacz:glock_17", 17));
            p.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.LOGAN_BLADE.get()));
            p.getInventory().selected = 0;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
            PackTests.husk(p, 0, 3);
            p.setYRot(0F); p.setXRot(10F);
        }), 20));
        l.add(new Step(null, () -> battleMode(true), 15));
        l.add(new Step(null, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK), 10));
        // control: the sword alone, no gun first
        l.add(new Step(null, () -> { mc.player.getInventory().selected = 1; }, 10));
        l.add(new Step(null, () -> click(mc, true), 2));
        l.add(new Step(null, () -> click(mc, false), 6));
        l.add(new Step(null, () -> {
            String c = efNow(yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch());
            PackTests.log("gun to sword control (no gun): " + c);
            PackTests.server(p -> PackTests.log("gun to sword control (no gun): server " + serverAttackState(p)));
            PackTests.log("gun to sword control (no gun): client exec " + execState(yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch()));
            PackTests.log("gun to sword control (no gun): trace " + com.xenowarriors.compat.epicfight.EfTrace.summary());
            mc.player.getInventory().selected = 0;
        }, 30));
        final boolean[] dead = new boolean[3];
        for (int round = 0; round < 3; round++) {
            final int r = round;
            // shoot a few times, then straight onto the sword (as fast as a scroll) and click
            l.add(new Step(null, () -> click(mc, true), 2));
            l.add(new Step(null, () -> click(mc, false), 3));
            l.add(new Step(null, () -> click(mc, true), 2));
            l.add(new Step(null, () -> {
                click(mc, false);
                mc.player.getInventory().selected = 1;
                PackTests.log("gun to sword " + r + ": swapped - client " + efNow(yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch()));
            }, r == 0 ? 1 : r == 1 ? 6 : 20));
            l.add(new Step(null, () -> {
                var cp = yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch();
                PackTests.log("gun to sword " + r + ": before the click - client " + efNow(cp) + " hit " + (mc.hitResult == null ? null : mc.hitResult.getType())
                        + " canPlayAttack " + cp.canPlayAttackAnimation() + " ground " + mc.player.onGround() + " inAir " + cp.isInAir() + " | control " + controlState() + " | exec " + execState(cp));
                PackTests.server(p -> PackTests.log("gun to sword " + r + ": before the click - server " + efNow(yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(p, yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch.class))
                        + " held " + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(p.getMainHandItem().getItem()) + " ground " + p.onGround()
                        + " inAir " + yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(p, yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch.class).isInAir()
                        + " | " + serverAttackState(p) + " | exec " + execState(yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(p, yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch.class))));
                click(mc, true);
            }, 1));
            for (int k = 0; k < 6; k++) {                                         // (tick by tick after the click: does an attack start and get cut off?)
                final int kk = k;
                l.add(new Step(null, () -> {
                    if (kk == 0) click(mc, false);             // (a quick click: two ticks can count as holding it, which is the special attack)
                    PackTests.log("gun to sword " + r + " tick " + kk + ": client " + efNow(yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch()) + " packets " + queued()
                            + " swing " + mc.player.swinging + " strength " + String.format("%.2f", mc.player.getAttackStrengthScale(0F)) + " | trace " + com.xenowarriors.compat.epicfight.EfTrace.summary());
                    PackTests.server(p -> PackTests.log("gun to sword " + r + " tick " + kk + ": server " + efNow(yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(p, yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch.class))));
                }, 1));
            }
            l.add(new Step(null, () -> {
                var cp = yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch();
                String c = efNow(cp);
                final boolean swung = c.contains("attacking=true") || c.contains("inaction=true");
                PackTests.server(p -> {
                    String sv = efNow(yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(p, yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch.class));
                    String what = "gun to sword (" + (r == 0 ? "at once" : r == 1 ? "a moment later" : "a second later") + "): the first click with the sword attacks";
                    if (r < 2) { PackTests.log(what + " (within the gun's half second: Epic Arsenal still has the last shot going) " + (swung ? "yes" : "no") + " - client " + c); return; }
                    PackTests.check(what + " (it never did, until something reset the combo: the gun left it at -3)",
                            swung && (sv.contains("attacking=true") || sv.contains("inaction=true")), "client " + c + " | server " + sv);
                });
                dead[r] = !swung;
                if (!swung) {                                                     // (the experiment: let go of whatever Epic Fight thinks is still held, click again)
                    PackTests.log("gun to sword " + r + ": after the dead click - control " + controlState());
                    try { yesman.epicfight.client.ClientEngine.getInstance().controlEngine.releaseAllServedKeys(); } catch (Throwable t) { PackTests.log("release: " + t); }
                    click(mc, true);
                }
            }, 2));
            l.add(new Step(null, () -> click(mc, false), 6));
            l.add(new Step(null, () -> {
                String c = efNow(yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch());
                PackTests.log("gun to sword " + r + ": after letting go of held keys - " + c);
                if (dead[r]) PackTests.log("gun to sword (round " + r + "): the next click " + (c.contains("attacking=true") || c.contains("inaction=true") ? "attacks" : "is lost too") + " - " + c);
                mc.player.getInventory().selected = 0;
            }, 30));
        }
        l.add(new Step(null, () -> { battleMode(false); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            PackTests.log("gun to sword: combo counters put back in range " + com.xenowarriors.compat.epicfight.EfComboFix.fixed + " (last " + com.xenowarriors.compat.epicfight.EfComboFix.lastFix + ")");
            PackTests.server(p -> { p.getInventory().setItem(0, net.minecraft.world.item.ItemStack.EMPTY); p.getInventory().setItem(1, net.minecraft.world.item.ItemStack.EMPTY);
                PackTests.clear(p); p.setGameMode(net.minecraft.world.level.GameType.CREATIVE); }); }, 5));
    }

    /** Your own character's wings stay on your back in Epic Fight's battle mode (its moves, on its chest bone). */
    static void youWingsBattle(Minecraft mc, List<Step> l) {
        final int[] n = new int[2];
        final Object[] old = new Object[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            var d = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).orElse(null);
            old[0] = d.youSlots[2];
            var y = new com.xenowarriors.you.YouSlot(); y.name = "Wren"; y.race = com.xenowarriors.character.Race.SKYLANDER; y.element = com.xenowarriors.ka.Element.WIND; y.form = com.xenowarriors.you.YouSlot.FORM_LUNAR;
            d.youSlots[2] = y;
            com.xenowarriors.character.CharacterManager.setYou(p, 2);
            com.xenowarriors.you.YouRaces.apply(p);
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));   // (empty-handed, the pack keeps the camera in first person)
            p.connection.teleport(PackTests.HOME[0], PackTests.HOME[1], PackTests.HOME[2], 180F, 0F);
        }), 30));
        l.add(new Step(null, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); n[0] = com.xenowarriors.client.you.YouWingsLayer.wingsDrawn; }, 10));
        l.add(new Step("dec_you_wings", () -> PackTests.log("your own wings: camera " + mc.options.getCameraType()), 3));
        l.add(new Step(null, () -> {
            PackTests.check("your own wings: drawn out of battle mode", com.xenowarriors.client.you.YouWingsLayer.wingsDrawn > n[0], "drawn " + (com.xenowarriors.client.you.YouWingsLayer.wingsDrawn - n[0]));
            battleMode(true);
        }, 15));
        l.add(new Step(null, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); n[1] = com.xenowarriors.client.you.YouWingsLayer.efDrawn; }, 15));   // (switching modes can put the camera back in first person)
        l.add(new Step("dec_you_wings_battle", () -> {
            PackTests.check("your own wings: still on your back in Epic Fight's battle mode", com.xenowarriors.client.you.YouWingsLayer.efDrawn > n[1], "drawn in battle mode " + (com.xenowarriors.client.you.YouWingsLayer.efDrawn - n[1]));
            PackTests.log("your own wings: camera " + mc.options.getCameraType() + " battle " + yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch().isEpicFightMode());
            battleMode(false);
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            PackTests.server(p -> p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY));
        }, 5));
        // Character Customization with a Karma Scanner on: the visor stays on the head through the menu's poses
        l.add(new Step(null, () -> {
            PackTests.server(p -> p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(com.xenowarriors.gov.GovItems.KARMA_SCANNER.get())));
        }, 5));
        l.add(new Step(null, () -> mc.setScreen(new com.xenowarriors.client.menu.CharacterCustomScreen(null)), 40));
        l.add(new Step("dec_menu_visor", () -> {}, 3));
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen cs) cs.testTab(1); }, 30));
        l.add(new Step("dec_menu_visor_skills", () -> {}, 3));
        l.add(new Step(null, () -> { mc.setScreen(null); battleMode(true); }, 15));
        l.add(new Step(null, () -> mc.setScreen(new com.xenowarriors.client.menu.CharacterCustomScreen(null)), 40));
        l.add(new Step("dec_menu_visor_battle", () -> {}, 3));
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen cs) cs.testTab(1); }, 30));
        l.add(new Step("dec_menu_visor_battle_skills", () -> {}, 3));
        // ...and on a show character (the user's: Mikiko, an Elite scanner)
        l.add(new Step(null, () -> { mc.setScreen(null); battleMode(false); com.xenowarriors.client.UiTest.character(CharacterType.MIKIKO);
            PackTests.server(p -> p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(com.xenowarriors.gov.GovItems.ELITE_KARMA_SCANNER.get()))); }, 40));
        l.add(new Step(null, () -> mc.setScreen(new com.xenowarriors.client.menu.CharacterCustomScreen(null)), 40));
        l.add(new Step("dec_menu_visor_mikiko", () -> {}, 3));
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen cs) cs.testTab(1); }, 30));
        l.add(new Step("dec_menu_visor_mikiko_skills", () -> {}, 3));
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.menu.CharacterCustomScreen cs) cs.testTab(2); }, 12));
        l.add(new Step("dec_menu_visor_mikiko_spin", () -> {}, 3));
        l.add(new Step(null, () -> { mc.setScreen(null); battleMode(true); }, 15));
        l.add(new Step(null, () -> mc.setScreen(new com.xenowarriors.client.menu.CharacterCustomScreen(null)), 40));
        l.add(new Step("dec_menu_visor_mikiko_battle", () -> {}, 3));
        l.add(new Step(null, () -> { mc.setScreen(null); battleMode(false);
            PackTests.server(p -> p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY)); }, 5));
        // Lunar / Solar Form: transformations on the transform key now, not slot skills
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.character.CharacterManager.setYou(p, 2)), 20));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var pool = com.xenowarriors.skill.SkillPool.of(p);
            boolean offBar = pool.stream().anyMatch(e -> e.skill().getId().equals("you_lunar"))
                    && com.xenowarriors.skill.SkillPool.menuIndices(CharacterType.YOU, pool).stream().noneMatch(i -> pool.get(i).skill().getId().equals("you_lunar"));
            boolean onWheel = com.xenowarriors.toggle.Toggles.of(p).contains(com.xenowarriors.toggle.Toggles.Entry.YOU_LUNAR);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            p.setShiftKeyDown(false);
            com.xenowarriors.network.FoxKingTogglePacket.press(p);
            boolean lunar = com.xenowarriors.you.YouSkyForms.on(p, true) && com.xenowarriors.toggle.Toggles.active(p, com.xenowarriors.toggle.Toggles.Entry.YOU_LUNAR)
                    && com.xenowarriors.you.YouRaces.form(p).equals("lunar");
            boolean solar = com.xenowarriors.you.YouSkyForms.has(p, false);                // (a Skylander keeps to their own path: never both)
            com.xenowarriors.network.FoxKingTogglePacket.press(p);
            boolean back = com.xenowarriors.you.YouSkyForms.on(p).isEmpty();
            com.xenowarriors.XenoWarriors.LOGGER.info("XW state at sky forms: {} lunar why {} solar why {} pool {}", PackDownTests.state(p), com.xenowarriors.you.YouSkyForms.why(p, true), com.xenowarriors.you.YouSkyForms.why(p, false), pool.stream().map(e -> e.skill().getId()).toList());
            PackTests.check("your own Skylander: Lunar / Solar Form are transformations - off the skill bar, on the wheel; tap: in, tap: back; only their own path's",
                    offBar && onWheel && lunar && !solar && back, "off bar " + offBar + " wheel " + onWheel + " lunar " + lunar + " solar " + solar + " back " + back);
        }), 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var d = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).orElse(null);
            d.youSlots[2] = (com.xenowarriors.you.YouSlot) old[0];
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.MIKIKO);
        }), 5));
    }

    /** A world closing forgets the story places built in it - the next world builds its own (you fell through nothing). */
    static void storyRebuilt(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            var tl = p.server.getLevel(com.xenowarriors.tower.Tower.LEVEL);
            if (tl == null) { PackTests.check("story places: the story world", false, "no tower level"); return; }
            int b0 = com.xenowarriors.story.StoryScenes.builds;
            com.xenowarriors.story.StoryScenes.ensure(tl, 9, "farm");
            com.xenowarriors.story.StoryScenes.ensure(tl, 9, "farm");
            int once = com.xenowarriors.story.StoryScenes.builds - b0;
            com.xenowarriors.story.StoryScenes.serverReset();               // (what closing a world does)
            com.xenowarriors.story.StoryScenes.ensure(tl, 9, "farm");
            int after = com.xenowarriors.story.StoryScenes.builds - b0;
            PackTests.check("story places: built once in a world - and built again in the next world you open (no more falling through nothing)", once == 1 && after == 2, "once " + once + " after " + after);
        }), 5));
    }

    /** Asking for a party game yourself; a head never tipped past what a neck can do. */
    static void partyRequestsAndNeck(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> {
            var r = mc.getEntityRenderDispatcher().getRenderer(mc.player);
            if (r instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> lr && lr.getModel() instanceof net.minecraft.client.model.HumanoidModel<?> m) {
                m.body.xRot = 0F;
                m.head.xRot = 1.57F;
                com.xenowarriors.client.NeckClamp.apply(m, mc.player);
                float down = m.head.xRot;
                m.head.xRot = -1.9F;
                com.xenowarriors.client.NeckClamp.apply(m, mc.player);
                float up = m.head.xRot;
                PackTests.check("heads: never tipped back or down past what a neck can do (no more face to the sky / top of the head)",
                        down <= com.xenowarriors.client.NeckClamp.DOWN + 0.001F && up >= -com.xenowarriors.client.NeckClamp.UP - 0.001F && m.hat.xRot == m.head.xRot, "down " + down + " up " + up);
            } else PackTests.check("heads: the player's model", false, String.valueOf(r));
        }, 3));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            int none = com.xenowarriors.bot.BotPartyGames.requestForTest(p, 2);
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.SAM, null);
            if (b != null) b.moveTo(p.getX() + 2, p.getY(), p.getZ() + 1, 0, 0);
            boolean on = com.xenowarriors.bot.BotPartyTime.start(p);
            int r0 = com.xenowarriors.bot.BotPartyGames.requested;
            int got = com.xenowarriors.bot.BotPartyGames.requestForTest(p, 2);
            PackTests.check("party games: at a party you can ask for one (Memory) and a bot plays it with you now - not without a party",
                    none == 0 && on && got == 1 && com.xenowarriors.bot.BotPartyGames.playingForTest(p) && com.xenowarriors.bot.BotPartyGames.requested == r0 + 1,
                    "no party " + none + " party " + on + " got " + got + " playing " + com.xenowarriors.bot.BotPartyGames.playingForTest(p));
        }), 30));
        l.add(new Step("dec_party_request", () -> {}, 3));
        l.add(new Step(null, () -> PackTests.server(p -> {
            int again = com.xenowarriors.bot.BotPartyGames.requestForTest(p, 6);
            PackTests.check("party games: not a second one while you're in one", again == 0, "again " + again);
            com.xenowarriors.bot.BotPartyTime.endEarlyForTest(p);
            PackTests.clear(p);
        }), 20));
    }

    /** Kamatsu Norio Style of Life: every note hit lands on who you're locked on to; an attack can come up as a skull note - hit it and it lands, let it pass and it's dodged. */
    /** (A blow big enough to get through the tester's DragonMineZ defence - a husk's 4 is soaked up to nothing - but never a killing one.) */
    /** DragonMineZ (with its forced character creation on) cancels every hit on someone who hasn't made their character yet. */
    static boolean dmzCreationProtected(net.minecraft.world.entity.LivingEntity e) {
        try {
            var m = Class.forName("com.dragonminez.common.events.ForgeCommonEvents").getDeclaredMethod("isCharacterCreationProtected", net.minecraft.world.entity.LivingEntity.class);
            m.setAccessible(true);
            return Boolean.TRUE.equals(m.invoke(null, e));
        } catch (Throwable t) {
            return false;
        }
    }

    static float skullBlow(net.minecraft.world.entity.player.Player p) { return p.getMaxHealth() * 0.5F; }

    static void styleOfLifeSkulls(Minecraft mc, List<Step> l) {
        final net.minecraft.world.entity.LivingEntity[] foe = new net.minecraft.world.entity.LivingEntity[1];
        final float[] hp = new float[2];
        final int[] n0 = new int[3];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.removeEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE);     // (the arena's Resistance V would stop every hit)
            p.setHealth(p.getMaxHealth());
            com.xenowarriors.recarnet.AuroraSecurity.testOff = true;      // (the arena's in Aurora City: a hit would move the fight to a Room)
            foe[0] = PackTests.husk(p, 0, 4);
            p.setYRot(0F); p.setXRot(0F);
            boolean on = new com.xenowarriors.skill.ffr.KamatsuNorio().use(p);
            PackTests.check("style of life: it starts (a rhythm fight)", on && com.xenowarriors.game.Rhythm.fightId(p) >= 0, "on " + on);
        }), 70));
        l.add(new Step(null, () -> PackTests.server(p -> {
            int id = com.xenowarriors.game.Rhythm.fightId(p);
            if (id < 0 || foe[0] == null) return;
            hp[0] = foe[0].getHealth();
            int h0 = com.xenowarriors.skill.ffr.KamatsuNorio.noteHits;
            com.xenowarriors.game.Rhythm.note(p, id, 3);
            com.xenowarriors.game.Rhythm.note(p, id, 2);
            float lost = hp[0] - foe[0].getHealth();
            PackTests.check("style of life: every note you hit lands a hit on who you're locked on to", com.xenowarriors.skill.ffr.KamatsuNorio.noteHits - h0 == 2 && lost > com.xenowarriors.skill.ffr.KamatsuNorio.NOTE_HIT,
                    "hits " + (com.xenowarriors.skill.ffr.KamatsuNorio.noteHits - h0) + " lost " + PackTests.f(lost) + " | " + com.xenowarriors.skill.ffr.KamatsuNorio.targetsForTest(p) + " foe " + foe[0].isAlive() + " " + PackTests.f(p.distanceTo(foe[0])));
            hp[1] = p.getHealth();
            n0[0] = com.xenowarriors.skill.ffr.KamatsuNorio.skullsHit; n0[1] = com.xenowarriors.skill.ffr.KamatsuNorio.skullsDodged;
            // far off: a note's hit teleports you in to land it - or it's a Karma Blast
            p.connection.teleport(foe[0].getX(), foe[0].getY(), foe[0].getZ() - 10, 0F, 0F);
            int dash0 = com.xenowarriors.skill.ffr.KamatsuNorio.dashes + com.xenowarriors.skill.ffr.KamatsuNorio.karmaBlasts;
            float far0 = foe[0].getHealth();
            com.xenowarriors.game.Rhythm.note(p, id, 3);
            PackTests.check("style of life: far off, a hit teleports you in to land it (or it's a Karma Blast)", com.xenowarriors.skill.ffr.KamatsuNorio.dashes + com.xenowarriors.skill.ffr.KamatsuNorio.karmaBlasts == dash0 + 1 && foe[0].getHealth() < far0,
                    "dashes " + com.xenowarriors.skill.ffr.KamatsuNorio.dashes + " blasts " + com.xenowarriors.skill.ffr.KamatsuNorio.karmaBlasts + " dist " + PackTests.f(p.distanceTo(foe[0])));
            // something under the floor (a cave) or behind a wall: no teleporting into the ground or through it
            {
                BlockPos below = BlockPos.containing(p.getX(), PackTests.HOME[1] - 7, p.getZ() + 3);
                var lv = p.serverLevel();
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = -1; dy <= 2; dy++)
                    lv.setBlock(below.offset(dx, dy, dz), dy == -1 ? Blocks.STONE.defaultBlockState() : dy == 2 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                var cave = PackTests.husk(p, 0, 0);
                cave.moveTo(below.getX() + 0.5, below.getY(), below.getZ() + 0.5, 0F, 0F);
                Vec3 was = p.position();
                int u0 = com.xenowarriors.skill.ffr.KamatsuNorio.unsafeMoves;
                boolean went = com.xenowarriors.skill.ffr.KamatsuNorio.dashForTest(p, cave);
                PackTests.check("style of life: an enemy in a cave under you - no teleporting down into the ground to it", !went && p.position().distanceTo(was) < 0.01
                        && com.xenowarriors.skill.ffr.KamatsuNorio.unsafeMoves > u0, "went " + went + " moved " + PackTests.f(p.position().distanceTo(was)) + " y " + PackTests.f(p.getY()));
                cave.discard();
            }
            boolean sent = com.xenowarriors.skill.ffr.KamatsuNorio.skullForTest(p, p.damageSources().magic(), skullBlow(p));
            if (!sent) PackTests.check("style of life: a skull note sent", false, "");
        }), 12));
        l.add(new Step("dec_skull_note", () -> {
            var sc = mc.screen instanceof com.xenowarriors.client.rhythm.RhythmScreen r ? r : null;
            int k = sc == null ? -1 : sc.skullsForTest();
            PackTests.check("style of life: attacked while dancing, a skull note comes up", k == 1, "screen " + mc.screen + " skulls " + k);
            PackTests.check("style of life: while it's on, only its song and your notes are heard (everything else muted)", com.xenowarriors.client.rhythm.RhythmScreen.quiet(), "screen " + mc.screen);
            int pose = com.xenowarriors.client.EntityPoses.action(mc.player);
            boolean dancing = pose == com.xenowarriors.anim.Poses.DANCE_WALK;
            for (int dn : com.xenowarriors.anim.Poses.DANCES) dancing |= pose == dn;
            PackTests.check("style of life: you dance (one of the dances, or dancing over to them)", dancing, "pose " + pose + " | " + com.xenowarriors.client.EntityPoses.debug(mc.player));
            com.xenowarriors.skill.ffr.KamatsuNorio.traceListeners = true;
            if (sc != null) sc.skullForTest(true);
        }, 8));
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean dmzSafe = dmzCreationProtected(p);      // (DragonMineZ stops every hit on you till you've made your character)
            PackTests.check("style of life: hit the skull note and that attack lands", com.xenowarriors.skill.ffr.KamatsuNorio.skullsHit == n0[0] + 1 && (p.getHealth() < hp[1] || dmzSafe),
                    "hit " + (com.xenowarriors.skill.ffr.KamatsuNorio.skullsHit - n0[0]) + " health " + PackTests.f(hp[1]) + " -> " + PackTests.f(p.getHealth()) + " dmz no character yet " + dmzSafe + " | " + com.xenowarriors.skill.ffr.KamatsuNorio.lastSkull);
            if (foe[0] != null) com.xenowarriors.skill.ffr.KamatsuNorio.skullForTest(p, p.damageSources().magic(), skullBlow(p));
            hp[1] = p.getHealth();
        }), 8));
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.rhythm.RhythmScreen r) r.skullForTest(false); }, 8));
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("style of life: let the skull note pass and the attack is dodged", com.xenowarriors.skill.ffr.KamatsuNorio.skullsDodged == n0[1] + 1 && p.getHealth() > hp[1] - skullBlow(p) * 0.8F,   // (the notes going by unplayed meanwhile sting a little: not the blow)
                    "dodged " + (com.xenowarriors.skill.ffr.KamatsuNorio.skullsDodged - n0[1]) + " health " + PackTests.f(hp[1]) + " -> " + PackTests.f(p.getHealth()));
        }), 10));
        // the song ends: no results screen holding you still - the screen's gone at once and you're free
        l.add(new Step(null, () -> { if (mc.screen instanceof com.xenowarriors.client.rhythm.RhythmScreen r) r.autoplayForTest(); }, 10));
        l.add(new Step(null, () -> {
            PackTests.check("style of life: when the song ends there's no results screen - you can move straight away", mc.screen == null, "screen " + mc.screen);
            PackTests.server(p -> {
                PackTests.check("style of life: ...and the fight's over on the server too", !com.xenowarriors.game.Rhythm.busy(p) && !com.xenowarriors.skill.ffr.KamatsuNorio.dancing(p), "busy " + com.xenowarriors.game.Rhythm.busy(p));
                com.xenowarriors.game.Rhythm.cancel(p);
                PackTests.clear(p);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.setHealth(p.getMaxHealth());
            });
        }, 10));
    }

    /** From Hard up, a story mission doesn't need anyone in particular: a protagonist's mission doesn't switch you, anyone can come. */
    static void hardAnyone(Minecraft mc, List<Step> l) {
        final String[] pm = new String[2];
        final CharacterType[] me = new CharacterType[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            com.xenowarriors.story.StoryDefs.Mission m = null;
            for (String path : new String[]{"rhalix", "mikiko", "s2_spr"}) {
                var pd = com.xenowarriors.story.StoryDefs.path(path);
                if (pd != null && m == null) for (var x : pd.missions()) if (x.as() != null) { m = x; pm[0] = path; pm[1] = x.id(); break; }
            }
            if (m == null) { PackTests.check("story on Hard: a protagonist's mission to try", false, ""); return; }
            me[0] = "rhalix".equals(m.as()) ? CharacterType.MIKIKO : CharacterType.RHALIX;
            com.xenowarriors.character.CharacterManager.setCharacter(p, me[0]);
            com.xenowarriors.story.Story.unlockForTest(p, 1);
            com.xenowarriors.story.Story.setDifficulty(p, 1);
            String below = com.xenowarriors.story.StoryRun.whoCanPlay(p, m).getString("mode");
            com.xenowarriors.story.Story.unlockForTest(p, 2);
            com.xenowarriors.story.Story.setDifficulty(p, 2);
            var who = com.xenowarriors.story.StoryRun.whoCanPlay(p, m);
            PackTests.check("story on Hard: the menu says anyone can play a protagonist's mission (Normal: just them)", "any".equals(who.getString("mode")) && who.getBoolean("you") && "as".equals(below),
                    "hard " + who.getString("mode") + " normal " + below);
            com.xenowarriors.story.StoryRun.testDiff = -1;
            com.xenowarriors.story.StoryRun.testStep(p, pm[0], pm[1], 0);
        }), 60));
        l.add(new Step(null, () -> PackTests.server(p -> {
            if (me[0] == null) return;
            var now = com.xenowarriors.character.ModCapabilities.getType(p);
            boolean in = com.xenowarriors.story.StoryRun.inRun(p);
            String sam = com.xenowarriors.story.StoryRun.notInMission(p, CharacterType.SAM), stevie = com.xenowarriors.story.StoryRun.notAsBot(p, CharacterType.STEVIE);
            PackTests.check("story on Hard: a protagonist's mission doesn't switch you, and anyone can come along",
                    in && now == me[0] && sam == null && stevie == null, "in " + in + " playing " + now.getId() + " sam " + sam + " stevie " + stevie);
            com.xenowarriors.story.StoryRun.quit(p, null);
            com.xenowarriors.story.Story.setDifficulty(p, 0);
            com.xenowarriors.story.Story.unlockForTest(p, 0);
        }), 20));
    }

    static void factionsAndBits(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            var gov = com.xenowarriors.faction.Faction.GOV;
            com.xenowarriors.faction.Reputation.setTasksForTest(p, gov, 0);
            int r0 = com.xenowarriors.faction.Reputation.get(p, gov);
            int full = com.xenowarriors.faction.RepRules.GOV_KILL_AGENT.apply(p);
            com.xenowarriors.faction.Reputation.setTasksForTest(p, gov, 5);
            int half = com.xenowarriors.faction.RepRules.GOV_KILL_AGENT.apply(p);
            com.xenowarriors.faction.Reputation.setTasksForTest(p, gov, 20);
            int floor = com.xenowarriors.faction.RepRules.GOV_KILL_AGENT.apply(p);
            int bonus = com.xenowarriors.faction.RepRules.GOV_KILL_SR.apply(p);
            PackTests.check("factions: tasks done for them soften what hurting their people costs (-10% each, down to a quarter)",
                    full == -25 && half == -12 && floor == -6 && bonus == 5, "full " + full + " after 5 tasks " + half + " after 20 " + floor + " (a gain stays " + bonus + ")");
            com.xenowarriors.faction.Reputation.setTasksForTest(p, gov, 0);
            com.xenowarriors.faction.Reputation.set(p, gov, r0);
            com.xenowarriors.story.StoryCards.forgetForTest(p);
            int c0 = com.xenowarriors.story.StoryCards.shown;
            com.xenowarriors.story.StoryCards.show(p, "kyle");
            com.xenowarriors.story.StoryCards.show(p, "kyle");
            PackTests.check("title cards: only the first time, kept through dying (with what lasts past a respawn)", com.xenowarriors.story.StoryCards.shown == c0 + 1
                    && p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getList("xw_cards_seen", 8).size() == 1, "shown " + (com.xenowarriors.story.StoryCards.shown - c0));
            int[] lv = new int[5], lv1 = new int[5];
            boolean up = true;
            for (int d = 0; d < 5; d++) { lv[d] = com.xenowarriors.story.StoryRun.foeLevel(2000, d, false, 40); lv1[d] = com.xenowarriors.story.StoryRun.foeLevel(2000, d, true, 1); if (d > 0 && (lv[d] <= lv[d - 1] || lv1[d] < lv1[d - 1])) up = false; }
            PackTests.check("story difficulty: each mode's enemies are higher level than the one below (a level-40 party on Very Hard meets level 45+)", up && lv[3] >= 45,
                    java.util.Arrays.toString(lv) + " bosses, level-1 party " + java.util.Arrays.toString(lv1));
            PackTests.check("totems of undying stack", new ItemStack(Items.TOTEM_OF_UNDYING).getMaxStackSize() == 16, "max " + new ItemStack(Items.TOTEM_OF_UNDYING).getMaxStackSize());
            PackTests.check("party limit goes up to 30", com.xenowarriors.bot.OffDuty.clampLimit(99) == 30, "");
            PackTests.check("Nightfall's nameless guardian isn't a Tower (or Journey) enemy", !com.xenowarriors.collection.Catalog.inTower("efn:guardian")
                    && !com.xenowarriors.collection.Catalog.all(p.serverLevel()).contains("efn:guardian"), "");
            // a DragonMineZ creature: never a mini-boss, never levelled
            String dmz = null;
            for (String id : com.xenowarriors.collection.Catalog.all(p.serverLevel())) if (id.startsWith("dragonminez:")) { dmz = id; break; }
            if (dmz != null) {
                PackTests.arena(p); PackTests.clear(p);
                var t = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new net.minecraft.resources.ResourceLocation(dmz));
                if (t != null && t.create(p.serverLevel()) instanceof net.minecraft.world.entity.Mob m) {
                    com.xenowarriors.boss.MiniBosses.make(m, null);                  // (as an older world's might be)
                    m.moveTo(p.getX() + 6, p.getY(), p.getZ());
                    m.setNoAi(true);
                    p.serverLevel().addFreshEntity(m);
                    dmzMob[0] = m;
                }
            } else PackTests.check("dmz mobs: no DragonMineZ (skipped)", true, "");
            // a Dragon Ball technique on the middle click
            boolean learned = com.xenowarriors.compat.DbSkills.learnForTest(p, "kamehameha");
            if (learned) {
                com.xenowarriors.toggle.Toggles.setRl(p, com.xenowarriors.toggle.Toggles.DB + "kamehameha");
                PackTests.check("middle click: a Dragon Ball technique can be on it", com.xenowarriors.toggle.Toggles.rlSkill(p).equals("db:kamehameha"), "rl " + com.xenowarriors.toggle.Toggles.rlSkill(p));
                com.xenowarriors.toggle.Toggles.setRl(p, "-");
            }
            PackTests.check("middle click: its cooldown is 30% of a slot's", com.xenowarriors.toggle.Toggles.RL_COOLDOWN == 0.3F, "");
            if (net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) {          // DragonMineZ's level cap: gone
                try {
                    Class<?> sdc = Class.forName("com.dragonminez.common.stats.StatsData");
                    Object sd = sdc.getConstructor(net.minecraft.world.entity.player.Player.class).newInstance(p);
                    Object st = sdc.getMethod("getStats").invoke(sd);
                    int lv0 = (Integer) sdc.getMethod("getLevel").invoke(sd);
                    int max = (Integer) sdc.getMethod("getConfiguredMaxValue").invoke(sd);
                    int each = (int) Math.min(Integer.MAX_VALUE / 8L, max * 3L / 2);              // (six stats at 1.5x the max value: past where the level used to stop)
                    for (String k : new String[]{"setStrength", "setStrikePower", "setResistance", "setVitality", "setKiPower", "setEnergy"}) st.getClass().getMethod(k, int.class).invoke(st, each);
                    int str = (Integer) st.getClass().getMethod("getStrength").invoke(st);
                    int dlv = (Integer) sdc.getMethod("getLevel").invoke(sd), room = (Integer) sdc.getMethod("getRemainingAssignableStats").invoke(sd);
                    PackTests.check("dmz: no level cap - past the max value (" + max + ") stats and the level keep going and there's room for more points", str == each && dlv > max && room > 0,
                            "fresh " + lv0 + " stat " + str + "/" + each + " level " + dlv + " room " + room);
                } catch (Throwable t) { PackTests.check("dmz: no level cap", false, String.valueOf(t)); }
            }
        }), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var m = dmzMob[0];
            if (m == null) return;
            PackTests.check("dmz mobs: no Xeno Warriors boosts (no mini-boss, level 1)", !com.xenowarriors.boss.MiniBosses.is(m) && com.xenowarriors.scaling.EnemyScaling.level(m) <= 1
                    && m.getMaxHealth() <= m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).getBaseValue() + 0.01,
                    m.getType().toShortString() + " boss " + com.xenowarriors.boss.MiniBosses.is(m) + " lvl " + com.xenowarriors.scaling.EnemyScaling.level(m) + " hp " + m.getMaxHealth());
            m.discard();
        }), 5));
    }
    private static final net.minecraft.world.entity.Mob[] dmzMob = new net.minecraft.world.entity.Mob[1];

    static void garage(Minecraft mc, List<Step> l) {
        final com.xenowarriors.vehicle.VehicleEntity[] car = new com.xenowarriors.vehicle.VehicleEntity[1];
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.vehicle.Garage.clearForTest(p);
            com.xenowarriors.economy.Money.add(p, 200_000, false);
            com.xenowarriors.vehicle.Garage.buy(p, "car");
            var cars = com.xenowarriors.vehicle.Garage.cars(p);
            PackTests.check("garage: buy a car with Money", cars.size() == 1, "cars " + cars.size());
            int slot = cars.isEmpty() ? 0 : cars.getCompound(0).getInt("slot");
            for (String u : new String[]{"engine", "engine", "armor", "nitro", "decal", "decal", "guns", "guns", "paint"}) com.xenowarriors.vehicle.Garage.upgrade(p, slot + "|" + u);
            com.xenowarriors.vehicle.Garage.upgrade(p, slot + "|guns");                         // (already maxed: nothing)
            var c = com.xenowarriors.vehicle.Garage.cars(p).getCompound(0);
            PackTests.check("garage: upgrades - engine 2, armor 1, nitro, flames, blasters + rockets, a new paint", c.getInt("eng") == 2 && c.getInt("arm") == 1 && c.getBoolean("nitro")
                    && c.getInt("decal") == 2 && c.getInt("guns") == 2 && c.getInt("var") == 1, c.toString());
            p.setYRot(0); p.setXRot(10);
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0F, 10F);
            com.xenowarriors.vehicle.Garage.summon(p, String.valueOf(slot));
            car[0] = com.xenowarriors.vehicle.Garage.outForTest(p, slot);
            var v = car[0];
            PackTests.check("garage: call it with the phone - it comes to you, upgraded", v != null && v.garage() && v.distanceTo(p) < 8
                    && v.topSpeed() > v.kind.maxSpeed * 1.2 && v.getMaxHealth() > v.kind.health && v.has(com.xenowarriors.vehicle.TechnicaBike.GUNS) && v.has(com.xenowarriors.vehicle.TechnicaBike.ROCKETS),
                    v == null ? "not out" : "dist " + PackTests.f(v.distanceTo(p)) + " speed " + v.topSpeed() + " hp " + v.getMaxHealth());
            if (v != null) p.connection.teleport(v.getX(), v.getY() + 2, v.getZ() - 9, 0F, 15F);
        }); }, 30));
        l.add(new Step("dec_garage_car", () -> {}, 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var v = car[0];
            if (v == null) return;
            int slot = v.garageSlot;
            com.xenowarriors.vehicle.Garage.summon(p, String.valueOf(slot));                   // (called again: the old one goes, a new one's here)
            var v2 = com.xenowarriors.vehicle.Garage.outForTest(p, slot);
            PackTests.check("garage: only one of it is ever out", v.isRemoved() && v2 != null && v2 != v, "old removed " + v.isRemoved());
            for (var it : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(30))) it.discard();
            if (v2 != null) v2.hurt(p.serverLevel().damageSources().explosion(null, null), 5000F);
            var c = com.xenowarriors.vehicle.Garage.cars(p).getCompound(0);
            PackTests.check("garage: wrecked, it's towed back for repairs (nothing dropped)", v2 != null && v2.isRemoved() && c.getLong("fix") > p.server.overworld().getGameTime()
                    && p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(20)).isEmpty(), c.toString());
        }), 10));
        l.add(new Step(null, () -> com.xenowarriors.client.PhoneScreen.openGarage(), 20));
        l.add(new Step("dec_garage_app", () -> {}, 5));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> com.xenowarriors.vehicle.Garage.clearForTest(p)); }, 5));
    }

    static void delivery(Minecraft mc, List<Step> l) {
        final BlockPos[] at = new BlockPos[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            var lv = p.serverLevel();
            BlockPos c = p.blockPosition().offset(4, 0, 0);
            lv.setBlock(c, com.xenowarriors.sky.ModBlocks.HOME_CHEST.get().defaultBlockState(), 3);
            if (lv.getBlockEntity(c) instanceof com.xenowarriors.home.HomeChestBlockEntity be) be.setOwner(p.getUUID());
            com.xenowarriors.bot.BotHome.placed(p, lv, c);
            at[0] = c;
            com.xenowarriors.economy.Money.add(p, 5000, false);
            long m0 = com.xenowarriors.economy.Money.get(p);
            com.xenowarriors.home.Deliveries.order(p, "0");                                       // (16 bread)
            PackTests.check("delivery: an order is on its way, paid for", com.xenowarriors.home.Deliveries.pendingForTest(p) == 1 && com.xenowarriors.economy.Money.get(p) == m0 - com.xenowarriors.home.Deliveries.CATALOGUE[0].price(),
                    "pending " + com.xenowarriors.home.Deliveries.pendingForTest(p) + " money " + (m0 - com.xenowarriors.economy.Money.get(p)));
            com.xenowarriors.home.Deliveries.dueForTest(p);
        }), 50));
        l.add(new Step(null, () -> PackTests.server(p -> {
            boolean in = p.serverLevel().getBlockEntity(at[0]) instanceof com.xenowarriors.home.HomeChestBlockEntity be && be.getItem(0).is(Items.BREAD) && be.getItem(0).getCount() == 16;
            PackTests.check("delivery: it arrives in your Home Chest", in && com.xenowarriors.home.Deliveries.pendingForTest(p) == 0, "pending " + com.xenowarriors.home.Deliveries.pendingForTest(p));
        }), 5));
        l.add(new Step(null, () -> com.xenowarriors.client.PhoneScreen.openDelivery(), 20));
        l.add(new Step("dec_delivery_app", () -> {}, 5));
        l.add(new Step(null, () -> { mc.setScreen(null); PackTests.server(p -> { if (at[0] != null) p.serverLevel().setBlock(at[0], Blocks.AIR.defaultBlockState(), 3); }); }, 5));
    }

    static void autoFoxHeal(Minecraft mc, List<Step> l) {
        final int[] n0 = new int[1];
        final float[] hp = new float[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            var a = com.xenowarriors.apl.Apl.Ability.AUTO_FOX_HEAL;
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.STEVIE);
            boolean notStevie = !com.xenowarriors.apl.Apl.availableTo(p, a) && com.xenowarriors.apl.Apl.buy(p, a) != null;
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.KAERU);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            boolean kaeru = com.xenowarriors.apl.Apl.availableTo(p, a);
            PackTests.check("auto fox heal: only characters who have Fox Heal can learn it", notStevie && kaeru, "stevie no " + notStevie + " kaeru " + kaeru);
            com.xenowarriors.apl.Apl.setForTest(p, a, 1);
            com.xenowarriors.toggle.Toggles.setEnabled(p, com.xenowarriors.toggle.Toggles.Entry.AUTO_FOX_HEAL, true);
            var fh = com.xenowarriors.apl.Apl.foxHeal(p);
            if (fh != null) com.xenowarriors.skill.SkillManager.setFreeCooldown(p, fh, 0);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.xenowarriors.karma.Karma.add(p, 300F);
            n0[0] = com.xenowarriors.apl.Apl.autoFoxHeals;
        }), 20));                                                                     // (its own max health settles first: the last character's was still on)
        l.add(new Step(null, () -> PackTests.server(p -> {
            p.setHealth(p.getMaxHealth() * 0.3F);
            hp[0] = p.getHealth();
        }), 50));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var fh = com.xenowarriors.apl.Apl.foxHeal(p);
            com.xenowarriors.XenoWarriors.LOGGER.info("XW state at {}: {}", "fox heal", PackDownTests.state(p));
            PackTests.check("auto fox heal: hurt, Fox Heal goes off by itself (not slotted) and starts its cooldown", com.xenowarriors.apl.Apl.autoFoxHeals > n0[0] && p.getHealth() > hp[0] + 2
                    && fh != null && com.xenowarriors.skill.SkillManager.freeCooldownLeft(p, fh) > 20 * 15,
                    "heals " + (com.xenowarriors.apl.Apl.autoFoxHeals - n0[0]) + " hp " + PackTests.f(hp[0]) + " -> " + PackTests.f(p.getHealth()) + " cd " + (fh == null ? -1 : com.xenowarriors.skill.SkillManager.freeCooldownLeft(p, fh)));
            com.xenowarriors.apl.Apl.setForTest(p, com.xenowarriors.apl.Apl.Ability.AUTO_FOX_HEAL, 0);
            p.setHealth(p.getMaxHealth());
            com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.MIKIKO);
        }), 5));
    }

    static void newBaseKits(Minecraft mc, List<Step> l) {
        final BlockPos[] chest = new BlockPos[1], origin = new BlockPos[1];
        Object[][] kits = {
                {com.xenowarriors.home.BaseKits.Kind.TREEHOUSE, 140, 0, "treehouse", new int[]{0, 8, 0}, "dark_oak_log", 40, 30, 0},
                {com.xenowarriors.home.BaseKits.Kind.LAKE_HOUSE, 140, 120, "lake_house", new int[]{-8, 0, 17}, "water", 30, 45, 0},
                {com.xenowarriors.home.BaseKits.Kind.BUNKER, -140, 120, "bunker", new int[]{0, -13, 0}, "deepslate_tiles", 18, 25, 2},
                {com.xenowarriors.home.BaseKits.Kind.DOME_LAB, -140, 0, "dome_lab", new int[]{0, 12, 0}, "white_concrete", 30, 40, 2},
                {com.xenowarriors.home.BaseKits.Kind.TRAINING_GROUNDS, 0, -150, "training_grounds", new int[]{20, 0, 0}, "lodestone", 30, 40, 3},
                {com.xenowarriors.home.BaseKits.Kind.MOUNTAIN_DOJO, 150, -150, "mountain_dojo", new int[]{3, 3, 18}, "red_terracotta", 25, 40, 0},
                {com.xenowarriors.home.BaseKits.Kind.DESERT_OASIS, -150, -150, "desert_oasis", new int[]{0, 10, -16}, "gold_block", 30, 40, 2}};
        for (Object[] k : kits) {
            var kind = (com.xenowarriors.home.BaseKits.Kind) k[0];
            l.add(new Step(null, () -> PackTests.server(p -> {
                var lv = p.serverLevel();
                if (chest[0] != null) lv.setBlock(chest[0], Blocks.AIR.defaultBlockState(), 3);
                if (origin[0] == null) origin[0] = p.blockPosition();                       // (all four round where you started, not where the camera went)
                int x = origin[0].getX() + (Integer) k[1], z = origin[0].getZ() + (Integer) k[2];
                lv.getChunk(x >> 4, z >> 4);
                BlockPos g = new BlockPos(x, lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
                int pods0 = com.xenowarriors.home.BaseKits.pods;
                boolean built = com.xenowarriors.home.BaseKits.build(lv, p, g, kind);
                int pods = com.xenowarriors.home.BaseKits.pods - pods0;
                int[] o = (int[]) k[4];
                var st = lv.getBlockState(g.offset(o[0], o[1], o[2]));
                String want = (String) k[5];
                boolean part = String.valueOf(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(st.getBlock())).endsWith(want);
                boolean bunkerLit = kind != com.xenowarriors.home.BaseKits.Kind.BUNKER || lv.getBlockState(g.offset(4, -7, 0)).getOptionalValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT).orElse(false);
                PackTests.check("base kits: a " + kind.title + " goes up (its Home Chest yours)", built && part && bunkerLit, "built " + built + " " + st + " lamp " + bunkerLit);
                chest[0] = null;
                for (int dx = -30; dx <= 30 && chest[0] == null; dx++) for (int dz = -30; dz <= 30 && chest[0] == null; dz++) for (int dy = -16; dy <= 26; dy++) {
                    var b = g.offset(dx, dy, dz);
                    if (lv.getBlockEntity(b) instanceof com.xenowarriors.home.HomeChestBlockEntity be && p.getUUID().equals(be.owner())) { chest[0] = b; break; }
                }
                // its healing pods (both halves standing), its Home Key, its name
                int standing = 0;                                                   // (each pod the kit placed: both halves still there)
                for (BlockPos at : com.xenowarriors.home.BaseKits.podsAt) {
                    var b = lv.getBlockState(at);
                    if (b.is(com.xenowarriors.sky.ModBlocks.HEALING_POD.get()) && b.getValue(com.xenowarriors.gov.HealingPodBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                            && lv.getBlockState(at.above()).is(com.xenowarriors.sky.ModBlocks.HEALING_POD.get())) standing++;
                }
                int wantPods = (Integer) k[8];
                PackTests.check("base kits: a " + kind.title + " comes with its healing pods (" + wantPods + ")", pods == wantPods && standing == wantPods, "placed " + pods + " standing " + standing);
                boolean key = false;
                if (chest[0] != null && lv.getBlockEntity(chest[0]) instanceof com.xenowarriors.home.HomeChestBlockEntity be)
                    for (int i = 0; i < be.getContainerSize(); i++) key |= be.getItem(i).is(com.xenowarriors.item.ModItems.HOME_KEY.get());
                var base = chest[0] == null ? null : com.xenowarriors.home.HomeBases.at(lv, chest[0]);
                String name = base == null ? "-" : com.xenowarriors.home.HomeBases.name(p.server, base);
                PackTests.check("base kits: a " + kind.title + " leaves a Home Key in its chest, the base named after it", key && name.equals(kind.title), "key " + key + " name " + name);
                p.teleportTo(lv, x + 0.5, g.getY() + (Integer) k[6], z + (Integer) k[7] + 0.5, 180F, 35F);
                p.getAbilities().flying = true; p.onUpdateAbilities();
            }), 60));
            l.add(new Step("dec_base_" + k[3], () -> {}, 5));
        }
        homeKey(mc, l, chest);
        l.add(new Step(null, () -> PackTests.server(p -> { if (chest[0] != null) p.serverLevel().setBlock(chest[0], Blocks.AIR.defaultBlockState(), 3); }), 5));
    }

    /** Bots at your base: spares into the Home Chest (and what they're missing out), crafting from the chests there, cooking the raw food in them. */
    static void botsAtBase(Minecraft mc, List<Step> l) {
        final BlockPos[] at = new BlockPos[3];                                        // the Home Chest, a chest, a furnace
        final com.xenowarriors.bot.PartyBotEntity[] bot = new com.xenowarriors.bot.PartyBotEntity[1];
        final int[] cooked0 = new int[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.arena(p); PackTests.clear(p);
            var lv = p.serverLevel();
            BlockPos base = p.blockPosition();
            at[0] = base.offset(6, 0, 4); at[1] = base.offset(-6, 0, 6); at[2] = base.offset(-10, 0, 6);
            lv.setBlock(at[0], com.xenowarriors.sky.ModBlocks.HOME_CHEST.get().defaultBlockState(), 3);
            if (lv.getBlockEntity(at[0]) instanceof com.xenowarriors.home.HomeChestBlockEntity hc) hc.setOwner(p.getUUID());
            boolean claimed = com.xenowarriors.home.HomeBases.claim(p.server, lv, at[0], p.getUUID());
            var crowd = com.xenowarriors.home.HomeBases.crowding(lv, at[0], at[0]);
            PackTests.check("bots at base: a base for the tests", claimed, "crowded by " + (crowd == null ? "-" : crowd.pos().toShortString()));
            lv.setBlock(at[1], Blocks.CHEST.defaultBlockState(), 3);
            lv.setBlock(at[2], Blocks.FURNACE.defaultBlockState(), 3);
            var b = com.xenowarriors.bot.PartyBots.spawn(p, CharacterType.STEVIE, new net.minecraft.nbt.CompoundTag());
            bot[0] = b;
            if (b == null || !(lv.getBlockEntity(at[0]) instanceof com.xenowarriors.home.HomeChestBlockEntity hc)) { PackTests.check("bots at base: a bot", false, ""); return; }
            b.moveTo(base.getX() + 2.5, base.getY(), base.getZ() + 2.5, 0F, 0F);
            for (int i = 0; i < b.inventory.getContainerSize(); i++) b.inventory.setItem(i, ItemStack.EMPTY);
            // spares: two phones and three battery packs - one of each kept, the rest in the Home Chest
            b.inventory.addItem(new ItemStack(com.xenowarriors.item.ModItems.PHONE.get()));
            b.inventory.addItem(new ItemStack(com.xenowarriors.item.ModItems.PHONE.get()));
            b.inventory.addItem(new ItemStack(com.xenowarriors.item.ModItems.BATTERY_PACK.get(), 3));
            int s0 = com.xenowarriors.bot.BotSpares.stored;
            com.xenowarriors.bot.BotSpares.atChestForTest(b, p, hc);
            int phones = 0, packs = 0, inPhones = 0, inPacks = 0;
            for (int i = 0; i < b.inventory.getContainerSize(); i++) { var s = b.inventory.getItem(i); if (s.is(com.xenowarriors.item.ModItems.PHONE.get())) phones += s.getCount(); if (s.is(com.xenowarriors.item.ModItems.BATTERY_PACK.get())) packs += s.getCount(); }
            for (int i = 0; i < hc.getContainerSize(); i++) { var s = hc.getItem(i); if (s.is(com.xenowarriors.item.ModItems.PHONE.get())) inPhones += s.getCount(); if (s.is(com.xenowarriors.item.ModItems.BATTERY_PACK.get())) inPacks += s.getCount(); }
            PackTests.check("bots at base: spares (a second phone, extra battery packs) go in the Home Chest, one of each kept",
                    phones == 1 && packs == 1 && inPhones == 1 && inPacks == 2 && com.xenowarriors.bot.BotSpares.stored - s0 == 3,
                    "bag " + phones + "/" + packs + " chest " + inPhones + "/" + inPacks);
            // a Space Pod in the Home Chest: a bot without one takes it
            var podId = net.minecraft.resources.ResourceLocation.tryParse("dragonminez:saiyan_ship");
            var pod = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(podId);
            if (pod != null && pod != Items.AIR) {
                hc.insert(new ItemStack(pod));
                int f0 = com.xenowarriors.bot.BotSpares.fetched;
                com.xenowarriors.bot.BotSpares.atChestForTest(b, p, hc);
                boolean has = false;
                for (int i = 0; i < b.inventory.getContainerSize(); i++) has |= b.inventory.getItem(i).is(pod);
                PackTests.check("bots at base: a bot without a Space Pod takes the one in the Home Chest", has && com.xenowarriors.bot.BotSpares.fetched == f0 + 1, "has " + has);
            }
            // crafting from a chest at the base: two sticks out of the chest into its bag
            if (lv.getBlockEntity(at[1]) instanceof net.minecraft.world.Container c) {
                c.setItem(0, new ItemStack(Items.STICK, 5));
                boolean got = com.xenowarriors.bot.BotCrafting.takeFromBaseForTest(b, List.of(net.minecraft.world.item.crafting.Ingredient.of(Items.STICK), net.minecraft.world.item.crafting.Ingredient.of(Items.STICK)));
                int bag = 0;
                for (int i = 0; i < b.inventory.getContainerSize(); i++) if (b.inventory.getItem(i).is(Items.STICK)) bag += b.inventory.getItem(i).getCount();
                PackTests.check("bots at base: a bot crafting takes what it's short of from the chests at your base", got && bag == 2 && c.getItem(0).getCount() == 3, "got " + got + " bag " + bag + " chest " + c.getItem(0).getCount());
                // then raw food in that chest: a bot cooks it
                c.setItem(0, ItemStack.EMPTY);
                c.setItem(4, new ItemStack(Items.BEEF, 10));
            }
            p.setHealth(p.getMaxHealth());                                             // (hurt from the checks before: "owner in danger", nobody cooks)
            for (int i = 0; i < b.inventory.getContainerSize(); i++) b.inventory.setItem(i, ItemStack.EMPTY);
            cooked0[0] = com.xenowarriors.bot.BotCooking.cooked;
            com.xenowarriors.bot.BotCooking.readyForTest(p);
        }), 40));
        // (a new bot waits 10 s before errands - 'hurt recently' - then walks, cooks, walks back)
        for (int k = 0; k < 10; k++) l.add(new Step(null, () -> PackTests.server(p -> PackTests.log("bots at base: cooking " + com.xenowarriors.bot.BotCooking.stageForTest(p)
                + (bot[0] == null ? "" : " bot at " + bot[0].blockPosition().toShortString() + " errand " + bot[0].errand))), 60));
        l.add(new Step("dec_bot_cooking", () -> PackTests.server(p -> {
            int beef = 0, steak = 0;
            if (at[1] != null && p.serverLevel().getBlockEntity(at[1]) instanceof net.minecraft.world.Container c)
                for (int i = 0; i < c.getContainerSize(); i++) { if (c.getItem(i).is(Items.BEEF)) beef += c.getItem(i).getCount(); if (c.getItem(i).is(Items.COOKED_BEEF)) steak += c.getItem(i).getCount(); }
            com.xenowarriors.XenoWarriors.LOGGER.info("XW state at {}: {}", "cooking", PackDownTests.state(p));
            PackTests.check("bots at base: raw food in a chest there - a bot cooks it (at the furnace) and puts it back",
                    beef == 0 && steak == 10 && com.xenowarriors.bot.BotCooking.cooked - cooked0[0] == 10,
                    "raw " + beef + " cooked " + steak + " stage " + com.xenowarriors.bot.BotCooking.stageForTest(p));
        }), 5));
        l.add(new Step(null, () -> PackTests.server(p -> {
            for (BlockPos b : at) if (b != null) p.serverLevel().setBlock(b, Blocks.AIR.defaultBlockState(), 3);
            PackTests.clear(p);
        }), 5));
    }

    /** The Home Key, on the last kit's base: its list, a name, a trip there (and none without a key). */
    static void homeKey(Minecraft mc, List<Step> l, BlockPos[] chest) {
        final String[] key = new String[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            var lv = p.serverLevel();
            var base = chest[0] == null ? null : com.xenowarriors.home.HomeBases.at(lv, chest[0]);
            if (base == null) { PackTests.check("home key: the base is there", false, "no base"); return; }
            key[0] = com.xenowarriors.home.HomeBases.key(base);
            boolean listed = com.xenowarriors.home.HomeKeys.bases(p).contains(base);
            com.xenowarriors.home.HomeKeys.rename(p, key[0] + "|  \u00a7cMy Oasis | by the spring  ");
            String n1 = com.xenowarriors.home.HomeBases.name(p.server, base);
            com.xenowarriors.home.HomeKeys.rename(p, key[0] + "|" + "x".repeat(50));
            String n2 = com.xenowarriors.home.HomeBases.name(p.server, base);
            com.xenowarriors.home.HomeKeys.rename(p, key[0] + "|   ");
            String n3 = com.xenowarriors.home.HomeBases.name(p.server, base);
            com.xenowarriors.home.HomeKeys.rename(p, key[0] + "|Oasis Home");
            String n4 = com.xenowarriors.home.HomeBases.name(p.server, base);
            PackTests.check("home key: it lists your bases; you can name them (no colour codes, 32 letters at most, blank is Home Base) and rename them",
                    listed && n1.equals("My Oasis | by the spring") && n2.length() == 32 && n3.equals("Home Base") && n4.equals("Oasis Home"),
                    "listed " + listed + " '" + n1 + "' " + n2.length() + " '" + n3 + "' '" + n4 + "'");
            // no key: no trip; with one: there, standing beside the chest
            p.getInventory().clearOrCountMatchingItems(s -> s.is(com.xenowarriors.item.ModItems.HOME_KEY.get()), -1, p.inventoryMenu.getCraftSlots());
            p.getCooldowns().removeCooldown(com.xenowarriors.item.ModItems.HOME_KEY.get());
            p.teleportTo(lv, chest[0].getX() + 120.5, chest[0].getY() + 30, chest[0].getZ() + 0.5, 0F, 0F);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);                  // (the arena's in Aurora City: no leaving it by key otherwise)
            int t0 = com.xenowarriors.home.HomeKeys.trips;
            com.xenowarriors.home.HomeKeys.go(p, key[0]);
            boolean stayed = com.xenowarriors.home.HomeKeys.trips == t0 && p.distanceToSqr(chest[0].getCenter()) > 100 * 100;
            p.getInventory().add(new ItemStack(com.xenowarriors.item.ModItems.HOME_KEY.get()));
            com.xenowarriors.home.HomeKeys.go(p, key[0]);
            double d = Math.sqrt(p.distanceToSqr(chest[0].getCenter()));
            var feet = p.blockPosition();
            boolean room = lv.getBlockState(feet).getCollisionShape(lv, feet).isEmpty() && lv.getBlockState(feet.above()).getCollisionShape(lv, feet.above()).isEmpty();
            boolean cool = p.getCooldowns().isOnCooldown(com.xenowarriors.item.ModItems.HOME_KEY.get());
            int t1 = com.xenowarriors.home.HomeKeys.trips;
            com.xenowarriors.home.HomeKeys.go(p, key[0]);                              // (recharging: no second trip)
            com.xenowarriors.XenoWarriors.LOGGER.info("XW state at {}: {}", "home key", PackDownTests.state(p));
            PackTests.check("home key: Go takes you to the base's Home Chest (not without a key; then it recharges)",
                    stayed && t1 == t0 + 1 && d < 6 && room && cool && com.xenowarriors.home.HomeKeys.trips == t1,
                    "stayed " + stayed + " trips " + (t1 - t0) + " dist " + String.format("%.1f", d) + " room " + room + " cool " + cool);
            boolean sold = false;
            for (var o : com.xenowarriors.shop.Shopkeepers.offers()) sold |= o.item().get().is(com.xenowarriors.item.ModItems.HOME_KEY.get());
            PackTests.check("home key: the shop sells spares", sold, "sold " + sold);
            com.xenowarriors.home.HomeKeys.sync(p);
            p.setYRot(180F); p.setXRot(10F);
        }), 20));
        l.add(new Step(null, () -> mc.setScreen(new com.xenowarriors.client.HomeKeyScreen()), 10));
        l.add(new Step("dec_homekey", () -> {
            var t = com.xenowarriors.network.PhoneDataPacket.client("homekey").getList("bases", 10);
            boolean shown = false;
            for (int i = 0; i < t.size(); i++) shown |= t.getCompound(i).getString("name").equals("Oasis Home") && t.getCompound(i).getBoolean("here");
            PackTests.check("home key: its screen lists the base by name (you're here)", mc.screen instanceof com.xenowarriors.client.HomeKeyScreen && shown, "screen " + mc.screen + " bases " + t.size());
        }, 5));
        l.add(new Step(null, () -> mc.setScreen(null), 5));
    }
}
