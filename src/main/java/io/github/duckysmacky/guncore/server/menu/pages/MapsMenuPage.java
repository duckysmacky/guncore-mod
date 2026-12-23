package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.LocationCatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.entries.LocationEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.SubpageEntry;
import io.github.duckysmacky.guncore.server.menu.pages.dynamic.LocationsMenuPage;

import java.util.ArrayList;
import java.util.List;

public class MapsMenuPage extends DynamicMenuPage {
    public MapsMenuPage(BaseMenuPage parent) {
        super("Locations", parent, 4, 9, true);

        LocationCatalogManager locationManager = ConfigManager.instance().getLocationCatalogManager();
        List<LocationEntry> shownLocations = new ArrayList<>();

        for (CatalogManifestEntry map : locationManager.getManifests()) {
            List<LocationEntry> mapLocations = locationManager.getCatalog(map.getCatalog());
            if (mapLocations.isEmpty()) continue;

            shownLocations.addAll(mapLocations);
            addEntry(new SubpageEntry(map.getMenuIcon(), new LocationsMenuPage(this, map)));
        }

        setRandomEntry("&7Teleport to a random location on any map", shownLocations, LocationsMenuPage::teleport);
    }
}
