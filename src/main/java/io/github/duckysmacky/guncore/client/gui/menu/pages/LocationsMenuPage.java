package io.github.duckysmacky.guncore.client.gui.menu.pages;

import io.github.duckysmacky.guncore.client.gui.menu.BaseMenu;
import io.github.duckysmacky.guncore.client.gui.menu.DynamicMenu;
import io.github.duckysmacky.guncore.client.gui.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.locations.LocationEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.network.PacketHandler;
import io.github.duckysmacky.guncore.common.network.packets.TeleportPacket;
import io.github.duckysmacky.guncore.common.game.ServerSoundPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.text.TextComponentString;

import java.util.List;

public class LocationsMenuPage extends DynamicMenu {
    public LocationsMenuPage(BaseMenu parent, CatalogManifestEntry map) {
        super(map.getDisplayName(), parent, 9, 9);

        List<LocationEntry> locations = ConfigManager.instance().getLocationCatalogManager().getCatalog(map.getCatalog());

        locations.forEach(location -> addEntry(new ActionEntry(location.getIconItem(map.getDisplayName()), player -> teleport(player, location))));
        setRandomEntry("&7Teleport to a random location on this map", locations, LocationsMenuPage::teleport);
    }

    public static void teleport(EntityPlayer player, LocationEntry location) {
        LocationEntry.LocationCoordinates coords = location.getCoordinates();
        PacketHandler.instance().sendToServer(new TeleportPacket(coords));

        player.sendMessage(new TextComponentString("Teleporting to '" + location.getName() + "'"));
        ServerSoundPlayer.playFor(player, SoundEvents.ENTITY_ENDERMEN_TELEPORT, 1f, 1f);
    }
}
