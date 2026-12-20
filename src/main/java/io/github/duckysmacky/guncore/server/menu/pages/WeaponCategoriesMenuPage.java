package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.entries.GunEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionType;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.RarityScoreEntry;
import io.github.duckysmacky.guncore.server.menu.entries.SubpageEntry;
import io.github.duckysmacky.guncore.server.menu.pages.dynamic.WeaponSelectionMenuPage;

import java.util.ArrayList;
import java.util.List;

public class WeaponCategoriesMenuPage extends DynamicMenuPage {
    public WeaponCategoriesMenuPage(BaseMenuPage parent, boolean secondary) {
        super(secondary ? "Secondary weapons" : "Primary weapons", parent, 4, 9, true);

        CatalogType catalog = secondary ? CatalogType.SECONDARY_WEAPONS : CatalogType.MAIN_WEAPONS;
        EquipmentType slot = secondary ? EquipmentType.SECONDARY_WEAPON : EquipmentType.MAIN_WEAPON;

        List<GunEntry> guns = ConfigManager.instance().getCatalogManager().getCatalog(catalog);
        List<GunEntry> shownGuns = new ArrayList<>();

        for (MenuSectionEntry category : ConfigManager.instance().getMenuSectionManager().getSections(MenuSectionType.GUN_CATEGORIES)) {
            List<GunEntry> categoryGuns = guns.stream()
                .filter(gun -> gun.getCategory().equals(category.getId()))
                .filter(gun -> GameManager.instance().isAllowed(gun.getRarity()))
                .toList();
            if (categoryGuns.isEmpty()) continue;

            shownGuns.addAll(categoryGuns);
            addEntry(new SubpageEntry(category.getIcon(), new WeaponSelectionMenuPage(this, category, secondary)));
        }

        setCenterEntry(new RarityScoreEntry());
        setDeselectEntry("&7Deselect your " + slot.display.toLowerCase(), player -> EquipmentController.deselect(player, slot));
        setRandomEntry("&7Select a random " + slot.display.toLowerCase(), shownGuns, (player, gun) -> {
            EquipmentController.equipGun(player, gun, secondary);
            reopen(player);
        });
    }
}
