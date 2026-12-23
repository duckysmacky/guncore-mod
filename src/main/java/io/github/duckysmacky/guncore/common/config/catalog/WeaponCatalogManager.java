package io.github.duckysmacky.guncore.common.config.catalog;

import io.github.duckysmacky.guncore.common.config.catalog.guns.GunEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.config.registry.ManifestRegistry;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/** Weapon category catalogs declared by a manifest file and stored as one JSON file per category */
public class WeaponCatalogManager extends ManifestRegistry<GunEntry> {
    private WeaponCatalogManager(String id, String manifestFile, String directory, Supplier<List<CatalogManifestEntry>> defaultManifest) {
        super(id, manifestFile, directory, GunEntry.class, defaultManifest, () -> Collections.singletonList(GunEntry.createExample()));
    }

    public static WeaponCatalogManager primary() {
        return new WeaponCatalogManager(
            "primary_weapons",
            "catalog/primary-weapons.json",
            "catalog/primary-weapons/",
            WeaponCatalogManager::defaultPrimaryManifest
        );
    }

    public static WeaponCatalogManager secondary() {
        return new WeaponCatalogManager(
            "secondary_weapons",
            "catalog/secondary-weapons.json",
            "catalog/secondary-weapons/",
            WeaponCatalogManager::defaultSecondaryManifest
        );
    }

    private static CatalogManifestEntry category(String id, String name, String icon) {
        return new CatalogManifestEntry(id, true, name, icon, Collections.emptyList());
    }

    public static List<CatalogManifestEntry> defaultPrimaryManifest() {
        return Arrays.asList(
            category("assault_rifle", "Assault Rifles", "minecraft:iron_sword"),
            category("battle_rifle", "Battle Rifles", "minecraft:diamond_sword"),
            category("dmr", "DMRs", "minecraft:arrow"),
            category("lmg", "LMGs", "minecraft:anvil"),
            category("smg", "SMGs", "minecraft:stone_sword"),
            category("shotgun", "Shotguns", "minecraft:fire_charge"),
            category("sniper_rifle", "Sniper Rifles", "minecraft:bow"),
            category("special", "Special Weapons", "minecraft:tnt")
        );
    }

    public static List<CatalogManifestEntry> defaultSecondaryManifest() {
        return Arrays.asList(
            category("pistol", "Pistols", "minecraft:wooden_sword"),
            category("melee", "Melee Weapons", "minecraft:iron_axe"),
            category("smg", "SMGs", "minecraft:stone_sword"),
            category("shotgun", "Shotguns", "minecraft:fire_charge"),
            category("special", "Special Weapons", "minecraft:tnt")
        );
    }
}
