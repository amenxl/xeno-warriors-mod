package com.xenowarriors.faction;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.story.SideArenas;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * A faction's job (the phone's Side Missions app: "beat so many of ...") gets its enemies to you (the user, Dec 2026).
 * Taking it: if some of them are around you already, you fight them there. If not, you're taken to one of the side
 * missions' arenas (themed for them - a facility for Government agents, ruins for the SR, a street for Sky Haters, a
 * yard for monsters) and they come at you there, a few at a time, till the job's done - then you're back where you were.
 * Dying, leaving or logging out ends the arena (the job stays: finish it out in the world, or take the arena again later).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FactionJobArenas {
    private FactionJobArenas() {}

    /** On the arena's enemies: they count for the job (the arena's map doesn't stop them counting), and they're its. */
    public static final String TAG = "xw_job_foe";
    /** How near (blocks) the job's enemies have to be for you to fight them where you are. */
    static final double NEAR = 32;
    /** At most this many of them up at once. */
    static final int AT_ONCE = 5;
    /** (Tests) arenas opened, fought where you were. */
    public static int opened, foughtHere;

    static final class Arena {
        final UUID player;
        final Faction faction;
        final int slot;
        final Set<UUID> foes = new LinkedHashSet<>();
        int spawned, need, doneTicks = -1, age;
        Arena(UUID player, Faction f, int slot, int need) { this.player = player; this.faction = f; this.slot = slot; this.need = need; }
    }

    private static final Map<UUID, Arena> ARENAS = new HashMap<>();

    public static boolean inArena(ServerPlayer p) { return ARENAS.containsKey(p.getUUID()); }

    /** The arena's look for a faction's job. */
    static String theme(Faction f) {
        return switch (f) { case GOV -> "ruins"; case SR -> "facility"; case SKY -> "street"; case TOWN -> "yard"; };
    }

    /** Just took this faction's job: its enemies to you (near you already - fight here; else the arena). */
    public static void start(ServerPlayer p, Faction f, int need) {
        if (ARENAS.containsKey(p.getUUID()) || SideArenas.is(p.level()) || com.xenowarriors.story.StoryRun.inRun(p) || com.xenowarriors.story.StorySides.inSide(p)
                || com.xenowarriors.tower.Tower.is(p.level()) || com.xenowarriors.vr.Vr.is(p.level())) return;
        int near = p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(NEAR), e -> e.isAlive() && FactionRequests.counts(f, e)).size();
        if (near > 0) {
            p.displayClientMessage(Component.literal(near + " of them " + (near == 1 ? "is" : "are") + " right around here - get them!").withStyle(ChatFormatting.GOLD), false);
            foughtHere++;
            return;
        }
        ServerLevel arena = SideArenas.level(p.server);
        if (arena == null) return;
        Arena a = new Arena(p.getUUID(), f, SideArenas.take(), need);
        SideArenas.build(arena, a.slot, theme(f));
        ARENAS.put(p.getUUID(), a);
        SideArenas.enter(p, a.slot, 0);
        p.displayClientMessage(Component.literal("None of them around here - you're taken to an arena. Beat " + need + "!").withStyle(ChatFormatting.GOLD), false);
        opened++;
    }

    /** One of the job's enemies, on the arena floor. */
    static Mob spawn(ServerLevel l, Arena a, ServerPlayer p) {
        Vec3 at = SideArenas.spot(l, a.slot, p.getRandom());
        BlockPos c = BlockPos.containing(at);
        Mob m;
        if (a.faction == Faction.TOWN) {
            EntityType<?>[] kinds = {EntityType.HUSK, EntityType.SPIDER, EntityType.PILLAGER, EntityType.HUSK};   // (none that burn in the sun)
            Entity e = kinds[p.getRandom().nextInt(kinds.length)].create(l);
            m = e instanceof Mob mm ? mm : null;
            if (m != null) try { m.moveTo(at.x, at.y, at.z, 0F, 0F); m.finalizeSpawn(l, l.getCurrentDifficultyAt(c), MobSpawnType.EVENT, null, null); } catch (Throwable ignored) {}
        } else {
            String e = switch (a.faction) { case GOV -> p.getRandom().nextInt(3) == 0 ? "corrupted_soul" : "sr"; case SR -> "gov"; default -> "sky_hater"; };
            m = com.xenowarriors.story.StoryRun.makeFoe(l, new com.xenowarriors.story.StoryDefs.Spawn(e, 1, false, null, 0F, false), c);
        }
        if (m == null) return null;
        m.moveTo(at.x, at.y, at.z, p.getRandom().nextFloat() * 360F, 0F);
        m.addTag(TAG);
        m.setPersistenceRequired();
        if (!l.addFreshEntity(m)) return null;
        m.setTarget(p);
        return m;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ARENAS.isEmpty()) return;
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        ServerLevel l = SideArenas.level(server);
        for (Arena a : new ArrayList<>(ARENAS.values())) {
            a.age++;
            ServerPlayer p = server.getPlayerList().getPlayer(a.player);
            if (p == null || l == null || !p.isAlive() || p.level() != l) { end(server, a, p, false); continue; }
            if (a.doneTicks >= 0) { if (++a.doneTicks > 60) end(server, a, p, true); continue; }   // (done: a moment, then back)
            if (a.age % 20 != 0) continue;
            if (!FactionRequests.onJob(p, a.faction)) { a.doneTicks = 0; continue; }         // (the job's done)
            a.foes.removeIf(id -> !(l.getEntity(id) instanceof LivingEntity le) || !le.isAlive());
            int left = Math.max(0, FactionRequests.jobLeft(p, a.faction));
            while (a.foes.size() < Math.min(AT_ONCE, left)) {
                Mob m = spawn(l, a, p);
                if (m == null) break;
                a.foes.add(m.getUUID());
                a.spawned++;
            }
            for (UUID id : a.foes) if (l.getEntity(id) instanceof Mob m && (m.getTarget() == null || !m.getTarget().isAlive())) m.setTarget(p);   // (they come for you)
        }
    }

    /** The arena's over: its enemies go, the player's back where they were. */
    static void end(net.minecraft.server.MinecraftServer server, Arena a, ServerPlayer p, boolean done) {
        ARENAS.remove(a.player);
        ServerLevel l = SideArenas.level(server);
        if (l != null) for (UUID id : a.foes) { Entity en = l.getEntity(id); if (en != null) en.discard(); }
        SideArenas.free(a.slot);
        if (p != null && SideArenas.is(p.level())) {
            if (!p.isAlive()) return;                                                 // (died: respawns at home)
            SideArenas.leave(p);
            p.displayClientMessage(Component.literal(done ? "Job done - you're back where you were." : "You left the arena - the job's still on.").withStyle(done ? ChatFormatting.GREEN : ChatFormatting.GRAY), false);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        Arena a = ARENAS.get(e.getEntity().getUUID());
        if (a != null && e.getEntity() instanceof ServerPlayer p) end(p.server, a, p, false);
    }

    /** (Tests) out of the arena now. */
    public static void stopForTest(ServerPlayer p) { Arena a = ARENAS.get(p.getUUID()); if (a != null) end(p.server, a, p, false); }

    /** (Tests) its enemies up right now. */
    public static int foesForTest(ServerPlayer p) { Arena a = ARENAS.get(p.getUUID()); return a == null ? -1 : a.foes.size(); }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent e) { ARENAS.clear(); }
}
