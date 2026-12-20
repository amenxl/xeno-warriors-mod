package com.xenowarriors.npc;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * Some townsfolk have a pet at their heels wherever they go: a wolf or a cat, or one of the pets Mikiko and Rhalix keep -
 * a fox (with a level: most are young, a rare one comes grown and strong) or a winged companion (a bat, a parrot...;
 * a rare one in a rare colour). Right-click its owner and they'll tell you about it - and for some Money they'll let you
 * have it, if you've room for it in your Pets menu (and can keep that kind: foxes Mikiko and the Fox Kin, winged ones
 * Rhalix). Someone with a pet for sale says so over their head. A pet whose owner is gone (moved on, despawned) goes too.
 * The Pet Dealer (PetDealers) sells only these - the mod's own pets.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HumanPets {
    private HumanPets() {}

    public static final float CHANCE = 0.18F;
    public static final int WOLF_PRICE = 400, CAT_PRICE = 300, FOX_PRICE = 500, WING_PRICE = 350;
    /** A rare one: how often, and a rare winged companion's price. */
    public static final float RARE = 0.07F;
    public static final int RARE_WING_PRICE = 1400;
    static final String WANTS = "xw_wants_pet", PET = "xw_pet", OWNER = "xw_pet_owner", LEVEL = "xw_pet_level", IS_RARE = "xw_pet_rare";
    static final String[] NAMES = {"Biscuit", "Shadow", "Mochi", "Rex", "Luna", "Pepper", "Bandit", "Ziggy", "Kiwi", "Bear", "Nala", "Pumpkin", "Ash", "Sushi",
            "Ember", "Kitsu", "Nibbles", "Comet", "Pip", "Hoshi"};
    /** (Tests) pets given out and sold; sales turned down for no room / the wrong keeper. */
    public static int given, sold, noRoom, wrongKeeper;

    /** At spawn: this one may get a pet (made on its first tick, once it's in the world). */
    static void roll(HumanNpcEntity h, net.minecraft.util.RandomSource r) {
        if (r.nextFloat() < CHANCE) h.getPersistentData().putBoolean(WANTS, true);
    }

    /** What a townsperson's pet is: mostly wolves and cats, some foxes, a few winged companions. */
    static EntityType<? extends Mob> pick(net.minecraft.util.RandomSource r, boolean modOnly) {
        float f = r.nextFloat();
        if (!modOnly) {
            if (f < 0.33F) return EntityType.WOLF;
            if (f < 0.62F) return EntityType.CAT;
            f = (f - 0.62F) / 0.38F;
        }
        if (f < 0.5F) return EntityType.FOX;
        if (f < 0.72F) return EntityType.BAT;
        if (f < 0.86F) return EntityType.PARROT;
        if (f < 0.94F) return EntityType.CHICKEN;
        return EntityType.BEE;
    }

    /** (Tests) gives this person a pet now (a wolf or a cat). */
    public static Entity give(HumanNpcEntity h, boolean wolf) { return give(h, wolf ? EntityType.WOLF : EntityType.CAT, false, 0); }

    /** Gives this person (or the Pet Dealer) a pet of this kind; {@code rare} 1 makes it a rare one, 0 never, -1 by chance. */
    public static Mob give(HumanNpcEntity h, EntityType<? extends Mob> type, boolean dealer, int rare) {
        if (!(h.level() instanceof ServerLevel s)) return null;
        Mob pet = type.create(s);
        if (pet == null) return null;
        double a = s.random.nextDouble() * Math.PI * 2;
        pet.moveTo(h.getX() + Math.cos(a) * 1.2, h.getY() + (pet instanceof net.minecraft.world.entity.ambient.Bat ? 1.5 : 0), h.getZ() + Math.sin(a) * 1.2, h.getYRot(), 0F);
        try { pet.finalizeSpawn(s, s.getCurrentDifficultyAt(h.blockPosition()), MobSpawnType.EVENT, null, null); } catch (Throwable ignored) {}
        if (pet instanceof net.minecraft.world.entity.AgeableMob am) am.setAge(0);
        boolean isRare = rare > 0 || rare < 0 && s.random.nextFloat() < RARE;
        if (pet instanceof Fox) {
            int lv = isRare ? 120 + s.random.nextInt(281) : 1 + s.random.nextInt(25);   // (a rare one: grown and strong already)
            pet.getPersistentData().putInt(LEVEL, lv);
        } else if (com.xenowarriors.wing.WingPets.winged(pet)) {
            int skins = com.xenowarriors.wing.WingPets.SKINS.length;
            pet.getPersistentData().putInt(com.xenowarriors.wing.WingPets.SKIN_KEY, isRare && skins > 3 ? 3 + s.random.nextInt(skins - 3) : 0);   // (a rare colour)
        }
        if (isRare) pet.getPersistentData().putBoolean(IS_RARE, true);
        pet.setCustomName(Component.literal(NAMES[s.random.nextInt(NAMES.length)]));
        pet.setPersistenceRequired();
        pet.getPersistentData().putUUID(OWNER, h.getUUID());
        s.addFreshEntity(pet);
        if (!dealer) h.getPersistentData().putUUID(PET, pet.getUUID());
        h.getPersistentData().remove(WANTS);
        given++;
        return pet;
    }

    /** Still up for sale: alive, nobody's yet. */
    static boolean forSale(Mob m) {
        if (m == null || !m.isAlive()) return false;
        if (m instanceof TamableAnimal t && t.isTame()) return false;
        if (m instanceof Fox f && com.xenowarriors.fox.FoxPets.ownerOf(f) != null) return false;
        if (com.xenowarriors.wing.WingPets.winged(m) && com.xenowarriors.wing.WingPets.ownerOf(m) != null) return false;
        return true;
    }

    static Mob pet(HumanNpcEntity h) {
        if (!h.getPersistentData().hasUUID(PET) || !(h.level() instanceof ServerLevel s)) return null;
        Entity e = s.getEntity(h.getPersistentData().getUUID(PET));
        return e instanceof Mob m && forSale(m) ? m : null;
    }

    /** Every second from the person's tick: the pet made, and kept at their heels. */
    static void tick(HumanNpcEntity h) {
        if (h.tickCount % 20 != 5 || !(h.level() instanceof ServerLevel)) return;
        if (PetDealers.is(h)) { PetDealers.tick(h); return; }
        if (com.xenowarriors.shop.Shopkeepers.is(h) || com.xenowarriors.shop.AuroraTraders.is(h)) {   // (a glint over the Shopkeeper / Aurora Trader now and then: easy to spot)
            if (h.tickCount % 60 == 5 && h.level() instanceof ServerLevel s) s.sendParticles(ParticleTypes.HAPPY_VILLAGER, h.getX(), h.getY() + h.getBbHeight() + 0.5, h.getZ(), 3, 0.25, 0.15, 0.25, 0);
            return;
        }
        if (h.getPersistentData().getBoolean(WANTS) && !h.raider() && !h.skyHater() && !h.carriesSoul() && !h.defender()) { give(h, pick(h.getRandom(), false), false, -1); return; }
        Mob p = pet(h);
        if (p == null) { if (h.getPersistentData().contains(PET)) { h.getPersistentData().remove(PET); label(h, false); } return; }
        if (h.tickCount % 100 == 5) label(h, true);
        heel(h, p, 24, 5);
    }

    /** Kept near: teleported back from far, walked back from a little way. */
    static void heel(HumanNpcEntity h, Mob p, double far, double near) {
        double d = p.distanceToSqr(h);
        if (d > far * far) p.teleportTo(h.getX() + 0.8, h.getY() + (p instanceof net.minecraft.world.entity.ambient.Bat ? 1.5 : 0), h.getZ() + 0.8);
        else if (d > near * near && !(p instanceof net.minecraft.world.entity.ambient.Bat)) p.getNavigation().moveTo(h, 1.15);
    }

    /** Over their head: they've a pet for sale (shown, or taken away once it's gone). */
    static void label(HumanNpcEntity h, boolean on) {
        if (com.xenowarriors.shop.Shopkeepers.is(h) || com.xenowarriors.shop.AuroraTraders.is(h) || h.raider() || h.skyHater()) return;
        boolean had = h.getPersistentData().getBoolean("xw_pet_label");
        if (on == had) return;
        if (on) {
            h.getPersistentData().putBoolean("xw_pet_label", true);
            h.getPersistentData().putBoolean("xw_pet_label_named", h.hasCustomName());
            if (!h.hasCustomName()) h.setCustomName(Component.literal("Pet for sale").withStyle(ChatFormatting.AQUA));
            h.setCustomNameVisible(true);
        } else {
            if (!h.getPersistentData().getBoolean("xw_pet_label_named")) { h.setCustomName(null); h.setCustomNameVisible(false); }
            h.getPersistentData().remove("xw_pet_label");
            h.getPersistentData().remove("xw_pet_label_named");
        }
    }

    // ---------------------------------------------------------------- what it is, what it costs

    static String kind(Mob m) {
        if (m instanceof Wolf) return "wolf";
        if (m instanceof Cat) return "cat";
        if (m instanceof Fox) return "fox";
        if (m instanceof net.minecraft.world.entity.ambient.Bat) return "bat";
        if (m instanceof net.minecraft.world.entity.animal.Parrot) return "parrot";
        if (m instanceof net.minecraft.world.entity.animal.Chicken) return "chicken";
        if (m instanceof net.minecraft.world.entity.animal.Bee) return "bee";
        return "pet";
    }

    public static int level(Mob m) { return m instanceof Fox ? Math.max(1, m.getPersistentData().getInt(LEVEL)) : 0; }
    public static boolean rare(Mob m) { return m.getPersistentData().getBoolean(IS_RARE); }

    /** Its price: a fox by its level (a rare one twice over), a rare winged companion much more. */
    public static int price(Mob m) {
        if (m instanceof Wolf) return WOLF_PRICE;
        if (m instanceof Cat) return CAT_PRICE;
        if (m instanceof Fox) return (FOX_PRICE + level(m) * 12) * (rare(m) ? 2 : 1);
        return rare(m) ? RARE_WING_PRICE : WING_PRICE;
    }

    static String describe(Mob m) {
        String name = m.getCustomName() == null ? "it" : m.getCustomName().getString();
        String what = (rare(m) ? "rare " : "") + kind(m);
        String extra = m instanceof Fox ? ", level " + level(m) : rare(m) && com.xenowarriors.wing.WingPets.winged(m) ? ", " + com.xenowarriors.wing.WingPets.SKINS[Math.max(0, Math.min(com.xenowarriors.wing.WingPets.SKINS.length - 1,
                m.getPersistentData().getInt(com.xenowarriors.wing.WingPets.SKIN_KEY)))] + " colouring" : "";
        return name + " (" + what + extra + ")";
    }

    static Component buyButton(Mob m, int sellerId, ServerPlayer pl) {
        String name = m.getCustomName() == null ? kind(m) : m.getCustomName().getString();
        int price = price(m);
        String cmd = "/xenopet buy " + sellerId + " " + m.getId();
        return Component.literal("[Buy " + name + " - " + price + " Money]").withStyle(st -> st.withColor(rare(m) ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GREEN).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(describe(m) + "\nYou have " + com.xenowarriors.economy.Money.fmt(com.xenowarriors.economy.Money.get(pl)) + " Money"))));
    }

    /** Right-click on the owner: they tell you about it, with a [Buy] button. True if they had one to talk about. */
    static boolean talk(HumanNpcEntity h, ServerPlayer pl) {
        if (PetDealers.is(h)) { PetDealers.talk(h, pl); return true; }
        Mob p = pet(h);
        if (p == null || p.distanceToSqr(h) > 16 * 16) return false;
        String name = p.getCustomName() == null ? "my " + kind(p) : p.getCustomName().getString();
        pl.sendSystemMessage(Component.literal("\"That's " + name + ", my " + (rare(p) ? "rare " : "") + kind(p) + (p instanceof Fox ? " - level " + level(p) : "") + ". ...You like them? "
                + price(p) + " Money and " + name + " can go with you.\" ").withStyle(ChatFormatting.GRAY).append(buyButton(p, h.getId(), pl)));
        if (!(p instanceof net.minecraft.world.entity.ambient.Bat)) p.getNavigation().moveTo(h, 1.0);
        return true;
    }

    /** Why this player can't take this pet (null: they can). */
    static String cantKeep(ServerPlayer pl, Mob m) {
        if (m instanceof Fox) {
            if (!com.xenowarriors.fox.FoxPets.tamer(pl)) { wrongKeeper++; return "Only Mikiko and the Fox Kin can keep a fox."; }
            if (com.xenowarriors.fox.FoxPets.records(pl).size() >= com.xenowarriors.fox.FoxPets.MAX_FOXES) { noRoom++; return "No room in your Pets menu - you can keep " + com.xenowarriors.fox.FoxPets.MAX_FOXES + " foxes."; }
        } else if (com.xenowarriors.wing.WingPets.winged(m)) {
            if (!com.xenowarriors.wing.WingPets.keeper(pl)) { wrongKeeper++; return "Only Rhalix can keep a winged companion."; }
            if (com.xenowarriors.wing.WingPets.records(pl).size() >= com.xenowarriors.wing.WingPets.MAX) { noRoom++; return "No room in your Pets menu - you can keep " + com.xenowarriors.wing.WingPets.MAX + " winged companions."; }
        }
        if (com.xenowarriors.party.Parties.partyPets(pl) >= com.xenowarriors.party.Parties.MAX_PETS) { noRoom++; return "Your party already has " + com.xenowarriors.party.Parties.MAX_PETS + " pets (the party limit)."; }
        return null;
    }

    /** Buying a townsperson's pet. */
    public static boolean buy(ServerPlayer pl, HumanNpcEntity h) { return buy(pl, h, pet(h)); }

    /** Buying it: room for it, the Money, then it's yours. */
    public static boolean buy(ServerPlayer pl, HumanNpcEntity h, Mob p) {
        if (p == null || !forSale(p) || !p.getPersistentData().hasUUID(OWNER) || !p.getPersistentData().getUUID(OWNER).equals(h.getUUID())) {
            pl.displayClientMessage(Component.literal("They don't have that pet to give.").withStyle(ChatFormatting.RED), true); return false;
        }
        if (pl.distanceToSqr(h) > 10 * 10) { pl.displayClientMessage(Component.literal("Go closer to them first.").withStyle(ChatFormatting.RED), true); return false; }
        String why = cantKeep(pl, p);
        if (why != null) { pl.sendSystemMessage(Component.literal(why).withStyle(ChatFormatting.RED)); return false; }
        int price = price(p);
        if (!com.xenowarriors.economy.Money.take(pl, price)) {
            pl.sendSystemMessage(Component.literal("Not enough Money: " + price + " needed, you have " + com.xenowarriors.economy.Money.fmt(com.xenowarriors.economy.Money.get(pl)) + ".").withStyle(ChatFormatting.RED));
            return false;
        }
        String name = p.getCustomName() == null ? null : p.getCustomName().getString();
        p.getPersistentData().remove(OWNER);
        if (h.getPersistentData().hasUUID(PET) && h.getPersistentData().getUUID(PET).equals(p.getUUID())) { h.getPersistentData().remove(PET); label(h, false); }
        p.getNavigation().stop();
        if (p instanceof Fox f) {
            com.xenowarriors.fox.FoxPets.tameNow(pl, f);
            com.xenowarriors.fox.FoxPets.bought(pl, f, level(p), name);
        } else if (com.xenowarriors.wing.WingPets.winged(p)) {
            com.xenowarriors.wing.WingPets.adoptNow(pl, p, name);
        } else if (p instanceof TamableAnimal t) {
            t.tame(pl);
            t.setOrderedToSit(false);
        }
        ServerLevel s = (ServerLevel) h.level();
        s.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 0.8, p.getZ(), 7, 0.4, 0.3, 0.4, 0.02);
        s.playSound(null, p.blockPosition(), p instanceof Wolf ? SoundEvents.WOLF_AMBIENT : p instanceof Cat ? SoundEvents.CAT_PURREOW : SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.8F, 1.1F);
        String n = name == null ? "them" : name;
        pl.sendSystemMessage(Component.literal("\"Take good care of " + n + ", okay?\"").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("  " + n + " is yours now.").withStyle(ChatFormatting.GREEN)));
        sold++;
        return true;
    }

    /** A pet whose person is gone goes too (checked every few seconds). */
    @SubscribeEvent
    public static void onPetTick(LivingEvent.LivingTickEvent e) {
        Entity en = e.getEntity();
        if (en.tickCount % 100 != 13 || !(en instanceof Mob t) || !(en.level() instanceof ServerLevel s)) return;
        if (!t.getPersistentData().hasUUID(OWNER) || !forSale(t)) return;
        UUID o = t.getPersistentData().getUUID(OWNER);
        if (!(s.getEntity(o) instanceof HumanNpcEntity h) || !h.isAlive() || h.distanceToSqr(t) > 64 * 64) t.discard();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("xenopet").then(Commands.literal("buy").then(Commands.argument("who", IntegerArgumentType.integer())
                .executes(c -> {
                    ServerPlayer pl = c.getSource().getPlayerOrException();
                    Entity h = pl.serverLevel().getEntity(IntegerArgumentType.getInteger(c, "who"));
                    return h instanceof HumanNpcEntity hn && buy(pl, hn) ? 1 : 0;
                })
                .then(Commands.argument("pet", IntegerArgumentType.integer()).executes(c -> {
                    ServerPlayer pl = c.getSource().getPlayerOrException();
                    Entity h = pl.serverLevel().getEntity(IntegerArgumentType.getInteger(c, "who"));
                    Entity m = pl.serverLevel().getEntity(IntegerArgumentType.getInteger(c, "pet"));
                    return h instanceof HumanNpcEntity hn && m instanceof Mob mob && buy(pl, hn, mob) ? 1 : 0;
                })))));
    }
}
