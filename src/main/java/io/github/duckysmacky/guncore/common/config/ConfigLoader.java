package io.github.duckysmacky.guncore.common.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.duckysmacky.guncore.GuncoreMod;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public class ConfigLoader {
    public static final String ID = "ConfigLoader";
    private static final String MOD_CONFIG_DIR = "guncore/";
    private final File configDir;
    private final Gson gson;

    public ConfigLoader(File configDir) {
        this.configDir = configDir;
        this.gson = new GsonBuilder().setPrettyPrinting().create();
    }

    public boolean exists(String filePath) {
        return getConfigFile(filePath).exists();
    }

    public <T> String readJSON(String filePath, Supplier<T> defaultValue) {
        File file = getConfigFile(filePath);

        if (!file.exists()) {
            try {
                saveDefaultJSON(file, defaultValue);
            } catch (IOException e) {
                GuncoreMod.LOGGER.error(String.format("[%s] Failed to create default '%s' config file: %s", ID, file.getName(), e.getMessage()));
                return gson.toJson(defaultValue.get());
            }
        }

        try {
            return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            GuncoreMod.LOGGER.error(String.format("[%s] Failed to load '%s' config file: %s", ID, file.getName(), e.getMessage()));
            return gson.toJson(defaultValue.get());
        }
    }

    /** Reads an existing JSON file without creating it; returns null if missing or unreadable */
    public String readExistingJSON(String filePath) {
        File file = getConfigFile(filePath);
        if (!file.isFile()) return null;

        try {
            return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            GuncoreMod.LOGGER.error(String.format("[%s] Failed to load '%s' config file: %s", ID, filePath, e.getMessage()));
            return null;
        }
    }

    /** Creates the file with default content only when it does not exist yet */
    public <T> void writeDefaultIfMissing(String filePath, Supplier<T> defaultValue) {
        File file = getConfigFile(filePath);
        if (file.exists()) return;

        try {
            saveDefaultJSON(file, defaultValue);
        } catch (IOException e) {
            GuncoreMod.LOGGER.error(String.format("[%s] Failed to create default '%s' config file: %s", ID, filePath, e.getMessage()));
        }
    }

    /** Sorted names (without the .json extension) of all JSON files directly inside the given config directory */
    public List<String> listJsonFiles(String directoryPath) {
        File dir = getConfigFile(directoryPath);
        if (!dir.isDirectory()) return Collections.emptyList();

        File[] files = dir.listFiles((parent, name) -> name.toLowerCase().endsWith(".json"));
        if (files == null || files.length == 0) return Collections.emptyList();

        List<String> names = new ArrayList<>();
        for (File file : files) {
            if (!file.isFile()) continue;
            String name = file.getName();
            names.add(name.substring(0, name.length() - ".json".length()));
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public void writeJSON(String filePath, Object value) {
        File file = getConfigFile(filePath);

        try {
            File parent = file.getParentFile();
            if (parent != null) parent.mkdirs();

            try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
                gson.toJson(value, writer);
            }
        } catch (IOException e) {
            GuncoreMod.LOGGER.error(String.format("[%s] Failed to write '%s' config file: %s", ID, file.getName(), e.getMessage()));
        }
    }

    private <T> void saveDefaultJSON(File file, Supplier<T> defaultValue) throws IOException {
        File parent = file.getParentFile();
        if (parent != null) parent.mkdirs();
        file.createNewFile();

        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            gson.toJson(defaultValue.get(), writer);
        }
    }

    private File getConfigFile(String filePath) {
        return new File(configDir, MOD_CONFIG_DIR + filePath);
    }
}
