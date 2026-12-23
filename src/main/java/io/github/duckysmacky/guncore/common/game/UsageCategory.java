package io.github.duckysmacky.guncore.common.game;

/** What a player started a round with; each category gets its own top list in the profile */
public enum UsageCategory {
    KIT("kit", "Kits"),
    WEAPON("weapon", "Weapons"),
    ATTACHMENT("attachment", "Attachments"),
    EQUIPMENT("equipment", "Equipment"),
    ARMOR("armor", "Armor"),
    GAME_MODE("mode", "Game modes");

    /** Stored in the database, never change */
    public final String id;
    public final String display;

    UsageCategory(String id, String display) {
        this.id = id;
        this.display = display;
    }

    public static UsageCategory of(EquipmentType type) {
        if (type == EquipmentType.MAIN_WEAPON || type == EquipmentType.SECONDARY_WEAPON) return WEAPON;
        if (type == EquipmentType.KIT_GADGET || type.equipmentIndex() >= 0) return EQUIPMENT;
        if (type == EquipmentType.ARMOR) return ARMOR;
        throw new IllegalArgumentException("No usage category for " + type.name());
    }

    public static UsageCategory byId(String id) {
        for (UsageCategory category : values()) {
            if (category.id.equals(id)) return category;
        }
        return null;
    }
}
