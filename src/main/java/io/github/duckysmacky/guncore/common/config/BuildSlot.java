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
import io.github.duckysmacky.guncore.common.util.ItemFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** An equipment slot of a build-a-class preset, read from {@code config/guncore/menus/equipment_slots.json} */
public class BuildSlot {
    public static final String FILE = "menus/equipment_slots.json";
    private static final Gson GSON = new Gson();
    public static final String DEFAULT_PRESET = "default";

    public enum Kind { CATALOG, FLEX, ITEMS }

    public final Kind kind;
    public final List<String> catalogs;
    /** How many items can be selected in this slot */
    public final int max;
    /** Custom display name, null for the name generated from the kind and catalogs */
    public final String name;
    /** Custom icon item registry id, null for the default icon */
    public final String icon;
    /** Custom description lines, null for the description generated from the kind and catalogs */
    public final List<String> description;
    /** Items given all at once by an "items" slot */
    public final List<BaseItemEntry> items;

    public BuildSlot(Kind kind, List<String> catalogs, int max, String name) {
        this(kind, catalogs, max, name, null, null, Collections.emptyList());
    }

    public BuildSlot(Kind kind, List<String> catalogs, int max, String name, String icon, List<String> description, List<BaseItemEntry> items) {
        this.kind = kind;
        this.catalogs = Collections.unmodifiableList(new ArrayList<>(catalogs));
        this.max = max;
        this.name = name;
        this.icon = icon;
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
            case CATALOG: return catalogs.size() == 1 ? displayOf(catalogs.get(0)) : "Multi-equipment";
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
            catalog("lethals"),
            catalog("tacticals"),
            catalog("gadgets"),
            catalog("utility"),
            catalog("utility"),
            catalog("consumables"),
            new BuildSlot(Kind.ITEMS, Collections.emptyList(), 1, "Base items", null, null, Collections.singletonList(BaseItemEntry.createExample()))
        ));
        return presets;
    }

    private static BuildSlot catalog(String catalog) {
        return new BuildSlot(Kind.CATALOG, Collections.singletonList(catalog), 1, null);
    }

    /** Config form of the presets, for writing the default file */
    public static Map<String, List<Map<String, Object>>> toJson(Map<String, List<BuildSlot>> presets) {
        Map<String, List<Map<String, Object>>> json = new LinkedHashMap<>();
        presets.forEach((name, slots) -> {
            List<Map<String, Object>> list = new ArrayList<>();
            for (BuildSlot slot : slots) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("type", slot.kind.name().toLowerCase());
                if (slot.kind == Kind.CATALOG) entry.put("catalogs", slot.catalogs);
                if (slot.max > 1) entry.put("max", slot.max);
                if (slot.name != null) entry.put("name", slot.name);
                if (slot.icon != null) entry.put("icon", slot.icon);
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

        JsonObject object = element.getAsJsonObject();
        String icon = parseIcon(preset, number, object.get("icon"));
        List<String> description = parseDescription(preset, number, object.get("description"));
        return new BuildSlot(slot.kind, slot.catalogs, slot.max, slot.name, icon, description, slot.items);
    }

    private static String parseIcon(String preset, int number, JsonElement iconElement) {
        if (iconElement == null) return null;

        if (!iconElement.isJsonPrimitive() || !iconElement.getAsJsonPrimitive().isString() || iconElement.getAsString().trim().isEmpty()) {
            warn(preset, "slot #" + number + " has an invalid icon '" + iconElement + "', using the default icon");
            return null;
        }

        String icon = iconElement.getAsString().trim();
        if (ItemFinder.findItemStack(icon).isEmpty()) {
            warn(preset, "slot #" + number + " has an unknown icon item '" + icon + "', falling back to chest icon");
        }
        return icon;
    }

    private static List<String> parseDescription(String preset, int number, JsonElement descriptionElement) {
        if (descriptionElement == null) return null;

        List<String> description = new ArrayList<>();
        if (descriptionElement.isJsonArray()) {
            descriptionElement.getAsJsonArray().forEach(line -> {
                if (line.isJsonPrimitive()) description.add(line.getAsString());
            });
        } else if (descriptionElement.isJsonPrimitive()) {
            description.add(descriptionElement.getAsString());
        }

        if (description.isEmpty()) {
            warn(preset, "slot #" + number + " has an invalid description '" + descriptionElement + "', using the default description");
            return null;
        }
        return description;
    }

    private static BuildSlot parseSlotBody(String preset, int number, JsonElement element, EquipmentCatalogManager catalogManager) {
        String where = "slot #" + number;
        if (!element.isJsonObject() || !element.getAsJsonObject().has("type")) {
            warn(preset, where + " has no type, skipping");
            return null;
        }

        JsonObject object = element.getAsJsonObject();
        JsonElement typeElement = object.get("type");
        if (!typeElement.isJsonPrimitive() || !typeElement.getAsJsonPrimitive().isString()) {
            warn(preset, where + " has an invalid type '" + typeElement + "', skipping");
            return null;
        }

        Kind kind = Arrays.stream(Kind.values())
            .filter(k -> k.name().equalsIgnoreCase(typeElement.getAsString()))
            .findFirst().orElse(null);
        if (kind == null) {
            warn(preset, where + " has an unknown type '" + typeElement.getAsString() + "' (catalog, flex, items), skipping");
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
        JsonElement catalogsElement = object.get("catalogs");
        if (catalogsElement != null && catalogsElement.isJsonArray()) {
            catalogsElement.getAsJsonArray().forEach(id -> {
                if (id.isJsonPrimitive()) ids.add(id.getAsString());
            });
        } else if (catalogsElement != null && catalogsElement.isJsonPrimitive()) {
            ids.add(catalogsElement.getAsString());
        }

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
        return new BuildSlot(Kind.ITEMS, Collections.emptyList(), 1, name, null, null, items);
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
        return kind == other.kind && catalogs.equals(other.catalogs) && max == other.max
            && Objects.equals(name, other.name) && Objects.equals(icon, other.icon)
            && Objects.equals(description, other.description)
            && itemNames().equals(other.itemNames());
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, catalogs, max, name, icon, description, itemNames());
    }

    private List<String> itemNames() {
        List<String> names = new ArrayList<>();
        items.forEach(item -> names.add(item.getName()));
        return names;
    }
}
