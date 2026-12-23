package io.github.duckysmacky.guncore.common.config;

/**
 * Mod behaviour options persisted in {@code config/guncore/config.json} and synced from the server to clients.
 * Edited only in the file, unlike {@link Settings}, which define the game and are also changed in-game.
 */
public class ModConfig {
    /** Giving a kit clears the whole inventory first, instead of only overwriting the kit's slots */
    public Boolean kitsOverrideInventory;
    /** How equipment items are compared when checking for duplicates */
    public SameItemDetection sameItemDetection;
    /** Whether matching items from several catalogs in the same slot are shown and selectable together */
    public Boolean allowSameItemsInSlot;

    public static ModConfig createDefault() {
        ModConfig config = new ModConfig();
        config.kitsOverrideInventory = false;
        config.sameItemDetection = SameItemDetection.ITEM;
        config.allowSameItemsInSlot = false;
        return config;
    }

    /** Fills values missing from an older/partial config.json with the defaults */
    public static ModConfig withDefaults(ModConfig config) {
        ModConfig defaults = createDefault();
        if (config == null) return defaults;

        if (config.kitsOverrideInventory != null) defaults.kitsOverrideInventory = config.kitsOverrideInventory;
        if (config.sameItemDetection != null) defaults.sameItemDetection = config.sameItemDetection;
        if (config.allowSameItemsInSlot != null) defaults.allowSameItemsInSlot = config.allowSameItemsInSlot;

        return defaults;
    }
}
