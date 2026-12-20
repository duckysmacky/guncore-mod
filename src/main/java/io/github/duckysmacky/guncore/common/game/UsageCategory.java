package io.github.duckysmacky.guncore.common.game;

import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;

/** What a player started a round with; each category gets its own top list in the profile */
public enum UsageCategory {
    KIT("kit", "Kits"),
    WEAPON("weapon", "Weapons"),
    ATTACHMENT("attachment", "Attachments"),
    LETHAL("lethal", "Lethals"),
    TACTICAL("tactical", "Tacticals"),
    GADGET("gadget", "Gadgets"),
    UTILITY("utility", "Utility"),
    CONSUMABLE("consumable", "Consumables"),
    PERK("perk", "Perks"),
    ARMOR("armor", "Armor"),
    GAME_MODE("mode", "Game modes");

    /** Stored in the database, never change */
    public final String id;
    public final String display;

    UsageCategory(String id, String display) {
        this.id = id;
        this.display = display;
    }

    /** Category of a weapon, kit gadget or armor slot; equipment slots are categorized by catalog */
    public static UsageCategory of(EquipmentType type) {
        if (type == EquipmentType.MAIN_WEAPON || type == EquipmentType.SECONDARY_WEAPON) return WEAPON;
        if (type == EquipmentType.KIT_GADGET) return GADGET;
        if (type == EquipmentType.ARMOR) return ARMOR;
        throw new IllegalArgumentException("No usage category for " + type.name());
    }

    public static UsageCategory of(CatalogType catalog) {
        return switch (catalog) {
            case LETHALS -> LETHAL;
            case TACTICALS -> TACTICAL;
            case GADGETS -> GADGET;
            case UTILITY -> UTILITY;
            case CONSUMABLES -> CONSUMABLE;
            case PERKS -> PERK;
            default -> throw new IllegalArgumentException("No usage category for " + catalog);
        };
    }

    public static UsageCategory byId(String id) {
        for (UsageCategory category : values()) {
            if (category.id.equals(id)) return category;
        }
        return null;
    }
}
