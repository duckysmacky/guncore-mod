package io.github.duckysmacky.guncore.server.menu.pages.dynamic;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.entries.KitEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionEntry;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.game.EquipmentManager;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.server.menu.entries.RarityScoreEntry;

import java.util.Comparator;
import java.util.List;

public class KitsMenuPage extends DynamicMenuPage {
    public KitsMenuPage(BaseMenuPage parent, MenuSectionEntry kitClass) {
        super(kitClass.getName(), parent, 9, 9);

        List<KitEntry> kits = ConfigManager.instance().getCatalogManager().<KitEntry>getCatalog(CatalogType.KITS).stream()
            .filter(kit -> kit.getKitClass().equals(kitClass.getId()))
            .filter(kit -> GameManager.instance().isAllowed(kit.getRarity()))
            .sorted(Comparator.comparingInt(kit -> kit.getTier().sortOrder))
            .toList();

        kits.forEach(kit -> addEntry(new ActionEntry(
            GameManager.instance().withRarityScore(kit.getIcon(), kit.getRarity()),
            player -> {
                EquipmentController.equipKit(player, kit);
                reopen(player);
            },
            player -> EquipmentManager.instance().getEquipment(player).isSelectedKit(kit.getName())
        )));

        setCenterEntry(new RarityScoreEntry());
        setDeselectEntry("&7Deselect your kit, selected weapons and gadget are kept", EquipmentController::deselectKit);
        setRandomEntry("&7Select a random kit from this class", kits, (player, kit) -> {
            EquipmentController.equipKit(player, kit);
            reopen(player);
        });
    }
}
