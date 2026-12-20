package io.github.duckysmacky.guncore.common.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

public class ItemStackCustomizer {
    private ItemStack item;
    private CompoundTag displayTag;
    private ListTag loreList;

    public ItemStackCustomizer(ItemStack item) {
        if (item == null || item.isEmpty()) {
            this.item = new ItemStack(Blocks.DIRT);
        } else {
            this.item = item;
        }
        this.displayTag = this.item.getOrCreateTagElement("display");
        this.loreList = new ListTag();
    }

    public static ItemStackCustomizer from(String registryName) {
        return new ItemStackCustomizer(ItemUtils.findItemStack(registryName));
    }

    public ItemStackCustomizer setName(String name) {
        String translated = TextUtils.translateColorCodes(name);
        displayTag.putString("Name", Component.Serializer.toJson(Component.literal(translated)));
        return this;
    }

    public ItemStackCustomizer addLoreLine(String line) {
        String translated = TextUtils.translateColorCodes(line);
        loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(translated))));
        return this;
    }

    public ItemStackCustomizer resetLore() {
        loreList = new ListTag();
        return this;
    }

    /** Returns a copy of the item with the enchantment glint and no visible enchantment tooltip */
    public static ItemStack withGlint(ItemStack item) {
        ItemStack glowing = item.copy();
        CompoundTag enchantment = new CompoundTag();
        enchantment.putString("id", "minecraft:unbreaking");
        enchantment.putShort("lvl", (short) 1);
        ListTag enchantments = new ListTag();
        enchantments.add(enchantment);

        CompoundTag tag = glowing.getOrCreateTag();
        tag.put("Enchantments", enchantments);
        tag.putInt("HideFlags", tag.getInt("HideFlags") | 1);
        return glowing;
    }

    public ItemStack getItemStack() {
        displayTag.put("Lore", loreList);
        item.addTagElement("display", displayTag);
        return item;
    }
}
