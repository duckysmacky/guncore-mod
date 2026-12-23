package io.github.duckysmacky.guncore.common.config.registry;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.ConfigLoader;
import io.github.duckysmacky.guncore.common.network.PacketHandler;
import io.github.duckysmacky.guncore.common.network.packets.SyncManifestRegistryPacket;
import io.github.duckysmacky.guncore.common.util.ItemFinder;
import net.minecraftforge.fml.common.Loader;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Dynamic set of JSON catalog files declared by a manifest file (e.g. {@code catalog/equipment.json} referencing files
 * under {@code catalog/equipment/*.json}). The server reads the manifest and declared files and syncs them to clients.
 */
public class ManifestRegistry<E extends RegistryEntry> {
    private static final String ID = "ManifestRegistry";
    private final String id;
    private final String manifestFile;
    private final String directory;
    private final Class<E> entryClass;
    private final Supplier<List<CatalogManifestEntry>> defaultManifest;
    private final Supplier<List<E>> defaultEntries;
    private final Gson gson;
    private final Map<String, CatalogManifestEntry> manifests = new LinkedHashMap<>();
    private final Map<String, List<E>> entries = new LinkedHashMap<>();
    private final Set<String> disabledCatalogs = new LinkedHashSet<>();

    public ManifestRegistry(
        String id,
        String manifestFile,
        String directory,
        Class<E> entryClass,
        Supplier<List<CatalogManifestEntry>> defaultManifest,
        Supplier<List<E>> defaultEntries
    ) {
        this.id = id;
        this.manifestFile = manifestFile;
        this.directory = directory;
        this.entryClass = entryClass;
        this.defaultManifest = defaultManifest;
        this.defaultEntries = defaultEntries;
        this.gson = new Gson();
    }

    public String getId() {
        return id;
    }

    public String getManifestFile() {
        return manifestFile;
    }

    /** Server only: loads the manifest and every enabled catalog file, then syncs them to all clients */
    public void syncWithClients() {
        GuncoreMod.LOGGER.info("[{}] Syncing '{}' manifest registry with clients", ID, id);
        ConfigLoader loader = new ConfigLoader(Loader.instance().getConfigDir());

        if (!loader.exists(manifestFile)) {
            List<CatalogManifestEntry> defaults = defaultManifest.get();
            loader.writeJSON(manifestFile, CatalogManifestEntry.toJsonList(defaults));
            for (CatalogManifestEntry entry : defaults)
                loader.writeDefaultIfMissing(directory + entry.getCatalog() + ".json", defaultEntries);
        }

        String manifestJson = loader.readExistingJSON(manifestFile);
        if (manifestJson == null) {
            GuncoreMod.LOGGER.error("[{}] Could not read manifest '{}', loading no catalogs for '{}'", ID, manifestFile, id);
            syncEmpty();
            return;
        }

        JsonArray array;
        try {
            JsonElement parsed = new JsonParser().parse(manifestJson);
            if (!parsed.isJsonArray()) {
                GuncoreMod.LOGGER.error("[{}] Manifest '{}' must be a JSON array, loading no catalogs for '{}'", ID, manifestFile, id);
                syncEmpty();
                return;
            }
            array = parsed.getAsJsonArray();
        } catch (Exception e) {
            GuncoreMod.LOGGER.error("[{}] Error parsing manifest '{}': {}", ID, manifestFile, e.getMessage());
            syncEmpty();
            return;
        }

        Set<String> declared = new LinkedHashSet<>();
        Set<String> disabled = new LinkedHashSet<>();
        List<CatalogManifestEntry> active = new ArrayList<>();
        Map<String, String> loadedJsons = new LinkedHashMap<>();

        for (int i = 0; i < array.size(); i++) {
            CatalogManifestEntry entry = parseManifestEntry(i + 1, array.get(i));
            if (entry == null) continue;

            String key = normalize(entry.getCatalog());
            if (!declared.add(key)) {
                GuncoreMod.LOGGER.warn("[{}] Duplicate catalog '{}' in '{}', skipping", ID, entry.getCatalog(), manifestFile);
                continue;
            }

            if (!entry.isEnabled()) {
                disabled.add(key);
                GuncoreMod.LOGGER.info("[{}] Catalog '{}' in '{}' is disabled, skipping", ID, entry.getCatalog(), manifestFile);
                continue;
            }

            String filePath = directory + entry.getCatalog() + ".json";
            String catalogJson = loader.readExistingJSON(filePath);
            if (catalogJson == null) {
                GuncoreMod.LOGGER.warn("[{}] Catalog '{}' listed in '{}' was not found at '{}', skipping", ID, entry.getCatalog(), manifestFile, filePath);
                continue;
            }

            active.add(entry);
            loadedJsons.put(key, catalogJson);
        }

        for (String fileId : loader.listJsonFiles(directory)) {
            if (!declared.contains(normalize(fileId))) {
                GuncoreMod.LOGGER.info("[{}] Found '{}{}.json' not listed in '{}', ignoring", ID, directory, fileId, manifestFile);
            }
        }

        disabledCatalogs.clear();
        disabledCatalogs.addAll(disabled);

        cacheManifest(active);
        PacketHandler.instance().sendToAll(SyncManifestRegistryPacket.manifest(id, active));

        for (Map.Entry<String, String> loaded : loadedJsons.entrySet()) {
            cacheCatalog(loaded.getKey(), loaded.getValue());
            PacketHandler.instance().sendToAll(SyncManifestRegistryPacket.catalog(id, loaded.getKey(), loaded.getValue()));
        }
    }

    private void syncEmpty() {
        disabledCatalogs.clear();
        cacheManifest(Collections.emptyList());
        PacketHandler.instance().sendToAll(SyncManifestRegistryPacket.manifest(id, Collections.emptyList()));
    }

    public void cacheManifest(List<CatalogManifestEntry> active) {
        manifests.clear();
        entries.clear();

        for (CatalogManifestEntry entry : active) {
            String key = normalize(entry.getCatalog());
            manifests.put(key, entry);
            entries.put(key, Collections.emptyList());
        }
    }

    public void cacheCatalog(String catalogId, String json) {
        String key = normalize(catalogId);
        CatalogManifestEntry manifest = manifests.get(key);
        String file = directory + (manifest != null ? manifest.getCatalog() : catalogId) + ".json";

        List<E> parsed = parseEntries(json, file);
        entries.put(key, parsed);
        GuncoreMod.LOGGER.info("[{}] Loaded {} catalog '{}': {} entries", ID, id, manifest != null ? manifest.getCatalog() : catalogId, parsed.size());
    }

    public List<String> getCatalogIds() {
        List<String> ids = new ArrayList<>();
        manifests.values().forEach(entry -> ids.add(entry.getCatalog()));
        return Collections.unmodifiableList(ids);
    }

    public Collection<CatalogManifestEntry> getManifests() {
        return Collections.unmodifiableCollection(manifests.values());
    }

    public CatalogManifestEntry getManifest(String catalogId) {
        return catalogId == null ? null : manifests.get(normalize(catalogId));
    }

    public boolean hasCatalog(String catalogId) {
        return catalogId != null && manifests.containsKey(normalize(catalogId));
    }

    public boolean isDisabled(String catalogId) {
        return catalogId != null && disabledCatalogs.contains(normalize(catalogId));
    }

    /** Returns the manifest's canonical catalog id, or null if unknown/disabled */
    public String canonicalId(String catalogId) {
        CatalogManifestEntry manifest = getManifest(catalogId);
        return manifest != null ? manifest.getCatalog() : null;
    }

    public List<E> getCatalog(String catalogId) {
        if (catalogId == null) return Collections.emptyList();
        return entries.getOrDefault(normalize(catalogId), Collections.emptyList());
    }

    public List<E> getAllEntries() {
        List<E> all = new ArrayList<>();
        entries.values().forEach(all::addAll);
        return all;
    }

    public Optional<E> findEntry(String catalogId, String name) {
        return getCatalog(catalogId).stream()
            .filter(entry -> entry.getName().equals(name))
            .findFirst();
    }

    public Optional<E> findEntry(String name) {
        for (List<E> list : entries.values()) {
            for (E entry : list) {
                if (entry.getName().equals(name)) return Optional.of(entry);
            }
        }
        return Optional.empty();
    }

    /**
     * Server only: adds an entry to the end of a declared catalog's file (disabled entries are kept) and syncs the
     * registry with clients. Anything in the file that the entry class does not model is lost on rewrite.
     */
    public void appendEntry(String catalogId, E entry) {
        CatalogManifestEntry manifest = getManifest(catalogId);
        if (manifest == null) throw new IllegalArgumentException("Unknown or disabled catalog: " + catalogId);

        ConfigLoader loader = new ConfigLoader(Loader.instance().getConfigDir());
        String path = directory + manifest.getCatalog() + ".json";
        String json = loader.readExistingJSON(path);

        List<E> all = new ArrayList<>();
        if (json != null) {
            E[] existing = gson.fromJson(json, TypeToken.getArray(entryClass).getType());
            if (existing != null) Collections.addAll(all, existing);
        }
        all.add(entry);

        loader.writeJSON(path, all);
        syncWithClients();
    }

    private CatalogManifestEntry parseManifestEntry(int number, JsonElement element) {
        String where = "entry #" + number;
        if (!element.isJsonObject()) {
            GuncoreMod.LOGGER.warn("[{}] Invalid {} in '{}': expected an object, skipping", ID, where, manifestFile);
            return null;
        }

        JsonObject obj = element.getAsJsonObject();
        JsonElement catalogElement = obj.get("catalog");
        if (catalogElement == null || !catalogElement.isJsonPrimitive() || !catalogElement.getAsJsonPrimitive().isString()) {
            GuncoreMod.LOGGER.warn("[{}] Invalid {} in '{}': missing string 'catalog', skipping", ID, where, manifestFile);
            return null;
        }

        String catalog = catalogElement.getAsString().trim();
        if (catalog.isEmpty() || catalog.contains("/") || catalog.contains("\\") || catalog.contains("..")) {
            GuncoreMod.LOGGER.warn("[{}] Invalid {} in '{}': invalid catalog id '{}', skipping", ID, where, manifestFile, catalog);
            return null;
        }

        boolean enabled = true;
        JsonElement enabledElement = obj.get("enabled");
        if (enabledElement != null) {
            if (enabledElement.isJsonPrimitive() && enabledElement.getAsJsonPrimitive().isBoolean()) {
                enabled = enabledElement.getAsBoolean();
            } else {
                GuncoreMod.LOGGER.warn("[{}] Catalog '{}' in '{}' has non-boolean 'enabled', treating as true", ID, catalog, manifestFile);
            }
        }

        String name = null;
        JsonElement nameElement = obj.get("name");
        if (nameElement != null) {
            if (nameElement.isJsonPrimitive() && nameElement.getAsJsonPrimitive().isString() && !nameElement.getAsString().trim().isEmpty()) {
                name = nameElement.getAsString().trim();
            } else {
                GuncoreMod.LOGGER.warn("[{}] Catalog '{}' in '{}' has invalid 'name', using default name", ID, catalog, manifestFile);
            }
        }

        String icon = null;
        JsonElement iconElement = obj.get("icon");
        if (iconElement != null) {
            if (iconElement.isJsonPrimitive() && iconElement.getAsJsonPrimitive().isString() && !iconElement.getAsString().trim().isEmpty()) {
                icon = iconElement.getAsString().trim();
                if (ItemFinder.findItemStack(icon).isEmpty()) {
                    GuncoreMod.LOGGER.warn("[{}] Catalog '{}' in '{}' has unknown icon item '{}', falling back to chest icon", ID, catalog, manifestFile, icon);
                }
            } else {
                GuncoreMod.LOGGER.warn("[{}] Catalog '{}' in '{}' has invalid 'icon', using default icon", ID, catalog, manifestFile);
            }
        }

        List<String> description = new ArrayList<>();
        JsonElement descElement = obj.get("description");
        if (descElement != null) {
            if (descElement.isJsonArray()) {
                descElement.getAsJsonArray().forEach(line -> {
                    if (line.isJsonPrimitive()) description.add(line.getAsString());
                });
            } else if (descElement.isJsonPrimitive()) {
                description.add(descElement.getAsString());
            } else {
                GuncoreMod.LOGGER.warn("[{}] Catalog '{}' in '{}' has invalid 'description', ignoring", ID, catalog, manifestFile);
            }
        }

        return new CatalogManifestEntry(catalog, enabled, name, icon, description);
    }

    private List<E> parseEntries(String json, String file) {
        E[] parsed;

        try {
            parsed = gson.fromJson(json, TypeToken.getArray(entryClass).getType());
        } catch (Exception e) {
            GuncoreMod.LOGGER.error("[{}] Error parsing '{}' catalog JSON in {}: {}", ID, id, file, e.getMessage());
            return Collections.emptyList();
        }

        if (parsed == null) {
            GuncoreMod.LOGGER.warn("[{}] Empty JSON in {}, loading 0 entries", ID, file);
            return Collections.emptyList();
        }

        List<E> valid = new ArrayList<>();

        for (int i = 0; i < parsed.length; i++) {
            E entry = parsed[i];

            if (entry == null) {
                GuncoreMod.LOGGER.warn("[{}] Empty entry #{} in {}, skipping", ID, i + 1, file);
                continue;
            }

            if (!entry.isEnabled()) continue;

            List<String> problems = entry.getProblems();
            if (!problems.isEmpty()) {
                GuncoreMod.LOGGER.warn("[{}] Invalid entry #{} '{}' in {}, skipping: {}", ID, i + 1, entry.getName(), file, String.join("; ", problems));
                continue;
            }

            valid.add(entry);
        }

        return valid;
    }

    private static String normalize(String catalogId) {
        return catalogId.toLowerCase(Locale.ROOT);
    }
}
