package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.character.PlayerCharacter;
import com.xenowarriors.character.Race;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.client.compat.DmzSlotLooks;
import com.xenowarriors.client.distortion.DistortionLookScreen;
import com.xenowarriors.client.forms.FormWheelScreen;
import com.xenowarriors.client.menu.CameFrom;
import com.xenowarriors.client.menu.CharacterCustomScreen;
import com.xenowarriors.client.menu.MainMenuScreen;
import com.xenowarriors.client.screen.CharacterSelectScreen;
import com.xenowarriors.client.you.YouClient;
import com.xenowarriors.client.you.YouSlotsScreen;
import com.xenowarriors.compat.DmzPerCharacter;
import com.xenowarriors.ka.Element;
import com.xenowarriors.you.YouSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

import java.util.List;

/**
 * (focus "packfaces") Your own warriors' list: every head its own (skin, painted face, Dragon Ball hair), previews that
 * don't follow the mouse, borrowed eyes for each character; ways back to the menu a screen was opened from; the G wheel
 * with the Keyblade; the Spell Crystals button.
 */
final class PackFacesTests {
    private PackFacesTests() {}

    private static YouSlot slot(String name, Race r, int dkind, String face, String eye, Element el) {
        YouSlot s = new YouSlot();
        s.name = name; s.race = r; s.element = el;
        if (r == Race.DISTORTION) { s.dkind = dkind; s.dface = face; s.deye = eye; }
        return s;
    }

    /** A saved Dragon Ball character with this hair, under a slot's key. */
    private static void hair(ServerPlayer p, int slot, int id, String colour) {
        try {
            Object d = DmzPerCharacter.blank(p), c = d.getClass().getMethod("getCharacter").invoke(d);
            c.getClass().getMethod("setHairId", int.class).invoke(c, id);
            c.getClass().getMethod("setHairColor", String.class).invoke(c, colour);
            PackTests.log("faces: hair for slot " + slot + " stored " + DmzPerCharacter.store(p, PlayerCharacter.key(CharacterType.YOU, slot), DmzPerCharacter.saveData(d)));
        } catch (Throwable t) { PackTests.log("faces: hair " + t); }
    }

