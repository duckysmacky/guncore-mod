package io.github.duckysmacky.guncore.client.gui.menu.pages;

import io.github.duckysmacky.guncore.client.game.ClientGameInfo;
import io.github.duckysmacky.guncore.client.gui.menu.BaseMenu;
import io.github.duckysmacky.guncore.client.gui.menu.StaticMenu;
import io.github.duckysmacky.guncore.client.gui.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.client.gui.menu.entries.DisplayEntry;
import io.github.duckysmacky.guncore.client.gui.menu.entries.GameSettingToggleEntry;
import io.github.duckysmacky.guncore.client.gui.menu.entries.PromptEntry;
import io.github.duckysmacky.guncore.common.config.Settings;
import io.github.duckysmacky.guncore.common.config.catalog.Rarity;
import io.github.duckysmacky.guncore.common.game.CommandExecutor;
import io.github.duckysmacky.guncore.common.game.EquipmentMode;
import io.github.duckysmacky.guncore.common.game.LoadoutSystem;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import java.util.Arrays;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

public class EquipmentSettingsMenuPage extends StaticMenu {
    private static final BooleanSupplier RARITY_SCORE_SYSTEM =
        () -> ClientGameInfo.instance().getLoadoutSystem() == LoadoutSystem.RARITY_SCORE;
    private static final BooleanSupplier BUILDER_MODE =
        () -> ClientGameInfo.instance().getEquipmentMode() == EquipmentMode.BUILDER;

