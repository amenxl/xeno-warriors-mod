package com.xenowarriors.client.compat;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.ClientCharacterData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * DragonMineZ transformations on Mikiko and Rhalix.
 * - Forms that turn you into something else entirely (Oozaru and Golden Oozaru, Super Saiyan 4, Frost Demon /
 *   Majin / Bio-Android evolutions, giant forms...) are drawn by DragonMineZ itself.
 * - Every other form (Super Saiyan 1-3, Ikari, Kaioken, Ultimate, Shiyoken, Super Namekian...) keeps the Xeno Warriors
 *   look but takes on the form: hair recolored (Super Saiyan gold etc.), a bit bigger or smaller like the form, and an
 *   aura in the form's color.
 * Form details follow DragonMineZ's own form list (its default settings).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DmzForms {
    /** hair color (-1 keep), aura color (-1 none), size, drawn by DragonMineZ */
    private record Form(int hair, int aura, float scale, boolean dmz) {}

    private static final int GOLD = 0xFFE89E;
    private static final Map<String, Form> FORMS = new HashMap<>();

    static {
        // Saiyan
        put("supersaiyan", 0xFFEDB3, 0xFFD700, 1.0F, false);
        put("supersaiyangrade2", 0xFFEDB3, 0xFFD700, 1.07F, false);
        put("supersaiyangrade3", 0xFFEDB3, 0xFFD700, 1.28F, false);
        put("supersaiyanmastered", GOLD, 0xFFD700, 1.0F, false);
        put("supersaiyan2", GOLD, 0xFFD700, 1.0F, false);
        put("supersaiyan3", GOLD, 0xFFD700, 1.0F, false);
        put("ikari", GOLD, 0x40FF00, 1.17F, false);
        put("ssjhybrid", 0xFFE89E, 0x40FF00, 1.23F, false);
        put("ssjfullpower", 0x9EFE53, 0x40FF00, 1.45F, false);
        put("supersaiyan4", -1, 0xFFD633, 1.0F, true);
        put("oozaru", -1, -1, 4F, true);
        put("goldenoozaru", -1, 0xFFD700, 4F, true);
        // Human
        put("buffed", -1, -1, 1.2F, false);
        put("fullpower", GOLD, -1, 1.0F, false);
        put("overdrive", GOLD, 0xFFFD99, 1.17F, false);
        put("solaris", GOLD, -1, 1.07F, false);
        put("shiyoken", -1, 0xA10000, 1.17F, false);
        put("shin_shiyoken", -1, 0xA10000, 1.38F, false);
        put("chou_shiyoken", -1, 0xA10000, 1.6F, true);
        put("androidbase", -1, -1, 1.0F, false);
        put("superandroid", GOLD, -1, 1.1F, false);
        put("fusedandroid", 0xE65332, -1, 1.4F, false);
        // Namekian
        put("supernamekian", -1, 0x7FFF00, 1.1F, false);
        put("evilnamek", -1, 0x570B0B, 1.0F, false);
        put("buffednamek", -1, 0x570B0B, 1.38F, false);
        put("giant", -1, -1, 3.8F, true);
        put("evilgiantnamek", -1, 0x570B0B, 4F, true);
        // Saiyan: the false Super Saiyan and the god ritual (red hair)
        put("falsesupersaiyan", 0xFFE89E, 0xFFD700, 1.0F, false);
        put("supersaiyangodritual", 0xD01838, 0xFF3048, 1.0F, false);
        // Frost Demon evolutions: our characters keep their look (horns and size by form - client/race/RaceLook)
        put("second", -1, 0x9A40FF, 1.22F, false);
        put("third", -1, 0x9A40FF, 1.12F, false);
        put("final", -1, 0xB060FF, 1.0F, false);
        put("fifth", -1, 0xC070FF, 1.3F, false);
        put("mecha", -1, 0x80C0FF, 1.05F, false);
        put("metal", -1, 0xC0C8D0, 1.05F, false);
        put("metalcore", -1, 0xC0C8D0, 1.1F, false);
        // Bio-Android stages
        put("semiperfect", -1, 0x40D040, 1.05F, false);
        put("perfect", -1, 0x40D040, 1.0F, false);
        put("superperfect", -1, 0xFFD700, 1.05F, false);
        put("ultraperfect", -1, 0xFFD700, 1.12F, false);
        put("xeno", -1, 0x70E0FF, 1.08F, false);
        put("xenofp", -1, 0x70E0FF, 1.12F, false);
        put("xenomax", -1, 0x70E0FF, 1.18F, false);
        // Majin
        put("kid", -1, 0xFF80E0, 0.82F, false);
        put("evil", -1, 0x8040A0, 1.0F, false);
        put("super", -1, 0xFF80E0, 1.1F, false);                          // (also Glind's)
        put("ultra", -1, 0xFF80E0, 1.15F, false);
        put("innocencedemon", -1, 0xFF60C0, 1.0F, false);
        put("superdemon", -1, 0xFF60C0, 1.12F, false);
        put("giantinnocencedemon", -1, -1, 4F, true);
        // Glind
        put("outofcontrol", -1, 0xD0A0FF, 1.1F, false);
        put("absorption", -1, 0xD0A0FF, 1.1F, false);
        put("trueform", -1, 0xE8C8FF, 1.05F, false);
        put("transcended", 0xFFFFFF, 0xE8E0FF, 1.05F, false);
        put("darkking", 0x302040, 0x6020A0, 1.1F, false);
        put("timepower_darkking", 0x302040, 0x6020A0, 1.1F, false);
        put("timepower_realmoflight", 0xFFF6D0, 0xFFF0B0, 1.1F, false);
        // any race
        put("ultimate", -1, 0xFFFFFF, 1.0F, false);
        for (String x : new String[]{"x2", "x3", "x4", "x10", "x20"}) put(x, -1, 0xDB182C, 1.0F, false);
    }

    private static void put(String name, int hair, int aura, float scale, boolean dmz) {
        FORMS.put(name, new Form(hair, aura, scale, dmz));
    }

    private static Boolean loaded;
    private static boolean broken;
    private static Capability<?> cap;
    private static Method getCharacter, getActiveForm, getActiveStackForm, getCustomModel, getRace, getBodyColor, getBodyColor2, getBodyColor3;

    private DmzForms() {}

    private static boolean ready() {
        if (loaded == null) loaded = ModList.get() != null && ModList.get().isLoaded("dragonminez");
        if (!loaded || broken) return false;
        if (cap == null) {
            try {
                cap = (Capability<?>) Class.forName("com.dragonminez.common.stats.StatsCapability").getField("INSTANCE").get(null);
                Class<?> data = Class.forName("com.dragonminez.common.stats.StatsData");
                getCharacter = data.getMethod("getCharacter");
                Class<?> ch = getCharacter.getReturnType();
                getActiveForm = ch.getMethod("getActiveForm");
                try { getActiveStackForm = ch.getMethod("getActiveStackForm"); } catch (NoSuchMethodException ignored) {}
                try { getRace = ch.getMethod("getRaceName"); } catch (NoSuchMethodException ignored) {}
                try { getBodyColor = ch.getMethod("getBodyColor"); getBodyColor2 = ch.getMethod("getBodyColor2"); getBodyColor3 = ch.getMethod("getBodyColor3"); } catch (NoSuchMethodException ignored) {}
            } catch (Throwable t) {
                broken = true;
                return false;
            }
        }
        return true;
    }

    private static String call(Player p, Method m) {
        if (m == null || !ready()) return null;
        try {
            Object data = p.getCapability(cap).resolve().orElse(null);
            if (data == null) return null;
            Object v = m.invoke(getCharacter.invoke(data));
            String s = v == null ? null : v.toString().toLowerCase();
            return s == null || s.isEmpty() || s.equals("base") || s.equals("none") ? null : s;
        } catch (Throwable t) {
            return null;
        }
    }

    /** In DragonMineZ's Kaioken (a "stack" form) right now? */
    public static boolean kaioken(Player p) { return call(p, getActiveStackForm) != null; }

    /** (Tests) every Xeno Warriors character shows this DragonMineZ form ("" = none; null = off). */
    public static String testForm;

    public static String form(Player p) {
        if (testForm != null && ours(p)) return testForm.isEmpty() ? null : testForm;
        return call(p, getActiveForm);
    }

    /** The body colours picked in DragonMineZ's character maker (main, second, third; RGB, -1 = none). */
    public static int[] bodyColors(Player p) {
        int[] out = {-1, -1, -1};
        Method[] ms = {getBodyColor, getBodyColor2, getBodyColor3};
        for (int i = 0; i < 3; i++) {
            String c = call(p, ms[i]);
            if (c == null) continue;
            try { out[i] = Integer.parseInt(c.replace("#", "").trim(), 16) & 0xFFFFFF; } catch (NumberFormatException ignored) {}
        }
        return out;
    }

    /** DragonMineZ race ("human", "saiyan"...), or null. */
    public static String race(Player p) {
        return call(p, getRace);
    }

    /**
     * Mikiko's fox aura level from DragonMineZ's Human "Shiyoken" forms: 0 none, 1 Shiyoken, 2 Shin Shiyoken,
     * 3 Chou Shiyoken (drawn as the second level, bigger). Only for Mikiko with the Human race.
     */
    public static int shiyokenLevel(Player p) {
        if (!(p instanceof AbstractClientPlayer cp) || ClientCharacterData.get(cp) != CharacterType.MIKIKO) return 0;
        String f = form(p);
        if (f == null || !f.contains("shiyoken")) return 0;
        String r = race(p);
        if (r != null && !r.contains("human")) return 0;
        return f.startsWith("chou") ? 3 : f.startsWith("shin") ? 2 : 1;
    }

    /**
     * Mikiko, Rhalix and Kyrie's own Super Saiyan 4 (instead of DragonMineZ's body): they keep their look with a wild dark
     * SSJ4 mane, gold eyes ringed in red and a red-gold aura.
     */
    private static final Form SSJ4_OWN = new Form(0x2A1B1B, 0xFF5A33, 1.05F, false);

    /**
     * A character's face set for their DragonMineZ form ("ssj" teal eyes, "ssj3" no eyebrows, "ssj4" gold eyes
     * ringed in red, "lssj" blank white eyes), or null for their normal face. Made by tools/xw/formfaces/faces.py.
     */
    public static String faceSet(Player p) {
        if (!(p instanceof AbstractClientPlayer cp)) return null;
        CharacterType t = ClientCharacterData.get(cp);
        if (t == CharacterType.NONE || t == CharacterType.YOU) return null;           // (every character has the form faces now)
        if (ClientCharacterData.isPreviewing() && p == Minecraft.getInstance().player) return null;
        String f = form(p);
        if (f == null) return null;
        return switch (f) {
            case "supersaiyan", "supersaiyangrade2", "supersaiyangrade3", "supersaiyanmastered", "supersaiyan2",
                    "ikari", "ssjhybrid" -> "ssj";
            case "supersaiyan3" -> "ssj3";
            case "supersaiyan4" -> "ssj4";
            case "ssjfullpower" -> "lssj";
            default -> null;
        };
    }

    /** In their own Super Saiyan 4 with the top off: the boys (and Mikiko); the girls keep their clothes on. */
    public static boolean ssj4Shirtless(Player p) {
        CharacterType t = ClientCharacterData.get((AbstractClientPlayer) p);
        return ssj4Own(p) && (t == CharacterType.MIKIKO || !com.xenowarriors.client.FemaleBody.is(t, ""));
    }

    /** DragonMineZ's "Buffed" forms (Human, Glind, Namekian): every character's top comes off, big muscles (tools/xw/formfaces/form_bodies.py). */
    public static boolean buffed(Player p) {
        if (!(p instanceof AbstractClientPlayer cp) || !ours(p)) return false;
        CharacterType t = ClientCharacterData.get(cp);
        if (t == CharacterType.YOU) return false;
        if (ClientCharacterData.isPreviewing() && p == Minecraft.getInstance().player) return false;
        String f = form(p);
        return "buffed".equals(f) || "buffednamek".equals(f);
    }

    /** The top's off for a form: Super Saiyan 4, or Buffed. */
    public static boolean topOff(Player p) { return ssj4Shirtless(p) || buffed(p); }

    /** A character in Super Saiyan 4: drawn by Xeno Warriors with the custom SSJ4 hair, eyes and aura. */
    public static boolean ssj4Own(Player p) {
        if (!(p instanceof AbstractClientPlayer cp)) return false;
        CharacterType t = ClientCharacterData.get(cp);
        if (t == CharacterType.NONE || t == CharacterType.YOU) return false;
        if (ClientCharacterData.isPreviewing() && p == Minecraft.getInstance().player) return false;
        return "supersaiyan4".equals(form(p));
    }

    private static Form info(Player p) {
        if (ClientCharacterData.isPreviewing() && p == Minecraft.getInstance().player) return null;   // previews: the character as it is, not your form
        String f = form(p);
        if (f == null) return null;
        if ("supersaiyan4".equals(f) && ssj4Own(p)) return SSJ4_OWN;
        Form known = FORMS.get(f);
        return known != null ? known : new Form(-1, -1, 1F, true);   // a form we don't know: let DragonMineZ draw it
    }

    private static boolean ours(Player p) {
        return p instanceof AbstractClientPlayer cp && ClientCharacterData.get(cp) != CharacterType.NONE;
    }

    /** This Xeno Warriors player is in a form DragonMineZ should draw (Oozaru, giant forms...). */
    public static boolean dmzDraws(Player p) {
        if (!ours(p) || giantFox(p)) return false;
        if (ClientCharacterData.isPreviewing() && p == net.minecraft.client.Minecraft.getInstance().player) return ClientCharacterData.previewDmzLook();   // previews: the character, not your form (one set to its Dragon Ball look: that)
        // (Ai-oni is drawn like everyone else now: DragonMineZ used to draw her, with its own hair)
        // one of your own characters set to its DragonMineZ look (the You slots screen): DragonMineZ draws it
        var you = ClientCharacterData.you(p);
        if (you != null && you.dmzLook && net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) return true;
        Form f = info(p);
        return f != null && f.dmz();
    }

    /** Mikiko as an Oozaru becomes a giant fox instead of a great ape (drawn by GiantFox). */
    public static boolean giantFox(Player p) {
        if (!(p instanceof AbstractClientPlayer cp) || ClientCharacterData.get(cp) != CharacterType.MIKIKO) return false;
        if (ClientCharacterData.isPreviewing() && p == net.minecraft.client.Minecraft.getInstance().player) return false;
        String f = form(p);
        return "oozaru".equals(f) || "goldenoozaru".equals(f);
    }

    public static boolean goldenFox(Player p) {
        return "goldenoozaru".equals(form(p));
    }

    /** Hair style for the current form: 0 their own, 1 Super Saiyan spikes, 2 Super Saiyan 2, 3 Super Saiyan 3, 4 SSJ4 mane. */
    public static int hairStyle(Player p) {
        String f = form(p);
        if (f == null) return 0;
        return switch (f) {
            case "supersaiyan", "supersaiyangrade2", "supersaiyangrade3", "supersaiyanmastered",
                    "ikari", "ssjhybrid", "ssjfullpower" -> 1;
            case "supersaiyan2" -> 2;
            case "supersaiyan3" -> 3;
            case "supersaiyan4" -> ssj4Own(p) ? 4 : 0;
            default -> 0;
        };
    }

    /** A Super Saiyan (SSJ, its grades, SSJ2, SSJ3 - the gold ones): their tails and wings go gold too. */
    public static boolean golden(Player p) {
        if (testGolden) return true;
        int s = hairStyle(p);
        return s >= 1 && s <= 3;
    }

    /** (Tests) everyone counts as a Super Saiyan for golden(). */
    public static boolean testGolden;

    /** Hair color for the current form (RGB), or -1 to keep their own. */
    public static int hairColor(Player p) {
        Form f = info(p);
        return f == null || f.dmz() ? -1 : f.hair();
    }

    private static int auraColor(Player p) {
        Form f = info(p);
        int stack = -1;
        String s = call(p, getActiveStackForm);
        if (s != null && FORMS.containsKey(s)) stack = FORMS.get(s).aura();
        if (f == null || f.dmz()) return stack;
        return f.aura() >= 0 ? f.aura() : stack;
    }

    // ---------------------------------------------------------------- size and aura

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        Player p = event.getEntity();
        if (event.isCanceled() || !ours(p)) return;
        Form f = info(p);
        float s = f == null || f.dmz() ? 1F : f.scale();
        com.xenowarriors.client.PoseGuard.push(event.getPoseStack());
        if (s != 1F) event.getPoseStack().scale(s, s, s);
        if (buffed(p)) bulk(event.getRenderer().getModel(), 1.18F, 1.28F);        // Buffed: a broad chest and thick arms
    }

    @SubscribeEvent
    public static void onRenderPost(RenderPlayerEvent.Post event) {
        if (ours(event.getEntity())) com.xenowarriors.client.PoseGuard.pop(event.getPoseStack());
        bulk(event.getRenderer().getModel(), 1F, 1F);
    }

    /** Widens the torso and arms (and their outer layers) of the player model. */
    private static void bulk(net.minecraft.client.model.PlayerModel<?> m, float body, float arms) {
        for (var part : new net.minecraft.client.model.geom.ModelPart[]{m.body, m.jacket}) { part.xScale = body; part.zScale = body * 1.06F; }
        for (var part : new net.minecraft.client.model.geom.ModelPart[]{m.rightArm, m.leftArm, m.rightSleeve, m.leftSleeve}) { part.xScale = arms; part.zScale = arms; }
    }

    /**
     * The aura of a form (or of powering up) on a Xeno Warriors player we draw: DragonMineZ's own aura when it would
     * show one; without it (or if it can't be queued), our Dragon Ball style flame shell in the form's colour. (It
     * used to be a cloud of dust motes - those are gone.)
     */
    static int auraFor(AbstractClientPlayer p) {
        if (!ours(p) || dmzDraws(p) || giantFox(p)) return -1;
        return auraColor(p);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOW)
    public static void onRenderAura(RenderPlayerEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer p)) return;
        if (p == Minecraft.getInstance().player) DmzAuraBridge.lastWhy = "hook: ready " + ready() + " ours " + ours(p) + " dmzDraws " + dmzDraws(p);
        if (!ready() || !ours(p) || dmzDraws(p) || giantFox(p)) return;
        Minecraft mc = Minecraft.getInstance();
        if (p == mc.player && mc.options.getCameraType().isFirstPerson()) return;
        boolean on = DmzAuraBridge.auraOn(p);
        if (p == mc.player) DmzAuraBridge.lastWhy = "hook reached, aura " + on;
        if (on && DmzAuraBridge.queue(p, event.getPoseStack(), event.getPartialTick(), event.getPackedLight())) return;
        int c = auraColor(p);
        if (c >= 0 && (on || DmzCompat.charging(p))) com.xenowarriors.client.DbzAura.mark(p.getId(), c, 2);
    }
}
