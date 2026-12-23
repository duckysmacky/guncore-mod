package io.github.duckysmacky.guncore.common.network;

import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.network.packets.*;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class PacketHandler {
    private static SimpleNetworkWrapper networkWrapperInstance;
    private static int packetId = 0;

    private PacketHandler() {}

    public static SimpleNetworkWrapper instance() {
        return networkWrapperInstance;
    }

    public static void init() {
        networkWrapperInstance = NetworkRegistry.INSTANCE.newSimpleChannel(GuncoreMod.MODID);

        networkWrapperInstance.registerMessage(OpenMainMenuPacket.Handler.class, OpenMainMenuPacket.class, packetId++, Side.CLIENT);
        networkWrapperInstance.registerMessage(ReopenMenuPacket.Handler.class, ReopenMenuPacket.class, packetId++, Side.CLIENT);
        networkWrapperInstance.registerMessage(SyncGameInfoPacket.Handler.class, SyncGameInfoPacket.class, packetId++, Side.CLIENT);
        networkWrapperInstance.registerMessage(RefreshMenuPacket.Handler.class, RefreshMenuPacket.class, packetId++, Side.CLIENT);

        networkWrapperInstance.registerMessage(ExecuteCommandPacket.Handler.class, ExecuteCommandPacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(BroadcastMessagePacket.Handler.class, BroadcastMessagePacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(EquipGunPacket.Handler.class, EquipGunPacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(EquipGadgetPacket.Handler.class, EquipGadgetPacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(EquipKitPacket.Handler.class, EquipKitPacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(SetGameModePacket.Handler.class, SetGameModePacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(SetGameModeVariantPacket.Handler.class, SetGameModeVariantPacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(JoinTeamPacket.Handler.class, JoinTeamPacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(ControlRoundPacket.Handler.class, ControlRoundPacket.class, packetId++, Side.SERVER);

        networkWrapperInstance.registerMessage(SyncRegistryPacket.Handler.class, SyncRegistryPacket.class, packetId++, Side.CLIENT);
        networkWrapperInstance.registerMessage(LoadConfigPacket.Handler.class, LoadConfigPacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(EquipBuildPacket.Handler.class, EquipBuildPacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(EquipmentActionPacket.Handler.class, EquipmentActionPacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(StartPromptPacket.Handler.class, StartPromptPacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(RequestProfilePacket.Handler.class, RequestProfilePacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(OpenProfilePacket.Handler.class, OpenProfilePacket.class, packetId++, Side.CLIENT);
        networkWrapperInstance.registerMessage(RequestLeaderboardsPacket.Handler.class, RequestLeaderboardsPacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(OpenLeaderboardsPacket.Handler.class, OpenLeaderboardsPacket.class, packetId++, Side.CLIENT);
        networkWrapperInstance.registerMessage(SyncSelectionPacket.Handler.class, SyncSelectionPacket.class, packetId++, Side.CLIENT);
        networkWrapperInstance.registerMessage(EquipAttachmentPacket.Handler.class, EquipAttachmentPacket.class, packetId++, Side.SERVER);
        networkWrapperInstance.registerMessage(SyncManifestRegistryPacket.Handler.class, SyncManifestRegistryPacket.class, packetId++, Side.CLIENT);
        networkWrapperInstance.registerMessage(SyncModConfigPacket.Handler.class, SyncModConfigPacket.class, packetId++, Side.CLIENT);
    }
}