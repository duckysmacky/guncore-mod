package io.github.duckysmacky.guncore.server.menu.pages.dynamic;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.entries.LocationEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionEntry;
import io.github.duckysmacky.guncore.common.game.CommandExecutor;
import io.github.duckysmacky.guncore.common.game.ServerSoundPlayer;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

public class LocationsMenuPage extends DynamicMenuPage {
    public LocationsMenuPage(BaseMenuPage parent, MenuSectionEntry map) {
        super(map.getName(), parent, 9, 9);

        List<LocationEntry> locations = ConfigManager.instance().getCatalogManager().<LocationEntry>getCatalog(CatalogType.LOCATIONS).stream()
            .filter(location -> location.getMap().equals(map.getId()))
            .toList();

        locations.forEach(location -> addEntry(new ActionEntry(location.getIcon(), player -> teleport(player, location))));
        setRandomEntry("&7Teleport to a random location on this map", locations, LocationsMenuPage::teleport);
    }

    public static void teleport(ServerPlayer player, LocationEntry location) {
        LocationEntry.LocationCoordinates coords = location.getCoordinates();
        String command = String.format("tp %s %d %d %d", player.getScoreboardName(), coords.x(), coords.y(), coords.z());
        CommandExecutor.execute(command);

        player.sendSystemMessage(Component.literal(TextUtils.translateColorCodes(
            "&aTeleporting to:&r " + location.getName()
        )));
        ServerSoundPlayer.playFor(player, SoundEvents.ENDERMAN_TELEPORT, 1f, 1f);
    }
}
