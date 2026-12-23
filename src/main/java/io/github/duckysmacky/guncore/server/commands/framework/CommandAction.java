package io.github.duckysmacky.guncore.server.commands.framework;

import net.minecraft.command.CommandException;

@FunctionalInterface
public interface CommandAction {
    void run(CommandContext ctx) throws CommandException;
}
