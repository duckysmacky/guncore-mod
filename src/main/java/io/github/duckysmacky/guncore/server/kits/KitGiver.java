package io.github.duckysmacky.guncore.server.kits;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.server.kits.data.Kit;
import io.github.duckysmacky.guncore.server.kits.data.KitArmor;
import io.github.duckysmacky.guncore.server.kits.data.KitItem;
import io.github.duckysmacky.guncore.server.kits.data.KitSlot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Moves kits between {@link Kit} definitions and player inventories */
public final class KitGiver {
    private KitGiver() {}

    /** Sets the kit's slots; with {@code kitsOverrideInventory} the whole inventory is cleared first */
    public static void give(EntityPlayer player, Kit kit) {
        InventoryPlayer inventory = player.inventory;
        if (ConfigManager.instance().getModConfig().kitsOverrideInventory) inventory.clear();

        kit.getInventory().forEach((key, item) -> {
            int index = KitSlot.toIndex(key);
            if (index != -1) set(inventory.mainInventory, index, item);
        });

        KitItem[] armor = kit.getArmor();
        for (int i = 0; i < armor.length; i++) set(inventory.armorInventory, i, armor[i]);

        set(inventory.offHandInventory, 0, kit.getOffhand());
    }

    /** Empties only the slots the kit defines */
    public static void clear(EntityPlayer player, Kit kit) {
        InventoryPlayer inventory = player.inventory;

        kit.getInventory().keySet().forEach(key -> {
            int index = KitSlot.toIndex(key);
            if (index != -1) inventory.mainInventory.set(index, ItemStack.EMPTY);
        });

        KitItem[] armor = kit.getArmor();
        for (int i = 0; i < armor.length; i++) {
            if (armor[i] != null) inventory.armorInventory.set(i, ItemStack.EMPTY);
        }

        if (kit.getOffhand() != null) inventory.offHandInventory.set(0, ItemStack.EMPTY);
    }

    /** Builds a kit from the player's non-empty slots */
    public static Kit capture(String id, EntityPlayer player) {
        InventoryPlayer inventory = player.inventory;

        // hotbar first, then storage bottom to top, so the file reads in key order
        Map<String, KitItem> items = new LinkedHashMap<>();
        for (int line = 0; line < KitSlot.LINES; line++) {
            for (int column = 1; column <= KitSlot.COLUMNS; column++) {
                String key = line + ":" + column;
                KitItem item = KitItem.fromStack(inventory.mainInventory.get(KitSlot.toIndex(key)));
                if (item != null) items.put(key, item);
            }
        }

        KitItem[] armor = new KitItem[inventory.armorInventory.size()];
        for (int i = 0; i < armor.length; i++) armor[i] = KitItem.fromStack(inventory.armorInventory.get(i));

        return new Kit(id, items, KitArmor.fromArray(armor), KitItem.fromStack(inventory.offHandInventory.get(0)));
    }

    /** Unknown items are skipped, leaving the slot as is */
    private static void set(List<ItemStack> slots, int index, KitItem item) {
        if (item == null) return;

        ItemStack stack = item.toStack();
        if (!stack.isEmpty()) slots.set(index, stack);
    }
}
