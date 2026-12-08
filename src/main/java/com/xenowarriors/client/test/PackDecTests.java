package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest.Step;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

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
                    for (String k : new String[]{"setStrength", "setStrikePower", "setResistance", "setVitality", "setKiPower", "setEnergy"}) st.getClass().getMethod(k, int.class).invoke(st, 20000);
                    int lv = (Integer) sdc.getMethod("getLevel").invoke(sd), room = (Integer) sdc.getMethod("getRemainingAssignableStats").invoke(sd);
                    int max = (Integer) sdc.getMethod("getConfiguredMaxValue").invoke(sd);
                    PackTests.check("dmz: no level cap - past the max value (" + max + ") the level keeps going and there's room for more points", lv > max && room > 0,
                            "fresh " + lv0 + " with 120,000 stats " + lv + " room " + room);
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
            p.setHealth(p.getMaxHealth() * 0.3F);
            hp[0] = p.getHealth();
        }), 50));
        l.add(new Step(null, () -> PackTests.server(p -> {
            var fh = com.xenowarriors.apl.Apl.foxHeal(p);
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
                {com.xenowarriors.home.BaseKits.Kind.TREEHOUSE, 140, 0, "treehouse", new int[]{0, 8, 0}, "dark_oak_log", 40, 30},
                {com.xenowarriors.home.BaseKits.Kind.LAKE_HOUSE, 140, 120, "lake_house", new int[]{-8, 0, 17}, "water", 30, 45},
                {com.xenowarriors.home.BaseKits.Kind.BUNKER, -140, 120, "bunker", new int[]{0, -13, 0}, "deepslate_tiles", 18, 25},
                {com.xenowarriors.home.BaseKits.Kind.DOME_LAB, -140, 0, "dome_lab", new int[]{0, 12, 0}, "white_concrete", 30, 40}};
        for (Object[] k : kits) {
            var kind = (com.xenowarriors.home.BaseKits.Kind) k[0];
            l.add(new Step(null, () -> PackTests.server(p -> {
                var lv = p.serverLevel();
                if (chest[0] != null) lv.setBlock(chest[0], Blocks.AIR.defaultBlockState(), 3);
                if (origin[0] == null) origin[0] = p.blockPosition();                       // (all four round where you started, not where the camera went)
                int x = origin[0].getX() + (Integer) k[1], z = origin[0].getZ() + (Integer) k[2];
                lv.getChunk(x >> 4, z >> 4);
                BlockPos g = new BlockPos(x, lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
                boolean built = com.xenowarriors.home.BaseKits.build(lv, p, g, kind);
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
                p.teleportTo(lv, x + 0.5, g.getY() + (Integer) k[6], z + (Integer) k[7] + 0.5, 180F, 35F);
                p.getAbilities().flying = true; p.onUpdateAbilities();
            }), 60));
            l.add(new Step("dec_base_" + k[3], () -> {}, 5));
        }
        l.add(new Step(null, () -> PackTests.server(p -> { if (chest[0] != null) p.serverLevel().setBlock(chest[0], Blocks.AIR.defaultBlockState(), 3); }), 5));
    }
}
