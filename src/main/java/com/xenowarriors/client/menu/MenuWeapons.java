package com.xenowarriors.client.menu;

import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/**
 * Character Customization with a weapon in hand: each tab's pose (MenuPoses) keeps its head, body, legs and the free
 * hand, but the weapon arm (both arms for a two-handed hold) carries the weapon its own way:
 * <ul>
 * <li>Greatsword (and other big two-handers): rested on the shoulder; held up before them on Passives.</li>
 * <li>Sword: low at the side, tip forward and down. Katana: at the waist with the other hand over the hilt.
 * Dagger: held close at the waist, point up.</li>
 * <li>Spear: planted upright beside them. Axe: on the shoulder. Bow: hanging at the side.</li>
 * <li>Gun: at the low ready, both hands on it.</li>
 * </ul>
 * On the Mid-click (fighting stance) tab every weapon comes up into a guard, and on Skills it's held aloft. The kind
 * comes from Epic Fight's weapon category when it knows the item, else from the item itself (its class, its name).
 * The menu always draws our model, not Epic Fight's live animation (EpicFightCompat.decideRender), so this shows with
 * Epic Fight on too.
 */
public final class MenuWeapons {
    private MenuWeapons() {}

    public static final int NONE = 0, GREAT = 1, SWORD = 2, KATANA = 3, DAGGER = 4, SPEAR = 5, AXE = 6, BOW = 7, GUN = 8;
    public static final String[] NAMES = {"none", "greatsword", "sword", "katana", "dagger", "spear", "axe", "bow", "gun"};

