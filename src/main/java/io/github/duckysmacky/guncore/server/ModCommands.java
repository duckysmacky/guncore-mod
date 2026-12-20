package io.github.duckysmacky.guncore.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.game.EquipmentMode;
import io.github.duckysmacky.guncore.common.game.GameMode;
import io.github.duckysmacky.guncore.common.game.LoadoutSystem;
import io.github.duckysmacky.guncore.common.game.PlayerStats;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.kits.KitGiver;
import io.github.duckysmacky.guncore.server.kits.KitManager;
import io.github.duckysmacky.guncore.server.kits.data.Kit;
import io.github.duckysmacky.guncore.server.menu.MenuManager;
import io.github.duckysmacky.guncore.server.stats.Profiles;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = GuncoreMod.MOD_ID)
public class ModCommands {
    private static final String[] HELP_LINES = {
        "&6&l--- Guncore Commands ---",
        "&f/menu &7- Opens the equipment/game menu",
        "&f/guncore config_reload &7- (ops) Reloads the mod config from disk and refreshes menus",
        "&f/guncore kits <save <id>|list|give <id> [player]|delete <id>> &7- (ops) Manages kits in kits.json",
        "&f/guncore help &7- Shows this list",
        "&f/game start|end|reset|pause &7- Controls the current round",
        "&f/game mode <ffa|tdm|hostage> &7- Sets the game mode",
        "&f/game mode_variant <time|lives|kills> &7- Sets the win condition",
        "&f/game equipment <kits|builder> &7- Switches the equipment selection mode",
        "&f/game loadout_system <flexible|rarity_score> &7- Switches how loadouts are limited",
        "&f/game mythics <true|false> &7- Enables or disables mythic items and kits",
        "&f/game announce_equipment <true|false> &7- Toggles chat announcements for equipment selections",
        "&f/game same_equipment <true|false> &7- Allows or forbids selecting the same item in several build slots",
        "&f/game kills|lives|deaths <add|remove|set> <player> <amount> &7- Edits player stats",
        "&f/game register_kill <victim> [killer] &7- Registers a kill and a death",
        "&f/game kill_only_lives <true|false> &7- Toggles life loss on non-player-caused deaths",
        "&f/game world <gamerule> <true|false> &7- Sets a world gamerule (saved to settings.json)",
        "&f/game world setup &7- Resets world gamerules to defaults and sets up teams",
        "&f/game item_pickup <true|false> &7- Toggles whether players can pick up items",
        "&f/game item_cleanup <true|false> &7- Toggles automatic removal of dropped items and falling blocks",
        "&f/game clear_items &7- Removes all dropped items and falling blocks once",
        "&f/game spawnpoint [player] &7- Sets a spawnpoint, survival mode, and bedrock at the target's location",
        "&f/game spawnpoint_all &7- Same, but for every online player",
        "&f/game scoreboard &7- Prints the scoreboard",
        "&f/game teams &7- Prints team rosters",
        "&f/game stats [player] &7- Opens a player's profile (available to all players)"
    };

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        // mod utilities
        dispatcher.register(Commands.literal("guncore")
            .requires(src -> src.hasPermission(0))
            .then(Commands.literal("config_reload")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> {
                    ConfigManager.instance().load();
                    GameManager.applyWorldSettings(ctx.getSource().getServer());
                    MenuManager.instance().refreshMenu();
                    ctx.getSource().sendSuccess(() -> Component.literal(TextUtils.translateColorCodes("&a&lGuncore config reloaded")), false);
                    return 1;
                })
            )
            .then(Commands.literal("kits")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("list")
                    .executes(ctx -> {
                        KitManager kits = KitManager.instance();
                        if (kits.getIds().isEmpty()) {
                            ctx.getSource().sendSuccess(() -> Component.literal(TextUtils.translateColorCodes("&7No kits defined")), false);
                        } else {
                            String msg = String.format("&aKits (%d): &f%s", kits.getIds().size(), String.join("&7, &f", kits.getIds()));
                            ctx.getSource().sendSuccess(() -> Component.literal(TextUtils.translateColorCodes(msg)), false);
                        }
                        return 1;
                    })
                )
                .then(Commands.literal("save")
                    .then(Commands.argument("id", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String id = StringArgumentType.getString(ctx, "id");
                            KitManager kits = KitManager.instance();
                            boolean exists = kits.find(id).isPresent();
                            kits.put(KitGiver.capture(id, player));
                            String msg = String.format("&a%s kit '%s' from your inventory", exists ? "Updated" : "Created", id);
                            ctx.getSource().sendSuccess(() -> Component.literal(TextUtils.translateColorCodes(msg)), false);
                            return 1;
                        })
                    )
                )
                .then(Commands.literal("give")
                    .then(Commands.argument("id", StringArgumentType.word())
                        .executes(ctx -> giveKitCommand(ctx, ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                            .executes(ctx -> giveKitCommand(ctx, EntityArgument.getPlayer(ctx, "player")))
                        )
                    )
                )
                .then(Commands.literal("delete")
                    .then(Commands.argument("id", StringArgumentType.word())
                        .executes(ctx -> {
                            String id = StringArgumentType.getString(ctx, "id");
                            if (!KitManager.instance().delete(id)) {
                                ctx.getSource().sendFailure(Component.literal("Unknown kit '" + id + "'"));
                                return 0;
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal(TextUtils.translateColorCodes("&aDeleted kit '" + id + "'")), false);
                            return 1;
                        })
                    )
                )
            )
            .then(Commands.literal("help")
                .executes(ctx -> {
                    for (String line : HELP_LINES)
                        ctx.getSource().sendSuccess(() -> Component.literal(TextUtils.translateColorCodes(line)), false);
                    return 1;
                })
            )
        );

        // menu
        dispatcher.register(Commands.literal("menu")
            .requires(source -> source.hasPermission(0))
            .executes(ctx ->  {
                if (ctx.getSource().isPlayer()) {
                    ServerPlayer player = ctx.getSource().getPlayer();
                    MenuManager.instance().getMainMenu().open(player);
                }
                return 1;
            })
        );

        // game control (/game stats is open to everyone; all other subcommands require op level 2)
        dispatcher.register(Commands.literal("game")
            .requires(src -> src.hasPermission(0))
            .then(Commands.literal("stats")
                .executes(ctx -> {
                    Profiles.show(ctx.getSource(), null);
                    return 1;
                })
                .then(Commands.argument("player", StringArgumentType.word())
                    .executes(ctx -> {
                        Profiles.show(ctx.getSource(), StringArgumentType.getString(ctx, "player"));
                        return 1;
                    })
                )
            )
            .then(Commands.literal("start")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> {
                    GameManager.instance().startRound();
                    return 1;
                })
            )
            .then(Commands.literal("end")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> {
                    GameManager.instance().endRound();
                    return 1;
                })
            )
            .then(Commands.literal("reset")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> {
                    GameManager.instance().resetRound();
                    return 1;
                })
            )
            .then(Commands.literal("pause")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> {
                    GameManager.instance().toggleRoundPause();
                    return 1;
                })
            )
            .then(Commands.literal("scoreboard")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> {
                    GameManager.instance().printGameScoreboard();
                    return 1;
                })
            )
            .then(Commands.literal("teams")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> {
                    GameManager.instance().printTeams();
                    return 1;
                })
            )
            .then(Commands.literal("mode")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("mode", StringArgumentType.word())
                    .executes(ctx -> {
                        String arg = StringArgumentType.getString(ctx, "mode");
                        try {
                            GameMode mode = GameMode.valueOf(arg.toUpperCase());
                            GameManager.instance().setGameMode(mode);
                            return 1;
                        } catch (IllegalArgumentException e) {
                            ctx.getSource().sendFailure(Component.literal("Invalid game mode: " + arg));
                            ctx.getSource().sendFailure(Component.literal("Possible values: " + Arrays.toString(GameMode.values())));
                            return 0;
                        }
                    })
                )
            )
            .then(Commands.literal("mode_variant")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("variant", StringArgumentType.word())
                    .executes(ctx -> {
                        String arg = StringArgumentType.getString(ctx, "variant");
                        try {
                            GameMode.Variant variant = GameMode.Variant.valueOf(arg.toUpperCase());
                            GameManager.instance().setGameModeVariant(variant);
                            return 1;
                        } catch (IllegalArgumentException e) {
                            ctx.getSource().sendFailure(Component.literal("Invalid game mode variant: " + arg));
                            ctx.getSource().sendFailure(Component.literal("Possible values: " + Arrays.toString(GameMode.Variant.values())));
                            return 0;
                        }
                    })
                )
            )
            .then(Commands.literal("equipment")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("mode", StringArgumentType.word())
                    .executes(ctx -> {
                        String arg = StringArgumentType.getString(ctx, "mode");
                        EquipmentMode mode = Arrays.stream(EquipmentMode.values())
                            .filter(m -> m.id.equalsIgnoreCase(arg))
                            .findFirst()
                            .orElse(null);
                        if (mode == null) {
                            ctx.getSource().sendFailure(Component.literal("Invalid equipment mode: " + arg));
                            ctx.getSource().sendFailure(Component.literal("Possible values: kits, builder"));
                            return 0;
                        }
                        GameManager.instance().setEquipmentMode(mode);
                        return 1;
                    })
                )
            )
            .then(Commands.literal("loadout_system")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("system", StringArgumentType.word())
                    .executes(ctx -> {
                        String arg = StringArgumentType.getString(ctx, "system");
                        LoadoutSystem system = Arrays.stream(LoadoutSystem.values())
                            .filter(s -> s.id.equalsIgnoreCase(arg))
                            .findFirst()
                            .orElse(null);
                        if (system == null) {
                            ctx.getSource().sendFailure(Component.literal("Invalid loadout system: " + arg));
                            ctx.getSource().sendFailure(Component.literal("Possible values: flexible, rarity_score"));
                            return 0;
                        }
                        GameManager.instance().setLoadoutSystem(system);
                        return 1;
                    })
                )
            )
            .then(Commands.literal("mythics")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("enabled", BoolArgumentType.bool())
                    .executes(ctx -> {
                        GameManager.instance().setMythicsEnabled(BoolArgumentType.getBool(ctx, "enabled"));
                        return 1;
                    })
                )
            )
            .then(Commands.literal("announce_equipment")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("enabled", BoolArgumentType.bool())
                    .executes(ctx -> {
                        GameManager.instance().setAnnounceEquipment(BoolArgumentType.getBool(ctx, "enabled"));
                        return 1;
                    })
                )
            )
            .then(Commands.literal("same_equipment")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("enabled", BoolArgumentType.bool())
                    .executes(ctx -> {
                        GameManager.instance().setAllowSameEquipment(BoolArgumentType.getBool(ctx, "enabled"));
                        return 1;
                    })
                )
            )
            .then(Commands.literal("register_kill")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("victim", EntityArgument.player())
                    .executes(ctx -> registerKill(ctx, ctx.getSource().getPlayer()))
                    .then(Commands.argument("killer", EntityArgument.player())
                        .executes(ctx -> registerKill(ctx, EntityArgument.getPlayer(ctx, "killer")))
                    )
                )
            )
            .then(Commands.literal("kill_only_lives")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("enabled", BoolArgumentType.bool())
                    .executes(ctx -> {
                        GameManager.instance().setKillOnlyLifeLoss(BoolArgumentType.getBool(ctx, "enabled"));
                        return 1;
                    })
                )
            )
            .then(Commands.literal("world")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("setup")
                    .executes(ctx -> {
                        GameManager.setupWorldSettings();
                        return 1;
                    })
                )
                .then(Commands.argument("gamerule", StringArgumentType.word())
                    .then(Commands.argument("enabled", BoolArgumentType.bool())
                        .executes(ctx -> {
                            String rule = StringArgumentType.getString(ctx, "gamerule");
                            if (!GameManager.worldGamerules().contains(rule)) {
                                ctx.getSource().sendFailure(Component.literal("Unknown world gamerule: " + rule));
                                ctx.getSource().sendFailure(Component.literal("Possible values: " + GameManager.worldGamerules()));
                                return 0;
                            }
                            GameManager.setWorldGamerule(rule, BoolArgumentType.getBool(ctx, "enabled"));
                            return 1;
                        })
                    )
                )
            )
            .then(Commands.literal("item_pickup")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("enabled", BoolArgumentType.bool())
                    .executes(ctx -> {
                        GameManager.instance().setItemPickup(BoolArgumentType.getBool(ctx, "enabled"));
                        return 1;
                    })
                )
            )
            .then(Commands.literal("item_cleanup")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("enabled", BoolArgumentType.bool())
                    .executes(ctx -> {
                        GameManager.instance().setItemCleanup(BoolArgumentType.getBool(ctx, "enabled"));
                        return 1;
                    })
                )
            )
            .then(Commands.literal("clear_items")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> {
                    GameManager.instance().clearDroppedItems();
                    ctx.getSource().sendSuccess(() -> Component.literal(TextUtils.translateColorCodes("&aCleared dropped items and falling blocks")), false);
                    return 1;
                })
            )
            .then(Commands.literal("spawnpoint")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> setSpawnpoint(ctx, ctx.getSource().getPlayer()))
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> setSpawnpoint(ctx, EntityArgument.getPlayer(ctx, "player")))
                )
            )
            .then(Commands.literal("spawnpoint_all")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> {
                    ctx.getSource().getServer().getPlayerList().getPlayers().forEach(GameManager.instance()::setSpawnpoint);
                    return 1;
                })
            )
            // kills / lives / deaths <add|remove|set> <player> <amount>
            .then(Commands.literal("kills")
                .requires(src -> src.hasPermission(2))
                .then(makeStatCommand("kills"))
            )
            .then(Commands.literal("lives")
                .requires(src -> src.hasPermission(2))
                .then(makeStatCommand("lives"))
            )
            .then(Commands.literal("deaths")
                .requires(src -> src.hasPermission(2))
                .then(makeStatCommand("deaths"))
            )
        );
    }

    private static int giveKitCommand(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
        String id = StringArgumentType.getString(ctx, "id");
        Kit kit = KitManager.instance().find(id).orElse(null);
        if (kit == null) {
            ctx.getSource().sendFailure(Component.literal("Unknown kit '" + id + "'"));
            return 0;
        }

        KitGiver.give(target, kit);
        EquipmentController.syncInventory(target);
        ctx.getSource().sendSuccess(() -> Component.literal(TextUtils.translateColorCodes(
            String.format("&aGave kit '%s' to %s", id, target.getScoreboardName())
        )), false);
        return 1;
    }

    private static int registerKill(CommandContext<CommandSourceStack> ctx, ServerPlayer killer) throws CommandSyntaxException {
        if (killer == null) {
            ctx.getSource().sendFailure(Component.literal("Console must specify a killer: /game register_kill <victim> <killer>"));
            return 0;
        }

        ServerPlayer victim = EntityArgument.getPlayer(ctx, "victim");
        GameManager.instance().onPlayerKill(killer, victim);
        ctx.getSource().sendSuccess(() -> Component.literal(TextUtils.translateColorCodes("&aRegistered")), false);
        return 1;
    }

    private static int setSpawnpoint(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
        if (target == null) {
            ctx.getSource().sendFailure(Component.literal("Console must specify a player: /game spawnpoint <player>"));
            return 0;
        }

        GameManager.instance().setSpawnpoint(target);
        return 1;
    }

    private static ArgumentBuilder<CommandSourceStack, ?> makeStatCommand(String type) {
        return Commands.argument("action", StringArgumentType.word())
            .then(Commands.argument("player", EntityArgument.player())
                .then(Commands.argument("amount", IntegerArgumentType.integer())
                    .executes(ctx -> handleStatCommand(ctx, type))
                )
            );
    }

    private static int handleStatCommand(CommandContext<CommandSourceStack> ctx, String type) throws CommandSyntaxException {
        String action = StringArgumentType.getString(ctx, "action");
        ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
        int amount = IntegerArgumentType.getInteger(ctx, "amount");

        PlayerStats stats = GameManager.instance().getStats(player);
        if (stats == null) {
            ctx.getSource().sendFailure(Component.literal("Player " + player.getScoreboardName() + " has no stats!"));
            return 0;
        }

        switch (type) {
            case "kills" -> modifyStat(stats::getKills, stats::setKills, action, amount);
            case "lives" -> modifyStat(stats::getLives, stats::setLives, action, amount);
            case "deaths" -> modifyStat(stats::getDeaths, stats::setDeaths, action, amount);
        }

        int updatedValue = getStatValue(stats, type);
        String message = TextUtils.translateColorCodes(String.format(
            "&aUpdated %s's %s stat via %s (%d) -> %d",
            player.getScoreboardName(), type, action, amount, updatedValue
        ));
        ctx.getSource().sendSuccess(() -> Component.literal(message), true);
        return 1;
    }

    private static void modifyStat(Supplier<Integer> getter, Consumer<Integer> setter, String action, int amount) {
        switch (action) {
            case "add" -> setter.accept(getter.get() + amount);
            case "remove" -> setter.accept(getter.get() - amount);
            case "set" -> setter.accept(amount);
        }
    }

    private static int getStatValue(PlayerStats stats, String statType) {
        return switch (statType) {
            case "kills" -> stats.getKills();
            case "lives" -> stats.getLives();
            case "deaths" -> stats.getDeaths();
            default -> 0;
        };
    }
}
