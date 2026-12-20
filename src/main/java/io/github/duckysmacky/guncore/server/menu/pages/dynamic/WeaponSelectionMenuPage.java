package io.github.duckysmacky.guncore.server.menu.pages.dynamic;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.entries.GunEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionEntry;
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

public class WeaponSelectionMenuPage extends DynamicMenuPage {
    public WeaponSelectionMenuPage(BaseMenuPage parent, EquipmentType equipmentType, MenuSectionEntry category) {
        super(category.getName(), parent, 9, 9);

        List<GunEntry> guns = ConfigManager.instance().getCatalogManager().<GunEntry>getCatalog(equipmentType.catalog).stream()
            .filter(gun -> gun.getCategory().equals(category.getId()))
            .sorted(Comparator.comparingInt(gun -> gun.getRarity().sortOrder))
            .toList();

        guns.forEach(gun -> {
            ItemStack icon = gun.getIcon();

            addEntry(new ActionEntry(icon, player -> {
                if (!EquipmentController.equip(player, equipmentType, gun)) return;

                player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes(String.format(
                    "&a%s selected:&r %s", equipmentType.display, icon.getDisplayName().getString()
                ))));
                ServerSoundPlayer.playFor(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 1f, 1f);

                reopen(player);
            }));
        });

        setRandomEntry("&7Select a random weapon from this category", guns, (player, gun) -> {
            if (!EquipmentController.equip(player, equipmentType, gun)) return;

            player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes(String.format(
                "&eRandom %s selected:&r %s", equipmentType.display, gun.getIcon().getDisplayName().getString()
            ))));
            ServerSoundPlayer.playFor(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 1f, 1f);

            reopen(player);
        });
    }
}