    /** What kind of weapon this is, for the menu's pose (NONE: not a weapon, or one we hold as is). */
    public static int kind(ItemStack s) {
        if (s == null || s.isEmpty()) return NONE;
        if (com.xenowarriors.compat.TaczGuns.isGun(s)) return GUN;
        String cat = null;
        try {                                                                   // (Epic Fight knows what kind of weapon it is)
            var cap = yesman.epicfight.world.capabilities.EpicFightCapabilities.getItemStackCapability(s);
            if (cap != null && cap.getWeaponCategory() != null) cat = String.valueOf(cap.getWeaponCategory()).toLowerCase(Locale.ROOT);
        } catch (Throwable ignored) {}
        if (cat != null) {
            if (cat.contains("greatsword") || cat.contains("great_sword") || cat.contains("claymore")) return GREAT;
            if (cat.contains("uchigatana") || cat.contains("tachi") || cat.contains("katana")) return KATANA;
            if (cat.contains("dagger") || cat.contains("knife")) return DAGGER;
            if (cat.contains("spear") || cat.contains("trident") || cat.contains("halberd") || cat.contains("glaive") || cat.contains("lance")) return SPEAR;
            if (cat.contains("axe") && !cat.contains("pickaxe")) return AXE;
            if (cat.contains("bow")) return BOW;
            if (cat.contains("sword") || cat.contains("longsword")) return SWORD;
        }
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem());
        String id = key == null ? "" : key.getPath().toLowerCase(Locale.ROOT);
        if (id.contains("greatsword") || id.contains("great_sword") || id.contains("claymore") || id.contains("zweihander") || id.contains("greataxe") || id.contains("great_axe")) return GREAT;
        if (id.contains("katana") || id.contains("tachi") || id.contains("uchigatana") || id.contains("odachi")) return KATANA;
        if (id.contains("dagger") || id.contains("knife") || id.contains("kunai") || id.contains("tanto")) return DAGGER;
        if (id.contains("spear") || id.contains("halberd") || id.contains("glaive") || id.contains("lance") || id.contains("pike") || s.getItem() instanceof net.minecraft.world.item.TridentItem) return SPEAR;
        if (s.getItem() instanceof net.minecraft.world.item.BowItem || s.getItem() instanceof net.minecraft.world.item.CrossbowItem) return BOW;
        if (s.getItem() instanceof net.minecraft.world.item.AxeItem || id.endsWith("_axe") && !id.contains("pickaxe")) return AXE;
        if (s.getItem() instanceof net.minecraft.world.item.SwordItem || id.contains("sword") || id.contains("blade") || id.contains("saber") || id.contains("sabre")) return SWORD;
        return NONE;
    }

    static boolean twoHanded(int kind, int tab) {
        return kind == GUN || tab == MenuPoses.RL && (kind == GREAT || kind == KATANA || kind == SPEAR) || kind == GREAT && tab == MenuPoses.PASSIVES;
    }

    /**
     * The weapon arm(s) for this kind on this tab, put into {@code pose} (a MenuPoses array). Right arm x,y,z at 5-7,
     * left arm at 8-10, elbows at 15/16 (negative: forearm up). The held item follows the forearm: with the arm
     * hanging down it points forward, and every bit the forearm comes up turns it up as much.
     */
    static void apply(float[] pose, int kind, int tab, float t) {
        if (kind == NONE) return;
        float br = Mth.sin(t * 2.2F) * 0.03F;                                   // (breathing, as the tabs' own poses)
        float[] r, lt = null;                                                   // {x, y, z, elbow}
        if (tab == MenuPoses.RL) {                                               // a guard, with the tab's jab as a little thrust
            float ph = (t % 2.6F) / 2.6F, jab = ph < 0.12F ? Mth.sin(ph / 0.12F * Mth.PI) : 0F;
            r = switch (kind) {
                case GREAT -> new float[]{-.95F - jab * .2F, -.4F, 0F, -.45F};
                case KATANA -> new float[]{-.8F - jab * .25F, -.35F, 0F, -.35F};
                case SPEAR -> new float[]{-.55F - jab * .4F, -.15F, .1F, -.25F};
                case GUN -> new float[]{-1.45F, -.1F, 0F, 0F};                   // (aiming)
                case BOW -> new float[]{-1.2F, -.2F, 0F, 0F};
                case DAGGER -> new float[]{-.6F - jab * .4F, -.1F, .15F, -.9F};
                default -> new float[]{-.85F - jab * .35F, -.15F, .1F, -.55F};   // sword, axe: up in front
            };
            if (kind == GREAT) lt = new float[]{-.95F - jab * .2F, .55F, 0F, -.45F};
            else if (kind == KATANA) lt = new float[]{-.8F - jab * .25F, .5F, 0F, -.4F};
            else if (kind == SPEAR) lt = new float[]{-.7F - jab * .3F, .2F, -.1F, -.6F};
            else if (kind == GUN) lt = new float[]{-1.45F, .55F, 0F, -.2F};
        } else if (tab == MenuPoses.SKILLS && kind != GUN) {                     // presenting a move: the weapon held aloft
            r = kind == BOW ? new float[]{-1.25F + br, .05F, .15F, 0F} : new float[]{-1.45F + br, .1F, .2F, -.3F};
        } else {
            r = switch (kind) {
                case GREAT -> tab == MenuPoses.PASSIVES ? new float[]{-.95F + br, -.5F, 0F, -.65F}      // held up before them, calm
                        : new float[]{-.55F + br, -.4F, 0F, -1.75F};                                   // on the shoulder
                case AXE -> new float[]{-.6F + br, -.3F, 0F, -1.7F};                                   // on the shoulder
                case SWORD -> new float[]{.3F + br, 0F, .18F, -.15F};                                  // low at the side, tip forward and down
                case KATANA -> new float[]{.05F + br, -.3F, .05F, -.6F};                               // at the waist
                case DAGGER -> new float[]{-.25F + br, 0F, .2F, -.9F};                                 // close at the waist, point up
                case SPEAR -> new float[]{-.2F + br, 0F, .3F, -1.35F};                                 // planted upright beside them
                case BOW -> new float[]{.08F + br, 0F, .14F, -.1F};                                    // hanging at the side
                case GUN -> new float[]{-.75F + br, -.25F, 0F, -.3F};                                  // low ready
                default -> null;
            };
            if (kind == GREAT && tab == MenuPoses.PASSIVES) lt = new float[]{-.95F + br, .5F, 0F, -.65F};
            else if (kind == KATANA && tab != MenuPoses.ABIL) lt = new float[]{-.35F + br, .6F, 0F, -.7F};   // (the other hand over the hilt - not while thinking it over)
            else if (kind == GUN) lt = new float[]{-.95F + br, .55F, 0F, -.45F};
        }
        if (r == null) return;
        pose[5] = r[0]; pose[6] = r[1]; pose[7] = r[2]; pose[15] = r[3];
        if (lt != null) { pose[8] = lt[0]; pose[9] = lt[1]; pose[10] = lt[2]; pose[16] = lt[3]; }
    }

    /** (Tests) the arms a kind gets on a tab, as the menu shows them. */
    public static float[] testPose(int kind, int tab) {
        float[] p = MenuPoses.base(tab, 0F);
        apply(p, kind, tab, 0F);
        return p;
    }
}
