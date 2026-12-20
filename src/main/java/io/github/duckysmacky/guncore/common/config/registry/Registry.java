package io.github.duckysmacky.guncore.common.config.registry;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.ConfigLoader;

import java.util.*;

/**
 * Set of JSON list files (one per {@link RegistryType}) living in one config directory.
 */
public class Registry<T extends Enum<T> & RegistryType> {
    private static final String ID = "Registry";
    private final String id;
    private final String directory;
    private final Class<T> typeClass;
    private final Gson gson;
    private final Map<T, List<? extends RegistryEntry>> entries;

    public Registry(String id, String directory, Class<T> typeClass) {
        this.id = id;
        this.directory = directory;
        this.typeClass = typeClass;
        this.gson = new Gson();
        this.entries = new EnumMap<>(typeClass);
        Arrays.stream(typeClass.getEnumConstants())
            .forEach(type -> entries.put(type, new ArrayList<>()));
    }

    public String getId() {
        return id;
    }

    /** Reads every file of this registry (creating missing ones with defaults) */
    public void load(ConfigLoader loader) {
        GuncoreMod.LOGGER.info("[{}] Loading '{}' registry", ID, id);

        for (T type : typeClass.getEnumConstants()) {
            String json = loader.readJSON(directory + type.getJsonFile(), () -> type.createDefaults());
            cache(type, json);
        }
    }

    /**
     * Adds an entry to the end of a type's file (disabled entries are kept) and reloads the registry.
     * Anything in the file that the entry class does not model is lost on rewrite.
     */
    public void appendEntry(T type, RegistryEntry entry) {
        ConfigLoader loader = new ConfigLoader();
        String path = directory + type.getJsonFile();
        String json = loader.readJSON(path, () -> type.createDefaults());

        RegistryEntry[] existing = gson.fromJson(json, TypeToken.getArray(type.getEntryClass()).getType());
        List<RegistryEntry> all = new ArrayList<>();
        if (existing != null) all.addAll(Arrays.asList(existing));
        all.add(entry);

        loader.writeJSON(path, all);
        load(loader);
    }

    public void cache(T type, String json) {
        List<? extends RegistryEntry> list = parse(json, type.getEntryClass(), directory + type.getJsonFile());
        entries.put(type, list);
        GuncoreMod.LOGGER.info("[{}] Loaded {} {}: {} entries", ID, id, type.name(), list.size());
    }

    public <E extends RegistryEntry> List<E> getEntries(T type) {
        @SuppressWarnings("unchecked")
        List<E> list = (List<E>) entries.get(type);
        return list;
    }

    private List<? extends RegistryEntry> parse(String json, Class<? extends RegistryEntry> entryClass, String file) {
        RegistryEntry[] parsed;

        try {
            parsed = gson.fromJson(json, TypeToken.getArray(entryClass).getType());
        } catch (Exception e) {
            GuncoreMod.LOGGER.error("[{}] Error parsing '{}' registry JSON in {}: {}", ID, id, file, e.getMessage());
            return Collections.emptyList();
        }

        if (parsed == null) return Collections.emptyList();

        List<RegistryEntry> valid = new ArrayList<>();

        for (int i = 0; i < parsed.length; i++) {
            RegistryEntry entry = parsed[i];

            if (entry == null) {
                GuncoreMod.LOGGER.warn("[{}] Empty entry #{} in {}, skipping", ID, i + 1, file);
                continue;
            }

            if (!entry.isEnabled()) continue;

            List<String> problems = entry.getProblems();
            if (!problems.isEmpty()) {
                GuncoreMod.LOGGER.warn(
                    "[{}] Invalid entry #{} '{}' in {}, skipping: {}",
                    ID, i + 1, entry.getName(), file, String.join("; ", problems)
                );
                continue;
            }

            valid.add(entry);
        }

        return valid;
    }
}
