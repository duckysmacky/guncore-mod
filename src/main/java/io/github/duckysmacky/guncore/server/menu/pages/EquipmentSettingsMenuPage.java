package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.config.Settings;
import io.github.duckysmacky.guncore.common.config.catalog.Rarity;
import io.github.duckysmacky.guncore.common.game.EquipmentMode;
import io.github.duckysmacky.guncore.common.game.LoadoutSystem;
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

import java.util.Arrays;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

public class EquipmentSettingsMenuPage extends StaticMenuPage {
    private static final BooleanSupplier BUILDER_MODE = () -> GameManager.instance().getEquipmentMode() == EquipmentMode.BUILDER;
    private static final BooleanSupplier RARITY_SCORE_SYSTEM = () -> GameManager.instance().getLoadoutSystem() == LoadoutSystem.RARITY_SCORE;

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

        addEntry(new DisplayEntry(
            new ItemStackCustomizer(new ItemStack(Items.NETHER_STAR))
                .setName("&f&lMythic Items")
                .addLoreLine("&fIf disabled, mythic items and kits are hidden and can't be selected")
                .addLoreLine("&7Already equipped mythic items are kept")
                .getItemStack()
        ), 1, 7);

        addEntry(new ToggleButtonEntry(
            this,
            () -> GameManager.instance().isMythicsEnabled(),
            (player, state) -> GameManager.instance().setMythicsEnabled(state)
        ), 2, 7);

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

        addEntry(new PromptEntry(() -> new ItemStackCustomizer(new ItemStack(Items.TRIPWIRE_HOOK))
            .setName("&f&lMax Attachments")
            .addLoreLine("&fValue: &a" + GameManager.instance().getMaxAttachments())
            .addLoreLine("&7How many attachments a player can select")
            .addLoreLine("&eClick to change the value in chat")
            .getItemStack(), LoadoutSystem.MAX_ATTACHMENTS_PROMPT_ID), 3, 7);

        // build-a-class settings (only shown in builder mode)
        addEntry(new PromptEntry(() -> new ItemStackCustomizer(new ItemStack(Blocks.CRAFTING_TABLE))
            .setName("&f&lBuild-a-class Preset")
            .addLoreLine("&fSelected: &a" + GameManager.instance().getBuildPresetName())
            .addLoreLine("&fAvailable: &7" + String.join(", ", GameManager.instance().getBuildPresetNames()))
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

        addEntry(new ToggleButtonEntry(
            this,
            () -> GameManager.instance().isAllowSameEquipment(),
            (player, state) -> GameManager.instance().setAllowSameEquipment(state)
        ), 4, 1, BUILDER_MODE);

        // loadout systems
        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.SLIME_BALL))
                .setName("&f&l" + LoadoutSystem.FLEXIBLE.display)
                .addLoreLine("&7Any items can be combined into a loadout")
                .getItemStack(),
            p -> {
                GameManager.instance().setLoadoutSystem(LoadoutSystem.FLEXIBLE);
                open(p);
            },
            () -> GameManager.instance().getLoadoutSystem() == LoadoutSystem.FLEXIBLE
        ), 1, 4);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.EMERALD))
                .setName("&f&l" + LoadoutSystem.RARITY_SCORE.display)
                .addLoreLine("&7Every item costs a rarity score, a loadout can't go over the max score")
                .addLoreLine("&7Scores come from the selected rarity preset")
                .getItemStack(),
            p -> {
                GameManager.instance().setLoadoutSystem(LoadoutSystem.RARITY_SCORE);
                open(p);
            },
            RARITY_SCORE_SYSTEM
        ), 1, 5);

        addEntry(new PromptEntry(() -> new ItemStackCustomizer(new ItemStack(Items.NAME_TAG))
            .setName("&f&lRarity Preset")
            .addLoreLine("&fSelected: &a" + GameManager.instance().getRarityPresetName())
            .addLoreLine("&fAvailable: &7" + String.join(", ", GameManager.instance().getRarityPresetNames()))
            .addLoreLine("&7Scores: " + scores())
            .addLoreLine("&7Max scores: " + maxScores())
            .addLoreLine("&eClick to select a preset in chat")
            .getItemStack(), LoadoutSystem.PRESET_PROMPT_ID), 2, 5, RARITY_SCORE_SYSTEM);
    }

    private static String scores() {
        Settings.RarityPreset preset = GameManager.instance().getRarityPreset();
        return Arrays.stream(Rarity.values())
            .map(rarity -> rarity.color + rarity.display + " &f" + preset.scoreOf(rarity))
            .collect(Collectors.joining("&7, "));
    }

    private static String maxScores() {
        Settings.RarityPreset preset = GameManager.instance().getRarityPreset();
        return Arrays.stream(EquipmentMode.values())
            .map(mode -> "&7" + mode.display + " &f" + preset.maxFor(mode))
            .collect(Collectors.joining("&7, "));
    }
}
