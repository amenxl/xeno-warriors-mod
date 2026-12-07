package com.xenowarriors.client;

import com.xenowarriors.XenoWarriors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Auto Reload (an APL ability, apl.Apl): the gun in your hand (TACZ) reloads by itself the moment its magazine and
 * chamber are empty - TACZ's own reload, as if you'd pressed the key, so it only happens if you carry ammo for it
 * (no ammo: nothing). Switched off on the Passives tab / toggle wheel like the other auto abilities.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, value = Dist.CLIENT)
public final class AutoReload {
    private AutoReload() {}

    /** Ticks between tries while the gun stays empty (no ammo: TACZ just doesn't reload). */
    static final int RETRY = 40;
    private static int wait;
    private static boolean failed;
    /** (Tests) reloads started. */
    public static int started;

    /** You have it, and it's switched on. */
    public static boolean on() {
        var r = com.xenowarriors.network.AplPacket.CLIENT.ranks();
        int i = com.xenowarriors.apl.Apl.Ability.AUTO_RELOAD.ordinal();
        if (i >= r.length || r[i] <= 0) return false;
        for (var row : com.xenowarriors.network.TogglesPacket.CLIENT.rows()) if (row.id().equals("auto_reload")) return row.enabled();
        return true;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || failed) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.isPaused() || !mc.player.isAlive()) return;
        if (wait > 0) { wait--; return; }
        ItemStack held = mc.player.getMainHandItem();
        if (held.isEmpty() || !net.minecraftforge.fml.ModList.get().isLoaded("tacz") || !on()) return;
        try {
            if (empty(held)) { wait = RETRY; reload(mc); }
        } catch (Throwable t) {
            failed = true;                                                           // (a TACZ we don't know: stop trying)
            XenoWarriors.LOGGER.warn("XW auto reload: TACZ calls failed - off for this session", t);
        }
    }

    /** A TACZ gun with nothing in the magazine or the chamber. */
    static boolean empty(ItemStack s) throws Exception {
        Class<?> igun = Class.forName("com.tacz.guns.api.item.IGun");
        Object g = igun.getMethod("getIGunOrNull", ItemStack.class).invoke(null, s);
        if (g == null) return false;
        int n = (int) igun.getMethod("getCurrentAmmoCount", ItemStack.class).invoke(g, s);
        boolean chambered = false;
        try { chambered = (boolean) igun.getMethod("hasBulletInBarrel", ItemStack.class).invoke(g, s); } catch (NoSuchMethodException ignored) {}
        return n <= 0 && !chambered;
    }

    /** TACZ's own reload, as the reload key would. */
    static void reload(Minecraft mc) throws Exception {
        Class<?> op = Class.forName("com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator");
        Object o = op.getMethod("fromLocalPlayer", net.minecraft.client.player.LocalPlayer.class).invoke(null, mc.player);
        op.getMethod("reload").invoke(o);
        started++;
    }
}
