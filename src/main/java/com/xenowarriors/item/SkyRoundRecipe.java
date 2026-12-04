package com.xenowarriors.item;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.compat.SkyTechRounds;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Sky Rounds by crafting: 8 of the same plain rounds (any kind) around a Sky Crystal -> 8 Sky Rounds of that kind. */
public class SkyRoundRecipe extends CustomRecipe {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, XenoWarriors.MOD_ID);
    public static final RegistryObject<RecipeSerializer<SkyRoundRecipe>> SERIALIZER = SERIALIZERS.register("sky_rounds", () -> new SimpleCraftingRecipeSerializer<>(SkyRoundRecipe::new));

    public SkyRoundRecipe(ResourceLocation id, CraftingBookCategory cat) { super(id, cat); }

    /** The plain kind (one round) the grid makes Sky Rounds of, or empty. */
    static ItemStack kind(CraftingContainer c) {
        if (c.getWidth() != 3 || c.getHeight() != 3) return ItemStack.EMPTY;
        if (!c.getItem(4).is(ModItems.SKY_CRYSTAL.get())) return ItemStack.EMPTY;
        ItemStack kind = ItemStack.EMPTY;
        for (int i = 0; i < 9; i++) {
            if (i == 4) continue;
            ItemStack s = c.getItem(i);
            if (!AmmoBeltItem.isAmmo(s) || SkyTechRounds.isSky(s)) return ItemStack.EMPTY;
            if (kind.isEmpty()) kind = s.copyWithCount(1);
            else if (!ItemStack.isSameItemSameTags(kind, s)) return ItemStack.EMPTY;
        }
        return kind;
    }

    @Override public boolean matches(CraftingContainer c, Level level) { return !kind(c).isEmpty(); }

    @Override public ItemStack assemble(CraftingContainer c, RegistryAccess access) { ItemStack k = kind(c); return k.isEmpty() ? ItemStack.EMPTY : SkyTechRounds.make(k.copyWithCount(8)); }

    @Override public boolean canCraftInDimensions(int w, int h) { return w >= 3 && h >= 3; }

    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
