package io.github.duckysmacky.guncore.server.commands;

import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.LocationCatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.locations.LocationEntry;
import io.github.duckysmacky.guncore.common.config.catalog.locations.LocationEntry.LocationCoordinates;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.game.EquipmentMode;
import io.github.duckysmacky.guncore.common.game.GameMode;
import io.github.duckysmacky.guncore.common.game.LoadoutSystem;
import io.github.duckysmacky.guncore.common.game.PlayerStats;
import io.github.duckysmacky.guncore.common.network.PacketHandler;
import io.github.duckysmacky.guncore.common.network.packets.OpenMainMenuPacket;
import io.github.duckysmacky.guncore.common.network.packets.RefreshMenuPacket;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.kits.KitManager;
import io.github.duckysmacky.guncore.server.stats.Profiles;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.event.ClickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class GuncoreCommand extends CommandBase {
    private static final String[] SUBCOMMANDS = {
        "menu",
        "stats",
        "help",
        "game",
        "getitemnbt",
        "config_reload",
        "location",
        "kits",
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
        "teams"
    };

    private static final String[] PUBLIC_SUBCOMMANDS = {
        "menu",
        "stats",
        "help"
    };

    private static final String[] GAME_ACTIONS = {
        "start",
        "end",
        "reset",
        "pause"
    };

    private static final String[] HELP_LINES = {
        "&6&l--- Guncore Commands ---",
        "&f/guncore menu &7- Opens the equipment/game menu",
        "&f/guncore stats [player] &7- Opens a player's profile (prints in console)",
        "&f/guncore help &7- Shows this list",
        "&f/guncore game <start|end|reset|pause> &7- (ops) Controls the current round",
        "&f/guncore getitemnbt &7- (ops) Prints the NBT of the held item, usable as nbtData in the catalog",
        "&f/guncore config_reload &7- (ops) Reloads the mod config from disk and refreshes every player's menu",
        "&f/guncore location add <map> <name> [<x> <y> <z>] &7- (ops) Adds a catalog location, at your position if no coordinates are given. Wrap a name with spaces in \"quotes\"",
        "&f/guncore kits save <id> &7- (ops) Saves your inventory as a kit, replacing a kit with the same id",
        "&f/guncore kits list &7- (ops) Lists all kits",
        "&f/guncore kits give <id> [player] &7- (ops) Gives a kit to you or the player",
        "&f/guncore kits delete <id> &7- (ops) Deletes a kit",
        "&f/guncore mode <ffa|tdm|hostage> &7- (ops) Sets the game mode",
        "&f/guncore mode_variant <time|lives|kills> &7- (ops) Sets the win condition",
        "&f/guncore equipment <kits|builder> &7- (ops) Sets the equipment selection system",
        "&f/guncore loadout_system <flexible|rarity_score> &7- (ops) Sets how loadouts are limited",
        "&f/guncore mythics <true|false> &7- (ops) Enables or disables mythic items and kits",
        "&f/guncore announce_equipment <true|false> &7- (ops) Toggles chat announcements for equipment selection",
        "&f/guncore same_equipment <true|false> &7- (ops) Allows or forbids selecting the same item in multiple slots",
        "&f/guncore kills|lives|deaths <add|remove|set> <player> <amount> &7- (ops) Edits player stats",
        "&f/guncore register_kill <victim> [killer] &7- (ops) Registers a kill and a death",
        "&f/guncore world <gamerule> <true|false> &7- (ops) Sets a world gamerule (saved to settings.json)",
        "&f/guncore world setup &7- (ops) Resets world settings to the defaults and applies them",
        "&f/guncore kill_only_lives <true|false> &7- (ops) Toggles life loss on non-player-caused deaths",
        "&f/guncore item_pickup <true|false> &7- (ops) Toggles whether players can pick up items",
        "&f/guncore item_cleanup <true|false> &7- (ops) Toggles periodic removal of dropped items",
        "&f/guncore clear_items &7- (ops) Removes all dropped items and falling blocks",
        "&f/guncore spawnpoint [player] &7- (ops) Sets a spawnpoint, survival mode, and bedrock at the target's location",
        "&f/guncore spawnpoint_all &7- (ops) Same, but for every online player",
        "&f/guncore scoreboard &7- (ops) Prints the scoreboard",
        "&f/guncore teams &7- (ops) Prints team rosters"
    };

    @Override
    public String getName() {
        return "guncore";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        String[] visible = isAdmin(sender) ? SUBCOMMANDS : PUBLIC_SUBCOMMANDS;
        return "/guncore <" + String.join("|", visible) + ">";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true; // checked per subcommand in execute
    }

    private boolean isAdmin(ICommandSender sender) {
        return sender.canUseCommand(2, getName());
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) {
            sender.sendMessage(new TextComponentString(getUsage(sender)));
            return;
        }

        String subcommand = args[0].toLowerCase();

        if (!isAdmin(sender) && !Arrays.asList(PUBLIC_SUBCOMMANDS).contains(subcommand)) {
            throw new CommandException("commands.generic.permission");
        }

        GameManager gameManager = GameManager.instance();

        switch (subcommand) {
            case "menu":
                if (sender instanceof EntityPlayerMP) {
                    PacketHandler.instance().sendTo(new OpenMainMenuPacket(), (EntityPlayerMP) sender);
                }
                break;
            case "stats":
                Profiles.show(server, sender, args.length >= 2 ? args[1] : null);
                break;
            case "help":
                Arrays.stream(HELP_LINES).forEach(line ->
                    sender.sendMessage(new TextComponentString(TextUtils.translateColorCodes(line)))
                );
                break;
            case "game":
                handleGame(gameManager, args);
                break;
            case "getitemnbt":
                handleGetItemNbt(sender);
                break;
            case "config_reload":
                ConfigManager.instance().load();
                KitManager.instance().load();
                GameManager.applyWorldSettings(server);
                GameManager.instance().syncToClients();
                PacketHandler.instance().sendToAll(new RefreshMenuPacket());
                sender.sendMessage(new TextComponentString(TextUtils.translateColorCodes("&aGuncore config reloaded")));
                break;
            case "location":
                addLocation(sender, CommandArgs.tokenize(args));
                break;
            case "kits":
                KitsSubcommand.execute(server, sender, args);
                break;
            case "kills":
            case "lives":
            case "deaths":
                handleStatCommand(server, sender, subcommand, args);
                break;
            case "register_kill":
                handleRegisterKill(server, sender, args);
                break;
            case "kill_only_lives":
                if (args.length < 2)
                    throw new CommandException("Usage: /guncore kill_only_lives <true|false>");
                gameManager.setKillOnlyLifeLoss(parseBoolean(args[1]));
                break;
            case "item_pickup":
                if (args.length < 2)
                    throw new CommandException("Usage: /guncore item_pickup <true|false>");
                gameManager.setItemPickup(parseBoolean(args[1]));
                break;
            case "item_cleanup":
                if (args.length < 2)
                    throw new CommandException("Usage: /guncore item_cleanup <true|false>");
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
                    throw new CommandException("Usage: /guncore mode <ffa|tdm|hostage>");
                gameManager.setGameMode(parseMode(args[1]));
                break;
            case "mode_variant":
                if (args.length < 2)
                    throw new CommandException("Usage: /guncore mode_variant <time|lives|kills>");
                gameManager.setGameModeVariant(parseVariant(args[1]));
                break;
            case "world":
                handleWorld(args);
                break;
            case "equipment":
                if (args.length < 2)
                    throw new CommandException("Usage: /guncore equipment <kits|builder>");
                gameManager.setEquipmentMode(parseEquipmentMode(args[1]));
                break;
            case "loadout_system":
                if (args.length < 2)
                    throw new CommandException("Usage: /guncore loadout_system <flexible|rarity_score>");
                gameManager.setLoadoutSystem(parseLoadoutSystem(args[1]));
                break;
            case "mythics":
                if (args.length < 2)
                    throw new CommandException("Usage: /guncore mythics <true|false>");
                gameManager.setMythicsEnabled(parseBoolean(args[1]));
                break;
            case "announce_equipment":
                if (args.length < 2)
                    throw new CommandException("Usage: /guncore announce_equipment <true|false>");
                gameManager.setAnnounceEquipment(parseBoolean(args[1]));
                break;
            case "same_equipment":
                if (args.length < 2)
                    throw new CommandException("Usage: /guncore same_equipment <true|false>");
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
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, isAdmin(sender) ? SUBCOMMANDS : PUBLIC_SUBCOMMANDS);
        }

        String subcommand = args[0].toLowerCase();

        if (subcommand.equals("stats")) {
            return args.length == 2
                ? getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames())
                : Collections.emptyList();
        }

        if (!isAdmin(sender)) return Collections.emptyList();
        if (subcommand.equals("kits")) {
            return KitsSubcommand.getTabCompletions(server, args);
        }

        if (subcommand.equals("location")) {
            if (args.length == 2) return getListOfStringsMatchingLastWord(args, "add");
            if (args.length == 3 && args[1].equalsIgnoreCase("add")) {
                return getListOfStringsMatchingLastWord(args, ConfigManager.instance().getLocationCatalogManager().getCatalogIds());
            }
            return Collections.emptyList();
        }

        if (args.length == 2) {
            switch (subcommand) {
                case "game":
                    return getListOfStringsMatchingLastWord(args, GAME_ACTIONS);
                case "kills":
                case "lives":
                case "deaths":
                    return getListOfStringsMatchingLastWord(args, "add", "remove", "set");
                case "kill_only_lives":
                case "item_pickup":
                case "item_cleanup":
                case "mythics":
                case "announce_equipment":
                case "same_equipment":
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
                case "spawnpoint":
                case "register_kill":
                    return getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames());
            }
        }

        if (args.length == 3) {
            switch (subcommand) {
                case "world":
                    return args[1].equalsIgnoreCase("setup")
                        ? Collections.emptyList()
                        : getListOfStringsMatchingLastWord(args, "true", "false");
                case "kills":
                case "lives":
                case "deaths":
                case "register_kill":
                    return getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames());
            }
        }

        return Collections.emptyList();
    }

    private void handleGame(GameManager gameManager, String[] args) throws CommandException {
        String usage = "Usage: /guncore game <start|end|reset|pause>";
        if (args.length < 2) throw new CommandException(usage);

        switch (args[1].toLowerCase()) {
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
            default:
                throw new CommandException(usage);
        }
    }

    private void handleGetItemNbt(ICommandSender sender) throws CommandException {
        if (!(sender instanceof EntityPlayerMP)) throw new CommandException("Only players can use this command");

        ItemStack stack = ((EntityPlayerMP) sender).getHeldItemMainhand();
        if (stack.isEmpty()) throw new CommandException("Not holding an item");

        NBTTagCompound tag = stack.getTagCompound();
        String snbt = tag == null ? "none" : tag.toString();
        Object id = stack.getItem().getRegistryName();
        int damage = stack.getMetadata();
        int count = stack.getCount();

        TextComponentString nbtLine = new TextComponentString("§aNBT: §f" + snbt);
        if (tag != null) nbtLine.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, snbt));

        sender.sendMessage(new TextComponentString(
            String.format("§aItem: §f%s §aDamage: §f%d §aCount: §f%d", id, damage, count)
        ));
        sender.sendMessage(nbtLine);
        GuncoreMod.LOGGER.info("[getitemnbt] {}: Item: {} Damage: {} Count: {} NBT: {}", sender.getName(), id, damage, count, snbt);
    }

    /** {@code tokens}: location add <map> <name> [<x> <y> <z>] */
    private void addLocation(ICommandSender sender, List<String> tokens) throws CommandException {
        String usage = "/guncore location add <map> <name> [<x> <y> <z>]";
        boolean hasCoordinates = tokens.size() == 7;
        if ((tokens.size() != 4 && !hasCoordinates) || !tokens.get(1).equalsIgnoreCase("add")) {
            throw new CommandException(usage);
        }

        String map = tokens.get(2);
        String name = tokens.get(3);

        LocationCatalogManager locationManager = ConfigManager.instance().getLocationCatalogManager();
        CatalogManifestEntry manifest = locationManager.getManifest(map);
        if (manifest == null) {
            if (locationManager.isDisabled(map)) throw new CommandException("Map '" + map + "' is disabled");
            throw new CommandException("Unknown map '" + map + "'");
        }
        if (locationManager.findEntry(manifest.getCatalog(), name).isPresent()) {
            throw new CommandException("A location named '" + name + "' already exists on map '" + manifest.getCatalog() + "'");
        }

        BlockPos pos;
        if (hasCoordinates) {
            pos = parseBlockPos(sender, tokens.subList(4, 7).toArray(new String[0]), 0, false);
        } else if (sender instanceof EntityPlayerMP) {
            pos = sender.getPosition();
        } else {
            throw new CommandException("Coordinates are required when not run by a player: " + usage);
        }

        LocationEntry entry = new LocationEntry(
            true, name, new LocationCoordinates(pos.getX(), pos.getY(), pos.getZ()), Collections.emptyList()
        );
        locationManager.appendEntry(manifest.getCatalog(), entry);
        PacketHandler.instance().sendToAll(new RefreshMenuPacket());

        sender.sendMessage(new TextComponentString(TextUtils.translateColorCodes(String.format(
            "&aAdded location '%s' on map '%s' at (%d, %d, %d)", name, manifest.getCatalog(), pos.getX(), pos.getY(), pos.getZ()
        ))));
    }

    private static List<String> worldOptions() {
        List<String> options = new ArrayList<>(GameManager.worldGamerules());
        options.add("setup");
        return options;
    }

    private void handleWorld(String[] args) throws CommandException {
        String usage = "Usage: /guncore world <setup|<gamerule> <true|false>>";
        if (args.length < 2) throw new CommandException(usage);

        if (args[1].equalsIgnoreCase("setup")) {
            GameManager.setupWorldSettings();
            return;
        }

        if (args.length < 3) throw new CommandException(usage);
        if (!GameManager.isWorldGamerule(args[1])) {
            throw new CommandException("Unknown gamerule! Valid: " + String.join(", ", GameManager.worldGamerules()));
        }

        GameManager.setWorldGamerule(args[1], parseBoolean(args[2]));
    }

    private static List<String> lowerNames(Enum<?>[] values) {
        return Arrays.stream(values).map(e -> e.name().toLowerCase()).collect(Collectors.toList());
    }

    private void handleStatCommand(MinecraftServer server, ICommandSender sender, String type, String[] args) throws CommandException {
        if (args.length < 4) {
            throw new CommandException("Usage: /guncore " + type + " <add|remove|set> <player> <amount>");
        }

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

        if (stats == null) {
            throw new CommandException("Player '" + playerName + "' has no active game stats!");
        }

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
        if (args.length < 2) {
            throw new CommandException("Usage: /guncore register_kill <victim> [killer]");
        }

        EntityPlayerMP victim = getPlayerByName(server, args[1]);

        EntityPlayerMP killer;
        if (args.length >= 3) {
            killer = getPlayerByName(server, args[2]);
        } else if (sender instanceof EntityPlayerMP) {
            killer = (EntityPlayerMP) sender;
        } else {
            throw new CommandException("Console must specify a killer: /guncore register_kill <victim> <killer>");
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
        throw new CommandException("Console must specify a player: /guncore spawnpoint <player>");
    }

    private EntityPlayerMP getPlayerByName(MinecraftServer server, String name) throws CommandException {
        EntityPlayerMP player = server.getPlayerList().getPlayerByUsername(name);
        if (player == null) {
            throw new CommandException("Player '" + name + "' not found or not online!");
        }
        return player;
    }
}
