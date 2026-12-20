package io.github.duckysmacky.guncore.server.menu;

import io.github.duckysmacky.guncore.common.game.ServerSoundPlayer;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.server.menu.entries.MenuEntry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Menu with a variable amount of entries. Entries fill the inner area (everything except the outer ring of slots);
 * when they do not fit, extra pages are added and navigated with buttons on both sides of the back button. Optionally
 * rows are centered horizontally and an extra entry sits in the middle of the top row. With a deselect entry, the
 * deselect entry sits left of the middle and the extra entry right of it.
 */
public abstract class DynamicMenuPage extends BaseMenuPage {
    private final List<MenuEntry> entries = new ArrayList<>();
    private final Map<UUID, Integer> playerPages = new HashMap<>();
    private final Random random = new Random();
    private final boolean centered;
    private MenuEntry topEntry;
    private MenuEntry deselectEntry;
    private MenuEntry centerEntry;

    public DynamicMenuPage(String title, BaseMenuPage parent, int rows, int cols) {
        this(title, parent, rows, cols, false);
    }

    public DynamicMenuPage(String title, BaseMenuPage parent, int rows, int cols, boolean centered) {
        super(title, parent, rows, cols);
        this.centered = centered;
    }

    public void addEntry(MenuEntry entry) {
        entries.add(entry);
    }

    protected void clearEntries() {
        entries.clear();
    }

    /** Entry shown on every page in the middle of the top row (or right of middle if deselect is present) */
    public void setTopEntry(MenuEntry entry) {
        this.topEntry = entry;
    }

    /** Top entry which runs {@code action} on a random element of {@code pool} */
    public <E> void setRandomEntry(String lore, List<E> pool, BiConsumer<ServerPlayer, E> action) {
        setTopEntry(new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Items.NETHER_STAR))
                .setName("&f&lSelect random")
                .addLoreLine(lore)
                .getItemStack(),
            player -> {
                if (pool.isEmpty()) return;
                action.accept(player, pool.get(random.nextInt(pool.size())));
            }
        ));
    }

    /** Top entry left of the middle which runs {@code action} and reopens this page */
    public void setDeselectEntry(String lore, Consumer<ServerPlayer> action) {
        this.deselectEntry = new ActionEntry(
            new ItemStackCustomizer(new ItemStack(Blocks.BARRIER))
                .setName("&c&lDeselect")
                .addLoreLine(lore)
                .getItemStack(),
            player -> {
                action.accept(player);
                reopen(player);
            }
        );
    }

    /** Entry in the middle of the top row, between the deselect and the extra entry */
    public void setCenterEntry(MenuEntry entry) {
        this.centerEntry = entry;
    }

    private int topEntrySlot() {
        return deselectEntry != null ? cols / 2 + 1 : cols / 2;
    }

    private int deselectEntrySlot() {
        return cols / 2 - 1;
    }

    private int perPage() {
        return (rows - 2) * (cols - 2);
    }

    private int pageCount() {
        return Math.max(1, (entries.size() + perPage() - 1) / perPage());
    }

    private int getPage(ServerPlayer player) {
        int page = playerPages.getOrDefault(player.getUUID(), 0);
        return Math.max(0, Math.min(page, pageCount() - 1));
    }

    /** Slot of the n-th of the current page's {@code pageSize} entries */
    private int innerSlot(int n, int pageSize) {
        int maxCols = cols - 2;
        int row = n / maxCols;
        int offset = centered ? (maxCols - Math.min(maxCols, pageSize - row * maxCols)) / 2 : 0;
        return (1 + row) * cols + 1 + offset + n % maxCols;
    }

    private int previousPageSlot() {
        return getBackButtonSlot() - 1;
    }

    private int nextPageSlot() {
        return getBackButtonSlot() + 1;
    }

    private ItemStack pageButtonItem(String name, String lore) {
        return new ItemStackCustomizer(new ItemStack(Items.ARROW))
            .setName(name)
            .addLoreLine(lore)
            .getItemStack();
    }

    /** Every fresh open starts on the first page; page buttons and refreshes use {@link #reopen} */
    @Override
    public void open(ServerPlayer player) {
        playerPages.put(player.getUUID(), 0);
        super.open(player);
    }

    /** Reopens on the player's current page */
    public void reopen(ServerPlayer player) {
        super.open(player);
    }

    @Override
    public void fillInventory(Container inventory, ServerPlayer player) {
        inventory.clearContent();

        int page = getPage(player);
        int first = page * perPage();
        int last = Math.min(entries.size(), first + perPage());
        for (int i = first; i < last; i++) {
            inventory.setItem(innerSlot(i - first, last - first), entries.get(i).getIcon(player));
        }

        if (topEntry != null) {
            inventory.setItem(topEntrySlot(), topEntry.getIcon(player));
        }

        if (deselectEntry != null) {
            inventory.setItem(deselectEntrySlot(), deselectEntry.getIcon(player));
        }

        if (centerEntry != null) {
            inventory.setItem(cols / 2, centerEntry.getIcon(player));
        }

        // back button
        if (parent != null) {
            inventory.setItem(getBackButtonSlot(), getBackButtonItem());
        }

        String pageLore = "&7Page " + (page + 1) + "/" + pageCount();
        if (page > 0) {
            inventory.setItem(previousPageSlot(), pageButtonItem("&e&lPrevious Page", pageLore));
        }
        if (page < pageCount() - 1) {
            inventory.setItem(nextPageSlot(), pageButtonItem("&e&lNext Page", pageLore));
        }
    }

    @Override
    public void handleClick(int slot, ServerPlayer player) {
        int page = getPage(player);
        int first = page * perPage();
        int last = Math.min(entries.size(), first + perPage());
        for (int i = first; i < last; i++) {
            if (slot == innerSlot(i - first, last - first)) {
                entries.get(i).onClick(player);
                return;
            }
        }

        if (topEntry != null && slot == topEntrySlot()) {
            topEntry.onClick(player);
            return;
        }

        if (deselectEntry != null && slot == deselectEntrySlot()) {
            deselectEntry.onClick(player);
            return;
        }

        if (centerEntry != null && slot == cols / 2) {
            centerEntry.onClick(player);
            return;
        }

        // back button
        if (parent != null && slot == getBackButtonSlot()) {
            ServerSoundPlayer.playFor(player, SoundEvents.UI_BUTTON_CLICK.get(), 1f, 1f);
            openParent(player);
        } else if (page > 0 && slot == previousPageSlot()) {
            changePage(-1, player);
        } else if (page < pageCount() - 1 && slot == nextPageSlot()) {
            changePage(1, player);
        }
    }

    private void changePage(int delta, ServerPlayer player) {
        ServerSoundPlayer.playFor(player, SoundEvents.UI_BUTTON_CLICK.get(), 1f, 1f);
        playerPages.put(player.getUUID(), getPage(player) + delta);
        super.open(player);
    }
}
