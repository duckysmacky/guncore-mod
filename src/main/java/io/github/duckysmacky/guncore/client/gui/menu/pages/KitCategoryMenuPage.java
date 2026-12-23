package io.github.duckysmacky.guncore.client.gui.menu.pages;

import io.github.duckysmacky.guncore.client.game.ClientGameInfo;
import io.github.duckysmacky.guncore.client.gui.menu.BaseMenu;
import io.github.duckysmacky.guncore.client.gui.menu.DynamicMenu;
import io.github.duckysmacky.guncore.client.gui.menu.entries.RarityScoreEntry;
import io.github.duckysmacky.guncore.client.gui.menu.entries.SubpageEntry;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.KitCatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.kits.KitEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.network.packets.EquipmentActionPacket;

import java.util.ArrayList;
import java.util.List;

public class KitCategoryMenuPage extends DynamicMenu {
    /** Kits of the shown classes, the random button picks from these */
    private final List<KitEntry> shownKits = new ArrayList<>();

    public KitCategoryMenuPage(BaseMenu parent) {
        super("Kits", parent, 4, 9, true);

        KitCatalogManager kitManager = ConfigManager.instance().getKitCatalogManager();

        for (CatalogManifestEntry kitClass : kitManager.getManifests()) {
            int before = shownKits.size();
            kitManager.getCatalog(kitClass.getCatalog()).stream()
                .filter(kit -> ClientGameInfo.instance().isAllowed(kit.getRarity()))
                .forEach(shownKits::add);
            if (shownKits.size() == before) continue;

            addEntry(new SubpageEntry(kitClass.getMenuIcon(), new KitsMenuPage(this, kitClass)));
        }

        setCenterEntry(new RarityScoreEntry());
        setDeselectEntry("&7Deselect your kit, selected weapons and gadget are kept", player -> EquipmentActionPacket.send(EquipmentActionPacket.Action.DESELECT_KIT, null));
        setRandomEntry("&7Select a random kit from any class", shownKits, KitsMenuPage::equip);
    }
}
