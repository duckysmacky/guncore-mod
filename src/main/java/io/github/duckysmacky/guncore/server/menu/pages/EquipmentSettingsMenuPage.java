package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.game.EquipmentMode;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.StaticMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.server.menu.entries.PromptEntry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public class EquipmentSettingsMenuPage extends StaticMenuPage {
    public EquipmentSettingsMenuPage(BaseMenuPage parent) {
        super("Equipment Settings", parent, 6, 9);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Blocks.CHEST))
                .setName("&f&l" + EquipmentMode.KITS.display)
                .addLoreLine("&7Pick a premade kit, a primary and secondary weapon, and a gadget")
                .getItemStack(),
            p -> {
                GameManager.instance().setEquipmentMode(EquipmentMode.KITS);
                open(p);
            },
            () -> GameManager.instance().getEquipmentMode() == EquipmentMode.KITS
        ), 1, 1);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Blocks.ANVIL))
                .setName("&f&l" + EquipmentMode.BUILDER.display)
                .addLoreLine("&7Assemble your own loadout from weapons, armor and equipment slots")
                .getItemStack(),
            p -> {
                GameManager.instance().setEquipmentMode(EquipmentMode.BUILDER);
                open(p);
            },
            () -> GameManager.instance().getEquipmentMode() == EquipmentMode.BUILDER
        ), 1, 2);

        addEntry(new PromptEntry(() -> new ItemStackCustomizer(new ItemStack(Items.TRIPWIRE_HOOK))
            .setName("&f&lMax Attachments")
            .addLoreLine("&fValue: &a" + GameManager.instance().getMaxAttachments())
            .addLoreLine("&7How many attachments a player can select")
            .addLoreLine("&eClick to change the value in chat")
            .getItemStack(), GameManager.MAX_ATTACHMENTS_PROMPT_ID), 3, 7);
    }
}
