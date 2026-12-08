package com.xenowarriors.compat;

import com.xenowarriors.XenoWarriors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dragon Ball techniques in Xeno Warriors skill slots (with DragonMineZ). Any technique you've learned in DragonMineZ
 * (Kamehameha, Kaioken Attack, your own made ones...) can go in one of your four skill slots from Character
 * Customization > Skills; it sits over the skill that was there (take it out again and that one's back). Its key then
 * casts it through DragonMineZ itself: a ki attack charges while you hold the key and fires when you let go, a ki
 * melee (strike) or an evasion goes at once - DragonMineZ's own checks, ki cost, cooldown and technique XP, no Karma.
 * DragonMineZ's own technique keys keep working as always (nothing in its slots is changed). Kept per character (each
 * has its own DragonMineZ character). All by reflection: without DragonMineZ, or if its API changed, there's nothing.
 */
public final class DbSkills {
    private DbSkills() {}

    public static final int SLOTS = 4;
    /** What a technique is: a charged ki attack, a ki melee strike, an evasion. */
    public enum Kind { KI, STRIKE, EVASION }

    public record Tech(String id, String name, Kind kind) {}

    private static Boolean loaded;
    private static boolean broken;
    private static Capability<?> cap;
    private static Method getTechniques, unlocked, equipped, selectSlot, selectedSlot, startCharge, setHolding, isCharging, isChargeActive, clearCharge, setHoming,
            getStatus, created, stunned, fused, fusionLeader, getSkills, skillLevel, getResources, powerRelease, getCooldowns, hasCooldown, getCooldown,
            techName, techId, kiType, restricts, canStart, validLock, requestStrike, evasionCast, markDirty, strikeCdKey;
    private static Class<?> kiData, strikeData, evasionData;
    private static java.lang.reflect.Constructor<?> castEvent;

