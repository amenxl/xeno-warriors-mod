package com.xenowarriors.util;

import com.xenowarriors.XenoWarriors;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds out what lags. While the server keeps up this only adds two clock reads a tick. When its ticks average over
 * 50 ms (it's falling behind), a little thread looks at what the server is doing about 40 times a second for 10 seconds,
 * and the log gets one short list: which mod code the time went to. Then it rests for 5 minutes.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class LagWatch {
    private LagWatch() {}

    private static final double SLOW_MS = 50;
    private static final long SAMPLE_MS = 10_000, REST_MS = 5 * 60_000;

    private static volatile long tickStart;
    private static volatile Thread server;
    private static volatile boolean sampling;
    private static double avg;
    private static long restUntil;
    /** (Tests) the last list written. */
    public static volatile String last = "";

    /** Average tick, ms. */
    public static double average() { return avg; }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onStart(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;
        server = Thread.currentThread();
        tickStart = System.nanoTime();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEnd(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || tickStart == 0) return;
        double ms = (System.nanoTime() - tickStart) / 1e6;
        tickStart = 0;
        avg += (Math.min(ms, 1000) - avg) * 0.02;                              // (about the last 50 ticks; one long freeze - a world loading - isn't lag)
        if (avg > SLOW_MS && !sampling && System.currentTimeMillis() > restUntil) sample(SAMPLE_MS);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) { server = null; tickStart = 0; avg = 0; restUntil = 0; }

    /** Looks at the server for so long, then logs where its time went. */
    public static void sample(long forMs) {
        Thread s = server;
        if (s == null || sampling) return;
        sampling = true;
        double was = avg;
        Thread t = new Thread(() -> {
            try { run(s, forMs, was); }
            catch (Throwable ignored) {}
            finally { sampling = false; restUntil = System.currentTimeMillis() + REST_MS; }
        }, "XW lag watch");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY + 1);
        t.start();
    }

    private static void run(Thread s, long forMs, double was) throws InterruptedException {
        Map<String, Integer> inner = new HashMap<>(), outer = new HashMap<>(), leaf = new HashMap<>();
        int busy = 0, all = 0;
        long end = System.currentTimeMillis() + forMs;
        while (System.currentTimeMillis() < end && server == s) {
            Thread.sleep(25);
            all++;
            if (tickStart == 0) continue;
            StackTraceElement[] st = s.getStackTrace();
            if (st.length == 0) continue;
            busy++;
            String in = null, out = null, top = null;
            for (StackTraceElement f : st) {
                if (top == null && !f.getClassName().startsWith("java.") && !f.getClassName().startsWith("jdk.")) top = name(f);
                if (!modded(f)) continue;
                String n = name(f);
                if (in == null) in = n;
                if (!n.startsWith("LagWatch")) out = n;
            }
            leaf.merge(top == null ? "?" : top, 1, Integer::sum);
            inner.merge(in == null ? "(the game itself)" : in, 1, Integer::sum);
            outer.merge(out == null ? "(the game itself)" : out, 1, Integer::sum);
        }
        if (busy == 0) return;
        last = String.format(java.util.Locale.ROOT, "XW lag: ticks averaged %.0f ms, the server was busy %d%% of the time.\n  in the code of: %s\n  called from:    %s\n  right then in:  %s",
                was, 100 * busy / Math.max(1, all), top(inner, busy, 10), top(outer, busy, 8), top(leaf, busy, 8));
        XenoWarriors.LOGGER.info(last);
    }

    private static String name(StackTraceElement f) {
        String c = f.getClassName();
        String pkg = c.startsWith("com.xenowarriors.") ? "XW " : "";
        return pkg + c.substring(c.lastIndexOf('.') + 1) + "." + f.getMethodName() + (f.getLineNumber() > 0 ? ":" + f.getLineNumber() : "");
    }

    private static final String[] GAME = {"java.", "javax.", "jdk.", "sun.", "net.minecraft.", "net.minecraftforge.", "com.mojang.", "com.google.", "it.unimi.", "org.", "io.netty.", "cpw.", "oshi."};

    /** A mod's code (a mixin's own method inside one of the game's classes counts too). */
    private static boolean modded(StackTraceElement f) {
        String m = f.getMethodName();
        if (m.startsWith("handler$") || m.startsWith("redirect$") || m.startsWith("modify$") || m.startsWith("wrapOperation$")) return true;
        for (String g : GAME) if (f.getClassName().startsWith(g)) return false;
        return true;
    }

    private static String top(Map<String, Integer> m, int of, int n) {
        List<Map.Entry<String, Integer>> l = new java.util.ArrayList<>(m.entrySet());
        l.sort((a, b) -> b.getValue() - a.getValue());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(n, l.size()); i++) sb.append(i == 0 ? "" : ", ").append(l.get(i).getKey()).append(' ').append(100 * l.get(i).getValue() / of).append('%');
        return sb.toString();
    }
}
