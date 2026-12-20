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
 * Weapon catalog entry. Supports two formats:
 * - Generic / Vic's Point Blank / any mod: {@code gunItemId} (+ optional {@code gunNbtData}) and {@code ammoItemId} (+ optional {@code ammoNbtData})
 * - TACZ shorthand: {@code taczGunId} (+ optional {@code taczFireMode}) and {@code taczAmmoId}
 */
public class GunEntry extends CatalogEntry implements EquippableEntry {
    private final String category;
    private final Rarity rarity;
    private final String gunItemId;
    private final String gunNbtData;
    private final String taczGunId;
    private final String taczFireMode;
    private final String ammoItemId;
    private final String taczAmmoId;
    private final int ammoItemAmount;
    private final String ammoNbtData;

    public GunEntry(
        boolean enabled,
        String name,
        String category,
        Rarity rarity,
        String gunItemId,
        String gunNbtData,
        String taczGunId,
        String taczFireMode,
        String ammoItemId,
        String taczAmmoId,
        int ammoItemAmount,
        String ammoNbtData,
        List<String> descriptionLines
    ) {
        super(enabled, name, descriptionLines);
        this.category = Objects.requireNonNull(category);
        this.rarity = Objects.requireNonNull(rarity);
        this.gunItemId = gunItemId;
        this.gunNbtData = gunNbtData;
        this.taczGunId = taczGunId;
        this.taczFireMode = taczFireMode;
        this.ammoItemId = ammoItemId;
        this.taczAmmoId = taczAmmoId;
        this.ammoItemAmount = ammoItemAmount;
        this.ammoNbtData = ammoNbtData;
    }

    public static GunEntry createExample() {
        return new GunEntry(
            true,
            "Bow",
            "sniper_rifle",
            Rarity.COMMON,
            "minecraft:bow",
            null,
            null,
            null,
            "minecraft:arrow",
            null,
            32,
            null,
            List.of(
                "&7This is an example weapon."
            )
        );
    }

    @Override
    public List<String> getProblems() {
        List<String> problems = new ArrayList<>();
        if (name == null || name.trim().isEmpty()) problems.add("missing 'name'");
        if (category == null || category.trim().isEmpty()) problems.add("missing 'category'");
        if (rarity == null) problems.add("missing 'rarity'");
        if (isBlank(taczGunId) && isBlank(gunItemId)) problems.add("missing 'gunItemId' or 'taczGunId'");
        return problems;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public ItemStack getGunItem() {
        ItemStack item;
        if (!isBlank(taczGunId)) {
            item = ItemUtils.getTACZGun(taczGunId, taczFireMode);
            if (!isBlank(gunNbtData)) ItemEntry.mergeNBT(item, gunNbtData);
        } else {
            item = ItemUtils.findItemStack(gunItemId);
            if (item.isEmpty()) item = ItemUtils.placeholderItem();
            if (!isBlank(gunNbtData)) ItemEntry.applyNBT(item, gunNbtData);
        }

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

        List<ItemStack> ammoStacks = getAmmoItems();
        if (!ammoStacks.isEmpty()) {
            String ammoName = ammoStacks.get(0).getDisplayName().getString();
            String ammoLine = TextUtils.translateColorCodes(String.format("&aIncluded ammo: &f%dx %s", ammoItemAmount, ammoName));
            loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(ammoLine))));
            loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(""))));
        }

        String rarityLine = rarity.color + "" + ChatFormatting.BOLD + rarity.display.toUpperCase();
        loreList.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(rarityLine))));

        displayTag.put("Lore", loreList);
        item.addTagElement("display", displayTag);

        return item;
    }

    /** Builds the ammo stack(s) for this weapon, splitting regular items by max stack size when needed */
    public List<ItemStack> getAmmoItems() {
        if (ammoItemAmount <= 0) return Collections.emptyList();

        if (!isBlank(taczAmmoId)) {
            ItemStack ammo = ItemUtils.getTACZAmmo(taczAmmoId, ammoItemAmount);
            if (!isBlank(ammoNbtData)) ItemEntry.mergeNBT(ammo, ammoNbtData);
            return List.of(ammo);
        }

        if (isBlank(ammoItemId)) return Collections.emptyList();

        ItemStack template = ItemUtils.findItemStack(ammoItemId);
        if (template.isEmpty()) template = ItemUtils.placeholderItem();
        if (!isBlank(ammoNbtData)) ItemEntry.applyNBT(template, ammoNbtData);

        int maxStack = Math.max(1, template.getMaxStackSize());
        List<ItemStack> stacks = new ArrayList<>();
        int remaining = ammoItemAmount;
        while (remaining > 0) {
            int count = Math.min(remaining, maxStack);
            ItemStack stack = template.copy();
            stack.setCount(count);
            stacks.add(stack);
            remaining -= count;
        }
        return stacks;
    }

    /** Id of a {@code GUN_CATEGORIES} menu section */
    public String getCategory() {
        return category;
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

    @Override
    public ItemStack getIcon() {
        return getGunItem();
    }

    @Override
    public ItemStack getItemStack() {
        return getGunItem();
    }

    @Override
    public List<ItemStack> getAdditionalItemStacks() {
        return getAmmoItems();
    }
}
