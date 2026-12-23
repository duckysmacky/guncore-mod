package io.github.duckysmacky.guncore.server.commands.framework;

import net.minecraft.command.ICommandSender;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Tree node representing either a command group (branch), an executable command (leaf), or both */
public final class CommandNode {
    private final String name;
    private String description = "";
    private String detail;
    private String category;
    private Integer permissionLevel;
    private boolean playerOnly;
    private CommandAction action;

    private final Map<String, CommandNode> children = new LinkedHashMap<>();
    private final List<Arg<?>> args = new ArrayList<>();
    private final Set<String> argIds = new HashSet<>();
    private boolean hasOptionalArg;
    private CommandNode parent;

    private CommandNode(String name) {
        this.name = name;
    }

    public static CommandNode literal(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Command name must not be empty");
        }
        return new CommandNode(name.toLowerCase());
    }

    public CommandNode description(String description) {
        this.description = description != null ? description : "";
        return this;
    }

    public CommandNode detail(String detail) {
        this.detail = detail;
        return this;
    }

    public CommandNode category(String category) {
        this.category = category;
        return this;
    }

    public CommandNode permissionLevel(int level) {
        this.permissionLevel = Math.max(0, level);
        return this;
    }

    public CommandNode requireOp(boolean requireOp) {
        this.permissionLevel = requireOp ? 2 : 0;
        return this;
    }

    public CommandNode playerOnly(boolean playerOnly) {
        this.playerOnly = playerOnly;
        return this;
    }

    public CommandNode subcommand(CommandNode child) {
        if (child.name.equals("help")) {
            throw new IllegalArgumentException("'help' is reserved for built-in command help");
        }
        if (children.containsKey(child.name)) {
            throw new IllegalStateException("Duplicate subcommand '" + child.name + "' under '" + name + "'");
        }
        child.parent = this;
        children.put(child.name, child);
        return this;
    }

    public CommandNode arg(Arg<?> arg) {
        if (hasOptionalArg) {
            throw new IllegalStateException("Required argument '" + arg.getId() + "' cannot follow an optional argument");
        }
        addArg(arg);
        return this;
    }

    public CommandNode optionalArg(Arg<?> arg) {
        hasOptionalArg = true;
        addArg(arg.asOptional());
        return this;
    }

    public CommandNode executes(CommandAction action) {
        this.action = action;
        return this;
    }

    private void addArg(Arg<?> arg) {
        if (!argIds.add(arg.getId())) {
            throw new IllegalStateException("Duplicate argument id '" + arg.getId() + "' on '" + name + "'");
        }
        args.add(arg);
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getDetail() {
        return detail;
    }

    public String getCategory() {
        return category;
    }

    public int getEffectivePermissionLevel() {
        if (permissionLevel != null) return permissionLevel;
        return parent != null ? parent.getEffectivePermissionLevel() : 0;
    }

    public boolean isPlayerOnly() {
        return playerOnly;
    }

    public boolean hasExecutor() {
        return action != null;
    }

    public CommandAction getAction() {
        return action;
    }

    public boolean hasSubcommands() {
        return !children.isEmpty();
    }

    public CommandNode getSubcommand(String name) {
        return children.get(name.toLowerCase());
    }

    public Collection<CommandNode> getSubcommands() {
        return Collections.unmodifiableCollection(children.values());
    }

    public List<Arg<?>> getArgs() {
        return Collections.unmodifiableList(args);
    }

    public int getRequiredArgCount() {
        int count = 0;
        for (Arg<?> arg : args) {
            if (!arg.isOptional()) count++;
        }
        return count;
    }

    public boolean canUse(ICommandSender sender, String rootName) {
        int level = getEffectivePermissionLevel();
        return level == 0 || sender.canUseCommand(level, rootName);
    }

    /** True when the sender can execute this node or see at least one subcommand inside it */
    public boolean isVisibleTo(ICommandSender sender, String rootName) {
        if (!canUse(sender, rootName)) return false;
        if (hasExecutor()) return true;

        for (CommandNode child : children.values()) {
            if (child.isVisibleTo(sender, rootName)) return true;
        }
        return false;
    }

    public List<CommandNode> getVisibleSubcommands(ICommandSender sender, String rootName) {
        List<CommandNode> visible = new ArrayList<>();
        for (CommandNode child : children.values()) {
            if (child.isVisibleTo(sender, rootName)) {
                visible.add(child);
            }
        }
        return visible;
    }

    public String formatUsage(List<String> path) {
        StringBuilder sb = new StringBuilder("/").append(String.join(" ", path));
        for (Arg<?> arg : args) {
            sb.append(' ').append(arg.formatUsage());
        }
        return sb.toString();
    }
}
