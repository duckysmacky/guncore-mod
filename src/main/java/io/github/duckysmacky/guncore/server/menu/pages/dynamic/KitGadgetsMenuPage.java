package io.github.duckysmacky.guncore.server.menu.pages.dynamic;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.entries.ItemEntry;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.game.EquipmentManager;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;

import java.util.Comparator;
import java.util.List;

public class KitGadgetsMenuPage extends DynamicMenuPage {
    public KitGadgetsMenuPage(BaseMenuPage parent) {
        super("Gadgets", parent, 9, 9);

        List<ItemEntry> gadgets = ConfigManager.instance().getCatalogManager().<ItemEntry>getCatalog(CatalogType.KIT_GADGETS).stream()
            .sorted(Comparator.comparingInt(gadget -> gadget.getRarity().sortOrder))
            .toList();

        gadgets.forEach(gadget -> addEntry(new ActionEntry(
            gadget.getIcon(),
            player -> {
                EquipmentController.equipGadget(player, gadget);
                reopen(player);
            },
            player -> EquipmentManager.instance().getEquipment(player).isSelected(EquipmentType.KIT_GADGET, gadget.getName())
        )));

        setDeselectEntry("&7Deselect your gadget", player -> EquipmentController.deselect(player, EquipmentType.KIT_GADGET));
        setRandomEntry("&7Select a random gadget", gadgets, (player, gadget) -> {
            EquipmentController.equipGadget(player, gadget);
            reopen(player);
        });
    }
}
