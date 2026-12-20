package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.StaticMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.server.menu.entries.RarityScoreEntry;
import io.github.duckysmacky.guncore.server.menu.entries.SubpageEntry;
import io.github.duckysmacky.guncore.server.menu.pages.dynamic.BuildSelectionMenuPage;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/** Main build-a-class menu. */
public class BuildEquipmentMenuPage extends StaticMenuPage {
    private static final int WEAPON_ROW = 3;

    public BuildEquipmentMenuPage(BaseMenuPage parent) {
        super("Build a class", parent, 5, 9);

        addEntry(new RarityScoreEntry(), 0, 4);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.EMERALD))
                .setName("&a&lRestore selection")
                .addLoreLine("&7Gives back all of your selected equipment")
                .getItemStack(),
            EquipmentController::restoreSelection
        ), 1, 3);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.REDSTONE))
                .setName("&c&lReset selection")
                .addLoreLine("&7Removes all of your selected equipment")
                .addLoreLine("&7and resets the rarity score")
                .getItemStack(),
            EquipmentController::resetSelection
        ), 1, 5);

        addWeaponEntries(false, "minecraft:iron_sword", "&f&lPrimary weapon", "&7Select your main weapon", 2);
        addWeaponEntries(true, "minecraft:wooden_sword", "&f&lSecondary weapon", "&7Select your secondary weapon", 3);
        addEntry(AttachmentTypesMenuPage.button(this), WEAPON_ROW, 5);
        addEntry(new SubpageEntry(
            new ItemStackCustomizer(new ItemStack(Items.IRON_CHESTPLATE))
                .setName("&f&l" + EquipmentType.ARMOR.display)
                .addLoreLine("&7Pick a set of armor")
                .getItemStack(),
            new BuildSelectionMenuPage(this, EquipmentType.ARMOR, EquipmentType.ARMOR.display, List.of(CatalogType.ARMOR), 1)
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
            ItemStackCustomizer.from(iconId)
                .setName(name)
                .addLoreLine(lore)
                .addLoreLine(hotbarLore(type.slot + 1))
                .getItemStack(),
            new WeaponCategoriesMenuPage(this, secondary)
        ), WEAPON_ROW, col);
    }

    private static String hotbarLore(int slot) {
        return "&7Hotbar slot: &f" + slot;
    }
}
