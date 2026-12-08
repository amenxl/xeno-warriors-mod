package com.xenowarriors.mixin;

import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** An item's stack size (milk buckets stack: food.Milk). */
@Mixin(Item.class)
public interface ItemStackSizeAccessor {
    @Mutable
    @Accessor("maxStackSize")
    void xenowarriors$setMaxStackSize(int size);
}
