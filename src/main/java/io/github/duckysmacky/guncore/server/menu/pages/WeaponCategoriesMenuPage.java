package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.WeaponCatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.entries.GunEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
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

        EquipmentType slot = secondary ? EquipmentType.SECONDARY_WEAPON : EquipmentType.MAIN_WEAPON;
        WeaponCatalogManager weaponManager = ConfigManager.instance().getWeaponsCatalogManager(secondary);
        List<GunEntry> shownGuns = new ArrayList<>();

        for (CatalogManifestEntry category : weaponManager.getManifests()) {
            List<GunEntry> categoryGuns = weaponManager.getCatalog(category.getCatalog()).stream()
                .filter(gun -> GameManager.instance().isAllowed(gun.getRarity()))
                .toList();
            if (categoryGuns.isEmpty()) continue;

            shownGuns.addAll(categoryGuns);
            addEntry(new SubpageEntry(category.getMenuIcon(), new WeaponSelectionMenuPage(this, category, secondary)));
        }

        setCenterEntry(new RarityScoreEntry());
        setDeselectEntry("&7Deselect your " + slot.display.toLowerCase(), player -> EquipmentController.deselect(player, slot));
        setRandomEntry("&7Select a random " + slot.display.toLowerCase(), shownGuns, (player, gun) -> {
            EquipmentController.equipGun(player, gun, secondary);
            reopen(player);
        });
    }
}
