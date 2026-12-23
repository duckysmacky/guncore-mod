package io.github.duckysmacky.guncore.server.commands.framework;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Compiles a CommandNode tree into a Brigadier command with built-in Unix-style contextual help */
public final class BuiltCommand {
    private BuiltCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandNode root) {
        dispatcher.register(buildNode(root, List.of(root.getName())));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildNode(CommandNode node, List<String> path) {
        List<String> immutablePath = List.copyOf(path);
        LiteralArgumentBuilder<CommandSourceStack> builder = Commands.literal(node.getName())
            .requires(node::isVisibleTo);

        // Built-in `<command> help` works on root, branch groups, and leaf commands
        builder.then(Commands.literal("help")
            .executes(ctx -> {
                HelpFormatter.sendHelp(ctx.getSource(), node, immutablePath);
                return 1;
            })
        );

        // Running with no arguments executes when valid, otherwise shows contextual help
        if (node.hasExecutor() && node.getRequiredArgCount() == 0) {
            builder.executes(ctx -> runExecutor(ctx, node, 0));
        } else {
            builder.executes(ctx -> {
                HelpFormatter.sendHelp(ctx.getSource(), node, immutablePath);
                return 1;
            });
        }

        for (CommandNode child : node.getSubcommands()) {
            List<String> childPath = new ArrayList<>(immutablePath);
            childPath.add(child.getName());
            builder.then(buildNode(child, childPath));
        }

        if (node.hasExecutor() && !node.getArgs().isEmpty()) {
            builder.then(buildArgChain(node, 0));
        }

        return builder;
    }

    private static ArgumentBuilder<CommandSourceStack, ?> buildArgChain(CommandNode node, int index) {
        List<Arg<?>> args = node.getArgs();
        Arg<?> arg = args.get(index);
        ArgumentBuilder<CommandSourceStack, ?> builder = arg.buildBrigadier();

        boolean canStopHere = index == args.size() - 1 || args.get(index + 1).isOptional();
        if (canStopHere) {
            int argCount = index + 1;
            builder.executes(ctx -> runExecutor(ctx, node, argCount));
        }

        if (index + 1 < args.size()) {
            builder.then(buildArgChain(node, index + 1));
        }

        return builder;
    }

    private static int runExecutor(
        com.mojang.brigadier.context.CommandContext<CommandSourceStack> brigadierCtx,
        CommandNode node,
        int providedArgs
    ) throws CommandSyntaxException {
        CommandSourceStack source = brigadierCtx.getSource();
        if (node.isPlayerOnly() && source.getPlayer() == null) {
            source.sendFailure(Component.literal("Only players can use this command"));
            return 0;
        }

        Map<String, Object> parsed = providedArgs == 0 ? Collections.emptyMap() : new LinkedHashMap<>();
        try {
            List<Arg<?>> args = node.getArgs();
            for (int i = 0; i < providedArgs; i++) {
                Arg<?> arg = args.get(i);
                parsed.put(arg.getId(), arg.extract(brigadierCtx));
            }
            node.getAction().run(new CommandContext(source, parsed));
            return 1;
        } catch (CommandFailureException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
    }
}
