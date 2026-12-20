package io.github.duckysmacky.guncore.common.config.catalog;

import io.github.duckysmacky.guncore.common.config.catalog.entries.CatalogEntry;
import io.github.duckysmacky.guncore.common.config.registry.Registry;

import java.util.List;

public class CatalogManager extends Registry<CatalogType> {
    public CatalogManager() {
        super("catalog", "catalog/", CatalogType.class);
    }

    public <T extends CatalogEntry> List<T> getCatalog(CatalogType type) {
        return getEntries(type);
    }
}
