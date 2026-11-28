package io.github.duckysmacky.guncore.server.kits;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.ConfigLoader;
import io.github.duckysmacky.guncore.common.util.ItemFinder;
import io.github.duckysmacky.guncore.server.kits.data.Kit;
import io.github.duckysmacky.guncore.server.kits.data.KitArmor;
import io.github.duckysmacky.guncore.server.kits.data.KitItem;
import io.github.duckysmacky.guncore.server.kits.data.KitSlot;
import net.minecraftforge.fml.common.Loader;

import java.util.*;

/** Holds the kits of {@code config/guncore/kits.json}; every change is written back to the file */
public class KitManager {
    public static final String ID = "KitManager";
    private static final String KITS_FILE = "kits.json";
    private static final String[] ARMOR_SLOTS = {"boots", "leggings", "chestplate", "helmet"};
    private static KitManager instance;
    private final Map<String, Kit> kits = new LinkedHashMap<>();

    private KitManager() {}

    public static KitManager instance() {
        if (instance == null) {
            instance = new KitManager();
        }

        return instance;
    }

    public void load() {
        String json = loader().readJSON(KITS_FILE, KitManager::createExample);

        List<Kit> parsed;
        try {
            parsed = new Gson().fromJson(json, new TypeToken<List<Kit>>() {}.getType());
        } catch (Exception e) {
            GuncoreMod.LOGGER.error("[{}] Error parsing '{}', no kits loaded: {}", ID, KITS_FILE, e.getMessage());
            parsed = null;
        }

        kits.clear();
        if (parsed == null) return;

        for (Kit kit : parsed) {
            if (kit == null || kit.getId() == null || kit.getId().trim().isEmpty()) {
                GuncoreMod.LOGGER.error("[{}] Skipped a kit without an id in '{}'", ID, KITS_FILE);
                continue;
            }
            if (kits.containsKey(kit.getId())) {
                GuncoreMod.LOGGER.error("[{}] Skipped a duplicate kit '{}' in '{}'", ID, kit.getId(), KITS_FILE);
                continue;
            }

            validate(kit);
            kits.put(kit.getId(), kit);
        }

        GuncoreMod.LOGGER.info("[{}] Loaded {} kits", ID, kits.size());
    }

    public Optional<Kit> find(String id) {
        return Optional.ofNullable(kits.get(id));
    }

    public Set<String> getIds() {
        return Collections.unmodifiableSet(kits.keySet());
    }

    /** Adds the kit, or replaces the kit with the same id */
    public void put(Kit kit) {
        kits.put(kit.getId(), kit);
        save();
    }

    /** Returns false if there is no such kit */
    public boolean delete(String id) {
        if (kits.remove(id) == null) return false;

        save();
        return true;
    }

    private void save() {
        loader().writeJSON(KITS_FILE, new ArrayList<>(kits.values()));
    }

    private static ConfigLoader loader() {
        return new ConfigLoader(Loader.instance().getConfigDir());
    }

    /** Logs invalid slot keys and unknown items, which are skipped when the kit is given */
    private static void validate(Kit kit) {
        kit.getInventory().forEach((key, item) -> {
            if (KitSlot.toIndex(key) == -1)
                GuncoreMod.LOGGER.warn("[{}] Kit '{}' has an invalid slot '{}', expected <line 0-3>:<column 1-9>", ID, kit.getId(), key);
            else
                validateItem(kit, key, item);
        });

        KitItem[] armor = kit.getArmor();
        for (int i = 0; i < armor.length; i++) validateItem(kit, ARMOR_SLOTS[i], armor[i]);
        validateItem(kit, "offhand", kit.getOffhand());
    }

    private static void validateItem(Kit kit, String slot, KitItem item) {
        if (item != null && item.toStack().isEmpty())
            GuncoreMod.LOGGER.warn("[{}] Kit '{}' has an unknown item '{}' in slot '{}'", ID, kit.getId(), item.getId(), slot);
    }

    private static List<Kit> createExample() {
        Map<String, KitItem> inventory = new LinkedHashMap<>();
        inventory.put("0:1", new KitItem("minecraft:iron_sword", 1, null, null));
        inventory.put("0:2", new KitItem("minecraft:bow", 1, null, null));
        inventory.put("1:2", new KitItem("minecraft:arrow", 32, null, null));
        inventory.put("0:9", new KitItem("minecraft:cooked_beef", 64, null, null));

        KitArmor armor = new KitArmor(
            new KitItem("minecraft:leather_helmet", 1, null, null),
            new KitItem("minecraft:leather_chestplate", 1, null, null),
            new KitItem("minecraft:leather_leggings", 1, null, null),
            new KitItem("minecraft:leather_boots", 1, null, null)
        );

        return Collections.singletonList(new Kit("hunter", inventory, armor, new KitItem("minecraft:shield", 1, null, null)));
    }
}
