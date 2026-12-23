package io.github.duckysmacky.guncore.server.menu.pages.dynamic;

import io.github.duckysmacky.guncore.common.config.BuildSlot;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.ModConfig;
import io.github.duckysmacky.guncore.common.config.SameItemDetection;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.entries.CatalogEntry;
import io.github.duckysmacky.guncore.common.config.catalog.entries.EquippableEntry;
import io.github.duckysmacky.guncore.common.config.catalog.entries.ItemEntry;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.game.EquipmentManager;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.server.menu.entries.RarityScoreEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.*;
import java.util.function.BiConsumer;

/**
 * Lists the combined catalogs of a single build-a-class slot (items or armor), rarest last. Equipment slot items are
 * toggled, up to the slot's max.
 */
public class BuildSelectionMenuPage extends DynamicMenuPage {
    private static final String ARMOR_CATALOG = "armor";

    private record Option(String catalog, String categoryLabel, CatalogEntry entry) {}

    public static BuildSelectionMenuPage armor(BaseMenuPage parent) {
        List<Option> options = new ArrayList<>();
        for (CatalogEntry entry : ConfigManager.instance().getCatalogManager().<CatalogEntry>getCatalog(CatalogType.ARMOR)) {
            EquippableEntry equippable = (EquippableEntry) entry;
            if (GameManager.instance().isAllowed(equippable.getRarity())) {
                options.add(new Option(ARMOR_CATALOG, EquipmentType.ARMOR.display, entry));
            }
        }
        return new BuildSelectionMenuPage(parent, EquipmentType.ARMOR, EquipmentType.ARMOR.display, options, 1, false);
    }

    public static BuildSelectionMenuPage equipment(BaseMenuPage parent, EquipmentType type, String name, List<String> catalogs, int max) {
        return new BuildSelectionMenuPage(parent, type, name, loadEquipmentOptions(catalogs), max, catalogs.size() > 1);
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
                if (!GameManager.instance().isAllowed(entry.getRarity())) continue;
                if (deduplicate && !seen.add(detection.keyOf(catalog, entry))) continue;
                options.add(new Option(catalog, label, entry));
            }
        }
        return options;
    }

    private BuildSelectionMenuPage(
        BaseMenuPage parent,
        EquipmentType type,
        String name,
        List<Option> options,
        int max,
        boolean showCategory
    ) {
        super(name, parent, 9, 9);

        options.sort(Comparator.comparingInt(option -> ((EquippableEntry) option.entry()).getRarity().sortOrder));

        BiConsumer<ServerPlayer, Option> select = (player, option) -> {
            EquipmentController.equipBuildItem(player, type, option.catalog(), option.entry());
            reopen(player);
        };

        options.forEach(option -> {
            CatalogEntry catalogEntry = option.entry();
            EquippableEntry equippable = (EquippableEntry) catalogEntry;
            ItemStack icon = showCategory ? withCategory(catalogEntry.getIcon(), option.categoryLabel()) : catalogEntry.getIcon();
            icon = GameManager.instance().withRarityScore(icon, equippable.getRarity());
            String id = selectionId(type, option.catalog(), catalogEntry.getName());

            addEntry(new ActionEntry(
                icon,
                player -> select.accept(player, option),
                player -> EquipmentManager.instance().getEquipment(player).isSelected(type, id)
            ));
        });

        setCenterEntry(new RarityScoreEntry());
        setDeselectEntry(
            max > 1 ? "&7Deselect everything selected as " + name.toLowerCase() : "&7Deselect your " + name.toLowerCase(),
            player -> EquipmentController.deselect(player, type)
        );
        setRandomEntry("&7Select a random " + name.toLowerCase(), options, select);
    }

    /** Equipment slot picks are keyed by catalog and name, other slots by name */
    private static String selectionId(EquipmentType type, String catalog, String name) {
        return type.equipmentIndex() >= 0 ? EquipmentManager.Pick.idOf(catalog, name) : name;
    }

    /** Adds the category the entry comes from above the rarity line, which is the last lore line of catalog icons */
    private static ItemStack withCategory(ItemStack icon, String label) {
        CompoundTag display = icon.getOrCreateTagElement("display");
        ListTag lore = display.getList("Lore", Tag.TAG_STRING);

        String category = ChatFormatting.DARK_GRAY + label;
        StringTag categoryTag = StringTag.valueOf(Component.Serializer.toJson(Component.literal(category)));

        ListTag withCategory = new ListTag();
        for (int i = 0; i < lore.size(); i++) {
            if (i == lore.size() - 1) withCategory.add(categoryTag);
            withCategory.add(lore.get(i));
        }
        if (lore.isEmpty()) withCategory.add(categoryTag);

        display.put("Lore", withCategory);
        return icon;
    }
}
