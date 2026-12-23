package io.github.duckysmacky.guncore.common.config.catalog;

import io.github.duckysmacky.guncore.common.config.catalog.attachments.AttachmentEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.config.registry.ManifestRegistry;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Attachment type catalogs declared in {@code config/guncore/catalog/attachments.json} and stored in {@code catalog/attachments/*.json} */
public class AttachmentCatalogManager extends ManifestRegistry<AttachmentEntry> {
    public static final String ID = "attachments";
    public static final String MANIFEST_FILE = "catalog/attachments.json";
    public static final String DIRECTORY = "catalog/attachments/";

    public AttachmentCatalogManager() {
        super(
            ID,
            MANIFEST_FILE,
            DIRECTORY,
            AttachmentEntry.class,
            AttachmentCatalogManager::defaultManifest,
            () -> Collections.singletonList(AttachmentEntry.createExample())
        );
    }

    private static CatalogManifestEntry type(String id, String name, String icon) {
        return new CatalogManifestEntry(id, true, name, icon, Collections.emptyList());
    }

    public static List<CatalogManifestEntry> defaultManifest() {
        return Arrays.asList(
            type("sights", "Sights", "minecraft:ender_eye"),
            type("muzzles", "Muzzles", "minecraft:flint_and_steel"),
            type("foregrips", "Foregrips", "minecraft:stick"),
            type("lasers", "Lasers", "minecraft:redstone_torch"),
            type("mounts", "Mounts", "minecraft:rail"),
            type("handguards", "Handguards", "minecraft:iron_bars"),
            type("stocks", "Stocks", "minecraft:planks"),
            type("grips", "Grips", "minecraft:lever"),
            type("receivers", "Receivers", "minecraft:hopper"),
            type("conversions", "Conversions", "minecraft:piston"),
            type("magazines", "Magazines", "minecraft:iron_ingot"),
            type("skins", "Skins", "minecraft:dye"),
            type("other", "Other", "minecraft:chest")
        );
    }
}
