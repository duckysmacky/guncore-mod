package io.github.duckysmacky.guncore.common.network.packets;

import io.github.duckysmacky.guncore.common.config.BuildSlot;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogEntry;
import io.github.duckysmacky.guncore.common.config.catalog.CatalogType;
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

/**
 * Equips a build-a-class item (equipment slots and armor); the entry is looked up on the server by catalog and name,
 * the catalog has to belong to the slot in the active build preset
 */
public class EquipBuildPacket implements IMessage {
    private EquipmentType type;
    private CatalogType catalog;
    private String entryName;

    public EquipBuildPacket() {}

    public EquipBuildPacket(EquipmentType type, CatalogType catalog, String entryName) {
        this.type = type;
        this.catalog = catalog;
        this.entryName = entryName;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.type = EquipmentType.fromId(buf.readInt());
        this.catalog = CatalogType.values()[buf.readInt()];
        this.entryName = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(type.id());
        buf.writeInt(catalog.ordinal());
        ByteBufUtils.writeUTF8String(buf, entryName);
    }

    private static boolean isAllowed(EquipmentType type, CatalogType catalog) {
        if (type == null) return false;
        if (type == EquipmentType.ARMOR) return catalog == CatalogType.ARMOR;

        List<BuildSlot> layout = ConfigManager.instance().getBuildLayout();
        int index = type.equipmentIndex();
        return index >= 0 && index < layout.size() && layout.get(index).catalogs.contains(catalog);
    }

    public static class Handler implements IMessageHandler<EquipBuildPacket, IMessage> {
        @Override
        public IMessage onMessage(EquipBuildPacket message, MessageContext context) {
            if (context.side == Side.SERVER) {
                FMLCommonHandler.instance().getWorldThread(context.netHandler).addScheduledTask(() -> {
                    EntityPlayerMP player = context.getServerHandler().player;
                    if (isAllowed(message.type, message.catalog)) {
                        ConfigManager.instance().getCatalogManager().<CatalogEntry>findEntry(message.catalog, message.entryName)
                            .ifPresent(entry -> EquipmentController.equipBuildItem(player, message.type, message.catalog, entry));
                    }

                    PacketHandler.instance().sendTo(new ReopenMenuPacket(), player);
                });
            }
            return null;
        }
    }
}
