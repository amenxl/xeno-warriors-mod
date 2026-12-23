package com.xenowarriors.compat.kk;

import com.xenowarriors.XenoWarriors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * Kingdom Keys (modId "kingdomkeys") without a compile-time dependency: everything through reflection on its own
 * (never obfuscated) names, so Xeno Warriors runs the same with or without it. Every call is safe: when Kingdom Keys
 * is missing, or a call fails (another version), it returns the "nothing" value and logs once.
 */
public final class Kk {
    private Kk() {}

    public static final String MOD = "kingdomkeys", REMIND = "magicksaddon";
    private static final String P = "online.kingdomkeys.kingdomkeys.";
    private static Boolean loaded;
    private static Method getPlayer, getGlobal, sendTo, getWorld;
    private static Class<?> capClass, globalClass, syncPacket;
    private static boolean broken;
    private static final Map<String, Method> METHODS = new HashMap<>();
    private static final java.util.Set<String> WARNED = new java.util.HashSet<>();

    public static boolean loaded() {
        if (loaded == null) loaded = ModList.get() != null && ModList.get().isLoaded(MOD);
        return loaded && !broken;
    }

    public static boolean remind() { return loaded() && ModList.get().isLoaded(REMIND); }

    /** Re:Mind's own data of this one (Prestige and such); null without it. */
    static Object remind(LivingEntity e) {
        if (e == null || !remind()) return null;
        try { return Class.forName("online.remind.remind.capabilities.ModCapabilitiesRM").getMethod("getGlobal", LivingEntity.class).invoke(null, e); }
        catch (Throwable t) { warn("Re:Mind data", t); return null; }
    }

    private static void warn(String what, Throwable t) {
        if (WARNED.add(what)) XenoWarriors.LOGGER.warn("Kingdom Keys compat: {} failed ({})", what, t.toString());
    }

    private static boolean init() {
        if (!loaded()) return false;
        if (getPlayer != null) return true;
        try {
            Class<?> mc = Class.forName(P + "capability.ModCapabilities");
            getPlayer = mc.getMethod("getPlayer", Player.class);
            getGlobal = mc.getMethod("getGlobal", LivingEntity.class);
            getWorld = mc.getMethod("getWorld", net.minecraft.world.level.Level.class);
            capClass = Class.forName(P + "capability.IPlayerCapabilities");
            globalClass = Class.forName(P + "capability.IGlobalCapabilities");
            syncPacket = Class.forName(P + "network.stc.SCSyncCapabilityPacket");
            sendTo = Class.forName(P + "network.PacketHandler").getMethod("sendTo", Object.class, ServerPlayer.class);
            return true;
        } catch (Throwable t) {
            warn("setup", t);
            broken = true;
            return false;
        }
    }

    /** Their Kingdom Keys player data (null: none). */
    public static Object cap(Player p) {
        if (p == null || !init()) return null;
        try { return getPlayer.invoke(null, p); } catch (Throwable t) { warn("getPlayer", t); return null; }
    }

    /** A mob's (or player's) Kingdom Keys global data: its KH level and such (null: none). */
    public static Object global(LivingEntity e) {
        if (e == null || !init()) return null;
        try { return getGlobal.invoke(null, e); } catch (Throwable t) { warn("getGlobal", t); return null; }
    }

    public static Object world(net.minecraft.world.level.Level l) {
        if (l == null || !init()) return null;
        try { return getWorld.invoke(null, l); } catch (Throwable t) { warn("getWorld", t); return null; }
    }

    private static Method method(Class<?> c, String name, Class<?>... types) throws NoSuchMethodException {
        String key = c.getName() + "#" + name + "/" + java.util.Arrays.toString(types);
        Method m = METHODS.get(key);
        if (m == null) { m = c.getMethod(name, types); METHODS.put(key, m); }
        return m;
    }

    /** Calls a method of the player data (or global data); null on failure. */
    /** Kingdom Keys' player capability interface (null without it). */
    static Class<?> capClass() { return init() ? capClass : null; }

    public static Object call(Object target, String name, Class<?>[] types, Object... args) {
        if (target == null || !init()) return null;
        try {
            Class<?> c = capClass.isInstance(target) ? capClass : globalClass.isInstance(target) ? globalClass : target.getClass();
            return method(c, name, types).invoke(target, args);
        } catch (Throwable t) { warn(name, t); return null; }
    }

    private static final Class<?>[] NONE = {};
    private static final Class<?>[] BOOL = {boolean.class}, INT = {int.class}, DOUBLE = {double.class}, STRING = {String.class};

    public static int i(Object o) { return o instanceof Number n ? n.intValue() : 0; }
    static double d(Object o) { return o instanceof Number n ? n.doubleValue() : 0; }

    // ------------------------------------------------------------------ player data

