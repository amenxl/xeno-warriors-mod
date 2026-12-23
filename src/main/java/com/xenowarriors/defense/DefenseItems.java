package com.xenowarriors.defense;

import com.xenowarriors.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * What Defense mode's build time hands you (your own things wait till the wave): a Statue Token for every character
 * you can play (place it down: that character as a statue that fights from there), Barricades, the three Traps, and
 * the Battle Horn (start the wave now). They only work in Defense mode, and are taken back when the wave starts.
 */
public final class DefenseItems {
    private DefenseItems() {}

    public static final String KIND = "xw_defense_kind";

    public static final RegistryObject<Item> TOKEN = ModItems.ITEMS.register("defense_statue_token", () -> new Build(Kind.STATUE));
    public static final RegistryObject<Item> BARRICADE = ModItems.ITEMS.register("defense_barricade", () -> new Build(Kind.BARRICADE));
    public static final RegistryObject<Item> SPIKE_TRAP = ModItems.ITEMS.register("defense_spike_trap", () -> new Build(Kind.SPIKE));
    public static final RegistryObject<Item> FIRE_TRAP = ModItems.ITEMS.register("defense_fire_trap", () -> new Build(Kind.FIRE));
    public static final RegistryObject<Item> FROST_TRAP = ModItems.ITEMS.register("defense_frost_trap", () -> new Build(Kind.FROST));
    public static final RegistryObject<Item> HORN = ModItems.ITEMS.register("defense_battle_horn", () -> new Build(Kind.HORN));

    public static void init() {}

    public enum Kind {
        STATUE(0, "Place this character as a statue: it fights from there with its skills and blasts (its damage: its own stats)"),
        BARRICADE(30, "A wall three wide across the way: enemies have to break through it"),
        SPIKE(40, "Spikes: hurts every enemy on it"),
        FIRE(50, "Fire: sets enemies alight and burns them"),
        FROST(50, "Frost: slows enemies to a crawl"),
        HORN(0, "Start the wave now");
        public final int mana;
        public final String what;
        Kind(int mana, String what) { this.mana = mana; this.what = what; }
    }

    /** A Statue Token for this character (save key: "mikiko", "you3"), named for them. */
    public static ItemStack token(String key, Component name) {
        ItemStack s = new ItemStack(TOKEN.get());
        s.getOrCreateTag().putString("char", key);
        s.setHoverName(Component.literal("Statue: ").append(name).withStyle(ChatFormatting.AQUA));
        return s;
    }

    public static boolean is(ItemStack s) { return s.getItem() instanceof Build; }

    public static final class Build extends Item {
        public final Kind kind;
        Build(Kind k) { super(new Properties().stacksTo(k == Kind.STATUE || k == Kind.HORN ? 1 : 64)); kind = k; }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            if (c.getLevel().isClientSide || !(c.getPlayer() instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            if (kind == Kind.HORN) { Defense.ready(p); return InteractionResult.SUCCESS; }
            if (kind == Kind.STATUE && p.isShiftKeyDown()) { p.setItemInHand(c.getHand(), Defense.nextToken(p, c.getItemInHand())); return InteractionResult.SUCCESS; }
            Defense.place(p, kind, c.getClickedPos(), c.getItemInHand(), c.getHorizontalDirection());
            return InteractionResult.SUCCESS;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level l, net.minecraft.world.entity.player.Player pl, InteractionHand hand) {
            ItemStack s = pl.getItemInHand(hand);
            if (!l.isClientSide && kind == Kind.HORN && pl instanceof ServerPlayer p) Defense.ready(p);
            if (!l.isClientSide && kind == Kind.STATUE && pl.isShiftKeyDown() && pl instanceof ServerPlayer p) s = Defense.nextToken(p, s);
            return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal(kind.what).withStyle(ChatFormatting.GRAY));
            if (kind == Kind.STATUE) tip.add(Component.literal("Sneak + right-click: change to a character you have no token for").withStyle(ChatFormatting.GRAY));
            if (kind == Kind.STATUE) tip.add(Component.literal("Costs " + Defense.STATUE_MANA + " Mana").withStyle(ChatFormatting.BLUE));
            if (kind.mana > 0) tip.add(Component.literal("Costs " + kind.mana + " Mana (from beating enemies)").withStyle(ChatFormatting.BLUE));
            tip.add(Component.literal("Defense mode only").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
