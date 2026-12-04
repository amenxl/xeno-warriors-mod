package com.xenowarriors.client.story;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.ClientCharacterData;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Story cutscenes: at the story's big moments (scenes marked {@code "cine": true} in the story files) the camera leaves
 * you while the lines play - black bars top and bottom, no HUD or name tags, and a shot on whoever's talking: close on
 * their face, over the listener's shoulder, a wide shot of everyone, from below, from above, or slowly circling them,
 * each drifting slowly. A line can pick its own shot ({@code "shot"}) and add an effect ({@code "fx"}: shake, flash, redflash,
 * power). Hold Backspace to skip it (the host skips to the scene's last line; everyone else just gets their camera back).
 * Only your own screen: nothing is sent to the server.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class StoryCinematic {
    private StoryCinematic() {}

    public static final String[] SHOTS = {"close", "over", "wide", "low", "high", "orbit"};
    static final int SKIP_KEY = org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE;
    /** Ticks the skip key is held to skip. */
    static final int SKIP_HOLD = 20;

    private static boolean active;
    private static CameraType savedCam;
    private static boolean savedHide;
    /** ticks with no story lines open (it ends after a few: a scene's next lines open a new screen) */
    private static int gone;
    private static int age, lineAge, lineNo = -1, noScreen;
    /** a shot's been chosen this scene (the first is a wide one, on everyone) */
    private static boolean opened;
    private static String shot = "wide";
    private static Entity speaker, listener;
    private static int shake;
    private static float flash;
    private static double[] cam, camO;
    /** (Tests) */
    public static int started, shots, skipped, fxPlayed;
    public static String lastShot = "", lastSpeaker = "";

    public static boolean active() { return active; }

    /** Black bars' size, 0-1 (they slide in). */
    static float bars() { return active ? Math.min(1F, age / 10F) : 0F; }
    static float flash() { return flash; }
    /** The flash's colour (white, or red). */
    static int flashColor = 0xFFFFFF;

    // ------------------------------------------------------------------ from the dialogue screen

    static void begin() {
        Minecraft mc = Minecraft.getInstance();
        gone = 0;
        if (active) { lineNo = -1; return; }                                          // (the scene's next lines, after a choice: carry on)
        if (skippedScene || mc.player == null) return;
        active = true;
        savedCam = mc.options.getCameraType();
        savedHide = mc.options.hideGui;
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        mc.options.hideGui = true;
        age = 0; lineNo = -1; opened = false; cam = null; camO = null; shake = 0; flash = 0F;
        started++;
    }

    static void end() {
        if (!active) return;
        Minecraft mc = Minecraft.getInstance();
        active = false;
        if (savedCam != null) mc.options.setCameraType(savedCam);
        mc.options.hideGui = savedHide;
        savedCam = null; speaker = null; listener = null; cam = null; camO = null; lineNo = -1;
    }

    /** (The screen's skip) back to your own camera for the rest of this scene. */
    static void skip() { skipped++; end(); skippedScene = true; }
    /** set when skipped, so the scene's later screens (after a choice) don't start it again */
    static boolean skippedScene;

    /** The screen shows line {@code n}: point the camera at its speaker. */
    static void line(int n, CompoundTag l, CompoundTag prev) {
        if (!active || n == lineNo) return;
        Minecraft mc = Minecraft.getInstance();
        Entity sp = find(mc, l);
        Entity ls = prev == null ? null : find(mc, prev);
        if (ls == sp) ls = null;
        if (ls == null) ls = listener != null && listener != sp && listener.isAlive() ? listener : sp == mc.player ? nearestOther(mc, sp) : mc.player;
        String want = l.getString("shot");
        String s;
        if (!want.isEmpty() && java.util.Arrays.asList(SHOTS).contains(want)) s = want;
        else if (sp == null || l.getString("s").equals("narrator")) s = "wide";
        else if (!opened) s = "wide";                                              // (the scene opens on everyone)
        else if (sp == speaker) s = shot.equals("close") ? "over" : "close";          // (the same person again: another angle)
        else s = (n % 3 == 2) ? "over" : "close";
        if (sp == null) sp = mc.player;
        boolean cut = opened;
        opened = true;
        listener = ls == sp ? null : ls;
        speaker = sp;
        shot = s;
        lineNo = n;
        lineAge = 0;
        shots++;
        lastShot = s;
        lastSpeaker = l.getString("s");
        String fx = l.getString("fx");
        if (!fx.isEmpty()) playFx(mc, fx, sp);
        if (sp instanceof LivingEntity le && !l.getString("s").equals("narrator")) {   // the speaker acts the line out; a listener reacts now and then
            int g = gesture(l.getString("anim"), l.getString("t"), n);
            com.xenowarriors.client.EntityPoses.set(le.getId(), g, g == com.xenowarriors.anim.Poses.TALK ? 70 : 45);
            gestures++; lastGesture = g;
            if (listener instanceof LivingEntity li && li != le) {
                int r = reaction(l.getString("t"));
                if (r >= 0) com.xenowarriors.client.EntityPoses.set(li.getId(), r, 35);
            }
        }
        if (cut) camO = null;                                                         // (a cut, not a slide)
    }

    /** (Tests) gestures played, and the last one. */
    public static int gestures, lastGesture = -1;

    /** A line's own gesture ({@code "anim"}: wave, nod, no, point, shrug, cheer, cross, facepalm, bow, laugh, think, angry, sad, gasp, talk), or one that fits what's said. */
    public static int gesture(String anim, String text, int n) {
        switch (anim == null ? "" : anim) {
            case "wave" -> { return com.xenowarriors.anim.Poses.WAVE; }  case "nod" -> { return com.xenowarriors.anim.Poses.NOD; }
            case "no" -> { return com.xenowarriors.anim.Poses.SHAKE_HEAD; }  case "point" -> { return com.xenowarriors.anim.Poses.POINT; }
            case "shrug" -> { return com.xenowarriors.anim.Poses.SHRUG; }  case "cheer" -> { return com.xenowarriors.anim.Poses.CHEER; }
            case "cross" -> { return com.xenowarriors.anim.Poses.CROSS_ARMS; }  case "facepalm" -> { return com.xenowarriors.anim.Poses.FACEPALM; }
            case "bow" -> { return com.xenowarriors.anim.Poses.BOW; }  case "laugh" -> { return com.xenowarriors.anim.Poses.LAUGH; }
            case "think" -> { return com.xenowarriors.anim.Poses.THINK; }  case "angry" -> { return com.xenowarriors.anim.Poses.ANGRY; }
            case "sad" -> { return com.xenowarriors.anim.Poses.SAD; }  case "gasp" -> { return com.xenowarriors.anim.Poses.GASP; }
            case "talk" -> { return com.xenowarriors.anim.Poses.TALK; }
            default -> {}
        }
        String t = text == null ? "" : text.toLowerCase(java.util.Locale.ROOT);
        if (t.matches(".*\\b(ha(ha)+|heh|lol|hah)\\b.*")) return com.xenowarriors.anim.Poses.LAUGH;
        if (t.matches("^(hey|hi|hello|yo|bye|see you|goodbye)\\b.*")) return com.xenowarriors.anim.Poses.WAVE;
        if (t.matches(".*\\b(thank you|thanks|forgive me|my apologies|please)\\b.*")) return com.xenowarriors.anim.Poses.BOW;
        if (t.matches(".*\\b(sorry|i'm sorry|lost|gone|died|dead|miss (him|her|you))\\b.*")) return com.xenowarriors.anim.Poses.SAD;
        if (t.matches(".*\\b(what\\?!|what the|no way|how\\?!|impossible)\\b.*") || t.contains("?!")) return com.xenowarriors.anim.Poses.GASP;
        if (t.contains("!!") || t.matches(".*\\b(damn|shut up|how dare|you'll pay|i'll kill|stop it)\\b.*")) return com.xenowarriors.anim.Poses.ANGRY;
        if (t.matches(".*\\b(we did it|yes!|let's go|alright!|yeah!|woo)\\b.*")) return com.xenowarriors.anim.Poses.CHEER;
        if (t.matches("^(no|nope|don't|never)\\b.*")) return com.xenowarriors.anim.Poses.SHAKE_HEAD;
        if (t.matches("^(yes|yeah|right|okay|ok|sure|got it|understood)\\b.*")) return com.xenowarriors.anim.Poses.NOD;
        if (t.matches(".*\\b(hmm|maybe|i wonder|i think|perhaps)\\b.*") || t.startsWith("...")) return com.xenowarriors.anim.Poses.THINK;
        if (t.matches(".*\\b(whatever|i don't know|who knows|dunno)\\b.*")) return com.xenowarriors.anim.Poses.SHRUG;
        if (t.matches(".*\\b(seriously|idiot|ugh)\\b.*")) return com.xenowarriors.anim.Poses.FACEPALM;
        if (t.matches(".*\\b(you|look|there|that one|over there)\\b.*") && t.endsWith("!")) return com.xenowarriors.anim.Poses.POINT;
        if (t.endsWith("?")) return n % 2 == 0 ? com.xenowarriors.anim.Poses.SHRUG : com.xenowarriors.anim.Poses.THINK;
        if (t.endsWith("!")) return n % 3 == 0 ? com.xenowarriors.anim.Poses.POINT : com.xenowarriors.anim.Poses.TALK;
        return n % 5 == 4 ? com.xenowarriors.anim.Poses.CROSS_ARMS : com.xenowarriors.anim.Poses.TALK;
    }

    /** How the one listening reacts (-1: they just listen). */
    static int reaction(String text) {
        String t = text == null ? "" : text.toLowerCase(java.util.Locale.ROOT);
        if (t.contains("?!") || t.contains("!!")) return com.xenowarriors.anim.Poses.GASP;
        if (t.endsWith("?")) return com.xenowarriors.anim.Poses.THINK;
        if (t.matches(".*\\b(ha(ha)+|lol)\\b.*")) return com.xenowarriors.anim.Poses.LAUGH;
        return -1;
    }

    private static void playFx(Minecraft mc, String fx, Entity sp) {
        fxPlayed++;
        for (String f : fx.split(",")) switch (f.trim()) {
            case "shake" -> shake = 14;
            case "flash" -> { flash = 1F; flashColor = 0xFFFFFF; }
            case "redflash" -> { flash = 1F; flashColor = 0xE0202A; }       // (Kaeru's Fox Heal: the screen floods red)
            case "power" -> {
                if (mc.level == null || sp == null) break;
                for (int k = 0; k < 40; k++) {
                    double a = k / 40D * Math.PI * 2, r = 0.9;
                    mc.level.addParticle(ParticleTypes.END_ROD, sp.getX() + Math.cos(a) * r, sp.getY() + 0.1 + (k % 5) * 0.35, sp.getZ() + Math.sin(a) * r,
                            0, 0.08 + (k % 3) * 0.03, 0);
                }
                mc.level.playLocalSound(sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BEACON_POWER_SELECT, net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.2F, false);
                shake = Math.max(shake, 8);
            }
            case "greenfire" -> {                                                    // (Zack's Demon's Eye: green flames lick up round him)
                if (mc.level == null || sp == null) break;
                for (int k = 0; k < 50; k++) {
                    double a = k / 50D * Math.PI * 2, r = 0.5 + (k % 4) * 0.12;
                    mc.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, sp.getX() + Math.cos(a) * r, sp.getY() + 0.2 + (k % 6) * 0.3, sp.getZ() + Math.sin(a) * r, 0, 0.05, 0);
                }
                mc.level.playLocalSound(sp.getX(), sp.getY(), sp.getZ(), SoundEvents.FIRECHARGE_USE, net.minecraft.sounds.SoundSource.PLAYERS, 0.9F, 0.7F, false);
                flash = 0.6F; flashColor = 0x30E060;
                shake = Math.max(shake, 6);
            }
            case "fireslash" -> {                                                    // (a flaming sweep of the knife across the room)
                if (mc.level == null || sp == null) break;
                double yaw = Math.toRadians(sp.getYRot());
                for (int k = -12; k <= 12; k++) {
                    double a = yaw + k * 0.06, d = 1.5 + Math.abs(k) * 0.05;
                    mc.level.addParticle(k % 3 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, sp.getX() - Math.sin(a) * d, sp.getY() + 1.1, sp.getZ() + Math.cos(a) * d,
                            -Math.sin(a) * 0.25, 0, Math.cos(a) * 0.25);
                }
                mc.level.playLocalSound(sp.getX(), sp.getY(), sp.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, net.minecraft.sounds.SoundSource.PLAYERS, 1F, 0.8F, false);
                flash = 0.8F; flashColor = 0xFFA030;
                shake = Math.max(shake, 10);
            }
            default -> {}
        }
    }

    // ------------------------------------------------------------------ who's talking

    /** The entity saying a line: you, a character (played or a bot) by id, else anyone nearby named like the speaker. */
    static Entity find(Minecraft mc, CompoundTag l) {
        if (mc.level == null || mc.player == null) return null;
        String s = l.getString("s");
        if (s.isEmpty() || s.equals("narrator")) return null;
        if (s.equals("you")) return mc.player;
        String body = s.contains(":") ? s.substring(0, s.indexOf(':')) : s;
        CharacterType t = CharacterType.byId(body);
        String name = l.contains("n") ? l.getString("n") : null;
        Entity best = null;
        double bd = 48 * 48;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity le) || !le.isAlive()) continue;
            double d = e.distanceToSqr(mc.player);
            if (d > bd) continue;
            boolean match = false;
            if (t != CharacterType.NONE) {
                if (e instanceof PartyBotEntity b && b.character() == t) match = true;
                else if (e instanceof Player p && ClientCharacterData.get(p) == t) match = true;
            }
            if (!match && name != null && e.hasCustomName() && e.getCustomName().getString().equals(name)) match = true;
            if (!match && t == CharacterType.NONE && e.hasCustomName() && e.getCustomName().getString().toLowerCase(java.util.Locale.ROOT).startsWith(s.replace('_', ' '))) match = true;
            if (match) { best = e; bd = d; }
        }
        return best;
    }

    private static Entity nearestOther(Minecraft mc, Entity not) {
        if (mc.level == null) return null;
        Entity best = null;
        double bd = 16 * 16;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == not || !(e instanceof LivingEntity le) || !le.isAlive() || !(e instanceof PartyBotEntity || e instanceof Player || e.hasCustomName())) continue;
            double d = e.distanceToSqr(not);
            if (d < bd) { bd = d; best = e; }
        }
        return best;
    }

    // ------------------------------------------------------------------ the camera

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof StoryDialogueScreen)) { if (++noScreen > 4) skippedScene = false; }
        else noScreen = 0;
        if (!active) return;
        if (mc.player == null || mc.level == null) { end(); return; }
        if (!(mc.screen instanceof StoryDialogueScreen)) { if (++gone > 4) { end(); return; } }
        else gone = 0;
        age++; lineAge++;
        if (shake > 0) shake--;
        flash = Math.max(0F, flash - 0.08F);
        if (speaker != null && (!speaker.isAlive() || speaker.level() != mc.level)) speaker = mc.player;
        if (listener != null && (!listener.isAlive() || listener.level() != mc.level)) listener = null;
        double[] next = aim(mc, speaker == null ? mc.player : speaker, listener);
        camO = camO == null ? next : cam;
        cam = next;
    }

    /** Turns tried round the subject when someone's standing in the way of a shot (degrees). */
    private static final double[] TRY = {0, 35, -35, 70, -70, 110, -110};

    /** {x, y, z, yaw, pitch} for this tick's shot - turned round the subject if a wall or someone else is in the way. */
    private static double[] aim(Minecraft mc, Entity sp, Entity ls) {
        Vec3[] best = null;
        for (double turn : TRY) {
            Vec3[] pl = place(mc, sp, ls, Math.toRadians(turn));
            Vec3 cleared = clear(mc, pl[1], pl[0], sp);
            boolean walled = cleared.distanceToSqr(pl[0]) > 0.04;
            if (!walled && !blocked(mc, pl[1], pl[0], sp, ls)) { best = pl; break; }
            if (best == null) best = new Vec3[]{cleared, pl[1]};
        }
        Vec3 pos = best[0], look = best[1];
        Vec3 d = look.subtract(pos);
        double yw = Math.toDegrees(Mth.atan2(-d.x, d.z));
        double pt = -Math.toDegrees(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        return new double[]{pos.x, pos.y, pos.z, yw, Mth.clamp(pt, -80, 80)};
    }

    /** Someone (not who it's on) standing between the camera and who it's looking at. */
    private static boolean blocked(Minecraft mc, Vec3 eye, Vec3 cam, Entity sp, Entity ls) {
        if (mc.level == null) return false;
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(eye, cam).inflate(0.5);
        for (Entity e : mc.level.getEntities(sp, box)) {
            if (e == ls && "over".equals(shot)) continue;                       // (over a shoulder: that shoulder's meant to be there)
            if (!(e instanceof LivingEntity) || e == mc.getCameraEntity() && "over".equals(shot)) continue;
            if (e.getBoundingBox().inflate(0.05).clip(cam, eye).isPresent() || e.getBoundingBox().contains(cam)) return true;
        }
        return false;
    }

    /** {camera, look-at} for the shot, turned {@code turn} radians round the subject. */
    private static Vec3[] place(Minecraft mc, Entity sp, Entity ls, double turn) {
        Vec3 eye = sp.getEyePosition();
        float t = lineAge / 20F;
        double yaw = Math.toRadians(sp instanceof LivingEntity le ? le.yBodyRot : sp.getYRot()) + turn;
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), right = new Vec3(-fwd.z, 0, fwd.x);
        Vec3 pos, look;
        switch (shot) {
            case "over" -> {                                                          // over the listener's shoulder, well back
                Entity o = ls != null ? ls : mc.player;
                Vec3 oe = o.getEyePosition();
                Vec3 d = oe.subtract(eye);
                Vec3 dir = d.lengthSqr() < 0.01 ? fwd : new Vec3(d.x, 0, d.z).normalize();
                double c = Math.cos(turn * 0.5), s2 = Math.sin(turn * 0.5);
                dir = new Vec3(dir.x * c - dir.z * s2, 0, dir.x * s2 + dir.z * c);
                Vec3 r = new Vec3(-dir.z, 0, dir.x);
                pos = oe.add(dir.scale(1.7 + t * 0.02)).add(r.scale(0.95)).add(0, 0.45, 0);
                look = eye;
            }
            case "wide" -> {                                                          // everyone in it, drifting sideways
                Vec3 mid = ls != null && ls.distanceTo(sp) < 20 ? eye.add(ls.getEyePosition()).scale(0.5) : eye;
                Vec3 across = ls != null && ls.distanceTo(sp) < 20 ? new Vec3(ls.getZ() - sp.getZ(), 0, sp.getX() - ls.getX()) : fwd;
                across = across.lengthSqr() < 0.01 ? fwd : across.normalize();
                double c = Math.cos(turn), s2 = Math.sin(turn);
                across = new Vec3(across.x * c - across.z * s2, 0, across.x * s2 + across.z * c);
                double back = 6.5 + (ls != null ? Math.min(8, ls.distanceTo(sp) * 0.5) : 0);
                Vec3 side = new Vec3(-across.z, 0, across.x);
                pos = mid.add(across.scale(back)).add(side.scale(-1.5 + t * 0.12)).add(0, 2.4, 0);
                look = mid.add(0, -0.4, 0);
            }
            case "low" -> {
                pos = eye.add(fwd.scale(2.3 - t * 0.04)).add(right.scale(0.4)).add(0, -1.35, 0);
                look = eye.add(0, 0.1, 0);
            }
            case "high" -> {
                pos = eye.add(fwd.scale(3.2)).add(right.scale(-0.8 + t * 0.05)).add(0, 3.6, 0);
                look = eye.add(0, -0.6, 0);
            }
            case "orbit" -> {
                double a = yaw + Math.PI * 0.25 + t * 0.18;
                pos = eye.add(-Math.sin(a) * 3.3, 0.35, Math.cos(a) * 3.3);
                look = eye;
            }
            default -> {                                                              // close on their face, easing in
                double dist = Math.max(1.5, 2.1 - t * 0.05);
                pos = eye.add(fwd.scale(dist)).add(right.scale(0.55)).add(0, 0.05, 0);
                look = eye.add(0, -0.05, 0);
            }
        }
        return new Vec3[]{pos, look};
    }

    /** The camera not inside a wall: pulled in front of whatever's between it and who it's looking at. */
    private static Vec3 clear(Minecraft mc, Vec3 from, Vec3 to, Entity sp) {
        if (mc.level == null) return to;
        var hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, sp));
        if (hit.getType() == HitResult.Type.MISS) return to;
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (len < 1e-3) return to;
        double keep = Math.max(0.3, hit.getLocation().distanceTo(from) - 0.3);
        return from.add(d.scale(keep / len));
    }

    /** For CameraMixin: this frame's {x, y, z, yaw, pitch}, or null. */
    public static double[] camera(float partial) {
        if (!active || cam == null) return null;
        double[] a = camO == null ? cam : camO, b = cam;
        double yaw = a[3] + Mth.wrapDegrees(b[3] - a[3]) * partial;
        double[] out = {Mth.lerp(partial, a[0], b[0]), Mth.lerp(partial, a[1], b[1]), Mth.lerp(partial, a[2], b[2]), yaw, Mth.lerp(partial, a[4], b[4])};
        if (shake > 0) {
            double k = shake / 14D * 0.12, tt = (age + partial) * 2.3;
            out[0] += Math.sin(tt * 1.7) * k; out[1] += Math.sin(tt * 2.3) * k; out[2] += Math.cos(tt * 1.9) * k;
        }
        return out;
    }

    // ------------------------------------------------------------------ nothing else on screen

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAngles(ViewportEvent.ComputeCameraAngles e) {
        double[] c = camera((float) e.getPartialTick());
        if (c == null) return;
        e.setYaw((float) c[3]); e.setPitch((float) c[4]); e.setRoll(0F);
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Pre e) { if (active) e.setCanceled(true); }

    @SubscribeEvent
    public static void onHand(RenderHandEvent e) { if (active) e.setCanceled(true); }

    @SubscribeEvent
    public static void onTag(RenderNameTagEvent e) { if (active) e.setResult(Event.Result.DENY); }
}
