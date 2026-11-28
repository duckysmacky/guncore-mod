package io.github.duckysmacky.guncore.server.kits.data;

import io.github.duckysmacky.guncore.common.util.ItemFinder;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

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
        ResourceLocation registryName = stack.getItem().getRegistryName();
        if (stack.isEmpty() || registryName == null) return null;

        String nbtData = null;
        if (stack.hasTagCompound()) {
            NBTTagCompound tag = stack.getTagCompound().copy();
            tag.removeTag(EquipmentController.EQUIPPED_TAG);
            if (!tag.hasNoTags()) nbtData = tag.toString();
        }

        int damage = stack.getMetadata();
        return new KitItem(registryName.toString(), stack.getCount(), damage != 0 ? damage : null, nbtData);
    }

    /** Returns an empty stack if the item doesn't exist */
    public ItemStack toStack() {
        if (id == null) return ItemStack.EMPTY;

        ItemStack stack = ItemFinder.findItemStack(id);
        if (stack.isEmpty()) return stack;

        if (damage != null) stack.setItemDamage(damage);
        stack.setCount(Math.max(amount, 1));
        ItemFinder.applyNbt(stack, id, nbtData);

        return stack;
    }

    public String getId() {
        return id;
    }
}
