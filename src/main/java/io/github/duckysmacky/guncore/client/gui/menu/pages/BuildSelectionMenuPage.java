package io.github.duckysmacky.guncore.client.gui.menu.pages;

import io.github.duckysmacky.guncore.client.game.ClientGameInfo;
import io.github.duckysmacky.guncore.client.gui.menu.BaseMenu;
import io.github.duckysmacky.guncore.client.gui.menu.DynamicMenu;
import io.github.duckysmacky.guncore.client.gui.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.client.gui.menu.entries.RarityScoreEntry;
import io.github.duckysmacky.guncore.common.config.BuildSlot;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.ModConfig;
import io.github.duckysmacky.guncore.common.config.SameItemDetection;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogEntry;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.EquippableEntry;
import io.github.duckysmacky.guncore.common.config.catalog.items.ItemEntry;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.network.PacketHandler;
import io.github.duckysmacky.guncore.common.network.packets.EquipBuildPacket;
import io.github.duckysmacky.guncore.common.network.packets.EquipmentActionPacket;
import io.github.duckysmacky.guncore.server.game.EquipmentManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Lists the combined catalogs of a single build-a-class slot (items or armor), rarest last. Equipment slot items are
 * toggled, up to the slot's max
 */
public class BuildSelectionMenuPage extends DynamicMenu {
    private static final String CATEGORY_COLOR = TextFormatting.DARK_GRAY.toString();

    private static class Option {
        final String catalog;
        final String categoryLabel;
        final EquippableEntry entry;

        Option(String catalog, String categoryLabel, EquippableEntry entry) {
            this.catalog = catalog;
            this.categoryLabel = categoryLabel;
            this.entry = entry;
        }
    }

    public static BuildSelectionMenuPage armor(BaseMenu parent) {
        List<Option> options = new ArrayList<>();
        for (CatalogEntry entry : ConfigManager.instance().getCatalogManager().<CatalogEntry>getCatalog(CatalogType.ARMOR)) {
            EquippableEntry equippable = (EquippableEntry) entry;
            if (ClientGameInfo.instance().isAllowed(equippable.getRarity()))
                options.add(new Option(EquipBuildPacket.ARMOR_CATALOG, EquipmentType.ARMOR.display, equippable));
        }
        return new BuildSelectionMenuPage(parent, EquipmentType.ARMOR, EquipmentType.ARMOR.display, options, 1);
    }

    public static BuildSelectionMenuPage equipment(BaseMenu parent, EquipmentType type, String name, List<String> catalogs, int max) {
        return new BuildSelectionMenuPage(parent, type, name, loadEquipmentOptions(catalogs), max);
    }

    private static List<Option> loadEquipmentOptions(List<String> catalogs) {
        ModConfig modConfig = ConfigManager.instance().getModConfig();
        boolean deduplicate = !modConfig.allowSameItemsInSlot;
        SameItemDetection detection = modConfig.sameItemDetection;
        Set<Object> seen = deduplicate ? new HashSet<>() : null;

        List<Option> options = new ArrayList<>();
        for (String catalog : catalogs) {
            String label = BuildSlot.displayOf(catalog);
            for (ItemEntry entry : ConfigManager.instance().getEquipmentCatalogManager().getCatalog(catalog)) {
                if (!ClientGameInfo.instance().isAllowed(entry.getRarity())) continue;
                if (deduplicate && !seen.add(detection.keyOf(catalog, entry))) continue;
                options.add(new Option(catalog, label, entry));
            }
        }
        return options;
    }

    private BuildSelectionMenuPage(BaseMenu parent, EquipmentType type, String name, List<Option> entries, int max) {
        super(name, parent, 9, 9);

        entries.sort(Comparator.comparingInt(option -> option.entry.getRarity().sortOrder));

        BiConsumer<EntityPlayer, Option> select = (player, option) -> {
            PacketHandler.instance().sendToServer(new EquipBuildPacket(type, option.catalog, option.entry.getName()));
            open(player);
        };

        entries.forEach(option -> {
            EquippableEntry equippable = option.entry;
            addEntry(new ActionEntry(
                ClientGameInfo.instance().withRarityScore(withCategory(equippable.getIcon(), option.categoryLabel), equippable.getRarity()),
                player -> select.accept(player, option),
                () -> ClientGameInfo.instance().isSelected(type, selectionId(type, option.catalog, equippable.getName()))
            ));
        });

        setCenterEntry(new RarityScoreEntry());
        setDeselectEntry(max > 1 ? "&7Deselect everything selected as " + name.toLowerCase() : "&7Deselect your " + name.toLowerCase(), player -> EquipmentActionPacket.send(EquipmentActionPacket.Action.DESELECT, type));
        setRandomEntry("&7Select a random " + name.toLowerCase(), entries, select);
    }

    /** Equipment slot picks are synced by catalog and name, other slots by name */
    private static String selectionId(EquipmentType type, String catalog, String name) {
        return type.equipmentIndex() >= 0 ? EquipmentManager.Pick.idOf(catalog, name) : name;
    }

    /** Adds the category the entry comes from above the rarity line, which is the last lore line of catalog icons */
    private static ItemStack withCategory(ItemStack icon, String label) {
        NBTTagCompound display = icon.getOrCreateSubCompound("display");
        NBTTagList lore = display.getTagList("Lore", Constants.NBT.TAG_STRING);

        String category = CATEGORY_COLOR + label;

        NBTTagList withCategory = new NBTTagList();
        for (int i = 0; i < lore.tagCount(); i++) {
            if (i == lore.tagCount() - 1) withCategory.appendTag(new NBTTagString(category));
            withCategory.appendTag(lore.get(i));
        }
        if (lore.tagCount() == 0) withCategory.appendTag(new NBTTagString(category));

        display.setTag("Lore", withCategory);
        return icon;
    }
}
