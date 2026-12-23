package io.github.duckysmacky.guncore.server.menu.pages;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.AttachmentCatalogManager;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.util.ItemStackCustomizer;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.DynamicMenuPage;
import io.github.duckysmacky.guncore.server.menu.entries.RarityScoreEntry;
import io.github.duckysmacky.guncore.server.menu.entries.SubpageEntry;
import io.github.duckysmacky.guncore.server.menu.pages.dynamic.AttachmentsMenuPage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AttachmentTypesMenuPage extends DynamicMenuPage {
    /** Button opening this page, for the equipment menus */
    public static SubpageEntry button(BaseMenuPage parent) {
        return new SubpageEntry(ItemStack.EMPTY, new AttachmentTypesMenuPage(parent)) {
            @Override
            public ItemStack getIcon(ServerPlayer player) {
                return new ItemStackCustomizer(new ItemStack(Items.TRIPWIRE_HOOK))
                    .setName("&f&lAttachments")
                    .addLoreLine("&7Select up to " + GameManager.instance().getMaxAttachments() + " attachments for your weapons")
                    .addLoreLine("&7Click a selected attachment again to deselect it")
                    .getItemStack();
            }
        };
    }

    public AttachmentTypesMenuPage(BaseMenuPage parent) {
        super("Attachments", parent, 4, 9, true);

        AttachmentCatalogManager attachmentManager = ConfigManager.instance().getAttachmentCatalogManager();

        for (CatalogManifestEntry type : attachmentManager.getManifests()) {
            boolean hasAttachments = attachmentManager.getCatalog(type.getCatalog()).stream()
                .anyMatch(a -> GameManager.instance().isAllowed(a.getRarity()));
            if (hasAttachments) addEntry(new SubpageEntry(type.getMenuIcon(), new AttachmentsMenuPage(this, type)));
        }

        setCenterEntry(new RarityScoreEntry());
        setDeselectEntry("&7Deselect all of your attachments", EquipmentController::deselectAttachments);
    }
}
