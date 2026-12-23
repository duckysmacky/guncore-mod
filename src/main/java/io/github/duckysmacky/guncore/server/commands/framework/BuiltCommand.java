package io.github.duckysmacky.guncore.server.commands.framework;

import io.github.duckysmacky.guncore.server.commands.framework.ArgTokenizer.Token;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Forge CommandBase adapter backed by a CommandNode tree with built-in Unix-style help */
public class BuiltCommand extends CommandBase {
    private final CommandNode root;

    public BuiltCommand(CommandNode root) {
        this.root = root;
    }

    @Override
    public String getName() {
        return root.getName();
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/" + root.getName() + " help";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return root.getEffectivePermissionLevel();
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return root.isVisibleTo(sender, root.getName());
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] rawArgs) throws CommandException {
        List<Token> tokens = ArgTokenizer.tokenize(rawArgs);
        List<String> path = new ArrayList<>();
        path.add(root.getName());

        CommandNode current = root;
        int index = 0;

        while (index < tokens.size()) {
            Token token = tokens.get(index);

            if (!token.quoted && token.value.equalsIgnoreCase("help") && index == tokens.size() - 1) {
                requirePermission(current, sender);
                HelpFormatter.sendHelp(sender, root.getName(), current, path);
                return;
            }

            if (!token.quoted) {
                CommandNode child = current.getSubcommand(token.value);
                if (child != null) {
                    current = child;
                    path.add(child.getName());
                    index++;
                    continue;
                }
            }

            break;
        }

        requirePermission(current, sender);

        List<Token> remaining = tokens.subList(index, tokens.size());

        if (remaining.isEmpty()) {
            if (current.hasExecutor() && current.getRequiredArgCount() == 0) {
                runExecutor(server, sender, current, Collections.emptyMap());
            } else {
                HelpFormatter.sendHelp(sender, root.getName(), current, path);
            }
            return;
        }

        if (!current.hasExecutor()) {
            throw new CommandException(
                "Unknown subcommand '" + remaining.get(0).value + "'. Run /" + String.join(" ", path) + " help"
            );
        }

        Map<String, Object> parsed = parseArguments(server, sender, current, path, remaining);
        runExecutor(server, sender, current, parsed);
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] rawArgs, @Nullable BlockPos targetPos) {
        List<Token> tokens = ArgTokenizer.tokenizeForCompletion(rawArgs);
        if (tokens.isEmpty()) return Collections.emptyList();

        CommandNode current = root;
        int index = 0;

        while (index < tokens.size() - 1) {
            if (!current.canUse(sender, root.getName())) return Collections.emptyList();

            Token token = tokens.get(index);
            if (!token.quoted) {
                CommandNode child = current.getSubcommand(token.value);
                if (child != null) {
                    current = child;
                    index++;
                    continue;
                }
            }
            break;
        }

        if (!current.canUse(sender, root.getName())) return Collections.emptyList();

        Token last = tokens.get(tokens.size() - 1);
        int argOffset = (tokens.size() - 1) - index;
        Set<String> candidates = new LinkedHashSet<>();

        if (argOffset == 0 && current.hasSubcommands()) {
            for (CommandNode child : current.getVisibleSubcommands(sender, root.getName())) {
                candidates.add(child.getName());
            }
            candidates.add("help");
        }

        if (current.hasExecutor() && !last.quoted) {
            addArgCompletions(server, sender, current, argOffset, last.value, candidates);
        }

        return filterMatching(candidates, last.value);
    }

    private void addArgCompletions(
        MinecraftServer server,
        ICommandSender sender,
        CommandNode node,
        int argOffset,
        String partial,
        Set<String> candidates
    ) {
        int cursor = 0;
        for (Arg<?> arg : node.getArgs()) {
            int end = cursor + arg.getTokenCount();
            if (argOffset < end) {
                candidates.addAll(arg.complete(server, sender, argOffset - cursor, partial));
                return;
            }
            cursor = end;
        }
    }

    private Map<String, Object> parseArguments(
        MinecraftServer server,
        ICommandSender sender,
        CommandNode node,
        List<String> path,
        List<Token> remaining
    ) throws CommandException {
        Map<String, Object> values = new LinkedHashMap<>();
        int cursor = 0;

        for (Arg<?> arg : node.getArgs()) {
            int needed = arg.getTokenCount();
            int available = remaining.size() - cursor;

            if (available == 0) {
                if (arg.isOptional()) break;
                throw new CommandException("Usage: " + node.formatUsage(path));
            }

            if (available < needed) {
                throw new CommandException("Usage: " + node.formatUsage(path));
            }

            List<String> slice = new ArrayList<>(needed);
            for (int i = 0; i < needed; i++) {
                slice.add(remaining.get(cursor + i).value);
            }

            values.put(arg.getId(), arg.parse(server, sender, slice));
            cursor += needed;
        }

        if (cursor < remaining.size()) {
            throw new CommandException("Too many arguments. Usage: " + node.formatUsage(path));
        }

        return values;
    }

    private void runExecutor(
        MinecraftServer server,
        ICommandSender sender,
        CommandNode node,
        Map<String, Object> parsed
    ) throws CommandException {
        if (node.isPlayerOnly() && !(sender instanceof EntityPlayerMP)) {
            throw new CommandException("Only players can use this command");
        }
        node.getAction().run(new CommandContext(server, sender, parsed));
    }

    private void requirePermission(CommandNode node, ICommandSender sender) throws CommandException {
        if (!node.canUse(sender, root.getName())) {
            throw new CommandException("commands.generic.permission");
        }
    }

    private static List<String> filterMatching(Set<String> candidates, String partial) {
        List<String> matches = new ArrayList<>();
        for (String candidate : candidates) {
            if (CommandBase.doesStringStartWith(partial, candidate)) {
                matches.add(candidate);
            }
        }
        return matches;
    }
}
