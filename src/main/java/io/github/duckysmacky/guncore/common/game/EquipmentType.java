package io.github.duckysmacky.guncore.common.game;

/** Identifies a fixed loadout slot or an indexed slot in a build preset. */
public final class EquipmentType {
    public static final EquipmentType MAIN_WEAPON = new EquipmentType(0, "Main weapon", 0, -1);
    public static final EquipmentType SECONDARY_WEAPON = new EquipmentType(1, "Secondary weapon", 1, -1);
    public static final EquipmentType KIT_GADGET = new EquipmentType(2, "Gadget", 4, -1);
    public static final EquipmentType ARMOR = new EquipmentType(10, "Armor", -1, -1);

    public static final int EQUIPMENT_PER_ROW = 7;
    private static final int[] INVENTORY_ROWS = {0, 27, 18, 9};

    public final String display;
    /** Preferred inventory index, or -1 for armor and equipment beyond the last inventory row. */
    public final int slot;
    private final int id;
    private final int equipmentIndex;

    private EquipmentType(int id, String display, int slot, int equipmentIndex) {
        this.id = id;
        this.display = display;
        this.slot = slot;
        this.equipmentIndex = equipmentIndex;
    }

    /** Build-a-class equipment slot by its index in the build preset. */
    public static EquipmentType equipment(int index) {
        // Keep the original packet IDs for the first seven slots and armor.
        int id = index + (index < EQUIPMENT_PER_ROW ? 3 : 4);
        return new EquipmentType(id, "Equipment " + (index + 1), preferredInventorySlot(index), index);
    }

    public static int preferredInventorySlot(int index) {
        int row = index / EQUIPMENT_PER_ROW;
        return row < INVENTORY_ROWS.length ? INVENTORY_ROWS[row] + index % EQUIPMENT_PER_ROW + 2 : -1;
    }

    public static EquipmentType fromId(int id) {
        switch (id) {
            case 0: return MAIN_WEAPON;
            case 1: return SECONDARY_WEAPON;
            case 2: return KIT_GADGET;
            case 10: return ARMOR;
            default: return id < 0 ? null : equipment(id - (id < 10 ? 3 : 4));
        }
    }

    public int id() {
        return id;
    }

    /** Index in the build preset, or -1 for a fixed slot. */
    public int equipmentIndex() {
        return equipmentIndex;
    }

    public String name() {
        if (equipmentIndex >= 0) return "EQUIPMENT_" + (equipmentIndex + 1);
        if (this == MAIN_WEAPON) return "MAIN_WEAPON";
        if (this == SECONDARY_WEAPON) return "SECONDARY_WEAPON";
        if (this == KIT_GADGET) return "KIT_GADGET";
        return "ARMOR";
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof EquipmentType && id == ((EquipmentType) other).id;
    }

    @Override
    public int hashCode() {
        return id;
    }
}
