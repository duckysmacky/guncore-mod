package io.github.duckysmacky.guncore.client.gui.menu.pages;

import io.github.duckysmacky.guncore.client.game.ClientGameInfo;
import io.github.duckysmacky.guncore.client.gui.menu.BaseMenu;
import io.github.duckysmacky.guncore.client.gui.menu.DynamicMenu;
import io.github.duckysmacky.guncore.client.gui.menu.entries.ActionEntry;
import io.github.duckysmacky.guncore.client.gui.menu.entries.RarityScoreEntry;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.attachments.AttachmentEntry;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.network.PacketHandler;
import io.github.duckysmacky.guncore.common.network.packets.EquipAttachmentPacket;
import io.github.duckysmacky.guncore.common.network.packets.EquipmentActionPacket;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Attachments of one type; clicking toggles the attachment */
public class AttachmentsMenuPage extends DynamicMenu {
    public AttachmentsMenuPage(BaseMenu parent, CatalogManifestEntry attachmentType) {
        super(attachmentType.getDisplayName(), parent, 6, 9);

        ClientGameInfo info = ClientGameInfo.instance();
        List<AttachmentEntry> attachments = ConfigManager.instance().getAttachmentCatalogManager().getCatalog(attachmentType.getCatalog()).stream()
            .filter(attachment -> info.isAllowed(attachment.getRarity()))
            .sorted(Comparator.comparingInt(attachment -> attachment.getRarity().sortOrder))
            .collect(Collectors.toList());

        attachments.forEach(attachment -> addEntry(new ActionEntry(
            info.withRarityScore(attachment.getItemStack(), attachment.getRarity()),
            player -> {
                PacketHandler.instance().sendToServer(new EquipAttachmentPacket(attachment));
                open(player);
            },
            () -> info.isSelectedAttachment(attachment.getName())
        )));
        setCenterEntry(new RarityScoreEntry());
        setDeselectEntry("&7Deselect all of your attachments", player -> EquipmentActionPacket.send(EquipmentActionPacket.Action.DESELECT_ATTACHMENTS, null));
    }
}
