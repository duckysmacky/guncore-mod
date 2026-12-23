package io.github.duckysmacky.guncore.server.menu;

import io.github.duckysmacky.guncore.common.util.Permissions;
import io.github.duckysmacky.guncore.common.game.ServerSoundPlayer;
import io.github.duckysmacky.guncore.server.menu.entries.MenuEntry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

public abstract class StaticMenuPage extends BaseMenuPage {
    private final Map<Integer, MenuEntry> entries = new HashMap<>();
    private final Map<Integer, BooleanSupplier> visibility = new HashMap<>();

    public StaticMenuPage(String title, BaseMenuPage parent, int rows, int cols) {
        super(title, parent, rows, cols);
    }

    public void addEntry(MenuEntry entry, int row, int col) {
        int slot = row * cols + col;
        entries.put(slot, entry);
        visibility.remove(slot);
    }

    public void addEntry(MenuEntry entry, int row, int col, BooleanSupplier visible) {
        int slot = row * cols + col;
        entries.put(slot, entry);
        visibility.put(slot, visible);
    }

    private boolean isVisible(int slot) {
        BooleanSupplier condition = visibility.get(slot);
        return condition == null || condition.getAsBoolean();
    }

    @Override
    public void fillInventory(Container inventory, ServerPlayer player) {
        for (Map.Entry<Integer, MenuEntry> e : entries.entrySet()) {
            if (!isVisible(e.getKey())) continue;
            inventory.setItem(e.getKey(), e.getValue().getIcon(player));
        }

        // back button
        if (parent != null) {
            inventory.setItem(getBackButtonSlot(), getBackButtonItem());
        }
    }

    @Override
    public void handleClick(int slot, ServerPlayer player) {
        if (entries.containsKey(slot) && isVisible(slot)) {
            MenuEntry entry = entries.get(slot);
            if (!entry.isOperatorOnly() || Permissions.requireOperator(player))
                entry.onClick(player);
        } else if (parent != null && slot == getBackButtonSlot()) {
            ServerSoundPlayer.playFor(player, SoundEvents.UI_BUTTON_CLICK.get(), 1f, 1f);
            openParent(player);
        }
    }
}
