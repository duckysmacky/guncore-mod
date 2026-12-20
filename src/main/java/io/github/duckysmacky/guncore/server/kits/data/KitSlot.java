package io.github.duckysmacky.guncore.server.kits.data;

/**
 * Translates kit inventory keys to main inventory indexes. A key is {@code "<line>:<column>"}: line 0 is the hotbar,
 * 1 the storage row right above it and 3 the top row; columns go 1 to 9, left to right.
 */
public final class KitSlot {
    public static final int LINES = 4;
    public static final int COLUMNS = 9;

    private KitSlot() {}

    /** Returns the main inventory index of the key, or -1 if the key is invalid */
    public static int toIndex(String key) {
        if (key == null) return -1;
        String[] parts = key.trim().split(":");
        if (parts.length != 2) return -1;

        int line, column;
        try {
            line = Integer.parseInt(parts[0].trim());
            column = Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            return -1;
        }

        if (line < 0 || line >= LINES || column < 1 || column > COLUMNS) return -1;

        // storage rows are stored top to bottom after the hotbar: indexes 9-17 are the top row
        int rowStart = line == 0 ? 0 : COLUMNS * (LINES - line);
        return rowStart + column - 1;
    }

    public static String toKey(int index) {
        int line = index < COLUMNS ? 0 : LINES - index / COLUMNS;
        return line + ":" + (index % COLUMNS + 1);
    }
}
