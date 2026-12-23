package io.github.duckysmacky.guncore.server.commands.framework;

import net.minecraft.command.ICommandSender;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Renders Unix-style contextual help for any CommandNode with styled, interactive chat components */
public final class HelpFormatter {
    private HelpFormatter() {}

    public static void sendHelp(ICommandSender sender, String rootName, CommandNode node, List<String> path) {
        String commandPath = "/" + String.join(" ", path);
        List<CommandNode> visibleChildren = node.getVisibleSubcommands(sender, rootName);

        sender.sendMessage(header(commandPath));

        if (!node.getDescription().isEmpty()) {
            sender.sendMessage(styled(node.getDescription(), TextFormatting.GRAY, false, true));
        }

        if (node.hasExecutor()) {
            sendLeafDetails(sender, node, commandPath);
        }

        if (!visibleChildren.isEmpty()) {
            if (node.hasExecutor()) {
                sender.sendMessage(styled("Subcommands:", TextFormatting.YELLOW, true, false));
            }
            sendSubcommandList(sender, visibleChildren, commandPath, node.hasExecutor());
        }

        if (!visibleChildren.isEmpty()) {
            sender.sendMessage(footerTip(commandPath));
        }
    }

    private static void sendLeafDetails(ICommandSender sender, CommandNode node, String commandPath) {
        ITextComponent usageLine = styled("Usage: ", TextFormatting.GOLD, false, false);
        usageLine.appendSibling(formatCommandSyntax(commandPath, node.getArgs(), TextFormatting.WHITE));

        String suggest = node.getArgs().isEmpty() ? commandPath : commandPath + " ";
        usageLine.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, suggest));
        usageLine.getStyle().setHoverEvent(new HoverEvent(
            HoverEvent.Action.SHOW_TEXT,
            styled("Click to fill command in chat", TextFormatting.GRAY, false, true)
        ));
        sender.sendMessage(usageLine);
        sender.sendMessage(accessLine(node));

        List<Arg<?>> describedArgs = new ArrayList<>();
        for (Arg<?> arg : node.getArgs()) {
            if (arg.getDescription() != null && !arg.getDescription().isEmpty()) {
                describedArgs.add(arg);
            }
        }

        if (!describedArgs.isEmpty()) {
            sender.sendMessage(styled("Arguments:", TextFormatting.YELLOW, true, false));
            for (Arg<?> arg : describedArgs) {
                ITextComponent line = styled("  ", TextFormatting.GRAY, false, false);
                line.appendSibling(styled(
                    arg.formatUsage(),
                    arg.isOptional() ? TextFormatting.GRAY : TextFormatting.YELLOW,
                    false,
                    false
                ));
                line.appendSibling(styled(" - ", TextFormatting.DARK_GRAY, false, false));
                line.appendSibling(styled(arg.getDescription(), TextFormatting.GRAY, false, false));
                sender.sendMessage(line);
            }
        }

        if (node.getDetail() != null && !node.getDetail().isEmpty()) {
            ITextComponent note = styled("Note: ", TextFormatting.DARK_AQUA, false, true);
            note.appendSibling(styled(node.getDetail(), TextFormatting.GRAY, false, true));
            sender.sendMessage(note);
        }
    }

    private static void sendSubcommandList(ICommandSender sender, List<CommandNode> children, String parentPath, boolean indentAlways) {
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
                sender.sendMessage(styled(entry.getKey(), TextFormatting.YELLOW, true, false));
            }
            for (CommandNode child : entry.getValue()) {
                sender.sendMessage(formatSubcommandEntry(parentPath, child, indent));
            }
        }
    }

    private static ITextComponent formatSubcommandEntry(String parentPath, CommandNode child, String indent) {
        String childPath = parentPath + " " + child.getName();
        boolean isBranch = child.hasSubcommands();

        ITextComponent line = styled(indent, TextFormatting.WHITE, false, false);

        if (isBranch) {
            line.appendSibling(styled(childPath, TextFormatting.AQUA, false, false));
            line.appendSibling(styled(" <...>", TextFormatting.DARK_AQUA, false, false));
        } else {
            line.appendSibling(formatCommandSyntax(childPath, child.getArgs(), TextFormatting.WHITE));
        }

        if (!child.getDescription().isEmpty()) {
            line.appendSibling(styled(" - ", TextFormatting.DARK_GRAY, false, false));
            line.appendSibling(styled(child.getDescription(), TextFormatting.GRAY, false, false));
        }

        if (isBranch) {
            line.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, childPath + " help"));
            line.getStyle().setHoverEvent(new HoverEvent(
                HoverEvent.Action.SHOW_TEXT,
                buildBranchHover(childPath, child)
            ));
        } else {
            String suggest = child.getArgs().isEmpty() ? childPath : childPath + " ";
            line.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, suggest));
            line.getStyle().setHoverEvent(new HoverEvent(
                HoverEvent.Action.SHOW_TEXT,
                buildLeafHover(childPath, child)
            ));
        }

        return line;
    }

    private static ITextComponent buildBranchHover(String childPath, CommandNode child) {
        ITextComponent hover = styled(childPath, TextFormatting.AQUA, true, false);
        if (!child.getDescription().isEmpty()) {
            hover.appendSibling(styled("\n" + child.getDescription(), TextFormatting.WHITE, false, false));
        }
        hover.appendSibling(styled("\n", TextFormatting.GRAY, false, false));
        hover.appendSibling(accessBadge(child));
        hover.appendSibling(styled("\nClick to view subcommands", TextFormatting.GRAY, false, true));
        return hover;
    }

    private static ITextComponent buildLeafHover(String childPath, CommandNode child) {
        ITextComponent hover = styled(childPath, TextFormatting.GOLD, true, false);
        if (!child.getDescription().isEmpty()) {
            hover.appendSibling(styled("\n" + child.getDescription(), TextFormatting.WHITE, false, false));
        }
        hover.appendSibling(styled("\n", TextFormatting.GRAY, false, false));
        hover.appendSibling(accessBadge(child));
        hover.appendSibling(styled("\nClick to fill in chat, or run " + childPath + " help", TextFormatting.GRAY, false, true));
        return hover;
    }

    private static ITextComponent formatCommandSyntax(String commandPath, List<Arg<?>> args, TextFormatting nameColor) {
        ITextComponent component = styled(commandPath, nameColor, false, false);
        for (Arg<?> arg : args) {
            TextFormatting argColor = arg.isOptional() ? TextFormatting.GRAY : TextFormatting.YELLOW;
            component.appendSibling(styled(" " + arg.formatUsage(), argColor, false, false));
        }
        return component;
    }

    private static ITextComponent accessLine(CommandNode node) {
        ITextComponent line = styled("Access: ", TextFormatting.GOLD, false, false);
        line.appendSibling(accessBadge(node));
        return line;
    }

    private static ITextComponent accessBadge(CommandNode node) {
        int level = node.getEffectivePermissionLevel();
        ITextComponent badge = level == 0
            ? styled("Everyone", TextFormatting.GREEN, false, false)
            : styled("Op (level " + level + ")", TextFormatting.RED, false, false);

        if (node.isPlayerOnly()) {
            badge.appendSibling(styled(" (players only)", TextFormatting.GRAY, false, true));
        }
        return badge;
    }

    private static ITextComponent header(String title) {
        ITextComponent component = styled("--- ", TextFormatting.DARK_GRAY, false, false);
        component.appendSibling(styled(title, TextFormatting.GOLD, true, false));
        component.appendSibling(styled(" ---", TextFormatting.DARK_GRAY, false, false));
        return component;
    }

    private static ITextComponent footerTip(String commandPath) {
        ITextComponent tip = styled("Tip: ", TextFormatting.DARK_GRAY, false, true);
        tip.appendSibling(styled("Click a command, or run ", TextFormatting.DARK_GRAY, false, true));
        tip.appendSibling(styled(commandPath + " <subcommand> help", TextFormatting.GRAY, false, true));
        return tip;
    }

    private static ITextComponent styled(String text, TextFormatting color, boolean bold, boolean italic) {
        TextComponentString component = new TextComponentString(text);
        component.getStyle().setColor(color);
        if (bold) component.getStyle().setBold(true);
        if (italic) component.getStyle().setItalic(true);
        return component;
    }
}
