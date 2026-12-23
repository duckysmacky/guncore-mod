package io.github.duckysmacky.guncore.common.config.catalog;

import io.github.duckysmacky.guncore.common.config.catalog.entries.LocationEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.config.registry.ManifestRegistry;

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
            () -> List.of(LocationEntry.createExample())
        );
    }

    public static List<CatalogManifestEntry> defaultManifest() {
        return List.of(new CatalogManifestEntry(
            "default",
            true,
            "Default Map",
            "minecraft:grass_block",
            List.of("&7This is an example map")
        ));
    }
}
