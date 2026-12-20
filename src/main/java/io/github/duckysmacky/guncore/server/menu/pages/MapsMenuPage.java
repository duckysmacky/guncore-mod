package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.entries.LocationEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionType;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.SubpageEntry;
import io.github.duckysmacky.guncore.server.menu.pages.dynamic.LocationsMenuPage;

import java.util.ArrayList;
import java.util.List;

public class MapsMenuPage extends DynamicMenuPage {
    public MapsMenuPage(BaseMenuPage parent) {
        super("Locations", parent, 4, 9, true);

        List<LocationEntry> locations = ConfigManager.instance().getCatalogManager().getCatalog(CatalogType.LOCATIONS);
        List<LocationEntry> shownLocations = new ArrayList<>();

        for (MenuSectionEntry map : ConfigManager.instance().getMenuSectionManager().getSections(MenuSectionType.MAPS)) {
            List<LocationEntry> mapLocations = locations.stream()
                .filter(location -> location.getMap().equals(map.getId()))
                .toList();
            if (mapLocations.isEmpty()) continue;

            shownLocations.addAll(mapLocations);
            addEntry(new SubpageEntry(map.getIcon(), new LocationsMenuPage(this, map)));
        }

        setRandomEntry("&7Teleport to a random location on any map", shownLocations, LocationsMenuPage::teleport);
    }
}
