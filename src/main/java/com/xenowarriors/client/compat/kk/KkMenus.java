package com.xenowarriors.client.compat.kk;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.compat.kk.Kk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Kingdom Keys' menus from Xeno Warriors' (the user: "a Kingdom Keys option in the XW menu", "from any KH menu, a
 * way back to the XW menu", "the KH party menu is hidden, only XW's shown"):
 * <ul>
 *   <li>{@link #open()}: the M menu's "Kingdom Hearts" - Kingdom Keys' own menu (what its menu key does: before you've
 *   chosen your path at the Dive to the Heart, its prompt to go there).</li>
 *   <li>Every Kingdom Keys screen gets a way back, top left: to the Xeno Warriors menu it was opened from (the main menu otherwise).</li>
 *   <li>Its main menu's Party button is hidden (your party is Xeno Warriors' - the M menu's Party).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class KkMenus {
    private KkMenus() {}

    private static final String GUI = "online.kingdomkeys.kingdomkeys.client.gui.";
    /** (Tests) back buttons added, party buttons hidden. */
    public static int backs, partiesHidden;

    public static boolean available() { return Kk.loaded(); }

    /** Opens Kingdom Keys' menu as its menu key does. */
    public static boolean open() {
        Minecraft mc = Minecraft.getInstance();
        if (!available() || mc.player == null) return false;
        try {
            Object pkt = Class.forName("online.kingdomkeys.kingdomkeys.network.cts.CSSyncAllClientDataPacket").getConstructor().newInstance();
            Class.forName("online.kingdomkeys.kingdomkeys.network.PacketHandler").getMethod("sendToServer", Object.class).invoke(null, pkt);
            Object soa = Kk.call(Kk.cap(mc.player), "getSoAState", new Class<?>[0]);
            Object complete = Class.forName("online.kingdomkeys.kingdomkeys.lib.SoAState").getField("COMPLETE").get(null);
            Object dive = Class.forName("online.kingdomkeys.kingdomkeys.world.dimension.ModDimensions").getField("DIVE_TO_THE_HEART").get(null);
            if (soa != complete && mc.level.dimension() != dive) {
                mc.setScreen((Screen) Class.forName(GUI + "menu.NoChoiceMenuPopup").getConstructor().newInstance());   // (no path yet: go choose it)
                return true;
            }
            Class.forName(GUI + "GuiHelper").getMethod("openMenu").invoke(null);
            return true;
        } catch (Throwable t) {
            XenoWarriors.LOGGER.warn("Couldn't open the Kingdom Keys menu ({})", t.toString());
            return false;
        }
    }

    /** Opens one of Kingdom Keys' screens by its class (under its client.gui package; its no-argument constructor). */
    public static boolean screen(String cls) {
        Minecraft mc = Minecraft.getInstance();
        if (!available() || mc.player == null) return false;
        try {
            Object pkt = Class.forName("online.kingdomkeys.kingdomkeys.network.cts.CSSyncAllClientDataPacket").getConstructor().newInstance();
            Class.forName("online.kingdomkeys.kingdomkeys.network.PacketHandler").getMethod("sendToServer", Object.class).invoke(null, pkt);
            mc.setScreen((Screen) Class.forName(GUI + cls).getConstructor().newInstance());
            return true;
        } catch (Throwable t) {
            XenoWarriors.LOGGER.warn("Couldn't open Kingdom Keys' {} ({})", cls, t.toString());
            return false;
        }
    }

    private static boolean kkScreen(Screen s) { return s != null && s.getClass().getName().startsWith(GUI); }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post e) {
        if (!available() || !kkScreen(e.getScreen())) return;
        e.addListener(Button.builder(Component.literal(com.xenowarriors.client.menu.CameFrom.label(com.xenowarriors.client.menu.CameFrom.KK)),
                        b -> com.xenowarriors.client.menu.CameFrom.back(com.xenowarriors.client.menu.CameFrom.KK, new com.xenowarriors.client.menu.MainMenuScreen()))
                .bounds(left(e.getScreen()), 4, 64, 16).build());   // (right of its title - it used to sit on it)
        backs++;
        if (e.getScreen().getClass().getName().endsWith(".MenuEquipmentScreen"))              // its equipment: our Spell Crystals section
            e.addListener(Button.builder(Component.literal("Spell Crystals"), b -> com.xenowarriors.client.compat.kk.KhCrystalScreen.open(Minecraft.getInstance().screen))
                    .bounds(left(e.getScreen()) + 68, 4, 84, 16).build());
        hideParty(e.getScreen());
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Pre e) {
        if (available() && kkScreen(e.getScreen())) hideParty(e.getScreen());
    }

    /** Where the bar beside the menu's title starts. */
    private static int left(Screen s) { return Math.max(60, Math.round(s.width * 0.19F)); }

    private static void hideParty(Screen s) {
        if (!s.getClass().getName().equals(GUI + "menu.MenuScreen")) return;
        try {
            var f = s.getClass().getDeclaredField("party");
            f.setAccessible(true);
            if (f.get(s) instanceof AbstractWidget w && (w.visible || w.active)) { w.visible = false; w.active = false; partiesHidden++; }
        } catch (Throwable ignored) {}
    }
}
