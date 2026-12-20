package io.github.duckysmacky.guncore.common.config.catalog.entries;

import io.github.duckysmacky.guncore.common.config.catalog.Rarity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public interface EquippableEntry {
    String getName();

    Rarity getRarity();

    ItemStack getIcon();

    ItemStack getItemStack();

    List<ItemStack> getAdditionalItemStacks();
}
