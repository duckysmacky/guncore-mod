package io.github.duckysmacky.guncore.common.config;

import io.github.duckysmacky.guncore.common.game.EquipmentMode;
import io.github.duckysmacky.guncore.common.game.GameMode;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Server-side settings persisted in {@code config/guncore/settings.json}.
 */
public class Settings {
    public GameSettings game;
    public WorldSettings world;
    public EquipmentSettings equipment;

    public static Settings createDefault() {
        Settings settings = new Settings();

        settings.game = new GameSettings();
        settings.game.mode = GameMode.FFA;
        settings.game.variant = GameMode.Variant.LIVES;
        settings.game.killOnlyLifeLoss = true;
        settings.game.statsByUsername = false;
        settings.game.ffa = new GameModeSettings(10 * 60, 5, 15);
        settings.game.tdm = new GameModeSettings(15 * 60, 3, 15);
        settings.game.hostage = new GameModeSettings(20 * 60, 3, 15);

        settings.world = new WorldSettings();
        settings.world.gamerules.put("doWeatherCycle", false);
        settings.world.gamerules.put("doDaylightCycle", false);
        settings.world.gamerules.put("doFireTick", false);
        settings.world.gamerules.put("doTileDrops", false);
        settings.world.gamerules.put("naturalRegeneration", true);
        settings.world.gamerules.put("doMobSpawning", false);

        settings.equipment = new EquipmentSettings();
        settings.equipment.mode = EquipmentMode.BUILDER;
        settings.equipment.announceEquipment = true;
        settings.equipment.maxAttachments = 3;
        settings.equipment.buildPreset = BuildSlot.DEFAULT_PRESET;
        settings.equipment.allowSameEquipment = false;

        return settings;
    }

    /**
     * Gson doesn't call constructors, so values missing from an older/partial settings.json end up as null/0.
     * Replaces those with the defaults. Unknown gamerule keys are dropped.
     */
    public static Settings withDefaults(Settings settings) {
        Settings defaults = createDefault();
        if (settings == null) return defaults;

        if (settings.game != null) {
            GameSettings g = settings.game;
            GameSettings d = defaults.game;
            if (g.mode != null) d.mode = g.mode;
            if (g.variant != null) d.variant = g.variant;
            if (g.killOnlyLifeLoss != null) d.killOnlyLifeLoss = g.killOnlyLifeLoss;
            if (g.statsByUsername != null) d.statsByUsername = g.statsByUsername;
            d.ffa = GameModeSettings.withDefaults(g.ffa, d.ffa);
            d.tdm = GameModeSettings.withDefaults(g.tdm, d.tdm);
            d.hostage = GameModeSettings.withDefaults(g.hostage, d.hostage);
        }

        if (settings.world != null && settings.world.itemPickup != null)
            defaults.world.itemPickup = settings.world.itemPickup;

        if (settings.world != null && settings.world.itemCleanup != null)
            defaults.world.itemCleanup = settings.world.itemCleanup;

        if (settings.world != null && settings.world.itemCleanupIntervalSec != null && settings.world.itemCleanupIntervalSec > 0)
            defaults.world.itemCleanupIntervalSec = settings.world.itemCleanupIntervalSec;

        if (settings.world != null && settings.world.gamerules != null) {
            defaults.world.gamerules.replaceAll((rule, value) -> {
                Boolean configured = settings.world.gamerules.get(rule);
                return configured != null ? configured : value;
            });
        }

        if (settings.equipment != null) {
            if (settings.equipment.mode != null) defaults.equipment.mode = settings.equipment.mode;
            if (settings.equipment.announceEquipment != null) defaults.equipment.announceEquipment = settings.equipment.announceEquipment;
            if (settings.equipment.maxAttachments != null && settings.equipment.maxAttachments >= 0)
                defaults.equipment.maxAttachments = settings.equipment.maxAttachments;
            if (settings.equipment.buildPreset != null) defaults.equipment.buildPreset = settings.equipment.buildPreset;
            if (settings.equipment.allowSameEquipment != null) defaults.equipment.allowSameEquipment = settings.equipment.allowSameEquipment;
        }

        return defaults;
    }

    public static class WorldSettings {
        public Boolean itemPickup;
        public Boolean itemCleanup;
        public Integer itemCleanupIntervalSec;
        public Map<String, Boolean> gamerules;

        public WorldSettings() {
            this.itemPickup = true;
            this.itemCleanup = false;
            this.itemCleanupIntervalSec = 30;
            this.gamerules = new LinkedHashMap<>();
        }
    }

    public static class GameSettings {
        public GameMode mode;
        public GameMode.Variant variant;
        public Boolean killOnlyLifeLoss;
        /** Keys lifetime stats by username instead of account UUID, so online and offline UUIDs of a name share stats */
        public Boolean statsByUsername;
        public GameModeSettings ffa;
        public GameModeSettings tdm;
        public GameModeSettings hostage;

        public GameModeSettings configFor(GameMode gameMode) {
            return switch (gameMode) {
                case TDM -> tdm;
                case HOSTAGE -> hostage;
                default -> ffa;
            };
        }
    }

    public static class GameModeSettings {
        public int roundLengthSec;
        public int startingLives;
        public int killTarget;

        public GameModeSettings(int roundLengthSec, int startingLives, int killTarget) {
            this.roundLengthSec = roundLengthSec;
            this.startingLives = startingLives;
            this.killTarget = killTarget;
        }

        static GameModeSettings withDefaults(GameModeSettings config, GameModeSettings defaults) {
            if (config == null) return defaults;

            return new GameModeSettings(
                config.roundLengthSec > 0 ? config.roundLengthSec : defaults.roundLengthSec,
                config.startingLives > 0 ? config.startingLives : defaults.startingLives,
                config.killTarget > 0 ? config.killTarget : defaults.killTarget
            );
        }
    }

    public static class EquipmentSettings {
        public EquipmentMode mode;
        public Boolean announceEquipment;
        public Integer maxAttachments;
        /** Name of the selected build-a-class preset from {@code menus/build_a_class.json} */
        public String buildPreset;
        /** Whether the same item can be selected in several build-a-class slots */
        public Boolean allowSameEquipment;
    }
}
