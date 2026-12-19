package io.github.duckysmacky.guncore.server.commands;

import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.stats.Profiles;
import io.github.duckysmacky.guncore.common.game.EquipmentMode;
import io.github.duckysmacky.guncore.common.game.GameMode;
import io.github.duckysmacky.guncore.common.game.LoadoutSystem;
import io.github.duckysmacky.guncore.common.game.PlayerStats;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class GameCommand extends CommandBase {
    private final static String[] subcommands = {
        "start",
        "end",
        "reset",
        "pause",
        "kills",
        "lives",
        "deaths",
        "register_kill",
        "kill_only_lives",
        "item_pickup",
        "item_cleanup",
        "clear_items",
        "spawnpoint",
        "spawnpoint_all",
        "mode",
        "mode_variant",
        "equipment",
        "mythics",
        "announce_equipment",
        "same_equipment",
        "loadout_system",
        "world",
        "scoreboard",
        "teams",
        "stats"
    };
    /** Subcommands everyone can use, the rest need op */
    private final static String[] publicSubcommands = {"stats"};

    @Override
    public String getName() {
        return "game";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/game <" + String.join("|", subcommands) + ">";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2; // only ops, except for the public subcommands
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true; // checked per subcommand in execute
    }

    private boolean isAdmin(ICommandSender sender) {
        return sender.canUseCommand(getRequiredPermissionLevel(), getName());
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        GameManager gameManager = GameManager.instance();

        if (args.length == 0) {
            sender.sendMessage(new TextComponentString(getUsage(sender)));
            return;
        }

        String subcommand = args[0].toLowerCase();

        if (!isAdmin(sender) && !Arrays.asList(publicSubcommands).contains(subcommand))
            throw new CommandException("commands.generic.permission");

        switch (subcommand) {
            case "stats":
                Profiles.show(server, sender, args.length >= 2 ? args[1] : null);
                break;
            case "start":
                gameManager.startRound();
                break;
            case "end":
                gameManager.endRound();
                break;
            case "reset":
                gameManager.resetRound();
                break;
            case "pause":
                gameManager.toggleRoundPause();
                break;
            // player stats
            case "kills": case "lives": case "deaths":
                handleStatCommand(server, sender, subcommand, args);
                break;
            case "register_kill":
                handleRegisterKill(server, sender, args);
                break;
            case "kill_only_lives":
                if (args.length < 2)
                    throw new CommandException("Usage: /game kill_only_lives <true|false>");
                gameManager.setKillOnlyLifeLoss(parseBoolean(args[1]));
                break;
            case "item_pickup":
                if (args.length < 2)
                    throw new CommandException("Usage: /game item_pickup <true|false>");
                gameManager.setItemPickup(parseBoolean(args[1]));
                break;
            case "item_cleanup":
                if (args.length < 2)
                    throw new CommandException("Usage: /game item_cleanup <true|false>");
                gameManager.setItemCleanup(parseBoolean(args[1]));
                break;
            case "spawnpoint": {
                EntityPlayerMP target = (args.length >= 2)
                    ? getPlayerByName(server, args[1])
                    : requireSenderPlayer(sender);
                gameManager.setSpawnpoint(target);
                break;
            }
            case "spawnpoint_all":
                server.getPlayerList().getPlayers().forEach(gameManager::setSpawnpoint);
                break;
            case "mode":
                if (args.length < 2)
                    throw new CommandException("Usage: /game mode <ffa|tdm|hostage>");
                GameMode mode = parseMode(args[1]);
                gameManager.setGameMode(mode);
                break;
            case "mode_variant":
                if (args.length < 2)
                    throw new CommandException("Usage: /game mode_variant <time|lives|kills>");
                GameMode.Variant variant = parseVariant(args[1]);
                gameManager.setGameModeVariant(variant);
                break;
            case "world":
                handleWorld(args);
                break;
            case "equipment":
                if (args.length < 2)
                    throw new CommandException("Usage: /game equipment <kits|builder>");
                gameManager.setEquipmentMode(parseEquipmentMode(args[1]));
                break;
            case "loadout_system":
                if (args.length < 2)
                    throw new CommandException("Usage: /game loadout_system <flexible|rarity_score>");
                gameManager.setLoadoutSystem(parseLoadoutSystem(args[1]));
                break;
            case "mythics":
                if (args.length < 2)
                    throw new CommandException("Usage: /game mythics <true|false>");
                gameManager.setMythicsEnabled(parseBoolean(args[1]));
                break;
            case "announce_equipment":
                if (args.length < 2)
                    throw new CommandException("Usage: /game announce_equipment <true|false>");
                gameManager.setAnnounceEquipment(parseBoolean(args[1]));
                break;
            case "same_equipment":
                if (args.length < 2)
                    throw new CommandException("Usage: /game same_equipment <true|false>");
                gameManager.setAllowSameEquipment(parseBoolean(args[1]));
                break;
            case "clear_items":
                gameManager.clearDroppedItems();
                break;
            case "scoreboard":
                gameManager.printGameScoreboard();
                break;
            case "teams":
                gameManager.printTeams();
                break;
            default:
                throw new CommandException(getUsage(sender));
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos) {
        if (args.length == 1)
            return getListOfStringsMatchingLastWord(args, isAdmin(sender) ? subcommands : publicSubcommands);

        String subcommand = args[0].toLowerCase();

        if (subcommand.equals("stats"))
            return args.length == 2 ? getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames()) : Collections.emptyList();

        if (!isAdmin(sender)) return Collections.emptyList();

        if (args.length == 2) {
            switch (subcommand) {
                case "kills": case "lives": case "deaths":
                    return getListOfStringsMatchingLastWord(args, "add", "remove", "set");
                case "kill_only_lives": case "item_pickup": case "item_cleanup": case "mythics": case "announce_equipment": case "same_equipment":
                    return getListOfStringsMatchingLastWord(args, "true", "false");
                case "mode":
                    return getListOfStringsMatchingLastWord(args, lowerNames(GameMode.values()));
                case "mode_variant":
                    return getListOfStringsMatchingLastWord(args, lowerNames(GameMode.Variant.values()));
                case "world":
                    return getListOfStringsMatchingLastWord(args, worldOptions());
                case "equipment":
                    return getListOfStringsMatchingLastWord(args,
                        Arrays.stream(EquipmentMode.values()).map(m -> m.id).collect(Collectors.toList()));
                case "loadout_system":
                    return getListOfStringsMatchingLastWord(args,
                        Arrays.stream(LoadoutSystem.values()).map(s -> s.id).collect(Collectors.toList()));
                case "spawnpoint": case "register_kill":
                    return getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames());
            }
        }

        if (args.length == 3) {
            switch (subcommand) {
                case "world":
                    return args[1].equalsIgnoreCase("setup")
                        ? Collections.emptyList()
                        : getListOfStringsMatchingLastWord(args, "true", "false");
                case "kills": case "lives": case "deaths": case "register_kill":
                    return getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames());
            }
        }

        return Collections.emptyList();
    }

    private static List<String> worldOptions() {
        List<String> options = new ArrayList<>(GameManager.worldGamerules());
        options.add("setup");
        return options;
    }

    private void handleWorld(String[] args) throws CommandException {
        String usage = "Usage: /game world <setup|<gamerule> <true|false>>";
        if (args.length < 2) throw new CommandException(usage);

        if (args[1].equalsIgnoreCase("setup")) {
            GameManager.setupWorldSettings();
            return;
        }

        if (args.length < 3) throw new CommandException(usage);
        if (!GameManager.isWorldGamerule(args[1]))
            throw new CommandException("Unknown gamerule! Valid: " + String.join(", ", GameManager.worldGamerules()));

        GameManager.setWorldGamerule(args[1], parseBoolean(args[2]));
    }

    private static List<String> lowerNames(Enum<?>[] values) {
        return Arrays.stream(values).map(e -> e.name().toLowerCase()).collect(Collectors.toList());
    }

    private void handleStatCommand(MinecraftServer server, ICommandSender sender, String type, String[] args) throws CommandException {
        if (args.length < 4)
            throw new CommandException("Usage: /game " + type + " <add|remove|set> <player> <amount>");

        String action = args[1].toLowerCase();
        String playerName = args[2];

        int amount;
        try {
            amount = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            throw new CommandException("Amount must be an integer!");
        }

        EntityPlayerMP player = getPlayerByName(server, playerName);
        PlayerStats stats = GameManager.instance().getStats(player);

        if (stats == null)
            throw new CommandException("Player '" + playerName + "' has no active game stats!");

        switch (type) {
            case "kills":
                modifyStatValue(stats::getKills, stats::setKills, action, amount);
                break;
            case "lives":
                modifyStatValue(stats::getLives, stats::setLives, action, amount);
                break;
            case "deaths":
                modifyStatValue(stats::getDeaths, stats::setDeaths, action, amount);
                break;
        }

        String message = TextUtils.translateColorCodes(String.format(
            "&fUpdated %s's stats: &7%s -> %s = &a%d",
            playerName, action, type, getStatValue(stats, type)
        ));
        sender.sendMessage(new TextComponentString(message));
    }

    private void handleRegisterKill(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length < 2)
            throw new CommandException("Usage: /game register_kill <victim> [killer]");

        EntityPlayerMP victim = getPlayerByName(server, args[1]);

        EntityPlayerMP killer;
        if (args.length >= 3) {
            killer = getPlayerByName(server, args[2]);
        } else if (sender instanceof EntityPlayerMP) {
            killer = (EntityPlayerMP) sender;
        } else {
            throw new CommandException("Console must specify a killer: /game register_kill <victim> <killer>");
        }

        GameManager.instance().onPlayerKill(killer, victim);
    }

    private void modifyStatValue(Supplier<Integer> getter, Consumer<Integer> setter, String statAction, int amount) throws CommandException {
        switch (statAction) {
            case "add":
                setter.accept(getter.get() + amount);
                break;
            case "remove":
                setter.accept(getter.get() - amount);
                break;
            case "set":
                setter.accept(amount);
                break;
            default:
                throw new CommandException("Invalid action! Use the add/remove/set action.");
        }
    }

    private int getStatValue(PlayerStats stats, String statType) {
        switch (statType) {
            case "kills": return stats.getKills();
            case "lives": return stats.getLives();
            case "deaths": return stats.getDeaths();
        }
        return 0;
    }

    private GameMode parseMode(String s) throws CommandException {
        try {
            return GameMode.valueOf(s.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new CommandException("Invalid mode! Valid: ffa, tdm, hostage");
        }
    }

    private GameMode.Variant parseVariant(String s) throws CommandException {
        try {
            return GameMode.Variant.valueOf(s.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new CommandException("Invalid variant! Valid: time, lives, kills");
        }
    }

    private EquipmentMode parseEquipmentMode(String s) throws CommandException {
        return Arrays.stream(EquipmentMode.values())
            .filter(m -> m.id.equalsIgnoreCase(s))
            .findFirst()
            .orElseThrow(() -> new CommandException("Invalid equipment mode! Valid: kits, builder"));
    }

    private LoadoutSystem parseLoadoutSystem(String s) throws CommandException {
        return Arrays.stream(LoadoutSystem.values())
            .filter(m -> m.id.equalsIgnoreCase(s))
            .findFirst()
            .orElseThrow(() -> new CommandException("Invalid loadout system! Valid: flexible, rarity_score"));
    }

    private EntityPlayerMP requireSenderPlayer(ICommandSender sender) throws CommandException {
        if (sender instanceof EntityPlayerMP) return (EntityPlayerMP) sender;
        throw new CommandException("Console must specify a player: /game spawnpoint <player>");
    }

    private EntityPlayerMP getPlayerByName(MinecraftServer server, String name) throws CommandException {
        EntityPlayerMP player = server.getPlayerList().getPlayerByUsername(name);
        if (player == null)
            throw new CommandException("Player '" + name + "' not found or not online!");
        return player;
    }
}