    static boolean ready() {
        if (loaded == null) loaded = ModList.get() != null && ModList.get().isLoaded("dragonminez");
        if (!loaded || broken) return false;
        if (getTechniques != null) return true;
        try {
            cap = (Capability<?>) Class.forName("com.dragonminez.common.stats.StatsCapability").getField("INSTANCE").get(null);
            Class<?> stats = Class.forName("com.dragonminez.common.stats.StatsData");
            Class<?> tech = Class.forName("com.dragonminez.common.stats.techniques.Techniques");
            Class<?> data = Class.forName("com.dragonminez.common.stats.techniques.TechniqueData");
            kiData = Class.forName("com.dragonminez.common.stats.techniques.KiAttackData");
            strikeData = Class.forName("com.dragonminez.common.stats.techniques.StrikeAttackData");
            evasionData = Class.forName("com.dragonminez.common.stats.techniques.EvasionAttackData");
            getTechniques = stats.getMethod("getTechniques");
            unlocked = tech.getMethod("getUnlockedTechniques");
            equipped = tech.getMethod("getEquippedSlots");
            selectSlot = tech.getMethod("selectSlot", int.class);
            selectedSlot = tech.getMethod("getSelectedSlot");
            startCharge = tech.getMethod("startTechniqueCharge", String.class);
            setHolding = tech.getMethod("setChargeHolding", boolean.class);
            isCharging = tech.getMethod("isTechniqueCharging");
            isChargeActive = tech.getMethod("isTechniqueChargeActive");
            clearCharge = tech.getMethod("clearTechniqueCharge");
            setHoming = tech.getMethod("setHomingTargetId", int.class);
            getStatus = stats.getMethod("getStatus");
            Class<?> status = getStatus.getReturnType();
            created = status.getMethod("isHasCreatedCharacter");
            stunned = status.getMethod("isStunned");
            fused = status.getMethod("isFused");
            fusionLeader = status.getMethod("isFusionLeader");
            getSkills = stats.getMethod("getSkills");
            skillLevel = getSkills.getReturnType().getMethod("getSkillLevel", String.class);
            getResources = stats.getMethod("getResources");
            powerRelease = getResources.getReturnType().getMethod("getPowerRelease");
            getCooldowns = stats.getMethod("getCooldowns");
            hasCooldown = getCooldowns.getReturnType().getMethod("hasCooldown", String.class);
            getCooldown = getCooldowns.getReturnType().getMethod("getCooldown", String.class);
            techName = data.getMethod("getName");
            techId = data.getMethod("getId");
            kiType = kiData.getMethod("getKiType");
            Class<?> disp = Class.forName("com.dragonminez.common.stats.techniques.TechniqueDispatcher");
            restricts = disp.getMethod("restrictsMovementWhileCharging", kiType.getReturnType());
            canStart = disp.getMethod("canStartCharge", Player.class, kiData, int.class);
            try {                                                                   // (server side only)
                validLock = Class.forName("com.dragonminez.common.network.C2S.TechniqueChargeC2S").getDeclaredMethod("validLockTarget", ServerPlayer.class, stats, int.class);
                validLock.setAccessible(true);
            } catch (Throwable t) { validLock = null; }
            try {                                                                   // (a strike's cooldown key: the client reads it too, for the menus)
                strikeCdKey = Class.forName("com.dragonminez.server.events.players.combat.StrikeAttackHandler").getDeclaredMethod("getTechniqueCooldownKey", String.class);
                strikeCdKey.setAccessible(true);
            } catch (Throwable ignored) { strikeCdKey = null; }
            try {
                Class<?> sh = Class.forName("com.dragonminez.server.events.players.combat.StrikeAttackHandler");
                requestStrike = sh.getMethod("requestStrike", ServerPlayer.class, int.class);
                evasionCast = Class.forName("com.dragonminez.server.events.players.combat.EvasionAttackHandler").getMethod("cast", ServerPlayer.class, String.class, int.class);
                markDirty = Class.forName("com.dragonminez.common.network.StatsDeltaSync").getMethod("markDirty", ServerPlayer.class, String[].class);
                castEvent = Class.forName("com.dragonminez.common.events.DMZEvent$KiAttackCastEvent").getConstructor(Player.class, stats, kiData);
            } catch (Throwable t) { XenoWarriors.LOGGER.debug("DragonMineZ server parts not here", t); }
            return true;
        } catch (Throwable t) {
            broken = true; getTechniques = null;
            XenoWarriors.LOGGER.warn("Dragon Ball techniques can't go in Xeno Warriors skill slots (DragonMineZ's API changed?)", t);
            return false;
        }
    }

    private static Object stats(Player p) {
        if (!ready() || p == null) return null;
        try { return p.getCapability((Capability<Object>) cap).resolve().orElse(null); } catch (Throwable t) { return null; }
    }

    private static Kind kind(Object t) {
        if (kiData.isInstance(t)) return Kind.KI;
        if (strikeData.isInstance(t)) return Kind.STRIKE;
        if (evasionData.isInstance(t)) return Kind.EVASION;
        return null;
    }

    /** A technique's name as DragonMineZ shows it (its own made ones: the name it was given). */
    public static String name(String id, Object t) {
        String key = "technique.dragonminez." + id;
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient() && ClientNames.exists(key)) return ClientNames.get(key);
        try { String n = t == null ? null : (String) techName.invoke(t); if (n != null && !n.isEmpty() && !n.startsWith("technique.")) return n; } catch (Throwable ignored) {}
        String s = id.replace('_', ' ');
        return s.isEmpty() ? id : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Client-only: the language file (kept apart so the server never loads client classes). */
    static final class ClientNames {
        static boolean exists(String k) { return net.minecraft.client.resources.language.I18n.exists(k); }
        static String get(String k) { return net.minecraft.client.resources.language.I18n.get(k); }
    }

