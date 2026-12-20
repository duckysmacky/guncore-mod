package io.github.duckysmacky.guncore.common.config.catalog.entries;

import com.google.gson.annotations.SerializedName;
import io.github.duckysmacky.guncore.common.config.catalog.Rarity;
import net.minecraft.ChatFormatting;

public enum KitTier {
    @SerializedName("basic")
    BASIC("Basic", ChatFormatting.AQUA, 0, Rarity.COMMON),
    @SerializedName("advanced")
    ADVANCED("Advanced", ChatFormatting.BLUE, 1, Rarity.UNCOMMON),
    @SerializedName("complex")
    COMPLEX("Complex", ChatFormatting.LIGHT_PURPLE, 2, Rarity.RARE),
    @SerializedName("professional")
    PROFESSIONAL("Professional", ChatFormatting.DARK_PURPLE, 3, Rarity.EPIC),
    @SerializedName("forbidden")
    FORBIDDEN("Forbidden", ChatFormatting.DARK_RED, 4, Rarity.LEGENDARY),
    @SerializedName("special")
    SPECIAL("Special", ChatFormatting.WHITE, 5, Rarity.MYTHIC);

    public final String display;
    public final ChatFormatting color;
    public final int sortOrder;
    /** Rarity the kit counts as for rarity rules */
    public final Rarity rarity;

    KitTier(String display, ChatFormatting color, int sortOrder, Rarity rarity) {
        this.display = display;
        this.color = color;
        this.sortOrder = sortOrder;
        this.rarity = rarity;
    }
}
