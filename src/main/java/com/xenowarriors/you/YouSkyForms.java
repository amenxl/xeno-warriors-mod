package com.xenowarriors.you;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.karma.Karma;
import com.xenowarriors.skill.SkillPool;
import com.xenowarriors.toggle.Toggles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Your own Skylander's / Angel's Lunar and Solar forms are transformations now, not slot skills: the transform key
 * (tap: your own path's form; sneak + tap: the other one, once you have it) or the Transformations wheel turns it on,
 * and it stays on until you change back - or run out of Karma. Stronger at its own time of day (Lunar at night, Solar
 * by day), checked every second, so it grows stronger as dusk or dawn comes. It still counts toward that path's
 * mastery (YouAngel), at most once a minute.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class YouSkyForms {
    private YouSkyForms() {}

    public static final String LUNAR_ID = "you_lunar", SOLAR_ID = "you_solar";
    private static final String ON = "xw_you_sky_form", HELD = "xw_you_sky_held", MASTERED_AT = "xw_you_sky_mastery_at";
    /** Karma to change, and Karma a second while it's on (both cheaper as the form levels up). */
    public static final float START = 20F, UPKEEP = 1.2F;
    /** (Tests) changes, changes back, and times it ran out of Karma. */
    public static int started, ended, ranOut;

    /** "lunar", "solar", or "" (not transformed). */
    public static String on(ServerPlayer p) { return p.getPersistentData().getString(ON); }
    public static boolean on(ServerPlayer p, boolean lunar) { return on(p).equals(lunar ? "lunar" : "solar"); }

    private static SkillPool.Entry entry(ServerPlayer p, boolean lunar) {
        if (ModCapabilities.getType(p) != CharacterType.YOU) return null;
        String id = lunar ? LUNAR_ID : SOLAR_ID;
        for (SkillPool.Entry e : SkillPool.of(p)) if (e.skill().getId().equals(id)) return e;
        return null;
    }

    /** Has this form at all (unlocked or not yet). */
    public static boolean has(ServerPlayer p, boolean lunar) { return entry(p, lunar) != null; }
    public static boolean hasAny(ServerPlayer p) { return has(p, true) || has(p, false); }

    /** Can change into it now (null), or why not. */
    public static String why(ServerPlayer p, boolean lunar) {
        SkillPool.Entry e = entry(p, lunar);
        if (e == null) return "You don't have the " + (lunar ? "Lunar" : "Solar") + " form";
        Toggles.Entry t = lunar ? Toggles.Entry.YOU_LUNAR : Toggles.Entry.YOU_SOLAR;
        if (!Toggles.enabled(p, t)) return t.title + " is turned off (Character Customization > Passives)";
        return Toggles.unavailable(p, t);
    }

    /** Your own path's form: a born Skylander's chosen one, Lunar otherwise. */
    private static boolean primaryLunar(ServerPlayer p) {
        YouSlot s = You.slot(p);
        return s == null || s.form != YouSlot.FORM_SOLAR;
    }

    /** The transform key: tap for your own path's form, sneak + tap for the other (or whichever one you have). */
    public static void key(ServerPlayer p) {
        String now = on(p);
        if (!now.isEmpty() && !p.isShiftKeyDown()) { end(p, true); return; }          // (a tap while changed: back to normal)
        boolean lunar = primaryLunar(p) != p.isShiftKeyDown();
        if (!has(p, lunar) && has(p, !lunar)) lunar = !lunar;
        toggle(p, lunar);
    }

    /** Into this form (from the other one too), or back to normal if it's the one you're in. */
    public static boolean toggle(ServerPlayer p, boolean lunar) {
        if (on(p, lunar)) { end(p, true); return true; }
        String why = why(p, lunar);
        if (why != null) { p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true); return false; }
        if (com.xenowarriors.journey.Journey.noSkills(p)) return false;
        float cost = START * costMult(p, lunar);
        if (!p.isCreative()) {
            if (Karma.get(p) < cost) { Karma.notEnough(p, cost); return false; }
            Karma.add(p, -cost);
        }
        p.getPersistentData().putString(ON, lunar ? "lunar" : "solar");
        p.getPersistentData().putInt(HELD, 0);
        started++;
        hold(p, lunar, true);
        boolean strong = strong(p, lunar);
        p.serverLevel().sendParticles(lunar ? ParticleTypes.END_ROD : ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 40, 0.6, 0.8, 0.6, 0.03);
        p.level().playSound(null, p.blockPosition(), lunar ? SoundEvents.BEACON_POWER_SELECT : SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1F, lunar ? 1.4F : 0.8F);
        p.displayClientMessage(Component.literal(strong ? (lunar ? "Lunar Form - the moon is with you." : "Solar Form - the sun is with you.")
                : (lunar ? "Lunar Form - stronger at night." : "Solar Form - stronger by day.")).withStyle(lunar ? ChatFormatting.AQUA : ChatFormatting.GOLD), true);
        mastery(p, lunar);
        Toggles.send(p);
        return true;
    }

    /** Back to normal. */
    public static void end(ServerPlayer p, boolean say) {
        String was = on(p);
        if (was.isEmpty()) return;
        p.getPersistentData().remove(ON);
        YouRaces.form(p, "", 0);
        ended++;
        if (say) p.displayClientMessage(Component.literal((was.equals("lunar") ? "Lunar" : "Solar") + " Form - back to normal").withStyle(ChatFormatting.GRAY), true);
        Toggles.send(p);
    }

    private static boolean strong(ServerPlayer p, boolean lunar) { return lunar == p.level().isNight(); }

    private static float costMult(ServerPlayer p, boolean lunar) {
        int[] v = com.xenowarriors.skill.SkillLevels.of(p, lunar ? LUNAR_ID : SOLAR_ID);
        return com.xenowarriors.skill.SkillLevels.costMult(v[0], v[1]);
    }

    /** Its power for the next couple of seconds (called once a second while it's on), and its look. */
    private static void hold(ServerPlayer p, boolean lunar, boolean first) {
        boolean strong = strong(p, lunar);
        int amp = strong ? 1 : 0;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 50, amp, true, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, amp, true, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 50, 0, true, false, true));
        if (strong) p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 50, 0, true, false, true));
        YouRaces.form(p, lunar ? "lunar" : "solar", 50);
        if (!first && p.tickCount % 40 < 20)
            p.serverLevel().sendParticles(lunar ? ParticleTypes.END_ROD : ParticleTypes.SMALL_FLAME, p.getX(), p.getY() + 1, p.getZ(), 3, 0.35, 0.6, 0.35, 0.01);
    }

    /** Path mastery: the form at its own time of day counts - once a minute at most. */
    private static void mastery(ServerPlayer p, boolean lunar) {
        if (!strong(p, lunar)) return;
        long now = p.level().getGameTime();
        if (now < p.getPersistentData().getLong(MASTERED_AT)) return;
        p.getPersistentData().putLong(MASTERED_AT, now + 60 * 20);
        YouAngel.formUsed(p, lunar);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 20 != 11) return;
        String now = on(p);
        if (now.isEmpty()) return;
        boolean lunar = now.equals("lunar");
        if (!p.isAlive() || !has(p, lunar) || com.xenowarriors.journey.Journey.noSkills(p)) { end(p, false); return; }   // (died, changed character, lost it)
        if (!p.isCreative()) {
            float cost = UPKEEP * costMult(p, lunar);
            if (Karma.get(p) < cost) {
                end(p, false);
                p.displayClientMessage(Component.literal((lunar ? "Lunar" : "Solar") + " Form - out of Karma, back to normal").withStyle(ChatFormatting.RED), true);
                ranOut++;
                return;
            }
            Karma.add(p, -cost);
        }
        hold(p, lunar, false);
        mastery(p, lunar);
        int secs = p.getPersistentData().getInt(HELD) + 1;                     // (a minute kept up counts as one use toward its next level)
        if (secs >= 60) {
            secs = 0;
            SkillPool.Entry e = entry(p, lunar);
            if (e != null) com.xenowarriors.skill.SkillLevels.used(p, e.skill());
        }
        p.getPersistentData().putInt(HELD, secs);
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) p.getPersistentData().remove(ON);
    }
}
