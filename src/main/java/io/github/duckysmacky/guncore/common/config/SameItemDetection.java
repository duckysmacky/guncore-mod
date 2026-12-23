package io.github.duckysmacky.guncore.common.config;

import com.google.gson.annotations.SerializedName;
import io.github.duckysmacky.guncore.common.config.catalog.items.ItemEntry;
import io.github.duckysmacky.guncore.server.game.EquipmentManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** How two equipment catalog entries are compared when checking whether they represent the same item */
public enum SameItemDetection {
    @SerializedName("item")
    ITEM,
    @SerializedName("name")
    NAME,
    @SerializedName("exact")
    EXACT,
    @SerializedName("catalog")
    CATALOG;

    /** Value key representing an equipment entry under this detection mode */
    public Object keyOf(String catalog, ItemEntry item) {
        switch (this) {
            case ITEM:
                return Arrays.asList(
                    normalizeId(item.getItemId()),
                    item.getDamage(),
                    normalizeNbt(item.getNbtData())
                );
            case NAME:
                return item.getName().trim().toLowerCase(Locale.ROOT);
            case EXACT:
                return Arrays.asList(
                    item.getName(),
                    item.getRarity(),
                    normalizeId(item.getItemId()),
                    Math.max(item.getItemAmount(), 1),
                    item.getDamage(),
                    normalizeNbt(item.getNbtData()),
                    additionalKeys(item)
                );
            case CATALOG:
            default:
                return EquipmentManager.Pick.idOf(catalog, item.getName());
        }
    }

    public boolean matches(String catalogA, ItemEntry itemA, String catalogB, ItemEntry itemB) {
        return keyOf(catalogA, itemA).equals(keyOf(catalogB, itemB));
    }

    private static List<Object> additionalKeys(ItemEntry item) {
        List<Object> keys = new ArrayList<>();
        for (ItemEntry.AdditionalItem extra : item.getAdditionalItems()) {
            keys.add(Arrays.asList(
                normalizeId(extra.getId()),
                Math.max(extra.getAmount(), 1),
                extra.getDamage(),
                normalizeNbt(extra.getNbtData())
            ));
        }
        return keys;
    }

    private static String normalizeId(String id) {
        return id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizeNbt(String nbt) {
        return nbt == null || nbt.trim().isEmpty() ? "" : nbt.trim();
    }
}
