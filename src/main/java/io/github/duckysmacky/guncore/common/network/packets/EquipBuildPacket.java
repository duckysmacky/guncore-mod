package io.github.duckysmacky.guncore.common.network.packets;

import io.github.duckysmacky.guncore.common.config.BuildSlot;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogEntry;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
import io.github.duckysmacky.guncore.common.config.catalog.EquipmentCatalogManager;
import io.github.duckysmacky.guncore.common.game.EquipmentType;
import io.github.duckysmacky.guncore.common.network.PacketHandler;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

import java.util.List;
import java.util.Optional;

/**
 * Equips a build-a-class item (equipment slots and armor); the entry is looked up on the server by catalog and name,
 * the catalog has to belong to the slot in the active build preset
 */
public class EquipBuildPacket implements IMessage {
    public static final String ARMOR_CATALOG = "armor";

    private EquipmentType type;
    private String catalog;
    private String entryName;

    public EquipBuildPacket() {}

    public EquipBuildPacket(EquipmentType type, String catalog, String entryName) {
        this.type = type;
        this.catalog = catalog;
        this.entryName = entryName;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.type = EquipmentType.fromId(buf.readInt());
        this.catalog = ByteBufUtils.readUTF8String(buf);
        this.entryName = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(type.id());
        ByteBufUtils.writeUTF8String(buf, catalog);
        ByteBufUtils.writeUTF8String(buf, entryName);
    }

    private static boolean isAllowed(EquipmentType type, String catalog) {
        if (type == null || catalog == null) return false;
        if (type == EquipmentType.ARMOR) return ARMOR_CATALOG.equals(catalog);

        List<BuildSlot> layout = ConfigManager.instance().getBuildLayout();
        int index = type.equipmentIndex();
        return index >= 0 && index < layout.size() && layout.get(index).hasCatalog(catalog);
    }

    public static class Handler implements IMessageHandler<EquipBuildPacket, IMessage> {
        @Override
        public IMessage onMessage(EquipBuildPacket message, MessageContext context) {
            if (context.side == Side.SERVER) {
                FMLCommonHandler.instance().getWorldThread(context.netHandler).addScheduledTask(() -> {
                    EntityPlayerMP player = context.getServerHandler().player;
                    if (isAllowed(message.type, message.catalog)) {
                        findEntry(message.type, message.catalog, message.entryName)
                            .ifPresent(entry -> EquipmentController.equipBuildItem(player, message.type, canonicalCatalog(message.type, message.catalog), entry));
                    }

                    PacketHandler.instance().sendTo(new ReopenMenuPacket(), player);
                });
            }
            return null;
        }

        private static Optional<? extends CatalogEntry> findEntry(EquipmentType type, String catalog, String entryName) {
            if (type == EquipmentType.ARMOR)
                return ConfigManager.instance().getCatalogManager().<CatalogEntry>findEntry(CatalogType.ARMOR, entryName);

            return ConfigManager.instance().getEquipmentCatalogManager().findEntry(catalog, entryName);
        }

        private static String canonicalCatalog(EquipmentType type, String catalog) {
            if (type == EquipmentType.ARMOR) return ARMOR_CATALOG;

            EquipmentCatalogManager manager = ConfigManager.instance().getEquipmentCatalogManager();
            String canonical = manager.canonicalId(catalog);
            return canonical != null ? canonical : catalog;
        }
    }
}
