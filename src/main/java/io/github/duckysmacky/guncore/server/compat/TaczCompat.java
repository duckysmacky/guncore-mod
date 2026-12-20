package io.github.duckysmacky.guncore.server.compat;

import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.init.ModDamageTypes;
import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.server.ServerEventHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;

/**
 * Optional TACZ compatibility layer. Only loaded when the {@code tacz} mod is present at runtime.
 */
public final class TaczCompat {
    private static boolean registered = false;

    private TaczCompat() {}

    public static void register() {
        if (registered) return;
        registered = true;
        MinecraftForge.EVENT_BUS.register(TaczCompat.class);
        GuncoreMod.LOGGER.info("[TaczCompat] Registered TACZ kill-tracking integration");
    }

    public static boolean isGunDamage(DamageSource source) {
        return source.is(ModDamageTypes.BULLETS_TAG);
    }

    @SubscribeEvent
    public static void onGunKill(EntityKillByGunEvent event) {
        if (event.getLogicalSide() != LogicalSide.SERVER) return;

        if (event.getKilledEntity() instanceof ServerPlayer victim) {
            ServerEventHandler.registerPlayerDeath(victim, event.getAttacker());
        }
    }
}
