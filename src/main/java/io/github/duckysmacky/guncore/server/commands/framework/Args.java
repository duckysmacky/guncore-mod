package io.github.duckysmacky.guncore.server.commands.framework;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** Factory methods for common Brigadier-backed command argument types */
public final class Args {
    private Args() {}

    public static Arg<Boolean> bool(String id) {
        return new Arg<>(
            id,
            "true|false",
            false,
            null,
            BoolArgumentType.bool(),
            BoolArgumentType::getBool,
            null
        );
    }

    public static Arg<Integer> integer(String id) {
        return new Arg<>(
            id,
            id,
            false,
            null,
            IntegerArgumentType.integer(),
            IntegerArgumentType::getInteger,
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
            false,
            null,
            StringArgumentType.word(),
            StringArgumentType::getString,
            (ctx, builder) -> SharedSuggestionProvider.suggest(suggestions.get(), builder)
        );
    }

    /** Single word or double-quoted string with spaces (e.g. "Main Spawn") */
    public static Arg<String> quotedString(String id) {
        return new Arg<>(
            id,
            id,
            false,
            null,
            StringArgumentType.string(),
            StringArgumentType::getString,
            null
        );
    }

    public static Arg<String> choice(String id, String... options) {
        List<String> valid = List.of(options);
        String label = String.join("|", valid);

        return new Arg<>(
            id,
            label,
            false,
            null,
            StringArgumentType.word(),
            (ctx, name) -> {
                String raw = StringArgumentType.getString(ctx, name);
                for (String opt : valid) {
                    if (opt.equalsIgnoreCase(raw)) return opt;
                }
                throw new CommandFailureException("Invalid " + id + " '" + raw + "'. Valid: " + String.join(", ", valid));
            },
            (ctx, builder) -> SharedSuggestionProvider.suggest(valid, builder)
        );
    }

    public static <E extends Enum<E>> Arg<E> enumArg(String id, Class<E> enumClass) {
        return enumArg(id, enumClass, e -> e.name().toLowerCase());
    }

    public static <E extends Enum<E>> Arg<E> enumArg(String id, Class<E> enumClass, Function<E, String> nameFn) {
        E[] constants = enumClass.getEnumConstants();
        List<String> names = Arrays.stream(constants).map(nameFn).toList();
        String label = String.join("|", names);

        return new Arg<>(
            id,
            label,
            false,
            null,
            StringArgumentType.word(),
            (ctx, name) -> {
                String raw = StringArgumentType.getString(ctx, name);
                for (E value : constants) {
                    if (nameFn.apply(value).equalsIgnoreCase(raw)) return value;
                }
                throw new CommandFailureException("Invalid " + id + " '" + raw + "'. Valid: " + String.join(", ", names));
            },
            (ctx, builder) -> SharedSuggestionProvider.suggest(names, builder)
        );
    }

    public static Arg<ServerPlayer> onlinePlayer(String id) {
        return new Arg<>(
            id,
            id,
            false,
            null,
            EntityArgument.player(),
            EntityArgument::getPlayer,
            null
        );
    }

    /** Player name string with online player tab-completion (also accepts offline players) */
    public static Arg<String> playerName(String id) {
        return new Arg<>(
            id,
            id,
            false,
            null,
            StringArgumentType.word(),
            StringArgumentType::getString,
            (ctx, builder) -> SharedSuggestionProvider.suggest(ctx.getSource().getServer().getPlayerNames(), builder)
        );
    }

    public static Arg<BlockPos> blockPos(String id) {
        return new Arg<>(
            id,
            "<x> <y> <z>",
            "[<x> <y> <z>]",
            false,
            null,
            BlockPosArgument.blockPos(),
            BlockPosArgument::getBlockPos,
            null
        );
    }
}
