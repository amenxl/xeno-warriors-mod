package com.xenowarriors.client.mikiko;

import com.xenowarriors.XenoWarriors;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Mikiko's Dark mode on screen (mikiko/DarkMode): his skin swapped for its near-black version (each outfit's
 * "_csoul" skin), his 3D details drawn dark red-black, the C-soul face (glowing red eyes, a white grin). While he
 * transforms (2 s): orange strands spiral up round him, red swirls, and the picture glitches between him and the dark.
 * While he's in it: electricity crackles round him (red and white arcs jumping over his body).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DarkModeClient {
    private DarkModeClient() {}

    public static final ResourceLocation FACE = XenoWarriors.id("textures/entity/character/mikiko_csoul_face.png");
    public static final ResourceLocation SKIN = XenoWarriors.id("textures/entity/character/mikiko_csoul.png");
    /** The details' colour in Dark mode (multiplied in): the reds stay a dark red, everything else goes near-black. */
    public static final float R = 0.34F, G = 0.11F, B = 0.12F;

    private static final Int2IntOpenHashMap STATE = new Int2IntOpenHashMap(), BPM = new Int2IntOpenHashMap();
    private static final Int2LongOpenHashMap SINCE = new Int2LongOpenHashMap();

    public static void set(int id, int state, int bpm) {
        Minecraft mc = Minecraft.getInstance();
        int was = STATE.get(id);
        if (state == 0) { STATE.remove(id); BPM.remove(id); SINCE.remove(id); return; }
        STATE.put(id, state); BPM.put(id, bpm);
        if (state == 1 && was != 1 && mc.level != null) SINCE.put(id, mc.level.getGameTime());
    }

    public static int bpm(int id) { return BPM.get(id); }
    public static boolean transforming(int id) { return STATE.get(id) == 1; }

    /** Drawn dark right now: in Dark mode - or, while transforming, the frames the glitch flips to the dark. */
    public static boolean dark(int id) {
        int s = STATE.get(id);
        if (s == 2) return true;
        if (s != 1) return false;
        Minecraft mc = Minecraft.getInstance();
        long t = mc.level == null ? 0 : mc.level.getGameTime() - SINCE.get(id);
        if (t > 30) return true;                                                      // (the last half second: dark for good)
        long k = t * 7 + id;                                                          // (a jumpy flicker, getting darker as it goes)
        return (k % 5) < 1 + t / 10;
    }

    private static final Map<ResourceLocation, ResourceLocation> SKINS = new HashMap<>();

    /** The Dark mode version of a skin ("mikiko_s3.png" -> "mikiko_s3_csoul.png"), or his plain dark skin if there isn't one. */
    public static ResourceLocation skin(ResourceLocation normal) {
        return SKINS.computeIfAbsent(normal, n -> {
            String path = n.getPath().replace("_cel.png", ".png");
            if (!path.endsWith(".png")) return SKIN;
            ResourceLocation c = new ResourceLocation(n.getNamespace(), path.substring(0, path.length() - 4) + "_csoul.png");
            return Minecraft.getInstance().getResourceManager().getResource(c).isPresent() ? c : SKIN;
        });
    }

    private static final DustParticleOptions ORANGE = new DustParticleOptions(new Vector3f(0.95F, 0.55F, 0.15F), 0.9F),
            RED = new DustParticleOptions(new Vector3f(0.9F, 0.05F, 0.08F), 1.3F);

    /** The transformation's strands and swirls. */
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused() || STATE.isEmpty()) return;
        for (var en : STATE.int2IntEntrySet()) {
            if (en.getIntValue() == 2) { sparks(mc, en.getIntKey()); continue; }
            if (en.getIntValue() != 1) continue;
            Entity p = mc.level.getEntity(en.getIntKey());
            if (p == null) continue;
            long t = mc.level.getGameTime() - SINCE.get(en.getIntKey());
            for (int k = 0; k < 4; k++) {                                              // orange strands winding up round him
                double a = t * 0.45 + k * Math.PI / 2, h = ((t * 0.08 + k * 0.5) % 2.0);
                double r = 0.55 + 0.1 * Math.sin(t * 0.3 + k);
                mc.level.addParticle(ORANGE, p.getX() + Math.cos(a) * r, p.getY() + h, p.getZ() + Math.sin(a) * r, 0, 0.02, 0);
            }
            if (t % 2 == 0) {                                                          // red swirls opening out
                double a = t * 0.35, r = 1.0 + (t % 20) * 0.08;
                for (int k = 0; k < 3; k++)
                    mc.level.addParticle(RED, p.getX() + Math.cos(a + k * 2.1) * r, p.getY() + 1 + Math.sin(t * 0.2 + k) * 0.6, p.getZ() + Math.sin(a + k * 2.1) * r, 0, 0, 0);
            }
        }
    }

    /** (Tests) electric arcs drawn round someone in Dark mode. */
    public static int arcs;
    private static final DustParticleOptions BOLT_RED = new DustParticleOptions(new Vector3f(1F, 0.15F, 0.2F), 0.6F);

    /** In Dark mode: electricity crackling round him - short jagged arcs jumping over his body, now and then a snap. */
    private static void sparks(Minecraft mc, int id) {
        Entity p = mc.level.getEntity(id);
        if (p == null || p.isInvisible()) return;
        var r = mc.level.random;
        if (r.nextInt(3) != 0) return;
        arcs++;
        double a = r.nextDouble() * Math.PI * 2, y = 0.2 + r.nextDouble() * 1.7, rad = 0.45 + r.nextDouble() * 0.25;
        double x0 = p.getX() + Math.cos(a) * rad, z0 = p.getZ() + Math.sin(a) * rad, y0 = p.getY() + y;
        double a2 = a + (r.nextDouble() - 0.5) * 1.6, y2 = y + (r.nextDouble() - 0.5) * 0.9;
        double x1 = p.getX() + Math.cos(a2) * rad, z1 = p.getZ() + Math.sin(a2) * rad, y1 = p.getY() + y2;
        int n = 6;
        for (int k = 0; k <= n; k++) {                                                // a zig-zag between two points on his body
            double t = k / (double) n, j = k == 0 || k == n ? 0 : 0.12;
            double x = x0 + (x1 - x0) * t + (r.nextDouble() - 0.5) * j, yy = y0 + (y1 - y0) * t + (r.nextDouble() - 0.5) * j, z = z0 + (z1 - z0) * t + (r.nextDouble() - 0.5) * j;
            mc.level.addParticle(k % 2 == 0 ? net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK : BOLT_RED, x, yy, z, 0, 0, 0);
        }
        if (r.nextInt(12) == 0) mc.level.playLocalSound(p.getX(), p.getY() + 1, p.getZ(), net.minecraft.sounds.SoundEvents.REDSTONE_TORCH_BURNOUT, net.minecraft.sounds.SoundSource.PLAYERS, 0.25F, 1.8F + r.nextFloat() * 0.2F, false);
    }

    /** (Tests) */
    public static boolean activeForTest(int id) { return STATE.get(id) == 2; }
}
