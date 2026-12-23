package io.github.duckysmacky.guncore.common.config.catalog;

import io.github.duckysmacky.guncore.common.config.catalog.kits.KitEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.config.registry.ManifestRegistry;

import java.util.Collections;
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
            () -> Collections.singletonList(KitEntry.createExample())
        );
    }

    public static List<CatalogManifestEntry> defaultManifest() {
        return Collections.singletonList(new CatalogManifestEntry(
            "default",
            true,
            "Default Class",
            "minecraft:iron_chestplate",
            Collections.singletonList("&7This is an example kit class")
        ));
    }
}
