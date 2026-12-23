package io.github.duckysmacky.guncore.server.menu.entries;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public abstract class MenuEntry {
    protected ItemStack icon;

    private boolean operatorOnly;

    public MenuEntry(ItemStack icon) {
        this.icon = icon;
    }

    /** Refuses clicks from players who aren't operators */
    public MenuEntry operatorOnly() {
        this.operatorOnly = true;
        return this;
    }

    public boolean isOperatorOnly() {
        return operatorOnly;
    }

    public void setIcon(ItemStack icon) {
        this.icon = icon;
    }

    public ItemStack getIcon() {
        return icon;
    }

    public ItemStack getIcon(ServerPlayer player) {
        return getIcon();
    }

    /**
     * Called when player clicks this entry
     */
    public abstract void onClick(ServerPlayer player);
}