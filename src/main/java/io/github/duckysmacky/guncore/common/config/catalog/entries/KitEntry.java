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
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class KitEntry extends CatalogEntry {
    private final Rarity rarity;
    private final String kitId;
    private final String iconItemId;
    private final List<String> variantIds;

    public KitEntry(
        boolean enabled,
        String name,
        Rarity rarity,
        String kitId,
        String iconItemId,
        List<String> variantIds,
        List<String> descriptionLines
    ) {
        super(enabled, name, descriptionLines);
        this.rarity = Objects.requireNonNull(rarity);
        this.kitId = Objects.requireNonNull(kitId);
        this.iconItemId = Objects.requireNonNull(iconItemId);
        this.variantIds = Objects.requireNonNull(variantIds);
    }

    public static KitEntry createExample() {
        return new KitEntry(
            true,
            "Hunter",
            Rarity.COMMON,
            "hunter",
            "minecraft:iron_sword",
            Collections.emptyList(),
            List.of(
                "&7The Hunter Kit is perfect for players who want a balanced loadout for various combat situations.",
                "&7This is an example kit."
            )
        );
    }

    @Override
    public List<String> getProblems() {
        List<String> problems = new ArrayList<>();
        if (name == null || name.trim().isEmpty()) problems.add("missing 'name'");
        if (rarity == null) problems.add("missing 'rarity'");
        if (kitId == null || kitId.trim().isEmpty()) problems.add("missing 'kitId'");
        if (iconItemId == null || iconItemId.trim().isEmpty()) problems.add("missing 'iconItemId'");
        return problems;
    }

    public Rarity getRarity() {
        return rarity;
    }

    public String getKitId() {
        return kitId;
    }

    public List<String> getVariantIds() {
        return variantIds != null ? variantIds : Collections.emptyList();
    }

    @Override
    public ItemStack getIcon() {
        ItemStack item = ItemUtils.findItemStack(iconItemId);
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

        List<String> variants = getVariantIds();
        if (!variants.isEmpty()) {
            loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(ChatFormatting.GREEN + "Variants:"))));
            for (String variantId : variants) {
                loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(ChatFormatting.WHITE + "- " + variantId))));
            }
            loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(
                ChatFormatting.GRAY + "Variant selection available via '/guncore kits give <variant_id>' command."
            ))));
            loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(""))));
        }

        String rarityLine = rarity.color + "" + ChatFormatting.BOLD + rarity.display.toUpperCase();
        loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(rarityLine))));

        displayTag.put("Lore", loreList);
        item.addTagElement("display", displayTag);

        return item;
    }
}
