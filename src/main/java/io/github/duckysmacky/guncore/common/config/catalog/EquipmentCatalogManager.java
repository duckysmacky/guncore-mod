package io.github.duckysmacky.guncore.common.config.catalog;

import io.github.duckysmacky.guncore.common.config.catalog.entries.ItemEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.config.registry.ManifestRegistry;

import java.util.List;

/** Dynamic equipment catalogs declared in {@code config/guncore/catalog/equipment.json} and stored in {@code catalog/equipment/*.json} */
public class EquipmentCatalogManager extends ManifestRegistry<ItemEntry> {
    public static final String ID = "equipment";
    public static final String MANIFEST_FILE = "catalog/equipment.json";
    public static final String DIRECTORY = "catalog/equipment/";

    public EquipmentCatalogManager() {
        super(
            ID,
            MANIFEST_FILE,
            DIRECTORY,
            ItemEntry.class,
            EquipmentCatalogManager::defaultManifest,
            () -> List.of(ItemEntry.createExample())
        );
    }

    public static List<CatalogManifestEntry> defaultManifest() {
        return List.of(
            new CatalogManifestEntry("lethals", true, "Lethals", "minecraft:tnt", List.of("&7Explosives and items made to kill")),
            new CatalogManifestEntry("tacticals", true, "Tacticals", "minecraft:ender_eye", List.of("&7Debuff and utility grenades")),
            new CatalogManifestEntry("gadgets", true, "Gadgets", "minecraft:diamond_pickaxe", List.of("&7The main special item of your class")),
            new CatalogManifestEntry("utility", true, "Utility", "minecraft:compass", List.of("&7A helpful utility item")),
            new CatalogManifestEntry("consumables", true, "Consumables", "minecraft:golden_apple", List.of("&7Healing, food, blocks and other single-use items")),
            new CatalogManifestEntry("perks", true, "Perks", "minecraft:experience_bottle", List.of("&7Passive bonuses and perks"))
        );
    }
}
