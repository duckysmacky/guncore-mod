package io.github.duckysmacky.guncore.server.menu.entries;

import io.github.duckysmacky.guncore.common.game.ServerSoundPlayer;
import io.github.duckysmacky.guncore.server.game.ChatPrompt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** Menu button that closes the menu and starts a registered chat prompt */
public class PromptEntry extends MenuEntry {
    private final Supplier<ItemStack> iconSupplier;
    private final String promptId;

    public PromptEntry(Supplier<ItemStack> iconSupplier, String promptId) {
        super(ItemStack.EMPTY);
        this.iconSupplier = iconSupplier;
        this.promptId = promptId;
    }

    @Override
    public ItemStack getIcon() {
        return iconSupplier.get();
    }

    @Override
    public void onClick(ServerPlayer player) {
        ServerSoundPlayer.playFor(player, SoundEvents.UI_BUTTON_CLICK.get(), 1f, 1f);
        player.closeContainer();
        ChatPrompt.start(player, promptId);
    }
}
