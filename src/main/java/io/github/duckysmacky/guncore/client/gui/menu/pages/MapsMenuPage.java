package io.github.duckysmacky.guncore.client.gui.menu.pages;

import io.github.duckysmacky.guncore.client.gui.menu.BaseMenu;
import io.github.duckysmacky.guncore.client.gui.menu.DynamicMenu;
import io.github.duckysmacky.guncore.client.gui.menu.entries.SubpageEntry;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.LocationCatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.locations.LocationEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;

import java.util.ArrayList;
import java.util.List;

public class MapsMenuPage extends DynamicMenu {
    /** Locations of the shown maps, the random button picks from these */
    private final List<LocationEntry> shownLocations = new ArrayList<>();

    public MapsMenuPage(BaseMenu parent) {
        super("Locations", parent, 4, 9, true);

        LocationCatalogManager locationManager = ConfigManager.instance().getLocationCatalogManager();

        for (CatalogManifestEntry map : locationManager.getManifests()) {
            List<LocationEntry> mapLocations = locationManager.getCatalog(map.getCatalog());
            if (mapLocations.isEmpty()) continue;

            shownLocations.addAll(mapLocations);
            addEntry(new SubpageEntry(map.getMenuIcon(), new LocationsMenuPage(this, map)));
        }

        setRandomEntry("&7Teleport to a random location on any map", shownLocations, LocationsMenuPage::teleport);
    }
}
