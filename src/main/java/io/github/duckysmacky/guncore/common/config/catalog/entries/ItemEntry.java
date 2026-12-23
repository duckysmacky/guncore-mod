package io.github.duckysmacky.guncore.common.config.catalog.entries;

import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.catalog.Rarity;
import io.github.duckysmacky.guncore.common.util.ItemUtils;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class ItemEntry extends CatalogEntry implements EquippableEntry {
    private final Rarity rarity;
    private final String itemId;
    private final int itemAmount;
    private final String nbtData;
    private final List<AdditionalItem> additionalItems;

    public ItemEntry(
        boolean enabled,
        String name,
        Rarity rarity,
        String itemId,
        int itemAmount,
        String nbtData,
        List<AdditionalItem> additionalItems,
        List<String> descriptionLines
    ) {
        super(enabled, name, descriptionLines);
        this.rarity = Objects.requireNonNull(rarity);
        this.itemId = Objects.requireNonNull(itemId);
        this.itemAmount = itemAmount;
        this.nbtData = nbtData;
        this.additionalItems = Objects.requireNonNull(additionalItems);
    }

    public static ItemEntry createExample() {
        return new ItemEntry(
            true,
            "Water Bucket",
            Rarity.COMMON,
            "minecraft:water_bucket",
            1,
            null,
            Collections.emptyList(),
            List.of(
                "&7A bucket filled with water.",
                "&7Useful for putting out fires or landing safely from heights.",
                "&7This is an example gadget."
            )
        );
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

    public String getItemId() {
        return itemId;
    }

    public int getItemAmount() {
        return Math.max(itemAmount, 1);
    }

    public String getNbtData() {
        return nbtData;
    }

    public List<AdditionalItem> getAdditionalItems() {
        return additionalItems != null ? additionalItems : Collections.emptyList();
    }

    @Override
    public List<String> getProblems() {
        List<String> problems = new ArrayList<>();

        if (name == null || name.trim().isEmpty()) problems.add("missing 'name'");
        if (rarity == null) problems.add("missing 'rarity'");
        if (itemId == null || itemId.trim().isEmpty()) problems.add("missing 'itemId'");

        List<AdditionalItem> additional = getAdditionalItems();
        for (int i = 0; i < additional.size(); i++) {
            AdditionalItem item = additional.get(i);
            if (item == null) {
                problems.add("additionalItems[" + i + "] is empty");
            } else if (item.id() == null || item.id().trim().isEmpty()) {
                problems.add("additionalItems[" + i + "] is missing 'id'");
            }
        }

        return problems;
    }

    @Override
    public ItemStack getIcon() {
        return getItemStack();
    }

    @Override
    public ItemStack getItemStack() {
        ItemStack item = ItemUtils.findItemStack(itemId);
        if (item.isEmpty()) item = ItemUtils.placeholderItem();

        applyNBT(item, nbtData);

        item.setCount(Math.max(itemAmount, 1));

        CompoundTag displayTag = item.getOrCreateTagElement("display");

        String coloredName = rarity.color + "" + ChatFormatting.BOLD + name;
        displayTag.putString("Name", Component.Serializer.toJson(Component.literal(coloredName)));

        ListTag loreList = new ListTag();

        List<String> lines = getDescriptionLines();
        if (!lines.isEmpty()) {
            for (String line : lines) {
                String coloredLine = TextUtils.translateColorCodes(line);
                loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(coloredLine))));
            }
            loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(""))));
        }

        if (!getAdditionalItems().isEmpty()) {
            String additionalItemsLine = ChatFormatting.GREEN + "Additionally includes:";
            loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(additionalItemsLine))));
            for (ItemStack additionalItem : getAdditionalItemStacks()) {
                String coloredLine = ChatFormatting.WHITE + "- " + additionalItem.getCount() + "x " + additionalItem.getHoverName().getString();
                loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(coloredLine))));
            }
            loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(""))));
        }

        String rarityLine = rarity.color + "" + ChatFormatting.BOLD + rarity.display.toUpperCase();
        loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(rarityLine))));

        displayTag.put("Lore", loreList);
        item.addTagElement("display", displayTag);

        return item;
    }

    @Override
    public List<ItemStack> getAdditionalItemStacks() {
        return getAdditionalItems().stream()
            .map(entry -> {
                ItemStack item = ItemUtils.findItemStack(entry.id());
                if (item.isEmpty()) item = new ItemStack(Blocks.DIRT);
                applyNBT(item, entry.nbtData());
                item.setCount(Math.max(entry.amount(), 1));
                return item;
            })
            .collect(Collectors.toList());
    }

    public static ItemStack applyNBT(ItemStack itemStack, String nbtString) {
        if (nbtString == null || nbtString.trim().isEmpty()) {
            return itemStack;
        }
        try {
            CompoundTag nbt = parseNBT(nbtString);
            itemStack.setTag(nbt);
        } catch (Exception e) {
            GuncoreMod.LOGGER.warn("Invalid NBT string '{}': {}", nbtString, e.getMessage());
        }
        return itemStack;
    }

    public static ItemStack mergeNBT(ItemStack itemStack, String nbtString) {
        if (nbtString == null || nbtString.trim().isEmpty()) {
            return itemStack;
        }
        try {
            CompoundTag nbt = parseNBT(nbtString);
            itemStack.getOrCreateTag().merge(nbt);
        } catch (Exception e) {
            GuncoreMod.LOGGER.warn("Invalid NBT string '{}': {}", nbtString, e.getMessage());
        }
        return itemStack;
    }

    private static CompoundTag parseNBT(String jsonString) {
        try {
            jsonString = jsonString.trim();
            if (jsonString.endsWith(";")) {
                jsonString = jsonString.substring(0, jsonString.length() - 1);
            }

            return TagParser.parseTag(jsonString);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to parse NBT string: " + jsonString, e);
        }
    }

    public record AdditionalItem(String id, int amount, String nbtData) {}
}
