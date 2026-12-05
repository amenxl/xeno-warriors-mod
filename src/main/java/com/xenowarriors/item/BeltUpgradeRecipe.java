package com.xenowarriors.item;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;

/**
 * Upgrading an Ammo Belt to the next tier - the belt in the middle of a crafting table, the same thing on its four
 * sides and the same thing in its four corners; the rounds inside come along:
 * <ul>
 *   <li>Heavy Ammo Belt: iron ingots on the sides, leather in the corners;</li>
 *   <li>Armored Ammo Belt: diamonds on the sides, iron blocks in the corners;</li>
 *   <li>Sky Ammo Belt: netherite ingots on the sides, Sky Crystals in the corners.</li>
 * </ul>
 */
public class BeltUpgradeRecipe extends CustomRecipe {
    public static final RegistryObject<RecipeSerializer<BeltUpgradeRecipe>> SERIALIZER =
            SkyRoundRecipe.SERIALIZERS.register("ammo_belt_upgrade", () -> new SimpleCraftingRecipeSerializer<>(BeltUpgradeRecipe::new));

    /** Called from the mod constructor: loads the class so SERIALIZER is registered in time. */
    public static void init() {}

    public BeltUpgradeRecipe(ResourceLocation id, CraftingBookCategory cat) { super(id, cat); }

    /** What goes on the four sides and in the four corners for this tier. */
    static Item[] parts(AmmoBeltItem.Tier to) {
        return switch (to) {
            case HEAVY -> new Item[]{Items.IRON_INGOT, Items.LEATHER};
            case ARMORED -> new Item[]{Items.DIAMOND, Items.IRON_BLOCK};
            case SKY -> new Item[]{Items.NETHERITE_INGOT, ModItems.SKY_CRYSTAL.get()};
            default -> null;
        };
    }

    /** For the tooltip / guide. */
    public static String needs(AmmoBeltItem.Tier to) {
        return switch (to) {
            case HEAVY -> "4 iron ingots on its sides, 4 leather in the corners";
            case ARMORED -> "4 diamonds on its sides, 4 iron blocks in the corners";
            case SKY -> "4 netherite ingots on its sides, 4 Sky Crystals in the corners";
            default -> "";
        };
    }

    public static RegistryObject<Item> itemOf(AmmoBeltItem.Tier t) {
        return switch (t) {
            case HEAVY -> ModItems.HEAVY_AMMO_BELT;
            case ARMORED -> ModItems.ARMORED_AMMO_BELT;
            case SKY -> ModItems.SKY_AMMO_BELT;
            default -> ModItems.AMMO_BELT;
        };
    }

    /** The belt this grid upgrades (the middle), or empty. */
    static ItemStack from(CraftingContainer c) {
        if (c.getWidth() != 3 || c.getHeight() != 3) return ItemStack.EMPTY;
        ItemStack mid = c.getItem(4);
        if (!(mid.getItem() instanceof AmmoBeltItem belt) || belt.tier().next() == null) return ItemStack.EMPTY;
        Item[] p = parts(belt.tier().next());
        if (p == null) return ItemStack.EMPTY;
        for (int i : new int[]{1, 3, 5, 7}) if (!c.getItem(i).is(p[0])) return ItemStack.EMPTY;
        for (int i : new int[]{0, 2, 6, 8}) if (!c.getItem(i).is(p[1])) return ItemStack.EMPTY;
        return mid;
    }

    @Override public boolean matches(CraftingContainer c, Level level) { return !from(c).isEmpty(); }

    @Override
    public ItemStack assemble(CraftingContainer c, RegistryAccess access) {
        ItemStack mid = from(c);
        if (mid.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(itemOf(((AmmoBeltItem) mid.getItem()).tier().next()).get());
        if (mid.hasTag()) out.setTag(mid.getTag().copy());                   // (the rounds - and anything else on it - come along)
        return out;
    }

    @Override public boolean canCraftInDimensions(int w, int h) { return w >= 3 && h >= 3; }

    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
