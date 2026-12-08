package com.xenowarriors.client.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * A character's 3D details (hair, clothes, gear, wings), loaded from
 * assets/xenowarriors/models/detail/<character>.json. That file is generated from the
 * Blockbench model, already in Minecraft model space, with the same six bones as the player
 * model so the details move with the head, body, arms and legs.
 */
public class DetailModel {
    public final ModelPart root;
    public final ModelPart head, body, rightArm, leftArm, rightLeg, leftLeg;
    /** Hair and goggles (hidden under the SR hood), and the front bangs that stay visible. May be null. */
    public final ModelPart hair, bangs;
    /** Rhalix's coat tails (front flaps, sides, back) - null for characters without them. */
    public final ModelPart coatBack, coatFrontR, coatFrontL, coatSideR, coatSideL;
    /** null for characters without wings */
    public final ModelPart rightWing, leftWing;
    /** High-res face (its own texture, 4x the pixels of a normal face); null if the character has none. */
    public ModelPart faceRoot, faceHead;
    private final float rightWingZ, leftWingZ, rightWingY, leftWingY;

    /** Outfit hood, pulled up over the head / bunched behind the neck (null if the outfit has none). */
    public ModelPart hoodUp, hoodDown;
    /** Glasses that only come out for an idle (Yuri's), or null. */
    public final ModelPart glasses;
    /** Technica's goggles (they come down over her eyes while she senses Karma), or null. */
    public final ModelPart goggles;
    /** Chase's two swords crossed on his back (off his back while he has them drawn), or null. */
    public final ModelPart backSwords;

