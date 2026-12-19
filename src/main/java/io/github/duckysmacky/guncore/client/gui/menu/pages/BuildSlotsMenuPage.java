package io.github.duckysmacky.guncore.client.gui.menu.pages;

import io.github.duckysmacky.guncore.client.game.ClientGameInfo;
import io.github.duckysmacky.guncore.client.gui.menu.BaseMenu;
import io.github.duckysmacky.guncore.client.gui.menu.DynamicMenu;
import io.github.duckysmacky.guncore.client.gui.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.client.gui.menu.entries.RarityScoreEntry;
import io.github.duckysmacky.guncore.common.config.BuildSlot;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.network.packets.EquipmentActionPacket;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import java.util.List;
import java.util.stream.Collectors;

public class BuildSlotsMenuPage extends DynamicMenu {
    public BuildSlotsMenuPage(BaseMenu parent) {
        super("Equipment", parent, 6, 9, true);

        List<BuildSlot> layout = ClientGameInfo.instance().getBuildLayout();
        List<String> names = BuildSlot.names(layout);
        for (int i = 0; i < layout.size(); i++)
            addSlot(EquipmentType.equipment(i), layout.get(i), names.get(i));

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

        addEntry(new ActionEntry(icon.getItemStack(), player -> new BuildSelectionMenuPage(this, type, name, slot.catalogs, slot.max).open(player)));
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
            player -> EquipmentActionPacket.send(EquipmentActionPacket.Action.SLOT_ITEMS, type)
        ));
    }

    private static String defaultDescription(BuildSlot slot) {
        switch (slot.kind) {
            case SINGLE: return loreOf(slot.catalogs.get(0));
            case MULTIPLE: return "&7Contains: &f" + slot.catalogs.stream().map(BuildSlot::displayOf).collect(Collectors.joining(", "));
            default: return "&7Any equipment";
        }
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

        switch (slot.catalogs.get(0)) {
            case LETHALS: return new ItemStack(Blocks.TNT);
            case TACTICALS: return new ItemStack(Items.ENDER_EYE);
            case GADGETS: return new ItemStack(Items.DIAMOND_PICKAXE);
            case UTILITY: return new ItemStack(Items.COMPASS);
            default: return new ItemStack(Items.GOLDEN_APPLE);
        }
    }

    private static String loreOf(CatalogType catalog) {
        switch (catalog) {
            case LETHALS: return "&7Explosives and items made to kill";
            case TACTICALS: return "&7Debuff and utility grenades";
            case GADGETS: return "&7The main special item of your class";
            case UTILITY: return "&7A helpful utility item";
            default: return "&7Healing, food, blocks and other single-use items";
        }
    }
}
