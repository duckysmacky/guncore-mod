package io.github.duckysmacky.guncore.server.menu.pages.dynamic;

import io.github.duckysmacky.guncore.common.config.BuildSlot;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.entries.CatalogEntry;
import io.github.duckysmacky.guncore.common.config.catalog.entries.EquippableEntry;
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
    public BuildSelectionMenuPage(BaseMenuPage parent, EquipmentType type, String name, List<CatalogType> catalogs, int max) {
        super(name, parent, 9, 9);

        List<Map.Entry<CatalogType, CatalogEntry>> entries = new ArrayList<>();
        for (CatalogType catalog : catalogs) {
            for (CatalogEntry entry : ConfigManager.instance().getCatalogManager().<CatalogEntry>getCatalog(catalog)) {
                EquippableEntry equippable = (EquippableEntry) entry;
                if (GameManager.instance().isAllowed(equippable.getRarity())) {
                    entries.add(new AbstractMap.SimpleEntry<>(catalog, entry));
                }
            }
        }
        entries.sort(Comparator.comparingInt(entry -> ((EquippableEntry) entry.getValue()).getRarity().sortOrder));

        boolean showCategory = catalogs.size() > 1;
        BiConsumer<ServerPlayer, Map.Entry<CatalogType, CatalogEntry>> select = (player, entry) -> {
            EquipmentController.equipBuildItem(player, type, entry.getKey(), entry.getValue());
            reopen(player);
        };

        entries.forEach(entry -> {
            CatalogEntry catalogEntry = entry.getValue();
            EquippableEntry equippable = (EquippableEntry) catalogEntry;
            ItemStack icon = showCategory ? withCategory(catalogEntry.getIcon(), entry.getKey()) : catalogEntry.getIcon();
            icon = GameManager.instance().withRarityScore(icon, equippable.getRarity());
            String id = selectionId(type, entry.getKey(), catalogEntry.getName());

            addEntry(new ActionEntry(
                icon,
                player -> select.accept(player, entry),
                player -> EquipmentManager.instance().getEquipment(player).isSelected(type, id)
            ));
        });

        setCenterEntry(new RarityScoreEntry());
        setDeselectEntry(
            max > 1 ? "&7Deselect everything selected as " + name.toLowerCase() : "&7Deselect your " + name.toLowerCase(),
            player -> EquipmentController.deselect(player, type)
        );
        setRandomEntry("&7Select a random " + name.toLowerCase(), entries, select);
    }

    /** Equipment slot picks are keyed by catalog and name, other slots by name */
    private static String selectionId(EquipmentType type, CatalogType catalog, String name) {
        return type.equipmentIndex() >= 0 ? EquipmentManager.Pick.idOf(catalog, name) : name;
    }

    /** Adds the category the entry comes from above the rarity line, which is the last lore line of catalog icons */
    private static ItemStack withCategory(ItemStack icon, CatalogType catalog) {
        CompoundTag display = icon.getOrCreateTagElement("display");
        ListTag lore = display.getList("Lore", Tag.TAG_STRING);

        String type = BuildSlot.displayOf(catalog);
        String category = ChatFormatting.DARK_GRAY + (type.endsWith("s") ? type.substring(0, type.length() - 1) : type);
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
