package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.entries.KitEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionType;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.RarityScoreEntry;
import io.github.duckysmacky.guncore.server.menu.entries.SubpageEntry;
import io.github.duckysmacky.guncore.server.menu.pages.dynamic.KitsMenuPage;

import java.util.ArrayList;
import java.util.List;

public class KitCategoryMenuPage extends DynamicMenuPage {
    public KitCategoryMenuPage(BaseMenuPage parent) {
        super("Kits", parent, 4, 9, true);

        List<KitEntry> kits = ConfigManager.instance().getCatalogManager().getCatalog(CatalogType.KITS);
        List<KitEntry> shownKits = new ArrayList<>();

        for (MenuSectionEntry kitClass : ConfigManager.instance().getMenuSectionManager().getSections(MenuSectionType.KIT_CLASSES)) {
            int before = shownKits.size();
            kits.stream()
                .filter(kit -> kit.getKitClass().equals(kitClass.getId()))
                .filter(kit -> GameManager.instance().isAllowed(kit.getRarity()))
                .forEach(shownKits::add);
            if (shownKits.size() == before) continue;

            addEntry(new SubpageEntry(kitClass.getIcon(), new KitsMenuPage(this, kitClass)));
        }

        setCenterEntry(new RarityScoreEntry());
        setDeselectEntry("&7Deselect your kit, selected weapons and gadget are kept", EquipmentController::deselectKit);
        setRandomEntry("&7Select a random kit from any class", shownKits, (player, kit) -> {
            EquipmentController.equipKit(player, kit);
            reopen(player);
        });
    }
}
