package com.xenowarriors.compat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.function.Supplier;

/**
 * Optional bridge to Timeless and Classics Zero (TACZ) guns, all by reflection so the mod runs fine without it.
 * Lets mobs hold a TACZ gun and fire it like a player would.
 */
public final class TaczGuns {
    /** Guns Government soldiers carry (automatic/closed-bolt ones, which mobs can fire without bolting). */
    public static final String[] GOV_GUNS = {"tacz:m4a1", "tacz:hk416d", "tacz:hk_mp5a5", "tacz:ump45", "tacz:scar_l", "tacz:g36k", "tacz:p320", "tacz:m1911"};
    /** Heavy Gunners: machine guns, battle rifles and shotguns (whichever this TACZ has). */
    public static final String[] HEAVY_GUNS = {"tacz:m249", "tacz:rpk", "tacz:aa12", "tacz:m870", "tacz:spas_12", "tacz:scar_h", "tacz:fn_fal", "tacz:ak47"};
    /** Marksmen: sniper and marksman rifles. */
    public static final String[] SNIPER_GUNS = {"tacz:ai_awp", "tacz:m700", "tacz:m107", "tacz:m95", "tacz:mk14", "tacz:springfield1873"};
    /** Skeletons that found a gun: old sidearms and shotguns. */
    /** What townsfolk, Sky Haters and village defenders carry: handguns, shotguns, a few SMGs. */
    public static final String[] CIVILIAN_GUNS = {"tacz:m1911", "tacz:glock_17", "tacz:p320", "tacz:deagle", "tacz:m870", "tacz:db_short", "tacz:hk_mp5a5", "tacz:uzi"};
    public static final String[] SKELETON_GUNS = {"tacz:m1911", "tacz:glock_17", "tacz:p320", "tacz:m870", "tacz:db_short", "tacz:hk_mp5a5"};

    private static final java.util.Map<String, Boolean> EXISTS = new java.util.HashMap<>();

    /** Does this TACZ (its gun packs) have a gun with this id? */
    public static boolean exists(String id) {
        if (!available()) return false;
        return EXISTS.computeIfAbsent(id, k -> {
            try {
                Object idx = Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getCommonGunIndex", ResourceLocation.class).invoke(null, new ResourceLocation(k));
                return idx instanceof java.util.Optional<?> o && o.isPresent();
            } catch (Throwable t) { return false; }
        });
    }

    /** A random gun id from the list that this TACZ has (or one of the standard Gov guns, or null). */
    public static String pick(String[] ids, net.minecraft.util.RandomSource r) {
        java.util.List<String> ok = new java.util.ArrayList<>();
        for (String id : ids) if (exists(id)) ok.add(id);
        if (ok.isEmpty()) for (String id : GOV_GUNS) if (exists(id)) ok.add(id);
        return ok.isEmpty() ? null : ok.get(r.nextInt(ok.size()));
    }
    private static Boolean loaded;
    private static Method create, setId, setAmmo, setBarrel, forceBuild, draw, shoot, initialData, getAmmo, setAmmoCount;
    private static Class<?> operator, igun;
    private static boolean broken;

    private TaczGuns() {}

    public static boolean available() {
        if (loaded == null) loaded = ModList.get().isLoaded("tacz") && init();
        return loaded && !broken;
    }

    private static boolean init() {
        try {
            Class<?> b = Class.forName("com.tacz.guns.api.item.builder.GunItemBuilder");
            create = b.getMethod("create");
            setId = b.getMethod("setId", ResourceLocation.class);
            setAmmo = b.getMethod("setAmmoCount", int.class);
            setBarrel = b.getMethod("setAmmoInBarrel", boolean.class);
            forceBuild = b.getMethod("forceBuild");
            operator = Class.forName("com.tacz.guns.api.entity.IGunOperator");
            draw = operator.getMethod("draw", Supplier.class);
            shoot = operator.getMethod("shoot", Supplier.class, Supplier.class);
            initialData = operator.getMethod("initialData");
            igun = Class.forName("com.tacz.guns.api.item.IGun");
            getAmmo = igun.getMethod("getCurrentAmmoCount", ItemStack.class);
            setAmmoCount = igun.getMethod("setCurrentAmmoCount", ItemStack.class, int.class);
            return true;
        } catch (Throwable t) {
            com.xenowarriors.XenoWarriors.LOGGER.warn("TACZ found but its API didn't match - Gov guns are off: {}", t.toString());
            return false;
        }
    }

