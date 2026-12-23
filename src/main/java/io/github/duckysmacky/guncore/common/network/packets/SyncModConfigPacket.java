package io.github.duckysmacky.guncore.common.network.packets;

import com.google.gson.Gson;
import io.github.duckysmacky.guncore.client.gui.menu.MenuGui;
import io.github.duckysmacky.guncore.client.gui.menu.MenuManager;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.ModConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Sends the server's {@code config.json} ({@link ModConfig}) to clients */
public class SyncModConfigPacket implements IMessage {
    private static final Gson GSON = new Gson();
    private String json;

    public SyncModConfigPacket() {}

    public SyncModConfigPacket(ModConfig config) {
        this.json = GSON.toJson(config);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        buf.writeInt(bytes.length);
        buf.writeBytes(bytes);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int length = buf.readInt();
        byte[] bytes = new byte[length];
        buf.readBytes(bytes);
        this.json = new String(bytes, StandardCharsets.UTF_8);
    }

    public static class Handler implements IMessageHandler<SyncModConfigPacket, IMessage> {
        @Override
        public IMessage onMessage(SyncModConfigPacket message, MessageContext context) {
            if (context.side == Side.CLIENT) {
                Minecraft.getMinecraft().addScheduledTask(() -> {
                    ModConfig previous = ConfigManager.instance().getModConfig();
                    ModConfig updated = ModConfig.withDefaults(GSON.fromJson(message.json, ModConfig.class));
                    ConfigManager.instance().setModConfig(updated);

                    boolean rebuildMenu = previous.sameItemDetection != updated.sameItemDetection
                        || !Objects.equals(previous.allowSameItemsInSlot, updated.allowSameItemsInSlot);
                    if (rebuildMenu) {
                        MenuManager.instance().refreshMenu();
                        GuiScreen screen = Minecraft.getMinecraft().currentScreen;
                        if (screen instanceof MenuGui) ((MenuGui) screen).refresh();
                    }
                });
            }
            return null;
        }
    }
}
