package com.xenowarriors.distortion;

import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;

/** The made Distortions' items: the Corrupted Soul's Dark Blade. */
public final class DistortionItems {
    private DistortionItems() {}

    public static final RegistryObject<Item> DARK_BLADE = com.xenowarriors.item.ModItems.ITEMS.register("soul_dark_blade", () -> new DarkBladeItem(new Item.Properties()));

    public static void init() {}
}
