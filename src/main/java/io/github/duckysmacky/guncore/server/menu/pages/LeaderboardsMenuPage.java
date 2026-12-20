package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.game.LeaderboardStat;
import io.github.duckysmacky.guncore.common.game.Leaderboards;
import io.github.duckysmacky.guncore.common.game.UsageCategory;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.StaticMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.DisplayEntry;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.DoubleFunction;

public class LeaderboardsMenuPage extends StaticMenuPage {
    private static final UsageCategory[] EQUIPMENT_CATEGORIES = {
        UsageCategory.LETHAL, UsageCategory.TACTICAL, UsageCategory.GADGET,
        UsageCategory.UTILITY, UsageCategory.CONSUMABLE, UsageCategory.PERK, UsageCategory.ARMOR
    };
    private static final int[] EQUIPMENT_COLS = {1, 2, 3, 4, 5, 6, 7};

    public LeaderboardsMenuPage(BaseMenuPage parent, Leaderboards boards) {
        super("Global Stats", parent, 6, 9);

        // row 0 left empty, row 1: stats (cols 1-7), row 2: records (cols 2-6)
        Item[] statIcons = {
            Items.PAPER, Items.GOLD_INGOT, Items.COAL, Items.EMERALD, Items.IRON_SWORD, Items.BONE, Items.DIAMOND_SWORD,
            Items.BLAZE_ROD, Items.BLAZE_POWDER, Items.NETHER_STAR, Items.CLOCK, Items.ARROW
        };
        int statCol = 1, recordCol = 2;
        for (LeaderboardStat stat : LeaderboardStat.values()) {
            String title = "Top " + stat.display.toLowerCase() + (stat.minGames > 0 ? " &7(" + stat.minGames + "+ games)" : "");
            DisplayEntry entry = topEntry(statIcons[stat.ordinal()], title, boards.get(stat), stat::format);

            if (stat.basic) addEntry(entry, 1, statCol++);
            else addEntry(entry, 2, recordCol++);
        }

        addEntry(favoritesEntry(boards, UsageCategory.KIT, Items.CHEST), 3, 1);
        addEntry(favoritesEntry(boards, UsageCategory.WEAPON, Items.BOW), 3, 3);
        addEntry(favoritesEntry(boards, UsageCategory.ATTACHMENT, Items.TRIPWIRE_HOOK), 3, 5);
        addEntry(favoritesEntry(boards, UsageCategory.GAME_MODE, Items.GOLDEN_SWORD), 3, 7);

        Item[] icons = {
            Items.TNT, Items.SNOWBALL, Items.COMPARATOR,
            Items.SHEARS, Items.GOLDEN_APPLE, Items.EXPERIENCE_BOTTLE, Items.DIAMOND_CHESTPLATE
        };
        for (int i = 0; i < EQUIPMENT_CATEGORIES.length; i++) {
            addEntry(favoritesEntry(boards, EQUIPMENT_CATEGORIES[i], icons[i]), 4, EQUIPMENT_COLS[i]);
        }
    }

    private static DisplayEntry favoritesEntry(Leaderboards boards, UsageCategory category, Item icon) {
        return topEntry(icon, "Most picked " + category.display.toLowerCase(), boards.get(category),
            uses -> (long) uses + ((long) uses == 1 ? " game" : " games"));
    }

    private static DisplayEntry topEntry(Item icon, String title, List<Leaderboards.Entry> entries, DoubleFunction<String> format) {
        ItemStackCustomizer item = new ItemStackCustomizer(new ItemStack(icon)).setName("&f&l" + title);

        if (entries.isEmpty()) item.addLoreLine("&8No data yet");

        for (int i = 0; i < entries.size(); i++) {
            Leaderboards.Entry entry = entries.get(i);
            item.addLoreLine(String.format("&e%d. &f%s &7- %s", i + 1, entry.name, format.apply(entry.value)));
        }

        return new DisplayEntry(item.getItemStack());
    }
}
