package com.xenowarriors.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.ka.Element;
import com.xenowarriors.network.ElementFxPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

import static com.xenowarriors.network.ElementFxPacket.*;

/**
 * The elements drawn as solid, glowing 3D shapes (like the Xeno Blast, {@link KiFx}) instead of clouds of dust: meteors,
 * blasts, rings, columns, a dome, a dragon, an aura, slashes, beams, magic circles. Each element has its own colours (a
 * hot core, a body, a glow - black hearts for shadow, void and the like) and its own bits flying off it: flames, ice
 * shards, stone blocks, lightning arcs, droplets, stars. Made characters' skills and everyone's ultimates use it.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ElementFx {
    private ElementFx() {}

    private static final int STAR = 0, SHARD = 1, CUBE = 2, ARC = 3, TONGUE = 4, DROP = 5;
    private static final int MAX = 90;

    /** core, body, glow; dark: the core is black (drawn over the light); bit: what flies off it. */
    private record Look(int core, int body, int glow, boolean dark, int bit) {}

    private static Look look(int el, int color) {
        if (el >= 0 && el < Element.values().length) switch (Element.values()[el]) {
            case FIRE: return new Look(0xFFF3C0, 0xFF8A20, 0xFF3208, false, TONGUE);
            case WATER: return new Look(0xE8F8FF, 0x3AA0FF, 0x1050E0, false, DROP);
            case EARTH: return new Look(0xFFE0A0, 0xB0803C, 0x7A4A14, false, CUBE);
            case ICE: return new Look(0xFFFFFF, 0xA0E8FF, 0x3AA8F0, false, SHARD);
            case LIGHTNING: return new Look(0xFFFFFF, 0xFFF060, 0xFFB000, false, ARC);
            case WIND: return new Look(0xFFFFFF, 0xB8FFE0, 0x40D0A0, false, STAR);
            case SOUND: return new Look(0xFFE8FF, 0xE070FF, 0x9020E0, false, STAR);
            case LIGHT: return new Look(0xFFFFFF, 0xFFF6B0, 0xFFD040, false, STAR);
            case CRYSTAL: return new Look(0xFFFFFF, 0x90D8FF, 0x7070FF, false, SHARD);
            case CLOUD: return new Look(0xFFFFFF, 0xE0E8FF, 0x90A8D8, false, DROP);
            case PLANT: return new Look(0xE8FFC0, 0x60D850, 0x189030, false, SHARD);
            case METAL: return new Look(0xFFFFFF, 0xC0C8D8, 0x6878A0, false, CUBE);
            case SMOKE: return new Look(0x141418, 0x8A8A98, 0x585868, true, DROP);
            case SHADOW: return new Look(0x08020E, 0x7A30C0, 0x40106A, true, TONGUE);
            case CORRUPTION: return new Look(0x10001A, 0xB850FF, 0x7010C0, true, TONGUE);
            case POISON: return new Look(0xF0FFC0, 0x90E830, 0x4A9010, false, DROP);
            case VOID: return new Look(0x000000, 0x9040FF, 0x3010A0, true, STAR);
            case GRAVITY: return new Look(0x0C0014, 0xA858FF, 0x6A1FD0, true, CUBE);
            case MOON: return new Look(0xFFFFFF, 0xD8E0FF, 0x7088E0, false, STAR);
        }
        int r = (color >> 16) & 255, g = (color >> 8) & 255, b = color & 255, max = Math.max(1, Math.max(r, Math.max(g, b)));
        float k = Math.max(1F, 210F / max);                                      // (a dark colour, brighter: light can't be dark)
        int body = rgb(r * k, g * k, b * k);
        return new Look(max < 70 ? 0x060308 : mix(body, 0xFFFFFF, 0.8F), body, mix(body, 0x000000, 0.35F), max < 70, STAR);
    }

    private static int rgb(float r, float g, float b) { return Math.min(255, Math.round(r)) << 16 | Math.min(255, Math.round(g)) << 8 | Math.min(255, Math.round(b)); }
    private static int mix(int a, int b, float t) {
        return rgb(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t, ((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t, (a & 255) * (1 - t) + (b & 255) * t);
    }

    private static final class Fx {
        final ElementFxPacket m; final long start; final Look look; final int seed;
        /** (the Dragon) where its head has been, newest first; where it set off for this one from. */
        final List<Vec3> trail = new ArrayList<>(); Vec3 from;
        Fx(ElementFxPacket m, long start) { this.m = m; this.start = start; look = look(m.element(), m.color()); seed = m.a().hashCode(); from = m.a(); }
    }
    private static final List<Fx> LIVE = com.xenowarriors.client.ClientReset.trackAll(new ArrayList<>());
    private static boolean warned;
    /** (Tests) shapes received, and drawn without a problem. */
    public static int got, drawn;

    public static void receive(ElementFxPacket m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        got++;
        if (LIVE.size() >= MAX) LIVE.remove(0);
        LIVE.add(new Fx(m, mc.level.getGameTime()));
    }

    /** One made here, on this client only (an ultimate's show). */
    public static void local(int kind, int color, Entity e, Vec3 a, Vec3 b, float size, int life) {
        receive(new ElementFxPacket(kind, -1, color, e == null ? -1 : e.getId(), a, b, size, life, new int[0]));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || LIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { LIVE.clear(); return; }
        if (mc.isPaused()) return;
        long now = mc.level.getGameTime();
        LIVE.removeIf(f -> now - f.start > f.m.life() + 1 || now < f.start - 20);
        for (Fx f : LIVE) if (f.m.kind() == DRAGON) dragonTick(mc, f, (int) (now - f.start));
    }

    /** The Dragon's head, one tick on: 6 ticks to each of its targets, weaving (as the server moves it), then coiling. */
    private static void dragonTick(Minecraft mc, Fx f, int age) {
        int[] ids = f.m.ids();
        if (ids.length == 0) return;
        int passes = 5, pass = age / 7, step = age % 7;
        Vec3 head;
        if (pass >= passes) {
            double a = age * 0.9;
            head = f.from.add(Math.cos(a) * 1.4, 0.3 + (age - passes * 7) * 0.12, Math.sin(a) * 1.4);
        } else {
            Entity t = mc.level.getEntity(ids[pass % ids.length]);
            Vec3 to = t == null ? f.from : t.position().add(0, t.getBbHeight() * 0.6, 0);
            Vec3 d = to.subtract(f.from);
            Vec3 side = d.lengthSqr() < 0.01 ? Vec3.ZERO : d.cross(new Vec3(0, 1, 0)).normalize();
            double k = step / 6.0;
            head = f.from.add(d.scale(k)).add(side.scale(Math.sin(step * 1.05) * 1.6)).add(0, Math.sin(k * Math.PI) * 1.6, 0);
            if (step == 6) f.from = to;
        }
        f.trail.add(0, head);
        while (f.trail.size() > 24) f.trail.remove(f.trail.size() - 1);
    }

    // ------------------------------------------------------------------ drawing

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || LIVE.isEmpty()) return;   // (not after the weather: what's more than a few blocks off is lost there)
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float pt = event.getPartialTick();
        long time = mc.level.getGameTime();
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        Matrix4f m = pose.last().pose();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
        for (int pass = 0; pass < 3; pass++) {                                    // its colour laid on, the light (added) over that, then what's solid or dark on top
            if (pass != 1) RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            else RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            BufferBuilder bb = Tesselator.getInstance().getBuilder();
            bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Pen p = new Pen(bb, m, cam, time % 24000 + pt, pass);
            for (Fx f : LIVE) {
                float age = time - f.start + pt;
                if (age < 0 || age > f.m.life()) continue;
                try { draw(p, mc, f, age, pt); drawn++; }
                catch (RuntimeException ex) { if (!warned) { warned = true; XenoWarriors.LOGGER.error("ElementFx {} failed", f.m.kind(), ex); } }
            }
            BufferUploader.drawWithShader(bb.end());
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        pose.popPose();
    }

    private static float out(float k) { k = Mth.clamp(k, 0F, 1F); return 1F - (1F - k) * (1F - k) * (1F - k); }
    private static float rnd(int seed, int i) { int h = seed * 31 + i * 0x9E3779B9; h ^= h >>> 15; h *= 0x85EBCA6B; h ^= h >>> 13; return (h & 0xFFFF) / 65535F; }

    private static void draw(Pen p, Minecraft mc, Fx f, float age, float pt) {
        ElementFxPacket m = f.m;
        Look k = f.look;
        float life = Math.max(1, m.life()), t = age / life, size = m.size(), now = p.now;
        Entity who = m.entity() < 0 ? null : mc.level.getEntity(m.entity());
        Vec3 at = who != null ? who.getPosition(pt) : m.a();
        switch (m.kind()) {
            case METEOR -> {                                                       // a burning ball down its slant, a long tail behind it
                Vec3 d = m.b().subtract(m.a());
                Vec3 c = m.a().add(d.scale(t * t * 0.4 + t * 0.6)), back = d.normalize().scale(-1);
                p.ball(c, size, k, 1F);
                if (!p.glow) { p.rock(c, size * 0.8F, k.dark ? 0x0A0610 : mix(k.glow, 0x201008, 0.55F), f.seed, now * 0.25F); }
                else {
                    p.tube(c.add(back.scale(size * 7)), c, 0.02F, size * 1.25F, k.glow, 0.45F, 14, 0.12F);
                    p.tube(c.add(back.scale(size * 4.5)), c, 0.02F, size * 0.9F, k.body, 0.6F, 12, 0.1F);
                    p.tube(c.add(back.scale(size * 2.5)), c, 0.02F, size * 0.55F, k.core, k.dark ? 0F : 0.8F, 10, 0.05F);
                }
                for (int i = 0; i < 7; i++) {                                      // bits torn off it
                    float ph = (now * 0.09F + rnd(f.seed, i)) % 1F;
                    double a = rnd(f.seed, i + 20) * Math.PI * 2;
                    Vec3 o = new Vec3(Math.cos(a), Math.sin(a) * 0.6, Math.sin(a + 1)).scale(size * (0.6 + ph));
                    p.bit(k, c.add(back.scale(size * ph * 6)).add(o), size * 0.28F * (1 - ph), 1 - ph, i, back);
                }
                // where it'll land
                p.flatRing(m.b().add(0, 0.12, 0), size * 2.2F * (1.6F - 0.6F * t), 0.09F, k.body, 0.25F + 0.5F * t);
            }
            case BLAST -> {                                                        // a sphere blown outward, a ring racing over the ground, bits thrown up
                float o = out(t), fade = 1 - t;
                Vec3 c = m.a().add(0, size * 0.15, 0);
                p.ball(c, size * (0.25F + 0.6F * o), k, fade * fade);
                p.wall(m.a(), size * (0.3F + 1.1F * o), size * 0.35F * fade, k.body, k.glow, 0.7F * fade);
                p.flatRing(m.a().add(0, 0.1, 0), size * (0.3F + 1.35F * o), size * 0.1F * fade, k.core == 0 || k.dark ? k.body : k.core, 0.8F * fade);
                if (t < 0.45F) { float q = 1 - t / 0.45F; p.tube(m.a(), m.a().add(0, size * (1.5 + 2.5 * o), 0), size * 0.4F * q, size * 0.12F * q, k.body, 0.55F * q, 12, 0.1F); }
                for (int i = 0; i < 16; i++) {
                    double a = i * Math.PI / 8 + rnd(f.seed, i) * 0.4, sp = size * (0.7 + rnd(f.seed, i + 40) * 0.8);
                    float up = 0.6F + rnd(f.seed, i + 80);
                    Vec3 v = new Vec3(Math.cos(a) * sp * o, size * (up * 2.2 * t - 2.6 * t * t), Math.sin(a) * sp * o);
                    p.bit(k, m.a().add(v), size * 0.13F * (1.2F - t), fade, i, v);
                }
            }
            case NOVA -> {                                                         // a crown of the element racing out over the ground
                float o = out(t), fade = 1 - t * t, r = size * (0.12F + 0.95F * o);
                p.wall(m.a(), r, 1.7F * fade, k.body, k.glow, 0.75F * fade);
                p.wall(m.a(), r * 0.86F, 0.9F * fade, k.core, k.body, (k.dark ? 0.2F : 0.55F) * fade);
                p.flatRing(m.a().add(0, 0.08, 0), r, 0.35F * fade, k.dark ? k.body : k.core, 0.85F * fade);
                p.flatRing(m.a().add(0, 0.06, 0), r * 0.6F, 0.12F, k.glow, 0.5F * fade);
                if (t < 0.5F) p.ball(m.a().add(0, 1, 0), 1.1F * (1 - t * 2), k, 1 - t * 2);
                int n = Math.round(10 + size * 1.6F);
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / n + rnd(f.seed, i) * 0.2;
                    Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
                    p.bit(k, m.a().add(dir.scale(r)).add(0, 0.5 + rnd(f.seed, i + 30) * 1.2 * o, 0), 0.4F * fade, fade, i, dir.add(0, 1.2, 0));
                }
            }
            case ERUPT -> {                                                        // a magic circle for 15 ticks, then the column
                float wait = 15F;
                if (age < wait) { p.circle(m.a(), size * out(age / 6F), k, 0.5F + 0.5F * age / wait, now * 0.05F); return; }
                float q = (age - wait) / Math.max(1F, life - wait), fade = 1 - q * q, h = 9F * out(q * 2.2F), w = size * 0.55F * (1 - 0.6F * q);
                p.circle(m.a(), size, k, fade, now * 0.05F);
                p.column(m.a(), h, w, k, fade);
                for (int i = 0; i < 14; i++) {                                     // bits spiralling up it
                    float ph = (q * 1.4F + rnd(f.seed, i)) % 1F;
                    double a = i * 2.4 + now * 0.35;
                    p.bit(k, m.a().add(Math.cos(a) * (w + 0.5), ph * h, Math.sin(a) * (w + 0.5)), 0.34F * fade, fade, i, new Vec3(0, 1, 0));
                }
                p.wall(m.a(), size * (0.6F + q), 0.8F * fade, k.body, k.glow, 0.6F * fade);
            }
            case PILLAR -> {
                float fade = 1 - t * t, h = 8F * out(t * 2.5F);
                p.column(m.a(), h, size * (1 - 0.7F * t), k, fade);
                p.flatRing(m.a().add(0, 0.1, 0), size * (1 + 2 * out(t)), 0.15F, k.body, fade);
                for (int i = 0; i < 6; i++) p.bit(k, m.a().add(Math.cos(i * 1.05) * size * (1 + t * 2), h * rnd(f.seed, i), Math.sin(i * 1.05) * size * (1 + t * 2)), 0.3F * fade, fade, i, new Vec3(0, 1, 0));
            }
            case DOME -> {                                                         // the prison: a dome with ribs and bands of light, closing in at the end, then crushed
                float close = life - 32, R = size * out(age / 7F) * (age < close - 30 ? 1F : age < close ? 1F - (age - close + 30) / 30F * 0.5F : Math.max(0.02F, 0.5F * (1 - (age - close) / 4F)));
                if (age > close + 4) return;                                       // (the blast is the server's own)
                float a = Math.min(1F, age / 5F);
                p.dome(at, R, k.body, 0.13F * a, now);
                p.dome(at, R * 0.985F, k.glow, 0.16F * a, now + 9);
                if (k.dark) { p.solid = true; p.dome(at, R * 0.97F, k.core, 0.35F * a, now); p.solid = false; }
                for (int i = 0; i < 8; i++) p.rib(at, R, i * Math.PI / 4 + now * 0.012, 0.05F + 0.02F * Mth.sin(now * 0.3F + i), k.dark ? k.body : k.core, 0.8F * a);
                for (int i = 0; i < 4; i++) { float ph = (now * 0.02F + i * 0.25F) % 1F; p.flatRing(at.add(0, R * Mth.sin(ph * Mth.HALF_PI), 0), R * Mth.cos(ph * Mth.HALF_PI), 0.07F, k.body, 0.75F * a * (1 - ph * 0.5F)); }
                p.circle(at, R, k, 0.8F * a, now * 0.03F);
                for (int i = 0; i < 10; i++) { double q = i * 0.628 - now * 0.06; float ph = (now * 0.015F + rnd(f.seed, i)) % 1F; p.bit(k, at.add(Math.cos(q) * R * 0.75 * (1 - ph), 0.3 + ph * R * 0.8, Math.sin(q) * R * 0.75 * (1 - ph)), 0.28F, a * (1 - ph), i, new Vec3(0, 1, 0)); }
            }
            case DRAGON -> dragon(p, f, age, pt, k);
            case AVATAR -> {                                                       // wrapped in it: flames of it streaming up round the body, two bands circling
                if (who == null) return;
                float a = Math.min(1F, Math.min(age / 6F, (life - age) / 10F));
                boolean mine = who == mc.player && mc.options.getCameraType().isFirstPerson();
                float h = who.getBbHeight();
                if (!mine) {
                    p.egg(at.add(0, h * 0.52, 0), 0.75F * size, h * 0.72F * size, k.glow, 0.045F * a, 0.12F);
                    p.egg(at.add(0, h * 0.5, 0), 0.6F * size, h * 0.62F * size, k.body, 0.04F * a, 0.1F);
                    for (int i = 0; i < 14; i++) {
                        float ph = (now * 0.05F + rnd(f.seed, i)) % 1F;
                        double q = i * 0.45 + now * 0.07;
                        Vec3 b = at.add(Math.cos(q) * 0.62 * size, ph * h * 0.9, Math.sin(q) * 0.62 * size);
                        p.tongue(b, new Vec3(0, 1, 0), 0.13F * size, 0.85F * size * (1 - ph * 0.5F), k.body, k.glow, 0.7F * a * (1 - ph));
                    }
                    for (int i = 0; i < 2; i++) p.band(at.add(0, h * (0.35 + 0.35 * i) + Mth.sin(now * 0.12F + i * 2) * 0.15, 0), 0.95F * size, i == 0 ? 1.1 : -1.1, now * (i == 0 ? 0.22F : -0.17F), k.dark ? k.body : mix(k.core, k.body, 0.5F), 0.7F * a);
                }
                for (int i = 0; i < 5; i++) { double q = i * 1.257 + now * 0.11; p.bit(k, at.add(Math.cos(q) * 1.25 * size, h * 0.5 + Math.sin(now * 0.1 + i) * 0.4, Math.sin(q) * 1.25 * size), 0.2F * size, a, i, new Vec3(0, 1, 0)); }
                p.circle(at, 1.3F * size, k, 0.55F * a, now * 0.06F);
            }
            case GATHER -> {                                                       // all of it drawn into a ball over their head that grows and grows
                Vec3 c = at.add(0, (who == null ? 1.8 : who.getBbHeight()) + 0.7 + size * t, 0);
                float r = size * (0.12F + 0.88F * t) * (1F + 0.05F * Mth.sin(now * 1.7F));
                p.ball(c, r, k, Math.min(1F, age / 5F));
                for (int i = 0; i < 14; i++) {
                    float ph = (now * 0.045F + rnd(f.seed, i)) % 1F;
                    double a = rnd(f.seed, i + 9) * 6.28 + now * 0.03, b = (rnd(f.seed, i + 19) - 0.35) * 1.9;
                    Vec3 dir = new Vec3(Math.cos(a) * Math.cos(b), Math.sin(b), Math.sin(a) * Math.cos(b));
                    double far = r + (1 - ph) * (3 + size * 2.4);
                    p.tube(c.add(dir.scale(far + 1.2)), c.add(dir.scale(far)), 0.01F, 0.07F, k.body, 0.75F * ph, 5, 0);
                    if (i % 2 == 0) p.bit(k, c.add(dir.scale(far)), 0.22F, ph, i, dir);
                }
                for (int i = 0; i < 2; i++) p.band(c, r * 1.45F, 0.5 - i, now * (0.12F - 0.24F * i), k.dark ? k.body : k.core, 0.7F);
                p.circle(at, 1.5F + 2.5F * t, k, 0.8F, now * 0.05F);
            }
            case SLASH -> {                                                        // a crescent sweeping across (a: its middle, b: which way it faces, its y the tilt)
                Vec3 fwd = new Vec3(m.b().x, 0, m.b().z);
                if (fwd.lengthSqr() < 1e-4) fwd = new Vec3(0, 0, 1);
                fwd = fwd.normalize();
                float head = -1.5F + 3.4F * out(t * 1.5F), fade = 1 - t * t;
                p.crescent(m.a(), fwd, (float) m.b().y, size, head, 2.1F, size * 0.32F, k.glow, 0.5F * fade);
                p.crescent(m.a(), fwd, (float) m.b().y, size, head, 1.8F, size * 0.2F, k.body, 0.75F * fade);
                p.solid = k.dark; p.crescent(m.a(), fwd, (float) m.b().y, size * 1.01F, head, 1.5F, size * 0.07F, k.core, 0.95F * fade); p.solid = false;
                Vec3 side = new Vec3(-fwd.z, 0, fwd.x);
                for (int i = 0; i < 5; i++) { double q = head - i * 0.22; Vec3 o = fwd.scale(Math.cos(q)).add(side.scale(Math.sin(q))).add(0, Math.sin(q) * m.b().y, 0).scale(size * (1 + 0.25 * rnd(f.seed, i) + t * 0.4)); p.bit(k, m.a().add(o), size * 0.07F * fade, fade, i, o); }
            }
            case BEAM -> {                                                         // from a, along b, out to its end
                float grow = Mth.clamp(age / 5F, 0F, 1F), fade = Math.min(1F, (life - age) / 6F), w = size * (1 + 0.07F * Mth.sin(now * 2.1F)) * fade;
                Vec3 a = m.a(), b = m.b();
                if (who != null) {                                                 // (out of someone's hands: it turns with them, and stops at a wall)
                    Vec3 lk = Vec3.directionFromRotation(who.getViewXRot(pt), who.getViewYRot(pt));
                    a = at.add(0, who.getEyeHeight() - 0.35, 0).add(lk.scale(0.9 + size * 0.5));
                    b = lk.scale(m.b().length());
                    var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(a, a.add(b), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, who));
                    if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) b = hit.getLocation().subtract(a);
                    if (b.lengthSqr() < 0.04) return;
                }
                Vec3 e = a.add(b.scale(grow)), d = b.normalize();
                p.beam(a, e, w * 0.6F, w, k, fade);
                p.ball(a, w * 1.05F, k, fade);
                p.ball(e, w * 1.7F, k, fade);
                for (int i = 0; i < 5; i++) { float ph = (now * 0.07F + i * 0.2F) % 1F; p.ring(a.lerp(e, ph), d, w * (1.4F + ph), w * 0.14F, k.body, 0.5F * fade * (1 - ph)); }
                for (int i = 0; i < 12; i++) { float ph = (now * 0.05F + rnd(f.seed, i)) % 1F; double q = i * 1.7 + now * 0.3; p.bit(k, a.lerp(e, ph).add(Math.cos(q) * w * 1.3, Math.sin(q) * w * 1.3, Math.sin(q + 1) * w), w * 0.25F, fade * 0.9F, i, d); }
            }
            case CIRCLE -> p.circle(at, size * out(age / 8F), k, Math.min(1F, (life - age) / 8F), now * 0.05F);
            case SPIKES -> {                                                       // a line of it bursting out of the ground, from a along b
                int n = Math.max(3, Math.round((float) m.b().length() / 1.3F));
                Vec3 d = m.b().normalize(), side = new Vec3(-d.z, 0, d.x);
                for (int i = 0; i < n; i++) {
                    float q = (age - i * 0.9F) / 14F;
                    if (q <= 0 || q > 1) continue;
                    float up = q < 0.25F ? out(q * 4) : 1 - (q - 0.25F) / 0.75F * (q - 0.25F) / 0.75F;
                    for (int j = -1; j <= 1; j++) {
                        Vec3 b = m.a().add(d.scale((i + 0.5) * 1.3)).add(side.scale(j * size * 0.45));
                        Vec3 lean = new Vec3(side.x * j * 0.35 + d.x * 0.25, 1, side.z * j * 0.35 + d.z * 0.25).normalize();
                        p.spike(b, lean, size * 0.22F, size * (j == 0 ? 1.5F : 0.95F) * up, k, Math.min(1F, up * 1.5F));
                    }
                }
            }
            default -> {}
        }
    }

    private static void dragon(Pen p, Fx f, float age, float pt, Look k) {
        List<Vec3> tr = f.trail;
        int n = tr.size();
        if (n < 2) return;
        float a = Math.min(1F, Math.min(age / 4F, (f.m.life() - age) / 5F)), size = f.m.size();
        Vec3[] q = new Vec3[n];
        for (int i = 0; i < n; i++) q[i] = i == 0 ? tr.get(1).lerp(tr.get(0), pt) : i == n - 1 ? tr.get(i) : tr.get(i + 1).lerp(tr.get(i), pt);
        for (int i = n - 1; i > 0; i--) {                                          // the body, thinning to the tail
            float r0 = size * 0.5F * (1 - i / (float) n), r1 = size * 0.5F * (1 - (i - 1) / (float) n);
            p.beam(q[i], q[i - 1], r0, r1, k, a);
            if (i % 2 == 0 && i < n - 3) {                                          // fins along its back
                Vec3 d = q[i - 1].subtract(q[i]);
                if (d.lengthSqr() > 1e-4) p.tongue(q[i].add(0, r0 * 0.7, 0), d.normalize().scale(-0.6).add(0, 1, 0).normalize(), r0 * 0.45F, r0 * 2F, k.dark ? k.body : k.core, k.body, 0.8F * a);
            }
            if (i % 5 == 0) p.bit(k, q[i].add(Math.cos(i + age * 0.3) * r1 * 2, Math.sin(i + age * 0.3) * r1 * 2, Math.sin(i * 2) * r1), size * 0.22F, a, i, new Vec3(0, 1, 0));
        }
        Vec3 d = q[0].subtract(q[1]);
        if (d.lengthSqr() < 1e-4) d = new Vec3(0, 0, 1);
        d = d.normalize();
        Vec3 side = d.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(d).normalize();
        Vec3 h = q[0];
        p.ball(h, size * 0.62F, k, a);
        p.spike(h.add(up.scale(size * 0.08)), d, size * 0.42F, size * 1.25F, k, a);  // the snout, and the jaw under it, open
        p.spike(h.subtract(up.scale(size * 0.22)), d.subtract(up.scale(0.45)).normalize(), size * 0.28F, size * 0.95F, k, a);
        for (int s = -1; s <= 1; s += 2) {                                         // horns, whiskers and eyes
            p.spike(h.add(side.scale(s * size * 0.3)).add(up.scale(size * 0.35)), d.scale(-0.8).add(up.scale(0.75)).add(side.scale(s * 0.3)).normalize(), size * 0.13F, size * 1.1F, k, a);
            if (p.glow) p.tube(h.add(d.scale(size * 0.8)).add(side.scale(s * size * 0.2)), h.subtract(d.scale(size * 1.2)).add(side.scale(s * size * (1 + 0.2 * Math.sin(p.now * 0.4)))), 0.05F, 0.01F, k.core == 0 || k.dark ? k.body : k.core, 0.8F * a, 5, 0);
            p.eye(h.add(d.scale(size * 0.5)).add(side.scale(s * size * 0.3)).add(up.scale(size * 0.25)), size * 0.11F, a);
        }
    }

    // ------------------------------------------------------------------ the shapes

    /** Draws into the buffer, positions taken from the camera (big coordinates would jitter). */
    private static final class Pen {
        final BufferBuilder bb; final Matrix4f m; final Vec3 cam; final float now; final boolean glow; final int pass;
        /** Set while something solid (rock, spikes, black hearts) is drawn: only the last pass takes it, and only it. */
        boolean solid;
        Pen(BufferBuilder bb, Matrix4f m, Vec3 cam, float now, int pass) { this.bb = bb; this.m = m; this.cam = cam; this.now = now; this.pass = pass; this.glow = pass == 1; }

        void v(double x, double y, double z, int rgb, float a) {
            if (solid ? pass != 2 : pass == 2) return;
            float dx = (float) (x - cam.x), dy = (float) (y - cam.y), dz = (float) (z - cam.z), near = dx * dx + dy * dy + dz * dz;
            if (near < 12.25F) a *= Math.max(0.12F, Mth.sqrt(near) / 3.5F);           // (right in front of the camera: thinner, so it never fills the screen)
            bb.vertex(m, dx, dy, dz).color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, Math.round(Mth.clamp(a, 0F, 1F) * 255)).endVertex();
        }
        void v(Vec3 q, int rgb, float a) { v(q.x, q.y, q.z, rgb, a); }
        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb, float al) { v(a, rgb, al); v(b, rgb, al); v(c, rgb, al); v(d, rgb, al); }

        /** A ball in layers: a white-hot (or black) heart, its body, its glow. */
        void ball(Vec3 c, float r, Look k, float a) {
            if (a <= 0.01F || r <= 0.01F) return;
            if (r > 1.5F) a *= Math.max(0.45F, (float) Math.sqrt(1.5F / r));          // (a big one is seen through: its layers would add up to plain white)
            if (c.distanceToSqr(cam) < r * r * 2.1) a *= 0.18F;                        // (the camera's inside it)
            if (!glow) {                                                           // (its colour laid on as well: light alone washes out by day)
                egg(c, r * 0.95F, r * 0.95F, k.body, 0.42F * a, 0.08F);
                if (k.dark) { solid = true; egg(c, r * 0.66F, r * 0.66F, k.core, 0.96F * a, 0.05F); solid = false; }
                return;
            }
            if (!k.dark) egg(c, r * 0.5F, r * 0.5F, k.core, 0.6F * a, 0F);
            egg(c, r * 0.82F, r * 0.82F, k.body, (k.dark ? 0.4F : 0.32F) * a, 0.07F);
            egg(c, r, r, k.glow, 0.26F * a, 0.11F);
            if (r < 3F) egg(c, r * 1.35F, r * 1.35F, k.glow, 0.08F * a, 0.12F);
        }

        void egg(Vec3 c, float r, float ry, int rgb, float a, float wob) {
            int lat = r < 0.4F ? 5 : r > 4F ? 16 : 9, lon = r < 0.4F ? 8 : r > 4F ? 32 : 16;
            if (r > 4F) wob *= 0.4F;
            for (int i = 0; i < lat; i++) for (int j = 0; j < lon; j++) {
                double t0 = Math.PI * i / lat - Math.PI / 2, t1 = Math.PI * (i + 1) / lat - Math.PI / 2, p0 = Math.PI * 2 * j / lon, p1 = Math.PI * 2 * (j + 1) / lon;
                sv(c, r, ry, t0, p0, wob, rgb, a); sv(c, r, ry, t0, p1, wob, rgb, a); sv(c, r, ry, t1, p1, wob, rgb, a); sv(c, r, ry, t1, p0, wob, rgb, a);
            }
        }
        private void sv(Vec3 c, float r, float ry, double t, double q, float wob, int rgb, float a) {
            double k = 1 + (wob == 0 ? 0 : wob * Math.sin(q * 3 + now * 0.9 + t * 4) * Math.cos(t));
            v(c.x + Math.cos(t) * Math.cos(q) * r * k, c.y + Math.sin(t) * ry * k, c.z + Math.cos(t) * Math.sin(q) * r * k, rgb, a);
        }

        /** A lumpy, turning rock (flat faces, lit from above). */
        void rock(Vec3 c, float r, int rgb, int seed, float turn) {
            if (pass != 2) return;
            solid = true;
            int lat = 5, lon = 7;
            for (int i = 0; i < lat; i++) for (int j = 0; j < lon; j++) {
                Vec3[] q = new Vec3[4];
                for (int e = 0; e < 4; e++) {
                    int ii = i + (e >= 2 ? 1 : 0), jj = (j + (e == 1 || e == 2 ? 1 : 0)) % lon;
                    double t = Math.PI * ii / lat - Math.PI / 2, o = Math.PI * 2 * jj / lon + turn, rr = r * (ii == 0 || ii == lat ? 0.9 : 0.75 + 0.4 * rnd(seed, ii * 11 + jj));
                    q[e] = c.add(Math.cos(t) * Math.cos(o) * rr, Math.sin(t) * rr, Math.cos(t) * Math.sin(o) * rr);
                }
                quad(q[0], q[1], q[2], q[3], mix(rgb, i >= lat / 2 ? 0xFFFFFF : 0x000000, 0.08F + 0.18F * rnd(seed, i * 7 + j)), 0.92F);
            }
            solid = false;
        }

        void tube(Vec3 s, Vec3 e, float r0, float r1, int rgb, float a, int sides, float wob) {
            Vec3 d = e.subtract(s);
            double len = d.length();
            if (len < 1e-3 || a <= 0.01F) return;
            Vec3 n = d.scale(1 / len), up = Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0), u = n.cross(up).normalize(), w = n.cross(u).normalize();
            int segs = Math.max(1, Math.min(16, (int) (len / 1.4)));
            for (int k = 0; k < segs; k++) {
                double f0 = k / (double) segs, f1 = (k + 1) / (double) segs;
                double ra = r0 + (r1 - r0) * f0, rb = r0 + (r1 - r0) * f1;
                Vec3 c0 = s.add(d.scale(f0)), c1 = s.add(d.scale(f1));
                for (int j = 0; j < sides; j++) {
                    double p0 = Math.PI * 2 * j / sides, p1 = Math.PI * 2 * (j + 1) / sides;
                    v(tq(c0, u, w, ra, p0, f0 * len, wob), rgb, a); v(tq(c0, u, w, ra, p1, f0 * len, wob), rgb, a);
                    v(tq(c1, u, w, rb, p1, f1 * len, wob), rgb, a); v(tq(c1, u, w, rb, p0, f1 * len, wob), rgb, a);
                }
            }
        }
        private Vec3 tq(Vec3 c, Vec3 u, Vec3 w, double r, double q, double along, float wob) {
            double rr = r * (1 + (wob == 0 ? 0 : wob * Math.sin(q * 4 + along * 1.3 - now * 1.6)));
            return c.add(u.scale(Math.cos(q) * rr)).add(w.scale(Math.sin(q) * rr));
        }

        /** A beam in layers. */
        void beam(Vec3 s, Vec3 e, float r0, float r1, Look k, float a) {
            if (!glow) { tube(s, e, r0 * 0.95F, r1 * 0.95F, k.body, 0.42F * a, 12, 0.06F); if (k.dark) { solid = true; tube(s, e, r0 * 0.55F, r1 * 0.55F, k.core, 0.95F * a, 10, 0.04F); solid = false; } return; }
            if (!k.dark) tube(s, e, r0 * 0.4F, r1 * 0.4F, k.core, 0.5F * a, 10, 0F);
            tube(s, e, r0 * 0.8F, r1 * 0.8F, k.body, 0.38F * a, 14, 0.06F);
            tube(s, e, r0, r1, k.glow, 0.28F * a, 16, 0.08F);
            tube(s, e, r0 * 1.4F, r1 * 1.4F, k.glow, 0.08F * a, 16, 0.1F);
        }

        /** A column standing on the ground, two ribbons winding up it. */
        void column(Vec3 at, float h, float w, Look k, float a) {
            if (h < 0.05F) return;
            beam(at, at.add(0, h, 0), w, w * 0.75F, k, a);
            if (!glow) a *= 0.7F;
            for (int s = 0; s < 2; s++) for (int i = 0; i < 18; i++) {
                double y0 = h * i / 18.0, y1 = h * (i + 1) / 18.0, a0 = i * 0.6 + s * Math.PI - now * 0.5, a1 = a0 + 0.6, r = w * 1.35;
                Vec3 q0 = at.add(Math.cos(a0) * r, y0, Math.sin(a0) * r), q1 = at.add(Math.cos(a1) * r, y1, Math.sin(a1) * r);
                quad(q0, q1, q1.add(0, 0.35, 0), q0.add(0, 0.35, 0), k.dark ? k.body : mix(k.core, k.body, 0.45F), 0.5F * a);
            }
        }

        void flatRing(Vec3 c, float r, float th, int rgb, float a) { ring(c, new Vec3(0, 1, 0), r, th, rgb, glow ? a * 0.8F : a * 0.45F); }

        void ring(Vec3 c, Vec3 axis, float r, float th, int rgb, float a) {
            if (a <= 0.01F || r <= 0.01F) return;
            Vec3 n = axis.normalize(), up = Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0), u = n.cross(up).normalize(), w = n.cross(u).normalize();
            int sides = Math.max(20, Math.min(64, Math.round(r * 8)));
            for (int j = 0; j < sides; j++) {
                double p0 = Math.PI * 2 * j / sides, p1 = Math.PI * 2 * (j + 1) / sides;
                Vec3 o0 = u.scale(Math.cos(p0)).add(w.scale(Math.sin(p0))), o1 = u.scale(Math.cos(p1)).add(w.scale(Math.sin(p1)));
                Vec3 m0 = c.add(o0.scale(r)), m1 = c.add(o1.scale(r));             // (bright in the middle of the band, soft at both edges)
                v(m0, rgb, a); v(m1, rgb, a); v(c.add(o1.scale(r + th)), rgb, 0); v(c.add(o0.scale(r + th)), rgb, 0);
                v(m0, rgb, a); v(m1, rgb, a); v(c.add(o1.scale(Math.max(0, r - th))), rgb, 0); v(c.add(o0.scale(Math.max(0, r - th))), rgb, 0);
            }
        }

        /** A ring standing up like a wall of flame: bright at the foot, fading out at the ragged top. */
        void wall(Vec3 c, float r, float h, int foot, int top, float a) {
            if (a <= 0.01F || r <= 0.01F || h <= 0.01F) return;
            a *= glow ? 0.7F : 0.45F;
            int n = Math.max(24, Math.min(96, Math.round(r * 9)));
            for (int j = 0; j < n; j++) {
                double p0 = Math.PI * 2 * j / n, p1 = Math.PI * 2 * (j + 1) / n;
                double h0 = h * (0.65 + 0.35 * Math.sin(j * 1.9 + now * 0.8)), h1 = h * (0.65 + 0.35 * Math.sin((j + 1) % n * 1.9 + now * 0.8));
                v(c.x + Math.cos(p0) * r, c.y, c.z + Math.sin(p0) * r, foot, a); v(c.x + Math.cos(p1) * r, c.y, c.z + Math.sin(p1) * r, foot, a);
                v(c.x + Math.cos(p1) * r * 1.08, c.y + h1, c.z + Math.sin(p1) * r * 1.08, top, 0); v(c.x + Math.cos(p0) * r * 1.08, c.y + h0, c.z + Math.sin(p0) * r * 1.08, top, 0);
            }
        }

        void dome(Vec3 c, float r, int rgb, float a, float time) {
            int lat = 8, lon = 24;
            for (int i = 0; i < lat; i++) for (int j = 0; j < lon; j++) {
                double t0 = Math.PI / 2 * i / lat, t1 = Math.PI / 2 * (i + 1) / lat, p0 = Math.PI * 2 * j / lon, p1 = Math.PI * 2 * (j + 1) / lon;
                float al = a * (0.7F + 0.5F * (float) Math.sin(i * 1.7 + j * 0.8 + time * 0.12));
                for (double[] q : new double[][]{{t0, p0}, {t0, p1}, {t1, p1}, {t1, p0}}) v(c.x + Math.cos(q[0]) * Math.cos(q[1]) * r, c.y + Math.sin(q[0]) * r, c.z + Math.cos(q[0]) * Math.sin(q[1]) * r, rgb, al);
            }
        }
        /** One rib over the dome, ground to top. */
        void rib(Vec3 c, float r, double turn, float th, int rgb, float a) {
            if (!glow) return;
            Vec3 prev = null;
            for (int i = 0; i <= 9; i++) {
                double t = Math.PI / 2 * i / 9;
                Vec3 q = c.add(Math.cos(turn) * Math.cos(t) * r, Math.sin(t) * r, Math.sin(turn) * Math.cos(t) * r);
                if (prev != null) tube(prev, q, th, th, rgb, a, 5, 0);
                prev = q;
            }
        }

        /** A magic circle on the ground: two rings, a star in them, marks between. */
        void circle(Vec3 at, float r, Look k, float a, float turn) {
            if (r <= 0.05F || a <= 0.01F) return;
            if (!glow) a *= 0.45F;
            Vec3 c = at.add(0, 0.07, 0);
            int bright = k.dark ? k.body : mix(k.core, k.body, 0.35F);
            ring(c, new Vec3(0, 1, 0), r, 0.1F + r * 0.02F, k.body, a);
            ring(c, new Vec3(0, 1, 0), r * 0.82F, 0.05F + r * 0.01F, bright, 0.9F * a);
            ring(c, new Vec3(0, 1, 0), r * 0.34F, 0.05F + r * 0.01F, k.body, 0.7F * a);
            for (int i = 0; i < 6; i++) {                                          // the star: two triangles
                double a0 = turn + i * Math.PI / 3, a1 = a0 + Math.PI * 2 / 3;
                flat(c.add(Math.cos(a0) * r * 0.82, 0, Math.sin(a0) * r * 0.82), c.add(Math.cos(a1) * r * 0.82, 0, Math.sin(a1) * r * 0.82), Math.min(0.1F, 0.03F + r * 0.012F), bright, 0.6F * a);
            }
            for (int i = 0; i < 12; i++) {                                         // the marks
                double q = -turn * 0.7 + i * Math.PI / 6;
                Vec3 o = new Vec3(Math.cos(q), 0, Math.sin(q));
                flat(c.add(o.scale(r * 0.86)), c.add(o.scale(r * (i % 3 == 0 ? 0.97 : 0.92))), 0.04F + r * 0.012F, bright, 0.9F * a);
            }
        }
        private void flat(Vec3 s, Vec3 e, float w, int rgb, float a) {
            Vec3 d = e.subtract(s).normalize(), n = new Vec3(-d.z, 0, d.x).scale(w);
            quad(s.add(n), e.add(n), e.subtract(n), s.subtract(n), rgb, a);
        }

        /** A tilted band circling something, most of the way round, brightest at its head. */
        void band(Vec3 c, float r, double tilt, float turn, int rgb, float a) {
            if (!glow) return;
            int n = 26;
            for (int i = 0; i < n; i++) {
                double a0 = turn + i * 0.17, a1 = a0 + 0.17;
                float al = a * i / n, bl = a * (i + 1) / n, w0 = 0.09F * i / n, w1 = 0.09F * (i + 1) / n;
                Vec3 q0 = c.add(Math.cos(a0) * r, Math.sin(a0) * r * tilt * 0.6, Math.sin(a0) * r), q1 = c.add(Math.cos(a1) * r, Math.sin(a1) * r * tilt * 0.6, Math.sin(a1) * r);
                v(q0.add(0, -w0, 0), rgb, al); v(q1.add(0, -w1, 0), rgb, bl); v(q1.add(0, w1, 0), rgb, bl); v(q0.add(0, w0, 0), rgb, al);
            }
        }

        /** A sword-cut of light: from its head back along the arc, thick in the middle, drawn out to points. */
        void crescent(Vec3 c, Vec3 fwd, float tilt, float r, float head, float len, float th, int rgb, float a) {
            Vec3 side = new Vec3(-fwd.z, 0, fwd.x);
            int n = 20;
            for (int i = 0; i < n; i++) {
                double q0 = head - len * i / n, q1 = head - len * (i + 1) / n;
                float w0 = th * Mth.sin((float) Math.PI * i / n), w1 = th * Mth.sin((float) Math.PI * (i + 1) / n), f0 = 1 - i / (float) n, f1 = 1 - (i + 1) / (float) n;
                Vec3 o0 = fwd.scale(Math.cos(q0)).add(side.scale(Math.sin(q0))).add(0, Math.sin(q0) * tilt, 0), o1 = fwd.scale(Math.cos(q1)).add(side.scale(Math.sin(q1))).add(0, Math.sin(q1) * tilt, 0);
                v(c.add(o0.scale(r + w0 * 0.25)), rgb, a * f0); v(c.add(o1.scale(r + w1 * 0.25)), rgb, a * f1);
                v(c.add(o1.scale(r - w1)), rgb, 0); v(c.add(o0.scale(r - w0)), rgb, 0);
                Vec3 y0 = new Vec3(0, w0 * 0.3, 0), y1 = new Vec3(0, w1 * 0.3, 0);  // (some height, so it shows edge-on)
                v(c.add(o0.scale(r)).subtract(y0), rgb, a * f0 * 0.6F); v(c.add(o1.scale(r)).subtract(y1), rgb, a * f1 * 0.6F);
                v(c.add(o1.scale(r)).add(y1), rgb, a * f1 * 0.6F); v(c.add(o0.scale(r)).add(y0), rgb, a * f0 * 0.6F);
            }
        }

        /** A solid spike (four sides, shaded) with a glow round it. */
        void spike(Vec3 b, Vec3 dir, float w, float h, Look k, float a) {
            if (h <= 0.02F || a <= 0.01F) return;
            if (glow) { cone(b, dir, w * 1.35F, h * 1.08F, k.glow, k.glow, 0.35F * a); return; }
            cone(b, dir, w, h, k.dark ? k.core : k.body, k.dark ? k.body : k.core, 0.92F * a);
        }
        private void cone(Vec3 b, Vec3 dir, float w, float h, int foot, int tip, float a) {
            solid = !glow;                                                         // (its glow is light; the thing itself is solid)
            Vec3 up = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0), u = dir.cross(up).normalize().scale(w), s = dir.cross(u).normalize().scale(w), top = b.add(dir.scale(h));
            Vec3[] q = {b.add(u), b.add(s), b.subtract(u), b.subtract(s)};
            for (int i = 0; i < 4; i++) { int c = mix(foot, i % 2 == 0 ? 0xFFFFFF : 0x000000, 0.15F); v(q[i], c, a); v(q[(i + 1) % 4], c, a); v(top, tip, a); v(top, tip, a); }
            solid = false;
        }

        /** A lick of flame. */
        void tongue(Vec3 b, Vec3 dir, float w, float h, int foot, int top, float a) {
            if (!glow) a *= 0.6F;
            Vec3 up = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0), u = dir.cross(up).normalize(), s = dir.cross(u).normalize();
            Vec3 tip = b.add(dir.scale(h)).add(u.scale(Math.sin(now * 0.7 + b.x * 3) * w)).add(s.scale(Math.cos(now * 0.6 + b.z * 3) * w));
            for (Vec3 o : new Vec3[]{u.scale(w), s.scale(w)}) {
                Vec3 mid = b.add(dir.scale(h * 0.35));
                v(b, foot, a); v(mid.add(o), foot, a); v(tip, top, 0); v(mid.subtract(o), foot, a);
            }
        }

        void eye(Vec3 c, float r, float a) { solid = true; egg(c, r, r, 0xFFFFFF, a, 0); solid = false; }

        /** One of the element's bits, flying along dir. */
        void bit(Look k, Vec3 c, float s, float a, int i, Vec3 dir) {
            if (s <= 0.01F || a <= 0.02F) return;
            s = Math.min(s, 0.75F);                                                // (a great blast has more reach, not bits the size of a house)
            int col = k.dark ? k.body : i % 3 == 0 ? k.core : k.body;
            Vec3 d = dir.lengthSqr() < 1e-4 ? new Vec3(0, 1, 0) : dir.normalize();
            switch (k.bit) {
                case TONGUE -> tongue(c, new Vec3(d.x * 0.4, 1, d.z * 0.4).normalize(), s * 0.55F, s * 2.4F, k.body, k.glow, a);
                case SHARD -> {                                                    // a long diamond
                    if (glow) { egg(c, s * 0.9F, s * 0.9F, k.glow, 0.18F * a, 0); return; }
                    cone(c, d, s * 0.35F, s * 1.5F, k.body, k.core, 0.9F * a); cone(c, d.scale(-1), s * 0.35F, s * 0.8F, k.body, k.glow, 0.9F * a);
                }
                case CUBE -> {
                    if (glow) { egg(c, s * 0.9F, s * 0.9F, k.glow, 0.15F * a, 0); return; }
                    cube(c, s * 0.5F, now * 0.2F + i, k.dark ? mix(k.glow, 0, 0.5F) : mix(k.glow, k.body, 0.4F), 0.95F * a);
                }
                case ARC -> {                                                      // a jagged little bolt
                    if (!glow) a *= 0.6F;
                    int step = (int) (now * 0.7F) + i * 13;
                    Vec3 q = c;
                    for (int n = 0; n < 4; n++) {
                        Vec3 to = q.add((rnd(step, n) - 0.5) * s * 2.6, (rnd(step, n + 7) - 0.4) * s * 2.6, (rnd(step, n + 14) - 0.5) * s * 2.6);
                        tube(q, to, s * 0.1F, s * 0.1F, k.core, a, 4, 0); tube(q, to, s * 0.26F, s * 0.26F, k.glow, 0.4F * a, 4, 0);
                        q = to;
                    }
                }
                case DROP -> egg(c, s * 0.5F, s * 0.5F, glow ? col : k.body, (glow ? 0.45F : 0.5F) * a, 0);
                default -> {                                                       // a four-pointed star
                    if (!glow) a *= 0.5F;
                    double tw = now * 0.1 + i;
                    Vec3 x = new Vec3(Math.cos(tw), 0, Math.sin(tw)).scale(s), y = new Vec3(0, s * 1.5, 0), in = x.scale(0.16), iy = y.scale(0.12);
                    for (int h = 0; h < 2; h++) {
                        v(c.add(y), col, 0); v(c.add(in), col, a); v(c.subtract(y), col, 0); v(c.subtract(in), col, a);
                        v(c.add(x), col, 0); v(c.add(iy), col, a); v(c.subtract(x), col, 0); v(c.subtract(iy), col, a);
                        x = new Vec3(-x.z, 0, x.x); in = x.scale(0.16);
                    }
                }
            }
        }

        void cube(Vec3 c, float s, float turn, int rgb, float a) {
            if (pass != 2) return;
            solid = true;
            Vec3 x = new Vec3(Math.cos(turn), Math.sin(turn * 0.7) * 0.5, Math.sin(turn)).normalize(), t = new Vec3(0, 1, 0), z = x.cross(t).normalize(), y = z.cross(x).normalize();
            Vec3[] ax = {x.scale(s), y.scale(s), z.scale(s)};
            for (int i = 0; i < 3; i++) for (int g = -1; g <= 1; g += 2) {
                Vec3 o = c.add(ax[i].scale(g)), u = ax[(i + 1) % 3], w = ax[(i + 2) % 3];
                int col = mix(rgb, i == 1 && g > 0 ? 0xFFFFFF : 0x000000, i == 1 ? 0.25F : 0.1F + 0.15F * i);
                quad(o.add(u).add(w), o.add(u).subtract(w), o.subtract(u).subtract(w), o.subtract(u).add(w), col, a);
            }
            solid = false;
        }
    }
}
