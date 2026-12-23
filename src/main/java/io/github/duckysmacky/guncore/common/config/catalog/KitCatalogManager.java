package io.github.duckysmacky.guncore.common.config.catalog;

import io.github.duckysmacky.guncore.common.config.catalog.entries.KitEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.config.registry.ManifestRegistry;

import java.util.List;

/** Kit class catalogs declared in {@code config/guncore/catalog/kits.json} and stored in {@code catalog/kits/*.json} */
public class KitCatalogManager extends ManifestRegistry<KitEntry> {
    public static final String ID = "kits";
    public static final String MANIFEST_FILE = "catalog/kits.json";
    public static final String DIRECTORY = "catalog/kits/";

    public KitCatalogManager() {
        super(
            ID,
            MANIFEST_FILE,
            DIRECTORY,
            KitEntry.class,
            KitCatalogManager::defaultManifest,
            () -> List.of(KitEntry.createExample())
        );
    }

    public static List<CatalogManifestEntry> defaultManifest() {
        return List.of(new CatalogManifestEntry(
            "default",
            true,
            "Default Class",
            "minecraft:iron_chestplate",
            List.of("&7This is an example kit class")
        ));
    }
}
