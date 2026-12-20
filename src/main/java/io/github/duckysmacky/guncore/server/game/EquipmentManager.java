package io.github.duckysmacky.guncore.server.game;

import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.Rarity;
import io.github.duckysmacky.guncore.common.config.catalog.entries.AttachmentEntry;
import io.github.duckysmacky.guncore.common.config.catalog.entries.CatalogEntry;
import io.github.duckysmacky.guncore.common.config.catalog.entries.EquippableEntry;
import io.github.duckysmacky.guncore.common.config.catalog.entries.ItemEntry;
import io.github.duckysmacky.guncore.common.config.catalog.entries.KitEntry;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import net.minecraft.world.entity.player.Player;

import java.util.*;
import java.util.function.ToIntFunction;

public class EquipmentManager {
    private static EquipmentManager instance;
    private final Map<UUID, PlayerEquipment> playerEquipment;

    private EquipmentManager() {
        this.playerEquipment = new HashMap<>();
    }

    public static EquipmentManager instance() {
        if (instance == null) {
            instance = new EquipmentManager();
        }

        return instance;
    }

    public PlayerEquipment getEquipment(Player player) {
        return playerEquipment.computeIfAbsent(player.getUUID(), u -> new PlayerEquipment());
    }

    /** Returns null when the player never selected anything */
    public PlayerEquipment getEquipment(UUID uuid) {
        return playerEquipment.get(uuid);
    }

    /** Forgets every player's selected equipment, items in inventories stay */
    public void clearAll() {
        playerEquipment.clear();
    }

    /** An item picked in an equipment slot; items of the same name from different catalogs are different picks */
    public static class Pick {
        public final CatalogType catalog;
        public final ItemEntry item;

        public Pick(CatalogType catalog, ItemEntry item) {
            this.catalog = catalog;
            this.item = item;
        }

        /** By catalog and name, a config reload replaces the catalog instances */
        public String id() {
            return idOf(catalog, item.getName());
        }

        public static String idOf(CatalogType catalog, String name) {
            return catalog.name() + "/" + name;
        }
    }

    public static class PlayerEquipment {
        private final Map<EquipmentType, CatalogEntry> equipped = new LinkedHashMap<>();
        /** Picks of the build-a-class equipment slots, a slot can hold several items */
        private final Map<EquipmentType, List<Pick>> picks = new TreeMap<>(Comparator.comparingInt(EquipmentType::equipmentIndex));
        private final List<AttachmentEntry> attachments = new ArrayList<>();
        /** Kit of the kit-based mode; the rest of the kit's items are not tracked */
        private KitEntry kit;

        public void set(EquipmentType type, CatalogEntry entry) {
            equipped.put(type, entry);
        }

        @SuppressWarnings("unchecked")
        public <T extends CatalogEntry> T get(EquipmentType type) {
            return (T) equipped.get(type);
        }

        public Map<EquipmentType, CatalogEntry> getAll() {
            return equipped;
        }

        public List<Pick> getPicks(EquipmentType type) {
            return picks.computeIfAbsent(type, t -> new ArrayList<>());
        }

        public Map<EquipmentType, List<Pick>> getAllPicks() {
            return picks;
        }

        public KitEntry getKit() {
            return kit;
        }

        public void setKit(KitEntry kit) {
            this.kit = kit;
        }

        public List<AttachmentEntry> getAttachments() {
            return attachments;
        }

        public boolean isSelected(EquipmentType type, String nameOrPickId) {
            if (type.equipmentIndex() >= 0) {
                return picks.getOrDefault(type, Collections.emptyList()).stream()
                    .anyMatch(p -> p.id().equals(nameOrPickId));
            }
            CatalogEntry entry = equipped.get(type);
            return entry != null && entry.getName().equals(nameOrPickId);
        }

        public boolean isSelectedKit(String name) {
            return kit != null && kit.getName().equals(name);
        }

        public boolean isSelectedAttachment(String name) {
            return attachments.stream().anyMatch(a -> a.getName().equals(name));
        }

        public void clear() {
            equipped.clear();
            picks.clear();
            attachments.clear();
            kit = null;
        }

        /** Rarities of the kit and everything selected */
        public List<Rarity> rarities() {
            List<Rarity> rarities = new ArrayList<>();
            if (kit != null) rarities.add(kit.getRarity());
            for (CatalogEntry entry : equipped.values())
                rarities.add(((EquippableEntry) entry).getRarity());
            picks.values().forEach(list -> list.forEach(pick -> rarities.add(pick.item.getRarity())));
            attachments.forEach(attachment -> rarities.add(attachment.getRarity()));
            return rarities;
        }

        /** Total rarity score of the kit and everything selected */
        public int rarityScore(ToIntFunction<Rarity> scoreOf) {
            return rarities().stream().mapToInt(scoreOf).sum();
        }
    }
}
