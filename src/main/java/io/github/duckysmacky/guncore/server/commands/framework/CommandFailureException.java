package io.github.duckysmacky.guncore.server.commands.framework;

/** Checked exception thrown by command parsers and actions for user-facing failure messages */
public class CommandFailureException extends Exception {
    public CommandFailureException(String message) {
        super(message);
    }
}
