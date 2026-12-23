package io.github.duckysmacky.guncore.server.commands;

import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.server.commands.framework.Args;
import io.github.duckysmacky.guncore.server.commands.framework.BuiltCommand;
import io.github.duckysmacky.guncore.server.commands.framework.CommandNode;
import io.github.duckysmacky.guncore.server.menu.MenuManager;
import io.github.duckysmacky.guncore.server.stats.Profiles;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GuncoreMod.MOD_ID)
public final class GuncoreCommand {
    private GuncoreCommand() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        BuiltCommand.register(event.getDispatcher(), buildRoot());
    }

    private static CommandNode buildRoot() {
        CommandNode root = CommandNode.literal("guncore")
            .description("Guncore game control commands");

        root.subcommand(CommandNode.literal("menu")
            .category("General")
            .requireOp(false)
            .playerOnly(true)
            .description("Opens the equipment and game menu")
            .executes(ctx -> MenuManager.instance().getMainMenu().open(ctx.requirePlayer()))
        );

        root.subcommand(CommandNode.literal("stats")
            .category("General")
            .requireOp(false)
            .description("Opens a player's profile (prints in console)")
            .optionalArg(Args.playerName("player").describe("Player to inspect (defaults to yourself; works offline)"))
            .executes(ctx -> Profiles.show(
                ctx.getSource(),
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
