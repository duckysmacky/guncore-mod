package io.github.duckysmacky.guncore.client.game;

import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.game.Team;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Makes teammates glow in team modes. Entity#setGlowingTag on the client world only sets a local flag,
 * so enemies never see it; the outline color comes from the vanilla team color.
 */
@Mod.EventBusSubscriber(modid = GuncoreMod.MOD_ID, value = Dist.CLIENT)
public class AllyGlow {
    private static final Set<UUID> glowingAllies = new HashSet<>();

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END) return;
        if (mc.level == null || mc.player == null) {
            glowingAllies.clear();
            return;
        }

        ClientGameInfo info = ClientGameInfo.instance();
        Team own = info.getOwnTeam();
        boolean enabled = info.isTeamMode() && own != Team.NONE;

        for (Player player : mc.level.players()) {
            UUID id = player.getUUID();
            boolean shouldGlow = enabled && player != mc.player && info.getTeam(id) == own;

            if (shouldGlow) {
                player.setGlowingTag(true);
                glowingAllies.add(id);
            } else if (glowingAllies.remove(id)) {
                player.setGlowingTag(false);
            }
        }
    }
}
