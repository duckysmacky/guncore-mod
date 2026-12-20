package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.StaticMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.SubpageEntry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public class SettingsMenuPage extends StaticMenuPage {
    public SettingsMenuPage(BaseMenuPage parent) {
        super("Settings", parent, 3, 9);

        addEntry(new SubpageEntry(
            new ItemStackCustomizer(new ItemStack(Items.GOLDEN_SWORD))
                .setName("&f&lGame")
                .addLoreLine("&7Game mode, win condition and round rules")
                .getItemStack(),
            new GameSettingsMenuPage(this)
        ), 1, 2);

        addEntry(new SubpageEntry(
            new ItemStackCustomizer(new ItemStack(Blocks.GRASS_BLOCK))
                .setName("&f&lWorld")
                .addLoreLine("&7Gamerules, time and other world settings")
                .getItemStack(),
            new WorldSettingsMenuPage(this)
        ), 1, 4);

        addEntry(new SubpageEntry(
            new ItemStackCustomizer(new ItemStack(Items.IRON_CHESTPLATE))
                .setName("&f&lEquipment")
                .addLoreLine("&7Configure the equipment system, allowed items, etc.")
                .getItemStack(),
            new EquipmentSettingsMenuPage(this)
        ), 1, 6);
    }
}
