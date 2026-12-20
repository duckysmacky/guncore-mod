package io.github.duckysmacky.guncore.common.config.catalog.entries;

import io.github.duckysmacky.guncore.common.config.catalog.Rarity;
import io.github.duckysmacky.guncore.common.util.ItemUtils;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public class ArmorEntry extends CatalogEntry implements EquippableEntry {
    private final Rarity rarity;
    private final String helmetItemId;
    private final String chestplateItemId;
    private final String leggingsItemId;
    private final String bootsItemId;

    public ArmorEntry(
        boolean enabled,
        String name,
        Rarity rarity,
        String helmetItemId,
        String chestplateItemId,
        String leggingsItemId,
        String bootsItemId,
        List<String> descriptionLines
    ) {
        super(enabled, name, descriptionLines);
        this.rarity = Objects.requireNonNull(rarity);
        this.helmetItemId = Objects.requireNonNull(helmetItemId);
        this.chestplateItemId = Objects.requireNonNull(chestplateItemId);
        this.leggingsItemId = Objects.requireNonNull(leggingsItemId);
        this.bootsItemId = Objects.requireNonNull(bootsItemId);
    }

    public static ArmorEntry createExample() {
        return new ArmorEntry(
            true,
            "Iron Armor",
            Rarity.COMMON,
            "minecraft:iron_helmet",
            "minecraft:iron_chestplate",
            "minecraft:iron_leggings",
            "minecraft:iron_boots",
            List.of(
                "&7The most basic armor"
            )
        );
    }

    @Override
    public List<String> getProblems() {
        List<String> problems = new ArrayList<>();
        if (name == null || name.trim().isEmpty()) problems.add("missing 'name'");
        if (rarity == null) problems.add("missing 'rarity'");
        if (isBlank(helmetItemId) && isBlank(chestplateItemId) && isBlank(leggingsItemId) && isBlank(bootsItemId)) {
            problems.add("missing armor piece item IDs");
        }
        return problems;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private ItemStack createItemStack(String itemId) {
        if (isBlank(itemId)) return ItemStack.EMPTY;

        ItemStack item = ItemUtils.findItemStack(itemId);
        if (item.isEmpty()) item = ItemUtils.placeholderItem();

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

        String rarityLine = rarity.color + "" + ChatFormatting.BOLD + rarity.display.toUpperCase();
        loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(rarityLine))));

        displayTag.put("Lore", loreList);
        item.addTagElement("display", displayTag);

        return item;
    }

    public ItemStack getHelmetItemStack() {
        return createItemStack(helmetItemId);
    }

    public ItemStack getChestplateItemStack() {
        return createItemStack(chestplateItemId);
    }

    public ItemStack getLeggingsItemStack() {
        return createItemStack(leggingsItemId);
    }

    public ItemStack getBootsItemStack() {
        return createItemStack(bootsItemId);
    }

    /** Armor stacks in Minecraft armor inventory order: boots, leggings, chestplate, helmet */
    public List<ItemStack> getArmorStacks() {
        return List.of(
            getBootsItemStack(),
            getLeggingsItemStack(),
            getChestplateItemStack(),
            getHelmetItemStack()
        );
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

    @Override
    public ItemStack getIcon() {
        return Stream.of(chestplateItemId, helmetItemId, leggingsItemId, bootsItemId)
            .filter(id -> !isBlank(id))
            .findFirst()
            .map(this::createItemStack)
            .orElseGet(ItemUtils::placeholderItem);
    }

    @Override
    public ItemStack getItemStack() {
        return getIcon();
    }

    @Override
    public List<ItemStack> getAdditionalItemStacks() {
        return Stream.of(helmetItemId, chestplateItemId, leggingsItemId, bootsItemId)
            .filter(id -> !isBlank(id))
            .map(this::createItemStack)
            .toList();
    }
}
