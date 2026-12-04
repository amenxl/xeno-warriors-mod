package com.xenowarriors.cake;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.stats.Stat;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Party cakes: ten flavours, each a slice-by-slice cake you eat with right-click (the bots too) - and some come
 * bigger, in two or three tiers, that take more bites. Every bite: a little food, a temporary buff of the flavour's
 * own, and stat XP (a bigger cake: a longer buff). Set out at parties - a bigger party, a better chance of a big one.
 */
public final class PartyCakes {
    private PartyCakes() {}

    /** small: one layer (7 bites); medium: two tiers (11); large: three tiers (15). */
    public enum Size {
        SMALL("", 7, 1F), MEDIUM("_tiered", 11, 1.5F), LARGE("_grand", 15, 2F);
        public final String suffix; public final int bites; public final float buff;
        Size(String suffix, int bites, float buff) { this.suffix = suffix; this.bites = bites; this.buff = buff; }
    }

    /**
     * A flavour: its buff (effect, level, seconds per bite), the stat it trains (null: all three), and which sizes it
     * comes in.
     */
    public enum Flavor {
        CHOCOLATE("chocolate", "Chocolate", () -> MobEffects.DAMAGE_BOOST, 0, 45, Stat.ATTACK, Size.SMALL, Size.MEDIUM, Size.LARGE),
        STRAWBERRY("strawberry", "Strawberry Shortcake", () -> MobEffects.REGENERATION, 0, 8, Stat.DEFENSE, Size.SMALL, Size.MEDIUM),
        VANILLA("vanilla", "Vanilla Sprinkle", () -> MobEffects.MOVEMENT_SPEED, 0, 60, Stat.SPEED, Size.SMALL, Size.MEDIUM),
        LEMON("lemon", "Lemon Drizzle", () -> MobEffects.DIG_SPEED, 1, 60, null, Size.SMALL),
        MATCHA("matcha", "Matcha", () -> MobEffects.ABSORPTION, 0, 60, Stat.DEFENSE, Size.SMALL),
        RED_VELVET("red_velvet", "Red Velvet", () -> MobEffects.DAMAGE_RESISTANCE, 0, 40, Stat.DEFENSE, Size.SMALL, Size.MEDIUM, Size.LARGE),
        BLUEBERRY("blueberry", "Blueberry", () -> MobEffects.JUMP, 1, 60, Stat.SPEED, Size.SMALL),
        RAINBOW("rainbow", "Rainbow Birthday", () -> MobEffects.LUCK, 0, 120, null, Size.SMALL, Size.MEDIUM, Size.LARGE),
        CARROT("carrot", "Carrot", () -> MobEffects.NIGHT_VISION, 0, 120, Stat.SPEED, Size.SMALL),
        BLACK_FOREST("black_forest", "Black Forest", () -> MobEffects.FIRE_RESISTANCE, 0, 60, Stat.ATTACK, Size.SMALL, Size.MEDIUM, Size.LARGE);

        public final String id, title; public final Supplier<MobEffect> effect; public final int amp, seconds; public final Stat stat; public final Size[] sizes;
        Flavor(String id, String title, Supplier<MobEffect> effect, int amp, int seconds, Stat stat, Size... sizes) {
            this.id = id; this.title = title; this.effect = effect; this.amp = amp; this.seconds = seconds; this.stat = stat; this.sizes = sizes;
        }
    }

    /** Stat XP a bite gives (each stat, for an all-round one: a third). */
    public static final float XP_PER_BITE = 12F;

    public record Kind(Flavor flavor, Size size, RegistryObject<Block> block, RegistryObject<Item> item) {
        public String name() { return flavor.id + "_cake" + size.suffix; }
    }

    public static final List<Kind> KINDS = new ArrayList<>();

    /** Registers the cakes (called before the block and item lists are handed to the game). */
    public static void init() {
        if (!KINDS.isEmpty()) return;
        for (Flavor f : Flavor.values())
            for (Size s : f.sizes) {
                String name = f.id + "_cake" + s.suffix;
                RegistryObject<Block> b = com.xenowarriors.sky.ModBlocks.BLOCKS.register(name, () -> new PartyCakeBlock(f, s,
                        BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.5F).sound(SoundType.WOOL).noOcclusion().pushReaction(PushReaction.DESTROY)));
                RegistryObject<Item> it = com.xenowarriors.item.ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties().stacksTo(1)) {
                    @Override
                    public void appendHoverText(net.minecraft.world.item.ItemStack st, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level l,
                                                List<net.minecraft.network.chat.Component> tip, net.minecraft.world.item.TooltipFlag flag) {
                        tip.add(net.minecraft.network.chat.Component.literal(s.bites + " bites - each: ").append(net.minecraft.network.chat.Component.translatable(f.effect.get().getDescriptionId()))
                                .append((f.amp > 0 ? " " + (f.amp + 1) : "") + " " + Math.round(f.seconds * s.buff) + "s, +" + (f.stat == null ? "XP in every stat" : (int) XP_PER_BITE + " " + f.stat.name().charAt(0) + f.stat.name().substring(1).toLowerCase() + " XP"))
                                .withStyle(net.minecraft.ChatFormatting.GRAY));
                    }
                });
                KINDS.add(new Kind(f, s, b, it));
            }
    }

    /** All the cakes of this size. */
    public static List<Kind> of(Size s) { List<Kind> l = new ArrayList<>(); for (Kind k : KINDS) if (k.size() == s) l.add(k); return l; }

    /**
     * A cake for a party of this many: the bigger the party, the better the chance of a big one (from 3 guests a
     * tiered one can come out; from 5, a grand one; a party of 10 or more: mostly big ones).
     */
    public static Kind forParty(int guests, Random r) {
        float large = Math.max(0F, Math.min(0.55F, 0.08F * (guests - 4)));
        float medium = Math.max(0F, Math.min(0.45F, 0.12F * (guests - 2)));
        float roll = r.nextFloat();
        Size s = roll < large ? Size.LARGE : roll < large + medium ? Size.MEDIUM : Size.SMALL;
        List<Kind> l = of(s);
        return l.get(r.nextInt(l.size()));
    }

    public static void ensureLoaded() { XenoWarriors.LOGGER.debug("{} party cakes", KINDS.size()); }
}
