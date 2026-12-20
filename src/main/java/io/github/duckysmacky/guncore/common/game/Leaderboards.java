package io.github.duckysmacky.guncore.common.game;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Server-wide top lists for the global stats menu */
public class Leaderboards {
    public static final int TOP_ENTRIES = 10;

    /** Top players per stat */
    public final Map<LeaderboardStat, List<Entry>> stats = new EnumMap<>(LeaderboardStat.class);
    /** Most picked items per category, value = total uses */
    public final Map<UsageCategory, List<Entry>> favorites = new EnumMap<>(UsageCategory.class);

    public static class Entry {
        public final String name;
        public final double value;

        public Entry(String name, double value) {
            this.name = name;
            this.value = value;
        }
    }

    public List<Entry> get(LeaderboardStat stat) {
        return stats.computeIfAbsent(stat, s -> new ArrayList<>());
    }

    public List<Entry> get(UsageCategory category) {
        return favorites.computeIfAbsent(category, c -> new ArrayList<>());
    }
}