    public static ItemStack gun(String id, int ammo) {
        if (!available()) return ItemStack.EMPTY;
        try {
            Object b = create.invoke(null);
            b = setId.invoke(b, new ResourceLocation(id));
            b = setAmmo.invoke(b, ammo);
            b = setBarrel.invoke(b, true);
            return (ItemStack) forceBuild.invoke(b);
        } catch (Throwable t) { broken = true; return ItemStack.EMPTY; }
    }

    public static boolean isGun(ItemStack s) { return available() && igun.isInstance(s.getItem()); }

    /** Takes the gun in hand out (TACZ needs this before the first shot, and again after loading). */
    public static void draw(LivingEntity e) {
        if (!available() || !operator.isInstance(e)) return;
        try { initialData.invoke(e); draw.invoke(e, (Supplier<ItemStack>) e::getMainHandItem); } catch (Throwable t) { broken = true; }
    }

    /** Fires toward pitch/yaw; true if a shot went off. Keeps the magazine topped up (soldiers have spare mags). */
    public static boolean shoot(LivingEntity e, float pitch, float yaw) { return shoot(e, pitch, yaw, true); }

    /** Fires toward pitch/yaw; true if a shot went off. {@code refill}: keep the magazine topped up (else the caller reloads it). */
    public static boolean shoot(LivingEntity e, float pitch, float yaw, boolean refill) {
        if (!available() || !operator.isInstance(e)) return false;
        try {
            ItemStack g = e.getMainHandItem();
            if (refill && igun.isInstance(g.getItem()) && (int) getAmmo.invoke(g.getItem(), g) < 3) setAmmoCount.invoke(g.getItem(), g, 30);
            Object r = shoot.invoke(e, (Supplier<Float>) () -> pitch, (Supplier<Float>) () -> yaw);
            return r != null && r.toString().equals("SUCCESS");
        } catch (Throwable t) { broken = true; return false; }
    }

    // ------------------------------------------------------------------ soldiers' firing (Gov guards, gun skeletons)

    private static final String ROUNDS = "xw_gun_rounds", RELOAD_UNTIL = "xw_gun_reload_until";
    /** (Tests) what each try to fire came to: TACZ's results (SUCCESS, NOT_DRAW, NEED_BOLT...) and RELOAD / RELOADED. */
    public static final java.util.Map<String, Integer> RESULTS = new java.util.concurrent.ConcurrentHashMap<>();
    private static java.lang.reflect.Method bolt, cancelReload, setBarrelOn;

