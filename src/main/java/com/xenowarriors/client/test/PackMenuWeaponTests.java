package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.client.menu.CharacterCustomScreen;
import com.xenowarriors.client.menu.MenuWeapons;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Character Customization with each kind of weapon in hand (Dec 20), in Epic Fight's battle mode: the menu keeps our
 * model (not Epic Fight's stance) and the tab's pose carries the weapon its own way. Photos of the Stats, Mid-click and
 * Passives tabs with each.
 */
final class PackMenuWeaponTests {
    private PackMenuWeaponTests() {}

    /** {item id, the kind it should be} */
    private static final String[][] WEAPONS = {
            {"epicfight:iron_greatsword", "greatsword"}, {"minecraft:iron_sword", "sword"}, {"epicfight:uchigatana", "katana"},
            {"epicfight:iron_dagger", "dagger"}, {"epicfight:iron_spear", "spear"}, {"minecraft:iron_axe", "axe"}, {"minecraft:bow", "bow"},
            {"tacz:m4a1", "gun"}};
    private static final int[] TABS = {0, 5, 4};
    private static final String[] TAB_NAMES = {"stats", "rl", "passives"};

    private static ItemStack stack(String id) {
        if (id.startsWith("tacz:")) return com.xenowarriors.compat.TaczGuns.available() ? com.xenowarriors.compat.TaczGuns.gun(id, 0) : ItemStack.EMPTY;
        var it = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        return it == null || it == net.minecraft.world.item.Items.AIR ? ItemStack.EMPTY : new ItemStack(it);
    }

    private static void battle(boolean on) {
        try {
            var pp = yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch();
            if (pp == null) return;
            if (on && !pp.isEpicFightMode()) pp.toEpicFightMode(true);
            if (!on && pp.isEpicFightMode()) pp.toVanillaMode(true);
        } catch (Throwable t) { PackTests.log("menu weapons: battle mode " + t); }
    }

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.RHALIX), 40));
        final int[] skips0 = new int[1];
        for (String[] w : WEAPONS) {
            l.add(new Step(null, () -> {
                PackTests.server(p -> p.setItemInHand(InteractionHand.MAIN_HAND, stack(w[0])));
            }, 10));
            l.add(new Step(null, () -> {
                battle(true);
                skips0[0] = com.xenowarriors.client.compat.epicfight.EpicFightCompat.menuSkips;
                mc.setScreen(new CharacterCustomScreen(null));
            }, 60));
            for (int i = 0; i < TABS.length; i++) {
                final int k = i;
                l.add(new Step(null, () -> { if (mc.screen instanceof CharacterCustomScreen s) s.testTab(TABS[k]); }, 40));
                l.add(new Step("menuweapon_" + w[1] + "_" + TAB_NAMES[k], () -> {}, 2));
            }
            l.add(new Step(null, () -> PackTests.client("menu weapons " + w[1], () -> {
                ItemStack held = mc.player == null ? ItemStack.EMPTY : mc.player.getMainHandItem();
                if (held.isEmpty()) { PackTests.log("menu weapons: no " + w[0] + " in this pack - skipped"); mc.setScreen(null); return; }
                String got = MenuWeapons.NAMES[CharacterCustomScreen.lastWeapon];
                PackTests.check("menu weapons: holding " + w[0] + " - the " + w[1] + " pose", got.equals(w[1]), "kind " + got);
                PackTests.check("menu weapons: " + w[1] + " - drawn on our model, not Epic Fight's stance",
                        com.xenowarriors.client.compat.epicfight.EpicFightCompat.menuSkips > skips0[0], "skips " + (com.xenowarriors.client.compat.epicfight.EpicFightCompat.menuSkips - skips0[0]));
                mc.setScreen(null);
            }), 5));
        }
        // powering up standing still with a weapon, in battle mode: our charge pose carrying it (not Epic Fight's standing stance)
        for (String[] w : new String[][]{{"epicfight:iron_greatsword", "greatsword"}, {"epicfight:iron_spear", "spear"}, {"minecraft:iron_sword", "sword"}}) {
            final int[] n0 = new int[2];
            l.add(new Step(null, () -> {
                PackTests.server(p -> p.setItemInHand(InteractionHand.MAIN_HAND, stack(w[0])));
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                battle(true);
            }, 20));
            l.add(new Step(null, () -> {
                n0[0] = com.xenowarriors.client.compat.epicfight.EpicFightCompat.chargeSkips; n0[1] = com.xenowarriors.client.ChargePose.weaponPoses;
                UiTest.forceCharge = true;
            }, 40));
            l.add(new Step("charge_" + w[1], () -> PackTests.client("charge " + w[1], () -> {
                PackTests.check("charging with a " + w[1] + " (battle mode, standing): our charge pose, carrying it",
                        com.xenowarriors.client.compat.epicfight.EpicFightCompat.chargeSkips > n0[0] && com.xenowarriors.client.ChargePose.weaponPoses > n0[1],
                        "kept " + (com.xenowarriors.client.compat.epicfight.EpicFightCompat.chargeSkips - n0[0]) + " posed " + (com.xenowarriors.client.ChargePose.weaponPoses - n0[1]));
            }), 2));
            l.add(new Step(null, () -> { UiTest.forceCharge = false; mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); }, 20));
        }
        l.add(new Step(null, () -> { PackTests.server(p -> p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY)); battle(false); }, 5));
    }
}
