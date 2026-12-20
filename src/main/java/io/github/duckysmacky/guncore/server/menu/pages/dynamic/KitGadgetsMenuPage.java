package io.github.duckysmacky.guncore.server.menu.pages.dynamic;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.entries.ItemEntry;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.game.ServerSoundPlayer;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.List;

public class KitGadgetsMenuPage extends DynamicMenuPage {
    public KitGadgetsMenuPage(BaseMenuPage parent) {
        super("Gadgets", parent, 9, 9);

        List<ItemEntry> gadgets = ConfigManager.instance().getCatalogManager().<ItemEntry>getCatalog(CatalogType.KIT_GADGETS).stream()
            .sorted(Comparator.comparingInt(gadget -> gadget.getRarity().sortOrder))
            .toList();

        gadgets.forEach(gadget -> {
            ItemStack icon = gadget.getIcon();
            addEntry(new ActionEntry(icon, player -> {
                if (!EquipmentController.equip(player, EquipmentType.KIT_GADGET, gadget)) return;

                player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes(String.format(
                    "&aGadget selected:&r %s", icon.getDisplayName().getString()
                ))));
                ServerSoundPlayer.playFor(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 1f, 1f);
                reopen(player);
            }));
        });

        setRandomEntry("&7Select a random gadget", gadgets, (player, gadget) -> {
            if (!EquipmentController.equip(player, EquipmentType.KIT_GADGET, gadget)) return;

            player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes(String.format(
                "&eRandom gadget selected:&r %s", gadget.getIcon().getDisplayName().getString()
            ))));
            ServerSoundPlayer.playFor(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 1f, 1f);
            reopen(player);
        });
    }
}
