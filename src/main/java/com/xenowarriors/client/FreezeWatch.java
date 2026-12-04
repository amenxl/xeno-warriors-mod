package com.xenowarriors.client;

import com.xenowarriors.XenoWarriors;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * If the game window freezes (no frame for {@link #STALL_MS}), writes what the game was doing at that moment to the
 * log (latest.log, "[Xeno Warriors] freeze"), twice, a few seconds apart - so a freeze can be tracked down even when it
 * never turns into a crash report. Costs nothing while the game runs normally.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, value = Dist.CLIENT)
public final class FreezeWatch {
    private FreezeWatch() {}

    public static final long STALL_MS = 8000, AGAIN_MS = 6000;
    private static volatile long lastFrame = System.currentTimeMillis();
    private static volatile Thread render;
    private static Thread watcher;

    @SubscribeEvent
    public static void onRender(TickEvent.RenderTickEvent e) {
        lastFrame = System.currentTimeMillis();
        if (render == null) { render = Thread.currentThread(); start(); }
    }

    private static synchronized void start() {
        if (watcher != null) return;
        watcher = new Thread(() -> {
            int dumped = 0;
            while (true) {
                try { Thread.sleep(1000); } catch (InterruptedException ex) { return; }
                long stall = System.currentTimeMillis() - lastFrame;
                if (stall < STALL_MS) { dumped = 0; continue; }
                if (dumped >= 2 || stall < STALL_MS + dumped * AGAIN_MS) continue;
                dumped++;
                Thread r = render;
                StringBuilder b = new StringBuilder("[Xeno Warriors] freeze: no frame for " + stall / 1000 + " s - the game was doing:\n");
                if (r != null) for (StackTraceElement el : r.getStackTrace()) b.append("    at ").append(el).append('\n');
                for (var t : Thread.getAllStackTraces().entrySet()) {
                    String n = t.getKey().getName();
                    if (!n.equals("Server thread")) continue;
                    b.append("  Server thread:\n");
                    int k = 0;
                    for (StackTraceElement el : t.getValue()) { if (k++ > 40) break; b.append("    at ").append(el).append('\n'); }
                }
                XenoWarriors.LOGGER.warn(b.toString());
            }
        }, "Xeno Warriors freeze watch");
        watcher.setDaemon(true);
        watcher.setPriority(Thread.MIN_PRIORITY);
        watcher.start();
    }
}
