package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.entries.GunEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionType;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.game.ServerSoundPlayer;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.SubpageEntry;
import io.github.duckysmacky.guncore.server.menu.pages.dynamic.WeaponSelectionMenuPage;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

public class WeaponCategoriesMenuPage extends DynamicMenuPage {
    public WeaponCategoriesMenuPage(BaseMenuPage parent, EquipmentType equipmentType) {
        super(equipmentType.display + "s", parent, 4, 9, true);

        List<GunEntry> guns = ConfigManager.instance().getCatalogManager().getCatalog(equipmentType.catalog);
        List<GunEntry> shownGuns = new ArrayList<>();

        for (MenuSectionEntry category : ConfigManager.instance().getMenuSectionManager().getSections(MenuSectionType.GUN_CATEGORIES)) {
            List<GunEntry> categoryGuns = guns.stream()
                .filter(gun -> gun.getCategory().equals(category.getId()))
                .toList();
            if (categoryGuns.isEmpty()) continue;

            shownGuns.addAll(categoryGuns);
            addEntry(new SubpageEntry(category.getIcon(), new WeaponSelectionMenuPage(this, equipmentType, category)));
        }

        setRandomEntry("&7Select a random " + equipmentType.display.toLowerCase(), shownGuns, (player, gun) -> {
            if (!EquipmentController.equip(player, equipmentType, gun)) return;

            player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes(String.format(
                "&eRandom %s selected:&r %s", equipmentType.display, gun.getIcon().getDisplayName().getString()
            ))));
            ServerSoundPlayer.playFor(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 1f, 1f);
            reopen(player);
        });
    }
}
