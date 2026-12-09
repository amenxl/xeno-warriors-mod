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

    /** A song put aside while the world changes (a Room, a portal, a respawn screen): brought back once you're in. */
    static RhythmScreen parked;
    static long parkedAt;
    /** (Tests) songs brought back after a world change. */
    public static int resumed;

    @SubscribeEvent
    public static void onOpening(net.minecraftforge.client.event.ScreenEvent.Opening e) {
        if (e.getCurrentScreen() instanceof RhythmScreen s && e.getNewScreen() instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen && s.live()) {
            s.parked = true;
            parked = s;
            parkedAt = net.minecraft.Util.getMillis();
        }
    }

    @SubscribeEvent
    public static void onTick(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END || parked == null) return;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        RhythmScreen s = parked;
        boolean loading = mc.player == null || mc.level == null || mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen;
        if (loading && net.minecraft.Util.getMillis() - parkedAt < 20000) return;
        parked = null;
        if (loading || mc.screen != null) { s.parked = false; s.stopMusic(); s.forfeit(); return; }   // (too long, or something else came up - a death: it's a loss)
        s.resume();
        mc.setScreen(s);
        resumed++;
    }

    @SubscribeEvent
    public static void onSound(PlaySoundEvent e) {
        if (e.getSound() == null || !RhythmScreen.quiet() || RhythmScreen.OURS.contains(e.getOriginalSound())) return;
        e.setSound(null);
        muted++;
    }
}
