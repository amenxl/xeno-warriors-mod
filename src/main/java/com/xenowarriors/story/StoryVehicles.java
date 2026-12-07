package com.xenowarriors.story;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.gov.GovAgentEntity;
import com.xenowarriors.gov.GovEntities;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.StoryDialoguePacket;
import com.xenowarriors.vehicle.VehicleEntity;
import com.xenowarriors.vehicle.VehicleKind;
import com.xenowarriors.vehicle.Vehicles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Story vehicle segments: a mission's "drive" and "flight" steps (on their VehicleTrack).
 * <ul>
 *   <li><b>Drive</b>: everyone's put in their own vehicle (the step's: car, motorbike or armored truck) at the start of a
 *   walled road, and Government cars come after them. Reach the finish before the clock runs out; a chaser that
 *   catches you rams your vehicle. Wrecked: a fresh one at your last checkpoint, two seconds later.</li>
 *   <li><b>Flight</b>: whoever can fly (Mikiko's wind, wings, DragonMineZ's Fly) flies the rings to the gold ring at the
 *   end - flying through a ring gives a burst of speed. Whoever can't is asked: take a helicopter, or run for it on the
 *   ground track below (its light blue speed pads give a burst of speed).</li>
 * </ul>
 * Harder story difficulties: vehicles faster, chasers faster and more of them (and harder rams), speed pads stronger,
 * less time (StoryRaces.DIFF_SPEED / DIFF_TIME). Out of time: the segment starts over (it doesn't fail the mission).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class StoryVehicles {
    private StoryVehicles() {}

    static final int COUNTDOWN = 60, RESPAWN = 40, CHASE_DELAY = 40;
    /** How hard a chaser rams (before the vehicle's own armour), on each difficulty; and how many chasers. */
    static final float[] RAM = {4F, 5F, 6.5F, 8F, 10F};
    static final int[] CHASERS = {2, 2, 3, 3, 4};
    /** A chaser's top speed next to yours. */
    static final double CHASER_PACE = 0.93;
    /** A runner's speed pad (Speed amplifier) on each difficulty, and how long it lasts. */
    static final int[] PAD_AMP = {2, 2, 3, 3, 4};
    static final int PAD_TICKS = 60;

    static final class Seg {
        final UUID host;
        final StoryRun.Run run;
        final VehicleTrack.Track track;
        final ServerLevel level;
        final VehicleKind kind;
        final int diff, seconds;
        final Consumer<Boolean> done;
        final List<UUID> players = new ArrayList<>();
        final Set<UUID> finished = new HashSet<>();
        final Map<UUID, UUID> ride = new HashMap<>();
        final Map<UUID, String> mode = new HashMap<>();
        final Map<UUID, Integer> cp = new HashMap<>();
        final Map<UUID, Long> respawnAt = new HashMap<>();
        final Set<String> ringsHit = new HashSet<>();
        final Map<UUID, Long> padReady = new HashMap<>();
        final List<UUID> chasers = new ArrayList<>(), crew = new ArrayList<>();
        final Map<UUID, Long> ramReady = new HashMap<>();
        final Map<UUID, double[]> chaserLast = new HashMap<>();
        final Set<UUID> lent = new HashSet<>();
        long go, limit;
        boolean started, chasing, over;
        Seg(UUID host, StoryRun.Run run, VehicleTrack.Track track, ServerLevel level, VehicleKind kind, int diff, int seconds, Consumer<Boolean> done) {
            this.host = host; this.run = run; this.track = track; this.level = level; this.kind = kind; this.diff = diff; this.seconds = seconds; this.done = done;
        }
        float boost() { return (float) StoryRaces.DIFF_SPEED[Math.max(0, Math.min(StoryRaces.DIFF_SPEED.length - 1, diff))]; }
        int d() { return Math.max(0, Math.min(4, diff)); }
    }

    private static final Map<UUID, Seg> SEGS = new HashMap<>();
    private static final Map<UUID, UUID> OF = new HashMap<>();

    /** (Tests) */
    public static int started, won, retries, rams, wrecks, respawns, padsUsed, ringsFlown, chosenHeli, chosenRun, chasersCaughtUp;

    public static boolean busy(Player p) { return OF.containsKey(p.getUUID()); }
    static Seg of(Player p) { UUID h = OF.get(p.getUUID()); return h == null ? null : SEGS.get(h); }

    /** The step's vehicle: car (default), motorbike or gov_truck. */
    static VehicleKind kindOf(String v) {
        if (v == null) return VehicleKind.CAR;
        return switch (v) { case "motorbike" -> VehicleKind.MOTORBIKE; case "gov_truck", "truck" -> VehicleKind.GOV_TRUCK; default -> VehicleKind.CAR; };
    }

    /** Can fly on their own: Mikiko's wind, wings (a winged character, not a demon in human form), DragonMineZ's Fly - or Creative. */
    public static boolean canFly(ServerPlayer p) {
        if (p.isCreative()) return true;
        if (com.xenowarriors.mikiko.WindFlight.canFly(p)) return true;
        if (com.xenowarriors.character.RhalixFlight.winged(p) && !com.xenowarriors.you.YouRaces.isSeed(p)) return true;
        try {
            Object live = com.xenowarriors.compat.DmzPerCharacter.live(p);
            if (live != null && com.xenowarriors.compat.DmzBotSkills.level(com.xenowarriors.compat.DmzPerCharacter.saveData(live), "fly") > 0) return true;
        } catch (Throwable ignored) {}
        return false;
    }

    // ------------------------------------------------------------------ starting

    /** A story step's drive or flight (StoryRun). done(true): everyone made it. */
    static void start(StoryRun.Run r, List<ServerPlayer> ps, ServerLevel l, StoryDefs.Step st, Consumer<Boolean> done) {
        cancel(r.host);
        VehicleTrack.Track t = VehicleTrack.get(l, r.slot, st.place());
        Seg s = new Seg(r.host, r, t, l, kindOf(st.vehicle()), r.diff, st.seconds(), done);
        SEGS.put(r.host, s);
        for (ServerPlayer p : ps) { s.players.add(p.getUUID()); OF.put(p.getUUID(), r.host); }
        started++;
        begin(s);
        if (st.obj() != null) for (ServerPlayer p : players(s)) p.displayClientMessage(Component.literal(st.obj()).withStyle(ChatFormatting.YELLOW), true);
    }

    /** (Re)starts the segment: everyone to the line, fresh vehicles, the wall back up, the countdown. */
    static void begin(Seg s) {
        clearVehicles(s);
        s.finished.clear(); s.cp.clear(); s.ringsHit.clear(); s.respawnAt.clear(); s.chasing = false; s.started = false;
        VehicleTrack.gate(s.level, s.track, true);
        List<ServerPlayer> ps = players(s);
        int n = ps.size(), k = 0;
        for (ServerPlayer p : ps) {
            Vec3 at = s.track.start(k++, n);
            if (p.isPassenger()) p.stopRiding();
            p.teleportTo(s.level, at.x, at.y, at.z, 0F, 0F);
            p.fallDistance = 0;
            s.cp.put(p.getUUID(), 0);
            if (!s.track.flight()) mount(s, p, at);
            else if (canFly(p)) { s.mode.put(p.getUUID(), "fly"); lend(s, p); p.displayClientMessage(Component.literal("Fly through the rings to the gold ring at the end! (Each ring: a burst of speed.)").withStyle(ChatFormatting.AQUA), false); }
            else if ("heli".equals(s.mode.get(p.getUUID()))) heli(s, p, at);
            else if (!"run".equals(s.mode.get(p.getUUID()))) ask(s, p);
        }
        s.go = s.level.getGameTime() + COUNTDOWN;
        s.limit = Math.round(s.seconds * 20 * StoryRaces.DIFF_TIME[s.d()]);
        String what = s.track.flight() ? "Reach the gold ring" : "Get away - reach the finish";
        for (ServerPlayer p : ps) p.sendSystemMessage(Component.literal(what + " in " + s.limit / 20 + " seconds!").withStyle(ChatFormatting.AQUA));
    }

    /** Asks someone who can't fly how they'll get across. */
    static void ask(Seg s, ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        ListTag ls = new ListTag();
        CompoundTag line = new CompoundTag();
        line.putString("s", "narrator");
        line.putString("t", "You can't fly... How will you get across? (The clock's running!)");
        ListTag ch = new ListTag();
        ch.add(StringTag.valueOf("Take a helicopter"));
        ch.add(StringTag.valueOf("Run for it (the speed pads on the ground help)"));
        line.put("choice", ch);
        ls.add(line);
        t.put("lines", ls);
        t.putString("ctx", "seg:" + s.host);
        t.putString("place", s.track.flight() ? "The Sky Course" : "");
        t.putBoolean("host", true);
        ModNetwork.sendToPlayer(new StoryDialoguePacket(t), p);
    }

    /** Their answer (StoryRun.dialogueDone with a "seg:" context). */
    public static void choice(ServerPlayer p, int c) {
        Seg s = of(p);
        if (s == null || !s.track.flight() || s.mode.containsKey(p.getUUID()) && !"ask".equals(s.mode.get(p.getUUID()))) return;
        int cp = s.cp.getOrDefault(p.getUUID(), 0);
        Vec3 at = cp == 0 ? s.track.start(0, 1) : s.track.at(cp, 0, 1);
        if (c == 0) { s.mode.put(p.getUUID(), "heli"); chosenHeli++; heli(s, p, new Vec3(p.getX(), at.y, p.getZ())); }
        else {
            s.mode.put(p.getUUID(), "run"); chosenRun++;
            p.displayClientMessage(Component.literal("Run! Step on the light blue pads for a burst of speed.").withStyle(ChatFormatting.AQUA), false);
        }
    }

    static void mount(Seg s, ServerPlayer p, Vec3 at) {
        VehicleEntity v = Vehicles.TYPES.get(s.kind).get().create(s.level);
        if (v == null) return;
        v.moveTo(at.x, at.y, at.z, 0F, 0F);
        v.setYHeadRot(0F); v.yBodyRot = 0F;
        v.setVariant(s.level.getRandom().nextInt(Math.max(1, s.kind.variants.length)));
        v.addTag(VehicleEntity.STORY_TAG);
        v.setBoost(s.boost());
        v.setOwner(p.getUUID());
        s.level.addFreshEntity(v);
        p.startRiding(v, true);
        s.ride.put(p.getUUID(), v.getUUID());
    }

    static void heli(Seg s, ServerPlayer p, Vec3 at) {
        VehicleEntity v = Vehicles.TYPES.get(VehicleKind.HELICOPTER).get().create(s.level);
        if (v == null) return;
        v.moveTo(at.x, at.y, at.z, 0F, 0F);
        v.addTag(VehicleEntity.STORY_TAG);
        v.setBoost(s.boost());
        v.setOwner(p.getUUID());
        s.level.addFreshEntity(v);
        p.startRiding(v, true);
        s.ride.put(p.getUUID(), v.getUUID());
        p.displayClientMessage(Component.literal("Helicopter: Jump to climb, Sprint to come down - fly to the gold ring!").withStyle(ChatFormatting.AQUA), false);
    }

    /** Lends flight for the segment (and takes it back after, unless it's theirs anyway). */
    static void lend(Seg s, ServerPlayer p) {
        if (p.isCreative() || p.isSpectator()) return;
        if (com.xenowarriors.character.RhalixFlight.winged(p) && !com.xenowarriors.character.RhalixWings.out(p)) {   // (wings out for it - folded, they'd take the flight straight back)
            p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(c -> c.wingsOut = true);
            com.xenowarriors.character.RhalixWings.sync(p, true);
        }
        if (!p.getAbilities().mayfly) { p.getAbilities().mayfly = true; p.onUpdateAbilities(); s.lent.add(p.getUUID()); }
    }

    static void unlend(Seg s, ServerPlayer p) {
        if (!s.lent.remove(p.getUUID()) || p.isCreative() || p.isSpectator()) return;
        if (com.xenowarriors.mikiko.WindFlight.canFly(p) || com.xenowarriors.character.RhalixFlight.canFly(p)) return;
        p.getAbilities().mayfly = false;
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
        p.fallDistance = 0;
    }

    /** May this player get in this story vehicle (their own, or an empty one that isn't a chaser)? */
    public static boolean mayBoard(Player p, VehicleEntity v) {
        Seg s = of(p);
        if (s == null) return false;
        UUID mine = s.ride.get(p.getUUID());
        return v.getUUID().equals(mine) || (v.getPassengers().isEmpty() && !s.chasers.contains(v.getUUID()));
    }

    // ------------------------------------------------------------------ wrecks, falls, deaths

    /** A story vehicle was wrecked (VehicleEntity.hurt). Its driver gets a fresh one at their checkpoint soon. */
    public static void wrecked(VehicleEntity v) {
        for (Seg s : SEGS.values()) {
            if (s.chasers.remove(v.getUUID())) return;
            for (var e : s.ride.entrySet()) if (e.getValue().equals(v.getUUID())) {
                wrecks++;
                s.respawnAt.put(e.getKey(), s.level.getGameTime() + RESPAWN);
                ServerPlayer p = s.level.getServer().getPlayerList().getPlayer(e.getKey());
                if (p != null) p.displayClientMessage(Component.literal("Wrecked! A new one at your last checkpoint...").withStyle(ChatFormatting.RED), true);
                return;
            }
        }
    }

    /** Back at their last checkpoint (with a fresh vehicle, if they had one). */
    static void toCheckpoint(Seg s, ServerPlayer p) {
        respawns++;
        int cp = s.cp.getOrDefault(p.getUUID(), 0);
        Vec3 at = cp == 0 ? s.track.start(0, 1) : s.track.at(cp, 0, 1);
        Entity old = s.ride.containsKey(p.getUUID()) ? s.level.getEntity(s.ride.get(p.getUUID())) : null;
        if (p.isPassenger()) p.stopRiding();
        if (old != null) old.discard();
        p.teleportTo(s.level, at.x, at.y, at.z, 0F, 0F);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        String m = s.mode.get(p.getUUID());
        if (!s.track.flight()) mount(s, p, at);
        else if ("heli".equals(m)) heli(s, p, at);
        // (the chasers fall back too, so a crash doesn't mean being rammed the moment you're back)
        if (!s.track.flight()) for (UUID c : s.chasers) if (s.level.getEntity(c) instanceof VehicleEntity v && v.getZ() > at.z - 25 && v.getZ() < at.z + 25)
            placeChaser(s, v, at.z - 28);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Seg s = of(p);
        if (s == null) return;
        e.setCanceled(true);
        p.setHealth(p.getMaxHealth());
        p.clearFire();
        toCheckpoint(s, p);
    }

    // ------------------------------------------------------------------ ticking

    static List<ServerPlayer> players(Seg s) {
        List<ServerPlayer> l = new ArrayList<>();
        MinecraftServer srv = s.level.getServer();
        for (UUID id : s.players) { ServerPlayer p = srv.getPlayerList().getPlayer(id); if (p != null) l.add(p); }
        return l;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || SEGS.isEmpty()) return;
        for (Seg s : new ArrayList<>(SEGS.values())) {
            try { tick(s); } catch (Exception ex) { XenoWarriors.LOGGER.error("XW story vehicles", ex); end(s, false, true); }
        }
    }

    static void tick(Seg s) {
        long now = s.level.getGameTime();
        List<ServerPlayer> ps = players(s);
        if (ps.isEmpty()) { end(s, false, true); return; }
        // the countdown
        if (!s.started) {
            long left = s.go - now;
            for (ServerPlayer p : ps)                                            // (held behind the line - no flying over the wall early)
                if (p.getVehicle() == null && p.getZ() > s.track.origin().getZ() + VehicleTrack.GATE_Z - 0.5) {
                    p.teleportTo(p.getX(), Math.min(p.getY(), s.track.origin().getY() + 3), s.track.origin().getZ() + 2.5);
                    p.setDeltaMovement(Vec3.ZERO);
                }
            if (left % 20 == 0 && left > 0) for (ServerPlayer p : ps) title(p, String.valueOf(left / 20), "");
            if (left <= 0) {
                s.started = true;
                VehicleTrack.gate(s.level, s.track, false);
                for (ServerPlayer p : ps) { title(p, "GO!", ""); p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1F, 1.6F); }
            }
            return;
        }
        if (!s.track.flight() && !s.chasing && now >= s.go + CHASE_DELAY) { s.chasing = true; spawnChasers(s); }
        long left = s.go + s.limit - now;
        if (now % 20 == 0) for (ServerPlayer p : ps) if (!s.finished.contains(p.getUUID()))
            p.displayClientMessage(Component.literal((s.track.flight() ? "To the gold ring: " : "Get away: ") + Math.max(0, left / 20) + "s").withStyle(left < 200 ? ChatFormatting.RED : ChatFormatting.AQUA), true);
        for (ServerPlayer p : ps) {
            UUID id = p.getUUID();
            if (s.finished.contains(id)) continue;
            Long back = s.respawnAt.get(id);
            if (back != null) { if (now >= back) { s.respawnAt.remove(id); toCheckpoint(s, p); } continue; }
            if (p.level() != s.level || s.track.off(p)) { toCheckpoint(s, p); continue; }
            int cp = s.track.checkpointAt(p.getZ());
            if (cp > s.cp.getOrDefault(id, 0)) s.cp.put(id, cp);
            if (s.track.finished(p)) { finish(s, p); continue; }
            if (s.track.flight()) {
                String m = s.mode.getOrDefault(id, "ask");
                if (m.equals("fly")) { rings(s, p); if (now % 10 == 0 && !p.getAbilities().mayfly) lend(s, p); }
                else if (m.equals("run") || m.equals("ask")) pads(s, p, now);
            }
        }
        if (s.chasing) chase(s, ps, now);
        if (s.finished.size() >= ps.size()) { won++; end(s, true, false); return; }
        if (left <= 0) {                                                             // out of time: start the segment over
            retries++;
            for (ServerPlayer p : ps) { title(p, "OUT OF TIME", "Again from the start!"); }
            clearChasers(s);
            begin(s);
        }
    }

    static void finish(Seg s, ServerPlayer p) {
        s.finished.add(p.getUUID());
        title(p, s.track.flight() ? "MADE IT!" : "GOT AWAY!", "");
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1F, 1.2F);
        if (s.finished.size() < players(s).size()) p.displayClientMessage(Component.literal("Waiting for the others...").withStyle(ChatFormatting.GRAY), false);
    }

    /** A flier through a ring: a burst of speed (once a ring). */
    static void rings(Seg s, ServerPlayer p) {
        for (int i = 0; i < s.track.rings().size(); i++) {
            Vec3 c = s.track.rings().get(i);
            if (Math.abs(p.getZ() - c.z) > 1.3) continue;
            double dx = p.getX() - c.x, dy = p.getY() + 0.9 - c.y;
            if (dx * dx + dy * dy > 4.6 * 4.6) continue;
            if (!s.ringsHit.add(p.getUUID() + "|" + i)) continue;
            ringsFlown++;
            Vec3 look = p.getLookAngle();
            p.setDeltaMovement(p.getDeltaMovement().add(look.scale(1.2 + 0.15 * s.d())));
            p.hurtMarked = true;
            s.level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 30, 2.5, 2.5, 0.3, 0.05);
            p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1F, 1.5F);
        }
    }

    /** A runner on a speed pad: a burst of speed (stronger on harder difficulties). */
    static void pads(Seg s, ServerPlayer p, long now) {
        if (!p.onGround() || now < s.padReady.getOrDefault(p.getUUID(), 0L)) return;
        if (!s.level.getBlockState(p.blockPosition().below()).is(VehicleTrack.PAD)) return;
        s.padReady.put(p.getUUID(), now + 15);
        padsUsed++;
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, PAD_TICKS, PAD_AMP[s.d()], false, false, true));
        p.setSprinting(true);
        s.level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.1, p.getZ(), 8, 0.4, 0.05, 0.4, 0.02);
        p.playNotifySound(SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    // ------------------------------------------------------------------ the chasers

    static void spawnChasers(Seg s) {
        int n = CHASERS[s.d()];
        for (int i = 0; i < n; i++) {
            VehicleEntity v = Vehicles.TYPES.get(VehicleKind.CAR).get().create(s.level);
            GovAgentEntity g = GovEntities.GOV_AGENT.get().create(s.level);
            if (v == null || g == null) continue;
            double x = s.track.origin().getX() + 0.5 + (n <= 1 ? 0 : -4 + 8.0 * i / (n - 1));
            double z = s.track.origin().getZ() + VehicleTrack.CHASER_Z - (i % 2) * 6;
            v.moveTo(x, s.track.origin().getY() + 1, z, 0F, 0F);
            v.setVariant(2);                                                   // (black)
            v.addTag(VehicleEntity.STORY_TAG);
            // as fast as your vehicle (a little under)
            v.setBoost((float) (s.kind.maxSpeed * s.boost() * CHASER_PACE / VehicleKind.CAR.maxSpeed));
            g.moveTo(x, s.track.origin().getY() + 1, z, 0F, 0F);
            g.finalizeSpawn(s.level, s.level.getCurrentDifficultyAt(v.blockPosition()), MobSpawnType.EVENT, null, null);
            g.setup(true, s.level.getRandom().nextInt(2), v.blockPosition());
            g.setPersistenceRequired();
            g.addTag(VehicleEntity.STORY_TAG);
            s.level.addFreshEntity(v);
            s.level.addFreshEntity(g);
            g.startRiding(v, true);
            s.chasers.add(v.getUUID());
            s.crew.add(g.getUUID());
        }
        for (ServerPlayer p : players(s)) p.displayClientMessage(Component.literal("Government cars are coming after you - don't let them catch you!").withStyle(ChatFormatting.RED), false);
    }

    static void placeChaser(Seg s, VehicleEntity v, double z) {
        Vec3 at = new Vec3(s.track.origin().getX() + 0.5 + (s.level.getRandom().nextInt(7) - 3), s.track.origin().getY() + 1, Math.max(s.track.origin().getZ() + VehicleTrack.CHASER_Z, z));
        if (!s.level.noCollision(v, v.getDimensions(v.getPose()).makeBoundingBox(at))) return;
        v.teleportTo(at.x, at.y, at.z);
        v.setYRot(0F);
        v.setDeltaMovement(Vec3.ZERO);
    }

    static void chase(Seg s, List<ServerPlayer> ps, long now) {
        for (UUID cid : new ArrayList<>(s.chasers)) {
            if (!(s.level.getEntity(cid) instanceof VehicleEntity v) || !v.isAlive()) { s.chasers.remove(cid); continue; }
            // its target: the nearest one still getting away (their vehicle, or them on foot)
            Entity target = null;
            double best = Double.MAX_VALUE;
            for (ServerPlayer p : ps) {
                if (s.finished.contains(p.getUUID()) || s.respawnAt.containsKey(p.getUUID())) continue;
                Entity t = p.getVehicle() != null ? p.getVehicle() : p;
                double d = t.distanceToSqr(v);
                if (d < best) { best = d; target = t; }
            }
            if (target == null) { v.npcDriveTo(v.position(), 0); continue; }
            Vec3 aim = target.position().add(0, 0, 3);
            v.npcDriveTo(aim, 1.0);
            // fallen far behind, or stuck on something: caught back up (still behind)
            double[] last = s.chaserLast.computeIfAbsent(cid, k -> new double[]{v.getZ(), now});
            if (v.getZ() - last[0] > 2) { last[0] = v.getZ(); last[1] = now; }
            boolean stuck = now - (long) last[1] > 60;
            if (target.getZ() - v.getZ() > 70 || stuck) {
                chasersCaughtUp++;
                placeChaser(s, v, target.getZ() - 30);
                last[0] = v.getZ(); last[1] = now;
            }
            // close enough: it rams
            if (target instanceof VehicleEntity tv && tv.distanceTo(v) < (tv.getBbWidth() + v.getBbWidth()) / 2 + 1.2 && now >= s.ramReady.getOrDefault(cid, 0L)) {
                s.ramReady.put(cid, now + 15);
                rams++;
                Entity driver = v.getFirstPassenger();
                tv.hurt(driver instanceof net.minecraft.world.entity.LivingEntity le ? s.level.damageSources().mobAttack(le) : s.level.damageSources().generic(), RAM[s.d()]);
                s.level.playSound(null, tv.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.6F, 0.8F);
                if (tv.getFirstPassenger() instanceof ServerPlayer rp) rp.displayClientMessage(Component.literal("Rammed!").withStyle(ChatFormatting.RED), true);
            }
        }
    }

    // ------------------------------------------------------------------ ending

    static void clearChasers(Seg s) {
        for (UUID c : s.crew) { Entity e = s.level.getEntity(c); if (e != null) e.discard(); }
        for (UUID c : s.chasers) { Entity e = s.level.getEntity(c); if (e != null) { e.ejectPassengers(); e.discard(); } }
        s.crew.clear(); s.chasers.clear(); s.chaserLast.clear(); s.ramReady.clear();
    }

    static void clearVehicles(Seg s) {
        for (UUID v : s.ride.values()) { Entity e = s.level.getEntity(v); if (e != null) { e.ejectPassengers(); e.discard(); } }
        s.ride.clear();
    }

    static void end(Seg s, boolean ok, boolean quiet) {
        if (s.over) return;
        s.over = true;
        SEGS.remove(s.host);
        for (UUID id : s.players) OF.remove(id);
        for (ServerPlayer p : players(s)) { if (p.getVehicle() instanceof VehicleEntity) p.stopRiding(); unlend(s, p); p.fallDistance = 0; }
        clearChasers(s);
        clearVehicles(s);
        if (!quiet && s.done != null) s.done.accept(ok);
    }

    /** (Story) the mission ended mid-segment. */
    static void cancel(UUID host) { Seg s = SEGS.get(host); if (s != null) end(s, false, true); }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Seg s = of(p);
            if (s == null) return;
            if (p.getVehicle() instanceof VehicleEntity) p.stopRiding();
            unlend(s, p);
            s.players.remove(p.getUUID());
            OF.remove(p.getUUID());
        }
    }

    @SubscribeEvent
    public static void onStopped(net.minecraftforge.event.server.ServerStoppedEvent e) { SEGS.clear(); OF.clear(); VehicleTrack.serverReset(); }

    static void title(ServerPlayer p, String a, String b) {
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(2, 20, 6));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(a).withStyle(ChatFormatting.GOLD)));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal(b).withStyle(ChatFormatting.GRAY)));
    }

    // ------------------------------------------------------------------ tests

    public static VehicleTrack.Track trackForTest(Player p) { Seg s = of(p); return s == null ? null : s.track; }
    public static String modeForTest(Player p) { Seg s = of(p); return s == null ? null : s.mode.get(p.getUUID()); }
    public static List<VehicleEntity> chasersForTest(Player p) {
        Seg s = of(p); List<VehicleEntity> l = new ArrayList<>();
        if (s != null) for (UUID c : s.chasers) if (s.level.getEntity(c) instanceof VehicleEntity v) l.add(v);
        return l;
    }
    public static long limitForTest(Player p) { Seg s = of(p); return s == null ? -1 : s.limit; }
    public static boolean goneForTest(Player p) { Seg s = of(p); return s != null && s.started; }
    /** (Tests) the clock runs out now. */
    public static void expireForTest(Player p) { Seg s = of(p); if (s != null) s.go = s.level.getGameTime() - s.limit - 1; }
}
