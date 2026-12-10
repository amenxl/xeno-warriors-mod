package com.xenowarriors.skill.ffr;

import com.xenowarriors.XenoWarriors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Kamatsu Norio Style of Life is danced empty-handed: what's in your hands (main and off) is put aside while you dance -
 * kept on you (not in your inventory, so a full one doesn't matter) - and handed back, to the same slot, when it's over.
 * No picking anything up meanwhile. However it ends (the song done, quitting, logging out, the server stopping), the
 * next tick you're not dancing gives them back; dying, they're given back first, so they fall where you fell as usual.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StyleHands {
    private StyleHands() {}

    static final String KEY = "xw_sol_hands";
    /** (Tests) hands emptied, given back; pickups stopped. */
    public static int emptied, returned, pickupsStopped;

    private static CompoundTag root(Player p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG); }

    public static boolean holding(Player p) { return root(p).contains(KEY); }

    static void empty(ServerPlayer p) {
        if (holding(p)) return;
        CompoundTag t = new CompoundTag();
        int slot = p.getInventory().selected;
        t.putInt("slot", slot);
        t.put("main", p.getMainHandItem().save(new CompoundTag()));
        t.put("off", p.getOffhandItem().save(new CompoundTag()));
        CompoundTag r = root(p);
        r.put(KEY, t);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, r);
        p.getInventory().setItem(slot, ItemStack.EMPTY);
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.inventoryMenu.broadcastChanges();
        emptied++;
    }

    static void giveBack(ServerPlayer p) {
        CompoundTag r = root(p);
        if (!r.contains(KEY)) return;
        CompoundTag t = r.getCompound(KEY);
        r.remove(KEY);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, r);
        int slot = Math.max(0, Math.min(8, t.getInt("slot")));
        put(p, ItemStack.of(t.getCompound("main")), slot, false);
        put(p, ItemStack.of(t.getCompound("off")), -1, true);
        p.inventoryMenu.broadcastChanges();
        returned++;
    }

    /** Back where it was if that's free, else anywhere in the inventory, else at their feet - never lost. */
    private static void put(ServerPlayer p, ItemStack s, int slot, boolean off) {
        if (s.isEmpty()) return;
        if (off && p.getOffhandItem().isEmpty()) { p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, s); return; }
        if (!off && p.getInventory().getItem(slot).isEmpty()) { p.getInventory().setItem(slot, s); return; }
        if (!p.getInventory().add(s) && !s.isEmpty()) p.drop(s, false);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p instanceof net.minecraftforge.common.util.FakePlayer) return;
        boolean dancing = KamatsuNorio.dancing(p) && p.isAlive();
        if (dancing) {
            if (!holding(p)) { empty(p); return; }
            int slot = root(p).getCompound(KEY).getInt("slot");
            if (p.getInventory().selected != slot) {                              // (stays on the emptied slot: hands stay empty)
                p.getInventory().selected = slot;
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(slot));
            }
            if (!p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty()) {   // (something got into a hand anyway: into the inventory, or down)
                for (net.minecraft.world.InteractionHand h : net.minecraft.world.InteractionHand.values()) {
                    ItemStack s = p.getItemInHand(h);
                    if (s.isEmpty()) continue;
                    p.setItemInHand(h, ItemStack.EMPTY);
                    if (!p.getInventory().add(s) && !s.isEmpty()) p.drop(s, false);
                }
            }
        } else if (holding(p) && p.isAlive()) giveBack(p);
    }

    /** Dying mid-dance: their things back in hand first, so they drop (or are kept) like everything else. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && holding(p)) giveBack(p);
    }

    @SubscribeEvent
    public static void onPickup(EntityItemPickupEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && (KamatsuNorio.dancing(p) || holding(p))) { e.setCanceled(true); pickupsStopped++; }
    }
}
