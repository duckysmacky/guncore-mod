package io.github.duckysmacky.guncore.server.commands;

import io.github.duckysmacky.guncore.common.game.EquipmentMode;
import io.github.duckysmacky.guncore.common.game.GameMode;
import io.github.duckysmacky.guncore.common.game.LoadoutSystem;
import io.github.duckysmacky.guncore.server.commands.framework.Args;
import io.github.duckysmacky.guncore.server.commands.framework.CommandNode;
import io.github.duckysmacky.guncore.server.game.GameManager;

import java.util.function.BiConsumer;

final class GameSubcommands {
    private static final String CAT_GAME = "Round and Game";
    private static final String CAT_EQUIPMENT = "Equipment";

    private GameSubcommands() {}

    static void register(CommandNode root) {
        root.subcommand(CommandNode.literal("game")
            .category(CAT_GAME)
            .requireOp(true)
            .description("Controls the current round")
            .subcommand(CommandNode.literal("start")
                .description("Starts a new round")
                .executes(ctx -> GameManager.instance().startRound())
            )
            .subcommand(CommandNode.literal("end")
                .description("Ends the current round and saves player stats")
                .executes(ctx -> GameManager.instance().endRound())
            )
            .subcommand(CommandNode.literal("reset")
                .description("Resets the current round without saving stats")
                .executes(ctx -> GameManager.instance().resetRound())
            )
            .subcommand(CommandNode.literal("pause")
                .description("Toggles pause on the current round")
                .executes(ctx -> GameManager.instance().toggleRoundPause())
            )
        );

        root.subcommand(CommandNode.literal("mode")
            .category(CAT_GAME)
            .requireOp(true)
            .description("Sets the game mode")
            .arg(Args.enumArg("mode", GameMode.class).describe("Game mode to activate"))
            .executes(ctx -> GameManager.instance().setGameMode(ctx.get("mode")))
        );

        root.subcommand(CommandNode.literal("mode_variant")
            .category(CAT_GAME)
            .requireOp(true)
            .description("Sets the win condition")
            .arg(Args.enumArg("variant", GameMode.Variant.class).describe("Win condition to use"))
            .executes(ctx -> GameManager.instance().setGameModeVariant(ctx.get("variant")))
        );

        root.subcommand(toggle(
            "kill_only_lives",
            CAT_GAME,
            "Toggles whether only player kills cost a life",
            "When true, non-player deaths do not deduct a life",
            GameManager::setKillOnlyLifeLoss
        ));

        root.subcommand(CommandNode.literal("equipment")
            .category(CAT_EQUIPMENT)
            .requireOp(true)
            .description("Sets the equipment selection system")
            .detail("Saved in settings.json; cannot be changed while a round is running.")
            .arg(Args.enumArg("mode", EquipmentMode.class, m -> m.id).describe("Equipment selection mode"))
            .executes(ctx -> GameManager.instance().setEquipmentMode(ctx.get("mode")))
        );

        root.subcommand(CommandNode.literal("loadout_system")
            .category(CAT_EQUIPMENT)
            .requireOp(true)
            .description("Sets how loadouts are limited")
            .arg(Args.enumArg("system", LoadoutSystem.class, s -> s.id).describe("Loadout limiting system"))
            .executes(ctx -> GameManager.instance().setLoadoutSystem(ctx.get("system")))
        );

        root.subcommand(toggle(
            "mythics",
            CAT_EQUIPMENT,
            "Enables or disables mythic items and kits",
            "Disabled mythics are hidden from menus and cannot be equipped",
            GameManager::setMythicsEnabled
        ));

        root.subcommand(toggle(
            "announce_equipment",
            CAT_EQUIPMENT,
            "Toggles chat announcements for equipment selections",
            "Whether other players are notified of equipment picks",
            GameManager::setAnnounceEquipment
        ));

        root.subcommand(toggle(
            "same_equipment",
            CAT_EQUIPMENT,
            "Allows or forbids picking the same item in multiple slots",
            "Applies to build-a-class mode",
            GameManager::setAllowSameEquipment
        ));
    }

    static CommandNode toggle(
        String name,
        String category,
        String description,
        String argDescription,
        BiConsumer<GameManager, Boolean> setter
    ) {
        return CommandNode.literal(name)
            .category(category)
            .requireOp(true)
            .description(description)
            .arg(Args.bool("enabled").describe(argDescription))
            .executes(ctx -> setter.accept(GameManager.instance(), ctx.get("enabled")));
    }
}
