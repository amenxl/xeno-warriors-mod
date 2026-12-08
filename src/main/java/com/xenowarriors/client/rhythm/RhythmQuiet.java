package com.xenowarriors.client.rhythm;

import com.xenowarriors.XenoWarriors;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** During a Style of Life (Kamatsu Norio, or practising it): you hear its song and your notes - nothing else. */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RhythmQuiet {
    private RhythmQuiet() {}

    /** (Tests) sounds kept out. */
    public static int muted;

    @SubscribeEvent
    public static void onSound(PlaySoundEvent e) {
        if (e.getSound() == null || !RhythmScreen.quiet() || RhythmScreen.OURS.contains(e.getOriginalSound())) return;
        e.setSound(null);
        muted++;
    }
}
