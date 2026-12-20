package io.github.duckysmacky.guncore.server.game;

import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.MenuManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.IntConsumer;

/**
 * A question asked to a player in chat. While a player has a prompt open, their next chat messages are treated as
 * answers and never shown to anyone else; {@code cancel} aborts it.
 */
public final class ChatPrompt {
    private static final Map<String, Function<ServerPlayer, ChatPrompt>> registered = new HashMap<>();
    private static final Map<UUID, ChatPrompt> open = new ConcurrentHashMap<>();

    private final String question;
    private final Function<String, String> onAnswer;
    private final List<String> details = new ArrayList<>();
    private boolean reopenMenu = true;

    /**
     * @param question what the player is asked, may use color codes
     * @param onAnswer gets the trimmed answer; returns an error message to ask again, or null if the answer was accepted
     */
    public ChatPrompt(String question, Function<String, String> onAnswer) {
        this.question = question;
        this.onAnswer = onAnswer;
    }

    /** A prompt for a whole number from min to max */
    public static ChatPrompt integer(String question, int min, int max, IntConsumer onValid) {
        return new ChatPrompt(question, answer -> {
            try {
                int amount = Integer.parseInt(answer);
                if (amount >= min && amount <= max) {
                    onValid.accept(amount);
                    return null;
                }
            } catch (NumberFormatException ignored) {}

            return String.format("Enter a whole number from %d to %d", min, max);
        }).withDetail(String.format("A whole number from &f%d &7to &f%d", min, max));
    }

    /** Adds a line shown under the question, gray unless colored */
    public ChatPrompt withDetail(String line) {
        details.add(line);
        return this;
    }

    /** Formats a list of possible answers */
    public static String options(Collection<String> options) {
        return "&f" + String.join("&7, &f", options);
    }

    /** Don't bring the player's menu back once the prompt is done */
    public ChatPrompt withoutMenuReopen() {
        this.reopenMenu = false;
        return this;
    }

    public static void register(String id, Function<ServerPlayer, ChatPrompt> factory) {
        registered.put(id, factory);
    }

    public static void start(ServerPlayer player, String id) {
        Function<ServerPlayer, ChatPrompt> factory = registered.get(id);
        if (factory == null) {
            GuncoreMod.LOGGER.warn("[ChatPrompt] Unknown prompt '{}' requested by {}", id, player.getScoreboardName());
            return;
        }

        start(player, factory.apply(player));
    }

    public static void start(ServerPlayer player, ChatPrompt prompt) {
        open.put(player.getUUID(), prompt);
        send(player, "&6&l> &e" + prompt.question);
        prompt.details.forEach(line -> send(player, "&7  " + line));
        send(player, "&7  Type the answer in chat, or &fcancel &7to abort");
    }

    public static void clear(ServerPlayer player) {
        open.remove(player.getUUID());
    }

    public static boolean hasOpenPrompt(ServerPlayer player) {
        return open.containsKey(player.getUUID());
    }

    /**
     * Handles a chat message of a player; returns true if it was a prompt answer and must not be broadcast.
     * Executes state updates and menu reopen on the main server thread.
     */
    public static boolean handleChat(ServerPlayer player, String message) {
        ChatPrompt prompt = open.get(player.getUUID());
        if (prompt == null) return false;

        String answer = message.trim();
        player.server.execute(() -> processAnswer(player, prompt, answer));
        return true;
    }

    private static void processAnswer(ServerPlayer player, ChatPrompt prompt, String answer) {
        if (open.get(player.getUUID()) != prompt) return;

        if (answer.equalsIgnoreCase("cancel")) {
            send(player, "&7Prompt cancelled");
        } else {
            String error = prompt.onAnswer.apply(answer);
            if (error != null) {
                send(player, "&c" + error + " &7- try again, or send &fcancel");
                return;
            }
        }

        open.remove(player.getUUID());
        if (prompt.reopenMenu) {
            BaseMenuPage lastPage = MenuManager.instance().getLastOpenedMenu(player);
            if (lastPage != null) lastPage.open(player);
        }
    }

    private static void send(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes(message)));
    }
}
