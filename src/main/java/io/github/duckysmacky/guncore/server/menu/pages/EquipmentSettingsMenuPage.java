package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.game.EquipmentMode;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.StaticMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.server.menu.entries.DisplayEntry;
import io.github.duckysmacky.guncore.server.menu.entries.PromptEntry;
import io.github.duckysmacky.guncore.server.menu.entries.ToggleButtonEntry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.function.BooleanSupplier;

public class EquipmentSettingsMenuPage extends StaticMenuPage {
    private static final BooleanSupplier BUILDER_MODE = () -> GameManager.instance().getEquipmentMode() == EquipmentMode.BUILDER;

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
            BUILDER_MODE
        ), 1, 2);

        // build-a-class settings (only shown in builder mode)
        addEntry(new PromptEntry(() -> new ItemStackCustomizer(new ItemStack(Blocks.CRAFTING_TABLE))
            .setName("&f&lBuild-a-class Preset")
            .addLoreLine("&fSelected: &a" + GameManager.instance().getBuildPresetName())
            .addLoreLine("&fAvailable: &7" + String.join(", ", GameManager.instance().getBuildPresetNames()))
            .addLoreLine("&7Sets the equipment slots of the build-a-class menu")
            .addLoreLine("&7Changing it resets every selection, can't be changed during a round")
            .addLoreLine("&eClick to select a preset in chat")
            .getItemStack(), GameManager.BUILD_PRESET_PROMPT_ID), 2, 2, BUILDER_MODE);

        addEntry(new DisplayEntry(
            new ItemStackCustomizer(new ItemStack(Items.COMPARATOR))
                .setName("&f&lSame Equipment")
                .addLoreLine("&fIf enabled, the same item can be selected in several equipment slots")
                .getItemStack()
        ), 3, 1, BUILDER_MODE);

        addEntry(new ToggleButtonEntry(
            this,
            () -> GameManager.instance().isAllowSameEquipment(),
            (player, state) -> GameManager.instance().setAllowSameEquipment(state)
        ), 4, 1, BUILDER_MODE);

        addEntry(new PromptEntry(() -> new ItemStackCustomizer(new ItemStack(Items.TRIPWIRE_HOOK))
            .setName("&f&lMax Attachments")
            .addLoreLine("&fValue: &a" + GameManager.instance().getMaxAttachments())
            .addLoreLine("&7How many attachments a player can select")
            .addLoreLine("&eClick to change the value in chat")
            .getItemStack(), GameManager.MAX_ATTACHMENTS_PROMPT_ID), 3, 7);

        addEntry(new DisplayEntry(
            new ItemStackCustomizer(new ItemStack(Items.PAPER))
                .setName("&f&lEquipment Announcements")
                .addLoreLine("&fIf enabled, everyone is told in chat what a player selected")
                .getItemStack()
        ), 4, 7);

        addEntry(new ToggleButtonEntry(
            this,
            () -> GameManager.instance().isAnnounceEquipment(),
            (player, state) -> GameManager.instance().setAnnounceEquipment(state)
        ), 5, 7);
    }
}
