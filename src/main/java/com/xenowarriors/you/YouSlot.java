package com.xenowarriors.you;

import com.xenowarriors.character.Race;
import com.xenowarriors.ka.Element;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/**
 * One of a player's ten "You" characters: a warrior made in the creator that wears the player's own Minecraft skin.
 * Each slot has its own name, race and element (and, for Skylanders, a Lunar or Solar form); stats and skill loadouts
 * are kept per slot (see {@link com.xenowarriors.character.PlayerCharacter#key}).
 */
public final class YouSlot {
    public static final int SLOTS = 10;
    /** Skylander forms. */
    public static final int FORM_NONE = 0, FORM_LUNAR = 1, FORM_SOLAR = 2;

    public String name = "";
    public Race race = Race.HUMAN;
    public Element element = Element.FIRE;
    public int form = FORM_NONE;
    /** Demons: true while in their human form (no wings, no flight, no demon aura). */
    public boolean humanForm;
    /** A Government path taken (Humans only, for good - see YouPaths): none, Modified Human, Artificial Demon, Artificial Skylander. */
    public int path = PATH_NONE;
    /** A Demon (born or made) that awakened as a Devil (see YouDevil). */
    public boolean devil;
    /** Devil's Hunger: kills in demon form from Level 50 on (see YouDevil). */
    public int hunger;
    /** A second element, from an Element Crystal (null: none yet). */
    public Element element2;
    /** A born Skylander that ascended as an Angel (see YouAngel). */
    public boolean ascended;
    /** Skills it was taught (YouLearn), comma-separated ids: "kamatsu_norio", "blazing_wind", "moonfall". */
    public String learned = "";
    public boolean knows(String id) { return ("," + learned + ",").contains("," + id + ","); }
    /** A Skylander's Lunar / Solar path mastery (forms used at their own time of day, see YouAngel). */
    public int lunarM, solarM;
    /** Its own look: "" = your skin, "p:<name>" = that Minecraft player's skin, "f:<sha1>" = a skin file you added (see YouSkins). */
    public String skin = "";
    /** Its KA (a Ka id; "" = none), and whether it has had its one roll at Level 30 (1 in 3 get one - see YouKa). */
    public String ka = "";
    public boolean kaRolled;
    /** With DragonMineZ: drawn as its DragonMineZ character (race, hair, body and colours from DragonMineZ's own
     *  customization) instead of our look. Each character keeps its own DragonMineZ character (DmzPerCharacter). */
    public boolean dmzLook;
    /** Its own colour (menus, HUD, name), picked in the creator or on the slots screen; -1 = its element's colour. */
    public int colour = -1;
    /** A borrowed idle animation: the id of a character it has bond 100 with ("" = none; see YouIdles). */
    public String idle = "";
    /** With DragonMineZ and our look: its DragonMineZ hair drawn on its head too (styled in DragonMineZ's customization). */
    public boolean dmzHair;
    /**
     * Fox Kin: its tail (one of {@link #TAILS}) and colours (-1: the usual orange with a white tip). Skylanders: their
     * wings (one of {@link #WINGS}, -1: the usual ones for them) and each wing's colour (-1: the usual tint). Picked
     * once for free (see YouSlots, FEATURES) - after that, changing them takes a wish on the Dragon Balls ({@link #restyles}).
     */
    public int tail, tailColour = -1, tipColour = -1, wings = -1, wingL = -1, wingR = -1;
    /** The tail / wings have been picked once; wishes for changing them again, not used yet. */
    public boolean featuresSet;
    public int restyles;
    /** A character's outfit worn as a look ("" none; "mikiko", "ava_casual"... - see CharacterGear), over any armor. */
    public String look = "";
    /** A Demon (20%) or Artificial Demon (10%) born / made without wings (rolled once; characters made before keep theirs). */
    public boolean wingless;
    /** A Rebringer's borrowed blood: the race whose passives they have now ("" none), and when they took it. */
    public String blood = "";
    public long bloodAt;
    /**
     * A Distortion (race DISTORTION, distortion.Distortion): its kind (0 Vessel, 1 Spell Caster, 2 Corrupted Soul), its
     * face (one of client DistortionLooks' faces), its body / arms / legs colours (-1: pitch black), its hair (0 none, or
     * a preset) and the hair's colour (-1: black).
     */
    public int dkind;
    public String dface = "none";
    /** Its eyes: one of EYES (painted Distortion eyes, or "char:<id>": eyes like that Xeno Warriors character's), and their glow colour (-1: the eyes' own). */
    public String deye = "hollow";
    public int deyeCol = -1;
    public int dBody = -1, dArms = -1, dLegs = -1, dHair, dHairColour = -1;
    /** Its body and arm textures (0 plain: one of BODY_TEX / ARM_TEX). */
    public int dBodyTex, dArmTex;
    /** A Corrupted Soul possessing someone: "" none, "bot:<key>" a bot of yours, "npc:<name>" a person; their element (for its Bolt and Wave), and their look ("" none: a character id, or "npc:<skin>"). */
    public String possessing = "";
    public Element possEl;
    public String possLook = "";
    /** A Distortion's transformation on now (distortion.DistortionForms): 0 none, 1 White Skin, 2 State of Mind, 3 Demon Claw. */
    public int dform;
    /** A Corrupted Soul shown as its floating ball right now (set by the server: distortion.SoulFlight). */
    public boolean dball;

