package io.github.duckysmacky.guncore.server.commands;

import io.github.duckysmacky.guncore.common.game.PlayerStats;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.commands.framework.Args;
import io.github.duckysmacky.guncore.server.commands.framework.CommandNode;
import io.github.duckysmacky.guncore.server.game.GameManager;
import net.minecraft.command.CommandException;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.function.BiConsumer;
import java.util.function.Function;

final class StatsSubcommands {
    private static final String CATEGORY = "Stats and Scoreboard";

    private StatsSubcommands() {}

    static void register(CommandNode root) {
        root.subcommand(statCommand("kills", "Edits a player's round kills", PlayerStats::getKills, PlayerStats::setKills));
        root.subcommand(statCommand("lives", "Edits a player's remaining lives", PlayerStats::getLives, PlayerStats::setLives));
        root.subcommand(statCommand("deaths", "Edits a player's round deaths", PlayerStats::getDeaths, PlayerStats::setDeaths));

        root.subcommand(CommandNode.literal("register_kill")
            .category(CATEGORY)
            .requireOp(true)
            .description("Registers a kill and a death")
            .arg(Args.onlinePlayer("victim").describe("Player who died"))
            .optionalArg(Args.onlinePlayer("killer").describe("Player credited with the kill (defaults to yourself)"))
            .executes(ctx -> {
                EntityPlayerMP victim = ctx.get("victim");
                EntityPlayerMP killer = ctx.<EntityPlayerMP>getOptional("killer").orElse(null);

                if (killer == null) {
                    if (ctx.isPlayer()) {
                        killer = ctx.requirePlayer();
                    } else {
                        throw new CommandException("Console must specify a killer: /guncore register_kill <victim> <killer>");
                    }
                }

                GameManager.instance().onPlayerKill(killer, victim);
            })
        );

        root.subcommand(CommandNode.literal("scoreboard")
            .category(CATEGORY)
            .requireOp(true)
            .description("Prints the current round scoreboard")
            .executes(ctx -> GameManager.instance().printGameScoreboard())
        );

        root.subcommand(CommandNode.literal("teams")
            .category(CATEGORY)
            .requireOp(true)
            .description("Prints the current team rosters")
            .executes(ctx -> GameManager.instance().printTeams())
        );
    }

    private static CommandNode statCommand(
        String name,
        String description,
        Function<PlayerStats, Integer> getter,
        BiConsumer<PlayerStats, Integer> setter
    ) {
        return CommandNode.literal(name)
            .category(CATEGORY)
            .requireOp(true)
            .description(description)
            .arg(Args.choice("action", "add", "remove", "set").describe("How to modify the stat"))
            .arg(Args.onlinePlayer("player").describe("Online player to update"))
            .arg(Args.integer("amount").describe("Amount to add, remove, or set"))
            .executes(ctx -> {
                String action = ctx.get("action");
                EntityPlayerMP player = ctx.get("player");
                int amount = ctx.get("amount");

                PlayerStats stats = GameManager.instance().getStats(player);
                if (stats == null) {
                    throw new CommandException("Player '" + player.getName() + "' has no active game stats");
                }

                int current = getter.apply(stats);
                switch (action) {
                    case "add":
                        setter.accept(stats, current + amount);
                        break;
                    case "remove":
                        setter.accept(stats, current - amount);
                        break;
                    case "set":
                        setter.accept(stats, amount);
                        break;
                }

                ctx.reply(TextUtils.translateColorCodes(String.format(
                    "&fUpdated %s's stats: &7%s -> %s = &a%d",
                    player.getName(), action, name, getter.apply(stats)
                )));
            });
    }
}
