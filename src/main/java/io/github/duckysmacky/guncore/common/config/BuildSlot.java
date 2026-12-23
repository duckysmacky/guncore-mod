package io.github.duckysmacky.guncore.common.config;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.catalog.EquipmentCatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.items.BaseItemEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** An equipment slot of a build-a-class preset, read from {@code config/guncore/menus/build_a_class.json} */
public class BuildSlot {
    public static final String FILE = "menus/build_a_class.json";
    private static final Gson GSON = new Gson();
    public static final String DEFAULT_PRESET = "default";

    public enum Kind { SINGLE, MULTIPLE, FLEX, ITEMS }

    public final Kind kind;
    public final List<String> catalogs;
    /** How many items can be selected in this slot */
    public final int max;
    /** Custom display name, null for the name generated from the kind and catalogs */
    public final String name;
    /** Custom description lines, null for the description generated from the kind and catalogs */
    public final List<String> description;
    /** Items given all at once by an "items" slot */
    public final List<BaseItemEntry> items;

    public BuildSlot(Kind kind, List<String> catalogs, int max, String name) {
        this(kind, catalogs, max, name, null, Collections.emptyList());
    }

    public BuildSlot(Kind kind, List<String> catalogs, int max, String name, List<String> description, List<BaseItemEntry> items) {
        this.kind = kind;
        this.catalogs = Collections.unmodifiableList(new ArrayList<>(catalogs));
        this.max = max;
        this.name = name;
        this.description = description == null ? null : Collections.unmodifiableList(new ArrayList<>(description));
        this.items = Collections.unmodifiableList(new ArrayList<>(items));
    }

    public boolean hasCatalog(String catalogId) {
        return catalogId != null && catalogs.stream().anyMatch(c -> c.equalsIgnoreCase(catalogId));
    }

    public static String displayOf(String catalogId) {
        CatalogManifestEntry manifest = ConfigManager.instance().getEquipmentCatalogManager().getManifest(catalogId);
        return manifest != null ? manifest.getDisplayName() : CatalogManifestEntry.formatId(catalogId);
    }

    private String baseName() {
        if (name != null) return name;

        switch (kind) {
            case SINGLE: return displayOf(catalogs.get(0));
            case MULTIPLE: return "Multi-equipment";
            case ITEMS: return "Items";
            default: return "Flex equipment";
        }
    }

    /** Display names of the slots; slots sharing a name get numbered */
    public static List<String> names(List<BuildSlot> slots) {
        Map<String, Integer> totals = new LinkedHashMap<>();
        slots.forEach(slot -> totals.merge(slot.baseName(), 1, Integer::sum));

        Map<String, Integer> counters = new LinkedHashMap<>();
        List<String> names = new ArrayList<>();
        for (BuildSlot slot : slots) {
            String base = slot.baseName();
            int number = counters.merge(base, 1, Integer::sum);
            names.add(totals.get(base) > 1 ? base + " " + number : base);
        }
        return names;
    }

    public static Map<String, List<BuildSlot>> createDefault() {
        Map<String, List<BuildSlot>> presets = new LinkedHashMap<>();
        presets.put(DEFAULT_PRESET, Arrays.asList(
            single("lethals"),
            single("tacticals"),
            single("gadgets"),
            single("utility"),
            single("utility"),
            single("consumables"),
            new BuildSlot(Kind.ITEMS, Collections.emptyList(), 1, "Base items", null, Collections.singletonList(BaseItemEntry.createExample()))
        ));
        return presets;
    }

    private static BuildSlot single(String catalog) {
        return new BuildSlot(Kind.SINGLE, Collections.singletonList(catalog), 1, null);
    }