    /** The techniques this player has learned in DragonMineZ (their current character's), that a skill key can cast. */
    public static List<Tech> learned(Player p) {
        List<Tech> out = new ArrayList<>();
        Object s = stats(p);
        if (s == null) return out;
        try {
            Map<?, ?> all = (Map<?, ?>) unlocked.invoke(getTechniques.invoke(s));
            for (var e : all.entrySet()) {
                if (!(e.getKey() instanceof String id)) continue;
                Kind k = kind(e.getValue());
                if (k == null) continue;
                out.add(new Tech(id, name(id, e.getValue()), k));
            }
        } catch (Throwable t) { fail(t); }
        out.sort(java.util.Comparator.comparing(Tech::kind).thenComparing(Tech::name));
        return out;
    }

    /** One learned technique, or null. */
    public static Tech find(Player p, String id) {
        if (id == null || id.isEmpty()) return null;
        for (Tech t : learned(p)) if (t.id().equals(id)) return t;
        return null;
    }

    private static void fail(Throwable t) {
        if (broken) return;
        broken = true;
        XenoWarriors.LOGGER.warn("Dragon Ball techniques in skill slots stopped working (DragonMineZ's API changed?)", t);
    }

    // ------------------------------------------------------------------ the slots (per character, in the player's save)

    private static final String ROOT = "xw_db_slots";
    /** The local player's, on the client (synced). */
    public static final String[] CLIENT = new String[SLOTS];
    public static final String[] CLIENT_NAMES = new String[SLOTS];

