package io.github.duckysmacky.guncore.common.config;

import com.google.gson.Gson;
import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogManager;

import java.util.function.Supplier;

public class ConfigManager {
    public static final String ID = "ConfigManager";
    private static final String SETTINGS_FILE = "settings.json";
    private static final String MOD_CONFIG_FILE = "config.json";
    private static ConfigManager instance;
    private final Gson gson;
    private final CatalogManager catalogManager;
    private Settings settings;
    private ModConfig modConfig;

    private ConfigManager() {
        this.gson = new Gson();
        this.catalogManager = new CatalogManager();
        this.settings = Settings.createDefault();
        this.modConfig = ModConfig.createDefault();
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

        catalogManager.load(loader);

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
    }

    public void saveSettings() {
        new ConfigLoader().writeJSON(SETTINGS_FILE, settings);
    }

    public CatalogManager getCatalogManager() {
        return catalogManager;
    }

    public Settings getSettings() {
        return settings;
    }

    public ModConfig getModConfig() {
        return modConfig;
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
