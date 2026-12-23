package io.github.duckysmacky.guncore.server.commands.framework;

/** Execution callback for a leaf or hybrid CommandNode */
@FunctionalInterface
public interface CommandAction {
    void run(CommandContext ctx) throws CommandFailureException;
}
