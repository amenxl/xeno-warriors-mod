package com.xenowarriors.client.compat;

import com.xenowarriors.XenoWarriors;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * DragonMineZ's attack sounds, quieter (the user: "reduce the volume of Dragon Ball attack sounds"): its ki blasts,
 * beams and their charging, its punches, weapon swings, blocks, dodges and the like play at {@link #VOLUME} of their
 * volume. Its music, menus, transformations and voices are left as they are.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DmzQuieter {
    private DmzQuieter() {}

    public static final float VOLUME = 0.4F;
    /** (Tests) sounds made quieter. */
    public static int quieted;

    /** One of DragonMineZ's attack sounds. */
    public static boolean attack(ResourceLocation id) {
        if (id == null || !id.getNamespace().equals("dragonminez")) return false;
        String p = id.getPath();
        return p.startsWith("ki_") || p.startsWith("kiblast") || p.equals("laserbeam") || p.startsWith("punch") || p.startsWith("critic_punch")
                || p.equals("fist_punch") || p.equals("dragon_fist") || p.equals("oozaru_fist") || p.equals("knockback_character")
                || p.endsWith("_slash") || p.endsWith("_slam") || p.endsWith("_stab") || p.endsWith("_swing") || p.contains("_slash_") || p.equals("staff_spin")
                || p.startsWith("block") || p.equals("unblock") || p.equals("parry") || p.startsWith("evasion") || p.equals("zanzoken");
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onSound(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (s == null || s instanceof Quiet || !attack(s.getLocation())) return;
        e.setSound(s instanceof TickableSoundInstance t ? new QuietTickable(t) : new Quiet(s));
        quieted++;
    }

    /** The same sound, at {@link #VOLUME}. */
    static class Quiet implements SoundInstance {
        final SoundInstance s;
        Quiet(SoundInstance s) { this.s = s; }
        @Override public ResourceLocation getLocation() { return s.getLocation(); }
        @Override public WeighedSoundEvents resolve(SoundManager m) { return s.resolve(m); }
        @Override public Sound getSound() { return s.getSound(); }
        @Override public SoundSource getSource() { return s.getSource(); }
        @Override public boolean isLooping() { return s.isLooping(); }
        @Override public boolean isRelative() { return s.isRelative(); }
        @Override public int getDelay() { return s.getDelay(); }
        @Override public float getVolume() { return s.getVolume() * VOLUME; }
        @Override public float getPitch() { return s.getPitch(); }
        @Override public double getX() { return s.getX(); }
        @Override public double getY() { return s.getY(); }
        @Override public double getZ() { return s.getZ(); }
        @Override public Attenuation getAttenuation() { return s.getAttenuation(); }
        @Override public boolean canStartSilent() { return s.canStartSilent(); }
        @Override public boolean canPlaySound() { return s.canPlaySound(); }
    }

    /** A sound that follows something (a charging beam): it keeps ticking. */
    static final class QuietTickable extends Quiet implements TickableSoundInstance {
        QuietTickable(TickableSoundInstance s) { super(s); }
        @Override public boolean isStopped() { return ((TickableSoundInstance) s).isStopped(); }
        @Override public void tick() { ((TickableSoundInstance) s).tick(); }
    }
}
