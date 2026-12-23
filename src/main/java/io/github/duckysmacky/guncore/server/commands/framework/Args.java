package io.github.duckysmacky.guncore.server.commands.framework;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Factory methods for common command argument types */
public final class Args {
    private static final List<String> BOOLEANS = Arrays.asList("true", "false");

    private Args() {}

    public static Arg<Boolean> bool(String id) {
        return new Arg<>(
            id,
            "true|false",
            1,
            false,
            null,
            (server, sender, tokens) -> CommandBase.parseBoolean(tokens.get(0)),
            (server, sender, idx, partial) -> BOOLEANS
        );
    }

    public static Arg<Integer> integer(String id) {
        return new Arg<>(
            id,
            id,
            1,
            false,
            null,
            (server, sender, tokens) -> {
                try {
                    return Integer.parseInt(tokens.get(0));
                } catch (NumberFormatException e) {
                    throw new CommandException("'" + tokens.get(0) + "' must be an integer");
                }
            },
            null
        );
    }

    public static Arg<String> string(String id) {
        return string(id, Collections::emptyList);
    }

    public static Arg<String> string(String id, Supplier<? extends Collection<String>> suggestions) {
        return new Arg<>(
            id,
            id,
            1,
            false,
            null,
            (server, sender, tokens) -> tokens.get(0),
            (server, sender, idx, partial) -> suggestions.get()
        );
    }

    public static Arg<String> choice(String id, String... options) {
        List<String> valid = Arrays.asList(options);
        String label = String.join("|", valid);

        return new Arg<>(
            id,
            label,
            1,
            false,
            null,
            (server, sender, tokens) -> {
                String raw = tokens.get(0);
                for (String opt : valid) {
                    if (opt.equalsIgnoreCase(raw)) return opt;
                }
                throw new CommandException("Invalid " + id + " '" + raw + "'. Valid: " + String.join(", ", valid));
            },
            (server, sender, idx, partial) -> valid
        );
    }

    public static <E extends Enum<E>> Arg<E> enumArg(String id, Class<E> enumClass) {
        return enumArg(id, enumClass, e -> e.name().toLowerCase());
    }

    public static <E extends Enum<E>> Arg<E> enumArg(String id, Class<E> enumClass, Function<E, String> nameFn) {
        E[] constants = enumClass.getEnumConstants();
        List<String> names = Arrays.stream(constants).map(nameFn).collect(Collectors.toList());
        String label = String.join("|", names);

        return new Arg<>(
            id,
            label,
            1,
            false,
            null,
            (server, sender, tokens) -> {
                String raw = tokens.get(0);
                for (E value : constants) {
                    if (nameFn.apply(value).equalsIgnoreCase(raw)) return value;
                }
                throw new CommandException("Invalid " + id + " '" + raw + "'. Valid: " + String.join(", ", names));
            },
            (server, sender, idx, partial) -> names
        );
    }

    public static Arg<EntityPlayerMP> onlinePlayer(String id) {
        return new Arg<>(
            id,
            id,
            1,
            false,
            null,
            (server, sender, tokens) -> {
                String name = tokens.get(0);
                EntityPlayerMP player = server.getPlayerList().getPlayerByUsername(name);
                if (player == null) {
                    throw new CommandException("Player '" + name + "' not found or not online");
                }
                return player;
            },
            (server, sender, idx, partial) -> Arrays.asList(server.getOnlinePlayerNames())
        );
    }

    /** Player name string with online player tab-completion (also accepts offline players) */
    public static Arg<String> playerName(String id) {
        return new Arg<>(
            id,
            id,
            1,
            false,
            null,
            (server, sender, tokens) -> tokens.get(0),
            (server, sender, idx, partial) -> Arrays.asList(server.getOnlinePlayerNames())
        );
    }

    public static Arg<BlockPos> blockPos(String id) {
        return new Arg<>(
            id,
            "<x> <y> <z>",
            "[<x> <y> <z>]",
            3,
            false,
            null,
            (server, sender, tokens) -> CommandBase.parseBlockPos(sender, tokens.toArray(new String[0]), 0, false),
            null
        );
    }
}
