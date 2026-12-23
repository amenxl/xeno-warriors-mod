package com.xenowarriors.vehicle;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Your own vehicles (the phone's Garage app): buy a car, motorbike or helicopter for Money, upgrade it - engine, armor,
 * nitro, paint, decals, weapons - and call it to wherever you are. Each one is kept with you (your saved data), so it's
 * never lost: packing it up parks it back in the garage, and wrecking it sends it there for a minute's repairs. Only one
 * of each is ever out - calling it somewhere new takes it from where it was.
 */
public final class Garage {
    private Garage() {}

    // ---------------------------------------------------------------- what the upgrades do (VehicleEntity reads these)

    /** Engine: top speed and acceleration, per level. */
    public static final double ENGINE_SPEED = 0.12, ENGINE_ACCEL = 0.15;
    /** Armor: more health, less damage taken, per level. */
    public static final double ARMOR_HP = 0.35;
    public static final float ARMOR_CUT = 0.10F;
    /** Nitro: this much faster while boosting; fuel (of 100) burnt a tick boosting, and refilled a tick when not. */
    public static final double NITRO_SPEED = 1.5;
    public static final float NITRO_BURN = 1.2F, NITRO_REFILL = 0.25F;
    public static final int MAX_LEVEL = 3, MAX_VEHICLES = 6;
    public static final String[] DECALS = {"None", "Racing Stripes", "Flames", "Stars"};
    public static final String[] GUNS = {"None", "Blasters", "Blasters + Rocket Pod"};
    /** Wrecked: this long in the garage being fixed (ticks). */
    public static final int REPAIR = 1200;

    // packed upgrades: engine 2 bits, armor 2, nitro 1, decal 2, guns 2
    public static int pack(int engine, int armor, boolean nitro, int decal, int guns) {
        return clamp(engine, MAX_LEVEL) | clamp(armor, MAX_LEVEL) << 2 | (nitro ? 1 : 0) << 4 | clamp(decal, DECALS.length - 1) << 5 | clamp(guns, GUNS.length - 1) << 7;
    }
    private static int clamp(int v, int max) { return Math.max(0, Math.min(max, v)); }
    public static int engine(int u) { return u & 3; }
    public static int armor(int u) { return u >> 2 & 3; }
    public static boolean nitro(int u) { return (u >> 4 & 1) != 0; }
    public static int decal(int u) { return u >> 5 & 3; }
    public static int guns(int u) { return u >> 7 & 3; }

    // ---------------------------------------------------------------- the shop

    /** What's for sale, and its price in Money. */
    public static final VehicleKind[] FOR_SALE = {VehicleKind.CAR, VehicleKind.MOTORBIKE, VehicleKind.HELICOPTER, VehicleKind.CAR_MK2, VehicleKind.MOTORBIKE_MK2, VehicleKind.HELICOPTER_MK2};
    public static long price(VehicleKind k) {
        return switch (k) {
            case CAR -> 3000; case MOTORBIKE -> 2000; case HELICOPTER -> 8000;
            case CAR_MK2 -> 9000; case MOTORBIKE_MK2 -> 7000; case HELICOPTER_MK2 -> 16000;
            default -> 0;
        };
    }

    /** An upgrade's price for this vehicle as it is now (-1: can't - maxed out, or not for this vehicle). */
    public static long upgradePrice(CompoundTag car, String what) {
        VehicleKind k = VehicleKind.byId(car.getString("kind"));
        return switch (what) {
            case "engine" -> car.getInt("eng") >= MAX_LEVEL ? -1 : 1500L * (car.getInt("eng") + 1);
            case "armor" -> car.getInt("arm") >= MAX_LEVEL ? -1 : 1500L * (car.getInt("arm") + 1);
            case "nitro" -> car.getBoolean("nitro") || k.heli() ? -1 : 2500;          // (a helicopter has nothing to boost on)
            case "paint" -> k.variants.length < 2 ? -1 : 250;
            case "decal" -> 400;
            case "guns" -> car.getInt("guns") >= GUNS.length - 1 ? -1 : car.getInt("guns") == 0 ? 4000 : 6000;
            default -> -1;
        };
    }

    // ---------------------------------------------------------------- your garage (kept with you)

    private static final String KEY = "xw_garage";

    private static CompoundTag root(Player p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG); }

    private static CompoundTag garage(Player p) { return root(p).getCompound(KEY); }

    private static void save(Player p, CompoundTag g) {
        CompoundTag r = root(p);
        r.put(KEY, g);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, r);
    }

    /** Your vehicles (a copy: change one and save the garage). */
    public static ListTag cars(Player p) { return garage(p).getList("cars", 10); }

    private static CompoundTag find(ListTag l, int slot) {
        for (int i = 0; i < l.size(); i++) if (l.getCompound(i).getInt("slot") == slot) return l.getCompound(i);
        return null;
    }

    private static void put(Player p, ListTag l) { CompoundTag g = garage(p); g.put("cars", l); save(p, g); }

    private static int packOf(CompoundTag c) { return pack(c.getInt("eng"), c.getInt("arm"), c.getBoolean("nitro"), c.getInt("decal"), c.getInt("guns")); }

    private static long now(ServerPlayer p) { return p.server.overworld().getGameTime(); }

    private static int slotOf(String arg) { try { return Integer.parseInt(arg.trim()); } catch (NumberFormatException e) { return -1; } }

    private static void tell(ServerPlayer p, String s, ChatFormatting c) { p.displayClientMessage(Component.literal(s).withStyle(c), true); }

    /** (Tests) */
    public static int bought, summoned, upgraded;
    public static void clearForTest(ServerPlayer p) { for (net.minecraft.nbt.Tag x : cars(p)) { VehicleEntity v = out(p, (CompoundTag) x); if (v != null) v.discard(); } save(p, new CompoundTag()); }
    /** (Tests) that vehicle out in the world, or null. */
    public static VehicleEntity outForTest(ServerPlayer p, int slot) { CompoundTag c = find(cars(p), slot); return c == null ? null : out(p, c); }

    public static void buy(ServerPlayer p, String kindId) {
        VehicleKind k = null;
        for (VehicleKind f : FOR_SALE) if (f.id.equals(kindId)) k = f;
        if (k == null) return;
        ListTag l = cars(p);
        if (l.size() >= MAX_VEHICLES) { tell(p, "Your garage is full (" + MAX_VEHICLES + " vehicles).", ChatFormatting.RED); sync(p); return; }
        if (!p.isCreative() && !com.xenowarriors.economy.Money.take(p, price(k))) {
            tell(p, "You need " + com.xenowarriors.economy.Money.fmt(price(k)) + " Money for a " + k.title.toLowerCase() + ".", ChatFormatting.RED);
            sync(p);
            return;
        }
        CompoundTag g = garage(p);
        int slot = g.getInt("next");
        g.putInt("next", slot + 1);
        save(p, g);
        CompoundTag c = new CompoundTag();
        c.putInt("slot", slot);
        c.putString("kind", k.id);
        l.add(c);
        put(p, l);
        bought++;
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.3F);
        p.displayClientMessage(Component.literal("You bought a " + k.title + "! Call it from the Garage app.").withStyle(ChatFormatting.GREEN), false);
        sync(p);
    }

    public static void upgrade(ServerPlayer p, String arg) {
        String[] a = arg.split("\\|");
        if (a.length != 2) return;
        ListTag l = cars(p);
        CompoundTag c = find(l, slotOf(a[0]));
        if (c == null) return;
        long cost = upgradePrice(c, a[1]);
        if (cost < 0) { sync(p); return; }
        if (!p.isCreative() && !com.xenowarriors.economy.Money.take(p, cost)) {
            tell(p, "You need " + com.xenowarriors.economy.Money.fmt(cost) + " Money for that.", ChatFormatting.RED);
            sync(p);
            return;
        }
        VehicleKind k = VehicleKind.byId(c.getString("kind"));
        String done;
        switch (a[1]) {
            case "engine" -> { c.putInt("eng", c.getInt("eng") + 1); done = "Engine level " + c.getInt("eng"); }
            case "armor" -> { c.putInt("arm", c.getInt("arm") + 1); done = "Armor level " + c.getInt("arm"); }
            case "nitro" -> { c.putBoolean("nitro", true); done = "Nitro fitted - hold the Sprint key while driving to boost"; }
            case "paint" -> { c.putInt("var", Math.floorMod(c.getInt("var") + 1, k.variants.length)); done = "Painted " + k.variant(c.getInt("var")); }
            case "decal" -> { c.putInt("decal", (c.getInt("decal") + 1) % DECALS.length); done = "Decals: " + DECALS[c.getInt("decal")]; }
            default -> { c.putInt("guns", c.getInt("guns") + 1); done = GUNS[c.getInt("guns")] + " fitted - attack fires" + (c.getInt("guns") >= 2 ? ", use fires a rocket" : ""); }
        }
        put(p, l);
        upgraded++;
        VehicleEntity v = out(p, c);
        if (v != null) { v.setUpgrades(packOf(c)); v.setVariant(c.getInt("var")); }
        p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.5F, 1.5F);
        tell(p, k.title + ": " + done + "!", ChatFormatting.GREEN);
        sync(p);
    }

    /** That vehicle, out in the world (loaded), or null. */
    private static VehicleEntity out(ServerPlayer p, CompoundTag c) {
        if (!c.hasUUID("ent")) return null;
        UUID id = c.getUUID("ent");
        for (ServerLevel l : p.server.getAllLevels()) if (l.getEntity(id) instanceof VehicleEntity v && v.isAlive()) return v;
        return null;
    }

    /** Call it to you (from wherever it was). */
    public static void summon(ServerPlayer p, String arg) {
        ListTag l = cars(p);
        CompoundTag c = find(l, slotOf(arg));
        if (c == null) return;
        VehicleKind k = VehicleKind.byId(c.getString("kind"));
        if ((com.xenowarriors.modes.ModeRules.arena(p.level()) || com.xenowarriors.defense.Defense.is(p.level())) && !p.isCreative()) { tell(p, "Vehicles can't be brought here.", ChatFormatting.RED); return; }
        if (p.isPassenger()) { tell(p, "Get out of what you're riding first.", ChatFormatting.GRAY); return; }
        long fix = c.getLong("fix") - now(p);
        if (fix > 0) { tell(p, "Your " + k.title.toLowerCase() + " is being repaired - " + (fix / 20 + 1) + "s.", ChatFormatting.GOLD); return; }
        VehicleEntity old = out(p, c);
        if (old != null) {
            if (!old.getPassengers().isEmpty()) { tell(p, "Someone's using your " + k.title.toLowerCase() + ".", ChatFormatting.GRAY); return; }
        }
        ServerLevel lv = p.serverLevel();
        VehicleEntity v = Vehicles.TYPES.get(k).get().create(lv);
        if (v == null) return;
        Vec3 at = spot(lv, v, p);
        if (at == null) { tell(p, "No room to bring your " + k.title.toLowerCase() + " here.", ChatFormatting.GRAY); return; }
        if (!com.xenowarriors.item.PhoneBattery.use(p, com.xenowarriors.item.PhoneBattery.OPEN)) { tell(p, "Your phone's battery is dead.", ChatFormatting.RED); return; }
        if (old != null) old.discard();                                             // (only now there's room for it: it used to vanish from where it stood when there wasn't)
        float yaw = p.getYRot();
        v.moveTo(at.x, at.y, at.z, yaw, 0);
        v.yBodyRot = yaw; v.yHeadRot = yaw;
        v.setOwner(p.getUUID());
        v.setVariant(c.getInt("var"));
        v.garageSlot = c.getInt("slot");
        v.setUpgrades(packOf(c));
        v.setHealth(v.getMaxHealth());
        lv.addFreshEntity(v);
        c.putUUID("ent", v.getUUID());
        put(p, l);
        summoned++;
        lv.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.5, at.z, 25, k.width / 3, 0.4, k.width / 3, 0.03);
        lv.playSound(null, at.x, at.y, at.z, SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 0.8F, 0.8F);
        tell(p, "Your " + k.title.toLowerCase() + " is here!", ChatFormatting.GREEN);
        sync(p);
    }

    /** A spot beside you with room for it (a little up if the ground's uneven), or null. */
    private static Vec3 spot(ServerLevel l, VehicleEntity v, ServerPlayer p) {
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1e-4) look = new Vec3(0, 0, 1);
        look = look.normalize();
        Vec3 side = new Vec3(-look.z, 0, look.x);
        double d = v.kind.width / 2 + 1.5;
        for (Vec3 c : new Vec3[]{p.position().add(look.scale(d)), p.position().add(side.scale(d)), p.position().add(side.scale(-d)), p.position().add(look.scale(-d)), p.position().add(look.scale(d + 2))})
            for (int up = 0; up <= 3; up++) {
                v.moveTo(c.x, c.y + up, c.z);
                if (l.noCollision(v) && !v.isInWater()) return c.add(0, up, 0);
            }
        return null;
    }

    /** Send it back to the garage (from the app). */
    public static void park(ServerPlayer p, String arg) {
        ListTag l = cars(p);
        CompoundTag c = find(l, slotOf(arg));
        if (c == null) return;
        VehicleEntity v = out(p, c);
        if (v != null) {
            if (!v.getPassengers().isEmpty()) { tell(p, "Someone's using it.", ChatFormatting.GRAY); return; }
            v.discard();
        }
        c.remove("ent");
        put(p, l);
        tell(p, "Parked in your garage.", ChatFormatting.GRAY);
        sync(p);
    }

    private static ServerPlayer ownerOf(VehicleEntity v) {
        return v.owner() == null || v.getServer() == null ? null : v.getServer().getPlayerList().getPlayer(v.owner());
    }

    /** Packed up (sneak + right-click): back in the garage. */
    static void parked(VehicleEntity v) {
        ServerPlayer o = ownerOf(v);
        if (o == null) return;
        ListTag l = cars(o);
        CompoundTag c = find(l, v.garageSlot);
        if (c != null && c.hasUUID("ent") && c.getUUID("ent").equals(v.getUUID())) { c.remove("ent"); put(o, l); }
    }

    /** Wrecked: back to the garage to be fixed (a minute). */
    static void wrecked(VehicleEntity v) {
        ServerPlayer o = ownerOf(v);
        if (o == null) return;
        ListTag l = cars(o);
        CompoundTag c = find(l, v.garageSlot);
        if (c == null) return;
        c.remove("ent");
        c.putLong("fix", now(o) + REPAIR);
        put(o, l);
        o.displayClientMessage(Component.literal("Your " + v.kind.title.toLowerCase() + " was wrecked - it's been towed to your garage for repairs (a minute).").withStyle(ChatFormatting.GOLD), false);
    }

    /** Still the copy that's out (false: it's been called elsewhere since, sold... - this one goes). Owner offline: kept. */
    static boolean stillOurs(VehicleEntity v) {
        ServerPlayer o = ownerOf(v);
        if (o == null) return true;
        CompoundTag c = find(cars(o), v.garageSlot);
        return c != null && c.hasUUID("ent") && c.getUUID("ent").equals(v.getUUID());
    }

    // ---------------------------------------------------------------- the app

    public static void sync(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        t.putLong("money", com.xenowarriors.economy.Money.get(p));
        ListTag mine = new ListTag();
        for (net.minecraft.nbt.Tag x : cars(p)) {
            CompoundTag c = (CompoundTag) x, o = new CompoundTag();
            VehicleKind k = VehicleKind.byId(c.getString("kind"));
            o.putInt("slot", c.getInt("slot"));
            o.putString("title", k.title);
            o.putString("paint", k.variant(c.getInt("var")));
            o.putInt("eng", c.getInt("eng")); o.putInt("arm", c.getInt("arm"));
            o.putBoolean("nitro", c.getBoolean("nitro")); o.putInt("decal", c.getInt("decal")); o.putInt("guns", c.getInt("guns"));
            o.putBoolean("out", out(p, c) != null);
            o.putInt("fix", (int) Math.max(0, (c.getLong("fix") - now(p)) / 20));
            for (String u : new String[]{"engine", "armor", "nitro", "paint", "decal", "guns"}) o.putLong("p_" + u, upgradePrice(c, u));
            mine.add(o);
        }
        t.put("cars", mine);
        ListTag shop = new ListTag();
        for (VehicleKind k : FOR_SALE) { CompoundTag o = new CompoundTag(); o.putString("id", k.id); o.putString("title", k.title); o.putLong("price", price(k)); shop.add(o); }
        t.put("shop", shop);
        t.putInt("max", MAX_VEHICLES);
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.PhoneDataPacket("garage", t), p);
    }
}
