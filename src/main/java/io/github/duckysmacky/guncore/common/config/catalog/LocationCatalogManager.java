package io.github.duckysmacky.guncore.common.config.catalog;

import io.github.duckysmacky.guncore.common.config.catalog.locations.LocationEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.config.registry.ManifestRegistry;

import java.util.Collections;
import java.util.List;

/** Map location catalogs declared in {@code config/guncore/catalog/locations.json} and stored in {@code catalog/locations/*.json} */
public class LocationCatalogManager extends ManifestRegistry<LocationEntry> {
    public static final String ID = "locations";
    public static final String MANIFEST_FILE = "catalog/locations.json";
    public static final String DIRECTORY = "catalog/locations/";

    public LocationCatalogManager() {
        super(
            ID,
            MANIFEST_FILE,
            DIRECTORY,
            LocationEntry.class,
            LocationCatalogManager::defaultManifest,
            () -> Collections.singletonList(LocationEntry.createExample())
        );
    }

    public static List<CatalogManifestEntry> defaultManifest() {
        return Collections.singletonList(new CatalogManifestEntry(
            "default",
            true,
            "Default Map",
            "minecraft:grass",
            Collections.singletonList("&7This is an example map")
        ));
    }
}
