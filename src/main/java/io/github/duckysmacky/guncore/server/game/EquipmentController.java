package io.github.duckysmacky.guncore.server.game;

import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.BuildSlot;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.ModConfig;
import io.github.duckysmacky.guncore.common.config.SameItemDetection;
import io.github.duckysmacky.guncore.common.config.Settings;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogEntry;
import io.github.duckysmacky.guncore.common.config.catalog.EquippableEntry;
import io.github.duckysmacky.guncore.common.config.catalog.Rarity;
import io.github.duckysmacky.guncore.common.config.catalog.armor.ArmorEntry;
import io.github.duckysmacky.guncore.common.config.catalog.attachments.AttachmentEntry;
import io.github.duckysmacky.guncore.common.config.catalog.guns.GunEntry;
import io.github.duckysmacky.guncore.common.config.catalog.items.ItemEntry;
import io.github.duckysmacky.guncore.common.config.catalog.kits.KitEntry;
import io.github.duckysmacky.guncore.common.game.EquipmentMode;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.game.LoadoutSystem;
import io.github.duckysmacky.guncore.common.game.ServerSoundPlayer;
import io.github.duckysmacky.guncore.common.network.PacketHandler;
import io.github.duckysmacky.guncore.common.network.packets.SyncSelectionPacket;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.kits.KitGiver;
import io.github.duckysmacky.guncore.server.kits.KitManager;
import io.github.duckysmacky.guncore.server.kits.data.Kit;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.TextComponentString;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class EquipmentController {
    public static final String EQUIPPED_TAG = "guncoreEquipped";
    /** Which pick a stack belongs to, so removing a pick doesn't touch other stacks of the same item */
    private static final String KEY_TAG = "guncoreKey";
    private static final String ATTACHMENT_KEY = "attachment";
    private static final String ITEMS_KEY = "items";

    private EquipmentController() {}

    /** Equipment is frozen while a round is running (allowed when paused or not started) */
    private static boolean isLocked(EntityPlayerMP player) {
        if (!GameManager.instance().isRunning()) return false;

        deny(player, "Cannot change equipment while the round is active");
        return true;
    }

    private static boolean isWrongMode(EntityPlayerMP player, EquipmentMode required) {
        if (GameManager.instance().getEquipmentMode() == required) return false;

        deny(player, "This is not available in the current equipment mode");
        return true;
    }

    /** Marks a stack as handed out by the equipment menu (kit contents are not marked) */
    private static ItemStack tag(ItemStack stack, String key) {
        if (stack.isEmpty()) return stack;

        NBTTagCompound nbt = stack.getTagCompound();
        if (nbt == null) nbt = new NBTTagCompound();
        nbt.setBoolean(EQUIPPED_TAG, true);
        nbt.setString(KEY_TAG, key);
        stack.setTagCompound(nbt);
        return stack;
    }

    private static String keyOf(EquipmentType type, CatalogEntry entry) {
        return type.name() + "/" + entry.getName();
    }

    private static String keyOf(EquipmentType type, EquipmentManager.Pick pick) {
        return type.name() + "/" + pick.id();
    }

    private static String keyOf(AttachmentEntry attachment) {
        return ATTACHMENT_KEY + "/" + attachment.getName();
    }

    /** Removes every main inventory stack handed out for the pick with the given key */
    private static void remove(EntityPlayerMP player, String key) {
        remove(player.inventory.mainInventory, key);
    }

    private static void remove(List<ItemStack> inventory, String key) {
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.get(i);
            if (stack.hasTagCompound() && key.equals(stack.getTagCompound().getString(KEY_TAG)))
                inventory.set(i, ItemStack.EMPTY);
        }
    }

    public static boolean isEquipped(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound().getBoolean(EQUIPPED_TAG);
    }

    /**
     * Rejects picks the rarity rules don't allow
     *
     * @param slot slot the pick replaces, null for a kit (replaces the previous kit)
     */
    private static boolean isDenied(EntityPlayerMP player, EquipmentType slot, Rarity rarity) {
        EquipmentManager.PlayerEquipment equipment = EquipmentManager.instance().getEquipment(player);

        Rarity replaced;
        if (slot != null) {
            EquippableEntry entry = equipment.get(slot);
            replaced = entry != null ? entry.getRarity() : null;
        } else {
            replaced = equipment.getKit() != null ? equipment.getKit().getRarity() : null;
        }
        return exceedsLimits(player, replaced, rarity);
    }

    /**
     * Rejects picks of disabled mythics and picks over the rarity score limit
     *
     * @param replaced rarity of the selected entry the pick replaces, null if it replaces nothing
     */
    private static boolean exceedsLimits(EntityPlayerMP player, Rarity replaced, Rarity rarity) {
        GameManager game = GameManager.instance();

        if (rarity == Rarity.MYTHIC && !game.isMythicsEnabled()) {
            deny(player, "Mythic items are disabled");
            return true;
        }

        if (game.getLoadoutSystem() != LoadoutSystem.RARITY_SCORE) return false;

        Settings.RarityPreset preset = game.getRarityPreset();
        EquipmentManager.PlayerEquipment equipment = EquipmentManager.instance().getEquipment(player);

        int rest = equipment.rarityScore(preset::scoreOf) - (replaced != null ? preset.scoreOf(replaced) : 0);

        int total = rest + preset.scoreOf(rarity);
        int max = preset.maxFor(game.getEquipmentMode());
        if (total <= max) return false;

        deny(player, String.format("Over the rarity score limit: %d/%d", total, max));
        return true;
    }

    /** Sends the player's selection, which the menus show as the current rarity score and highlighted entries */
    public static void syncSelection(EntityPlayerMP player) {
        PacketHandler.instance().sendTo(new SyncSelectionPacket(EquipmentManager.instance().getEquipment(player)), player);
    }

    private static void reportRarityScore(EntityPlayerMP player) {
        syncSelection(player);

        GameManager game = GameManager.instance();
        if (game.getLoadoutSystem() != LoadoutSystem.RARITY_SCORE) return;

        Settings.RarityPreset preset = game.getRarityPreset();
        int score = EquipmentManager.instance().getEquipment(player).rarityScore(preset::scoreOf);
        send(player, String.format("&7Loadout rarity score: &f%d&7/&f%d", score, preset.maxFor(game.getEquipmentMode())));
    }

    /** The slot name as a tag in front of a message, so it stands apart from the item names */
    private static String slotTag(EquipmentType type) {
        return "&6[" + GameManager.instance().slotName(type) + "] ";
    }

    private static void send(EntityPlayerMP player, String message) {
        player.sendMessage(new TextComponentString(TextUtils.translateColorCodes(message)));
    }

    /** Tells every other player what the player selected, if announcements are enabled */
    private static void announce(EntityPlayerMP player, String label, String name) {
        broadcast(player, String.format("&f%s &7selected %s: &f%s", player.getName(), label, name));
    }

    /** Like {@link #announce}, but with the slot tag in front like the player's own message */
    private static void announceSlot(EntityPlayerMP player, EquipmentType type, String name) {
        broadcast(player, String.format("%s&f%s &7selected &f%s", slotTag(type), player.getName(), name));
    }

    private static void broadcast(EntityPlayerMP player, String text) {
        if (!GameManager.instance().isAnnounceEquipment() || player.getServer() == null) return;

        TextComponentString message = new TextComponentString(TextUtils.translateColorCodes(text));
        player.getServer().getPlayerList().getPlayers().stream()
            .filter(other -> other != player)
            .forEach(other -> other.sendMessage(message));
    }

    private static void confirm(EntityPlayerMP player, String message, SoundEvent sound) {
        send(player, "&a" + message);
        ServerSoundPlayer.playFor(player, sound, 1f, 1f);
    }

    private static void deny(EntityPlayerMP player, String message) {
        send(player, "&c" + message);
        ServerSoundPlayer.playFor(player, SoundEvents.ENTITY_VILLAGER_NO, 1f, 1f);
    }

    // Weapons (both modes)

    public static void equipGun(EntityPlayerMP player, GunEntry gun, boolean secondary) {
        EquipmentType type = secondary ? EquipmentType.SECONDARY_WEAPON : EquipmentType.MAIN_WEAPON;
        if (isLocked(player) || isDenied(player, type, gun.getRarity())) return;

        giveGun(player, type, gun);
        syncInventory(player);
        confirm(player, slotTag(type) + "&aSelected &f" + gun.getName(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP);
        announceSlot(player, type, gun.getName());
        reportRarityScore(player);
    }

    private static void giveGun(EntityPlayerMP player, EquipmentType type, GunEntry gun) {
        EquipmentManager.PlayerEquipment equipment = EquipmentManager.instance().getEquipment(player);

        GunEntry previous = equipment.get(type);
        if (previous != null) remove(player, keyOf(type, previous));

        setSlot(player, type.slot, tag(gun.getGunItemStack(), keyOf(type, gun)));
        setSlot(player, type.slot + 9 * 3, tag(gun.getAmmoItemStack(), keyOf(type, gun))); // above that slot
        equipment.set(type, gun);
    }

    // Items (kit-based gadget and build-a-class item slots)

    public static void equipGadget(EntityPlayerMP player, ItemEntry gadget) {
        if (isLocked(player) || isWrongMode(player, EquipmentMode.KITS) || isDenied(player, EquipmentType.KIT_GADGET, gadget.getRarity())) return;

        giveItem(player, EquipmentType.KIT_GADGET, gadget);
        syncInventory(player);
        confirm(player, slotTag(EquipmentType.KIT_GADGET) + "&aSelected &f" + gadget.getName(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP);
        announceSlot(player, EquipmentType.KIT_GADGET, gadget.getName());
        reportRarityScore(player);
    }

    /** Armor replaces the selected set, equipment slot items are toggled */
    public static void equipBuildItem(EntityPlayerMP player, EquipmentType type, String catalog, CatalogEntry entry) {
        if (isLocked(player) || isWrongMode(player, EquipmentMode.BUILDER)) return;

        if (type.equipmentIndex() >= 0) {
            togglePick(player, type, new EquipmentManager.Pick(catalog, (ItemEntry) entry));
            return;
        }

        if (isDenied(player, type, ((EquippableEntry) entry).getRarity())) return;

        giveArmor(player, (ArmorEntry) entry);
        syncInventory(player);
        confirm(player, slotTag(type) + "&aSelected &f" + entry.getName(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP);
        announceSlot(player, type, entry.getName());
        reportRarityScore(player);
    }

    /**
     * Selects the item in the equipment slot, or deselects it if it is already selected. A full slot with a max of 1
     * gets its item replaced, a full slot with a higher max rejects the pick
     */
    private static void togglePick(EntityPlayerMP player, EquipmentType type, EquipmentManager.Pick pick) {
        List<EquipmentManager.Pick> picks = EquipmentManager.instance().getEquipment(player).getPicks(type);
        String tag = slotTag(type);
        int max = GameManager.instance().slotMax(type);
        ItemEntry item = pick.item;

        Optional<EquipmentManager.Pick> selected = picks.stream().filter(p -> p.id().equals(pick.id())).findFirst();

        List<EquipmentManager.Pick> updated = new ArrayList<>(picks);
        if (selected.isPresent()) {
            updated.remove(selected.get());
            if (!layoutPicks(player, type, picks, updated)) remove(player, keyOf(type, selected.get()));
            send(player, String.format("%s&7Deselected &f%s%s", tag, item.getName(), countOf(updated, max)));
        } else {
            EquipmentManager.Pick replaced = null;
            if (picks.size() >= max) {
                if (max > 1) {
                    deny(player, tag + "&cYou can select up to " + max + " items");
                    return;
                }
                replaced = picks.get(0);
            }

            if (isDuplicateInSlot(player, type, picks, replaced, pick)) return;
            if (isDuplicate(player, type, pick)) return;
            if (exceedsLimits(player, replaced != null ? replaced.item.getRarity() : null, item.getRarity())) return;

            if (replaced != null) updated.remove(replaced);
            updated.add(pick);
            if (!layoutPicks(player, type, picks, updated)) {
                deny(player, tag + "&cNot enough inventory space");
                return;
            }
            confirm(player, String.format("%s&aSelected &f%s%s", tag, item.getName(), countOf(updated, max)), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP);
            announceSlot(player, type, item.getName());
        }

        picks.clear();
        picks.addAll(updated);
        syncInventory(player);
        reportRarityScore(player);
    }

    private static String countOf(List<EquipmentManager.Pick> picks, int max) {
        return max > 1 ? String.format(" &7(%d/%d)", picks.size(), max) : "";
    }

    /** Rejects a matching item already selected in the same slot (e.g. from another catalog in a multi-catalog slot) */
    private static boolean isDuplicateInSlot(
        EntityPlayerMP player,
        EquipmentType type,
        List<EquipmentManager.Pick> picks,
        EquipmentManager.Pick replaced,
        EquipmentManager.Pick pick
    ) {
        ModConfig modConfig = ConfigManager.instance().getModConfig();
        if (modConfig.allowSameItemsInSlot) return false;

        SameItemDetection detection = modConfig.sameItemDetection;
        boolean exists = picks.stream()
            .filter(p -> p != replaced)
            .anyMatch(p -> detection.matches(p.catalog, p.item, pick.catalog, pick.item));
        if (!exists) return false;

        deny(player, slotTag(type) + "&cAlready selected in this slot");
        return true;
    }

    /** Rejects an item already selected in another equipment slot, unless the same equipment is allowed */
    private static boolean isDuplicate(EntityPlayerMP player, EquipmentType type, EquipmentManager.Pick pick) {
        if (GameManager.instance().isAllowSameEquipment()) return false;

        SameItemDetection detection = ConfigManager.instance().getModConfig().sameItemDetection;
        Optional<EquipmentType> other = EquipmentManager.instance().getEquipment(player).getAllPicks().entrySet().stream()
            .filter(picks -> !type.equals(picks.getKey()))
            .filter(picks -> picks.getValue().stream().anyMatch(p -> detection.matches(p.catalog, p.item, pick.catalog, pick.item)))
            .map(Map.Entry::getKey)
            .findFirst();
        if (!other.isPresent()) return false;

        deny(player, "Already selected in " + slotTag(other.get()).trim());
        return true;
    }

    private static void giveItem(EntityPlayerMP player, EquipmentType type, ItemEntry item) {
        EquipmentManager.PlayerEquipment equipment = EquipmentManager.instance().getEquipment(player);

        ItemEntry previous = equipment.get(type);
        if (previous != null) remove(player, keyOf(type, previous));

        placeInColumn(player, type.slot, stacksOf(item, keyOf(type, item)));
        equipment.set(type, item);
    }

    /** The item and its additional items, tagged with the key */
    private static List<ItemStack> stacksOf(ItemEntry item, String key) {
        List<ItemStack> stacks = new ArrayList<>();
        stacks.add(tag(item.getItemStack(), key));
        item.getAdditionalItemStacks().forEach(extra -> stacks.add(tag(extra, key)));
        return stacks;
    }

    private static boolean layoutPicks(EntityPlayerMP player, EquipmentType type, List<EquipmentManager.Pick> oldPicks, List<EquipmentManager.Pick> picks) {
        List<ItemStack> inventory = new ArrayList<>(player.inventory.mainInventory);
        oldPicks.forEach(pick -> remove(inventory, keyOf(type, pick)));

        List<ItemStack> stacks = new ArrayList<>();
        picks.forEach(pick -> stacks.addAll(stacksOf(pick.item, keyOf(type, pick))));
        return giveBuildStacks(player, type, inventory, stacks);
    }

    private static boolean giveBuildStacks(EntityPlayerMP player, EquipmentType type, List<ItemStack> inventory, List<ItemStack> stacks) {
        if (!placeBuildStacks(type, GameManager.instance().getBuildLayout().size(), inventory, stacks)) return false;

        for (int i = 0; i < inventory.size(); i++)
            player.inventory.mainInventory.set(i, inventory.get(i));
        return true;
    }

    /** Places the changed slot and refits later slots in its column using their existing stacks. */
    static boolean placeBuildStacks(EquipmentType type, int presetSize, List<ItemStack> inventory, List<ItemStack> stacks) {
        int index = type.equipmentIndex();
        int columnWidth = EquipmentType.EQUIPMENT_PER_ROW;
        int column = index % columnWidth;
        int next = index;
        Map<Integer, List<ItemStack>> grants = new LinkedHashMap<>();
        grants.put(index, stacks);

        if (type.slot >= 0) {
            List<String> earlier = new ArrayList<>();
            for (int i = column; i < index; i += columnWidth)
                earlier.add(EquipmentType.equipment(i).name());

            for (int i = column, slot; (slot = EquipmentType.preferredInventorySlot(i)) >= 0; i += columnWidth) {
                if (earlier.contains(buildSlotName(inventory.get(slot)))) next = Math.max(next, i + columnWidth);
            }

            for (int i = index + columnWidth; i < presetSize && EquipmentType.preferredInventorySlot(i) >= 0; i += columnWidth)
                grants.put(i, takeBuildStacks(inventory, EquipmentType.equipment(i)));
        }

        List<ItemStack> displaced = new ArrayList<>();
        for (Map.Entry<Integer, List<ItemStack>> grant : grants.entrySet()) {
            int start = grant.getKey();
            next = Math.max(next, start);
            for (ItemStack stack : grant.getValue()) {
                if (stack.isEmpty()) continue;

                int target = EquipmentType.preferredInventorySlot(next);
                if (target >= 0 && next == start) {
                    ItemStack previous = inventory.get(target);
                    if (!previous.isEmpty()) displaced.add(previous);
                } else {
                    while (target >= 0 && !inventory.get(target).isEmpty()) {
                        next += columnWidth;
                        target = EquipmentType.preferredInventorySlot(next);
                    }
                }

                if (target >= 0) next += columnWidth;
                else target = firstFreeSlot(inventory);
                if (target < 0) return false;
                inventory.set(target, stack);
            }
        }

        for (ItemStack stack : displaced) {
            int target = firstFreeSlot(inventory);
            if (target < 0) return false;
            inventory.set(target, stack);
        }
        return true;
    }

    private static String buildSlotName(ItemStack stack) {
        if (!stack.hasTagCompound()) return "";
        String key = stack.getTagCompound().getString(KEY_TAG);
        if (key.startsWith(ITEMS_KEY + "/")) return key.substring(ITEMS_KEY.length() + 1);

        int slash = key.indexOf('/');
        return slash < 0 ? "" : key.substring(0, slash);
    }

    private static List<ItemStack> takeBuildStacks(List<ItemStack> inventory, EquipmentType type) {
        List<ItemStack> stacks = new ArrayList<>();
        String slotName = type.name();
        // Column stacks precede stacks already placed in the overflow area.
        for (int i = type.equipmentIndex(), slot; (slot = EquipmentType.preferredInventorySlot(i)) >= 0; i += EquipmentType.EQUIPMENT_PER_ROW)
            takeBuildStack(inventory, slot, slotName, stacks);
        for (int i = 0; i < inventory.size(); i++)
            takeBuildStack(inventory, storageFirst(i, inventory.size()), slotName, stacks);
        return stacks;
    }

    private static void takeBuildStack(List<ItemStack> inventory, int slot, String slotName, List<ItemStack> stacks) {
        ItemStack stack = inventory.get(slot);
        if (slotName.equals(buildSlotName(stack))) stacks.add(inventory.set(slot, ItemStack.EMPTY));
    }

    /**
     * Puts the stacks into the hotbar slot and then up the column above it (bottom storage row first), the ones that
     * don't fit into the column go into free slots
     */
    private static void placeInColumn(EntityPlayerMP player, int hotbarSlot, List<ItemStack> stacks) {
        int[] column = {hotbarSlot, hotbarSlot + 27, hotbarSlot + 18, hotbarSlot + 9};
        for (int i = 0; i < stacks.size(); i++) {
            if (i < column.length) setSlot(player, column[i], stacks.get(i));
            else giveFree(player, stacks.get(i));
        }
    }

    /** Puts the stack into the first free slot, or drops it if the inventory is full */
    private static void giveFree(EntityPlayerMP player, ItemStack stack) {
        int free = firstFreeSlot(player.inventory.mainInventory);
        if (free >= 0) player.inventory.mainInventory.set(free, stack);
        else player.entityDropItem(stack, 0.5f);
    }

    /**
     * Puts the stack into a fixed slot; whatever was there moves to a free slot, or is dropped if the inventory is full
     * (without a toss event, which would put equipped items back into the inventory)
     */
    private static void setSlot(EntityPlayerMP player, int slot, ItemStack stack) {
        NonNullList<ItemStack> inventory = player.inventory.mainInventory;
        ItemStack previous = inventory.get(slot);
        inventory.set(slot, stack);
        if (!previous.isEmpty()) giveFree(player, previous);
    }

    /** First empty main inventory slot, storage before hotbar. */
    private static int firstFreeSlot(List<ItemStack> inventory) {
        for (int i = 0; i < inventory.size(); i++) {
            int slot = storageFirst(i, inventory.size());
            if (inventory.get(slot).isEmpty()) return slot;
        }
        return -1;
    }

    private static int storageFirst(int index, int size) {
        return (index + 9) % size;
    }

    // Attachments (both modes)

    /** Selects the attachment, or deselects it if it is already selected */
    public static void toggleAttachment(EntityPlayerMP player, AttachmentEntry attachment) {
        if (isLocked(player)) return;

        List<AttachmentEntry> attachments = EquipmentManager.instance().getEquipment(player).getAttachments();

        // by name, a config reload replaces the catalog instances
        Optional<AttachmentEntry> selected = attachments.stream()
            .filter(a -> a.getName().equals(attachment.getName()))
            .findFirst();

        if (selected.isPresent()) {
            attachments.remove(selected.get());
            remove(player, keyOf(selected.get()));
            send(player, String.format("&7Deselected attachment: &f%s &7(%d/%d)", attachment.getName(), attachments.size(), GameManager.instance().getMaxAttachments()));
        } else {
            int max = GameManager.instance().getMaxAttachments();
            if (attachments.size() >= max) {
                deny(player, "You can select up to " + max + " attachments");
                return;
            }
            if (exceedsLimits(player, null, attachment.getRarity())) return;
            if (!giveAttachment(player, attachment)) {
                deny(player, "No free inventory slot for the attachment");
                return;
            }

            attachments.add(attachment);
            confirm(player, String.format("Selected attachment: &f%s &7(%d/%d)", attachment.getName(), attachments.size(), max), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP);
            announce(player, "attachment", attachment.getName());
        }

        syncInventory(player);
        reportRarityScore(player);
    }

    public static void deselectAttachments(EntityPlayerMP player) {
        if (isLocked(player)) return;

        List<AttachmentEntry> attachments = EquipmentManager.instance().getEquipment(player).getAttachments();
        if (attachments.isEmpty()) {
            send(player, "&7No attachments selected");
            return;
        }

        attachments.forEach(attachment -> remove(player, keyOf(attachment)));
        attachments.clear();
        syncInventory(player);
        send(player, "&7Attachments deselected");
        reportRarityScore(player);
    }

    /** Puts the attachment into the first free slot, storage before hotbar; returns false if the inventory is full */
    private static boolean giveAttachment(EntityPlayerMP player, AttachmentEntry attachment) {
        int free = firstFreeSlot(player.inventory.mainInventory);
        if (free < 0) return false;

        player.inventory.mainInventory.set(free, tag(attachment.getItemStack(), keyOf(attachment)));
        return true;
    }

    // Armor (build-a-class)

    private static void giveArmor(EntityPlayerMP player, ArmorEntry armor) {
        NonNullList<ItemStack> armorInventory = player.inventory.armorInventory;
        List<ItemStack> pieces = armor.getArmorStacks();

        for (int i = 0; i < armorInventory.size(); i++)
            armorInventory.set(i, i < pieces.size() ? tag(pieces.get(i), keyOf(EquipmentType.ARMOR, armor)) : ItemStack.EMPTY);

        EquipmentManager.instance().getEquipment(player).set(EquipmentType.ARMOR, armor);
    }

    // Kits

    public static void equipKit(EntityPlayerMP player, KitEntry kit) {
        if (isLocked(player) || isWrongMode(player, EquipmentMode.KITS) || isDenied(player, null, kit.getRarity())) return;

        Optional<Kit> contents = KitManager.instance().find(kit.getKitId());
        if (!contents.isPresent()) {
            GuncoreMod.LOGGER.error("Kit '{}' of catalog entry '{}' is not defined in kits.json", kit.getKitId(), kit.getName());
            deny(player, "Kit '" + kit.getKitId() + "' does not exist");
            return;
        }

        // the selection is given back on top of the kit, the previous kit's slots are emptied first
        EquipmentManager.PlayerEquipment equipment = EquipmentManager.instance().getEquipment(player);
        removeSelection(player);
        clearKit(player, equipment.getKit());
        KitGiver.give(player, contents.get());
        equipment.setKit(kit);
        giveSelection(player);
        syncInventory(player);
        confirm(player, "Selected kit: &f" + kit.getName(), SoundEvents.ENTITY_PLAYER_LEVELUP);
        announce(player, "kit", kit.getName());
        reportRarityScore(player);
    }

    /** Gives the items of an "items" slot, replacing the ones it gave before */
    public static void giveSlotItems(EntityPlayerMP player, EquipmentType type) {
        if (isLocked(player) || isWrongMode(player, EquipmentMode.BUILDER)) return;

        int index = type.equipmentIndex();
        List<BuildSlot> layout = GameManager.instance().getBuildLayout();
        if (index < 0 || index >= layout.size() || layout.get(index).kind != BuildSlot.Kind.ITEMS) return;

        String key = ITEMS_KEY + "/" + type.name();
        List<ItemStack> inventory = new ArrayList<>(player.inventory.mainInventory);
        remove(inventory, key);

        List<ItemStack> stacks = new ArrayList<>();
        layout.get(index).items.forEach(item -> stacks.add(tag(item.getItemStack(), key)));
        if (!giveBuildStacks(player, type, inventory, stacks)) {
            deny(player, slotTag(type) + "&cNot enough inventory space");
            return;
        }

        syncInventory(player);
        confirm(player, slotTag(type) + "&aItems given", SoundEvents.ENTITY_PLAYER_LEVELUP);
    }

    // Deselecting

    /** Removes everything selected for {@code type} from the inventory and the selection */
    public static void deselect(EntityPlayerMP player, EquipmentType type) {
        if (isLocked(player)) return;

        EquipmentManager.PlayerEquipment equipment = EquipmentManager.instance().getEquipment(player);
        if (type.equipmentIndex() >= 0) {
            if (isWrongMode(player, EquipmentMode.BUILDER) || type.equipmentIndex() >= GameManager.instance().getBuildLayout().size()) return;
            deselectPicks(player, type, equipment.getAllPicks().getOrDefault(type, Collections.emptyList()));
            return;
        }

        CatalogEntry entry = equipment.get(type);
        if (entry == null) {
            send(player, slotTag(type) + "&7Nothing selected");
            return;
        }

        removeEntry(player, type, entry);
        equipment.getAll().remove(type);
        syncInventory(player);
        send(player, slotTag(type) + "&7Deselected &f" + entry.getName());
        reportRarityScore(player);
    }

    private static void deselectPicks(EntityPlayerMP player, EquipmentType type, List<EquipmentManager.Pick> picks) {
        String tag = slotTag(type);
        if (picks.isEmpty()) {
            send(player, tag + "&7Nothing selected");
            return;
        }

        if (!layoutPicks(player, type, picks, Collections.emptyList()))
            picks.forEach(pick -> remove(player, keyOf(type, pick)));
        picks.clear();
        syncInventory(player);
        send(player, tag + "&7Deselected everything");
        reportRarityScore(player);
    }

    /** Empties the kit's slots and gives back the selected weapons, gadget and attachments */
    public static void deselectKit(EntityPlayerMP player) {
        if (isLocked(player) || isWrongMode(player, EquipmentMode.KITS)) return;

        EquipmentManager.PlayerEquipment equipment = EquipmentManager.instance().getEquipment(player);
        if (equipment.getKit() == null) {
            send(player, "&7No kit selected");
            return;
        }

        removeSelection(player);
        clearKit(player, equipment.getKit());
        equipment.setKit(null);
        giveSelection(player);
        syncInventory(player);
        send(player, "&7Kit deselected");
        reportRarityScore(player);
    }

    /** Empties the kit's slots, or the whole inventory if the kit is no longer defined */
    private static void clearKit(EntityPlayerMP player, KitEntry kit) {
        if (kit == null) return;

        Optional<Kit> contents = KitManager.instance().find(kit.getKitId());
        if (contents.isPresent()) KitGiver.clear(player, contents.get());
        else player.inventory.clear();
    }

    // Whole selection (build-a-class)

    /** Gives back everything that is selected, removing the old copies from the inventory first */
    public static void restoreSelection(EntityPlayerMP player) {
        if (isLocked(player) || isWrongMode(player, EquipmentMode.BUILDER)) return;

        removeSelection(player);
        boolean restored = giveSelection(player);
        syncInventory(player);
        if (restored) confirm(player, "Selection restored", SoundEvents.ENTITY_PLAYER_LEVELUP);
        else deny(player, "Not enough inventory space to restore all selected equipment");
    }

    /** Removes everything that is selected from the inventory and forgets the selection */
    public static void resetSelection(EntityPlayerMP player) {
        if (isLocked(player) || isWrongMode(player, EquipmentMode.BUILDER)) return;

        removeSelection(player);
        EquipmentManager.instance().getEquipment(player).clear();
        syncInventory(player);
        send(player, "&7Selection reset");
        ServerSoundPlayer.playFor(player, SoundEvents.BLOCK_ANVIL_PLACE, 1f, 1f);
        reportRarityScore(player);
    }

    /** Gives back selected entries and reports whether all of them fit. */
    private static boolean giveSelection(EntityPlayerMP player) {
        EquipmentManager.PlayerEquipment equipment = EquipmentManager.instance().getEquipment(player);
        for (Map.Entry<EquipmentType, CatalogEntry> selected : new ArrayList<>(equipment.getAll().entrySet())) {
            EquipmentType type = selected.getKey();
            CatalogEntry entry = selected.getValue();
            equipment.getAll().remove(type); // so the give methods don't remove the previous copy

            if (entry instanceof GunEntry) giveGun(player, type, (GunEntry) entry);
            else if (entry instanceof ArmorEntry) giveArmor(player, (ArmorEntry) entry);
            else giveItem(player, type, (ItemEntry) entry);
        }

        boolean allFit = true;
        for (Map.Entry<EquipmentType, List<EquipmentManager.Pick>> selected : equipment.getAllPicks().entrySet()) {
            List<EquipmentManager.Pick> picks = selected.getValue();
            if (!layoutPicks(player, selected.getKey(), picks, picks)) allFit = false;
        }

        // Give attachments after the slots so the slots get first choice of space.
        boolean attachmentsRemoved = equipment.getAttachments().removeIf(attachment -> !giveAttachment(player, attachment));
        return allFit && !attachmentsRemoved;
    }

    private static void removeSelection(EntityPlayerMP player) {
        EquipmentManager.PlayerEquipment equipment = EquipmentManager.instance().getEquipment(player);
        equipment.getAll().forEach((type, entry) -> removeEntry(player, type, entry));
        equipment.getAllPicks().forEach((type, picks) -> picks.forEach(pick -> remove(player, keyOf(type, pick))));
        equipment.getAttachments().forEach(attachment -> remove(player, keyOf(attachment)));
    }

    private static void removeEntry(EntityPlayerMP player, EquipmentType type, CatalogEntry entry) {
        if (entry instanceof ArmorEntry) player.inventory.armorInventory.clear();
        else remove(player, keyOf(type, entry));
    }

    public static void syncInventory(EntityPlayerMP player) {
        player.inventory.markDirty();
        player.inventoryContainer.detectAndSendChanges();
        player.sendContainerToPlayer(player.inventoryContainer);

        GuncoreMod.LOGGER.info("SYNCING PLAYER INVENTORY");
    }
}