    /** The race of the blood a Rebringer has taken (null: none). */
    public Race bloodRace() { try { return blood.isEmpty() ? null : Race.valueOf(blood); } catch (IllegalArgumentException e) { return null; } }

    public static final String[] TAILS = {"Classic", "Fluffy", "Long", "Twin Tails", "Nine Tails"};
    /** The wing models a Skylander can wear (NpcRenderer "wing_" + id), and what they're called. */
    public static final String[] WINGS = {"angel", "angel_small", "falcon", "falcon_small", "hawk", "hawk_small", "butterfly", "crystal", "tech", "tattered"};
    public static final String[] WING_NAMES = {"Angel", "Small Angel", "Falcon", "Small Falcon", "Hawk", "Small Hawk", "Butterfly", "Crystal", "Tech", "Tattered"};

    /** Has a tail or wings to style: Fox Kin, or a Skylander (born or made, not an Angel or Devil). */
    public boolean foxTail() { return race == Race.FOX_KIN; }
    public boolean skyWings() { return skylander() && !angel() && !devil && !(path == PATH_DEMON); }
    public boolean styleable() { return foxTail() || skyWings(); }

    public static final int PATH_NONE = 0, PATH_MODIFIED = 1, PATH_DEMON = 2, PATH_SKYLANDER = 3;

    /** The race they are now: the one they were made as, changed by a Government path or a Devil's awakening. */
    public Race shown() {
        if (devil) return Race.DEVIL;
        if (ascended) return Race.ANGEL;
        return switch (path) {
            case PATH_MODIFIED -> Race.MODIFIED_HUMAN;
            case PATH_DEMON -> Race.ARTIFICIAL_DEMON;
            case PATH_SKYLANDER -> Race.ARTIFICIAL_SKYLANDER;
            default -> race;
        };
    }

    /** A demon of any kind: born one, made one, or a Devil now (the demon kit: wings, human form, Devil Unleashed). */
    public boolean demon() { return race == Race.DEMON || path == PATH_DEMON || devil; }

    /** A Skylander of any kind (born or made): Lunar / Solar form, Wing Rush. */
    public boolean skylander() { return race == Race.SKYLANDER || path == PATH_SKYLANDER; }

    /** Has wings (put away or not). */
    public boolean winged() {
        if (devil || ascended || path == PATH_SKYLANDER) return true;
        if (path == PATH_DEMON || race == Race.DEMON) return !wingless;          // (only some demons have wings)
        return race.wings();
    }

    /** An Angel: made one in creative, or ascended (see YouAngel). */
    public boolean angel() { return race == Race.ANGEL || ascended; }

    /** Wings out right now: winged, and not a demon hiding in human form. */
    public boolean wingsNow() { return winged() && !(demon() && humanForm); }

