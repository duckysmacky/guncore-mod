package io.github.duckysmacky.guncore.common.game;

import com.google.gson.annotations.SerializedName;

/** Rules for combining equipment into a loadout */
public enum LoadoutSystem {
    @SerializedName("flexible") FLEXIBLE("flexible", "Flexible"),
    @SerializedName("rarity_score") RARITY_SCORE("rarity_score", "Rarity Score");

    /** Ids of the chat prompts of the equipment settings, see GameManager.registerPrompts */
    public static final String PRESET_PROMPT_ID = "rarity_preset";
    public static final String MAX_ATTACHMENTS_PROMPT_ID = "max_attachments";
    public static final String BUILD_PRESET_PROMPT_ID = "build_preset";

    public final String id;
    public final String display;

    LoadoutSystem(String id, String display) {
        this.id = id;
        this.display = display;
    }
}
