package com.xenowarriors.soul;

import com.xenowarriors.XenoWarriors;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Soul Snatch (Chase, Rhalix): the soul is pulled out of the body. The body is left lying there, empty and untouchable;
 * the soul - the one in control now - fights on at half its strength (half health, half damage), and tries to get back
 * to its body: reach it and it's whole again. Kill the soul and the body is done for: it falls apart where it lies, or
 * stays a corpse until a corrupted soul takes it (CorruptedSoulEntity's PossessGoal).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SoulSnatches {
    private SoulSnatches() {}

    /** On the soul: its body. On the body: its soul. On a corpse: true, and when it falls apart by itself. */
    public static final String BODY = "xw_snatch_body", SOUL = "xw_snatch_soul", CORPSE = "xw_corpse", CORPSE_UNTIL = "xw_corpse_until";
    private static final UUID HP = UUID.fromString("6c2d1a90-4b7e-4f0a-9d3c-2b8e5f1a7c01"), DMG = UUID.fromString("6c2d1a90-4b7e-4f0a-9d3c-2b8e5f1a7c02");
    /** A corpse nobody takes falls apart after this long (30 minutes). */
    public static final long CORPSE_TICKS = 20L * 60 * 30;
    /** How close the soul must get to its body to go back in. */
    static final double REJOIN = 1.6;

    private static final Set<Mob> SOULS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<Mob> CORPSES = Collections.newSetFromMap(new WeakHashMap<>());
    /** (Tests) souls snatched, gone back, killed; corpses left, fallen apart, taken. */
    public static int snatched, rejoined, killed, corpses, fellApart, taken;

    public static boolean soul(Entity e) { return e != null && e.getPersistentData().hasUUID(BODY); }
    public static boolean empty(Entity e) { return e != null && e.getPersistentData().hasUUID(SOUL); }
    public static boolean corpse(Entity e) { return e != null && e.getPersistentData().getBoolean(CORPSE); }

    /** Can this one's soul be pulled out (a living, ordinary mob - not a boss, a bot, a soul or an empty body)? */
    public static boolean can(Mob t) {
        return t.isAlive() && !t.isNoAi() && !t.isInvulnerable() && !(t instanceof com.xenowarriors.bot.PartyBotEntity) && !(t instanceof SoulEntity)
                && !soul(t) && !empty(t) && !corpse(t) && !com.xenowarriors.karma.KarmaSensing.boss(t) && !t.isPassenger() && !t.isVehicle()
                && !t.getTags().contains(com.xenowarriors.story.StoryRun.NPC_TAG);
    }

    /** Pulls the soul out: the body lies there, the soul (half as strong) stands up out of it. True if it worked. */
    public static boolean snatch(ServerPlayer by, Mob t) {
        if (!(t.level() instanceof ServerLevel l) || !can(t)) return false;
        Entity made = t.getType().create(l);
        if (!(made instanceof Mob s)) { if (made != null) made.discard(); return false; }
        CompoundTag tag = t.saveWithoutId(new CompoundTag());
        tag.remove("UUID"); tag.remove("Passengers"); tag.remove("Leash"); tag.remove("ActiveEffects");
        s.load(tag);
        s.setUUID(UUID.randomUUID());
        Vec3 toward = by.position().subtract(t.position()).multiply(1, 0, 1);
        Vec3 at = t.position().add(toward.lengthSqr() > 0.01 ? toward.normalize().scale(1.2) : Vec3.ZERO);
        s.moveTo(at.x, t.getY(), at.z, t.getYRot(), 0F);
        half(s, Attributes.MAX_HEALTH, HP);
        half(s, Attributes.ATTACK_DAMAGE, DMG);
        s.setHealth(Math.max(1F, Math.min(s.getMaxHealth(), t.getHealth() / 2F)));
        s.getPersistentData().putUUID(BODY, t.getUUID());
        s.setPersistenceRequired();
        s.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 60 * 60, 0, false, false));   // (a soul: it shines)
        s.setTarget(by);
        if (!l.addFreshEntity(s)) return false;
        // the body: empty, lying there
        t.getPersistentData().putUUID(SOUL, s.getUUID());
        t.setNoAi(true);
        t.setInvulnerable(true);
        t.setPersistenceRequired();
        t.getNavigation().stop();
        t.setDeltaMovement(Vec3.ZERO);
        t.setTarget(null);
        t.setPose(Pose.SLEEPING);
        SOULS.add(s);
        snatched++;
        Vec3 a = t.position().add(0, 0.5, 0), b = s.position().add(0, 1, 0);
        for (int i = 0; i <= 10; i++) { Vec3 q = a.lerp(b, i / 10.0); l.sendParticles(ParticleTypes.SOUL, q.x, q.y, q.z, 2, 0.05, 0.05, 0.05, 0.01); }
        l.playSound(null, t.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 1.3F, 0.7F);
        return true;
    }

    private static void half(Mob m, net.minecraft.world.entity.ai.attributes.Attribute a, UUID id) {
        var inst = m.getAttribute(a);
        if (inst != null && inst.getModifier(id) == null) inst.addPermanentModifier(new AttributeModifier(id, "xw soul snatched", -0.5, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    /** The body, back the way it was (its soul's back, or a corrupted soul took it). */
    private static void wake(Mob body) {
        body.getPersistentData().remove(SOUL);
        body.getPersistentData().remove(CORPSE);
        body.getPersistentData().remove(CORPSE_UNTIL);
        body.setNoAi(false);
        body.setInvulnerable(false);
        body.setPose(Pose.STANDING);
        CORPSES.remove(body);
    }

    // ------------------------------------------------------------------ the soul goes home

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel l) || l.getGameTime() % 5 != 0) return;
        if (!SOULS.isEmpty()) for (Mob s : new ArrayList<>(SOULS)) {
            if (s.level() != l) continue;
            if (!s.isAlive()) { SOULS.remove(s); continue; }
            Entity b = l.getEntity(s.getPersistentData().getUUID(BODY));
            if (!(b instanceof Mob body) || !body.isAlive()) continue;                 // (its body's not loaded here: it can't find it yet)
            if (body.getPose() != Pose.SLEEPING) body.setPose(Pose.SLEEPING);
            if (l.getGameTime() % 20 == 0) l.sendParticles(ParticleTypes.SOUL, s.getX(), s.getY() + s.getBbHeight() * 0.6, s.getZ(), 2, 0.2, 0.3, 0.2, 0.01);
            if (s.distanceToSqr(body) < REJOIN * REJOIN) { rejoin(l, s, body); continue; }
            LivingEntity t = s.getTarget();
            if (t == null || !t.isAlive() || s.distanceToSqr(t) > 3 * 3) s.getNavigation().moveTo(body, 1.2);   // (heads for its body - fighting only what's in its way)
        }
        if (!CORPSES.isEmpty() && l.getGameTime() % 100 == 0) for (Mob c : new ArrayList<>(CORPSES)) {
            if (c.level() != l) continue;
            if (!c.isAlive() || !corpse(c)) { CORPSES.remove(c); continue; }
            if (c.getPose() != Pose.SLEEPING) c.setPose(Pose.SLEEPING);
            if (l.getGameTime() >= c.getPersistentData().getLong(CORPSE_UNTIL)) fallApart(l, c);
        }
    }

    private static void rejoin(ServerLevel l, Mob s, Mob body) {
        float frac = s.getHealth() / Math.max(1F, s.getMaxHealth());
        wake(body);
        body.setHealth(Math.max(1F, body.getMaxHealth() * frac));
        if (s.getTarget() != null) body.setTarget(s.getTarget());
        l.sendParticles(ParticleTypes.SOUL, body.getX(), body.getY() + 1, body.getZ(), 16, 0.3, 0.5, 0.3, 0.03);
        l.playSound(null, body.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 1F, 1.4F);
        SOULS.remove(s);
        s.discard();
        rejoined++;
    }

    private static void fallApart(ServerLevel l, Mob body) {
        l.sendParticles(ParticleTypes.POOF, body.getX(), body.getY() + 0.3, body.getZ(), 20, 0.4, 0.2, 0.4, 0.02);
        l.sendParticles(ParticleTypes.ASH, body.getX(), body.getY() + 0.3, body.getZ(), 30, 0.5, 0.2, 0.5, 0.02);
        l.playSound(null, body.blockPosition(), SoundEvents.SKELETON_DEATH, SoundSource.HOSTILE, 0.8F, 0.6F);
        CORPSES.remove(body);
        body.discard();
        fellApart++;
    }

    // ------------------------------------------------------------------ the soul killed: the body's done for

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity d = e.getEntity();
        if (e.isCanceled() || !(d.level() instanceof ServerLevel l)) return;
        if (soul(d)) {
            SOULS.remove(d);
            killed++;
            if (!(l.getEntity(d.getPersistentData().getUUID(BODY)) instanceof Mob body) || !body.isAlive()) return;
            body.getPersistentData().remove(SOUL);
            boolean story = body.getTags().contains(com.xenowarriors.story.StoryRun.FOE_TAG) || com.xenowarriors.story.StoryScenes.inArea(body);
            if (story || l.random.nextBoolean()) { fallApart(l, body); return; }       // falls apart where it lies (a story mission's foe always: the wave can end)...
            body.getPersistentData().putBoolean(CORPSE, true);                           // ...or stays, a corpse, till a corrupted soul takes it
            body.getPersistentData().putLong(CORPSE_UNTIL, l.getGameTime() + CORPSE_TICKS);
            body.setInvulnerable(false);
            body.setNoAi(true);
            body.setPose(Pose.SLEEPING);
            CORPSES.add(body);
            corpses++;
        } else if (empty(d)) {                                                           // (its body gone - /kill, the void: the soul fades too)
            if (l.getEntity(d.getPersistentData().getUUID(SOUL)) instanceof Mob s) { SOULS.remove(s); s.discard(); }
        }
    }

    /** A soul leaves nothing behind (its body has the loot). */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) { if (soul(e.getEntity())) e.setCanceled(true); }

    @SubscribeEvent
    public static void onXp(LivingExperienceDropEvent e) { if (soul(e.getEntity())) e.setCanceled(true); }

    /** Loaded again (a relog, a chunk): keep watching it. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof Mob m)) return;
        if (soul(m)) SOULS.add(m);
        if (corpse(m)) CORPSES.add(m);
        if (empty(m) || corpse(m)) m.setPose(Pose.SLEEPING);
    }

    /** A corrupted soul takes a corpse: it stands back up - corrupted. True if it took it. */
    public static boolean possessCorpse(Mob body) {
        if (!corpse(body) || !body.isAlive()) return false;
        wake(body);
        body.setHealth(Math.max(1F, body.getMaxHealth() * 0.5F));
        boolean took = body instanceof net.minecraft.world.entity.animal.Animal a ? com.xenowarriors.corrupted.CorruptedAnimals.corrupt(a)
                : body instanceof net.minecraft.world.entity.monster.Monster m ? com.xenowarriors.corrupted.CorruptedAnimals.corrupt(m)
                : body instanceof net.minecraft.world.entity.PathfinderMob pm && com.xenowarriors.corrupted.CorruptedAnimals.corruptOther(pm);
        if (!took) {                                                                     // (not one it can wear: back down it goes)
            body.getPersistentData().putBoolean(CORPSE, true);
            body.getPersistentData().putLong(CORPSE_UNTIL, body.level().getGameTime() + CORPSE_TICKS);
            body.setNoAi(true);
            body.setPose(Pose.SLEEPING);
            CORPSES.add(body);
            return false;
        }
        taken++;
        return true;
    }

    public static void serverReset() { SOULS.clear(); CORPSES.clear(); }
}
