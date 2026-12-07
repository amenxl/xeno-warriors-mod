package com.xenowarriors.toggle;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.karma.Karma;
import com.xenowarriors.skill.Skill;
import com.xenowarriors.skill.SkillPool;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.*;

/**
 * Passive forms: the skills that only made you stronger (Manifest Greatness, Boxing Stance, War Cry, Royal Guard, Mana
 * Barrier, Tough Body, Blood Frenzy, Shopping Spree, Override, Overclock) aren't slot skills any more. They're on the
 * toggle wheel: switched on, a lighter version of the boost stays on for as long as you like, for a steady Karma upkeep
 * (less as the skill levels up - it levels by being kept on). Out of Karma, it switches itself off. Bots keep theirs
 * up in a fight when their owner has it switched on for them.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Stances {
    private Stances() {}

    /** Karma a second (before the skill's level discount), and how it looks. */
    public record Def(String id, float upkeep, int rgb, String on) {}

    public static final List<Def> ALL = List.of(
            new Def("manifest_greatness", 1.2F, 0xE03A2A, "Manifest... True... Greatness!"),
            new Def("boxing_stance", 1.2F, 0xC890FF, "Boxing stance - just like Rhalix taught her"),
            new Def("war_cry", 1.0F, 0xFFB030, "RARRRR!!!"),
            new Def("royal_guard", 1.0F, 0xE8C860, "Royal Guard - standing his ground"),
            new Def("mana_barrier", 1.0F, 0xB080FF, "Mana Barrier - a shell of stored mana"),
            new Def("tough_body", 1.2F, 0xC04040, "Tough Body"),
            new Def("blood_frenzy", 1.2F, 0x9A1010, "...Don't hold back."),
            new Def("shopping_spree", 1.2F, 0xF070A0, "Retail therapy!"),
            new Def("override", 1.0F, 0x8A5AE0, "Override!"),
            new Def("you_overclock", 1.4F, 0x4FB3E8, "Overclock - output past the limit!"));

    private static final Map<String, Def> BY_ID = new HashMap<>();
    static { for (Def d : ALL) BY_ID.put(d.id, d); }

    public static boolean is(String skillId) { return skillId != null && BY_ID.containsKey(skillId); }
    public static Def def(String id) { return BY_ID.get(id); }

    /** The passive forms this skill list has (in the order of ALL). */
    public static List<Toggles.Entry> in(List<SkillPool.Entry> pool) {
        List<Toggles.Entry> out = new ArrayList<>();
        for (Def d : ALL) {
            boolean has = false;
            for (SkillPool.Entry e : pool) if (e.skill().getId().equals(d.id)) { has = true; break; }
            Toggles.Entry t = Toggles.Entry.byId(d.id);
            if (has && t != null) out.add(t);
        }
        return out;
    }

    public static final UUID GUARD_KB = UUID.fromString("7a2d4e91-3c5b-4f08-a1e6-2b9c0d7f5e33");
    private static final String SHELL = "xw_stance_shell", UPKEEP = "xw_stance_paid";
    /** (Tests) seconds kept up, and how many were switched off for want of Karma. */
    public static int held, ranOut;
    /** Who has which up right now (for the first-second flourish and the clean-up). */
    private static final Map<UUID, Set<String>> UP = new HashMap<>();

    private static void fx(LivingEntity e, MobEffect m, int amp) { e.addEffect(new MobEffectInstance(m, 50, amp, true, false, true)); }

    /** Keeps one passive form up on someone for the next couple of seconds (called once a second). */
    public static void hold(LivingEntity e, String id) {
        switch (id) {
            case "manifest_greatness" -> { fx(e, MobEffects.DAMAGE_BOOST, 0); fx(e, MobEffects.MOVEMENT_SPEED, 0); fx(e, MobEffects.DAMAGE_RESISTANCE, 0); }
            case "boxing_stance" -> { com.xenowarriors.skill.sp.SpState.box(e, 50); fx(e, MobEffects.MOVEMENT_SPEED, 0); fx(e, MobEffects.DIG_SPEED, 0); }
            case "war_cry", "tough_body" -> { if (id.equals("war_cry")) fx(e, MobEffects.DAMAGE_BOOST, 0); fx(e, MobEffects.DAMAGE_RESISTANCE, 0); if (id.equals("tough_body")) shell(e, 0, 30); }
            case "royal_guard" -> {
                fx(e, MobEffects.DAMAGE_RESISTANCE, 0);
                var kb = e.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
                if (kb != null && kb.getModifier(GUARD_KB) == null) kb.addTransientModifier(new AttributeModifier(GUARD_KB, "Royal Guard", 0.6, AttributeModifier.Operation.ADDITION));
            }
            case "mana_barrier" -> shell(e, 1, 20);
            case "blood_frenzy", "shopping_spree" -> { fx(e, MobEffects.DAMAGE_BOOST, 0); fx(e, MobEffects.MOVEMENT_SPEED, 0); }
            case "override" -> { fx(e, MobEffects.MOVEMENT_SPEED, 0); fx(e, MobEffects.DIG_SPEED, 0); }
            case "you_overclock" -> { fx(e, MobEffects.DAMAGE_BOOST, 0); fx(e, MobEffects.MOVEMENT_SPEED, 0); fx(e, MobEffects.DIG_SPEED, 0); }
            default -> {}
        }
        Def d = BY_ID.get(id);
        if (d != null && e.level() instanceof ServerLevel l && e.tickCount % 40 < 20) {
            float r = ((d.rgb >> 16) & 255) / 255F, g = ((d.rgb >> 8) & 255) / 255F, b = (d.rgb & 255) / 255F;
            l.sendParticles(new DustParticleOptions(new Vector3f(r, g, b), 0.9F), e.getX(), e.getY() + 1, e.getZ(), 3, 0.3, 0.6, 0.3, 0);
        }
    }

    /** A shell that comes back: when it's been broken, a new one after {@code gapS} seconds. */
    private static void shell(LivingEntity e, int amp, int gapS) {
        long now = e.level().getGameTime();
        if (e.getAbsorptionAmount() > 0 || e.getPersistentData().getLong(SHELL) > now) return;
        e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 20 * 60 * 5, amp, true, false, true));
        e.getPersistentData().putLong(SHELL, now + gapS * 20L);
    }

    /** It went down: what it changed that isn't an effect running out comes off. */
    public static void drop(LivingEntity e, String id) {
        if (id.equals("royal_guard")) {
            var kb = e.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
            if (kb != null) kb.removeModifier(GUARD_KB);
        }
        if (id.equals("mana_barrier") || id.equals("tough_body")) e.removeEffect(MobEffects.ABSORPTION);
    }

    /** The first second: a flourish (and War Cry's roar makes enemies close by flinch). */
    private static void raise(ServerPlayer p, Def d) {
        p.displayClientMessage(Component.literal(d.on).withStyle(ChatFormatting.GOLD), true);
        p.level().playSound(null, p.blockPosition(), d.id.equals("war_cry") ? SoundEvents.RAVAGER_ROAR : SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.7F, 1.4F);
        if (d.id.equals("war_cry"))
            for (LivingEntity e : com.xenowarriors.skill.sp.SpUtil.around(p, p.position(), 6)) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
    }

    /** Karma a second for this player (the skill's level makes it cheaper, like its cost). */
    public static float upkeep(ServerPlayer p, Def d) {
        int[] v = com.xenowarriors.skill.SkillLevels.of(p, d.id);
        return d.upkeep * com.xenowarriors.skill.SkillLevels.costMult(v[0], v[1]);
    }

    private static String pool(ServerPlayer p) {
        CharacterType t = ModCapabilities.getType(p);
        return t == CharacterType.ULTIMA ? "Data" : t == CharacterType.ZANE ? "Mana" : "Karma";
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 20 != 7) return;
        Set<String> was = UP.getOrDefault(p.getUUID(), Set.of());
        Set<String> now = new HashSet<>();
        boolean can = p.isAlive() && !p.isSpectator() && !com.xenowarriors.journey.Journey.noSkills(p);
        if (can) for (Toggles.Entry t : Toggles.of(p)) {
            Def d = BY_ID.get(t.id);
            if (d == null || !Toggles.enabled(p, t) || Toggles.unavailable(p, t) != null) continue;
            float cost = upkeep(p, d);
            if (!p.isCreative()) {
                if (Karma.get(p) < cost) {                                       // (out: it switches itself off)
                    Toggles.setEnabled(p, t, false);
                    p.displayClientMessage(Component.literal(t.title + " - out of " + pool(p) + ", switched off").withStyle(ChatFormatting.RED), true);
                    Toggles.send(p);
                    ranOut++;
                    continue;
                }
                Karma.add(p, -cost);
            }
            if (!was.contains(d.id)) raise(p, d);
            hold(p, d.id);
            now.add(d.id);
            held++;
            int secs = p.getPersistentData().getInt(UPKEEP + d.id) + 1;          // (a minute kept up counts as one use toward its next level)
            if (secs >= 60) { secs = 0; Skill s = Toggles.skill(p, t); if (s != null) com.xenowarriors.skill.SkillLevels.used(p, s); }
            p.getPersistentData().putInt(UPKEEP + d.id, secs);
        }
        for (String id : was) if (!now.contains(id)) drop(p, id);
        if (now.isEmpty()) UP.remove(p.getUUID()); else UP.put(p.getUUID(), now);
    }

    /** Is this one up on them right now? */
    public static boolean up(ServerPlayer p, String id) { return UP.getOrDefault(p.getUUID(), Set.of()).contains(id); }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        Set<String> was = UP.remove(e.getEntity().getUUID());
        if (was != null) for (String id : was) drop(e.getEntity(), id);
    }

    public static void serverReset() { UP.clear(); held = 0; ranOut = 0; }
}
