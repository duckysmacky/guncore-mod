package io.github.duckysmacky.guncore.server.commands.framework;

import java.util.ArrayList;
import java.util.List;

/** Splits Minecraft's space-separated command arguments while supporting double-quoted tokens */
public final class ArgTokenizer {
    private ArgTokenizer() {}

    public static final class Token {
        public final String value;
        public final boolean quoted;

        public Token(String value, boolean quoted) {
            this.value = value;
            this.quoted = quoted;
        }
    }

    /** Tokenizes arguments for execution. Quoted values preserve inner spaces and are marked as quoted. */
    public static List<Token> tokenize(String[] rawArgs) {
        return tokenizeInternal(rawArgs, false);
    }

    /** Tokenizes arguments for tab completion, keeping a trailing empty token when the input ends with a space. */
    public static List<Token> tokenizeForCompletion(String[] rawArgs) {
        return tokenizeInternal(rawArgs, true);
    }

    private static List<Token> tokenizeInternal(String[] rawArgs, boolean forCompletion) {
        List<Token> tokens = new ArrayList<>();
        if (rawArgs.length == 0) return tokens;

        String input = String.join(" ", rawArgs);
        int i = 0;

        while (i < input.length()) {
            if (input.charAt(i) == ' ') {
                i++;
            } else if (input.charAt(i) == '"') {
                int end = input.indexOf('"', i + 1);
                if (end == -1) {
                    tokens.add(new Token(input.substring(i + 1), true));
                    i = input.length();
                } else {
                    tokens.add(new Token(input.substring(i + 1, end), true));
                    i = end + 1;
                }
            } else {
                int end = input.indexOf(' ', i);
                if (end == -1) end = input.length();
                tokens.add(new Token(input.substring(i, end), false));
                i = end;
            }
        }

        if (forCompletion && rawArgs[rawArgs.length - 1].isEmpty()) {
            tokens.add(new Token("", false));
        }

        return tokens;
    }
}