    private static String key(Player p) {
        return p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).map(d -> d.key()).orElse("");
    }

    private static CompoundTag data(Player p, String charKey, boolean create) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = pers.getCompound(ROOT);
        CompoundTag me = root.getCompound(charKey);
        if (create) { root.put(charKey, me); pers.put(ROOT, root); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers); }
        return me;
    }

    /** The technique in a skill slot (0-3) of the character this player is playing, or null. Either side. */
    public static String slotId(Player p, int slot) {
        if (p == null || slot < 0 || slot >= SLOTS || p instanceof net.minecraftforge.common.util.FakePlayer) return null;
        if (p.level().isClientSide) return CLIENT[slot];
        String s = data(p, key(p), false).getString(String.valueOf(slot));
        return s.isEmpty() ? null : s;
    }

    /** The technique in one of the owner's characters' slots (a bot of that character), or null. */
    public static String slotIdFor(Player owner, String charKey, int slot) {
        if (owner == null || charKey == null) return null;
        String s = data(owner, charKey, false).getString(String.valueOf(slot));
        return s.isEmpty() ? null : s;
    }

    /** All the techniques slotted for that character. */
    public static List<String> slottedFor(Player owner, String charKey) {
        List<String> l = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) { String s = slotIdFor(owner, charKey, i); if (s != null) l.add(s); }
        return l;
    }

    private static final Map<String, com.xenowarriors.skill.DbSkill> SKILLS = new HashMap<>();

    /** The skill-slot stand-in for a technique (for the HUD and menus). */
    public static com.xenowarriors.skill.DbSkill skill(Player p, int slot) {
        String id = slotId(p, slot);
        if (id == null) return null;
        String name = p.level().isClientSide && CLIENT_NAMES[slot] != null ? CLIENT_NAMES[slot] : id;
        return SKILLS.computeIfAbsent(id + "|" + name, k -> new com.xenowarriors.skill.DbSkill(id, name));
    }

    /** Puts a learned technique in a slot (null/"" takes it out; the skill under it is back). */
    public static void set(ServerPlayer p, int slot, String id) {
        if (slot < 0 || slot >= SLOTS) return;
        CompoundTag d = data(p, key(p), true);
        if (id == null || id.isEmpty()) d.remove(String.valueOf(slot));
        else {
            Tech t = find(p, id);
            if (t == null) { p.displayClientMessage(Component.literal("You haven't learned that technique in DragonMineZ").withStyle(net.minecraft.ChatFormatting.RED), true); return; }
            for (int i = 0; i < SLOTS; i++) if (id.equals(d.getString(String.valueOf(i)))) d.remove(String.valueOf(i));   // (one slot each)
            d.putString(String.valueOf(slot), id);
            p.displayClientMessage(Component.literal(t.name() + " - in skill slot " + (slot + 1) + (t.kind() == Kind.KI ? " (hold the key to charge, let go to fire)" : "")).withStyle(net.minecraft.ChatFormatting.GOLD), true);
        }
        sync(p);
    }

    /** A skill of ours put in this slot: the technique over it comes out. */
    public static void cleared(ServerPlayer p, int slot) {
        CompoundTag d = data(p, key(p), false);
        if (!d.contains(String.valueOf(slot))) return;
        data(p, key(p), true).remove(String.valueOf(slot));
        sync(p);
    }

    public static void sync(ServerPlayer p) {
        String[] ids = new String[SLOTS], names = new String[SLOTS];
        for (int i = 0; i < SLOTS; i++) {
            ids[i] = slotId(p, i);
            Tech t = ids[i] == null ? null : find(p, ids[i]);
            names[i] = t == null ? ids[i] : t.name();
            if (ids[i] != null && t == null) names[i] = ids[i];             // (forgotten since: it stays, and does nothing till learned again)
        }
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.DbSlotsPacket(ids, names), p);
    }

    // ------------------------------------------------------------------ casting

    /** (Tests) what the last cast did. */
    public static String last = "";
    public static int started;

    /**
     * The skill key for a slot holding a technique: DragonMineZ's own start (ki attacks charge while held), as if its
     * key was pressed. Returns true if it went.
     */
    public static boolean start(ServerPlayer p, int slot, int targetId) { return startId(p, slotId(p, slot), targetId); }

    /** Casts a learned technique by its id (a skill slot's, or the middle click's) - DragonMineZ's own checks and cooldown. */
    public static boolean startId(ServerPlayer p, String id, int targetId) {
        if (id == null) return false;
        if (com.xenowarriors.party.Duels.cantAct(p) || com.xenowarriors.item.PhoneItem.onCall(p) || com.xenowarriors.ka.Clashes.inClash(p) || !p.isAlive() || p.isSpectator()) return false;
        Object s = stats(p);
        if (s == null) { last = "no DragonMineZ"; return false; }
        try {
            Object st = getStatus.invoke(s);
            if (!(Boolean) created.invoke(st) || (Boolean) stunned.invoke(st)) { last = "no character / stunned"; return false; }
            Object tech = getTechniques.invoke(s);
            Object t = ((Map<?, ?>) unlocked.invoke(tech)).get(id);
            Kind k = t == null ? null : kind(t);
            if (k == null) { p.displayClientMessage(Component.literal("You don't know that technique any more").withStyle(net.minecraft.ChatFormatting.RED), true); last = "unknown " + id; return false; }
            int target = targetId;
            if (validLock != null) target = (Integer) validLock.invoke(null, p, s, targetId);
            switch (k) {
                case EVASION -> { evasionCast.invoke(null, p, id, target); last = "evasion " + id; started++; return true; }
                case STRIKE -> {
                    String[] slots = (String[]) equipped.invoke(tech);
                    int was = (Integer) selectedSlot.invoke(tech), at = -1;
                    for (int i = 0; i < slots.length; i++) if (id.equals(slots[i])) at = i;
                    String old = null;
                    int use = at >= 0 ? at : Math.max(0, Math.min(slots.length - 1, was));
                    if (at < 0) { old = slots[use]; slots[use] = id; }               // (not in its slots: in for the moment the strike starts, then put back)
                    try {
                        selectSlot.invoke(tech, use);
                        requestStrike.invoke(null, p, target);
                    } finally {
                        if (at < 0) slots[use] = old;
                        selectSlot.invoke(tech, was);
                        dirty(p);
                    }
                    last = "strike " + id; started++;
                    return true;
                }
                default -> {
                    if (p.isPassenger() && (Boolean) restricts.invoke(null, kiType.invoke(t))) { last = "riding"; return false; }
                    boolean ok = (Integer) skillLevel.invoke(getSkills.invoke(s), "kicontrol") > 0 && (Integer) powerRelease.invoke(getResources.invoke(s)) >= 5 && p.getMainHandItem().isEmpty();
                    if (!ok) { p.displayClientMessage(Component.literal("Ki attacks need Ki Control, 5% power released and an empty hand").withStyle(net.minecraft.ChatFormatting.GRAY), true); last = "not ready"; return false; }
                    if ((Boolean) hasCooldown.invoke(getCooldowns.invoke(s), "TechniqueCooldown_" + id)) { last = "cooldown"; return false; }
                    if ((Boolean) isChargeActive.invoke(tech) || (Boolean) isCharging.invoke(tech)) { last = "already charging"; return false; }
                    if (!(Boolean) canStart.invoke(null, p, t, target)) { clearCharge.invoke(tech); dirty(p); last = "can't start"; return false; }
                    String[] slots = (String[]) equipped.invoke(tech);
                    for (int i = 0; i < slots.length; i++) if (id.equals(slots[i])) selectSlot.invoke(tech, i);   // (in one of its slots: that one's picked, as DragonMineZ would)
                    startCharge.invoke(tech, id);                                    // (charging, held)
                    setHoming.invoke(tech, target);
                    if (castEvent != null) net.minecraftforge.common.MinecraftForge.EVENT_BUS.post((net.minecraftforge.eventbus.api.Event) castEvent.newInstance(p, s, t));
                    dirty(p);
                    last = "charge " + id; started++;
                    return true;
                }
            }
        } catch (Throwable e) { fail(e); last = "error " + e; return false; }
    }

    /** The key let go: a ki attack being charged fires (DragonMineZ fires it when it's no longer held). */
    public static void release(ServerPlayer p) {
        Object s = stats(p);
        if (s == null) return;
        try {
            Object tech = getTechniques.invoke(s);
            if ((Boolean) isChargeActive.invoke(tech) || (Boolean) isCharging.invoke(tech)) { setHolding.invoke(tech, false); dirty(p); last = "release"; }
        } catch (Throwable e) { fail(e); }
    }

    private static void dirty(ServerPlayer p) {
        try { if (markDirty != null) markDirty.invoke(null, p, (Object) new String[]{"Techniques"}); } catch (Throwable ignored) {}
    }

    /** A technique's full cooldown (ticks): DragonMineZ's own number for it, as its menu shows (0 if unknown). */
    public static int cooldownTicks(Player p, String id) {
        Object s = stats(p);
        if (s == null || id == null) return 0;
        try {
            Object t = ((Map<?, ?>) unlocked.invoke(getTechniques.invoke(s))).get(id);
            if (t == null) return 0;
            try { return (Integer) t.getClass().getMethod("getActualCooldown").invoke(t); }
            catch (NoSuchMethodException e) { return (Integer) t.getClass().getMethod("getCooldown").invoke(t); }
        } catch (Throwable e) { return 0; }
    }

    /** The cooldown left on a technique (ticks), from the player's DragonMineZ data (the client's copy works too). */
    public static int cooldownLeft(Player p, String id) {
        Object s = stats(p);
        if (s == null || id == null) return 0;
        try {
            Object cd = getCooldowns.invoke(s);
            int a = (Integer) getCooldown.invoke(cd, "TechniqueCooldown_" + id);
            int b = strikeCdKey == null ? 0 : (Integer) getCooldown.invoke(cd, (String) strikeCdKey.invoke(null, id));
            return Math.max(a, b);
        } catch (Throwable e) { return 0; }
    }

    /** (Tests) learns one of DragonMineZ's own techniques. */
    public static boolean learnForTest(ServerPlayer p, String id) {
        Object s = stats(p);
        if (s == null) return false;
        try {
            Object d = Class.forName("com.dragonminez.common.stats.techniques.PredefinedTechniques").getMethod("copyOf", String.class).invoke(null, id);
            if (d == null) return false;
            Object tech = getTechniques.invoke(s);
            tech.getClass().getMethod("unlockTechnique", Class.forName("com.dragonminez.common.stats.techniques.TechniqueData")).invoke(tech, d);
            dirty(p);
            return ((Map<?, ?>) unlocked.invoke(tech)).containsKey(id);
        } catch (Throwable t) { last = "learn: " + t; return false; }
    }
}