    private DetailModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.hair = childOrNull(head, "hair");
        this.bangs = childOrNull(head, "bangs");
        this.hoodUp = childOrNull(head, "hood_up");
        this.hoodDown = childOrNull(body, "hood_down");
        this.glasses = childOrNull(head, "glasses");
        this.goggles = childOrNull(head, "goggles");
        this.backSwords = childOrNull(body, "back_swords");
        this.coatBack = childOrNull(body, "coat_back");
        this.coatFrontR = childOrNull(body, "coat_front_r");
        this.coatFrontL = childOrNull(body, "coat_front_l");
        this.coatSideR = childOrNull(body, "coat_side_r");
        this.coatSideL = childOrNull(body, "coat_side_l");
        this.rightWing = childOrNull(body, "right_wing");
        this.leftWing = childOrNull(body, "left_wing");
        this.rightWingZ = rightWing != null ? rightWing.zRot : 0;
        this.leftWingZ = leftWing != null ? leftWing.zRot : 0;
        this.rightWingY = rightWing != null ? rightWing.yRot : 0;
        this.leftWingY = leftWing != null ? leftWing.yRot : 0;
        if (hair != null) collectStrands(hair);
        if (bangs != null) collectStrands(bangs);
        if (hair != null || hoodUp != null) findHoodPokers();     // (no hair part: the head's own strands, e.g. Kaeru's bob)
    }

    /** Hair strands that would stick out through the outfit's hood (hidden while it's up); the rest still show under it. */
    public final java.util.List<ModelPart> hoodPokers = new java.util.ArrayList<>();

    private void findHoodPokers() {
        float[] b = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        // (no hood of its own: the standard hoodie hood's size - the Karma-Reducing Hoodie's)
        if (hoodUp == null) { b[0] = -5.45F; b[1] = -10.8F; b[2] = -5.1F; b[3] = 5.45F; b[4] = -0.6F; b[5] = 5.65F; }
        else hoodUp.visit(new com.mojang.blaze3d.vertex.PoseStack(), (pose, path, index, cube) -> {
            for (org.joml.Vector3f c : corners(pose, cube)) {
                b[0] = Math.min(b[0], c.x); b[1] = Math.min(b[1], c.y); b[2] = Math.min(b[2], c.z);
                b[3] = Math.max(b[3], c.x); b[4] = Math.max(b[4], c.y); b[5] = Math.max(b[5], c.z);
            }
        });
        float in = 0.15F;
        java.util.Set<String> poke = new java.util.HashSet<>();
        ModelPart src = hair != null ? hair : head;
        src.visit(new com.mojang.blaze3d.vertex.PoseStack(), (pose, path, index, cube) -> {
            String rel = path.startsWith("/") ? path.substring(1) : path;      // paths look like "/strand/piece"
            int slash = rel.indexOf('/');
            String strand = slash < 0 ? rel : rel.substring(0, slash);
            if (strand.isEmpty()) return;     // the cap itself sits under the hood
            if (src == head && (strand.equals("hood_up") || strand.equals("glasses") || strand.equals("goggles") || strand.equals("bangs"))) return;
            for (org.joml.Vector3f c : corners(pose, cube)) {
                // the open front of the hood lets the fringe through; anywhere else outside it would poke through
                if (c.x < b[0] + in || c.x > b[3] - in || c.y < b[1] + in || c.z > b[5] - in) { poke.add(strand); return; }
            }
        });
        for (String name : poke) {
            if (src.hasChild(name)) hoodPokers.add(src.getChild(name));
        }
    }

    private static org.joml.Vector3f[] corners(com.mojang.blaze3d.vertex.PoseStack.Pose pose, ModelPart.Cube cube) {
        org.joml.Vector3f[] out = new org.joml.Vector3f[8];
        int i = 0;
        for (int dx = 0; dx < 2; dx++) for (int dy = 0; dy < 2; dy++) for (int dz = 0; dz < 2; dz++) {
            org.joml.Vector4f v = new org.joml.Vector4f((dx == 0 ? cube.minX : cube.maxX) / 16F, (dy == 0 ? cube.minY : cube.maxY) / 16F,
                    (dz == 0 ? cube.minZ : cube.maxZ) / 16F, 1F);
            pose.pose().transform(v);
            out[i++] = new org.joml.Vector3f(v.x * 16F, v.y * 16F, v.z * 16F);
        }
        return out;
    }

    // ---------------------------------------------------------------- hair blowing in the wind

    /**
     * One hair strand / dread / lock. All the stacked pieces of a strand share the same root and angle, so they're
     * grouped and the maths is done once per strand, not once per piece.
     */
    private static final class Strand {
        final java.util.List<ModelPart> parts = new java.util.ArrayList<>();
        final org.joml.Quaternionf base;
        final org.joml.Vector3f back, side;
        final float baseX, baseY, baseZ, phase;
        /** Super Saiyan styles (index 1, 2, 3, 4): the strand's pose and how much longer it gets; null if it isn't hair. */
        org.joml.Quaternionf[] style;
        final float[] scale = {1F, 1F, 1F, 1F, 1F};
        /** SSJ3: how far the root moves back so the long hair falls from the back of the head */
        float back3;
        /** SSJ4: the same for its shorter mane */
        float back4;
        /** where the strand sits on the head and the way it points (for restyling Super Saiyan 2 per character) */
        float hx, hy, hz;
        org.joml.Vector3f hdir;
        final float pivotZ;

        Strand(ModelPart first, org.joml.Quaternionf base, org.joml.Vector3f back, org.joml.Vector3f side, float phase) {
            parts.add(first);
            this.base = base;
            this.back = back;
            this.side = side;
            this.baseX = first.xRot;
            this.baseY = first.yRot;
            this.baseZ = first.zRot;
            this.phase = phase;
            this.pivotZ = first.z;
        }
    }

    private final java.util.List<Strand> strands = new java.util.ArrayList<>();

    /** Shows or hides every hair strand (a helmet over the head: CharacterDetailLayer). Only for models whose hair is the head's own strands (Kyrie). */
    public void strandsVisible(boolean on) {
        if (hair != null) return;
        for (Strand st : strands) for (ModelPart p : st.parts) p.visible = on;
    }
    private boolean hairMoved;
    private float lastStream = -1F, lastFlutter = -1F, lastAge = -1F;
    // scratch objects, reused every frame (no garbage)
    private static final org.joml.Quaternionf DELTA = new org.joml.Quaternionf(), TMP = new org.joml.Quaternionf(),
            OUT = new org.joml.Quaternionf();

    /** The stick in Rhalix's mouth (low pieces in the hair group, by his mouth); empty for others. */
    public final java.util.List<ModelPart> mouthStick = new java.util.ArrayList<>();

    private void collectStrands(ModelPart group) {
        java.util.Map<String, Strand> byRoot = new java.util.HashMap<>();
        group.getAllParts().forEach(p -> {
            if (p == group) return;
            strandPart(p, byRoot);
        });
        pickBang();
    }

    /** One part of the hair: a strand of its own, or one more piece of the strand rooted where it is. */
    private void strandPart(ModelPart p, java.util.Map<String, Strand> byRoot) {
        if (p.y > -5F && p.z < -3.5F) {      // not hair: the stick in his mouth (doesn't blow in the wind)
            mouthStick.add(p);
            return;
        }
        String key = Math.round(p.x * 100) + "," + Math.round(p.y * 100) + "," + Math.round(p.z * 100) + ","
                + Math.round(p.xRot * 1000) + "," + Math.round(p.yRot * 1000) + "," + Math.round(p.zRot * 1000);
        Strand existing = byRoot.get(key);
        if (existing != null) {
            existing.parts.add(p);
            return;
        }
        var base = new org.joml.Quaternionf().rotationZYX(p.zRot, p.yRot, p.xRot);
        var dir = base.transform(new org.joml.Vector3f(0F, -1F, 0F));        // the way the strand points
        var back = new org.joml.Vector3f(dir).cross(0F, 0F, 1F);           // swing it toward the back
        var side = new org.joml.Vector3f(dir).cross(1F, 0F, 0F);           // and side to side
        if (back.lengthSquared() < 1.0E-4F) back.set(1F, 0F, 0F);
        if (side.lengthSquared() < 1.0E-4F) side.set(0F, 0F, 1F);
        Strand st = new Strand(p, base, back.normalize(), side.normalize(), strands.size() * 0.7F);
        strands.add(st);
        byRoot.put(key, st);
        if (p.y < -5F) styleStrand(st, p.x, p.y, p.z, dir);    // hair on the head (not a cigarette or toothpick)
    }

    /** Works out where the strand points in each Super Saiyan style. */
    private static void styleStrand(Strand st, float x, float y, float z, org.joml.Vector3f dir) {
        // model space: -Y is up, -Z is the face; the head is centred on (0, -4, 0)
        var out = new org.joml.Vector3f(x, 0F, z);
        if (out.length() < 0.6F) out.set(0F, 0F, 1F);
        out.normalize();
        st.style = new org.joml.Quaternionf[5];
        st.hx = x; st.hy = y; st.hz = z; st.hdir = new org.joml.Vector3f(dir);
        // SSJ: spiked out and swept back - lifted, but not standing straight up (SSJ2's is the one that stands up)
        st.style[1] = towards(st.base, dir, new org.joml.Vector3f(out).mul(0.95F).add(0F, -0.55F, 0.55F));
        st.scale[1] = 1.06F;
        // SSJ2: stiff, sharp and standing up tall (each character's own take on it: ssj2Variant)
        ssj2(st, out, 0.3F, 0.08F, 0F, 0F, 1.38F);
        // SSJ3: the front stays spiked up, everything else grows long and flows down the back
        if (z < -2.5F) {
            st.style[3] = towards(st.base, dir, new org.joml.Vector3f(out).mul(0.45F).add(0F, -1F, 0.1F));
            st.scale[3] = 1.3F;
        } else {
            st.style[3] = towards(st.base, dir, new org.joml.Vector3f(out.x * 0.22F, 1F, 0.1F + out.z * 0.08F));
            st.scale[3] = 3.2F;
            st.back3 = Math.max(0F, 4.3F - z);
        }
        // SSJ4: a wild, spiky black mane - shaggy bangs hanging over the forehead, spikes flaring out at the sides
        // and a thick spiky mane falling down the back (shorter than SSJ3's)
        float jag = ((Math.round(x * 3F) + Math.round(z * 2F)) & 1) == 0 ? 1F : -1F;   // neighbouring spikes alternate
        if (z < -2.5F && Math.abs(x) < 2.2F) {
            st.style[4] = towards(st.base, dir, new org.joml.Vector3f(x * 0.12F + jag * 0.12F, 1F, -0.55F));
            st.scale[4] = 1.15F;
        } else if (z < -2.5F) {
            st.style[4] = towards(st.base, dir, new org.joml.Vector3f(out).mul(1F).add(0F, -0.35F + jag * 0.15F, 0.25F));
            st.scale[4] = 1.35F;
        } else if (z < 1.2F) {
            st.style[4] = towards(st.base, dir, new org.joml.Vector3f(out).mul(0.95F).add(0F, -0.15F + jag * 0.3F, 0.7F));
            st.scale[4] = 1.6F;
        } else {
            st.style[4] = towards(st.base, dir, new org.joml.Vector3f(out.x * 0.55F + jag * 0.1F, 1F, 0.45F + out.z * 0.15F));
            st.scale[4] = 2.2F;
            st.back4 = Math.max(0F, 3F - z);
        }
    }

    /** One strand's Super Saiyan 2 pose: fan (outward), lean (back), twist (swept round), jag (neighbours alternate), scale. */
    private static void ssj2(Strand st, org.joml.Vector3f out, float fan, float lean, float twist, float jag, float scale) {
        float alt = ((Math.round(st.hx * 3F) + Math.round(st.hz * 2F)) & 1) == 0 ? 1F : -1F;
        var to = new org.joml.Vector3f(out).mul(fan + alt * jag).add(-out.z * twist, -1F, lean + out.x * twist * 0.5F);
        st.style[2] = towards(st.base, st.hdir, to);
        st.scale[2] = scale * (1F + alt * jag * 0.25F);
    }

    /** (Tests) how upright the hair stands, on average (1 = straight up): {SSJ, SSJ2}. */
    public float[] ssjUprightForTest() {
        float[] up = new float[2]; int n = 0;
        for (Strand st : strands) {
            if (st.style == null) continue;
            for (int k = 1; k <= 2; k++) up[k - 1] += -st.style[k].transform(new org.joml.Vector3f(0F, -1F, 0F)).y;
            n++;
        }
        if (n > 0) { up[0] /= n; up[1] /= n; }
        return up;
    }

    /** (Tests) the Super Saiyan 2 look each model got: its name -> "fan lean twist jag scale bang". */
    public static final java.util.Map<String, String> SSJ2_LOOKS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Super Saiyan 2 is each character's own (the user, Dec 2026): from their name, a hairstyle of their own within SSJ2's
     * stiff, tall spikes - fanned out more or less, leaning back or straight up, swept round to one side, spikes that
     * alternate long and short, with or without the single bang over the forehead.
     */
    void ssj2Variant(String who) {
        if (strands.isEmpty() || who == null) return;
        String base = who.replaceAll("_(s2|s3|royal|gov|y90|school|c1pjs|sakura|demon|s3fused|s2kyle|guard|keeper|origins\\d|lunar)$", "");
        java.util.Random r = new java.util.Random(base.hashCode() * 31L + 7L);
        float fan = 0.12F + r.nextFloat() * 0.45F, lean = -0.05F + r.nextFloat() * 0.35F, twist = (r.nextFloat() - 0.5F) * 0.5F;
        float jag = r.nextBoolean() ? 0F : 0.1F + r.nextFloat() * 0.12F, scale = 1.3F + r.nextFloat() * 0.2F;
        boolean bang = r.nextFloat() < 0.6F;
        int styled = 0;
        for (Strand st : strands) if (st.style != null) styled++;
        for (int tries = 0; tries < 6; tries++) {                                  // (SSJ2 always stands up clearly more than SSJ: a take that doesn't is straightened)
            for (Strand st : strands) {
                if (st.style == null) continue;
                var out = new org.joml.Vector3f(st.hx, 0F, st.hz);
                if (out.length() < 0.6F) out.set(0F, 0F, 1F);
                out.normalize();
                ssj2(st, out, fan, lean, twist, jag, scale);
            }
            if (bang && styled >= 8) pickBang();                                   // (short hair, a few spikes: no bang - it'd be a big share of it hanging down)
            float[] up = ssjUprightForTest();
            if (up[1] >= up[0] + 0.12F) break;
            fan *= 0.6F; lean *= 0.6F; twist *= 0.6F; jag *= 0.6F;
            if (tries >= 2) bang = false;
        }
        SSJ2_LOOKS.put(who, String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f %.2f %.2f %s", fan, lean, twist, jag, scale, bang));
    }

    private static org.joml.Quaternionf towards(org.joml.Quaternionf base, org.joml.Vector3f from, org.joml.Vector3f to) {
        return new org.joml.Quaternionf().rotationTo(from, to.normalize()).mul(base);
    }

    /** Set when the hair is the head's own locks, found by collectHeadHair (everyone but Mikiko, Rhalix and Kyrie). */
    private boolean headHair;

    /** Its own hair that styles for the Super Saiyan forms (a hair part, Kyrie's strands, or its head's own locks): no extra form mane over it. */
    public boolean ownHair() { return hair != null || headHair; }

    /** (Tests) hair locks found on the head, and how many pieces were left out as not hair (horns, hair clips...). */
    public int headLocks, headLeftOut;

    /** A lock longer than this (model units) is long hair: it doesn't stand up for the forms. */
    static final float LONG_LOCK = 9F;
    /** (Tests) long locks left hanging. */
    public int headLong;

    /** A lock's length: its longest piece. */
    private static float lockLength(JsonObject node) {
        float m = 0F;
        if (node.has("cubes")) for (JsonElement ce : node.getAsJsonArray("cubes")) {
            if (!ce.isJsonObject() || !ce.getAsJsonObject().has("size")) continue;
            for (float v : floats(ce.getAsJsonObject().getAsJsonArray("size"))) m = Math.max(m, v);
        }
        return m;
    }

    /** How far (RGB) a lock's colour may be from the hair's to count as hair. */
    static final float HAIR_COLOUR_REACH = 110F;

    /**
     * The Super Saiyan hairstyles for every character (the user, Dec 2026 - and any made later): a character whose hair
     * is its head's own locks (rotated pieces on the head - our hair tool's locks and spikes) gets them styled like
     * Mikiko's and Rhalix's: the ones rooted on top of the head (above the eyes) are its hair. Pieces far from the hair's
     * colour (Ai Oni's horns, Yuri's hair clip) are left as they are - unless that would leave out a lot (two-tone hair).
     */
    private void collectHeadHair(JsonObject json, String path) {
        JsonObject bones = json.getAsJsonObject("bones");
        JsonObject hd = bones == null ? null : bones.getAsJsonObject("head");
        if (hd == null || !hd.has("children")) return;
        int size = json.has("texture_size") ? json.get("texture_size").getAsInt() : 256;
        String name = path.substring(path.lastIndexOf('/') + 1).replace(".json", "");
        com.mojang.blaze3d.platform.NativeImage tex = sheet(name + "_details"), mask = sheet(name + "_details_hairmask");
        if (mask != null && tex != null && (mask.getWidth() != tex.getWidth() || mask.getHeight() != tex.getHeight())) { mask.close(); mask = null; }
        java.util.Set<String> notHair = NOT_HAIR.getOrDefault(name, java.util.Set.of());
        try {
            java.util.List<String> names = new java.util.ArrayList<>();
            java.util.List<Float> lens = new java.util.ArrayList<>();
            java.util.List<float[]> cols = new java.util.ArrayList<>();               // {r, g, b, pixels, share on the hair mask}
            for (JsonElement e : hd.getAsJsonArray("children")) {
                if (!e.isJsonObject()) continue;
                JsonObject c = e.getAsJsonObject();
                if (!c.has("name") || !c.has("pivot")) continue;
                float[] pv = floats(c.getAsJsonArray("pivot"));
                if (pv.length < 3 || pv[1] >= -5F) continue;                          // (on top of the head: hair - below it, glasses, a mouth stick...)
                String nm = c.get("name").getAsString();
                if (!head.hasChild(nm)) continue;
                if (notHair.contains(nm)) { headLeftOut++; continue; }
                names.add(nm);
                lens.add(lockLength(c));
                float[] col = new float[6];
                if (tex != null) lockColour(c, tex, mask, tex.getWidth() / (float) size, col);
                if (col[3] > 0F) { col[0] /= col[3]; col[1] /= col[3]; col[2] /= col[3]; col[4] /= col[3]; }   // (sums -> its mean colour, its share on the mask)
                cols.add(col);
            }
            if (names.isEmpty()) return;
            boolean[] keep = new boolean[names.size()];
            java.util.Arrays.fill(keep, true);
            float total = 0F;
            for (float[] c : cols) total += c[3];
            if (total > 0F) {
                for (int it = 0; it < 3; it++) {                                      // the hair's colour: the weighted mean of what's kept, refined
                    float r = 0, g = 0, b = 0, n = 0;
                    for (int k = 0; k < cols.size(); k++) if (keep[k]) { float[] c = cols.get(k); r += c[0] * c[3]; g += c[1] * c[3]; b += c[2] * c[3]; n += c[3]; }
                    if (n <= 0F) break;
                    r /= n; g /= n; b /= n;
                    float[] hm = hsv(r, g, b);
                    for (int k = 0; k < cols.size(); k++) {
                        float[] c = cols.get(k);
                        if (c[3] <= 0F) continue;
                        float dr = c[0] - r, dg = c[1] - g, db = c[2] - b;
                        if (Math.sqrt(dr * dr + dg * dg + db * db) <= HAIR_COLOUR_REACH || c[4] >= 0.5F) { keep[k] = true; continue; }   // (near the hair's colour, or on its hair mask)
                        float[] hc = hsv(c[0], c[1], c[2]);
                        float dh = Math.abs(hc[0] - hm[0]); dh = Math.min(dh, 1F - dh) * 360F;
                        keep[k] = hc[1] > 0.25F && hm[1] > 0.25F && dh < 25F && hc[2] > hm[2];   // (the same colour, lighter: highlights, two-tone tips - Kate's, Zane's)
                    }
                }
                float out = 0F;
                for (int k = 0; k < cols.size(); k++) if (!keep[k]) out += cols.get(k)[3];
                if (out > total * 0.25F) java.util.Arrays.fill(keep, true);            // (a lot left out: it's two-tone hair, all of it)
            }
            java.util.Map<String, Strand> byRoot = new java.util.HashMap<>();
            java.util.Map<ModelPart, Float> partLen = new java.util.IdentityHashMap<>();
            int first = strands.size();
            for (int k = 0; k < names.size(); k++) {
                if (!keep[k]) { headLeftOut++; continue; }
                ModelPart part = head.getChild(names.get(k));
                partLen.put(part, lens.get(k));
                strandPart(part, byRoot);
                headLocks++;
            }
            for (int k = first; k < strands.size(); k++) {                            // long hair (a ponytail, locks to the waist) stays down: only the short locks spike up
                Strand st = strands.get(k);
                float len = 0F;
                for (ModelPart part : st.parts) len += partLen.getOrDefault(part, 0F);
                if (len > LONG_LOCK) { st.style = null; headLong++; }
            }
            if (headLocks > 0) { headHair = true; pickBang(); }
        } finally {
            if (tex != null) tex.close();
            if (mask != null) mask.close();
        }
    }

    /** Pieces on top of the head that aren't hair though they're the hair's colour: demon forms' horns. */
    static final java.util.Map<String, java.util.Set<String>> NOT_HAIR = java.util.Map.of(
            "demon_barry", java.util.Set.of("n48", "n49", "n50", "n51", "n52", "n53"),
            "lexy_s3fused", java.util.Set.of("n27", "n28", "n29", "n30", "n31", "n32"),
            "persephone_demon", java.util.Set.of("n33", "n34", "n35", "n36", "n37", "n38"));

    /** {hue 0-1, saturation, value} of a colour (0-255 channels). */
    static float[] hsv(float r, float g, float b) {
        float mx = Math.max(r, Math.max(g, b)), mn = Math.min(r, Math.min(g, b)), d = mx - mn;
        float h = 0F;
        if (d > 0F) {
            if (mx == r) h = ((g - b) / d) % 6F;
            else if (mx == g) h = (b - r) / d + 2F;
            else h = (r - g) / d + 4F;
            h /= 6F;
            if (h < 0F) h += 1F;
        }
        return new float[]{h, mx <= 0F ? 0F : d / mx, mx / 255F};
    }

    /** A character texture sheet (textures/entity/character/<name>.png), or null. */
    private static com.mojang.blaze3d.platform.NativeImage sheet(String name) {
        try (InputStream in = DetailModel.class.getResourceAsStream("/assets/" + XenoWarriors.MOD_ID + "/textures/entity/character/" + name + ".png")) {
            return in == null ? null : com.mojang.blaze3d.platform.NativeImage.read(in);
        } catch (Exception e) { return null; }
    }

    /** A lock's colour on the details sheet (its pieces' faces), added into {r, g, b, pixels, on the hair mask}. */
    private static void lockColour(JsonObject node, com.mojang.blaze3d.platform.NativeImage tex, com.mojang.blaze3d.platform.NativeImage mask, float px, float[] out) {
        if (node.has("cubes")) for (JsonElement ce : node.getAsJsonArray("cubes")) {
            if (!ce.isJsonObject()) continue;
            JsonObject cube = ce.getAsJsonObject();
            if (!cube.has("uv") || !cube.get("uv").isJsonArray() || !cube.has("size")) continue;
            float[] uv = floats(cube.getAsJsonArray("uv")), sz = floats(cube.getAsJsonArray("size"));
            if (uv.length < 2 || sz.length < 3) continue;
            int x0 = (int) Math.floor(uv[0] * px), y0 = (int) Math.floor(uv[1] * px);
            int x1 = (int) Math.ceil((uv[0] + 2 * (sz[2] + sz[0])) * px), y1 = (int) Math.ceil((uv[1] + sz[2] + sz[1]) * px);
            for (int y = Math.max(0, y0); y < Math.min(tex.getHeight(), y1); y++)
                for (int x = Math.max(0, x0); x < Math.min(tex.getWidth(), x1); x++) {
                    int c = tex.getPixelRGBA(x, y);                                   // (ABGR)
                    if ((c >>> 24) < 100) continue;
                    out[0] += c & 255; out[1] += (c >> 8) & 255; out[2] += (c >> 16) & 255; out[3]++;
                    if (mask != null && (mask.getPixelRGBA(x, y) >>> 24) > 100) out[4]++;
                }
        }
        if (node.has("children")) for (JsonElement ch : node.getAsJsonArray("children")) if (ch.isJsonObject()) lockColour(ch.getAsJsonObject(), tex, mask, px, out);
    }

    /** SSJ2's single bang: the front-most lock hangs down over the forehead. */
    private void pickBang() {
        Strand best = null;
        float bestScore = Float.MAX_VALUE;
        for (Strand st : strands) {
            if (st.style == null) continue;
            ModelPart p = st.parts.get(0);
            if (p.z > -3.5F) continue;
            float score = p.z + Math.abs(p.x + 0.8F) * 0.4F;
            if (score < bestScore) { bestScore = score; best = st; }
        }
        if (best == null) return;
        var dir = best.base.transform(new org.joml.Vector3f(0F, -1F, 0F));
        best.style[2] = towards(best.base, dir, new org.joml.Vector3f(0.15F, 1F, -0.45F));
        best.scale[2] = 1.15F;
    }

    /**
     * Blows the hair back and makes it flutter.
     * @param stream  how far back it's pushed (radians) - more running, most flying
     * @param flutter how much it flaps around
     */
    public void animateHair(float stream, float flutter, float age) {
        animateHair(stream, flutter, age, 0, 0F);
    }

    private int lastStyle;
    private float lastWeight = -1F;
    private static final org.joml.Quaternionf STYLED = new org.joml.Quaternionf();

    /**
     * @param style  0 normal, 1 Super Saiyan, 2 Super Saiyan 2, 3 Super Saiyan 3, 4 Super Saiyan 4
     * @param weight 0..1 how far into that style the hair is (it rises when transforming)
     */
    public void animateHair(float stream, float flutter, float age, int style, float weight) {
        if (strands.isEmpty()) return;
        boolean styling = style > 0 && style < 5 && weight > 0.004F;
        if (!styling && stream < 0.004F && flutter < 0.004F) {
            if (hairMoved) {
                for (Strand s : strands) for (ModelPart p : s.parts) {
                    p.xRot = s.baseX; p.yRot = s.baseY; p.zRot = s.baseZ; p.yScale = 1F; p.z = s.pivotZ;
                }
                hairMoved = false;
            }
            return;
        }
        // same frame as last time (e.g. the armor/shadow passes): nothing changed
        if (hairMoved && age == lastAge && stream == lastStream && flutter == lastFlutter
                && style == lastStyle && weight == lastWeight) return;
        lastAge = age;
        lastStream = stream;
        lastFlutter = flutter;
        lastStyle = style;
        lastWeight = weight;
        hairMoved = true;
        if (styling) {
            // spiked hair is stiff: the wind barely moves it (long SSJ3 hair still sways, the SSJ4 mane a little)
            float stiff = style == 3 ? 0.4F : style == 4 ? 0.55F : 0.75F;
            stream *= 1F - stiff * weight;
            flutter *= 1F - stiff * 0.6F * weight;
        }
        for (Strand s : strands) {
            org.joml.Quaternionf base = s.base;
            float scale = 1F, pz = s.pivotZ;
            if (styling && s.style != null) {
                if (style == 3) pz += s.back3 * weight;
                else if (style == 4) pz += s.back4 * weight;
                base = STYLED.set(s.base).slerp(s.style[style], weight);
                scale = 1F + (s.scale[style] - 1F) * weight;
            }
            float a = stream + Mth.sin(age * 0.55F + s.phase) * flutter;
            float b = Mth.sin(age * 0.43F + s.phase * 1.7F) * flutter * 0.6F;
            DELTA.rotationAxis(a, s.back).mul(TMP.rotationAxis(b, s.side));
            DELTA.mul(base, OUT);
            // quaternion -> Z-Y-X angles (the order the game uses), straight from the components
            float x = OUT.x, y = OUT.y, z = OUT.z, w = OUT.w;
            float sy = Mth.clamp(2F * (w * y - x * z), -1F, 1F);
            float yRot = (float) Math.asin(sy);
            float xRot = (float) Mth.atan2(2F * (w * x + y * z), 1F - 2F * (x * x + y * y));
            float zRot = (float) Mth.atan2(2F * (w * z + x * y), 1F - 2F * (y * y + z * z));
            for (ModelPart p : s.parts) {
                p.xRot = xRot;
                p.yRot = yRot;
                p.zRot = zRot;
                p.yScale = scale;
                p.z = pz;
            }
        }
    }


    /**
     * The coat tails swing with the legs (pushed ahead of a leg stepping forward, out of the way of one kicking back,
     * so the legs never poke through) and stream back and flap when he runs or flies.
     * @param stream how far the wind pushes them back (radians), flutter how much they flap
     */
    public void animateCoat(float rightLeg, float leftLeg, float stream, float flutter, float age, boolean sitting) {
        animateCoat(rightLeg, leftLeg, 0F, 0F, stream, flutter, age, sitting);
    }

    /** As above, also clearing legs kicked out to the side (rightOut / leftOut = how far each leg swings outward). */
    public void animateCoat(float rightLeg, float leftLeg, float rightOut, float leftOut, float stream, float flutter, float age, boolean sitting) {
        if (coatBack == null) return;
        float ro = Math.max(0F, rightOut), lo = Math.max(0F, leftOut);
        float fr = Math.min(0F, rightLeg), fl = Math.min(0F, leftLeg);           // legs forward (negative = forward)
        float br = Math.max(0F, rightLeg), bl = Math.max(0F, leftLeg);           // legs back
        float f1 = Mth.sin(age * 0.6F) * flutter, f2 = Mth.sin(age * 0.6F + 1.7F) * flutter, f3 = Mth.sin(age * 0.47F + 0.9F) * flutter;
        // front flaps ride on the thigh in front of them, a touch further so the knee stays behind the cloth
        // (high kicks: the flap lifts further still so the boot and shin stay under it)
        float hr = Math.max(0F, -rightLeg - 1F) * 0.25F, hl = Math.max(0F, -leftLeg - 1F) * 0.25F;
        if (coatFrontR != null) { coatFrontR.xRot = fr * 1.08F - hr - 0.04F + stream * 0.35F + f1 * 0.6F; coatFrontR.zRot = 0.03F + ro * 1.05F; }
        if (coatFrontL != null) { coatFrontL.xRot = fl * 1.08F - hl - 0.04F + stream * 0.35F + f2 * 0.6F; coatFrontL.zRot = -0.03F - lo * 1.05F; }
        // sides follow their leg either way, flared out a little to clear the hips
        if (coatSideR != null) {
            coatSideR.xRot = rightLeg * 0.6F + stream * 0.6F + f2 * 0.5F;
            coatSideR.zRot = 0.1F + Math.abs(rightLeg) * 0.12F + stream * 0.15F + ro * 1.15F;     // side kicks: out of the way
        }
        if (coatSideL != null) {
            coatSideL.xRot = leftLeg * 0.6F + stream * 0.6F + f1 * 0.5F;
            coatSideL.zRot = -0.1F - Math.abs(leftLeg) * 0.12F - stream * 0.15F - lo * 1.15F;
        }
        // the back tail hangs from the waist: kicked out by whichever leg swings back, blown back by the wind
        float back = Math.max(br, bl) * 1.05F + 0.04F + stream * 1.3F + f3 * 1.1F;
        if (sitting) back = Math.max(back, 0.35F);
        coatBack.xRot = back;
    }

    private float[][] coatRest;

    /**
     * The coat hangs from the waist, below where the torso twists: when the body turns (a punch, a cut), the tails stay
     * lined up with the legs instead of swinging round with the chest - otherwise the legs go straight through them.
     * Call after {@link #animateCoat} with the body's yaw.
     */
    public void untwistCoat(float bodyYaw) {
        if (coatBack == null) return;
        ModelPart[] parts = {coatBack, coatFrontR, coatFrontL, coatSideR, coatSideL};
        if (coatRest == null) {
            coatRest = new float[parts.length][];
            for (int i = 0; i < parts.length; i++) if (parts[i] != null) coatRest[i] = new float[]{parts[i].x, parts[i].y, parts[i].z};
        }
        float a = -bodyYaw * 0.85F;
        float c = Mth.cos(a), sn = Mth.sin(a);
        for (int i = 0; i < parts.length; i++) {
            ModelPart q = parts[i];
            if (q == null || coatRest[i] == null) continue;
            float x = coatRest[i][0], z = coatRest[i][2];
            q.x = x * c + z * sn;
            q.z = -x * sn + z * c;
            q.yRot = a;
        }
    }

    /** Bends this model's elbows and knees like the player model's (see LimbBend). */
    public void copyBends(net.minecraft.client.model.HumanoidModel<?> parent) {
        com.xenowarriors.client.LimbBend.copy(parent.rightArm, rightArm);
        com.xenowarriors.client.LimbBend.copy(parent.leftArm, leftArm);
        com.xenowarriors.client.LimbBend.copy(parent.rightLeg, rightLeg);
        com.xenowarriors.client.LimbBend.copy(parent.leftLeg, leftLeg);
    }

    private static ModelPart childOrNull(ModelPart part, String name) {
        try {
            return part.getChild(name);
        } catch (java.util.NoSuchElementException e) {
            return null;
        }
    }

    /** Chase's swords: on his back, unless he's holding one of them (Ash to Ash / Dust to Dust). */
    public void backSwords(net.minecraft.world.entity.LivingEntity e) {
        if (backSwords != null) backSwords.visible = !swordsDrawn(e);
    }

    public static boolean swordsDrawn(net.minecraft.world.entity.LivingEntity e) {
        if (e == null) return false;
        for (net.minecraft.world.item.ItemStack s : new net.minecraft.world.item.ItemStack[]{e.getMainHandItem(), e.getOffhandItem()})
            if (s.is(com.xenowarriors.item.ModItems.ASH_TO_ASH.get()) || s.is(com.xenowarriors.item.ModItems.DUST_TO_DUST.get())) return true;
        return false;
    }

    public boolean hasWings() {
        return rightWing != null && leftWing != null;
    }

    /** Show/hide the wings and flap them (big flaps in the air, a slow sway otherwise). */
    public void setupWings(boolean visible, boolean flapping, float ageInTicks) {
        setupWings(visible, flapping, ageInTicks, 0F);
    }

    /**
     * @param spread 0..1 - opens the wings out flat and wide (Kishi cast in the air), replacing the
     *               flap with a slow, heavy beat.
     */
    public void setupWings(boolean visible, boolean flapping, float ageInTicks, float spread) {
        if (!hasWings()) return;
        rightWing.visible = visible;
        leftWing.visible = visible;
        float flap = flapping ? (float) Math.sin(ageInTicks * 0.35F) * 0.28F : (float) Math.sin(ageInTicks * 0.08F) * 0.05F;
        float sweep = flapping ? (float) Math.cos(ageInTicks * 0.35F) * 0.12F : 0F;
        float slow = (float) Math.sin(ageInTicks * 0.15F) * 0.06F;
        flap += (slow - flap) * spread;
        sweep *= 1F - spread;
        rightWing.zRot = rightWingZ + flap;
        leftWing.zRot = leftWingZ - flap;
        // rest pose sweeps the wings back; spreading swings them out to the sides
        rightWing.yRot = (rightWingY + sweep) * (1F - spread);
        leftWing.yRot = (leftWingY - sweep) * (1F - spread);
    }

    /**
     * Full wing pose.
     * @param grow   0..1 how far out the wings are (they grow from his back when taken out)
     * @param flap   up/down beat (radians, + = up)
     * @param tuck   0..1 extra fold back along his back (resting on the ground)
     * @param sweep  forward/back swing of the beat
     * @param spread 0..1 opened out flat and wide
     */
    public void poseWings(boolean visible, float grow, float flap, float tuck, float sweep, float spread) {
        if (!hasWings()) return;
        boolean show = visible && grow > 0.01F;
        rightWing.visible = show;
        leftWing.visible = show;
        float g = Math.max(0.01F, grow);
        for (ModelPart w : new ModelPart[]{rightWing, leftWing}) {
            w.xScale = g;
            w.yScale = g;
            w.zScale = g;
        }
        rightWing.zRot = rightWingZ + flap;
        leftWing.zRot = leftWingZ - flap;
        rightWing.yRot = (rightWingY * (1F + tuck) + sweep) * (1F - spread);
        leftWing.yRot = (leftWingY * (1F + tuck) - sweep) * (1F - spread);
    }

    // ---------------------------------------------------------------- outfits worn over the character (DragonMineZ gis)

    private final java.util.List<ModelPart> hidden = new java.util.ArrayList<>();

    /**
     * Hides this outfit's own clothes where another outfit covers him (so nothing pokes through it): the torso
     * (coat, shirt, belt - not the wings), the arms, the legs. Call {@link #showOutfit()} after drawing.
     */
    public void hideOutfit(boolean torso, boolean arms, boolean legs) {
        hidden.clear();
        if (torso) {
            java.util.Set<ModelPart> keep = new java.util.HashSet<>();
            if (rightWing != null) rightWing.getAllParts().forEach(keep::add);
            if (leftWing != null) leftWing.getAllParts().forEach(keep::add);
            body.skipDraw = true;
            body.getAllParts().forEach(p -> {
                if (p != body && !keep.contains(p) && p.visible) { p.visible = false; hidden.add(p); }
            });
        }
        if (torso) for (ModelPart p : new ModelPart[]{hoodUp, hoodDown})          // (his hood goes with the top)
            if (p != null && p.visible) { p.visible = false; hidden.add(p); }
        if (arms) for (ModelPart p : new ModelPart[]{rightArm, leftArm}) if (p.visible) { p.visible = false; hidden.add(p); }
        if (legs) for (ModelPart p : new ModelPart[]{rightLeg, leftLeg}) if (p.visible) { p.visible = false; hidden.add(p); }
    }

    public void showOutfit() {
        for (ModelPart p : hidden) p.visible = true;
        hidden.clear();
        body.skipDraw = false;
    }

    /** Loads the detail model for a character, or returns null if it has none. */
    public static DetailModel load(CharacterType type) {
        return loadPath("/assets/" + XenoWarriors.MOD_ID + "/models/detail/" + type.getId() + ".json");
    }

    /** Loads any model file in the same format (e.g. a character's armor pieces); null if missing. */
    /** Loading for Epic Fight's baker: limbs left whole (it bends knees and elbows itself). */
    private static boolean wholeLimbs;
    /** Set while loading a cel-outline copy: every cube grows by this much. */
    private static float inflate;
    String sourcePath;
    private boolean sourceWhole;

    /** An inflated copy of this model for the cel-shading outline (null if it can't be rebuilt). */
    public DetailModel outlineCopy() {
        if (sourcePath == null) return null;
        boolean w = wholeLimbs; float i = inflate;
        wholeLimbs = sourceWhole; inflate = com.xenowarriors.client.cel.CelOutline.DETAIL;
        try { return loadPath(sourcePath); } finally { wholeLimbs = w; inflate = i; }
    }

    /** Loading a girl's model: her outfit is refit to the girls' body (see FemaleBody). */
    private static boolean female;
    /** Loading for Epic Fight's skinned body (see loadForEpicFight). */
    private static boolean efBody;

    /**
     * The model fitted to Epic Fight's body instead of ours: a girl's clothes keep their plain shape (Epic Fight's body
     * has no narrowed waist or slimmer legs - the narrowed clothes sank into it: Kaeru's apron and its emblem), only
     * the arms stay slim (its slim-arm body).
     */
    public static DetailModel loadForEpicFight(String path) {
        efBody = true;
        try { return loadPath(path); } finally { efBody = false; }
    }
    /** The current cube's refit: shift x/z and shrink x/z (applied as a deformation, so the texture still lines up). */
    private static float curDX, curDZ, curGX, curGZ;

    private static net.minecraft.client.model.geom.builders.CubeDeformation def() {
        return new net.minecraft.client.model.geom.builders.CubeDeformation(inflate + curGX, inflate, inflate + curGZ);
    }

    private static net.minecraft.client.model.geom.builders.CubeDeformation def(float extra) {
        return new net.minecraft.client.model.geom.builders.CubeDeformation(extra + curGX, extra, extra + curGZ);
    }

    /** Scales a cube about x = ex (and z about 0) by sx / sz without touching its texture: a shift plus a shrink. */
    private static void refit(float[] f, float[] sz, float ex, float sx, float sz2) {
        float cx = f[0] + sz[0] / 2F, cz = f[2] + sz[2] / 2F;
        curDX = (ex + (cx - ex) * sx) - cx;
        curDZ = cz * sz2 - cz;
        curGX = -(sz[0] / 2F) * (1F - sx);
        curGZ = -(sz[2] / 2F) * (1F - sz2);
    }

    private static void noRefit() { curDX = curDZ = curGX = curGZ = 0F; }

    /** A girl's limb: arms 3 wide (shrunk toward the body) and 3 deep, legs a little thinner. */
    private static void limbRefit(String bone, float[] f, float[] sz) {
        if (!female) { noRefit(); return; }
        if (efBody && !bone.endsWith("_arm")) { noRefit(); return; }       // (Epic Fight's body: only its arms are slim)
        switch (bone) {
            case "right_arm" -> refit(f, sz, 1F, com.xenowarriors.client.FemaleBody.ARM_X, com.xenowarriors.client.FemaleBody.ARM_Z);
            case "left_arm" -> refit(f, sz, -1F, com.xenowarriors.client.FemaleBody.ARM_X, com.xenowarriors.client.FemaleBody.ARM_Z);
            case "right_leg", "left_leg" -> refit(f, sz, 0F, 1F, com.xenowarriors.client.FemaleBody.LEG_Z);
            default -> noRefit();
        }
    }

    /** A girl's body: everything between the chest and the hips draws in to her waist (cubes crossing it are cut). */
    private static CubeListBuilder femaleBody(JsonObject node) {
        CubeListBuilder builder = CubeListBuilder.create();
        float w0 = com.xenowarriors.client.FemaleBody.WAIST_TOP, w1 = com.xenowarriors.client.FemaleBody.WAIST_BOTTOM;
        for (JsonElement el : node.getAsJsonArray("cubes")) {
            JsonObject c = el.getAsJsonObject();
            float[] uv = floats(c.getAsJsonArray("uv"));
            float[] f = floats(c.getAsJsonArray("from"));
            float[] sz = floats(c.getAsJsonArray("size"));
            int u = (int) uv[0], v = (int) uv[1];
            // thin plates (logos, buttons, trims) stay whole and where they are when they sit near the hips, so a
            // logo across the waistline isn't broken in two (it just stands a hair proud of the narrowed shell)
            boolean plate = sz[2] <= 0.3F || sz[0] <= 0.3F;
            // a long plate down the front (a lab coat's front panels, its lapels): cut at the bust and the waist, so the
            // part over the chest rides out over her bust and only the part at the waist draws in (as one piece its middle
            // sat in the waist, pulling the whole panel in behind her chest)
            if (plate && f[2] + sz[2] < -1.9F && sz[1] > 4F && f[1] < 3F && f[1] + sz[1] > 5F) {
                frontPanel(builder, u, v, f, sz, w0, w1);
                continue;
            }
            if (plate) {
                float mid = f[1] + sz[1] / 2F;
                if (mid > w0 && mid < w1) refit(f, sz, 0F, com.xenowarriors.client.FemaleBody.WAIST_X, com.xenowarriors.client.FemaleBody.WAIST_Z);
                else noRefit();
                // logos and trims on the front of the chest ride out on the bust (so it doesn't cover them)
                if (f[2] + sz[2] < -1.9F && mid > 1.0F && mid < 5.2F) curDZ -= com.xenowarriors.client.FemaleBody.BUST_OUT;
                builder.texOffs(u, v).addBox(f[0] + curDX, f[1], f[2] + curDZ, sz[0], sz[1], sz[2], def());
                continue;
            }
            // pieces {top, bottom, texture shift}
            java.util.List<float[]> seg = new java.util.ArrayList<>();
            seg.add(new float[]{f[1], f[1] + sz[1], 0F});
            for (float b : new float[]{w0, w1}) {
                java.util.List<float[]> next = new java.util.ArrayList<>();
                for (float[] q : seg) {
                    int k = Math.round(b - q[0]);
                    if (q[0] < b - 0.9F && q[1] > b + 0.9F && k >= 1 && q[0] + k < q[1] - 0.5F) {
                        next.add(new float[]{q[0], q[0] + k, q[2]});
                        next.add(new float[]{q[0] + k, q[1], q[2] + k});
                    } else next.add(q);
                }
                seg = next;
            }
            for (int i = 0; i < seg.size(); i++) {
                float[] q = seg.get(i);
                float mid = (q[0] + q[1]) / 2F;
                if (mid > w0 && mid < w1) refit(f, sz, 0F, com.xenowarriors.client.FemaleBody.WAIST_X, com.xenowarriors.client.FemaleBody.WAIST_Z);
                else noRefit();
                builder.texOffs(u, v + (int) q[2]).addBox(f[0] + curDX, q[0], f[2] + curDZ, sz[0], q[1] - q[0], sz[2], def());
                if (i == seg.size() - 1 && q[2] > 0F)          // its real underside (the cut piece's own would be off)
                    builder.texOffs(u, v).addBox(f[0] + curDX, q[1] - 0.02F, f[2] + curDZ, sz[0], 0.02F, sz[2], def());
            }
        }
        noRefit();
        return builder;
    }

    /** See femaleBody: a front panel cut where the bust starts and ends and at the waist, each piece placed for its height. */
    private static void frontPanel(CubeListBuilder builder, int u, int v, float[] f, float[] sz, float w0, float w1) {
        float top = f[1], bottom = f[1] + sz[1];
        java.util.List<Integer> cuts = new java.util.ArrayList<>();
        for (float b : new float[]{1.6F, 4.6F, w0, w1}) {
            int k = Math.round(b - top);                       // whole pixels, so the texture lines up
            if (k >= 1 && top + k < bottom - 0.5F && !cuts.contains(k)) cuts.add(k);
        }
        java.util.Collections.sort(cuts);
        cuts.add(-1);
        float prevZ = Float.NaN, prevDX = 0F;
        int start = 0;
        for (int c : cuts) {
            float y0 = top + start, y1 = c < 0 ? bottom : top + c;
            float mid = (y0 + y1) / 2F;
            if (mid > 1.2F && mid < 4.9F) { noRefit(); curDZ = -com.xenowarriors.client.FemaleBody.BUST_OUT; }
            else if (mid > w0 && mid < w1) refit(f, sz, 0F, com.xenowarriors.client.FemaleBody.WAIST_X, com.xenowarriors.client.FemaleBody.WAIST_Z);
            else noRefit();
            builder.texOffs(u, v + start).addBox(f[0] + curDX, y0, f[2] + curDZ, sz[0], y1 - y0, sz[2], def());
            float z = f[2] + curDZ;
            if (!Float.isNaN(prevZ) && Math.abs(z - prevZ) > 0.05F && sz[0] >= 1.5F) {
                // close the step between the two pieces (seen from the side it would be a gap)
                float zs = Math.min(z, prevZ), ze = Math.max(z, prevZ) + sz[2];
                float x0 = f[0] + Math.min(curDX, prevDX);
                builder.texOffs(u, v + start).addBox(x0, y0 - 0.06F, zs, sz[0], 0.12F, ze - zs, def(0F));
            }
            prevZ = z; prevDX = curDX;
            start = c;
        }
        noRefit();
    }

    public static DetailModel loadWhole(String path) {
        wholeLimbs = true;
        try {
            return loadPath(path);
        } finally {
            wholeLimbs = false;
        }
    }

    public static DetailModel loadPath(String path) {
        try (InputStream in = DetailModel.class.getResourceAsStream(path)) {
            if (in == null) return null;
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            int size = json.get("texture_size").getAsInt();
            female = com.xenowarriors.client.FemaleBody.model(path);
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition rootDef = mesh.getRoot();
            for (Map.Entry<String, JsonElement> bone : json.getAsJsonObject("bones").entrySet()) {
                JsonObject b = bone.getValue().getAsJsonObject();
                float[] p = floats(b.getAsJsonArray("pivot"));
                float split = wholeLimbs ? 0F : com.xenowarriors.client.LimbBend.splitY(bone.getKey());
                if (split > 0F) {
                    limb(rootDef, bone.getKey(), b, p, split);
                    continue;
                }
                CubeListBuilder own = female && !efBody && bone.getKey().equals("body") ? femaleBody(b) : limbCubes(bone.getKey(), b);
                PartDefinition part = rootDef.addOrReplaceChild(bone.getKey(), own, PartPose.offset(p[0], p[1], p[2]));
                children(part, b);
            }
            DetailModel model = new DetailModel(LayerDefinition.create(mesh, size, size).bakeRoot());
            model.sourcePath = path;
            if ((path.endsWith("/kyrie.json") || path.endsWith("/kyrie_s2.json")) && model.hair == null) model.collectStrands(model.head);   // (Kyrie's hair is the head's own strands: they style for forms and blow in the wind too)
            else if (model.hair == null && model.strands.isEmpty() && path.contains("/models/detail/") && !path.contains("/detail/npc/"))
                model.collectHeadHair(json, path);                                    // (everyone else: their head's own locks - see collectHeadHair)
            model.ssj2Variant(path.substring(path.lastIndexOf('/') + 1).replace(".json", ""));       // (Super Saiyan 2: their own take on it)
            model.sourceWhole = wholeLimbs;
            if (json.has("face")) {
                JsonObject face = json.getAsJsonObject("face");
                int faceSize = face.get("texture_size").getAsInt();
                float[] uv = floats(face.getAsJsonArray("uv"));
                float[] f = floats(face.getAsJsonArray("from"));
                float[] sz = floats(face.getAsJsonArray("size"));
                MeshDefinition faceMesh = new MeshDefinition();
                faceMesh.getRoot().addOrReplaceChild("head",
                        CubeListBuilder.create().texOffs((int) uv[0], (int) uv[1]).addBox(f[0], f[1], f[2], sz[0], sz[1], sz[2]),
                        PartPose.ZERO);
                model.faceRoot = LayerDefinition.create(faceMesh, faceSize, faceSize).bakeRoot();
                model.faceHead = model.faceRoot.getChild("head");
            }
            return model;
        } catch (Exception e) {
            XenoWarriors.LOGGER.error("Could not load model {}", path, e);
            return null;
        } finally {
            female = false;
            noRefit();
        }
    }

    /**
     * An arm or leg split at the elbow / knee: everything below goes in a child part that bends (see LimbBend).
     * A cube crossing the joint is cut in two at a whole pixel, with the lower half's texture shifted to match.
     */
    private static void limb(PartDefinition root, String name, JsonObject b, float[] p, float split) {
        CubeListBuilder upper = CubeListBuilder.create(), lower = CubeListBuilder.create();
        for (JsonElement el : b.getAsJsonArray("cubes")) {
            JsonObject c = el.getAsJsonObject();
            float[] uv = floats(c.getAsJsonArray("uv"));
            float[] f = floats(c.getAsJsonArray("from"));
            float[] sz = floats(c.getAsJsonArray("size"));
            int u = (int) uv[0], v = (int) uv[1];
            limbRefit(name, f, sz);
            f = new float[]{f[0] + curDX, f[1], f[2] + curDZ};
            float top = f[1], bottom = f[1] + sz[1];
            // (thin trim sitting just over the joint - a hem, a rim - stays with the upper half)
            if ((bottom <= split + 0.6F && (top + bottom) / 2F < split) || (top < split + 0.45F && bottom <= split + 0.75F)) {
                upper.texOffs(u, v).addBox(f[0], f[1], f[2], sz[0], sz[1], sz[2], def());
            } else if (top >= split - 0.6F) {
                lower.texOffs(u, v).addBox(f[0], f[1] - split, f[2], sz[0], sz[1], sz[2], def());
            } else {
                int h1 = Math.max(1, Math.round(split - top));            // whole pixels, so the texture lines up
                if (h1 >= sz[1] - 0.5F) {
                    upper.texOffs(u, v).addBox(f[0], f[1], f[2], sz[0], sz[1], sz[2], def());
                    continue;
                }
                upper.texOffs(u, v).addBox(f[0], f[1], f[2], sz[0], h1, sz[2], def());
                float y0 = top + h1 - split;
                lower.texOffs(u, v + h1).addBox(f[0], y0, f[2], sz[0], sz[1] - h1, sz[2], def());
                lower.texOffs(u, v).addBox(f[0], y0 + sz[1] - h1, f[2], sz[0], 0.02F, sz[2], def(0F));   // its real underside
                if (h1 >= 2 && sz[1] - h1 >= 2F) {
                    // joint piece across the cut, a hair thinner: fills the gap when the elbow / knee bends
                    lower.texOffs(u, v + h1 - 2).addBox(f[0], y0 - 2F, f[2], sz[0], 4F, sz[2],
                            def(-0.05F));
                }
            }
        }
        noRefit();
        PartDefinition up = root.addOrReplaceChild(name, upper, PartPose.offset(p[0], p[1], p[2]));
        PartDefinition low = up.addOrReplaceChild(com.xenowarriors.client.LimbBend.LOWER, lower, PartPose.offset(0F, split, 0F));
        for (JsonElement el : b.getAsJsonArray("children")) {
            JsonObject c = el.getAsJsonObject();
            float[] cp = floats(c.getAsJsonArray("pivot"));
            float[] r = floats(c.getAsJsonArray("rot"));
            boolean below = cp[1] >= split;
            PartDefinition part = (below ? low : up).addOrReplaceChild(c.get("name").getAsString(), cubes(c),
                    PartPose.offsetAndRotation(cp[0], below ? cp[1] - split : cp[1], cp[2], r[0], r[1], r[2]));
            children(part, c);
        }
    }

    private static void children(PartDefinition parent, JsonObject node) {
        for (JsonElement el : node.getAsJsonArray("children")) {
            JsonObject c = el.getAsJsonObject();
            float[] p = floats(c.getAsJsonArray("pivot"));
            float[] r = floats(c.getAsJsonArray("rot"));
            PartDefinition part = parent.addOrReplaceChild(c.get("name").getAsString(), cubes(c),
                    PartPose.offsetAndRotation(p[0], p[1], p[2], r[0], r[1], r[2]));
            children(part, c);
        }
    }

    /** A bone's own cubes when it isn't split (with a girl's limb refit). */
    private static CubeListBuilder limbCubes(String bone, JsonObject node) {
        CubeListBuilder builder = CubeListBuilder.create();
        for (JsonElement el : node.getAsJsonArray("cubes")) {
            JsonObject c = el.getAsJsonObject();
            float[] uv = floats(c.getAsJsonArray("uv"));
            float[] f = floats(c.getAsJsonArray("from"));
            float[] s = floats(c.getAsJsonArray("size"));
            limbRefit(bone, f, s);
            builder.texOffs((int) uv[0], (int) uv[1]).addBox(f[0] + curDX, f[1], f[2] + curDZ, s[0], s[1], s[2], def());
        }
        noRefit();
        return builder;
    }

    private static CubeListBuilder cubes(JsonObject node) {
        CubeListBuilder builder = CubeListBuilder.create();
        for (JsonElement el : node.getAsJsonArray("cubes")) {
            JsonObject c = el.getAsJsonObject();
            float[] uv = floats(c.getAsJsonArray("uv"));
            float[] f = floats(c.getAsJsonArray("from"));
            float[] s = floats(c.getAsJsonArray("size"));
            builder.texOffs((int) uv[0], (int) uv[1]).addBox(f[0], f[1], f[2], s[0], s[1], s[2], def());
        }
        return builder;
    }

    private static float[] floats(JsonArray array) {
        float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++) out[i] = array.get(i).getAsFloat();
        return out;
    }
}
