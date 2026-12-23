package io.github.duckysmacky.guncore.server.commands.framework;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/** Typed positional argument definition backed by Brigadier with parsing, suggestions and help metadata */
public final class Arg<T> {
    @FunctionalInterface
    public interface Extractor<T> {
        T extract(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx, String id)
            throws CommandFailureException, CommandSyntaxException;
    }

    private final String id;
    private final String requiredUsage;
    private final String optionalUsage;
    private final boolean optional;
    private final String description;
    private final ArgumentType<?> argumentType;
    private final Extractor<T> extractor;
    private final SuggestionProvider<CommandSourceStack> suggestions;

    Arg(
        String id,
        String usageLabel,
        boolean optional,
        String description,
        ArgumentType<?> argumentType,
        Extractor<T> extractor,
        SuggestionProvider<CommandSourceStack> suggestions
    ) {
        this(id, "<" + usageLabel + ">", "[" + usageLabel + "]", optional, description, argumentType, extractor, suggestions);
    }

    Arg(
        String id,
        String requiredUsage,
        String optionalUsage,
        boolean optional,
        String description,
        ArgumentType<?> argumentType,
        Extractor<T> extractor,
        SuggestionProvider<CommandSourceStack> suggestions
    ) {
        this.id = id;
        this.requiredUsage = requiredUsage;
        this.optionalUsage = optionalUsage;
        this.optional = optional;
        this.description = description;
        this.argumentType = argumentType;
        this.extractor = extractor;
        this.suggestions = suggestions;
    }

    public String getId() {
        return id;
    }

    public boolean isOptional() {
        return optional;
    }

    public String getDescription() {
        return description;
    }

    public Arg<T> describe(String description) {
        return new Arg<>(id, requiredUsage, optionalUsage, optional, description, argumentType, extractor, suggestions);
    }

    Arg<T> asOptional() {
        return new Arg<>(id, requiredUsage, optionalUsage, true, description, argumentType, extractor, suggestions);
    }

    public String formatUsage() {
        return optional ? optionalUsage : requiredUsage;
    }

    public T extract(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx)
        throws CommandFailureException, CommandSyntaxException {
        return extractor.extract(ctx, id);
    }

    public RequiredArgumentBuilder<CommandSourceStack, ?> buildBrigadier() {
        RequiredArgumentBuilder<CommandSourceStack, ?> builder = Commands.argument(id, argumentType);
        if (suggestions != null) {
            builder.suggests(suggestions);
        }
        return builder;
    }
}
