package io.github.duckysmacky.guncore.server.commands.framework;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Renders Unix-style contextual help for any CommandNode with styled, interactive chat components */
public final class HelpFormatter {
    private HelpFormatter() {}

    public static void sendHelp(CommandSourceStack source, CommandNode node, List<String> path) {
        String commandPath = "/" + String.join(" ", path);
        List<CommandNode> visibleChildren = node.getVisibleSubcommands(source);

        send(source, header(commandPath));

        if (!node.getDescription().isEmpty()) {
            send(source, styled(node.getDescription(), ChatFormatting.GRAY, false, true));
        }

        if (node.hasExecutor()) {
            sendLeafDetails(source, node, commandPath);
        }

        if (!visibleChildren.isEmpty()) {
            if (node.hasExecutor()) {
                send(source, styled("Subcommands:", ChatFormatting.YELLOW, true, false));
            }
            sendSubcommandList(source, visibleChildren, commandPath, node.hasExecutor());
            send(source, footerTip(commandPath));
        }
    }

    private static void sendLeafDetails(CommandSourceStack source, CommandNode node, String commandPath) {
        String suggest = node.getArgs().isEmpty() ? commandPath : commandPath + " ";
        MutableComponent usageLine = styled("Usage: ", ChatFormatting.GOLD, false, false)
            .append(formatCommandSyntax(commandPath, node.getArgs(), ChatFormatting.WHITE))
            .withStyle(style -> style
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, suggest))
                .withHoverEvent(new HoverEvent(
                    HoverEvent.Action.SHOW_TEXT,
                    styled("Click to fill command in chat", ChatFormatting.GRAY, false, true)
                ))
            );

        send(source, usageLine);
        send(source, accessLine(node));

        List<Arg<?>> describedArgs = new ArrayList<>();
        for (Arg<?> arg : node.getArgs()) {
            if (arg.getDescription() != null && !arg.getDescription().isEmpty()) {
                describedArgs.add(arg);
            }
        }

        if (!describedArgs.isEmpty()) {
            send(source, styled("Arguments:", ChatFormatting.YELLOW, true, false));
            for (Arg<?> arg : describedArgs) {
                MutableComponent line = styled("  ", ChatFormatting.GRAY, false, false)
                    .append(styled(
                        arg.formatUsage(),
                        arg.isOptional() ? ChatFormatting.GRAY : ChatFormatting.YELLOW,
                        false,
                        false
                    ))
                    .append(styled(" - ", ChatFormatting.DARK_GRAY, false, false))
                    .append(styled(arg.getDescription(), ChatFormatting.GRAY, false, false));
                send(source, line);
            }
        }

        if (node.getDetail() != null && !node.getDetail().isEmpty()) {
            MutableComponent note = styled("Note: ", ChatFormatting.DARK_AQUA, false, true)
                .append(styled(node.getDetail(), ChatFormatting.GRAY, false, true));
            send(source, note);
        }
    }

    private static void sendSubcommandList(CommandSourceStack source, List<CommandNode> children, String parentPath, boolean indentAlways) {
        Map<String, List<CommandNode>> grouped = new LinkedHashMap<>();
        boolean hasCategories = false;

        for (CommandNode child : children) {
            String cat = child.getCategory();
            if (cat != null && !cat.isEmpty()) hasCategories = true;
            grouped.computeIfAbsent(cat != null ? cat : "", k -> new ArrayList<>()).add(child);
        }

        boolean showHeaders = hasCategories && grouped.size() > 1;
        String indent = (showHeaders || indentAlways) ? "  " : "";

        for (Map.Entry<String, List<CommandNode>> entry : grouped.entrySet()) {
            if (showHeaders && !entry.getKey().isEmpty()) {
                send(source, styled(entry.getKey(), ChatFormatting.YELLOW, true, false));
            }
            for (CommandNode child : entry.getValue()) {
                send(source, formatSubcommandEntry(parentPath, child, indent));
            }
        }
    }

    private static MutableComponent formatSubcommandEntry(String parentPath, CommandNode child, String indent) {
        String childPath = parentPath + " " + child.getName();
        boolean isBranch = child.hasSubcommands();

        MutableComponent line = styled(indent, ChatFormatting.WHITE, false, false);

        if (isBranch) {
            line.append(styled(childPath, ChatFormatting.AQUA, false, false));
            line.append(styled(" <...>", ChatFormatting.DARK_AQUA, false, false));
        } else {
            line.append(formatCommandSyntax(childPath, child.getArgs(), ChatFormatting.WHITE));
        }

        if (!child.getDescription().isEmpty()) {
            line.append(styled(" - ", ChatFormatting.DARK_GRAY, false, false));
            line.append(styled(child.getDescription(), ChatFormatting.GRAY, false, false));
        }

        if (isBranch) {
            line.withStyle(style -> style
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, childPath + " help"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, buildBranchHover(childPath, child)))
            );
        } else {
            String suggest = child.getArgs().isEmpty() ? childPath : childPath + " ";
            line.withStyle(style -> style
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, suggest))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, buildLeafHover(childPath, child)))
            );
        }

        return line;
    }

    private static MutableComponent buildBranchHover(String childPath, CommandNode child) {
        MutableComponent hover = styled(childPath, ChatFormatting.AQUA, true, false);
        if (!child.getDescription().isEmpty()) {
            hover.append(styled("\n" + child.getDescription(), ChatFormatting.WHITE, false, false));
        }
        hover.append(styled("\n", ChatFormatting.GRAY, false, false));
        hover.append(accessBadge(child));
        hover.append(styled("\nClick to view subcommands", ChatFormatting.GRAY, false, true));
        return hover;
    }

    private static MutableComponent buildLeafHover(String childPath, CommandNode child) {
        MutableComponent hover = styled(childPath, ChatFormatting.GOLD, true, false);
        if (!child.getDescription().isEmpty()) {
            hover.append(styled("\n" + child.getDescription(), ChatFormatting.WHITE, false, false));
        }
        hover.append(styled("\n", ChatFormatting.GRAY, false, false));
        hover.append(accessBadge(child));
        hover.append(styled("\nClick to fill in chat, or run " + childPath + " help", ChatFormatting.GRAY, false, true));
        return hover;
    }

    private static MutableComponent formatCommandSyntax(String commandPath, List<Arg<?>> args, ChatFormatting nameColor) {
        MutableComponent component = styled(commandPath, nameColor, false, false);
        for (Arg<?> arg : args) {
            ChatFormatting argColor = arg.isOptional() ? ChatFormatting.GRAY : ChatFormatting.YELLOW;
            component.append(styled(" " + arg.formatUsage(), argColor, false, false));
        }
        return component;
    }

    private static MutableComponent accessLine(CommandNode node) {
        return styled("Access: ", ChatFormatting.GOLD, false, false).append(accessBadge(node));
    }

    private static MutableComponent accessBadge(CommandNode node) {
        int level = node.getEffectivePermissionLevel();
        MutableComponent badge = level == 0
            ? styled("Everyone", ChatFormatting.GREEN, false, false)
            : styled("Op (level " + level + ")", ChatFormatting.RED, false, false);

        if (node.isPlayerOnly()) {
            badge.append(styled(" (players only)", ChatFormatting.GRAY, false, true));
        }
        return badge;
    }

    private static MutableComponent header(String title) {
        return styled("--- ", ChatFormatting.DARK_GRAY, false, false)
            .append(styled(title, ChatFormatting.GOLD, true, false))
            .append(styled(" ---", ChatFormatting.DARK_GRAY, false, false));
    }

    private static MutableComponent footerTip(String commandPath) {
        return styled("Tip: ", ChatFormatting.DARK_GRAY, false, true)
            .append(styled("Click a command, or run ", ChatFormatting.DARK_GRAY, false, true))
            .append(styled(commandPath + " <subcommand> help", ChatFormatting.GRAY, false, true));
    }

    private static MutableComponent styled(String text, ChatFormatting color, boolean bold, boolean italic) {
        return Component.literal(text).withStyle(Style.EMPTY.withColor(color).withBold(bold).withItalic(italic));
    }

    private static void send(CommandSourceStack source, Component component) {
        source.sendSuccess(() -> component, false);
    }
}
