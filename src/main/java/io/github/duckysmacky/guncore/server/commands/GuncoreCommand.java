package io.github.duckysmacky.guncore.server.commands;

import io.github.duckysmacky.guncore.common.network.PacketHandler;
import io.github.duckysmacky.guncore.common.network.packets.OpenMainMenuPacket;
import io.github.duckysmacky.guncore.server.commands.framework.Args;
import io.github.duckysmacky.guncore.server.commands.framework.BuiltCommand;
import io.github.duckysmacky.guncore.server.commands.framework.CommandNode;
import io.github.duckysmacky.guncore.server.stats.Profiles;

public class GuncoreCommand extends BuiltCommand {
    public GuncoreCommand() {
        super(buildRoot());
    }

    private static CommandNode buildRoot() {
        CommandNode root = CommandNode.literal("guncore")
            .description("Guncore game control commands");

        root.subcommand(CommandNode.literal("menu")
            .category("General")
            .requireOp(false)
            .playerOnly(true)
            .description("Opens the equipment and game menu")
            .executes(ctx -> PacketHandler.instance().sendTo(new OpenMainMenuPacket(), ctx.requirePlayer()))
        );

        root.subcommand(CommandNode.literal("stats")
            .category("General")
            .requireOp(false)
            .description("Opens a player's profile (prints in console)")
            .optionalArg(Args.playerName("player").describe("Player to inspect (defaults to yourself; works offline)"))
            .executes(ctx -> Profiles.show(
                ctx.getServer(),
                ctx.getSender(),
                ctx.<String>getOptional("player").orElse(null)
            ))
        );

        GameSubcommands.register(root);
        StatsSubcommands.register(root);
        WorldSubcommands.register(root);
        KitSubcommands.register(root);
        AdminSubcommands.register(root);

        return root;
    }
}
