package io.github.duckysmacky.guncore.client.gui.menu.pages;

import io.github.duckysmacky.guncore.client.gui.menu.entries.RarityScoreEntry;
import io.github.duckysmacky.guncore.client.gui.menu.BaseMenu;
import io.github.duckysmacky.guncore.client.gui.menu.StaticMenu;
import io.github.duckysmacky.guncore.client.gui.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.client.gui.menu.entries.SubpageEntry;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.network.PacketHandler;
import io.github.duckysmacky.guncore.common.network.packets.EquipmentActionPacket;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import java.util.Collections;

/** Main build-a-class menu. */
public class BuildEquipmentMenuPage extends StaticMenu {
    private static final int WEAPON_ROW = 3;

    public BuildEquipmentMenuPage(BaseMenu parent) {
        super("Build a class", parent, 5, 9);

        addEntry(new RarityScoreEntry(), 0, 4);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.EMERALD))
                .setName("&a&lRestore selection")
                .addLoreLine("&7Gives back all of your selected equipment")
                .getItemStack(),
            player -> PacketHandler.instance().sendToServer(new EquipmentActionPacket(EquipmentActionPacket.Action.RESTORE))
        ), 1, 3);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.REDSTONE))
                .setName("&c&lReset selection")
                .addLoreLine("&7Removes all of your selected equipment")
                .addLoreLine("&7and resets the rarity score")
                .getItemStack(),
            player -> PacketHandler.instance().sendToServer(new EquipmentActionPacket(EquipmentActionPacket.Action.RESET))
        ), 1, 5);

        addWeaponEntries(false, "minecraft:iron_sword", "&f&lPrimary weapon", "&7Select your main weapon", 2);
        addWeaponEntries(true, "minecraft:wooden_sword", "&f&lSecondary weapon", "&7Select your secondary weapon", 3);
        addEntry(AttachmentTypesMenuPage.button(this), WEAPON_ROW, 5);
        addEntry(new SubpageEntry(
            new ItemStackCustomizer(new ItemStack(Items.IRON_CHESTPLATE))
                .setName("&f&l" + EquipmentType.ARMOR.display)
                .addLoreLine("&7Pick a set of armor")
                .getItemStack(),
            new BuildSelectionMenuPage(this, EquipmentType.ARMOR, EquipmentType.ARMOR.display, Collections.singletonList(CatalogType.ARMOR), 1)
        ), WEAPON_ROW, 6);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Blocks.CHEST))
                .setName("&f&lEquipment")
                .addLoreLine("&7Choose items for your loadout")
                .getItemStack(),
            player -> new BuildSlotsMenuPage(this).open(player)
        ), WEAPON_ROW, 4);
    }

    private void addWeaponEntries(boolean secondary, String iconId, String name, String lore, int col) {
        EquipmentType type = secondary ? EquipmentType.SECONDARY_WEAPON : EquipmentType.MAIN_WEAPON;
        addEntry(new SubpageEntry(
            ItemStackCustomizer.from(iconId).setName(name).addLoreLine(lore).addLoreLine(hotbarLore(type.slot + 1)).getItemStack(),
            new WeaponCategoriesMenuPage(this, secondary)
        ), WEAPON_ROW, col);
    }

    private static String hotbarLore(int slot) {
        return "&7Hotbar slot: &f" + slot;
    }
}
