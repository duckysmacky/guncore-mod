package io.github.duckysmacky.guncore.common.config;

import com.google.gson.Gson;
import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.EquipmentCatalogManager;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionManager;
import io.github.duckysmacky.guncore.common.config.registry.ManifestRegistry;
import io.github.duckysmacky.guncore.common.config.registry.Registry;
import io.github.duckysmacky.guncore.server.kits.KitManager;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class ConfigManager {
    public static final String ID = "ConfigManager";
    private static final String SETTINGS_FILE = "settings.json";
    private static final String MOD_CONFIG_FILE = "config.json";
    private static ConfigManager instance;
    private final Gson gson;
    private final MenuSectionManager menuSectionManager;
    private final CatalogManager catalogManager;
    private final EquipmentCatalogManager equipmentCatalogManager;
    /** Load order: registries referencing other registries' ids come after them */
    private final List<Registry<?>> registries;
    private final List<ManifestRegistry<?>> manifestRegistries;
    private Settings settings;
    private ModConfig modConfig;
    private Map<String, List<BuildSlot>> buildPresets;

    private ConfigManager() {
        this.gson = new Gson();
        this.menuSectionManager = new MenuSectionManager();
        this.catalogManager = new CatalogManager();
        this.equipmentCatalogManager = new EquipmentCatalogManager();
        this.registries = List.of(menuSectionManager, catalogManager);
        this.manifestRegistries = List.of(equipmentCatalogManager);
        this.settings = Settings.createDefault();
        this.modConfig = ModConfig.createDefault();
        this.buildPresets = BuildSlot.createDefault();
    }

    public static ConfigManager instance() {
        if (instance == null) {
            instance = new ConfigManager();
        }

        return instance;
    }

    public void load() {
        GuncoreMod.LOGGER.info("[{}] Loading config", ID);
        ConfigLoader loader = new ConfigLoader();

        registries.forEach(registry -> registry.load(loader));
        manifestRegistries.forEach(registry -> registry.load(loader));

        String settingsJson = loader.readJSON(SETTINGS_FILE, Settings::createDefault);
        Settings parsedSettings = parseConfigJson(settingsJson, Settings.class, Settings::createDefault);
        settings = Settings.withDefaults(parsedSettings);

        // write back so values added in newer versions show up in the file
        if (!gson.toJson(settings).equals(gson.toJson(parsedSettings))) {
            GuncoreMod.LOGGER.warn("[{}] '{}' had missing or invalid values, filled them in with defaults", ID, SETTINGS_FILE);
            saveSettings();
        }

        String modConfigJson = loader.readJSON(MOD_CONFIG_FILE, ModConfig::createDefault);
        ModConfig parsedModConfig = parseConfigJson(modConfigJson, ModConfig.class, ModConfig::createDefault);
        modConfig = ModConfig.withDefaults(parsedModConfig);

        if (!gson.toJson(modConfig).equals(gson.toJson(parsedModConfig))) {
            GuncoreMod.LOGGER.warn("[{}] '{}' had missing or invalid values, filled them in with defaults", ID, MOD_CONFIG_FILE);
            loader.writeJSON(MOD_CONFIG_FILE, modConfig);
        }

        buildPresets = BuildSlot.parse(
            loader.readJSON(BuildSlot.FILE, () -> BuildSlot.toJson(BuildSlot.createDefault())),
            equipmentCatalogManager
        );
        if (!buildPresets.containsKey(settings.equipment.buildPreset)) {
            String fallback = buildPresets.containsKey(BuildSlot.DEFAULT_PRESET)
                ? BuildSlot.DEFAULT_PRESET
                : buildPresets.keySet().iterator().next();
            GuncoreMod.LOGGER.warn("[{}] Unknown build preset '{}' in '{}', using '{}'", ID, settings.equipment.buildPreset, SETTINGS_FILE, fallback);
            settings.equipment.buildPreset = fallback;
            saveSettings();
        }

        KitManager.instance().load();
    }

    public void saveSettings() {
        new ConfigLoader().writeJSON(SETTINGS_FILE, settings);
    }

    public MenuSectionManager getMenuSectionManager() {
        return menuSectionManager;
    }

    public CatalogManager getCatalogManager() {
        return catalogManager;
    }

    public EquipmentCatalogManager getEquipmentCatalogManager() {
        return equipmentCatalogManager;
    }

    public Settings getSettings() {
        return settings;
    }

    public ModConfig getModConfig() {
        return modConfig;
    }

    public Map<String, List<BuildSlot>> getBuildPresets() {
        return buildPresets;
    }

    /** Slots of the selected build preset */
    public List<BuildSlot> getBuildLayout() {
        return buildPresets.get(settings.equipment.buildPreset);
    }

    private <T> T parseConfigJson(String json, Class<T> configClass, Supplier<T> defaultValue) {
        try {
            return gson.fromJson(json, configClass);
        } catch (Exception e) {
            GuncoreMod.LOGGER.error("[{}] Error parsing '{}' JSON: {}", ID, configClass.getName(), e.getMessage());
            return defaultValue.get();
        }
    }
}
