package io.github.duckysmacky.guncore.server.game;

import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.catalog.entries.ArmorEntry;
import io.github.duckysmacky.guncore.common.config.catalog.entries.AttachmentEntry;
import io.github.duckysmacky.guncore.common.config.catalog.entries.EquippableEntry;
import io.github.duckysmacky.guncore.common.config.catalog.entries.KitEntry;
import io.github.duckysmacky.guncore.common.game.EquipmentMode;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.game.ServerSoundPlayer;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.kits.KitGiver;
import io.github.duckysmacky.guncore.server.kits.KitManager;
import io.github.duckysmacky.guncore.server.kits.data.Kit;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;

public final class EquipmentController {
    public static final String EQUIPPED_TAG = "GuncoreEquipped";

    private EquipmentController() {}

    public static boolean equipKit(ServerPlayer player, KitEntry kitEntry) {
        if (GameManager.instance().isRunning()) {
            deny(player, "Cannot change equipment while the round is active");
            return false;
        }
        if (GameManager.instance().getEquipmentMode() != EquipmentMode.KITS) {
            deny(player, "Not available in " + GameManager.instance().getEquipmentMode().display + " mode");
            return false;
        }

        Optional<Kit> kit = KitManager.instance().find(kitEntry.getKitId());
        if (kit.isEmpty()) {
            deny(player, "Kit '" + kitEntry.getKitId() + "' is not defined in kits.json");
            return false;
        }

        var playerEquipment = EquipmentManager.instance().getEquipment(player);
        KitEntry previousKit = playerEquipment.getKit();

        removeKitModeSelection(player, playerEquipment);
        clearKit(player, previousKit);

        KitGiver.give(player, kit.get());
        playerEquipment.setKit(kitEntry);

        giveKitModeSelection(player, playerEquipment);
        syncInventory(player);

        player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes(
            "&aKit selected:&r " + kitEntry.getRarity().color + kitEntry.getName()
        )));
        ServerSoundPlayer.playFor(player, SoundEvents.PLAYER_LEVELUP, 1f, 1f);
        return true;
    }

    public static void deselectKit(ServerPlayer player) {
        if (GameManager.instance().isRunning()) {
            deny(player, "Cannot change equipment while the round is active");
            return;
        }
        if (GameManager.instance().getEquipmentMode() != EquipmentMode.KITS) return;

        var playerEquipment = EquipmentManager.instance().getEquipment(player);
        if (playerEquipment.getKit() == null) {
            player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes("&7No kit selected")));
            return;
        }

        removeKitModeSelection(player, playerEquipment);
        clearKit(player, playerEquipment.getKit());
        playerEquipment.setKit(null);
        giveKitModeSelection(player, playerEquipment);
        syncInventory(player);
        player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes("&7Kit deselected")));
    }

    private static void clearKit(ServerPlayer player, KitEntry kitEntry) {
        if (kitEntry == null) return;
        Optional<Kit> contents = KitManager.instance().find(kitEntry.getKitId());
        if (contents.isPresent()) KitGiver.clear(player, contents.get());
        else player.getInventory().clearContent();
    }

    private static void removeKitModeSelection(ServerPlayer player, EquipmentManager.PlayerEquipment equipment) {
        for (EquipmentType type : new EquipmentType[]{EquipmentType.MAIN_WEAPON, EquipmentType.SECONDARY_WEAPON, EquipmentType.KIT_GADGET}) {
            EquippableEntry entry = equipment.getEquipment(type);
            if (entry != null) removeEquipment(player, type, entry);
        }
        equipment.getAttachments().forEach(a -> removeTagged(player, attachmentKey(a)));
    }

    private static void giveKitModeSelection(ServerPlayer player, EquipmentManager.PlayerEquipment equipment) {
        for (EquipmentType type : new EquipmentType[]{EquipmentType.MAIN_WEAPON, EquipmentType.SECONDARY_WEAPON, EquipmentType.KIT_GADGET}) {
            EquippableEntry entry = equipment.getEquipment(type);
            if (entry != null) giveEquipment(player, type, entry);
        }
        equipment.getAttachments().removeIf(a -> !giveAttachment(player, a));
    }

    public static void toggleAttachment(ServerPlayer player, AttachmentEntry attachment) {
        if (GameManager.instance().isRunning()) {
            deny(player, "Cannot change equipment while the round is active");
            return;
        }

        var equipment = EquipmentManager.instance().getEquipment(player);
        List<AttachmentEntry> selected = equipment.getAttachments();

        AttachmentEntry existing = selected.stream()
            .filter(a -> a.getName().equals(attachment.getName()))
            .findFirst()
            .orElse(null);

        if (existing != null) {
            removeTagged(player, attachmentKey(existing));
            selected.remove(existing);
            syncInventory(player);
            player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes(
                "&7Deselected attachment:&r " + attachment.getRarity().color + attachment.getName()
            )));
            ServerSoundPlayer.playFor(player, SoundEvents.UI_BUTTON_CLICK.get(), 1f, 1f);
            return;
        }

        int max = GameManager.instance().getMaxAttachments();
        if (selected.size() >= max) {
            deny(player, "You can select at most " + max + " attachments");
            return;
        }

        if (!giveAttachment(player, attachment)) {
            deny(player, "Not enough inventory space for that attachment");
            return;
        }

        selected.add(attachment);
        syncInventory(player);
        player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes(
            "&aAttachment selected:&r " + attachment.getRarity().color + attachment.getName()
        )));
        ServerSoundPlayer.playFor(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 1f, 1f);
    }

    public static void deselectAttachments(ServerPlayer player) {
        if (GameManager.instance().isRunning()) {
            deny(player, "Cannot change equipment while the round is active");
            return;
        }

        var equipment = EquipmentManager.instance().getEquipment(player);
        List<AttachmentEntry> selected = equipment.getAttachments();
        if (selected.isEmpty()) {
            player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes("&7No attachments selected")));
            return;
        }

        selected.forEach(a -> removeTagged(player, attachmentKey(a)));
        selected.clear();
        syncInventory(player);
        player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes("&7Attachments deselected")));
    }

    private static boolean giveAttachment(ServerPlayer player, AttachmentEntry attachment) {
        int slot = findFirstFreeSlot(player.getInventory());
        if (slot == -1) return false;

        ItemStack stack = attachment.getItemStack();
        stack.getOrCreateTag().putString(EQUIPPED_TAG, attachmentKey(attachment));
        player.getInventory().setItem(slot, stack);
        return true;
    }

    /** Scans main storage (9..35) before the hotbar (0..8) */
    private static int findFirstFreeSlot(Inventory inventory) {
        for (int i = 9; i < inventory.items.size(); i++) {
            if (inventory.getItem(i).isEmpty()) return i;
        }
        for (int i = 0; i < 9; i++) {
            if (inventory.getItem(i).isEmpty()) return i;
        }
        return -1;
    }

    private static String attachmentKey(AttachmentEntry attachment) {
        return "ATTACHMENT/" + attachment.getName();
    }

    private static void removeTagged(ServerPlayer player, String key) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack item = inventory.getItem(i);
            if (item.hasTag() && key.equals(item.getTag().getString(EQUIPPED_TAG))) {
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    private static void deny(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes("&c" + message)));
        ServerSoundPlayer.playFor(player, SoundEvents.VILLAGER_NO, 1f, 1f);
    }

    /** @return false if equipping is blocked (round in progress) */
    public static boolean equip(ServerPlayer player, EquipmentType type, EquippableEntry equipment) {
        if (GameManager.instance().isRunning()) {
            player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes(
                "&cCannot change equipment while the round is active"
            )));
            return false;
        }

        var playerEquipment = EquipmentManager.instance().getEquipment(player);

        EquippableEntry previous = playerEquipment.getEquipment(type);
        if (previous != null)
            removeEquipment(player, type, previous);

        giveEquipment(player, type, equipment);
        playerEquipment.setEquipment(type, equipment);

        syncInventory(player);
        return true;
    }

    private static void removeEquipment(ServerPlayer player, EquipmentType type, EquippableEntry equipment) {
        Inventory inventory = player.getInventory();

        if (type != EquipmentType.ARMOR) {
            for (int i = 0; i < inventory.items.size(); i++) {
                ItemStack item = inventory.getItem(i);

                if (ItemStack.matches(item, equipment.getItemStack()) ||
                    equipment.getAdditionalItemStacks().stream().anyMatch(it -> ItemStack.matches(item, it))
                ) {
                    inventory.setItem(i, ItemStack.EMPTY);
                }
            }
        } else if (equipment instanceof ArmorEntry) {
            inventory.armor.set(EquipmentType.ArmorType.BOOTS.slot, ItemStack.EMPTY);
            inventory.armor.set(EquipmentType.ArmorType.LEGGINGS.slot, ItemStack.EMPTY);
            inventory.armor.set(EquipmentType.ArmorType.CHESTPLATE.slot, ItemStack.EMPTY);
            inventory.armor.set(EquipmentType.ArmorType.HELMET.slot, ItemStack.EMPTY);

            //syncArmorSlots(player);
        }

        syncInventory(player);
    }

    private static void giveEquipment(ServerPlayer player, EquipmentType type, EquippableEntry equipment) {
        Inventory inventory = player.getInventory();

        if (type != EquipmentType.ARMOR) {
            inventory.setItem(type.slot, equipment.getItemStack());

            int extraSlot = type.slot + 9 * 3;
            var extraItems = equipment.getAdditionalItemStacks();
            for (int i = 0; i < extraItems.size() && i < 3; i++) {
                inventory.setItem(extraSlot, extraItems.get(i));
                extraSlot -= 9;
            }
        } else if (equipment instanceof ArmorEntry armor) {
            inventory.armor.set(EquipmentType.ArmorType.BOOTS.slot, armor.getBootsItemStack());
            inventory.armor.set(EquipmentType.ArmorType.LEGGINGS.slot, armor.getLeggingsItemStack());
            inventory.armor.set(EquipmentType.ArmorType.CHESTPLATE.slot, armor.getChestplateItemStack());
            inventory.armor.set(EquipmentType.ArmorType.HELMET.slot, armor.getHelmetItemStack());
        }

        syncInventory(player);
    }

    public static void syncInventory(ServerPlayer player) {
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();

        GuncoreMod.LOGGER.info("Synced player '{}' inventory", player.getScoreboardName());
    }
}