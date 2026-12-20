package io.github.duckysmacky.guncore.server.menu.pages.dynamic;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.entries.GunEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionEntry;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.game.EquipmentManager;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.server.menu.entries.RarityScoreEntry;

import java.util.Comparator;
import java.util.List;

public class WeaponSelectionMenuPage extends DynamicMenuPage {
    public WeaponSelectionMenuPage(BaseMenuPage parent, MenuSectionEntry category, boolean secondary) {
        super(category.getName(), parent, 9, 9);

        CatalogType catalog = secondary ? CatalogType.SECONDARY_WEAPONS : CatalogType.MAIN_WEAPONS;
        EquipmentType slot = secondary ? EquipmentType.SECONDARY_WEAPON : EquipmentType.MAIN_WEAPON;

        List<GunEntry> guns = ConfigManager.instance().getCatalogManager().<GunEntry>getCatalog(catalog).stream()
            .filter(gun -> gun.getCategory().equals(category.getId()))
            .filter(gun -> GameManager.instance().isAllowed(gun.getRarity()))
            .sorted(Comparator.comparingInt(gun -> gun.getRarity().sortOrder))
            .toList();

        guns.forEach(gun -> addEntry(new ActionEntry(
            GameManager.instance().withRarityScore(gun.getIcon(), gun.getRarity()),
            player -> {
                EquipmentController.equipGun(player, gun, secondary);
                reopen(player);
            },
            player -> EquipmentManager.instance().getEquipment(player).isSelected(slot, gun.getName())
        )));

        setCenterEntry(new RarityScoreEntry());
        setDeselectEntry("&7Deselect your " + slot.display.toLowerCase(), player -> EquipmentController.deselect(player, slot));
        setRandomEntry("&7Select a random weapon from this category", guns, (player, gun) -> {
            EquipmentController.equipGun(player, gun, secondary);
            reopen(player);
        });
    }
}
