package io.github.duckysmacky.guncore.client.gui.menu.pages;

import io.github.duckysmacky.guncore.client.gui.menu.entries.RarityScoreEntry;
import io.github.duckysmacky.guncore.client.game.ClientGameInfo;
import io.github.duckysmacky.guncore.client.gui.menu.BaseMenu;
import io.github.duckysmacky.guncore.client.gui.menu.DynamicMenu;
import io.github.duckysmacky.guncore.client.gui.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.common.config.BuildSlot;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogEntry;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.EquippableEntry;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.network.PacketHandler;
import io.github.duckysmacky.guncore.common.network.packets.EquipmentActionPacket;
import io.github.duckysmacky.guncore.common.network.packets.EquipBuildPacket;
import io.github.duckysmacky.guncore.server.game.EquipmentManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.util.Constants;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Lists the combined catalogs of a single build-a-class slot (items or armor), rarest last. Equipment slot items are
 * toggled, up to the slot's max
 */
public class BuildSelectionMenuPage extends DynamicMenu {
    private static final String CATEGORY_COLOR = TextFormatting.DARK_GRAY.toString();

    public BuildSelectionMenuPage(BaseMenu parent, EquipmentType type, String name, List<CatalogType> catalogs, int max) {
        super(name, parent, 9, 9);

        List<Map.Entry<CatalogType, EquippableEntry>> entries = new ArrayList<>();
        for (CatalogType catalog : catalogs) {
            for (CatalogEntry entry : ConfigManager.instance().getCatalogManager().<CatalogEntry>getCatalog(catalog)) {
                EquippableEntry equippable = (EquippableEntry) entry;
                if (ClientGameInfo.instance().isAllowed(equippable.getRarity()))
                    entries.add(new AbstractMap.SimpleEntry<>(catalog, equippable));
            }
        }
        entries.sort(Comparator.comparingInt(entry -> entry.getValue().getRarity().sortOrder));

        BiConsumer<EntityPlayer, Map.Entry<CatalogType, EquippableEntry>> select = (player, entry) -> {
            PacketHandler.instance().sendToServer(new EquipBuildPacket(type, entry.getKey(), entry.getValue().getName()));
            open(player);
        };

        entries.forEach(entry -> {
            EquippableEntry equippable = entry.getValue();
            addEntry(new ActionEntry(
                ClientGameInfo.instance().withRarityScore(withCategory(equippable.getIcon(), entry.getKey()), equippable.getRarity()),
                player -> select.accept(player, entry),
                () -> ClientGameInfo.instance().isSelected(type, selectionId(type, entry.getKey(), equippable.getName()))
            ));
        });

        setCenterEntry(new RarityScoreEntry());
        setDeselectEntry(max > 1 ? "&7Deselect everything selected as " + name.toLowerCase() : "&7Deselect your " + name.toLowerCase(), player -> EquipmentActionPacket.send(EquipmentActionPacket.Action.DESELECT, type));
        setRandomEntry("&7Select a random " + name.toLowerCase(), entries, select);
    }

    /** Equipment slot picks are synced by catalog and name, other slots by name */
    private static String selectionId(EquipmentType type, CatalogType catalog, String name) {
        return type.equipmentIndex() >= 0 ? EquipmentManager.Pick.idOf(catalog, name) : name;
    }

    /** Adds the category the entry comes from above the rarity line, which is the last lore line of catalog icons */
    private static ItemStack withCategory(ItemStack icon, CatalogType catalog) {
        NBTTagCompound display = icon.getOrCreateSubCompound("display");
        NBTTagList lore = display.getTagList("Lore", Constants.NBT.TAG_STRING);

        String type = BuildSlot.displayOf(catalog);
        String category = CATEGORY_COLOR + (type.endsWith("s") ? type.substring(0, type.length() - 1) : type);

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
