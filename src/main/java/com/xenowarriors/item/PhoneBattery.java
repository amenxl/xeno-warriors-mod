package com.xenowarriors.item;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The phone's battery (0-100%, on the phone itself). It runs down while you carry it - a full charge lasts about two
 * hours of play on a Smartphone, an hour and a half on a Flip Phone, an hour on a Brick Phone - four times as fast on a
 * call, and each app action costs a little (backup and side missions more). Flat, it won't open (calls end). Charge it
 * with a Battery Pack (right-click, it's in your inventory), or play a Lightning character: their phones charge
 * themselves as they carry them.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class PhoneBattery {
    private PhoneBattery() {}

    public static final String KEY = "XwBattery";
    /** A full charge lasts this many hours of play, by model (Smartphone, Flip Phone, Brick Phone). */
    public static final double[] HOURS = {2.0, 1.5, 1.0};
    /** On a call it runs down this much faster; a Lightning character's phones gain this much a second. */
    public static final double CALL_MULT = 4.0, LIGHTNING_PER_SEC = 1.0;
    /** What an action costs (%): opening the phone, a call, backup, starting a side mission. */
    public static final float OPEN = 0.3F, CALL = 1.5F, BACKUP = 5F, SIDE = 3F;
    /** (Tests) */
    public static int died, charged, refused;
    public static boolean testNoDrain;

    public static float level(ItemStack s) {
        if (!(s.getItem() instanceof PhoneItem)) return 0;
        return s.hasTag() && s.getTag().contains(KEY) ? s.getTag().getFloat(KEY) : 100F;
    }

    public static void set(ItemStack s, float v) { s.getOrCreateTag().putFloat(KEY, Math.max(0, Math.min(100, v))); }

    public static boolean dead(ItemStack s) { return level(s) <= 0F; }

    /** The phone they're using: in a hand, else the first one they carry (empty if none). */
    public static ItemStack phone(Player p) {
        if (p.getMainHandItem().getItem() instanceof PhoneItem) return p.getMainHandItem();
        if (p.getOffhandItem().getItem() instanceof PhoneItem) return p.getOffhandItem();
        for (ItemStack s : p.getInventory().items) if (s.getItem() instanceof PhoneItem) return s;
        return ItemStack.EMPTY;
    }

    /** Spends some battery for an action; false (and a message) if the phone's flat. No phone at all (a test, a command): free. */
    public static boolean use(ServerPlayer p, float cost) {
        ItemStack s = phone(p);
        if (s.isEmpty() || p.isCreative()) return true;
        if (dead(s)) { deadMessage(p); refused++; return false; }
        set(s, level(s) - cost);
        return true;
    }

    public static void deadMessage(Player p) {
        p.displayClientMessage(Component.literal("Your phone's battery is dead - charge it with a Battery Pack" + (lightning(p) ? " (or just wait: your lightning's charging it)" : "")).withStyle(ChatFormatting.RED), true);
    }

    /** A Lightning character (its element, or a created character's first or second element). */
    public static boolean lightning(Player p) {
        if (com.xenowarriors.ka.Elements.of(p) == com.xenowarriors.ka.Element.LIGHTNING) return true;
        if (p instanceof ServerPlayer sp && com.xenowarriors.character.ModCapabilities.getType(sp) == com.xenowarriors.character.CharacterType.YOU) {
            var s = com.xenowarriors.you.You.slot(sp);
            return s != null && (s.element == com.xenowarriors.ka.Element.LIGHTNING || s.element2 == com.xenowarriors.ka.Element.LIGHTNING);
        }
        return false;
    }

    /** Once a second: carried phones run down (faster on a call), or charge up for a Lightning character. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 11 || p.isSpectator()) return;
        boolean zap = lightning(p);
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!(s.getItem() instanceof PhoneItem)) continue;
            float was = level(s);
            if (zap) { if (was < 100F) { set(s, was + (float) LIGHTNING_PER_SEC); charged++; } continue; }
            if (testNoDrain || p.isCreative() || was <= 0F) continue;
            double perSec = 100.0 / (HOURS[PhoneItem.style(s)] * 3600.0) * (PhoneItem.onCall(s) ? CALL_MULT : 1.0);
            float now = (float) (was - perSec);
            set(s, now);
            if (now <= 0F) {
                died++;
                if (PhoneItem.onCall(s)) com.xenowarriors.item.PhoneCalls.hangUp(p);
                p.displayClientMessage(Component.literal("Your phone died! Charge it with a Battery Pack.").withStyle(ChatFormatting.RED), false);
            } else if (was > 15F && now <= 15F)
                p.displayClientMessage(Component.literal("Your phone's battery is low (15%).").withStyle(ChatFormatting.GOLD), true);
        }
    }
}
