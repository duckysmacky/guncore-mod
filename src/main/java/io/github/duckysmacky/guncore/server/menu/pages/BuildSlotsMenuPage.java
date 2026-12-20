package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.config.BuildSlot;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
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
        else icon.addLoreLine(defaultDescription(slot));
        icon.addLoreLine("&7Select up to &f" + slot.max + (slot.max == 1 ? " &7item" : " &7items"));
        icon.addLoreLine(placementLore(type));

        addEntry(new ActionEntry(
            icon.getItemStack(),
            player -> new BuildSelectionMenuPage(this, type, name, slot.catalogs, slot.max).open(player)
        ));
    }

    private void addItemsSlot(EquipmentType type, BuildSlot slot, String name) {
        ItemStackCustomizer icon = new ItemStackCustomizer(new ItemStack(Items.DIAMOND))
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

    private static String defaultDescription(BuildSlot slot) {
        return switch (slot.kind) {
            case SINGLE -> loreOf(slot.catalogs.get(0));
            case MULTIPLE -> "&7Contains: &f" + slot.catalogs.stream().map(BuildSlot::displayOf).collect(Collectors.joining(", "));
            default -> "&7Any equipment";
        };
    }

    private static String placementLore(EquipmentType type) {
        if (type.slot < 0) return "&7First free inventory slot";
        if (type.slot < 9) return "&7Hotbar slot: &f" + (type.slot + 1);
        int offset = 4 - type.slot / 9;
        return "&7Hotbar slot: &f" + offset + " &7above &f" + (type.slot % 9 + 1);
    }

    private static ItemStack iconOf(BuildSlot slot) {
        if (slot.kind == BuildSlot.Kind.MULTIPLE) return new ItemStack(Blocks.CHEST);
        if (slot.kind == BuildSlot.Kind.FLEX) return new ItemStack(Blocks.ENDER_CHEST);

        return switch (slot.catalogs.get(0)) {
            case LETHALS -> new ItemStack(Blocks.TNT);
            case TACTICALS -> new ItemStack(Items.ENDER_EYE);
            case GADGETS -> new ItemStack(Items.DIAMOND_PICKAXE);
            case UTILITY -> new ItemStack(Items.COMPASS);
            case PERKS -> new ItemStack(Items.EXPERIENCE_BOTTLE);
            default -> new ItemStack(Items.GOLDEN_APPLE);
        };
    }

    private static String loreOf(CatalogType catalog) {
        return switch (catalog) {
            case LETHALS -> "&7Explosives and items made to kill";
            case TACTICALS -> "&7Debuff and utility grenades";
            case GADGETS -> "&7The main special item of your class";
            case UTILITY -> "&7A helpful utility item";
            case PERKS -> "&7Passive bonuses and perks";
            default -> "&7Healing, food, blocks and other single-use items";
        };
    }
}
