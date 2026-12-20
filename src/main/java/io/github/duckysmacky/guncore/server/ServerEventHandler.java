package io.github.duckysmacky.guncore.server;

import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.compat.TaczCompat;
import io.github.duckysmacky.guncore.server.game.ChatPrompt;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.stats.StatsDatabase;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = GuncoreMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ServerEventHandler {
    private static int tickCount = 0;
    private static final Map<UUID, Integer> lastDeathTick = new HashMap<>();

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        lastDeathTick.clear();
        ConfigManager.instance().load();
        StatsDatabase.instance().open();
        GameManager.applyWorldSettings(event.getServer());
        GameManager.registerPrompts();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        StatsDatabase.instance().close();
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        GameManager.instance().updatePlayerList();
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ChatPrompt.clear(player);
        }
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        if (ChatPrompt.handleChat(event.getPlayer(), event.getRawText())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            tickCount++;

            GameManager.instance().tick(tickCount);

            if (tickCount >= 20) tickCount = 0;
        }
    }

    /** Stops equipped items from being thrown out and re-picked up to dodge selection rules */
    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (GameManager.instance().isRunning()) return;
        ItemStack stack = event.getEntity().getItem();
        if (!EquipmentController.isEquipped(stack)) return;

        // cancelling only stops the entity spawning: the stack is already out of the inventory, so put it back
        event.setCanceled(true);

        Player player = event.getPlayer();
        Inventory inventory = player.getInventory();
        // Q-drop empties the held slot: return the stack to where it was
        if (inventory.getSelected().isEmpty()) inventory.setItem(inventory.selected, stack);
        else inventory.add(stack);

        player.sendSystemMessage(Component.literal(
            TextUtils.translateColorCodes("&cCannot drop equipped items")
        ));
        if (player instanceof ServerPlayer serverPlayer) {
            EquipmentController.syncInventory(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onItemPickup(EntityItemPickupEvent event) {
        if (!GameManager.instance().isItemPickup()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer victim) {
            // TACZ fires EntityKillByGunEvent right after hurt() for bullet kills
            if (ModList.get().isLoaded("tacz") && TaczCompat.isGunDamage(event.getSource())) {
                return;
            }

            // getEntity() is the one responsible for the damage (e.g. the shooter of an arrow or bullet)
            registerPlayerDeath(victim, event.getSource().getEntity());
        }
    }

    public static void registerPlayerDeath(ServerPlayer victim, Entity killerEntity) {
        int currentTick = victim.server.getTickCount();
        Integer previousTick = lastDeathTick.put(victim.getUUID(), currentTick);
        if (previousTick != null && previousTick == currentTick) return;

        if (killerEntity instanceof ServerPlayer killer && killer != victim) {
            GameManager.instance().onPlayerKill(killer, victim);
        } else {
            GameManager.instance().onEnvironmentalDeath(victim);
        }
    }
}
