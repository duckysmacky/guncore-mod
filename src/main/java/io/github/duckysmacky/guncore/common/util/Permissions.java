package io.github.duckysmacky.guncore.common.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public final class Permissions {
    private static final int OPERATOR_LEVEL = 2;

    private Permissions() {}

    public static boolean isOperator(Player player) {
        return player.hasPermissions(OPERATOR_LEVEL);
    }

    /** Like {@link #isOperator}, but also tells the player why they were refused */
    public static boolean requireOperator(Player player) {
        if (isOperator(player)) return true;

        player.sendSystemMessage(Component.literal("Only operators can do that").withStyle(ChatFormatting.RED));
        return false;
    }
}
