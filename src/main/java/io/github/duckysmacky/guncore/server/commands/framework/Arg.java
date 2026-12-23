package io.github.duckysmacky.guncore.server.commands.framework;

import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

/** Typed positional argument definition with parsing, tab completion and help metadata */
public final class Arg<T> {
    @FunctionalInterface
    public interface Parser<T> {
        T parse(MinecraftServer server, ICommandSender sender, List<String> tokens) throws CommandException;
    }

    @FunctionalInterface
    public interface Completer {
        Collection<String> complete(MinecraftServer server, ICommandSender sender, int tokenIndex, String partial);
    }

    private final String id;
    private final String requiredUsage;
    private final String optionalUsage;
    private final int tokenCount;
    private final boolean optional;
    private final String description;
    private final Parser<T> parser;
    private final Completer completer;

    Arg(String id, String usageLabel, int tokenCount, boolean optional, String description, Parser<T> parser, Completer completer) {
        this(id, "<" + usageLabel + ">", "[" + usageLabel + "]", tokenCount, optional, description, parser, completer);
    }

    Arg(String id, String requiredUsage, String optionalUsage, int tokenCount, boolean optional, String description, Parser<T> parser, Completer completer) {
        this.id = id;
        this.requiredUsage = requiredUsage;
        this.optionalUsage = optionalUsage;
        this.tokenCount = tokenCount;
        this.optional = optional;
        this.description = description;
        this.parser = parser;
        this.completer = completer;
    }

    public String getId() {
        return id;
    }

    public int getTokenCount() {
        return tokenCount;
    }

    public boolean isOptional() {
        return optional;
    }

    public String getDescription() {
        return description;
    }

    public Arg<T> describe(String description) {
        return new Arg<>(id, requiredUsage, optionalUsage, tokenCount, optional, description, parser, completer);
    }

    Arg<T> asOptional() {
        return new Arg<>(id, requiredUsage, optionalUsage, tokenCount, true, description, parser, completer);
    }

    public String formatUsage() {
        return optional ? optionalUsage : requiredUsage;
    }

    public T parse(MinecraftServer server, ICommandSender sender, List<String> tokens) throws CommandException {
        return parser.parse(server, sender, tokens);
    }

    public Collection<String> complete(MinecraftServer server, ICommandSender sender, int tokenIndex, String partial) {
        if (completer == null) return Collections.emptyList();
        Collection<String> result = completer.complete(server, sender, tokenIndex, partial);
        return result != null ? result : Collections.emptyList();
    }
}
