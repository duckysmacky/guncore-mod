package io.github.duckysmacky.guncore.server.commands.framework;

import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;

import java.util.Map;
import java.util.Optional;

/** Execution context passed to command handlers */
public final class CommandContext {
    private final MinecraftServer server;
    private final ICommandSender sender;
    private final Map<String, Object> arguments;

    CommandContext(MinecraftServer server, ICommandSender sender, Map<String, Object> arguments) {
        this.server = server;
        this.sender = sender;
        this.arguments = arguments;
    }

    public MinecraftServer getServer() {
        return server;
    }

    public ICommandSender getSender() {
        return sender;
    }

    public boolean isPlayer() {
        return sender instanceof EntityPlayerMP;
    }

    public EntityPlayerMP requirePlayer() throws CommandException {
        if (sender instanceof EntityPlayerMP) return (EntityPlayerMP) sender;
        throw new CommandException("Only players can use this command");
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String id) {
        return (T) arguments.get(id);
    }

    @SuppressWarnings("unchecked")
    public <T> Optional<T> getOptional(String id) {
        return Optional.ofNullable((T) arguments.get(id));
    }

    public void reply(ITextComponent component) {
        sender.sendMessage(component);
    }

    public void reply(String message) {
        sender.sendMessage(new TextComponentString(message));
    }

    public void reply(String message, TextFormatting color) {
        TextComponentString component = new TextComponentString(message);
        component.getStyle().setColor(color);
        sender.sendMessage(component);
    }
}
