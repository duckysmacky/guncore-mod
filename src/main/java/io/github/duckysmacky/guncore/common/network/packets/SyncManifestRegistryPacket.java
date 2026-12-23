package io.github.duckysmacky.guncore.common.network.packets;

import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.config.registry.ManifestRegistry;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Sends either the active manifest list or one catalog file of a {@link ManifestRegistry} from the server to clients */
public class SyncManifestRegistryPacket implements IMessage {
    private String registryId;
    private boolean isManifest;
    private List<CatalogManifestEntry> manifests;
    private String catalogId;
    private String json;

    public SyncManifestRegistryPacket() {}

    public static SyncManifestRegistryPacket manifest(String registryId, List<CatalogManifestEntry> manifests) {
        SyncManifestRegistryPacket packet = new SyncManifestRegistryPacket();
        packet.registryId = registryId;
        packet.isManifest = true;
        packet.manifests = manifests;
        return packet;
    }

    public static SyncManifestRegistryPacket catalog(String registryId, String catalogId, String json) {
        SyncManifestRegistryPacket packet = new SyncManifestRegistryPacket();
        packet.registryId = registryId;
        packet.isManifest = false;
        packet.catalogId = catalogId;
        packet.json = json;
        return packet;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, registryId);
        buf.writeBoolean(isManifest);

        if (isManifest) {
            buf.writeInt(manifests.size());
            manifests.forEach(entry -> entry.toBytes(buf));
        } else {
            ByteBufUtils.writeUTF8String(buf, catalogId);
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            buf.writeInt(bytes.length);
            buf.writeBytes(bytes);
        }
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        registryId = ByteBufUtils.readUTF8String(buf);
        isManifest = buf.readBoolean();

        if (isManifest) {
            int count = buf.readInt();
            manifests = new ArrayList<>(count);
            for (int i = 0; i < count; i++)
                manifests.add(CatalogManifestEntry.fromBytes(buf));
        } else {
            catalogId = ByteBufUtils.readUTF8String(buf);
            int length = buf.readInt();
            byte[] bytes = new byte[length];
            buf.readBytes(bytes);
            json = new String(bytes, StandardCharsets.UTF_8);
        }
    }

    public static class Handler implements IMessageHandler<SyncManifestRegistryPacket, IMessage> {
        @Override
        public IMessage onMessage(SyncManifestRegistryPacket message, MessageContext context) {
            if (context.side == Side.CLIENT) {
                Minecraft.getMinecraft().addScheduledTask(() -> {
                    ManifestRegistry<?> registry = ConfigManager.instance().getManifestRegistry(message.registryId);
                    if (message.isManifest) registry.cacheManifest(message.manifests);
                    else registry.cacheCatalog(message.catalogId, message.json);
                });
            }
            return null;
        }
    }
}
