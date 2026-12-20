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

/**
 * Weapon attachment; several can be selected at once.
 * Supports TACZ attachments via {@code taczAttachmentId}, or arbitrary items via {@code itemId} + optional {@code nbtData}.
 */
public class AttachmentEntry extends CatalogEntry implements EquippableEntry {
    public static final String DEFAULT_TYPE = "other";

    private final String type;
    private final Rarity rarity;
    private final String taczAttachmentId;
    private final String itemId;
    private final String nbtData;
    private final List<String> compatibleWith;

    public AttachmentEntry(
        boolean enabled,
        String name,
        String type,
        Rarity rarity,
        String taczAttachmentId,
        String itemId,
        String nbtData,
        List<String> compatibleWith,
        List<String> descriptionLines
    ) {
        super(enabled, name, descriptionLines);
        this.type = type;
        this.rarity = Objects.requireNonNull(rarity);
        this.taczAttachmentId = taczAttachmentId;
        this.itemId = itemId;
        this.nbtData = nbtData;
        this.compatibleWith = compatibleWith;
    }

    public static AttachmentEntry createExample() {
        return new AttachmentEntry(
            true,
            "Spyglass",
            "sights",
            Rarity.UNCOMMON,
            null,
            "minecraft:spyglass",
            null,
            List.of("Bow"),
            List.of(
                "&7Lets you see further.",
                "&7This is an example attachment."
            )
        );
    }

    @Override
    public List<String> getProblems() {
        List<String> problems = new ArrayList<>();
        if (name == null || name.trim().isEmpty()) problems.add("missing 'name'");
        if (rarity == null) problems.add("missing 'rarity'");
        boolean hasTaczAttachmentId = taczAttachmentId != null && !taczAttachmentId.trim().isEmpty();
        boolean hasItemId = itemId != null && !itemId.trim().isEmpty();
        if (!hasTaczAttachmentId && !hasItemId) problems.add("missing 'itemId' or 'taczAttachmentId'");
        return problems;
    }

    /** Id of an {@code ATTACHMENT_TYPES} menu section */
    public String getType() {
        return type != null && !type.trim().isEmpty() ? type : DEFAULT_TYPE;
    }

    public List<String> getCompatibleWith() {
        return compatibleWith != null ? compatibleWith : Collections.emptyList();
    }

    public Rarity getRarity() {
        return rarity;
    }

    @Override
    public ItemStack getIcon() {
        return getItemStack();
    }

    @Override
    public ItemStack getItemStack() {
        ItemStack item;
        if (taczAttachmentId != null && !taczAttachmentId.trim().isEmpty()) {
            item = ItemUtils.getTACZAttachment(taczAttachmentId);
            if (nbtData != null && !nbtData.trim().isEmpty()) ItemEntry.mergeNBT(item, nbtData);
        } else {
            item = ItemUtils.findItemStack(itemId);
            if (item.isEmpty()) item = ItemUtils.placeholderItem();
            ItemEntry.applyNBT(item, nbtData);
        }

        CompoundTag displayTag = item.getOrCreateTagElement("display");
        String coloredName = rarity.color + "" + ChatFormatting.BOLD + name;
        displayTag.putString("Name", Component.Serializer.toJson(Component.literal(coloredName)));

        ListTag loreList = new ListTag();

        List<String> lines = getDescriptionLines();
        if (!lines.isEmpty()) {
            for (String line : lines) {
                loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(TextUtils.translateColorCodes(line)))));
            }
            loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(""))));
        }

        List<String> compatible = getCompatibleWith();
        if (!compatible.isEmpty()) {
            String compatLine = ChatFormatting.GREEN + "Compatible with: " + ChatFormatting.WHITE + String.join(", ", compatible);
            loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(compatLine))));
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
        return Collections.emptyList();
    }
}