    private static Screen custom, main;

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> PackTests.server(p -> {
            com.xenowarriors.character.Seasons.set(p.server, 3);
            PackTests.arena(p); PackTests.clear(p); p.setGameMode(GameType.SURVIVAL);
            var d = p.getCapability(ModCapabilities.PLAYER_CHARACTER).orElseThrow(IllegalStateException::new);
            YouSlot a = slot("Ember", Race.FOX_KIN, 0, "", "", Element.FIRE), b = slot("Volt", Race.HUMAN, 0, "", "", Element.LIGHTNING);
            b.dmzHair = true;
            YouSlot c = slot("Vessel", Race.DISTORTION, 0, "frown", "slit", Element.FIRE), e = slot("Caster", Race.DISTORTION, 1, "none", "char:lexy", Element.SHADOW);
            e.dHair = 4; e.dHairColour = 0xE0E0F0;
            YouSlot f = slot("Goldie", Race.HUMAN, 0, "", "", Element.WIND); f.dmzHair = true;
            YouSlot g = slot("Saiyan", Race.HUMAN, 0, "", "", Element.WATER); g.dmzLook = true;
            d.youSlots[0] = a; d.youSlots[1] = b; d.youSlots[2] = c; d.youSlots[4] = e; d.youSlots[5] = f; d.youSlots[6] = g;
            hair(p, 1, 2, "#20C0FF"); hair(p, 5, 4, "#FFD020"); hair(p, 6, 5, "#201010");
            YouSlot s = slot("LostSoul", Race.DISTORTION, 2, "plain", "glare", Element.FIRE); s.dmzHair = true;
            PackDistortionTests.become(p, 3, s, 60);
        }), 60));
        l.add(new Step(null, () -> PackTests.server(DmzPerCharacter::markCreatedForTest), 40));
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.you.YouSlots.send(p, true)), 40));
        l.add(new Step("faces_slots", () -> {
            PackTests.check("faces: playing the fourth, its list up", mc.screen instanceof YouSlotsScreen && YouClient.current == 3, "slot " + YouClient.current + " " + mc.screen);
            PackTests.check("faces: the others' Dragon Ball looks known here", DmzSlotLooks.known(1) && DmzSlotLooks.known(5) && DmzSlotLooks.known(3), "");
            PackTests.check("faces: your own Dragon Ball character put back after", DmzSlotLooks.swaps > 0, "swaps " + DmzSlotLooks.swaps);
        }, 10));
        for (String eye : new String[]{"lexy", "logan", "kill", "ultima", "yuri", "aioni", "rhalix", "mikiko", "ava", "stevie", "athrea"})
            l.add(new Step("faces_eye_" + eye, () -> { YouSlot s = slot("Look", Race.DISTORTION, 1, "none", "char:" + eye, Element.FIRE); mc.setScreen(new DistortionLookScreen(s, null, x -> {})); }, 8));
        l.add(new Step("faces_look_soul", () -> mc.setScreen(new DistortionLookScreen(YouClient.slots[3], 3, null, x -> {})), 8));
        l.add(new Step("faces_creator", () -> mc.setScreen(new com.xenowarriors.client.you.YouCreatorScreen(8)), 8));
        l.add(new Step("faces_skin", () -> mc.setScreen(new com.xenowarriors.client.you.YouSkinScreen("Volt", "", null, x -> {})), 8));
        l.add(new Step("faces_tail", () -> mc.setScreen(new com.xenowarriors.client.you.YouFeatureScreen(0, YouClient.slots[0], null)), 8));
        l.add(new Step("faces_select", () -> mc.setScreen(new CharacterSelectScreen()), 20));
        // ways back
        l.add(new Step(null, () -> mc.setScreen(null), 5));
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.MIKIKO)), 60));
        l.add(new Step(null, () -> { mc.setScreen(null); main = new MainMenuScreen(); mc.setScreen(main); CharacterCustomScreen.open(main); custom = mc.screen; ((CharacterCustomScreen) custom).tab(6); }, 25));
        l.add(new Step("faces_custom_abilities", () -> com.xenowarriors.client.compat.kk.KkMenus.screen("menu.abilities.MenuAbilitiesScreen"), 25));
        l.add(new Step("faces_kh_abilities", () -> {
            PackTests.check("back: Kingdom Hearts' abilities know they came from Customization", CameFrom.from(CameFrom.KK) == custom && CameFrom.label(CameFrom.KK).contains("Back"), "from " + CameFrom.from(CameFrom.KK));
            com.xenowarriors.client.compat.kk.KkMenus.screen("menu.items.equipment.MenuEquipmentScreen");
        }, 15));
        l.add(new Step(null, () -> com.xenowarriors.client.compat.kk.KhCrystalScreen.open(mc.screen), 15));
        l.add(new Step("faces_crystals", () -> mc.screen.onClose(), 15));
        l.add(new Step(null, () -> {
            boolean kk = mc.screen != null && mc.screen.getClass().getName().contains("MenuEquipmentScreen");
            CameFrom.back(CameFrom.KK, new MainMenuScreen());
            PackTests.check("back: ...through the crystals and out to Customization again", kk && mc.screen == custom, "kk " + kk + " screen " + mc.screen);
            com.xenowarriors.client.compat.kk.KhCrystalScreen.open(mc.screen);
        }, 10));
        l.add(new Step(null, () -> { mc.screen.onClose(); PackTests.check("back: crystals opened from Customization go back there", mc.screen == custom, "" + mc.screen); mc.screen.onClose(); }, 5));
        l.add(new Step(null, () -> { PackTests.check("back: Customization back to the main menu", mc.screen == main, "" + mc.screen); PackTests.allowDmz = true; com.xenowarriors.client.compat.DmzMenu.open(); }, 30));
        l.add(new Step("faces_dmz_menu", () -> PackTests.check("back: DragonMineZ's menu knows too", CameFrom.from(CameFrom.DMZ) == main, "" + CameFrom.from(CameFrom.DMZ) + " on " + mc.screen), 5));
        l.add(new Step(null, () -> { CameFrom.back(CameFrom.DMZ, null); PackTests.allowDmz = false; boolean m = mc.screen == main; mc.setScreen(new CharacterSelectScreen()); mc.screen.onClose(); PackTests.check("back: character select's too", m && mc.screen == main, m + " " + mc.screen); mc.setScreen(null); }, 10));
        // the G wheel
        l.add(new Step(null, () -> { FormWheelScreen.testHover = null; com.xenowarriors.client.forms.FormsClient.testOpenWheel(); }, 20));
        l.add(new Step("faces_wheel_mikiko", () -> PackTests.check("wheel: Mikiko's has the Keyblade on it", mc.screen instanceof FormWheelScreen w && w.slicesForTest().contains(FormWheelScreen.KEYBLADE) && w.slicesForTest().size() > 5, "" + mc.screen), 5));
        l.add(new Step(null, () -> { FormWheelScreen.testHover = FormWheelScreen.KEYBLADE; }, 5));
        l.add(new Step("faces_wheel_keyblade", () -> { if (mc.screen instanceof FormWheelScreen w) w.release(); PackTests.check("wheel: picking the Keyblade sends its summon and a tap does it from now on", com.xenowarriors.client.compat.kk.KkSummonClient.summons > 0 && com.xenowarriors.client.compat.kk.KkSummonClient.keyblade(), "summons " + com.xenowarriors.client.compat.kk.KkSummonClient.summons); }, 20));
        l.add(new Step(null, () -> { FormWheelScreen.testHover = com.xenowarriors.forms.Form.BLADE; com.xenowarriors.client.forms.FormsClient.testOpenWheel(); }, 10));
        l.add(new Step(null, () -> { if (mc.screen instanceof FormWheelScreen w) w.release(); FormWheelScreen.testHover = null; }, 20));
        l.add(new Step(null, () -> PackTests.server(p -> PackTests.check("wheel: the Hekublade slice summons it", com.xenowarriors.mikiko.Hekublade.holding(p) || p.getInventory().contains(new net.minecraft.world.item.ItemStack(com.xenowarriors.item.ModItems.HEKUBLADE.get())), "" + p.getMainHandItem())), 5));
        // held down for real: a press that stays opens it (it used to call the blade)
        l.add(new Step(null, () -> com.xenowarriors.client.ModKeyMappings.SUMMON_BLADE.setDown(true), 3));
        for (int i = 0; i < 6; i++) l.add(new Step(null, () -> { if (mc.screen == null) com.xenowarriors.client.ModKeyMappings.SUMMON_BLADE.setDown(true); }, 2));
        l.add(new Step(null, () -> { com.xenowarriors.client.ModKeyMappings.SUMMON_BLADE.setDown(false); PackTests.check("wheel: holding G as Mikiko opens it", com.xenowarriors.client.forms.FormsClient.wheels >= 2, "opened " + com.xenowarriors.client.forms.FormsClient.wheels + " held " + com.xenowarriors.client.forms.FormsClient.heldForTest() + " screen " + mc.screen + " as " + com.xenowarriors.client.ClientCharacterData.getLocal()); mc.setScreen(null); }, 10));
        l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.character.CharacterManager.setCharacter(p, CharacterType.MAX)), 40));
        l.add(new Step(null, () -> com.xenowarriors.client.forms.FormsClient.testOpenWheel(), 20));
        l.add(new Step("faces_wheel_max", () -> PackTests.check("wheel: Max's: his knife and the Keyblade", mc.screen instanceof FormWheelScreen w && w.slicesForTest().equals(List.of(FormWheelScreen.WEAPON, FormWheelScreen.KEYBLADE)), "" + mc.screen), 5));
        l.add(new Step(null, () -> mc.setScreen(null), 5));
        l.add(new Step(null, () -> PackTests.server(p -> p.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> { for (int i = 0; i < 7; i++) d.youSlots[i] = new YouSlot(); })), 5));
    }
}
