package io.github.duckysmacky.guncore.server.stats;

import io.github.duckysmacky.guncore.common.game.PlayerProfile;
import io.github.duckysmacky.guncore.common.game.UsageCategory;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.menu.BaseMenuPage;
import io.github.duckysmacky.guncore.server.menu.MenuManager;
import io.github.duckysmacky.guncore.server.menu.pages.ProfileMenuPage;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Resolves player profiles and shows them: as the profile menu to players, as chat lines to the console */
public final class Profiles {
    private Profiles() {}

    /** @param targetName player to show, null or empty for the sender itself */
    public static void show(CommandSourceStack source, String targetName) {
        boolean self = targetName == null || targetName.isEmpty();
        ServerPlayer senderPlayer = source.getPlayer();

        if (self && senderPlayer == null) {
            source.sendFailure(Component.literal("Console must specify a player: /guncore stats <player>"));
            return;
        }

        PlayerProfile profile = self ? loadOwn(senderPlayer) : loadByName(source.getServer(), targetName);
        if (profile == null) {
            source.sendFailure(Component.literal("No stats found for player '" + targetName + "'"));
            return;
        }

        if (senderPlayer != null) {
            new ProfileMenuPage(MenuManager.instance().getMainMenu(), source.getServer(), profile).open(senderPlayer);
        } else {
            print(source, profile);
        }
    }

    public static void openOwn(ServerPlayer player, BaseMenuPage parent) {
        new ProfileMenuPage(parent, player.server, loadOwn(player)).open(player);
    }

    /** A player always has a profile, empty until their first finished round */
    public static PlayerProfile loadOwn(ServerPlayer player) {
        PlayerProfile profile = StatsDatabase.instance().loadProfile(
            StatsDatabase.instance().keyOf(player.getUUID(), player.getScoreboardName())
        );
        if (profile != null) return profile;

        profile = new PlayerProfile();
        profile.name = player.getScoreboardName();
        return profile;
    }

    private static PlayerProfile loadByName(MinecraftServer server, String name) {
        ServerPlayer online = server.getPlayerList().getPlayerByName(name);
        if (online != null) return loadOwn(online);

        UUID uuid = StatsDatabase.instance().findUuidByName(name);
        return uuid == null ? null : StatsDatabase.instance().loadProfile(uuid);
    }

    private static void print(CommandSourceStack source, PlayerProfile p) {
        message(source, "&f&l--- Profile: " + p.name + " ---");
        message(source, String.format("&7Games: &f%d &7(%d wins, %d losses)", p.games, p.wins, p.losses));
        message(source, String.format("&7Kills: &f%d &7Deaths: &f%d &7Best round: &f%d &7Best streak: &f%d &7MVPs: &f%d",
            p.kills, p.deaths, p.bestRoundKills, p.bestStreak, p.mvps));

        for (UsageCategory category : UsageCategory.values()) {
            List<PlayerProfile.Usage> favorites = p.getFavorites(category);
            if (favorites.isEmpty()) continue;

            message(source, "&7" + category.display + ": &f" + favorites.stream()
                .map(u -> u.item + " &7(" + u.uses + ")&f")
                .collect(Collectors.joining(", ")));
        }
    }

    private static void message(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(TextUtils.translateColorCodes(text)), false);
    }
}
