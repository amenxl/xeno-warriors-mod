package com.xenowarriors.compat;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Sky Rounds: a Sky-tech version of every kind of the gun mod's (TACZ) rounds. They load into the same guns as the
 * plain kind, hit a lot harder, and home: a shot that misses bends back onto the enemy.
 * <ul>
 * <li>You: load them like any rounds (a gun loads them first - a magazine's Sky Rounds fire before its plain ones).
 * Made by crafting (8 rounds around a Sky Crystal), by Yuri or Technica (bond, see {@code bot.SkyRoundOrders}), or
 * dropped by the Gov soldiers who carry them.</li>
 * <li>Gov soldiers: Heavy Gunners and Marksmen (the elite ranks) always load them (and some riflemen); they sometimes
 * drop a few.</li>
 * </ul>
 * Gov soldiers' rifles are also tuned down against players (so a squad doesn't drop you in a couple of seconds).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SkyTechRounds {
    private static final DustParticleOptions SKY = new DustParticleOptions(new Vector3f(0.45F, 0.85F, 1F), 1.2F);
    private static final DustParticleOptions TRAIL = new DustParticleOptions(new Vector3f(0.55F, 0.9F, 1F), 0.8F);

    private SkyTechRounds() {}

    /** Your Sky Rounds' damage (vs mobs, vs players); a Gov soldier's. */
    public static final float YOUR_MULT = 2.5F, YOUR_PVP_MULT = 1.5F, GOV_MULT = 1.3F;
    /** How hard a round turns toward its target each tick (0-1), and how far it looks for one. */
    public static final double TURN = 0.45, SEEK = 32;

    // ---------------------------------------------------------------- the rounds (items)

    public static final String TAG = "xw_sky_round";

    public static boolean isSky(ItemStack s) { return !s.isEmpty() && s.hasTag() && s.getTag().getBoolean(TAG); }

    /** The Sky version of these rounds (same count). */
    public static ItemStack make(ItemStack ammo) {
        if (ammo.isEmpty()) return ItemStack.EMPTY;
        ItemStack s = ammo.copy();
        CompoundTag t = s.getOrCreateTag();
        t.putBoolean(TAG, true);
        // the enchanted shine (hidden enchantment list: Unbreaking does nothing on rounds)
        ListTag ench = new ListTag();
        CompoundTag e = new CompoundTag(); e.putString("id", "minecraft:unbreaking"); e.putShort("lvl", (short) 1);
        ench.add(e);
        t.put("Enchantments", ench);
        t.putInt("HideFlags", t.getInt("HideFlags") | 1);
        return s;
    }

    /** The plain kind of these rounds (Sky or not), one of them. */
    public static ItemStack plain(ItemStack s) {
        ItemStack p = s.copyWithCount(1);
        if (isSky(p)) {
            CompoundTag t = p.getTag();
            t.remove(TAG); t.remove("Enchantments");
            int hf = t.getInt("HideFlags") & ~1;
            if (hf == 0) t.remove("HideFlags"); else t.putInt("HideFlags", hf);
            if (t.isEmpty()) p.setTag(null);
        }
        return p;
    }

    /** These are rounds of this kind (plain one-round stack), Sky or not. */
    public static boolean sameKind(ItemStack s, ItemStack kind) { return !s.isEmpty() && ItemStack.isSameItemSameTags(plain(s), kind); }

    /** Loose Sky Rounds of this kind in the player's bag. */
    public static int looseSky(Player p, ItemStack kind) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (isSky(s) && sameKind(s, kind)) n += s.getCount();
        for (ItemStack s : p.getInventory().offhand) if (isSky(s) && sameKind(s, kind)) n += s.getCount();
        return n;
    }

    // ---------------------------------------------------------------- which rounds in a gun are Sky ones

    /** On the gun: how many of the rounds in its magazine are Sky Rounds (they fire first). */
    public static final String LOADED = "xw_sky_loaded";

    public static int loaded(ItemStack gun) { return gun.hasTag() ? gun.getTag().getInt(LOADED) : 0; }

    static void setLoaded(ItemStack gun, int n) {
        if (n <= 0) { if (gun.hasTag()) gun.getTag().remove(LOADED); }
        else gun.getOrCreateTag().putInt(LOADED, n);
    }

    private record Seen(int slot, int mag, int sky, ItemStack kind) {}
    private static final Map<UUID, Seen> SEEN = new HashMap<>();

    /** Each tick: Sky Rounds that left your bag as the magazine filled were loaded; shots spend them first. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        ItemStack gun = p.getMainHandItem();
        if (!TaczGuns.isGun(gun)) { SEEN.remove(p.getUUID()); return; }
        Seen was = SEEN.get(p.getUUID());
        if (p.tickCount % 2 == 1 && was != null && was.slot == p.getInventory().selected && TaczGuns.ammo(gun) == was.mag && looseSky(p, was.kind) == was.sky) return;   // (nothing changed)
        ItemStack kind = TaczGuns.ammoFor(gun, 1);
        if (kind.isEmpty()) { SEEN.remove(p.getUUID()); return; }
        int mag = TaczGuns.ammo(gun), sky = looseSky(p, kind);
        if (was != null && was.slot == p.getInventory().selected && ItemStack.isSameItemSameTags(was.kind, kind)) track(gun, was.mag, mag, was.sky, sky);
        SEEN.put(p.getUUID(), new Seen(p.getInventory().selected, mag, sky, kind));
    }

    /** One tick of a gun's magazine (mag0 -> mag1) and the Sky Rounds in the bag (sky0 -> sky1). */
    public static void track(ItemStack gun, int mag0, int mag1, int sky0, int sky1) {
        int n = loaded(gun);
        if (mag1 > mag0 && sky1 < sky0) n += Math.min(sky0 - sky1, mag1 - mag0);   // (reloaded: those went in)
        else if (mag1 < mag0) n -= mag0 - mag1;                                     // (shots: Sky ones first)
        setLoaded(gun, Math.max(0, Math.min(n, Math.max(0, mag1))));
    }

    // ---------------------------------------------------------------- the shots

    public static final String BULLET = "xw_sky_bullet";
    private static final List<Projectile> FLYING = new ArrayList<>();
    /** (Tests) Sky shots fired, and turns made toward a target. */
    public static int fired, turned;

    /** A shot leaving a gun with Sky Rounds in it (yours or a soldier's) is a Sky shot. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !TaczGuns.isBullet(e.getEntity()) || !(e.getEntity() instanceof Projectile b)) return;
        Entity o = b.getOwner();
        boolean sky = o instanceof Player p ? loaded(p.getMainHandItem()) > 0 : o instanceof com.xenowarriors.gov.GovAgentEntity g && g.skyAmmo();
        if (!sky) return;
        mark(b);
    }

    /** (Also tests) Makes this a Sky shot. */
    public static void mark(Projectile b) {
        b.getPersistentData().putBoolean(BULLET, true);
        FLYING.add(b);
        fired++;
    }

    public static boolean skyShot(Entity e) { return e != null && e.getPersistentData().getBoolean(BULLET); }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || FLYING.isEmpty()) return;
        FLYING.removeIf(b -> b.isRemoved() || !b.isAlive());
        for (Projectile b : new ArrayList<>(FLYING)) steer(b);
    }

    /** Bends a Sky shot toward its target (keeps its speed), and leaves a sky-blue trail. */
    static void steer(Projectile b) {
        if (!(b.level() instanceof ServerLevel l)) return;
        Vec3 v = b.getDeltaMovement();
        double speed = v.length();
        if (speed > 0.05) for (int i = 0; i < 3; i++) {
            Vec3 at = b.position().subtract(v.scale(i / 3.0));
            l.sendParticles(TRAIL, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        if (b.tickCount < 1 || speed < 0.05) return;
        LivingEntity t = target(b, l);
        if (t == null) return;
        Vec3 want = t.position().add(0, t.getBbHeight() * 0.6, 0).subtract(b.position());
        if (want.lengthSqr() < 1.0E-4) return;
        Vec3 dir = v.normalize(), to = want.normalize();
        Vec3 nd = dir.scale(1 - TURN).add(to.scale(TURN));
        if (nd.lengthSqr() < 1.0E-4) nd = to;
        b.setDeltaMovement(nd.normalize().scale(speed));
        b.hurtMarked = true;
        turned++;
    }

    /** What a Sky shot goes for: kept once chosen while it lives; a soldier's: its target; yours: the enemy nearest its path. */
    static LivingEntity target(Projectile b, ServerLevel l) {
        CompoundTag d = b.getPersistentData();
        if (d.hasUUID("xw_sky_target") && l.getEntity(d.getUUID("xw_sky_target")) instanceof LivingEntity t && t.isAlive() && t.distanceToSqr(b) < SEEK * SEEK * 4) return t;
        Entity o = b.getOwner();
        LivingEntity pick = null;
        if (o instanceof Mob m) pick = m.getTarget();
        else if (o instanceof Player p) {
            Vec3 dir = b.getDeltaMovement().normalize();
            double best = Double.MAX_VALUE;
            for (LivingEntity c : l.getEntitiesOfClass(LivingEntity.class, b.getBoundingBox().inflate(SEEK), c -> c != p && c.isAlive() && !c.isSpectator() && hostileTo(c, p))) {
                Vec3 to = c.position().add(0, c.getBbHeight() * 0.6, 0).subtract(b.position());
                double dist = to.length(), dot = dist < 1.0E-3 ? 1 : dir.dot(to.scale(1 / dist));
                if (dot < 0.2) continue;                                    // (only what's ahead of it, roughly)
                double score = dist * (2 - dot);
                if (score < best) { best = score; pick = c; }
            }
        }
        if (pick != null) d.putUUID("xw_sky_target", pick.getUUID());
        return pick;
    }

    /** An enemy of this player: a monster, or anything going after them or what they last hit (never an ally). */
    static boolean hostileTo(LivingEntity c, Player p) {
        if (c instanceof Player || com.xenowarriors.combat.Allies.isAlly(p, c)) return false;
        if (c instanceof net.minecraft.world.entity.monster.Enemy) return true;
        if (c instanceof Mob m && m.getTarget() == p) return true;
        return c == p.getLastHurtMob();
    }

    // ---------------------------------------------------------------- the hits

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        Entity bullet = event.getSource().getDirectEntity();
        if (!TaczGuns.isBullet(bullet)) return;
        Entity by = event.getSource().getEntity();
        var v = event.getEntity();
        if (by instanceof com.xenowarriors.gov.GovAgentEntity g) {
            if (v instanceof Player) event.setAmount(event.getAmount() * 0.3F);
            if (!g.skyAmmo() && !skyShot(bullet)) return;
            event.setAmount(event.getAmount() * GOV_MULT);
        } else if (skyShot(bullet)) {
            event.setAmount(event.getAmount() * (v instanceof Player ? YOUR_PVP_MULT : YOUR_MULT));
        } else return;
        v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, true));
        if (v.level() instanceof ServerLevel l) l.sendParticles(SKY, v.getX(), v.getY() + v.getBbHeight() * 0.6, v.getZ(), 10, 0.25, 0.3, 0.25, 0);
    }

    // ---------------------------------------------------------------- the name

    @SubscribeEvent
    public static void onTooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent e) {
        if (!isSky(e.getItemStack())) return;
        var tip = e.getToolTip();
        if (!tip.isEmpty()) tip.set(0, Component.literal("Sky ").append(tip.get(0).copy()).withStyle(ChatFormatting.AQUA));
        tip.add(Math.min(1, tip.size()), Component.literal("Hits " + YOUR_MULT + "x as hard, and homes in on enemies").withStyle(ChatFormatting.DARK_AQUA));
    }

    /** Sky versions of a gun's rounds, n of them (empty if unknown). */
    public static ItemStack forGun(ItemStack gun, int n) { return make(TaczGuns.ammoFor(gun, n)); }
}
