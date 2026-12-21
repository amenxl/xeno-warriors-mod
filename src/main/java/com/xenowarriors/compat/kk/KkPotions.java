package com.xenowarriors.compat.kk;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Kingdom Keys' potions with Xeno Warriors' automatic abilities (the user: "KH potions used like Karma potions,
 * including by Auto Potion", and "a new ability that auto-uses drive recoveries"): Auto Potion drinks its Potions /
 * Hi-Potions / Elixirs when you have no healing potion; Auto Karma Potion its Ethers (their MP is Karma) when you have
 * no Karma Potion; Auto Drive Recovery its Drive Recoveries when your Drive gauge runs low. Each one used as Kingdom
 * Keys uses it (its own effect and sound).
 */
public final class KkPotions {
    private KkPotions() {}

    /** (Tests) used: healing, Karma, Drive. */
    public static int hp, mp, drive;

    /** "HP", "MP", "HPMP", "DRIVE" or "FOCUS" for one of Kingdom Keys' potions, else null. */
    public static String type(ItemStack s) {
        if (s.isEmpty() || !Kk.isKkItem(s)) return null;
        try {
            Class<?> c = Class.forName("online.kingdomkeys.kingdomkeys.item.KKPotionItem");
            if (!c.isInstance(s.getItem())) return null;
            var f = c.getDeclaredField("type");
            f.setAccessible(true);
            Object t = f.get(s.getItem());
            return t == null ? null : t.toString();
        } catch (Throwable t) { return null; }
    }

    /** Uses the first of their potions that does this ("HP": HP or HPMP; "MP": MP or HPMP; "DRIVE"). True if one was used. */
    public static boolean use(ServerPlayer p, String what) {
        if (!Kk.loaded()) return false;
        var inv = p.getInventory();
        for (int pass = 0; pass < 2; pass++) {                                      // (the one-thing potions first, then the both-at-once ones)
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                String t = type(s);
                if (t == null) continue;
                boolean fits = pass == 0 ? t.equals(what) : t.equals("HPMP") && (what.equals("HP") || what.equals("MP"));
                if (!fits) continue;
                try { s.getItem().getClass().getMethod("potionEffect", net.minecraft.world.entity.player.Player.class).invoke(s.getItem(), p); }
                catch (Throwable e) { return false; }
                String name = s.getHoverName().getString();
                s.shrink(1);
                Kk.sync(p);
                if (what.equals("HP")) hp++; else if (what.equals("MP")) mp++; else drive++;
                p.displayClientMessage(Component.literal((what.equals("HP") ? "Auto Potion" : what.equals("MP") ? "Auto Karma Potion" : "Auto Drive Recovery") + ": used a " + name)
                        .withStyle(what.equals("DRIVE") ? ChatFormatting.GOLD : what.equals("MP") ? ChatFormatting.AQUA : ChatFormatting.LIGHT_PURPLE), true);
                return true;
            }
        }
        return false;
    }

    /** Auto Drive Recovery: under one Drive gauge out of a form, or under a fifth of its Form gauge in one. */
    public static boolean driveLow(ServerPlayer p) {
        if (!Kk.loaded() || Kk.cap(p) == null) return false;
        return Kk.inDrive(p) ? Kk.fp(p) < 20 : Kk.dp(p) < 100 && Kk.maxDp(p) >= 100;
    }
}
