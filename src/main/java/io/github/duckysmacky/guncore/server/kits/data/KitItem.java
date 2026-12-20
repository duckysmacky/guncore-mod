package io.github.duckysmacky.guncore.server.kits.data;

import io.github.duckysmacky.guncore.common.config.catalog.entries.ItemEntry;
import io.github.duckysmacky.guncore.common.util.ItemUtils;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public class KitItem {
    private final String id;
    private final int amount;
    /** Null when 0, so it is left out of the file */
    private final Integer damage;
    private final String nbtData;

    public KitItem(String id, int amount, Integer damage, String nbtData) {
        this.id = id;
        this.amount = amount;
        this.damage = damage;
        this.nbtData = nbtData;
    }

    /** Returns null for an empty stack */
    public static KitItem fromStack(ItemStack stack) {
        if (stack.isEmpty()) return null;
        ResourceLocation registryName = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (registryName == null) return null;

        String nbtData = null;
        if (stack.hasTag()) {
            CompoundTag tag = stack.getTag().copy();
            tag.remove(EquipmentController.EQUIPPED_TAG);
            if (!tag.isEmpty()) nbtData = tag.toString();
        }

        return new KitItem(registryName.toString(), stack.getCount(), null, nbtData);
    }

    /** Returns an empty stack if the item doesn't exist */
    public ItemStack toStack() {
        if (id == null) return ItemStack.EMPTY;

        ItemStack stack = ItemUtils.findItemStack(id);
        if (stack.isEmpty()) return stack;

        stack.setCount(Math.max(amount, 1));
        ItemEntry.applyNBT(stack, nbtData);
        if (damage != null && damage > 0) stack.setDamageValue(damage);

        return stack;
    }

    public String getId() {
        return id;
    }
}
