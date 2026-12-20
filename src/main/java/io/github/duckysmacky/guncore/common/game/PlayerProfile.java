package io.github.duckysmacky.guncore.common.game;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Lifetime stats of a player, read from the stats database */
public class PlayerProfile {
    public static final int TOP_ENTRIES = 5;

    public String name = "";
    public int games, wins, losses, kills, deaths, bestRoundKills, bestStreak, mvps;
    public long timePlayedSec;
    /** Epoch millis, 0 when the player never finished a round */
    public long firstPlayed, lastPlayed;
    /** Most used items per category, most used first, at most {@link #TOP_ENTRIES} each */
    public final Map<UsageCategory, List<Usage>> favorites = new EnumMap<>(UsageCategory.class);

    public static class Usage {
        public final String item;
        public final int uses;

        public Usage(String item, int uses) {
            this.item = item;
            this.uses = uses;
        }
    }

    public List<Usage> getFavorites(UsageCategory category) {
        return favorites.computeIfAbsent(category, c -> new ArrayList<>());
    }
}
