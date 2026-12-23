package io.github.duckysmacky.guncore.common.config;

import com.google.gson.Gson;
import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.catalog.AttachmentCatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.EquipmentCatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.KitCatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.LocationCatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.WeaponCatalogManager;
import io.github.duckysmacky.guncore.common.config.registry.ManifestRegistry;
import io.github.duckysmacky.guncore.common.config.registry.Registry;
import io.github.duckysmacky.guncore.common.network.PacketHandler;
import io.github.duckysmacky.guncore.common.network.packets.LoadConfigPacket;
import io.github.duckysmacky.guncore.common.network.packets.SyncModConfigPacket;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class ConfigManager {
    public static final String ID = "ConfigManager";
    private static final String SETTINGS_FILE = "settings.json";
    private static final String MOD_CONFIG_FILE = "config.json";
    private static ConfigManager instance;
    private final Gson gson;
    private final CatalogManager catalogManager;
    private final EquipmentCatalogManager equipmentCatalogManager;
    private final LocationCatalogManager locationCatalogManager;
    private final WeaponCatalogManager primaryWeaponsCatalogManager;
    private final WeaponCatalogManager secondaryWeaponsCatalogManager;
    private final AttachmentCatalogManager attachmentCatalogManager;
    private final KitCatalogManager kitCatalogManager;
    private final List<Registry<?>> registries;
    private final List<ManifestRegistry<?>> manifestRegistries;
    private Settings settings;
    private ModConfig modConfig;
    private Map<String, List<BuildSlot>> buildPresets;

    private ConfigManager() {
        this.gson = new Gson();
        this.catalogManager = new CatalogManager();
        this.equipmentCatalogManager = new EquipmentCatalogManager();
        this.locationCatalogManager = new LocationCatalogManager();
        this.primaryWeaponsCatalogManager = WeaponCatalogManager.primary();
        this.secondaryWeaponsCatalogManager = WeaponCatalogManager.secondary();
        this.attachmentCatalogManager = new AttachmentCatalogManager();
        this.kitCatalogManager = new KitCatalogManager();
        this.registries = Collections.singletonList(catalogManager);
        this.manifestRegistries = Arrays.asList(
            equipmentCatalogManager,
            locationCatalogManager,
            primaryWeaponsCatalogManager,
            secondaryWeaponsCatalogManager,
            attachmentCatalogManager,
            kitCatalogManager
        );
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
        // not getSide(): an integrated server runs in a client JVM, which would make it ask itself for the config forever
        if (FMLCommonHandler.instance().getMinecraftServerInstance() != null) {
            registries.forEach(Registry::syncWithClients);
            manifestRegistries.forEach(ManifestRegistry::syncWithClients);
        } else {
            GuncoreMod.LOGGER.info(String.format("[%s] Requesting config from server", ID));
            PacketHandler.instance().sendToServer(new LoadConfigPacket());
        }

        ConfigLoader loader = new ConfigLoader(Loader.instance().getConfigDir());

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

        if (FMLCommonHandler.instance().getMinecraftServerInstance() != null) {
            PacketHandler.instance().sendToAll(new SyncModConfigPacket(modConfig));
        }

        buildPresets = BuildSlot.parse(
            loader.readJSON(BuildSlot.FILE, () -> BuildSlot.toJson(BuildSlot.createDefault())),
            equipmentCatalogManager
        );
        if (!buildPresets.containsKey(settings.equipment.buildPreset)) {
            String fallback = buildPresets.containsKey(BuildSlot.DEFAULT_PRESET) ? BuildSlot.DEFAULT_PRESET : buildPresets.keySet().iterator().next();
            GuncoreMod.LOGGER.warn("[{}] Unknown build preset '{}' in '{}', using '{}'", ID, settings.equipment.buildPreset, SETTINGS_FILE, fallback);
            settings.equipment.buildPreset = fallback;
            saveSettings();
        }
    }

    public void saveSettings() {
        new ConfigLoader(Loader.instance().getConfigDir()).writeJSON(SETTINGS_FILE, settings);
    }

    public CatalogManager getCatalogManager() {
        return catalogManager;
    }

    public EquipmentCatalogManager getEquipmentCatalogManager() {
        return equipmentCatalogManager;
    }

    public LocationCatalogManager getLocationCatalogManager() {
        return locationCatalogManager;
    }

    public WeaponCatalogManager getWeaponsCatalogManager(boolean secondary) {
        return secondary ? secondaryWeaponsCatalogManager : primaryWeaponsCatalogManager;
    }

    public AttachmentCatalogManager getAttachmentCatalogManager() {
        return attachmentCatalogManager;
    }

    public KitCatalogManager getKitCatalogManager() {
        return kitCatalogManager;
    }

    public Registry<?> getRegistry(String id) {
        return registries.stream()
            .filter(registry -> registry.getId().equals(id))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown config registry: " + id));
    }

    public ManifestRegistry<?> getManifestRegistry(String id) {
        return manifestRegistries.stream()
            .filter(registry -> registry.getId().equals(id))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown manifest registry: " + id));
    }

    public Settings getSettings() {
        return settings;
    }

    public ModConfig getModConfig() {
        return modConfig;
    }

    public void setModConfig(ModConfig modConfig) {
        this.modConfig = ModConfig.withDefaults(modConfig);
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
            GuncoreMod.LOGGER.error(String.format("[%s] Error parsing '%s' JSON: %s", ID, configClass.getName(), e.getMessage()));
            return defaultValue.get();
        }
    }
}
