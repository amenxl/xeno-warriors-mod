package com.xenowarriors.client.compat.kk;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.ClientCharacterData;
import com.xenowarriors.client.ModKeyMappings;
import com.xenowarriors.compat.kk.Kk;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The summon key with Kingdom Keys (the user: "hold G to choose between summoning a Keyblade or the XW weapon - the XW
 * weapon by default"): tap it to summon what you picked; hold it to pick (a little menu: your Xeno Warriors weapon or
 * your Keyblade). Kingdom Keys' own summon key, when it's on the same key, is left to this (so one press doesn't do
 * both). Mikiko and Rhalix keep their own summon key (holding it already channels her blade / opens the form wheel):
 * for them, sneak + tap summons the Keyblade.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class KkSummonClient {
    private KkSummonClient() {}

    public static final int HOLD = 8;
    private static int held = -1;
    private static Boolean keyblade;
    /** (Tests) Keyblade summons sent, choosers opened. */
    public static int summons, choosers;

    private static Path file() { return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("xenowarriors-summon.txt"); }

    /** What a tap summons: the Keyblade (true) or the Xeno Warriors weapon (false, the default). */
    public static boolean keyblade() {
        if (keyblade == null) {
            try { keyblade = Files.exists(file()) && Files.readString(file()).trim().equals("keyblade"); } catch (Exception e) { keyblade = false; }
        }
        return keyblade;
    }

    public static void setKeyblade(boolean k) {
        keyblade = k;
        try { Files.createDirectories(file().getParent()); Files.writeString(file(), k ? "keyblade" : "xw"); } catch (Exception ignored) {}
    }

    private static boolean ownKey(CharacterType t) { return t == CharacterType.MIKIKO || t == CharacterType.RHALIX; }

    /** One of Kingdom Keys' key mappings (null: none / not installed). */
    private static net.minecraft.client.KeyMapping kkKey(String which) {
        try {
            Class<?> kb = Class.forName("online.kingdomkeys.kingdomkeys.handler.InputHandler$Keybinds");
            Object v = kb.getField(which).get(null);
            return (net.minecraft.client.KeyMapping) kb.getField("keybinding").get(v);
        } catch (Throwable t) { return null; }
    }

    /**
     * Kingdom Keys' keys that sit on the same key as ours are ours (their presses are taken before it reads them): its
     * summon key (the summon key does both - tap / hold), and its menu key (the M menu opens; its menu is the M menu's
     * "Kingdom Hearts").
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onKey(InputEvent.Key e) {
        if (!Kk.loaded()) return;
        var k = kkKey("SUMMON_KEYBLADE");
        if (k != null && k.getKey().equals(ModKeyMappings.SUMMON_BLADE.getKey())) while (k.consumeClick()) { }
        var m = kkKey("OPENMENU");
        if (m != null && m.getKey().equals(ModKeyMappings.STATS_MENU.getKey())) while (m.consumeClick()) { }
    }

    /** Sends Kingdom Keys' own summon (it summons / puts away your equipped Keyblade). */
    public static void summonKeyblade() {
        try {
            Object pkt = Class.forName("online.kingdomkeys.kingdomkeys.network.cts.CSSummonKeyblade").getConstructor().newInstance();
            Class.forName("online.kingdomkeys.kingdomkeys.network.PacketHandler").getMethod("sendToServer", Object.class).invoke(null, pkt);
            summons++;
        } catch (Throwable t) { XenoWarriors.LOGGER.warn("Kingdom Keys compat: summon failed ({})", t.toString()); }
    }

    /**
     * From the summon-key handling (BladeChannelClient), first: true = handled here (the rest of the summon key's
     * handling is skipped this tick).
     */
    public static boolean keyTick(Minecraft mc) {
        if (!Kk.loaded() || mc.player == null) { held = -1; return false; }
        CharacterType t = ClientCharacterData.getLocal();
        boolean down = mc.screen == null && ModKeyMappings.SUMMON_BLADE.isDown();
        if (ownKey(t)) {                                                              // Mikiko / Rhalix: sneak + tap for the Keyblade
            if (down && mc.player.isShiftKeyDown()) { if (held < 0) { held = 0; summonKeyblade(); } return true; }
            if (!down && held >= 0) { held = -1; return true; }
            return held >= 0;
        }
        if (down) {
            if (held < 0) held = 0;
            else if (++held == HOLD) { mc.setScreen(new Chooser()); choosers++; }
            return true;
        }
        if (held >= 0 && held < HOLD) {                                               // a tap
            held = -1;
            if (keyblade()) summonKeyblade();
            else xwWeapon(mc, t);
            return true;
        }
        held = -1;
        return mc.screen instanceof Chooser;
    }

    /** The Xeno Warriors weapon's own tap (what the summon key did before). */
    private static void xwWeapon(Minecraft mc, CharacterType t) {
        if (t == CharacterType.KAERU) ModNetwork.sendToServer(new com.xenowarriors.network.SummonBladePacket());
        else if (com.xenowarriors.forms.SignatureWeapons.has(t)) ModNetwork.sendToServer(new com.xenowarriors.network.FormPickPacket(com.xenowarriors.network.FormPickPacket.TAP, -1));
        else mc.player.displayClientMessage(Component.literal("No Xeno Warriors weapon to summon - hold the summon key to pick the Keyblade").withStyle(ChatFormatting.GRAY), true);
    }

    /** Hold the summon key: pick what a tap summons. */
    public static final class Chooser extends Screen {
        Chooser() { super(Component.literal("Summon")); }

        @Override protected void init() {
            int cx = width / 2, cy = height / 2;
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal((keyblade() ? "" : "> ") + "Xeno Warriors weapon"), b -> pick(false)).bounds(cx - 130, cy - 10, 125, 20).build());
            addRenderableWidget(com.xenowarriors.client.menu.Flat.orGrey(null, Component.literal((keyblade() ? "> " : "") + "Keyblade"), b -> pick(true)).bounds(cx + 5, cy - 10, 125, 20).build());
        }

        private void pick(boolean k) {
            setKeyblade(k);
            onClose();
            if (minecraft.player != null) minecraft.player.displayClientMessage(Component.literal("The summon key now summons your " + (k ? "Keyblade" : "Xeno Warriors weapon")).withStyle(ChatFormatting.GOLD), true);
        }

        @Override public boolean isPauseScreen() { return false; }

        @Override public void render(GuiGraphics g, int mx, int my, float pt) {
            g.fill(0, 0, width, height, 0x60000000);
            g.drawCenteredString(font, "What does the summon key summon?", width / 2, height / 2 - 30, 0xFFE070);
            super.render(g, mx, my, pt);
        }
    }
}
