package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.game.GameMode;
import io.github.duckysmacky.guncore.common.game.GameValue;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.StaticMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.server.menu.entries.DisplayEntry;
import io.github.duckysmacky.guncore.server.menu.entries.PromptEntry;
import io.github.duckysmacky.guncore.server.menu.entries.ToggleButtonEntry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class GameSettingsMenuPage extends StaticMenuPage {
    public GameSettingsMenuPage(BaseMenuPage parent) {
        super("Game Settings", parent, 6, 9);

        // game modes
        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.GOLDEN_SWORD))
                .setName("&f&lFree For All")
                .addLoreLine("&7Set the game mode to Free For All")
                .getItemStack(),
            p -> {
                GameManager.instance().setGameMode(GameMode.FFA);
                open(p);
            },
            () -> GameManager.instance().getGameMode() == GameMode.FFA
        ), 1, 1);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.RED_BANNER))
                .setName("&f&lTeam Deathmatch")
                .addLoreLine("&7Set the game mode to Team Deathmatch")
                .getItemStack(),
            p -> {
                GameManager.instance().setGameMode(GameMode.TDM);
                open(p);
            },
            () -> GameManager.instance().getGameMode() == GameMode.TDM
        ), 1, 2);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.GOLDEN_CHESTPLATE))
                .setName("&f&lHostage Rescue")
                .addLoreLine("&fWork In Progress")
                .addLoreLine("&7Set the game mode to Hostage Rescue")
                .getItemStack(),
            p -> {
                GameManager.instance().setGameMode(GameMode.HOSTAGE);
                open(p);
            },
            () -> GameManager.instance().getGameMode() == GameMode.HOSTAGE
        ), 1, 3);

        // win conditions
        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.CLOCK))
                .setName("&f&lTime-based")
                .addLoreLine("&7Make the game mode time-based")
                .addLoreLine("&7The player/team with the most kills is considered to be the winner")
                .getItemStack(),
            p -> {
                GameManager.instance().setGameModeVariant(GameMode.Variant.TIME);
                open(p);
            },
            () -> GameManager.instance().getGameModeVariant() == GameMode.Variant.TIME
        ), 1, 5);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.APPLE))
                .setName("&f&lLife-based")
                .addLoreLine("&7Make the game mode life-based")
                .addLoreLine("&7The only player/team left alive is considered to be the winner")
                .getItemStack(),
            p -> {
                GameManager.instance().setGameModeVariant(GameMode.Variant.LIVES);
                open(p);
            },
            () -> GameManager.instance().getGameModeVariant() == GameMode.Variant.LIVES
        ), 1, 6);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.IRON_SWORD))
                .setName("&f&lKill-based")
                .addLoreLine("&7Make the game mode kill-based")
                .addLoreLine("&7The player/team who reaches the target kill amount is considered to be the winner")
                .getItemStack(),
            p -> {
                GameManager.instance().setGameModeVariant(GameMode.Variant.KILLS);
                open(p);
            },
            () -> GameManager.instance().getGameModeVariant() == GameMode.Variant.KILLS
        ), 1, 7);

        // values for the current game mode, click to edit in chat
        addEntry(new PromptEntry(() -> valueIcon(
            new ItemStack(Items.FEATHER), "&f&lRound Time",
            TextUtils.formatTime(GameManager.instance().getRoundLengthSec()),
            "&7Used by the time-based win condition"
        ), GameValue.ROUND_TIME.promptId()), 2, 5);

        addEntry(new PromptEntry(() -> valueIcon(
            new ItemStack(Items.FEATHER), "&f&lLives",
            String.valueOf(GameManager.instance().getStartingLives()),
            "&7Used by the life-based win condition"
        ), GameValue.LIVES.promptId()), 2, 6);

        addEntry(new PromptEntry(() -> valueIcon(
            new ItemStack(Items.FEATHER), "&f&lKill Target",
            String.valueOf(GameManager.instance().getKillTarget()),
            "&7Used by the kill-based win condition"
        ), GameValue.KILL_TARGET.promptId()), 2, 7);

        // life loss rule
        addEntry(new DisplayEntry(
            new ItemStackCustomizer(new ItemStack(Items.SKELETON_SKULL))
                .setName("&f&lKill-only Life Loss")
                .addLoreLine("&fIf enabled, only a death caused by another player costs a life")
                .addLoreLine("&fIf disabled, any death (fall damage, self-kill, etc.) costs a life too")
                .addLoreLine("&7Deaths are always counted either way")
                .getItemStack()
        ), 3, 1);

        addEntry(new ToggleButtonEntry(
            this,
            () -> GameManager.instance().isKillOnlyLifeLoss(),
            (player, state) -> GameManager.instance().setKillOnlyLifeLoss(state)
        ), 4, 1);
    }

    private static ItemStack valueIcon(ItemStack item, String name, String value, String usage) {
        return new ItemStackCustomizer(item)
            .setName(name)
            .addLoreLine("&fValue: &a" + value + " &7(" + GameManager.instance().getGameMode().display + ")")
            .addLoreLine(usage)
            .addLoreLine("&eClick to change the value in chat")
            .getItemStack();
    }
}