    /** Config form of the presets, for writing the default file */
    public static Map<String, List<Map<String, Object>>> toJson(Map<String, List<BuildSlot>> presets) {
        Map<String, List<Map<String, Object>>> json = new LinkedHashMap<>();
        presets.forEach((name, slots) -> {
            List<Map<String, Object>> list = new ArrayList<>();
            for (BuildSlot slot : slots) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("type", slot.kind.name().toLowerCase());
                if (slot.kind == Kind.SINGLE) entry.put("catalog", slot.catalogs.get(0));
                if (slot.kind == Kind.MULTIPLE) entry.put("catalog", slot.catalogs);
                if (slot.max > 1) entry.put("max", slot.max);
                if (slot.name != null) entry.put("name", slot.name);
                if (slot.description != null) entry.put("description", slot.description);
                if (slot.kind == Kind.ITEMS) entry.put("items", slot.items);
                list.add(entry);
            }
            json.put(name, list);
        });
        return json;
    }

    /** Parses the presets, skipping invalid slots with a warning; falls back to the defaults if nothing is left */
    public static Map<String, List<BuildSlot>> parse(String json, EquipmentCatalogManager catalogManager) {
        Map<String, List<BuildSlot>> presets = new LinkedHashMap<>();

        try {
            JsonObject root = new JsonParser().parse(json).getAsJsonObject();
            for (Map.Entry<String, JsonElement> preset : root.entrySet()) {
                if (!preset.getValue().isJsonArray()) {
                    warn(preset.getKey(), "is not a list of slots, skipping the preset");
                    continue;
                }

                List<BuildSlot> slots = new ArrayList<>();
                JsonArray array = preset.getValue().getAsJsonArray();
                for (int i = 0; i < array.size(); i++) {
                    BuildSlot slot = parseSlot(preset.getKey(), i + 1, array.get(i), catalogManager);
                    if (slot != null) slots.add(slot);
                }
                presets.put(preset.getKey(), slots);
            }
        } catch (Exception e) {
            GuncoreMod.LOGGER.error("[{}] Error parsing '{}': {}", ConfigManager.ID, FILE, e.getMessage());
        }

        if (presets.isEmpty()) {
            GuncoreMod.LOGGER.warn("[{}] No build presets in '{}', using the default preset", ConfigManager.ID, FILE);
            return createDefault();
        }
        return presets;
    }

    private static BuildSlot parseSlot(String preset, int number, JsonElement element, EquipmentCatalogManager catalogManager) {
        BuildSlot slot = parseSlotBody(preset, number, element, catalogManager);
        if (slot == null) return null;

        JsonElement descriptionElement = element.getAsJsonObject().get("description");
        if (descriptionElement == null) return slot;

        List<String> description = new ArrayList<>();
        if (descriptionElement.isJsonArray()) descriptionElement.getAsJsonArray().forEach(line -> description.add(line.getAsString()));
        else if (descriptionElement.isJsonPrimitive()) description.add(descriptionElement.getAsString());

        if (description.isEmpty()) {
            warn(preset, "slot #" + number + " has an invalid description '" + descriptionElement + "', using the default description");
            return slot;
        }
        return new BuildSlot(slot.kind, slot.catalogs, slot.max, slot.name, description, slot.items);
    }

    private static BuildSlot parseSlotBody(String preset, int number, JsonElement element, EquipmentCatalogManager catalogManager) {
        String where = "slot #" + number;
        if (!element.isJsonObject() || !element.getAsJsonObject().has("type")) {
            warn(preset, where + " has no type, skipping");
            return null;
        }

        JsonObject object = element.getAsJsonObject();
        Kind kind = Arrays.stream(Kind.values())
            .filter(k -> k.name().equalsIgnoreCase(object.get("type").getAsString()))
            .findFirst().orElse(null);
        if (kind == null) {
            warn(preset, where + " has an unknown type '" + object.get("type").getAsString() + "' (single, multiple, flex, items), skipping");
            return null;
        }

        int max = 1;
        JsonElement maxElement = object.get("max");
        if (maxElement != null) {
            if (maxElement.isJsonPrimitive() && maxElement.getAsJsonPrimitive().isNumber() && maxElement.getAsInt() >= 1) {
                max = maxElement.getAsInt();
            } else {
                warn(preset, where + " has an invalid max '" + maxElement + "' (a number from 1), using 1");
            }
        }

        String name = null;
        JsonElement nameElement = object.get("name");
        if (nameElement != null) {
            if (nameElement.isJsonPrimitive() && !nameElement.getAsString().trim().isEmpty()) {
                name = nameElement.getAsString().trim();
            } else {
                warn(preset, where + " has an invalid name '" + nameElement + "', using the default name");
            }
        }

        if (kind == Kind.FLEX) {
            List<String> all = catalogManager.getCatalogIds();
            if (all.isEmpty()) {
                warn(preset, where + " is 'flex' but no equipment catalogs are enabled, skipping");
                return null;
            }
            return new BuildSlot(kind, all, max, name);
        }
        if (kind == Kind.ITEMS) return parseItems(preset, where, object.get("items"), name);

        List<String> ids = new ArrayList<>();
        JsonElement catalogElement = object.get("catalog");
        if (catalogElement != null && catalogElement.isJsonArray()) catalogElement.getAsJsonArray().forEach(id -> ids.add(id.getAsString()));
        else if (catalogElement != null && catalogElement.isJsonPrimitive()) ids.add(catalogElement.getAsString());

        List<String> catalogs = new ArrayList<>();
        for (String id : ids) {
            String canonical = catalogManager.canonicalId(id);
            if (canonical == null) {
                if (catalogManager.isDisabled(id)) warn(preset, where + " references disabled catalog '" + id + "', ignoring it");
                else warn(preset, where + " has an unknown catalog '" + id + "' (" + validIds(catalogManager) + "), ignoring it");
            } else if (!catalogs.contains(canonical)) {
                catalogs.add(canonical);
            }
        }

        if (catalogs.isEmpty()) {
            warn(preset, where + " has no valid catalog, skipping");
            return null;
        }
        if (kind == Kind.SINGLE && catalogs.size() > 1) {
            warn(preset, where + " is 'single' but lists several catalogs, only '" + catalogs.get(0) + "' is used");
            catalogs = catalogs.subList(0, 1);
        }
        return new BuildSlot(kind, catalogs, max, name);
    }

    private static BuildSlot parseItems(String preset, String where, JsonElement element, String name) {
        List<BaseItemEntry> items = new ArrayList<>();
        JsonArray array = element != null && element.isJsonArray() ? element.getAsJsonArray() : new JsonArray();

        for (int i = 0; i < array.size(); i++) {
            BaseItemEntry item = array.get(i).isJsonObject() ? GSON.fromJson(array.get(i), BaseItemEntry.class) : null;
            if (item == null) {
                warn(preset, where + " has an invalid item #" + (i + 1) + ", skipping it");
                continue;
            }
            if (!item.isEnabled()) continue;

            List<String> problems = item.getProblems();
            if (!problems.isEmpty()) {
                warn(preset, where + " item #" + (i + 1) + " '" + item.getName() + "' is invalid, skipping it: " + String.join("; ", problems));
                continue;
            }
            items.add(item);
        }

        if (items.isEmpty()) {
            warn(preset, where + " is 'items' but has no valid items, skipping");
            return null;
        }
        return new BuildSlot(Kind.ITEMS, Collections.emptyList(), 1, name, null, items);
    }

    private static String validIds(EquipmentCatalogManager catalogManager) {
        List<String> ids = catalogManager.getCatalogIds();
        return ids.isEmpty() ? "none" : String.join(", ", ids);
    }

    private static void warn(String preset, String message) {
        GuncoreMod.LOGGER.warn("[{}] Build preset '{}' in '{}': {}", ConfigManager.ID, preset, FILE, message);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof BuildSlot)) return false;
        BuildSlot other = (BuildSlot) o;
        return kind == other.kind && catalogs.equals(other.catalogs) && max == other.max && Objects.equals(name, other.name)
            && Objects.equals(description, other.description)
            && itemNames().equals(other.itemNames());
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, catalogs, max, name, description, itemNames());
    }

    private List<String> itemNames() {
        List<String> names = new ArrayList<>();
        items.forEach(item -> names.add(item.getName()));
        return names;
    }
}