    /**
     * A soldier fires: never runs dry (unlimited ammo), but works through a magazine at a time - when its rounds are
     * spent it stops to reload (TACZ's reload for the look, for the gun's own reload time), then carries on. Whatever
     * stops a shot is dealt with: the gun put away gets drawn, a bolt-action gets its bolt worked, an empty chamber
     * filled. Returns what happened ("SUCCESS" when a shot went off).
     */
    public static String fire(LivingEntity e, float pitch, float yaw) {
        if (!available() || !operator.isInstance(e)) return "NO_TACZ";
        ItemStack g = e.getMainHandItem();
        if (!igun.isInstance(g.getItem())) return "NOT_GUN";
        var pd = e.getPersistentData();
        long now = e.level().getGameTime();
        int[] st = stats(g);
        try {
            if (bolt == null) { bolt = operator.getMethod("bolt"); cancelReload = operator.getMethod("cancelReload"); try { setBarrelOn = igun.getMethod("setBulletInBarrel", ItemStack.class, boolean.class); } catch (Throwable ignored) {} }
            long until = pd.getLong(RELOAD_UNTIL);
            if (until > 0) {
                if (now < until && now > until - 400) return count("RELOADING");
                pd.remove(RELOAD_UNTIL);                                       // reloaded: a full magazine
                pd.putInt(ROUNDS, Math.max(1, st[0]));
                try { cancelReload.invoke(e); } catch (Throwable ignored) {}
                setAmmoCount.invoke(g.getItem(), g, Math.max(1, st[0]));
                if (setBarrelOn != null) setBarrelOn.invoke(g.getItem(), g, true);
                draw(e);
                return count("RELOADED");
            }
            if (!pd.contains(ROUNDS)) pd.putInt(ROUNDS, Math.max(1, st[0]));
            if (pd.getInt(ROUNDS) <= 0) {                                      // magazine spent: reload (never out of spares)
                pd.putLong(RELOAD_UNTIL, now + Math.max(30, Math.min(80, st[1])));
                reload(e);
                e.level().playSound(null, e.getX(), e.getY(), e.getZ(), net.minecraft.sounds.SoundEvents.CROSSBOW_LOADING_START, net.minecraft.sounds.SoundSource.HOSTILE, 0.8F, 1.3F);
                return count("RELOAD");
            }
            if ((int) getAmmo.invoke(g.getItem(), g) < 3) setAmmoCount.invoke(g.getItem(), g, Math.max(3, st[0]));   // (TACZ's own count never stops it)
            if (setBarrelOn != null) setBarrelOn.invoke(g.getItem(), g, true);
            Object r = shoot.invoke(e, (Supplier<Float>) () -> pitch, (Supplier<Float>) () -> yaw);
            String rs = String.valueOf(r);
            switch (rs) {
                case "SUCCESS" -> pd.putInt(ROUNDS, pd.getInt(ROUNDS) - 1);
                case "NOT_DRAW" -> draw(e);
                case "NEED_BOLT" -> bolt.invoke(e);
                case "IS_RELOADING" -> { try { cancelReload.invoke(e); } catch (Throwable ignored) {} }
                default -> {}
            }
            return count(rs);
        } catch (Throwable t) { return count("ERROR"); }
    }

    private static String count(String r) { RESULTS.merge(r, 1, Integer::sum); return r; }

    /** Ammo for this gun (its own kind of rounds), {@code n} of them - empty if unknown. */
    public static ItemStack ammoFor(ItemStack g, int n) {
        if (!isGun(g) || n <= 0) return ItemStack.EMPTY;
        try {
            Object id = igun.getMethod("getGunId", ItemStack.class).invoke(g.getItem(), g);
            Object idx = Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getCommonGunIndex", ResourceLocation.class).invoke(null, id);
            if (!(idx instanceof java.util.Optional<?> o) || o.isEmpty()) return ItemStack.EMPTY;
            Object data = o.get().getClass().getMethod("getGunData").invoke(o.get());
            ResourceLocation ammo = (ResourceLocation) data.getClass().getMethod("getAmmoId").invoke(data);
            if (ammo == null) return ItemStack.EMPTY;
            Class<?> ab = Class.forName("com.tacz.guns.api.item.builder.AmmoItemBuilder");
            Object b = ab.getMethod("create").invoke(null);
            b = ab.getMethod("setId", ResourceLocation.class).invoke(b, ammo);
            b = ab.getMethod("setCount", int.class).invoke(b, n);
            return (ItemStack) ab.getMethod("build").invoke(b);
        } catch (Throwable t) { return ItemStack.EMPTY; }
    }

    private static Method dataHolder;
    private static java.lang.reflect.Field reloadAt, reloadState;
    private static Method isReloading;
    private static boolean reloadBroken;

