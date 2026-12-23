package io.github.duckysmacky.guncore.common.util;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;

public final class Permissions {
    private static final int OPERATOR_LEVEL = 2;

    private Permissions() {}

    public static boolean isOperator(EntityPlayer player) {
        return player.canUseCommand(OPERATOR_LEVEL, "guncore");
    }

    /** Like {@link #isOperator}, but also tells the player why they were refused */
    public static boolean requireOperator(EntityPlayer player) {
        if (isOperator(player)) return true;

        player.sendMessage(new TextComponentString(TextFormatting.RED + "Only operators can do that"));
        return false;
    }
}
