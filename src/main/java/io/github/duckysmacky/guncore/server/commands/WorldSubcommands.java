package io.github.duckysmacky.guncore.server.commands;

import io.github.duckysmacky.guncore.server.commands.framework.Args;
import io.github.duckysmacky.guncore.server.commands.framework.CommandNode;
import io.github.duckysmacky.guncore.server.game.GameManager;
import net.minecraft.command.CommandException;
import net.minecraft.entity.player.EntityPlayerMP;

final class WorldSubcommands {
    private static final String CATEGORY = "World";

    private WorldSubcommands() {}

    static void register(CommandNode root) {
        root.subcommand(CommandNode.literal("world")
            .category(CATEGORY)
            .requireOp(true)
            .description("Sets a world gamerule or resets world settings")
            .arg(Args.string("gamerule", GameManager::worldGamerules).describe("Gamerule name from world.gamerules"))
            .arg(Args.bool("enabled").describe("New gamerule value (saved to settings.json)"))
            .executes(ctx -> {
                String gamerule = ctx.get("gamerule");
                boolean enabled = ctx.get("enabled");

                if (!GameManager.isWorldGamerule(gamerule)) {
                    throw new CommandException("Unknown gamerule! Valid: " + String.join(", ", GameManager.worldGamerules()));
                }
                GameManager.setWorldGamerule(gamerule, enabled);
            })
            .subcommand(CommandNode.literal("setup")
                .description("Resets world settings to defaults and applies them")
                .executes(ctx -> GameManager.setupWorldSettings())
            )
        );

        root.subcommand(GameSubcommands.toggle(
            "item_pickup",
            CATEGORY,
            "Toggles whether players can pick up items",
            "Whether item pickup is allowed",
            GameManager::setItemPickup
        ));

        root.subcommand(GameSubcommands.toggle(
            "item_cleanup",
            CATEGORY,
            "Toggles periodic removal of dropped items",
            "Whether dropped items and falling blocks are cleared periodically",
            GameManager::setItemCleanup
        ));

        root.subcommand(CommandNode.literal("clear_items")
            .category(CATEGORY)
            .requireOp(true)
            .description("Removes all dropped items and falling blocks")
            .executes(ctx -> GameManager.instance().clearDroppedItems())
        );

        root.subcommand(CommandNode.literal("spawnpoint")
            .category(CATEGORY)
            .requireOp(true)
            .description("Sets spawnpoint, survival mode, and bedrock under a player")
            .optionalArg(Args.onlinePlayer("player").describe("Target player (defaults to yourself)"))
            .executes(ctx -> {
                EntityPlayerMP target = ctx.<EntityPlayerMP>getOptional("player").orElse(null);

                if (target == null) {
                    if (ctx.isPlayer()) {
                        target = ctx.requirePlayer();
                    } else {
                        throw new CommandException("Console must specify a player: /guncore spawnpoint <player>");
                    }
                }

                GameManager.instance().setSpawnpoint(target);
            })
        );

        root.subcommand(CommandNode.literal("spawnpoint_all")
            .category(CATEGORY)
            .requireOp(true)
            .description("Sets spawnpoint, survival mode, and bedrock for all online players")
            .executes(ctx -> ctx.getServer().getPlayerList().getPlayers()
                .forEach(GameManager.instance()::setSpawnpoint))
        );
    }
}