    public static int level(Player p) { return i(call(cap(p), "getLevel", NONE)); }
    public static void setLevel(Player p, int v) { call(cap(p), "setLevel", INT, v); }
    public static int exp(Player p) { return i(call(cap(p), "getExperience", NONE)); }
    /** With boosts and equipment (true) or only the base stat (false). */
    public static int strength(Player p, boolean all) { return i(call(cap(p), "getStrength", BOOL, all)); }
    public static int magic(Player p, boolean all) { return i(call(cap(p), "getMagic", BOOL, all)); }
    public static int defense(Player p, boolean all) { return i(call(cap(p), "getDefense", BOOL, all)); }
    public static int maxHp(Player p) { return i(call(cap(p), "getMaxHP", NONE)); }
    public static double mp(Player p) { return d(call(cap(p), "getMP", NONE)); }
    public static void setMp(Player p, double v) { call(cap(p), "setMP", DOUBLE, v); }
    public static double maxMp(Player p) { return d(call(cap(p), "getMaxMP", NONE)); }
    public static void setMaxMp(Player p, double v) { call(cap(p), "setMaxMP", DOUBLE, v); }
    public static boolean recharge(Player p) { return Boolean.TRUE.equals(call(cap(p), "getRecharge", NONE)); }
    public static void setRecharge(Player p, boolean v) { call(cap(p), "setRecharge", BOOL, v); }
    public static double focus(Player p) { return d(call(cap(p), "getFocus", NONE)); }
    public static void setFocus(Player p, double v) { call(cap(p), "setFocus", DOUBLE, v); }
    public static double maxFocus(Player p) { return d(call(cap(p), "getMaxFocus", NONE)); }
    public static double dp(Player p) { return d(call(cap(p), "getDP", NONE)); }
    public static void setDp(Player p, double v) { call(cap(p), "setDP", DOUBLE, v); }
    public static double maxDp(Player p) { return d(call(cap(p), "getMaxDP", NONE)); }
    public static double fp(Player p) { return d(call(cap(p), "getFP", NONE)); }
    public static int munny(Player p) { return i(call(cap(p), "getMunny", NONE)); }
    public static void setMunny(Player p, int v) { call(cap(p), "setMunny", INT, v); }
    public static int maxAp(Player p) { return i(call(cap(p), "getMaxAP", BOOL, true)); }
    public static int magicCooldown(Player p) { return i(call(cap(p), "getMagicCooldownTicks", NONE)); }
    public static boolean gliding(Player p) { return Boolean.TRUE.equals(call(cap(p), "getIsGliding", NONE)); }
    public static void setGliding(Player p, boolean v) { call(cap(p), "setIsGliding", BOOL, v); }

    /** The Drive Form they're in ("" or "kingdomkeys:none": none). */
    public static String drive(Player p) {
        Object o = call(cap(p), "getActiveDriveForm", NONE);
        return o instanceof String s ? s : "";
    }

    public static boolean inDrive(Player p) {
        String d = drive(p);
        return !d.isEmpty() && !d.equals("kingdomkeys:none") && !d.equals("none");
    }

    /** Takes them out of their Drive Form (its own ending: revert sound, stats back). */
    public static void endDrive(Player p) {
        if (!inDrive(p)) return;
        try {
            Object reg = ((java.util.function.Supplier<?>) Class.forName(P + "driveform.ModDriveForms").getField("registry").get(null)).get();
            Object form = reg.getClass().getMethod("getValue", ResourceLocation.class).invoke(reg, new ResourceLocation(drive(p)));
            if (form != null) form.getClass().getMethod("endDrive", Player.class).invoke(form, p);
            else call(cap(p), "setActiveDriveForm", STRING, "kingdomkeys:none");
        } catch (Throwable t) {
            warn("endDrive", t);
            call(cap(p), "setActiveDriveForm", STRING, "kingdomkeys:none");
        }
        if (p instanceof ServerPlayer sp) sync(sp);
    }

    /** Sends their Kingdom Keys data to their client (its own packet). */
    public static void sync(ServerPlayer p) {
        Object c = cap(p);
        if (c == null) return;
        try { sendTo.invoke(null, syncPacket.getConstructor(capClass).newInstance(c), p); } catch (Throwable t) { warn("sync", t); }
    }

    // ------------------------------------------------------------------ items

    private static Class<?> keyblade, orgWeapon;

    /** A Keyblade (or an Organization weapon): Kingdom Keys works its damage out itself. */
    public static boolean isKeyblade(ItemStack s) {
        if (s == null || s.isEmpty() || !init()) return false;
        try {
            if (keyblade == null) keyblade = Class.forName(P + "item.KeybladeItem");
            if (orgWeapon == null) orgWeapon = Class.forName(P + "item.organization.IOrgWeapon");
        } catch (Throwable t) { warn("keyblade class", t); return false; }
        return keyblade.isInstance(s.getItem()) || orgWeapon.isInstance(s.getItem());
    }

    /** One of Kingdom Keys' own items. */
    public static boolean isKkItem(ItemStack s) {
        if (s == null || s.isEmpty()) return false;
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem());
        return id != null && (id.getNamespace().equals(MOD) || id.getNamespace().equals(REMIND));
    }

    // ------------------------------------------------------------------ config

    /** Sets one of Kingdom Keys' read config values (ModConfigs' static fields). */
    public static void config(String field, Object value) {
        if (!init()) return;
        try {
            Field f = Class.forName(P + "config.ModConfigs").getField(field);
            if (!java.util.Objects.equals(f.get(null), value)) f.set(null, value);
        } catch (Throwable t) { warn("config " + field, t); }
    }
}