    public boolean exists() { return !name.isEmpty(); }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("name", name);
        t.putString("race", race.name());
        t.putString("element", element.id());
        t.putInt("form", form);
        t.putBoolean("human_form", humanForm);
        t.putInt("path", path);
        t.putBoolean("devil", devil);
        t.putInt("hunger", hunger);
        t.putString("element2", element2 == null ? "" : element2.id());
        t.putBoolean("ascended", ascended);
        t.putString("learned", learned);
        t.putInt("lunar_m", lunarM);
        t.putInt("solar_m", solarM);
        t.putString("skin", skin);
        t.putString("ka", ka);
        t.putBoolean("ka_rolled", kaRolled);
        t.putBoolean("dmz_look", dmzLook);
        t.putInt("colour", colour);
        t.putString("idle", idle);
        t.putBoolean("dmz_hair", dmzHair);
        t.putInt("tail", tail); t.putInt("tail_colour", tailColour); t.putInt("tip_colour", tipColour);
        t.putInt("wings", wings); t.putInt("wing_l", wingL); t.putInt("wing_r", wingR);
        t.putBoolean("features_set", featuresSet); t.putInt("restyles", restyles);
        t.putString("look", look);
        t.putBoolean("wingless", wingless);
        t.putString("blood", blood); t.putLong("blood_at", bloodAt);
        t.putInt("dkind", dkind); t.putString("dface", dface); t.putString("deye", deye); t.putInt("deye_col", deyeCol); t.putInt("d_body", dBody); t.putInt("d_arms", dArms); t.putInt("d_legs", dLegs);
        t.putInt("d_hair", dHair); t.putInt("d_hair_colour", dHairColour); t.putInt("d_body_tex", dBodyTex); t.putInt("d_arm_tex", dArmTex);
        t.putString("possessing", possessing); t.putString("poss_el", possEl == null ? "" : possEl.id()); t.putString("poss_look", possLook);
        t.putInt("dform", dform); t.putBoolean("dball", dball);
        return t;
    }

    public static YouSlot load(CompoundTag t) {
        YouSlot s = new YouSlot();
        s.name = t.getString("name");
        try { s.race = Race.valueOf(t.getString("race")); } catch (IllegalArgumentException e) { s.race = Race.HUMAN; }
        Element el = Element.byId(t.getString("element"));
        s.element = el == null ? Element.FIRE : el;
        s.form = t.getInt("form");
        s.humanForm = t.getBoolean("human_form");
        s.path = t.getInt("path");
        s.devil = t.getBoolean("devil");
        s.hunger = t.getInt("hunger");
        s.element2 = Element.byId(t.getString("element2"));
        s.ascended = t.getBoolean("ascended");
        s.learned = t.getString("learned");
        s.lunarM = t.getInt("lunar_m");
        s.solarM = t.getInt("solar_m");
        s.skin = com.xenowarriors.you.YouSkins.valid(t.getString("skin")) ? t.getString("skin") : "";
        s.ka = t.getString("ka");
        s.kaRolled = t.getBoolean("ka_rolled");
        s.dmzLook = t.getBoolean("dmz_look");
        s.colour = t.contains("colour") ? validColour(t.getInt("colour")) : -1;     // (characters made before: their element's)
        s.idle = YouIdles.owner(t.getString("idle")) ? t.getString("idle") : "";
        s.dmzHair = t.getBoolean("dmz_hair");
        s.tail = Math.floorMod(t.getInt("tail"), TAILS.length);
        s.tailColour = t.contains("tail_colour") ? validColour(t.getInt("tail_colour")) : -1;
        s.tipColour = t.contains("tip_colour") ? validColour(t.getInt("tip_colour")) : -1;
        s.wings = t.contains("wings") ? validWings(t.getInt("wings")) : -1;
        s.wingL = t.contains("wing_l") ? validColour(t.getInt("wing_l")) : -1;
        s.wingR = t.contains("wing_r") ? validColour(t.getInt("wing_r")) : -1;
        s.featuresSet = t.getBoolean("features_set");
        s.restyles = Math.max(0, t.getInt("restyles"));
        s.look = t.getString("look");
        s.wingless = t.getBoolean("wingless");
        s.blood = t.getString("blood"); s.bloodAt = t.getLong("blood_at");
        s.dkind = Math.max(0, Math.min(2, t.getInt("dkind")));
        if (t.contains("deye")) { s.dface = validFace(t.getString("dface")); s.deye = validEye(t.getString("deye")); s.deyeCol = t.contains("deye_col") ? validColour(t.getInt("deye_col")) : -1; }
        else { String[] fe = fromOldFace(t.contains("dface") ? t.getString("dface") : "hollow"); s.dface = fe[0]; s.deye = fe[1]; }   // (before eyes were their own pick)
        s.dBody = t.contains("d_body") ? validColour(t.getInt("d_body")) : -1;
        s.dArms = t.contains("d_arms") ? validColour(t.getInt("d_arms")) : -1;
        s.dLegs = t.contains("d_legs") ? validColour(t.getInt("d_legs")) : -1;
        s.dHair = Math.max(0, Math.min(HAIRS.length - 1, t.getInt("d_hair")));
        s.dHairColour = t.contains("d_hair_colour") ? validColour(t.getInt("d_hair_colour")) : -1;
        s.dBodyTex = validBodyTex(t.getInt("d_body_tex")); s.dArmTex = validArmTex(t.getInt("d_arm_tex"));
        s.possessing = t.getString("possessing"); s.possEl = Element.byId(t.getString("poss_el")); s.possLook = t.getString("poss_look");
        s.dform = Math.max(0, Math.min(3, t.getInt("dform"))); s.dball = t.getBoolean("dball");
        return s;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(name, 32);
        buf.writeEnum(race);
        buf.writeEnum(element);
        buf.writeVarInt(form);
        buf.writeBoolean(humanForm);
        buf.writeVarInt(path);
        buf.writeBoolean(devil);
        buf.writeVarInt(hunger);
        buf.writeUtf(element2 == null ? "" : element2.id(), 16);
        buf.writeBoolean(ascended);
        buf.writeVarInt(lunarM);
        buf.writeVarInt(solarM);
        buf.writeUtf(skin, 64);
        buf.writeUtf(ka, 16);
        buf.writeBoolean(kaRolled);
        buf.writeBoolean(dmzLook);
        buf.writeInt(colour);
        buf.writeUtf(idle, 32);
        buf.writeBoolean(dmzHair);
        buf.writeVarInt(tail); buf.writeInt(tailColour); buf.writeInt(tipColour);
        buf.writeInt(wings); buf.writeInt(wingL); buf.writeInt(wingR);
        buf.writeBoolean(featuresSet); buf.writeVarInt(restyles);
        buf.writeUtf(look, 64);
        buf.writeBoolean(wingless);
        buf.writeUtf(blood, 32);
        buf.writeUtf(learned, 256);
        buf.writeVarInt(dkind); buf.writeUtf(dface, 24); buf.writeUtf(deye, 32); buf.writeInt(deyeCol);
        buf.writeInt(dBody); buf.writeInt(dArms); buf.writeInt(dLegs); buf.writeVarInt(dHair); buf.writeInt(dHairColour); buf.writeVarInt(dBodyTex); buf.writeVarInt(dArmTex);
        buf.writeUtf(possessing, 64); buf.writeUtf(possEl == null ? "" : possEl.id(), 16); buf.writeUtf(possLook, 96);
        buf.writeVarInt(dform); buf.writeBoolean(dball);
    }

    public static YouSlot read(FriendlyByteBuf buf) {
        YouSlot s = new YouSlot();
        s.name = buf.readUtf(32);
        s.race = buf.readEnum(Race.class);
        s.element = buf.readEnum(Element.class);
        s.form = buf.readVarInt();
        s.humanForm = buf.readBoolean();
        s.path = buf.readVarInt();
        s.devil = buf.readBoolean();
        s.hunger = buf.readVarInt();
        s.element2 = Element.byId(buf.readUtf(16));
        s.ascended = buf.readBoolean();
        s.lunarM = buf.readVarInt();
        s.solarM = buf.readVarInt();
        String sk = buf.readUtf(64);
        s.skin = com.xenowarriors.you.YouSkins.valid(sk) ? sk : "";
        s.ka = buf.readUtf(16);
        s.kaRolled = buf.readBoolean();
        s.dmzLook = buf.readBoolean();
        s.colour = validColour(buf.readInt());
        String id = buf.readUtf(32);
        s.idle = YouIdles.owner(id) ? id : "";
        s.dmzHair = buf.readBoolean();
        s.tail = Math.floorMod(buf.readVarInt(), TAILS.length); s.tailColour = validColour(buf.readInt()); s.tipColour = validColour(buf.readInt());
        s.wings = validWings(buf.readInt()); s.wingL = validColour(buf.readInt()); s.wingR = validColour(buf.readInt());
        s.featuresSet = buf.readBoolean(); s.restyles = Math.max(0, buf.readVarInt());
        s.look = buf.readUtf(64);
        s.wingless = buf.readBoolean();
        s.blood = buf.readUtf(32);
        s.learned = buf.readUtf(256);
        s.dkind = Math.max(0, Math.min(2, buf.readVarInt())); s.dface = validFace(buf.readUtf(24)); s.deye = validEye(buf.readUtf(32)); s.deyeCol = validColour(buf.readInt());
        s.dBody = validColour(buf.readInt()); s.dArms = validColour(buf.readInt()); s.dLegs = validColour(buf.readInt());
        s.dHair = Math.max(0, Math.min(HAIRS.length - 1, buf.readVarInt())); s.dHairColour = validColour(buf.readInt());
        s.dBodyTex = validBodyTex(buf.readVarInt()); s.dArmTex = validArmTex(buf.readVarInt());
        s.possessing = buf.readUtf(64); s.possEl = Element.byId(buf.readUtf(16)); s.possLook = buf.readUtf(96);
        s.dform = Math.max(0, Math.min(3, buf.readVarInt())); s.dball = buf.readBoolean();
        return s;
    }

    public YouSlot copy() { return load(save()); }

    /** The character's colour on screens and the HUD: the one picked for it, otherwise their element's. */
    public int color() { return colour >= 0 ? colour : element.color; }

    /** -1 (the element's) or an RGB colour. */
    public static int validColour(int c) { return c < 0 ? -1 : c & 0xFFFFFF; }

    /** A Distortion's faces (drawn by the client's DistortionLooks) and hair presets. */
    /** Its face (mouth and marks; the eyes are their own pick). */
    public static final String[] FACES = {"none", "plain", "grin", "fangs", "smirk", "frown", "stitched", "cracked", "weeping", "mask"};
    public static final String[] FACE_NAMES = {"No Mouth", "Plain", "Wide Grin", "Fangs", "Smirk", "Frown", "Stitched", "Cracked", "Weeping", "Mask"};
    /** Its eyes: painted Distortion eyes, then eyes like the Xeno Warriors characters'. */
    public static final String[] EYES = {"hollow", "void", "slit", "glare", "one_eye", "x", "char:mikiko", "char:rhalix", "char:kyrie", "char:kill", "char:ultima",
            "char:aioni", "char:zane", "char:logan", "char:technica", "char:lexy", "char:keita", "char:yuri"};
    public static final String[] EYE_NAMES = {"Hollow", "Void", "Slit", "Glare", "One Eye", "Stitched X", "Like Mikiko's", "Like Rhalix's", "Like Kyrie's", "Like Kill's", "Like Ultima's",
            "Like Ai-oni's", "Like Zane's", "Like Logan's", "Like Technica's", "Like Lexy's", "Like Keita's", "Like Yuri's"};
    public static String validEye(String e) { for (String x : EYES) if (x.equals(e)) return e; return "hollow"; }
    /** An old single face pick ("hollow", "grin"...) as {face, eyes}. */
    public static String[] fromOldFace(String f) {
        return switch (f) {
            case "grin" -> new String[]{"grin", "hollow"};
            case "slit" -> new String[]{"plain", "slit"};
            case "one_eye" -> new String[]{"none", "one_eye"};
            case "stitched" -> new String[]{"stitched", "x"};
            case "cracked" -> new String[]{"cracked", "hollow"};
            case "mask" -> new String[]{"mask", "hollow"};
            case "glare" -> new String[]{"frown", "glare"};
            case "weeping" -> new String[]{"weeping", "hollow"};
            case "void" -> new String[]{"none", "void"};
            default -> new String[]{"none", "hollow"};
        };
    }
    /** A Distortion's body and arm textures (painted by the client's DistortionPatterns). */
    public static final String[] BODY_TEX = {"Plain", "Veins", "Ribcage", "Core", "Cracked Shell", "Tendrils", "Chains", "Stitches", "Runes", "Tattered Wrap", "Hollow Chest"};
    public static final String[] ARM_TEX = {"Plain", "Veins", "Claws", "Bandages", "Shards", "Bone", "Tendrils", "Runes", "Gauntlets"};
    public static int validBodyTex(int i) { return i < 0 || i >= BODY_TEX.length ? 0 : i; }
    public static int validArmTex(int i) { return i < 0 || i >= ARM_TEX.length ? 0 : i; }
    public static final String[] HAIRS = {"None", "Short", "Spiky", "Messy", "Long", "Ponytail", "Mohawk", "Bob"};
    public static String validFace(String f) { for (String x : FACES) if (x.equals(f)) return f; return "none"; }

    /** A Distortion character. */
    public boolean distortion() { return race == Race.DISTORTION; }

    /** -1 (the usual) or one of {@link #WINGS}. */
    public static int validWings(int w) { return w < 0 || w >= WINGS.length ? -1 : w; }

    /** Names: letters, digits, spaces and a few marks, 2-16 characters. */
    public static boolean validName(String n) {
        return n != null && n.length() >= 2 && n.length() <= 16 && n.matches("[A-Za-z0-9 _'\\-]+") && !n.isBlank();
    }
}
