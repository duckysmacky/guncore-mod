package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.StaticMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.RarityScoreEntry;
import io.github.duckysmacky.guncore.server.menu.entries.SubpageEntry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class WeaponsMenuPage extends StaticMenuPage {
    public WeaponsMenuPage(BaseMenuPage parent) {
        super("Weapons", parent, 3, 9);

        addEntry(new RarityScoreEntry(), 0, 4);

        addEntry(new SubpageEntry(
            new ItemStackCustomizer(new ItemStack(Items.IRON_SWORD))
                .setName("&f&lPrimary weapons")
                .addLoreLine("&7Select your main weapon")
                .getItemStack(),
            new WeaponCategoriesMenuPage(this, false)
        ), 1, 2);

        addEntry(new SubpageEntry(
            new ItemStackCustomizer(new ItemStack(Items.WOODEN_SWORD))
                .setName("&f&lSecondary weapons")
                .addLoreLine("&7Select your secondary weapon")
                .getItemStack(),
            new WeaponCategoriesMenuPage(this, true)
        ), 1, 6);

        addEntry(AttachmentTypesMenuPage.button(this), 1, 4);
    }
}
