package io.github.duckysmacky.guncore.client.gui.menu.pages;

import io.github.duckysmacky.guncore.client.game.ClientGameInfo;
import io.github.duckysmacky.guncore.client.gui.menu.BaseMenu;
import io.github.duckysmacky.guncore.client.gui.menu.DynamicMenu;
import io.github.duckysmacky.guncore.client.gui.menu.entries.RarityScoreEntry;
import io.github.duckysmacky.guncore.client.gui.menu.entries.SubpageEntry;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.WeaponCatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.guns.GunEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.network.packets.EquipmentActionPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class WeaponCategoriesMenuPage extends DynamicMenu {
    /** Guns of the shown categories, the random button picks from these */
    private final List<GunEntry> shownGuns = new ArrayList<>();

    public WeaponCategoriesMenuPage(BaseMenu parent, boolean secondary) {
        super(secondary ? "Secondary Weapons" : "Primary Weapons", parent, 4, 9, true);

        WeaponCatalogManager weaponManager = ConfigManager.instance().getWeaponsCatalogManager(secondary);

        for (CatalogManifestEntry category : weaponManager.getManifests()) {
            List<GunEntry> categoryGuns = weaponManager.getCatalog(category.getCatalog()).stream()
                .filter(gun -> ClientGameInfo.instance().isAllowed(gun.getRarity()))
                .collect(Collectors.toList());
            if (categoryGuns.isEmpty()) continue;

            shownGuns.addAll(categoryGuns);
            addEntry(new SubpageEntry(category.getMenuIcon(), new GunsMenuPage(this, secondary, category)));
        }

        setCenterEntry(new RarityScoreEntry());
        setDeselectEntry("&7Deselect your " + (secondary ? "secondary" : "main") + " weapon", player -> EquipmentActionPacket.send(EquipmentActionPacket.Action.DESELECT, secondary ? EquipmentType.SECONDARY_WEAPON : EquipmentType.MAIN_WEAPON));
        setRandomEntry("&7Select a random weapon from any category", shownGuns, (player, gun) -> GunsMenuPage.equip(player, secondary, gun));
    }
}
