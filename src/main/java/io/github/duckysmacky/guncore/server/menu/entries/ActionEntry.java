package io.github.duckysmacky.guncore.server.menu.entries;

import io.github.duckysmacky.guncore.common.game.ServerSoundPlayer;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class ActionEntry extends MenuEntry {
    private final Consumer<ServerPlayer> action;
    private final Predicate<ServerPlayer> highlighted;

    public ActionEntry(ItemStack icon, Consumer<ServerPlayer> action) {
        this(icon, action, (Predicate<ServerPlayer>) null);
    }

    public ActionEntry(ItemStack icon, Consumer<ServerPlayer> action, BooleanSupplier highlighted) {
        this(icon, action, highlighted != null ? p -> highlighted.getAsBoolean() : null);
    }

    public ActionEntry(ItemStack icon, Consumer<ServerPlayer> action, Predicate<ServerPlayer> highlighted) {
        super(icon);
        this.action = action;
        this.highlighted = highlighted;
    }

    @Override
    public ItemStack getIcon(ServerPlayer player) {
        return highlighted != null && highlighted.test(player)
            ? ItemStackCustomizer.withGlint(icon)
            : icon;
    }

    @Override
    public void onClick(ServerPlayer player) {
        ServerSoundPlayer.playFor(player, SoundEvents.UI_BUTTON_CLICK.get(), 1f, 1f);
        action.accept(player);
    }
}
