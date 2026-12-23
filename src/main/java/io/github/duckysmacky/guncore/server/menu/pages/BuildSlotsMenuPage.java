package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.config.BuildSlot;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.github.duckysmacky.guncore.common.util.ItemUtils;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.server.menu.entries.RarityScoreEntry;
import io.github.duckysmacky.guncore.server.menu.pages.dynamic.BuildSelectionMenuPage;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class BuildSlotsMenuPage extends DynamicMenuPage {
    public BuildSlotsMenuPage(BaseMenuPage parent) {
        super("Equipment", parent, 6, 9, true);

        List<BuildSlot> layout = GameManager.instance().getBuildLayout();
        List<String> names = BuildSlot.names(layout);
        for (int i = 0; i < layout.size(); i++) {
            addSlot(EquipmentType.equipment(i), layout.get(i), names.get(i));
        }

        setCenterEntry(new RarityScoreEntry());
    }

    private void addSlot(EquipmentType type, BuildSlot slot, String name) {
        if (slot.kind == BuildSlot.Kind.ITEMS) {
            addItemsSlot(type, slot, name);
            return;
        }

        ItemStackCustomizer icon = new ItemStackCustomizer(iconOf(slot)).setName("&f&l" + name);
        if (slot.description != null) slot.description.forEach(line -> icon.addLoreLine("&7" + line));
        else defaultDescription(slot).forEach(line -> icon.addLoreLine("&7" + line));
        icon.addLoreLine("&7Select up to &f" + slot.max + (slot.max == 1 ? " &7item" : " &7items"));
        icon.addLoreLine(placementLore(type));

        addEntry(new ActionEntry(
            icon.getItemStack(),
            player -> BuildSelectionMenuPage.equipment(this, type, name, slot.catalogs, slot.max).open(player)
        ));
    }

    private void addItemsSlot(EquipmentType type, BuildSlot slot, String name) {
        ItemStackCustomizer icon = new ItemStackCustomizer(iconOf(slot))
            .setName("&f&l" + name);
        if (slot.description != null) {
            slot.description.forEach(line -> icon.addLoreLine("&7" + line));
        } else {
            icon.addLoreLine("&7Gives all of these items:");
            slot.items.forEach(item -> icon.addLoreLine("&f- " + item.getItemAmount() + "x " + item.getName()));
        }
        icon.addLoreLine(placementLore(type));

        addEntry(new ActionEntry(
            icon.getItemStack(),
            player -> EquipmentController.giveSlotItems(player, type)
        ));
    }

    private static List<String> defaultDescription(BuildSlot slot) {
        if (slot.kind == BuildSlot.Kind.FLEX) return Collections.singletonList("&7Any equipment");

        if (slot.catalogs.size() == 1) {
            CatalogManifestEntry manifest = ConfigManager.instance().getEquipmentCatalogManager().getManifest(slot.catalogs.get(0));
            if (manifest != null && !manifest.getDescription().isEmpty()) return manifest.getDescription();
            return Collections.singletonList("&7Contains: &f" + BuildSlot.displayOf(slot.catalogs.get(0)));
        }

        return Collections.singletonList("&7Contains: &f" + slot.catalogs.stream().map(BuildSlot::displayOf).collect(Collectors.joining(", ")));
    }

    private static String placementLore(EquipmentType type) {
        if (type.slot < 0) return "&7First free inventory slot";
        if (type.slot < 9) return "&7Hotbar slot: &f" + (type.slot + 1);
        int offset = 4 - type.slot / 9;
        return "&7Hotbar slot: &f" + offset + " &7above &f" + (type.slot % 9 + 1);
    }

    private static ItemStack iconOf(BuildSlot slot) {
        if (slot.icon != null) {
            ItemStack custom = ItemUtils.findItemStack(slot.icon);
            return custom.isEmpty() ? new ItemStack(Blocks.CHEST) : custom;
        }
        if (slot.kind == BuildSlot.Kind.ITEMS) return new ItemStack(Items.DIAMOND);
        if (slot.kind == BuildSlot.Kind.FLEX) return new ItemStack(Blocks.ENDER_CHEST);
        if (slot.catalogs.size() == 1) {
            CatalogManifestEntry manifest = ConfigManager.instance().getEquipmentCatalogManager().getManifest(slot.catalogs.get(0));
            if (manifest != null) return manifest.getIconStack();
        }
        return new ItemStack(Blocks.CHEST);
    }
}
