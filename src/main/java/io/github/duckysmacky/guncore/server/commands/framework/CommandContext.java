package io.github.duckysmacky.guncore.server.commands.framework;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.Optional;

/** Execution context passed to command actions with typed access to parsed arguments */
public final class CommandContext {
    private final CommandSourceStack source;
    private final Map<String, Object> values;

    public CommandContext(CommandSourceStack source, Map<String, Object> values) {
        this.source = source;
        this.values = values;
    }

    public MinecraftServer getServer() {
        return source.getServer();
    }

    public CommandSourceStack getSource() {
        return source;
    }

    public boolean isPlayer() {
        return source.getPlayer() != null;
    }

    public ServerPlayer requirePlayer() throws CommandFailureException {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            throw new CommandFailureException("Only players can use this command");
        }
        return player;
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String id) {
        if (!values.containsKey(id)) {
            throw new IllegalStateException("Argument '" + id + "' was not provided");
        }
        return (T) values.get(id);
    }

    @SuppressWarnings("unchecked")
    public <T> Optional<T> getOptional(String id) {
        return Optional.ofNullable((T) values.get(id));
    }

    public void reply(String message) {
        reply(Component.literal(message));
    }

    public void reply(Component component) {
        source.sendSuccess(() -> component, false);
    }
}
