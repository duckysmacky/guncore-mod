package io.github.duckysmacky.guncore.common.network.packets;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.locations.LocationEntry;
import io.github.duckysmacky.guncore.common.game.CommandExecutor;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Teleports the sender to a map location. Open to every player, so only configured coordinates are accepted
 */
public class TeleportPacket implements IMessage {
    private int x;
    private int y;
    private int z;

    public TeleportPacket() {}

    public TeleportPacket(LocationEntry.LocationCoordinates coords) {
        this.x = coords.x;
        this.y = coords.y;
        this.z = coords.z;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
    }

    public static class Handler implements IMessageHandler<TeleportPacket, IMessage> {
        @Override
        public IMessage onMessage(TeleportPacket message, MessageContext context) {
            if (context.side == Side.SERVER) {
                EntityPlayerMP player = context.getServerHandler().player;

                FMLCommonHandler.instance().getWorldThread(context.netHandler).addScheduledTask(() -> {
                    boolean configured = ConfigManager.instance().getLocationCatalogManager().getAllEntries().stream()
                        .map(LocationEntry::getCoordinates)
                        .anyMatch(c -> c.x == message.x && c.y == message.y && c.z == message.z);

                    if (configured) {
                        String command = String.format("tp %s %d %d %d", player.getName(), message.x, message.y, message.z);
                        CommandExecutor.executeAsServer(player.getServer(), command);
                    }
                });
            }
            return null;
        }
    }
}
