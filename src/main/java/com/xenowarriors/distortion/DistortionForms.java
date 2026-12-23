package com.xenowarriors.distortion;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterManager;
import com.xenowarriors.toggle.Toggles;
import com.xenowarriors.you.You;
import com.xenowarriors.you.YouSlot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * A made Distortion's transformations (the transform key, or the wheel) and the Vessel's Muscle Memory:
 * <ul>
 * <li>White Skin (Vessel, Lv {@value Distortion#WHITE_LEVEL}): its skin turns white - more damage (x{@value #WHITE_DAMAGE}),
 *     takes less (x{@value #WHITE_GUARD}) and runs faster (+{@value #WHITE_SPEED} speed).</li>
 * <li>State of Mind (Spell Caster, Lv {@value Distortion#MIND_LEVEL}): focus - its elements hit harder
 *     (x{@value #MIND_ELEMENT}), and a glowing purple aura.</li>
 * <li>Demon Claw (Soul, Lv {@value Distortion#CLAW_LEVEL}): its hand becomes a red claw (a model of its own) - more damage
 *     (x{@value #CLAW_DAMAGE}). Works while possessing someone too.</li>
 * </ul>
 * Each costs 1 Karma a second while on (no Karma back meanwhile); out of Karma, it ends.
 * Muscle Memory (Vessel, Lv {@value Distortion#MUSCLE_LEVEL}, a passive switched on like True Empathy): the first hit
 * that comes for it while it's ready sets its body moving by itself - for {@value #MUSCLE_SECONDS} seconds it dodges every
 * attack. Then it rests {@value #MUSCLE_COOLDOWN} seconds.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DistortionForms {
    private DistortionForms() {}

    public static final int NONE = 0, WHITE = 1, MIND = 2, CLAW = 3;
    public static final float WHITE_DAMAGE = 1.25F, WHITE_GUARD = 0.8F, MIND_ELEMENT = 1.4F, CLAW_DAMAGE = 1.35F, DRAIN = 1F;
    public static final double WHITE_SPEED = 0.25;
    public static final int MUSCLE_SECONDS = 5, MUSCLE_COOLDOWN = 45;
    public static final float MUSCLE_KARMA = 20F;
    private static final UUID WHITE_SPEED_ID = UUID.fromString("7b1d4e2a-9c35-4f60-8a1e-3d5c7f9b2e41");
    private static final String MUSCLE_UNTIL = "xw_muscle_until", MUSCLE_READY = "xw_muscle_ready";
    /** (Tests) */
    public static int toggles, dodges, muscleStarts;

    /** The form this kind has (its kind's own). */
    public static int formOf(Distortion.Kind k) { return k == null ? NONE : switch (k) { case VESSEL -> WHITE; case CASTER -> MIND; case SOUL -> CLAW; }; }
    public static int levelOf(int form) { return form == WHITE ? Distortion.WHITE_LEVEL : form == MIND ? Distortion.MIND_LEVEL : Distortion.CLAW_LEVEL; }
    public static String title(int form) { return form == WHITE ? "White Skin" : form == MIND ? "State of Mind" : form == CLAW ? "Demon Claw" : ""; }

    public static Toggles.Entry entry(int form) {
        return form == WHITE ? Toggles.Entry.WHITE_SKIN : form == MIND ? Toggles.Entry.STATE_OF_MIND : form == CLAW ? Toggles.Entry.DEMON_CLAW : null;
    }

    /** The form on now (players and bots; 0 none). */
    public static int form(Entity e) {
        YouSlot s = e instanceof Player p ? You.slot(p) : e instanceof com.xenowarriors.bot.PartyBotEntity b && b.ownCharacter() ? b.you() : null;
        return s == null || !s.distortion() ? NONE : s.dform;
    }

    public static boolean on(Entity e, int form) { return form != NONE && form(e) == form; }

    /** Why it can't be used (or null). */
    public static String why(ServerPlayer p, int form) {
        Distortion.Kind k = Distortion.kind(You.slot(p));
        if (k == null || formOf(k) != form) return "Only a " + (form == WHITE ? "Vessel" : form == MIND ? "Spell Caster" : "Corrupted Soul") + " has " + title(form);
        int lv = levelOf(form);
        if (!p.isCreative() && com.xenowarriors.stats.Stats.characterLevel(p) < lv) return title(form) + " unlocks at Character Level " + lv;
        return null;
    }

    /** The transform key (a made Distortion): its own form in or out. True if it was a Distortion's. */
    public static boolean key(ServerPlayer p) {
        YouSlot s = You.slot(p);
        if (s == null || !s.distortion()) return false;
        toggle(p, formOf(Distortion.kind(s)));
        return true;
    }

    public static void toggle(ServerPlayer p, int form) {
        YouSlot s = You.slot(p);
        if (s == null || !s.distortion()) return;
        if (s.dform == form) { set(p, s, NONE, form == CLAW ? "Your hand settles back." : title(form) + " fades."); return; }
        Toggles.Entry en = entry(form);
        if (en != null && !Toggles.enabled(p, en)) { p.displayClientMessage(Component.literal(title(form) + " is turned off (Character Customization > Passives)").withStyle(ChatFormatting.GRAY), true); return; }
        String why = why(p, form);
        if (why != null) { p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true); return; }
        if (!p.isCreative() && com.xenowarriors.karma.Karma.get(p) < 10F) { p.displayClientMessage(Component.literal("Not enough Karma").withStyle(ChatFormatting.RED), true); return; }
        set(p, s, form, title(form) + "!");
        ServerLevel l = p.serverLevel();
        switch (form) {
            case WHITE -> { l.sendParticles(ParticleTypes.WHITE_ASH, p.getX(), p.getY() + 1, p.getZ(), 60, 0.5, 0.9, 0.5, 0.02); l.playSound(null, p.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.7F, 1.4F); }
            case MIND -> { l.sendParticles(new DustParticleOptions(new Vector3f(0.65F, 0.3F, 1F), 1.6F), p.getX(), p.getY() + 1, p.getZ(), 50, 0.6, 0.9, 0.6, 0); l.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.6F); }
            case CLAW -> { l.sendParticles(new DustParticleOptions(new Vector3f(0.85F, 0.08F, 0.1F), 1.4F), p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 0.6, 0.5, 0); l.playSound(null, p.blockPosition(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.PLAYERS, 0.7F, 1.2F); }
            default -> {}
        }
    }

    private static void set(ServerPlayer p, YouSlot s, int form, String msg) {
        s.dform = form;
        toggles++;
        speed(p, form == WHITE);
        p.displayClientMessage(Component.literal(msg).withStyle(form == NONE ? ChatFormatting.GRAY : ChatFormatting.LIGHT_PURPLE), true);
        CharacterManager.syncToTrackingAndSelf(p);
        Toggles.send(p);
    }

    private static void speed(ServerPlayer p, boolean on) {
        AttributeInstance a = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (a == null) return;
        a.removeModifier(WHITE_SPEED_ID);
        if (on) a.addTransientModifier(new AttributeModifier(WHITE_SPEED_ID, "White Skin", WHITE_SPEED, AttributeModifier.Operation.MULTIPLY_BASE));
    }

    /** Damage dealt (a Distortion's form). */
    public static float damageMult(Player p) {
        int f = form(p);
        return f == WHITE ? WHITE_DAMAGE : f == CLAW ? CLAW_DAMAGE : 1F;
    }

    /** Every second: the upkeep (and the aura); out of Karma, or not a Distortion any more, it ends. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        YouSlot s = You.slot(p);
        if (s == null) { speed(p, false); return; }
        if (s.dform != WHITE || !s.distortion()) speed(p, false);                  // (switched from a White Skin Vessel to another of your own: its speed stayed on)
        if (s.dform == NONE || !s.distortion()) { if (s.dform != NONE) { s.dform = NONE; CharacterManager.syncToTrackingAndSelf(p); } return; }
        if (s.dform == MIND && p.level() instanceof ServerLevel l)                         // (the glowing purple aura)
            l.sendParticles(new DustParticleOptions(new Vector3f(0.7F, 0.35F, 1F), 1.3F), p.getX(), p.getY() + 0.2 + p.getRandom().nextDouble() * 1.8, p.getZ(), 6, 0.45, 0.2, 0.45, 0);
        if (s.dform == WHITE) speed(p, true);
        if (p.tickCount % 20 != 0) return;
        com.xenowarriors.karma.Karma.lockRegen(p, 25);
        if (!com.xenowarriors.karma.Karma.trySpend(p, DRAIN)) set(p, s, NONE, "Out of Karma - " + title(s.dform) + " ends.");
    }

    /** White Skin: less damage taken. A Spell Caster's elements: harder (and State of Mind harder still). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        if (e.isCanceled() || e.getEntity().level().isClientSide) return;
        if (on(e.getEntity(), WHITE)) e.setAmount(e.getAmount() * WHITE_GUARD);
        Entity a = e.getSource().getEntity();
        if (a == null || !com.xenowarriors.foes.TypeTriangle.elemental(e.getSource())) return;
        if (Distortion.kind(a) == Distortion.Kind.CASTER) e.setAmount(e.getAmount() * Distortion.CASTER_ELEMENT * (on(a, MIND) ? MIND_ELEMENT : 1F));
    }

    // ------------------------------------------------------------------ Muscle Memory

    public static boolean muscleNow(Entity e) { return e.getPersistentData().getLong(MUSCLE_UNTIL) > e.level().getGameTime(); }

    /** Why a Vessel can't have Muscle Memory yet, or null. */
    public static String muscleWhy(ServerPlayer p) {
        if (Distortion.kind(You.slot(p)) != Distortion.Kind.VESSEL) return "Only a Vessel has Muscle Memory";
        if (!p.isCreative() && com.xenowarriors.stats.Stats.characterLevel(p) < Distortion.MUSCLE_LEVEL) return "Unlocks at Character Level " + Distortion.MUSCLE_LEVEL;
        return null;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().getEntity() == null || e.getSource().getEntity() == p) return;
        long now = p.level().getGameTime();
        var tag = p.getPersistentData();
        if (!muscleNow(p)) {
            if (Distortion.kind(You.slot(p)) != Distortion.Kind.VESSEL || !Toggles.enabled(p, Toggles.Entry.MUSCLE_MEMORY) || muscleWhy(p) != null) return;
            if (now < tag.getLong(MUSCLE_READY) || !com.xenowarriors.karma.Karma.trySpend(p, MUSCLE_KARMA)) return;
            tag.putLong(MUSCLE_UNTIL, now + MUSCLE_SECONDS * 20L);
            tag.putLong(MUSCLE_READY, now + (MUSCLE_SECONDS + MUSCLE_COOLDOWN) * 20L);
            muscleStarts++;
            p.displayClientMessage(Component.literal("Muscle Memory - your body moves by itself!").withStyle(ChatFormatting.AQUA), true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1F, 0.8F);
        }
        e.setCanceled(true);                                                     // dodged
        dodges++;
        com.xenowarriors.anim.Poses.play(p, com.xenowarriors.anim.Poses.MIRROR, 6);
        if (p.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX(), p.getY() + 1, p.getZ(), 1, 0.2, 0.2, 0.2, 0);
    }

    /** (Tests) Muscle Memory ready again now. */
    public static void muscleReadyForTest(ServerPlayer p) { p.getPersistentData().remove(MUSCLE_READY); p.getPersistentData().remove(MUSCLE_UNTIL); }
}
