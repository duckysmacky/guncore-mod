package io.github.duckysmacky.guncore.server.menu.entries;

import io.github.duckysmacky.guncore.common.config.Settings;
import io.github.duckysmacky.guncore.common.game.LoadoutSystem;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.github.duckysmacky.guncore.server.game.EquipmentManager;
import io.github.duckysmacky.guncore.server.game.GameManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Shows the player's current rarity score; empty unless the Rarity Score system is active */
public class RarityScoreEntry extends DisplayEntry {
    public RarityScoreEntry() {
        super(ItemStack.EMPTY);
    }

    @Override
    public ItemStack getIcon(ServerPlayer player) {
        GameManager game = GameManager.instance();
        if (game.getLoadoutSystem() != LoadoutSystem.RARITY_SCORE) return ItemStack.EMPTY;

        Settings.RarityPreset preset = game.getRarityPreset();
        int score = EquipmentManager.instance().getEquipment(player).rarityScore(preset::scoreOf);
        int max = preset.maxFor(game.getEquipmentMode());

        return new ItemStackCustomizer(new ItemStack(Items.EXPERIENCE_BOTTLE))
            .setName("&e&lRarity score: &f" + score + "&7/&f" + max)
            .addLoreLine("&7Points left: &f" + Math.max(0, max - score))
            .getItemStack();
    }
}