    /**
     * A reload going on: moved on by this many milliseconds (TACZ times a reload from when it began - starting it
     * earlier finishes it sooner, the way its own scripts adjust it). True if a reload was going on.
     */
    public static boolean hurryReload(net.minecraft.world.entity.LivingEntity e, long ms) {
        if (!available() || reloadBroken || ms <= 0) return false;
        try {
            if (dataHolder == null) {
                dataHolder = operator.getMethod("getDataHolder");
                Class<?> h = Class.forName("com.tacz.guns.entity.shooter.ShooterDataHolder");
                reloadAt = h.getField("reloadTimestamp");
                reloadState = h.getField("reloadStateType");
                isReloading = Class.forName("com.tacz.guns.api.entity.ReloadState$StateType").getMethod("isReloading");
            }
            if (!operator.isInstance(e)) return false;
            Object d = dataHolder.invoke(e);
            if (d == null) return false;
            long at = reloadAt.getLong(d);
            Object st = reloadState.get(d);
            if (at == -1L || st == null || !(boolean) isReloading.invoke(st)) return false;
            reloadAt.setLong(d, at - ms);
            return true;
        } catch (Throwable t) {
            reloadBroken = true;
            com.xenowarriors.XenoWarriors.LOGGER.warn("TACZ reload didn't match - no faster reloads from gun level: {}", t.toString());
            return false;
        }
    }

    /** Rounds in the magazine (-1 if not a gun / unknown). */
    public static int ammo(ItemStack g) {
        if (!isGun(g)) return -1;
        try { return (int) getAmmo.invoke(g.getItem(), g); } catch (Throwable t) { return -1; }
    }

    public static void setAmmo(ItemStack g, int n) {
        if (!isGun(g)) return;
        try { setAmmoCount.invoke(g.getItem(), g, n); } catch (Throwable ignored) {}
    }

    /** A gun's own numbers from its TACZ data: {magazine size, reload ticks (empty mag), rounds per minute}; defaults when unknown. */
    public static int[] stats(ItemStack g) {
        int[] out = {30, 50, 600};
        if (!isGun(g)) return out;
        try {
            Object id = igun.getMethod("getGunId", ItemStack.class).invoke(g.getItem(), g);
            Object idx = Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getCommonGunIndex", ResourceLocation.class).invoke(null, id);
            if (!(idx instanceof java.util.Optional<?> o) || o.isEmpty()) return out;
            Object data = o.get().getClass().getMethod("getGunData").invoke(o.get());
            try { int n = (int) data.getClass().getMethod("getAmmoAmount").invoke(data); if (n > 0) out[0] = n; } catch (Throwable ignored) {}
            try {
                Object feed = call(call(data, "getReloadData"), "getFeed");
                float sec = ((Number) call(feed, "getEmptyTime")).floatValue();
                if (sec > 0.1F) out[1] = Math.round(sec * 20F);
            } catch (Throwable ignored) {}
            try { int rpm = (int) data.getClass().getMethod("getRoundsPerMinute").invoke(data); if (rpm > 0) out[2] = rpm; }
            catch (Throwable t) {
                try {                                                         // (newer TACZ: per fire mode)
                    for (Method m : data.getClass().getMethods()) if (m.getName().equals("getRoundsPerMinute") && m.getParameterCount() == 1) {
                        Object mode = m.getParameterTypes()[0].getEnumConstants()[0];
                        int rpm = (int) m.invoke(data, mode); if (rpm > 0) out[2] = rpm; break;
                    }
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static Object call(Object o, String name) throws Exception { return o.getClass().getMethod(name).invoke(o); }

    /** Starts TACZ's own reload on a mob holding a gun (for its animation; a mob with no ammo items may not get one). */
    public static void reload(LivingEntity e) {
        if (!available() || !operator.isInstance(e)) return;
        try { operator.getMethod("reload").invoke(e); } catch (Throwable ignored) {}
    }

    /** Is this one of TACZ's bullets? */
    public static boolean isBullet(Entity e) { return e != null && e.getClass().getName().startsWith("com.tacz.guns.entity"); }
}
