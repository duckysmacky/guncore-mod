package io.github.duckysmacky.guncore.server.kits.data;

import java.util.Collections;
import java.util.Map;

/** A kit from {@code config/guncore/kits.json}; unset slots are left untouched when it is given */
public class Kit {
    private final String id;
    /** Keyed by {@link KitSlot} keys */
    private final Map<String, KitItem> inventory;
    private final KitArmor armor;
    private final KitItem offhand;

    public Kit(String id, Map<String, KitItem> inventory, KitArmor armor, KitItem offhand) {
        this.id = id;
        this.inventory = inventory;
        this.armor = armor;
        this.offhand = offhand;
    }

    public String getId() {
        return id;
    }

    public Map<String, KitItem> getInventory() {
        return inventory != null ? inventory : Collections.emptyMap();
    }

    /** Pieces in armor inventory order (boots first), null for an unset piece */
    public KitItem[] getArmor() {
        return armor != null ? armor.toArray() : new KitItem[4];
    }

    public KitItem getOffhand() {
        return offhand;
    }
}
