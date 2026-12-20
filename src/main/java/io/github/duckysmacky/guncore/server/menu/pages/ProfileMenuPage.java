package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.game.PlayerProfile;
import io.github.duckysmacky.guncore.common.game.UsageCategory;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.StaticMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.server.menu.entries.DisplayEntry;
import io.github.duckysmacky.guncore.server.stats.StatsDatabase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class ProfileMenuPage extends StaticMenuPage {
    private static final UsageCategory[] EQUIPMENT_CATEGORIES = {
        UsageCategory.LETHAL, UsageCategory.TACTICAL, UsageCategory.GADGET,
        UsageCategory.UTILITY, UsageCategory.CONSUMABLE, UsageCategory.PERK, UsageCategory.ARMOR
    };
    private static final int[] EQUIPMENT_COLS = {1, 2, 3, 4, 5, 6, 7};

    public ProfileMenuPage(BaseMenuPage parent, MinecraftServer server, PlayerProfile profile) {
        super(profile.name + "'s Profile", parent, 6, 9);

        addEntry(new DisplayEntry(playerHead(server, profile.name)
            .setName("&f&l" + profile.name)
            .addLoreLine(line("First played", date(profile.firstPlayed)))
            .addLoreLine(line("Last played", date(profile.lastPlayed)))
            .getItemStack()
        ), 1, 4);

        addEntry(new DisplayEntry(new ItemStackCustomizer(new ItemStack(Items.BOOK))
            .setName("&f&lStats")
            .addLoreLine(line("Games played", profile.games))
            .addLoreLine(line("Wins", profile.wins))
            .addLoreLine(line("Losses", profile.losses))
            .addLoreLine(line("Win rate", percent(profile.wins, profile.games)))
            .addLoreLine(line("Kills", profile.kills))
            .addLoreLine(line("Deaths", profile.deaths))
            .addLoreLine(line("K/D", String.format("%.2f", (double) profile.kills / Math.max(1, profile.deaths))))
            .getItemStack()
        ), 2, 3);

        addEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Blocks.GOLD_BLOCK))
                .setName("&6&lGlobal stats")
                .addLoreLine("&7Top 10 players and most picked equipment on the server")
                .getItemStack(),
            player -> new LeaderboardsMenuPage(this, StatsDatabase.instance().loadLeaderboards()).open(player)
        ), 2, 4);

        addEntry(new DisplayEntry(new ItemStackCustomizer(new ItemStack(Items.NETHER_STAR))
            .setName("&f&lRecords")
            .addLoreLine(line("Most kills in a round", profile.bestRoundKills))
            .addLoreLine(line("Best kill streak", profile.bestStreak))
            .addLoreLine(line("Times MVP", profile.mvps))
            .addLoreLine(line("Time played", TextUtils.formatDuration(profile.timePlayedSec)))
            .addLoreLine(line("Avg. kills per round", String.format("%.1f", (double) profile.kills / Math.max(1, profile.games))))
            .getItemStack()
        ), 2, 5);

        addEntry(favoritesEntry(profile, UsageCategory.KIT, Items.CHEST), 3, 1);
        addEntry(favoritesEntry(profile, UsageCategory.WEAPON, Items.BOW), 3, 3);
        addEntry(favoritesEntry(profile, UsageCategory.ATTACHMENT, Items.TRIPWIRE_HOOK), 3, 5);
        addEntry(favoritesEntry(profile, UsageCategory.GAME_MODE, Items.GOLDEN_SWORD), 3, 7);

        Item[] icons = {
            Items.TNT, Items.SNOWBALL, Items.COMPARATOR,
            Items.SHEARS, Items.GOLDEN_APPLE, Items.EXPERIENCE_BOTTLE, Items.DIAMOND_CHESTPLATE
        };
        for (int i = 0; i < EQUIPMENT_CATEGORIES.length; i++) {
            addEntry(favoritesEntry(profile, EQUIPMENT_CATEGORIES[i], icons[i]), 4, EQUIPMENT_COLS[i]);
        }
    }

    private static DisplayEntry favoritesEntry(PlayerProfile profile, UsageCategory category, Item icon) {
        ItemStackCustomizer item = new ItemStackCustomizer(new ItemStack(icon))
            .setName("&f&lFavorite " + category.display.toLowerCase());

        List<PlayerProfile.Usage> favorites = profile.getFavorites(category);
        if (favorites.isEmpty()) item.addLoreLine("&8No data yet");

        for (int i = 0; i < favorites.size(); i++) {
            PlayerProfile.Usage usage = favorites.get(i);
            item.addLoreLine(String.format("&e%d. &f%s &7(%d %s)", i + 1, usage.item, usage.uses, usage.uses == 1 ? "game" : "games"));
        }

        return new DisplayEntry(item.getItemStack());
    }

    /**
     * Player head showing the player's skin if they are online, a default head otherwise. Uses the online player's
     * already-loaded GameProfile so rendering never triggers a blocking skin lookup.
     */
    public static ItemStackCustomizer playerHead(MinecraftServer server, String name) {
        ItemStack head = new ItemStack(Items.PLAYER_HEAD);

        ServerPlayer online = server != null ? server.getPlayerList().getPlayerByName(name) : null;
        if (online != null) {
            CompoundTag ownerTag = new CompoundTag();
            NbtUtils.writeGameProfile(ownerTag, online.getGameProfile());
            head.getOrCreateTag().put("SkullOwner", ownerTag);
        }

        return new ItemStackCustomizer(head);
    }

    private static String line(String label, Object value) {
        return "&7" + label + ": &f" + value;
    }

    private static String percent(int part, int total) {
        return total == 0 ? "-" : Math.round(100.0 * part / total) + "%";
    }

    private static String date(long epochMillis) {
        return epochMillis == 0 ? "-" : new SimpleDateFormat("yyyy-MM-dd").format(new Date(epochMillis));
    }
}
