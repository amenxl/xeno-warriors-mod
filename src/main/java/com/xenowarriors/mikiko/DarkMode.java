package com.xenowarriors.mikiko;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.karma.Karma;
import com.xenowarriors.network.DarkModePacket;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mikiko's Dark mode - his C-soul form (the show, EP 20-21): his soul's corruption takes him over. A Dark Mode skill
 * (his skill list, from Lv 20) turns it on and off. Two seconds of transforming (orange strands wrapping him, the
 * picture glitching, red swirls), then he's dark: his whole body and outfit gone near-black with dark-red edges, glowing
 * red eyes and a grin, a red-and-black aura. Hits much harder (+40%), faster (+25%), tougher (Resistance), and sees
 * whatever's invisible around him (it glows - like he saw through Kyle's invisibility).
 * <p>
 * The drawback (as in the show): his heart rate climbs the whole time he's in it - faster for every hit he lands and
 * every kill (the wanting to kill feeds it). At {@link #STOP} bpm his heart stops: he's down for a teammate to revive
 * (or collapses, alone), and it's a long while before he can go dark again. In the story's fights where he goes dark
 * (steps marked "dark") it never gets that far.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DarkMode {
    private DarkMode() {}

    public static final int TRANSFORM = 40, COOLDOWN = 40 * 20, STOPPED_COOLDOWN = 120 * 20;
    public static final float COST = 25F, ATTACK = 0.4F, SPEED = 0.25F;
    /** Heart rate: where it starts, how fast it climbs (bpm a second, a hit, a kill), when it warns, and when it stops. */
    public static final float START = 95F, PER_SECOND = 2F, PER_HIT = 1.2F, PER_KILL = 5F, WARN = 175F, STOP = 200F, STORY_MAX = 185F;
    private static final UUID SPEED_ID = UUID.fromString("5c0a3d1e-2b7f-4e8a-9d61-0f3c2a4b5d81"), ATTACK_ID = UUID.fromString("5c0a3d1e-2b7f-4e8a-9d61-0f3c2a4b5d82");

    private static final class State { long darkAt; float bpm = START; boolean story; long lastHit = -100; }
    private static final Map<UUID, State> ON = new HashMap<>();
    private static final Map<UUID, Long> READY = new HashMap<>();

    /** In it (transforming counts). */
    public static boolean on(Player p) { return ON.containsKey(p.getUUID()); }
    /** Dark (past the transformation). */
    public static boolean dark(Player p) { State s = ON.get(p.getUUID()); return s != null && p.level().getGameTime() >= s.darkAt; }
    public static float bpm(Player p) { State s = ON.get(p.getUUID()); return s == null ? 0 : s.bpm; }

    /** (Tests) times his heart stopped. */
    public static int stopped;

    /** The skill: goes dark, or comes back. */
    public static boolean toggle(ServerPlayer p) {
        if (ModCapabilities.getType(p) != CharacterType.MIKIKO) return false;
        if (on(p)) { stop(p, false); return true; }
        long now = p.level().getGameTime(), ready = READY.getOrDefault(p.getUUID(), 0L);
        if (now < ready) { p.displayClientMessage(Component.literal("His heart needs to settle (" + (ready - now + 19) / 20 + "s)").withStyle(ChatFormatting.RED), true); return false; }
        if (FoxKing.active(p)) { p.displayClientMessage(Component.literal("Not while he's the Fox King").withStyle(ChatFormatting.GOLD), true); return false; }
        if (!Karma.trySpend(p, COST)) return false;
        start(p, false);
        return true;
    }

    /** A story fight where he goes dark: in it at once (no cost), and his heart won't stop. */
    public static void story(ServerPlayer p) {
        if (ModCapabilities.getType(p) != CharacterType.MIKIKO) return;
        State s = ON.get(p.getUUID());
        if (s != null) { s.story = true; return; }
        start(p, true);
    }

    private static void start(ServerPlayer p, boolean story) {
        State s = new State();
        s.darkAt = p.level().getGameTime() + TRANSFORM;
        s.story = story;
        ON.put(p.getUUID(), s);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, TRANSFORM, 3, false, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, TRANSFORM, 3, false, false, false));
        send(p, 1, s);
        var l = p.serverLevel();
        l.playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2F, 0.8F);
        l.playSound(null, p.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.7F, 0.6F);
        p.displayClientMessage(Component.literal("The corruption takes him over...").withStyle(ChatFormatting.DARK_RED), true);
    }

    /** Back to himself: by choice, or his heart stopped. */
    public static void stop(ServerPlayer p, boolean heart) {
        State s = ON.remove(p.getUUID());
        if (s == null) return;
        set(p.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_ID, 0);
        set(p.getAttribute(Attributes.ATTACK_DAMAGE), ATTACK_ID, 0);
        READY.put(p.getUUID(), p.level().getGameTime() + (heart ? STOPPED_COOLDOWN : COOLDOWN));
        ModNetwork.sendToTrackingAndSelf(new DarkModePacket(p.getId(), 0, 0), p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 0.6F);
        if (heart) {
            stopped++;
            p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2F, 0.4F);
            p.displayClientMessage(Component.literal("His heart STOPPED.").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
            com.xenowarriors.party.Duels.heartStop(p);
        } else p.displayClientMessage(Component.literal("Mikiko pulls himself back.").withStyle(ChatFormatting.GRAY), true);
    }

    private static void send(ServerPlayer p, int state, State s) { ModNetwork.sendToTrackingAndSelf(new DarkModePacket(p.getId(), state, Math.round(s.bpm)), p); }

    private static void set(AttributeInstance inst, UUID id, float amount) {
        if (inst == null) return;
        inst.removeModifier(id);
        if (amount != 0) inst.addTransientModifier(new AttributeModifier(id, "Dark mode", amount, AttributeModifier.Operation.MULTIPLY_BASE));
    }

    private static void beat(ServerPlayer p, State s, float add) {
        s.bpm = Math.min(s.story ? STORY_MAX : STOP, s.bpm + add);
        if (!s.story && s.bpm >= STOP) stop(p, true);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        State s = ON.get(p.getUUID());
        if (s == null) return;
        if (!p.isAlive() || ModCapabilities.getType(p) != CharacterType.MIKIKO || com.xenowarriors.party.Duels.isDowned(p)) { stop(p, false); return; }
        if (s.story && !com.xenowarriors.story.StoryRun.darkFight(p)) { stop(p, false); return; }      // (the story's dark fight is over)
        long now = p.level().getGameTime();
        var l = p.serverLevel();
        if (now < s.darkAt) {                                                     // transforming
            if (now == s.darkAt - 1) {
                set(p.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_ID, SPEED);
                set(p.getAttribute(Attributes.ATTACK_DAMAGE), ATTACK_ID, ATTACK);
                send(p, 2, s);
                l.sendParticles(new DustParticleOptions(new Vector3f(0.9F, 0.05F, 0.05F), 2F), p.getX(), p.getY() + 1, p.getZ(), 60, 0.8, 1.0, 0.8, 0);
                l.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 30, 0.6, 0.8, 0.6, 0.05);
                l.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5F, 1.4F);
                p.displayClientMessage(Component.literal("DARK MODE  +40% attack, +25% speed - his heart's racing").withStyle(ChatFormatting.DARK_RED), true);
            }
            return;
        }
        if (p.tickCount % 3 == 0) {                                                // the aura: red, and black smoke curling up
            l.sendParticles(new DustParticleOptions(new Vector3f(0.85F, 0.04F, 0.06F), 1.1F), p.getX(), p.getY() + 0.9, p.getZ(), 3, 0.35, 0.7, 0.35, 0);
            l.sendParticles(ParticleTypes.SMOKE, p.getX(), p.getY() + 0.2, p.getZ(), 1, 0.3, 0.1, 0.3, 0.02);
        }
        if (p.tickCount % 20 == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0, false, false, false));
            // he sees what's hidden: anything invisible near him glows
            for (LivingEntity t : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(24), t -> t != p && t.isInvisible()))
                t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
            var spd = p.getAttribute(Attributes.MOVEMENT_SPEED);
            if (spd != null && spd.getModifier(SPEED_ID) == null) set(spd, SPEED_ID, SPEED);
            var atk = p.getAttribute(Attributes.ATTACK_DAMAGE);
            if (atk != null && atk.getModifier(ATTACK_ID) == null) set(atk, ATTACK_ID, ATTACK);
            beat(p, s, PER_SECOND);
            if (!ON.containsKey(p.getUUID())) return;
            int b = Math.round(s.bpm);
            ChatFormatting c = s.bpm >= WARN ? ChatFormatting.RED : s.bpm >= 140 ? ChatFormatting.GOLD : ChatFormatting.GRAY;
            p.displayClientMessage(Component.literal("♥ " + b + " bpm" + (s.bpm >= WARN && !s.story ? " - his heart can't take much more!" : "")).withStyle(c), true);
            if (s.bpm >= WARN) l.playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.2F, 1.2F);
            send(p, 2, s);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getEntity() == p) return;
        State s = ON.get(p.getUUID());
        if (s == null || p.level().getGameTime() < s.darkAt) return;
        long now = p.level().getGameTime();
        if (now - s.lastHit < 10) return;
        s.lastHit = now;
        beat(p, s, PER_HIT);
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() != p) {
            State s = ON.get(p.getUUID());
            if (s != null && p.level().getGameTime() >= s.darkAt) beat(p, s, PER_KILL);
        }
    }

    @SubscribeEvent
    public static void onTrack(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer t && e.getEntity() instanceof ServerPlayer viewer) {
            State s = ON.get(t.getUUID());
            if (s != null) ModNetwork.sendToPlayer(new DarkModePacket(t.getId(), t.level().getGameTime() >= s.darkAt ? 2 : 1, Math.round(s.bpm)), viewer);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) stop(p, false); }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) { if (e.getEntity() instanceof ServerPlayer p) stop(p, false); }

    /** (Tests) no wait before going dark again; and the heart rate. */
    public static void readyForTest(ServerPlayer p) { READY.remove(p.getUUID()); }
    public static void bpmForTest(ServerPlayer p, float bpm) { State s = ON.get(p.getUUID()); if (s != null) s.bpm = bpm; }
}
