package io.github.duckysmacky.guncore.server.menu.pages.dynamic;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.entries.AttachmentEntry;
import io.github.duckysmacky.guncore.common.config.menus.MenuSectionEntry;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.game.EquipmentManager;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.ActionEntry;

import java.util.Comparator;
import java.util.List;

/** Attachments of one type; clicking toggles the attachment */
public class AttachmentsMenuPage extends DynamicMenuPage {
    public AttachmentsMenuPage(BaseMenuPage parent, MenuSectionEntry attachmentType) {
        super(attachmentType.getName(), parent, 6, 9);

        List<AttachmentEntry> attachments = ConfigManager.instance().getCatalogManager().<AttachmentEntry>getCatalog(CatalogType.ATTACHMENTS).stream()
            .filter(attachment -> attachment.getType().equals(attachmentType.getId()))
            .sorted(Comparator.comparingInt(attachment -> attachment.getRarity().sortOrder))
            .toList();

        attachments.forEach(attachment -> addEntry(new ActionEntry(
            attachment.getIcon(),
            player -> {
                EquipmentController.toggleAttachment(player, attachment);
                reopen(player);
            },
            player -> EquipmentManager.instance().getEquipment(player).isSelectedAttachment(attachment.getName())
        )));

        setDeselectEntry("&7Deselect all of your attachments", EquipmentController::deselectAttachments);
    }
}