    public EquipmentSettingsMenuPage(BaseMenu parent) {
        super("Equipment Settings", parent, 6, 9);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.ARMOR_STAND))
                .setName("&f&l" + EquipmentMode.KITS.display)
                .addLoreLine("&7Players choose from premade kits")
                .addLoreLine("&7Global setting, can't be changed during a round")
                .getItemStack(),
            p -> CommandExecutor.execute("guncore equipment " + EquipmentMode.KITS.id),
            () -> ClientGameInfo.instance().getEquipmentMode() == EquipmentMode.KITS
        ), 1, 1);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Blocks.CRAFTING_TABLE))
                .setName("&f&l" + EquipmentMode.BUILDER.display)
                .addLoreLine("&7Players put together their own loadout")
                .addLoreLine("&7Global setting, can't be changed during a round")
                .getItemStack(),
            p -> CommandExecutor.execute("guncore equipment " + EquipmentMode.BUILDER.id),
            () -> ClientGameInfo.instance().getEquipmentMode() == EquipmentMode.BUILDER
        ), 1, 2);

        addEntry(new DisplayEntry(
            new ItemStackCustomizer(new ItemStack(Items.NETHER_STAR))
                .setName(Rarity.MYTHIC.color + "&lMythic Items")
                .addLoreLine("&fIf disabled, mythic items and kits are hidden and can't be selected")
                .addLoreLine("&7Already equipped mythic items are kept")
                .getItemStack()
        ), 1, 7);

        addEntry(new GameSettingToggleEntry(
            this, () -> ClientGameInfo.instance().isMythicsEnabled(), "mythics"
        ), 2, 7);

        addEntry(new DisplayEntry(
            new ItemStackCustomizer(new ItemStack(Items.PAPER))
                .setName("&f&lEquipment Announcements")
                .addLoreLine("&fIf enabled, everyone is told in chat what a player selected")
                .getItemStack()
        ), 4, 7);

        addEntry(new GameSettingToggleEntry(
            this, () -> ClientGameInfo.instance().isAnnounceEquipment(), "announce_equipment"
        ), 5, 7);

        addEntry(new PromptEntry(() -> ItemStackCustomizer.from("minecraft:tripwire_hook")
            .setName("&f&lMax Attachments")
            .addLoreLine("&fValue: &a" + ClientGameInfo.instance().getMaxAttachments())
            .addLoreLine("&7How many attachments a player can select")
            .addLoreLine("&eClick to change the value in chat")
            .getItemStack(), LoadoutSystem.MAX_ATTACHMENTS_PROMPT_ID), 3, 7);

        // build-a-class settings (only shown in the builder mode)
        addEntry(new PromptEntry(() -> new ItemStackCustomizer(new ItemStack(Blocks.CRAFTING_TABLE))
            .setName("&f&lBuild-a-class Preset")
            .addLoreLine("&fSelected: &a" + ClientGameInfo.instance().getBuildPresetName())
            .addLoreLine("&fAvailable: &7" + String.join(", ", ClientGameInfo.instance().getBuildPresetNames()))
            .addLoreLine("&7Sets the equipment slots of the build-a-class menu")
            .addLoreLine("&7Changing it resets every selection, can't be changed during a round")
            .addLoreLine("&eClick to select a preset in chat")
            .getItemStack(), LoadoutSystem.BUILD_PRESET_PROMPT_ID), 2, 2, BUILDER_MODE);

        addEntry(new DisplayEntry(
            new ItemStackCustomizer(new ItemStack(Items.COMPARATOR))
                .setName("&f&lSame Equipment")
                .addLoreLine("&fIf enabled, the same item can be selected in several equipment slots")
                .getItemStack()
        ), 3, 1, BUILDER_MODE);

        addEntry(new GameSettingToggleEntry(
            this, () -> ClientGameInfo.instance().isAllowSameEquipment(), "same_equipment"
        ), 4, 1, BUILDER_MODE);

        // loadout systems
        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.SLIME_BALL))
                .setName("&f&l" + LoadoutSystem.FLEXIBLE.display)
                .addLoreLine("&7Any items can be combined into a loadout")
                .getItemStack(),
            p -> CommandExecutor.execute("guncore loadout_system " + LoadoutSystem.FLEXIBLE.id),
            () -> ClientGameInfo.instance().getLoadoutSystem() == LoadoutSystem.FLEXIBLE
        ), 1, 4);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.EMERALD))
                .setName("&f&l" + LoadoutSystem.RARITY_SCORE.display)
                .addLoreLine("&7Every item costs a rarity score, a loadout can't go over the max score")
                .addLoreLine("&7Scores come from the selected rarity preset")
                .getItemStack(),
            p -> CommandExecutor.execute("guncore loadout_system " + LoadoutSystem.RARITY_SCORE.id),
            () -> ClientGameInfo.instance().getLoadoutSystem() == LoadoutSystem.RARITY_SCORE
        ), 1, 5);

        addEntry(new PromptEntry(() -> new ItemStackCustomizer(new ItemStack(Items.NAME_TAG))
            .setName("&f&lRarity Preset")
            .addLoreLine("&fSelected: &a" + ClientGameInfo.instance().getRarityPresetName())
            .addLoreLine("&fAvailable: &7" + String.join(", ", ClientGameInfo.instance().getRarityPresetNames()))
            .addLoreLine("&7Scores: " + scores())
            .addLoreLine("&7Max scores: " + maxScores())
            .addLoreLine("&eClick to select a preset in chat")
            .getItemStack(), LoadoutSystem.PRESET_PROMPT_ID), 2, 5, RARITY_SCORE_SYSTEM);
    }

    private static String scores() {
        Settings.RarityPreset preset = ClientGameInfo.instance().getRarityPreset();
        return Arrays.stream(Rarity.values())
            .map(rarity -> rarity.color + rarity.display + " &f" + preset.scoreOf(rarity))
            .collect(Collectors.joining("&7, "));
    }

    private static String maxScores() {
        Settings.RarityPreset preset = ClientGameInfo.instance().getRarityPreset();
        return Arrays.stream(EquipmentMode.values())
            .map(mode -> "&7" + mode.display + " &f" + preset.maxFor(mode))
            .collect(Collectors.joining("&7, "));
    }
}
