package io.github.duckysmacky.guncore.server.kits;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.server.kits.data.Kit;
import io.github.duckysmacky.guncore.server.kits.data.KitArmor;
import io.github.duckysmacky.guncore.server.kits.data.KitItem;
import io.github.duckysmacky.guncore.server.kits.data.KitSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Moves kits between {@link Kit} definitions and player inventories */
public final class KitGiver {
    private KitGiver() {}

    /** Sets the kit's slots; with {@code kitsOverrideInventory} the whole inventory is cleared first */
    public static void give(Player player, Kit kit) {
        Inventory inventory = player.getInventory();
        if (Boolean.TRUE.equals(ConfigManager.instance().getModConfig().kitsOverrideInventory)) {
            inventory.clearContent();
        }

        kit.getInventory().forEach((key, item) -> {
            int index = KitSlot.toIndex(key);
            if (index != -1) set(inventory.items, index, item);
        });

        KitItem[] armor = kit.getArmor();
        for (int i = 0; i < armor.length; i++) set(inventory.armor, i, armor[i]);

        set(inventory.offhand, 0, kit.getOffhand());
    }

    /** Empties only the slots the kit defines */
    public static void clear(Player player, Kit kit) {
        Inventory inventory = player.getInventory();

        kit.getInventory().keySet().forEach(key -> {
            int index = KitSlot.toIndex(key);
            if (index != -1) inventory.items.set(index, ItemStack.EMPTY);
        });

        KitItem[] armor = kit.getArmor();
        for (int i = 0; i < armor.length; i++) {
            if (armor[i] != null) inventory.armor.set(i, ItemStack.EMPTY);
        }

        if (kit.getOffhand() != null) inventory.offhand.set(0, ItemStack.EMPTY);
    }

    /** Builds a kit from the player's non-empty slots */
    public static Kit capture(String id, Player player) {
        Inventory inventory = player.getInventory();

        // hotbar first, then storage bottom to top, so the file reads in key order
        Map<String, KitItem> items = new LinkedHashMap<>();
        for (int line = 0; line < KitSlot.LINES; line++) {
            for (int column = 1; column <= KitSlot.COLUMNS; column++) {
                String key = line + ":" + column;
                KitItem item = KitItem.fromStack(inventory.items.get(KitSlot.toIndex(key)));
                if (item != null) items.put(key, item);
            }
        }

        KitItem[] armor = new KitItem[inventory.armor.size()];
        for (int i = 0; i < armor.length; i++) armor[i] = KitItem.fromStack(inventory.armor.get(i));

        return new Kit(id, items, KitArmor.fromArray(armor), KitItem.fromStack(inventory.offhand.get(0)));
    }

    /** Unknown items are skipped, leaving the slot as is */
    private static void set(List<ItemStack> slots, int index, KitItem item) {
        if (item == null) return;

        ItemStack stack = item.toStack();
        if (!stack.isEmpty()) slots.set(index, stack);
    }
}
