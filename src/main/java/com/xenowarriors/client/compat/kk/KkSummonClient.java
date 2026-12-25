package com.xenowarriors.client.compat.kk;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.ClientCharacterData;
import com.xenowarriors.client.ModKeyMappings;
import com.xenowarriors.compat.kk.Kk;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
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
 * weapon by default"): tap it to summon what you picked; hold it for the weapon wheel (forms/FormWheelScreen), which
 * has a slice for the Keyblade - Mikiko's and Rhalix's forms and everyone else's one weapon round the rest of it. The
 * pick is kept per character. Kingdom Keys' own summon key, when it's on the same key, is left to this (so one press
 * doesn't do both). Mikiko and Rhalix: sneak + tap summons the Keyblade too, whatever's picked.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class KkSummonClient {
    private KkSummonClient() {}

    public static final int HOLD = 8;
    private static int held = -1;
    /** (Tests) Keyblade summons sent, choosers opened. */
    public static int summons, choosers;

    private static Path file() { return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("xenowarriors-summon.txt"); }

    private static java.util.Map<String, Boolean> picks;

    private static String who() { return ClientCharacterData.getLocal().getId(); }

    /** What a tap summons: the Keyblade (true) or the Xeno Warriors weapon (false, the default) - picked per character. */
    public static boolean keyblade() {
        if (picks == null) {
            picks = new java.util.TreeMap<>();
            try {
                if (Files.exists(file())) for (String l : Files.readAllLines(file())) {
                    int k = l.indexOf('=');
                    if (k > 0) picks.put(l.substring(0, k).trim(), l.substring(k + 1).trim().equals("keyblade"));
                    else if (!l.isBlank()) picks.put("*", l.trim().equals("keyblade"));   // (the one pick for everybody there used to be: not Mikiko's or Rhalix's)
                }
            } catch (Exception e) { XenoWarriors.LOGGER.warn("Couldn't read the summon picks ({})", e.toString()); }
        }
        return picks.getOrDefault(who(), !ownKey(ClientCharacterData.getLocal()) && picks.getOrDefault("*", false));
    }

    public static void setKeyblade(boolean k) {
        if (keyblade() == k) return;
        picks.put(who(), k);
        StringBuilder b = new StringBuilder();
        picks.forEach((c, v) -> b.append(c).append('=').append(v ? "keyblade" : "xw").append('\n'));
        try { Files.createDirectories(file().getParent()); Files.writeString(file(), b.toString()); } catch (Exception ignored) {}
    }

    /** The equipped Keyblade, for the wheel (a Kingdom Key when none can be read). */
    public static net.minecraft.world.item.ItemStack icon() {
        try {
            Object chain = Kk.call(Kk.cap(Minecraft.getInstance().player), "getEquippedKeychain", new Class<?>[]{net.minecraft.resources.ResourceLocation.class}, new net.minecraft.resources.ResourceLocation("kingdomkeys", "none"));
            if (chain instanceof net.minecraft.world.item.ItemStack s && !s.isEmpty()
                    && s.getItem().getClass().getMethod("toSummon").invoke(s.getItem()) instanceof net.minecraft.world.item.Item i) return new net.minecraft.world.item.ItemStack(i);
        } catch (Throwable ignored) {}
        var it = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("kingdomkeys", "kingdom_key"));
        return it == null ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(it);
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
            else if (++held == HOLD) { held = -1; com.xenowarriors.client.forms.FormsClient.openWheel(mc, false); choosers++; }
            return true;
        }
        if (held >= 0 && held < HOLD) {                                               // a tap
            held = -1;
            if (keyblade()) summonKeyblade();
            else xwWeapon(mc, t);
            return true;
        }
        held = -1;
        return mc.screen instanceof com.xenowarriors.client.forms.FormWheelScreen;
    }

    /** The Xeno Warriors weapon's own tap (what the summon key did before). */
    public static void xwWeapon(Minecraft mc, CharacterType t) {
        if (t == CharacterType.KAERU) ModNetwork.sendToServer(new com.xenowarriors.network.SummonBladePacket());
        else if (com.xenowarriors.forms.SignatureWeapons.has(t)) ModNetwork.sendToServer(new com.xenowarriors.network.FormPickPacket(com.xenowarriors.network.FormPickPacket.TAP, -1));
        else mc.player.displayClientMessage(Component.literal("No Xeno Warriors weapon to summon - hold the summon key to pick the Keyblade").withStyle(ChatFormatting.GRAY), true);
    }
}
