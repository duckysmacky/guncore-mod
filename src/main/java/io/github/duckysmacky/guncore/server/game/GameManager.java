package io.github.duckysmacky.guncore.server.game;

import io.github.duckysmacky.guncore.common.util.Permissions;
import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.BuildSlot;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.Settings;
import io.github.duckysmacky.guncore.common.config.catalog.Rarity;
import io.github.duckysmacky.guncore.common.game.*;
import io.github.duckysmacky.guncore.common.network.PacketHandler;
import io.github.duckysmacky.guncore.common.network.packets.SyncGameInfoPacket;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.menu.MenuManager;
import io.github.duckysmacky.guncore.server.stats.StatsDatabase;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class GameManager {
    private static final String ID = "GameManager";
    private static final int[] announcementIntervalsSecs = new int[]{1200, 900, 600, 300, 180, 120, 60, 30, 10, 5, 4, 3, 2, 1};
    private static final Map<String, GameRules.Key<GameRules.BooleanValue>> WORLD_GAMERULES = new LinkedHashMap<>();

    static {
        WORLD_GAMERULES.put("doWeatherCycle", GameRules.RULE_WEATHER_CYCLE);
        WORLD_GAMERULES.put("doDaylightCycle", GameRules.RULE_DAYLIGHT);
        WORLD_GAMERULES.put("doFireTick", GameRules.RULE_DOFIRETICK);
        WORLD_GAMERULES.put("doTileDrops", GameRules.RULE_DOBLOCKDROPS);
        WORLD_GAMERULES.put("naturalRegeneration", GameRules.RULE_NATURAL_REGENERATION);
        WORLD_GAMERULES.put("doMobSpawning", GameRules.RULE_DOMOBSPAWNING);
    }

    private static GameManager instance;
    private final Map<UUID, PlayerStats> playerStats;
    private final Map<Team, List<UUID>> teams;
    private final Map<UUID, List<StatsDatabase.Selection>> roundLoadouts = new HashMap<>();
    private GameState state;
    private int roundDurationSec;
    /** Seconds since the last automatic item cleanup */
    private int itemCleanupSec;

    private GameManager() {
        this.playerStats = new HashMap<>();
        this.teams = new EnumMap<>(Team.class);
        Arrays.stream(Team.values()).forEach(t -> teams.put(t, new ArrayList<>()));
        this.state = GameState.NOT_STARTED;
    }

    public static GameManager instance() {
        if (instance == null) {
            instance = new GameManager();
            instance.updatePlayerList();
        }

        return instance;
    }

    public boolean isRunning() {
        return state == GameState.RUNNING;
    }

    // Creates the vanilla scoreboard teams mirroring the mod ones; safe to call repeatedly
    private static void ensureVanillaTeams() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        Scoreboard scoreboard = server.getScoreboard();

        for (Team team : Team.values()) {
            String name = team.scoreboardName();

            if (scoreboard.getPlayerTeam(name) == null)
                CommandExecutor.execute("team add " + name);

            if (team == Team.NONE) {
                CommandExecutor.execute("team modify none nametagVisibility never");
                CommandExecutor.execute("team modify none seeFriendlyInvisibles false");
            } else {
                CommandExecutor.execute("team modify " + name + " nametagVisibility hideForOtherTeams");
                CommandExecutor.execute("team modify " + name + " color " + team.color.getName());
            }
        }
    }

    public static void setupWorldSettings() {
        ensureVanillaTeams();

        Settings defaults = Settings.createDefault();
        settings().world.gamerules.clear();
        settings().world.gamerules.putAll(defaults.world.gamerules);
        ConfigManager.instance().saveSettings();

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            applyWorldSettings(server);
            server.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, server);
        }

        announceSetting("World settings", "defaults");
    }

    /** Announces a changed setting to everyone so the format stays uniform */
    public static void announceSetting(String setting, String value) {
        ServerBroadcaster.message(String.format("&6&lSetting &8| &f%s &7set to &e&l%s", setting, value));
        ServerSoundPlayer.playForAll(SoundEvents.NOTE_BLOCK_HARP.get(), 1f, 1f);
    }

    private static void setGamerule(MinecraftServer server, String rule, boolean value) {
        GameRules.Key<GameRules.BooleanValue> key = WORLD_GAMERULES.get(rule);
        if (key != null) {
            server.getGameRules().getRule(key).set(value, server);
        }
    }

    /** Runs every saved gamerule on the given server. Called on server start and config reload. */
    public static void applyWorldSettings(MinecraftServer server) {
        if (server == null) return;

        // not configurable: the mod hands out loadouts itself, so dropped loadouts must never happen
        server.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, server);

        settings().world.gamerules.forEach((rule, value) -> setGamerule(server, rule, value));
    }

    public static Set<String> worldGamerules() {
        return Collections.unmodifiableSet(settings().world.gamerules.keySet());
    }

    public static boolean isWorldGamerule(String rule) {
        return Boolean.TRUE.equals(settings().world.gamerules.get(rule));
    }

    public static void setWorldGamerule(String rule, boolean value) {
        if (!settings().world.gamerules.containsKey(rule)) {
            throw new IllegalArgumentException("Unknown world gamerule: " + rule);
        }

        settings().world.gamerules.put(rule, value);
        ConfigManager.instance().saveSettings();

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) setGamerule(server, rule, value);

        announceSetting(rule, value ? "enabled" : "disabled");
    }

    private static Settings settings() {
        return ConfigManager.instance().getSettings();
    }

    public void updatePlayerList() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();

        if (server == null) {
            GuncoreMod.LOGGER.error("[{}] Cannot update player list: server is null!", ID);
            return;
        }

        GuncoreMod.LOGGER.info("[{}] {}", ID, "Updating player list from server");
        ensureVanillaTeams();
        server.getPlayerList().getPlayers().forEach(
            p -> playerStats.computeIfAbsent(p.getUUID(), k -> {
                switchTeamTo(p.getUUID(), Team.NONE);
                String command = String.format("team join none %s", p.getScoreboardName());
                CommandExecutor.execute(command);
                return new PlayerStats(p.getScoreboardName());
            })
        );
    }

    public void startRound() {
        if (state != GameState.RUNNING && state != GameState.PAUSED) {
            updatePlayerList();

            state = GameState.RUNNING;
            roundDurationSec = 0;

            playerStats.values().forEach(p -> {
                p.resetStats();

                if (getGameModeVariant() == GameMode.Variant.LIVES)
                    p.setLives(getStartingLives());
            });

            snapshotLoadouts();

            if (getGameMode() != GameMode.FFA) {
                teams.get(Team.NONE).forEach(
                    p -> ServerBroadcaster.warning(String.format("&7Player &f&l%s &7didn't join any team!", playerStats.get(p).getUsername()))
                );
            }

            ServerBroadcaster.message("&a&lRound started");
            ServerSoundPlayer.playForAll(SoundEvents.END_PORTAL_SPAWN, 1f, 1f);
        } else {
            ServerBroadcaster.error("&7There is already a round in progress!");
            ServerSoundPlayer.playForAll(SoundEvents.VILLAGER_NO, 1f, 1f);
        }
    }

    public void toggleRoundPause() {
        if (state == GameState.RUNNING) {
            state = GameState.PAUSED;
            ServerBroadcaster.message("&e&lRound paused");
            ServerSoundPlayer.playForAll(SoundEvents.NOTE_BLOCK_BASS.get(), 1f, 1f);
        } else if (state == GameState.PAUSED) {
            state = GameState.RUNNING;
            ServerBroadcaster.message("&e&lRound continued");
            ServerSoundPlayer.playForAll(SoundEvents.NOTE_BLOCK_BASS.get(), 1f, 1f);
        } else {
            ServerBroadcaster.error("&7There is no round in progress!");
            ServerSoundPlayer.playForAll(SoundEvents.VILLAGER_NO, 1f, 1f);
        }
    }

    public void resetRound() {
        state = GameState.NOT_STARTED;
        roundDurationSec = 0;
        roundLoadouts.clear();
        playerStats.values().forEach(PlayerStats::resetStats);
        ServerBroadcaster.message("&c&lRound reset");
        ServerSoundPlayer.playForAll(SoundEvents.NOTE_BLOCK_BASS.get(), 1f, 1f);
    }

    public void endRound() {
        if (state == GameState.RUNNING || state == GameState.PAUSED) {
            state = GameState.ENDED;
            int duration = roundDurationSec;
            roundDurationSec = 0;
            ServerBroadcaster.message("&a&lRound ended");
            ServerSoundPlayer.playForAll(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            recordRound(determineWinner(), duration);
        } else {
            ServerBroadcaster.error("&7There is no round in progress!");
            ServerSoundPlayer.playForAll(SoundEvents.VILLAGER_NO, 1f, 1f);
        }
    }

    public void tick(int tickCount) {
        // every second
        if (state == GameState.RUNNING && tickCount % 20 == 0) {
            roundDurationSec++;

            if (getGameModeVariant() == GameMode.Variant.TIME) {
                int roundTimeLeftSecs = getRoundLengthSec() - roundDurationSec;

                if (Arrays.stream(announcementIntervalsSecs).anyMatch(s -> s == roundTimeLeftSecs))
                    printRoundTimeLeft(roundTimeLeftSecs);

                if (roundTimeLeftSecs <= 0)
                    endRound();
            }
        }

        if (isItemCleanup() && tickCount % 20 == 0 && ++itemCleanupSec >= settings().world.itemCleanupIntervalSec) {
            itemCleanupSec = 0;
            clearDroppedItems();
        }

        // every 0.5 second
        if (tickCount % 10 == 0) syncToClients();
    }

    public void syncToClients() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        Map<UUID, Team> playerTeams = new HashMap<>();
        playerStats.keySet().forEach(uuid -> playerTeams.put(uuid, getPlayerTeam(uuid)));

        SyncGameInfoPacket packet = new SyncGameInfoPacket(
            getGameMode(), getGameModeVariant(), state, roundDurationSec,
            getRoundLengthSec(), getKillTarget(),
            playerStats, playerTeams
        );
        PacketHandler.CHANNEL.send(PacketDistributor.ALL.noArg(), packet);
    }

    public void onPlayerKill(ServerPlayer killer, ServerPlayer victim) {
        if (state != GameState.RUNNING) return;

        getStats(killer).registerKill();

        // a player kill always costs the victim a life, regardless of the kill-only life loss setting
        registerDeath(victim, true);

        ServerSoundPlayer.playFor(killer, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.5f, 1f);
    }

    /**
     * Registers a death with no attributable player killer (fall damage, self-inflicted, environmental).
     * Only costs the victim a life when kill-only life loss is disabled.
     */
    public void onEnvironmentalDeath(ServerPlayer victim) {
        if (state != GameState.RUNNING) return;

        registerDeath(victim, !isKillOnlyLifeLoss());
    }

    private void registerDeath(ServerPlayer victim, boolean loseLife) {
        PlayerStats victimStats = getStats(victim);
        victimStats.registerDeath();

        if (loseLife) {
            victimStats.loseLife();
            announceLivesLeft(victim, victimStats);
        }

        checkRoundEndConditions();
    }

    private void announceLivesLeft(ServerPlayer victim, PlayerStats victimStats) {
        if (getGameModeVariant() != GameMode.Variant.LIVES) return;

        if (victimStats.getLives() <= 0) {
            victim.setGameMode(GameType.SPECTATOR);
            ServerBroadcaster.message(String.format("&f&l%s &c&lis out of lives!", victim.getScoreboardName()));
            ServerSoundPlayer.playForAll(SoundEvents.ENDER_DRAGON_GROWL, 1f, 1f);
        } else if (victimStats.getLives() == 1) {
            String message = TextUtils.translateColorCodes("&c&lYou only have &f&l1 &e&llife left");
            victim.sendSystemMessage(Component.literal(message));
            ServerSoundPlayer.playFor(victim, SoundEvents.GLASS_BREAK, 1f, 1f);
        } else {
            String message = TextUtils.translateColorCodes(String.format("&e&lYou have &f&l%s &e&llives left", victimStats.getLives()));
            victim.sendSystemMessage(Component.literal(message));
            ServerSoundPlayer.playFor(victim, SoundEvents.GLASS_BREAK, 1f, 1f);
        }
    }

    public void printRoundTimeLeft(int timeLeftSecs) {
        ServerBroadcaster.message(String.format("&e&lTime Left: &f%s", TextUtils.formatTime(timeLeftSecs)));
        ServerSoundPlayer.playForAll(SoundEvents.NOTE_BLOCK_HAT.get(), 1f, 1f);
    }

    public void printGameScoreboard() {
        updatePlayerList();

        ServerBroadcaster.message("&f&l--- Scoreboard ---");

        AtomicInteger place = new AtomicInteger(1);
        playerStats.values().stream()
            .sorted(PlayerStats.RANKING)
            .forEach(p -> ServerBroadcaster.message(String.format(
                "&f %d - %s &7(%s kills, %s deaths, %s lives)",
                place.getAndIncrement(), p.getUsername(), p.getKills(), p.getDeaths(), p.getLives())
            ));
    }

    public void printTeams() {
        updatePlayerList();

        ServerBroadcaster.message("&f&l--- Teams ---");

        teams.forEach((team, uuids) -> {
            ServerBroadcaster.message(team.color + team.display + " Team:");
            uuids.stream()
                .map(playerStats::get)
                .filter(Objects::nonNull)
                .sorted(PlayerStats.RANKING)
                .forEach(p -> ServerBroadcaster.message(String.format(" - &f%s: &7(%s kills, %s deaths, %s lives)",
                    p.getUsername(), p.getKills(), p.getDeaths(), p.getLives())));
        });
    }

    public void setSpawnpoint(ServerPlayer target) {
        BlockPos pos = target.blockPosition();

        target.setRespawnPosition(target.level().dimension(), pos, target.getYRot(), true, false);
        target.setGameMode(GameType.SURVIVAL);
        target.serverLevel().setBlockAndUpdate(pos.below(), Blocks.BEDROCK.defaultBlockState());

        ServerBroadcaster.message(String.format("&fSet &f&l%s&f's spawnpoint at &7%s", target.getScoreboardName(), pos.toShortString()));
        ServerSoundPlayer.playFor(target, SoundEvents.ANVIL_LAND, 1f, 1f);
    }

    public void joinTeam(ServerPlayer player, Team team) {
        if (getGameMode() == GameMode.FFA) {
            // only operators change the game mode
            if (!Permissions.isOperator(player)) {
                player.sendSystemMessage(Component.literal("There are no teams in Free for all").withStyle(ChatFormatting.RED));
                return;
            }

            setGameMode(GameMode.TDM);
        }

        ensureVanillaTeams();
        switchTeamTo(player.getUUID(), team);
        String command = String.format("team join %s %s", team.scoreboardName(), player.getScoreboardName());
        CommandExecutor.execute(command);

        ServerBroadcaster.message(String.format(
            "&7Player &f%s &7joined the %s%s Team",
            player.getScoreboardName(), team.color, team.display
        ));
        ServerSoundPlayer.playForAll(SoundEvents.NOTE_BLOCK_HARP.get(), 1f, 1f);
    }

    public void setGameMode(GameMode gameMode) {
        if (state != GameState.RUNNING && state != GameState.PAUSED) {
            if (gameMode == GameMode.FFA) {
                playerStats.keySet().forEach(uuid -> switchTeamTo(uuid, Team.NONE));
                CommandExecutor.execute("team join none @a");
            }

            settings().game.mode = gameMode;
            ConfigManager.instance().saveSettings();
            syncToClients();
            announceSetting("Game mode", gameMode.display);
        } else {
            ServerBroadcaster.error("&7There is already a round in progress!");
            ServerSoundPlayer.playForAll(SoundEvents.VILLAGER_NO, 1f, 1f);
        }
    }

    public void setGameModeVariant(GameMode.Variant gameModeVariant) {
        if (state != GameState.RUNNING && state != GameState.PAUSED) {
            settings().game.variant = gameModeVariant;
            ConfigManager.instance().saveSettings();
            syncToClients();
            announceSetting("Win condition", gameModeVariant.display);
        } else {
            ServerBroadcaster.error("&7There is already a round in progress!");
            ServerSoundPlayer.playForAll(SoundEvents.VILLAGER_NO, 1f, 1f);
        }
    }

    public static void registerPrompts() {
        for (GameValue value : GameValue.values()) {
            ChatPrompt.register(value.promptId(), player -> {
                GameMode mode = instance().getGameMode();
                return ChatPrompt.integer(
                    String.format("Enter the new %s for &f%s&e, in %s", value.display.toLowerCase(), mode.display, value.unit),
                    1, 9999, amount -> instance().setGameValue(mode, value, amount)
                );
            });
        }

        ChatPrompt.register(LoadoutSystem.PRESET_PROMPT_ID, player -> new ChatPrompt(
            "Enter the name of the rarity preset to use",
            answer -> instance().selectRarityPreset(answer) ? null : "Unknown preset"
        ).withDetail("Available: " + ChatPrompt.options(settings().equipment.rarityPresets.keySet())));

        ChatPrompt.register(LoadoutSystem.BUILD_PRESET_PROMPT_ID, player -> new ChatPrompt(
            "Enter the name of the build-a-class preset to use",
            answer -> instance().selectBuildPreset(answer) ? null : "Unknown preset"
        )
            .withDetail("Available: " + ChatPrompt.options(ConfigManager.instance().getBuildPresets().keySet()))
            .withDetail("Switching presets resets every player's selection"));

        ChatPrompt.register(LoadoutSystem.MAX_ATTACHMENTS_PROMPT_ID, player -> ChatPrompt.integer(
            "Enter the new max amount of attachments per player", 0, 99, amount -> instance().setMaxAttachments(amount)
        ));
    }

    public void setGameValue(GameMode mode, GameValue value, int amount) {
        Settings.GameModeSettings config = settings().game.configFor(mode);
        int stored = amount * value.factor;

        switch (value) {
            case ROUND_TIME -> config.roundLengthSec = stored;
            case LIVES -> config.startingLives = stored;
            case KILL_TARGET -> config.killTarget = stored;
        }

        ConfigManager.instance().saveSettings();
        syncToClients();

        String shown = value == GameValue.ROUND_TIME ? TextUtils.formatTime(stored) : String.valueOf(stored);
        announceSetting(value.display + " (" + mode.display + ")", shown);
    }

    public PlayerStats getStats(Player player) {
        UUID uuid = player.getUUID();
        playerStats.computeIfAbsent(uuid, k -> new PlayerStats(player.getScoreboardName()));
        return playerStats.get(uuid);
    }

    public int getRoundLengthSec() {
        return settings().game.configFor(getGameMode()).roundLengthSec;
    }

    public int getStartingLives() {
        return settings().game.configFor(getGameMode()).startingLives;
    }

    public int getKillTarget() {
        return settings().game.configFor(getGameMode()).killTarget;
    }

    public GameMode getGameMode() {
        return settings().game.mode;
    }

    public GameMode.Variant getGameModeVariant() {
        return settings().game.variant;
    }

    public EquipmentMode getEquipmentMode() {
        return settings().equipment.mode;
    }

    public int getMaxAttachments() {
        return settings().equipment.maxAttachments;
    }

    public void setMaxAttachments(int max) {
        settings().equipment.maxAttachments = max;
        ConfigManager.instance().saveSettings();
        announceSetting("Max attachments", String.valueOf(max));
    }

    public boolean isAnnounceEquipment() {
        return settings().equipment.announceEquipment;
    }

    public boolean isMythicsEnabled() {
        return settings().equipment.mythicsEnabled;
    }

    public void setMythicsEnabled(boolean enabled) {
        settings().equipment.mythicsEnabled = enabled;
        ConfigManager.instance().saveSettings();
        MenuManager.instance().refreshMenu();
        announceSetting("Mythic items", enabled ? "enabled" : "disabled");
    }

    public boolean isAllowed(Rarity rarity) {
        return rarity != Rarity.MYTHIC || isMythicsEnabled();
    }

    public LoadoutSystem getLoadoutSystem() {
        return settings().equipment.loadoutSystem;
    }

    public void setLoadoutSystem(LoadoutSystem system) {
        settings().equipment.loadoutSystem = system;
        ConfigManager.instance().saveSettings();
        MenuManager.instance().refreshMenu();
        announceSetting("Loadout system", system.display);
    }

    public Settings.RarityPreset getRarityPreset() {
        return settings().equipment.selectedPreset();
    }

    public String getRarityPresetName() {
        return settings().equipment.rarityPreset;
    }

    public Collection<String> getRarityPresetNames() {
        return settings().equipment.rarityPresets.keySet();
    }

    public boolean selectRarityPreset(String name) {
        if (!settings().equipment.rarityPresets.containsKey(name)) return false;

        settings().equipment.rarityPreset = name;
        ConfigManager.instance().saveSettings();
        MenuManager.instance().refreshMenu();
        announceSetting("Rarity preset", name);
        return true;
    }

    public ItemStack withRarityScore(ItemStack icon, Rarity rarity) {
        if (getLoadoutSystem() != LoadoutSystem.RARITY_SCORE) return icon;

        ItemStack copy = icon.copy();
        CompoundTag display = copy.getOrCreateTagElement("display");
        ListTag lore = display.getList("Lore", Tag.TAG_STRING);
        String line = ChatFormatting.GRAY + "Rarity Score: " + ChatFormatting.WHITE + getRarityPreset().scoreOf(rarity);
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(line))));
        display.put("Lore", lore);
        return copy;
    }

    public void setAnnounceEquipment(boolean announce) {
        settings().equipment.announceEquipment = announce;
        ConfigManager.instance().saveSettings();
        announceSetting("Equipment announcements", announce ? "enabled" : "disabled");
    }

    public boolean isAllowSameEquipment() {
        return settings().equipment.allowSameEquipment;
    }

    public void setAllowSameEquipment(boolean allow) {
        settings().equipment.allowSameEquipment = allow;
        ConfigManager.instance().saveSettings();
        announceSetting("Same equipment", allow ? "enabled" : "disabled");
    }

    public List<BuildSlot> getBuildLayout() {
        return ConfigManager.instance().getBuildLayout();
    }

    public String getBuildPresetName() {
        return settings().equipment.buildPreset;
    }

    public Collection<String> getBuildPresetNames() {
        return ConfigManager.instance().getBuildPresets().keySet();
    }

    public boolean selectBuildPreset(String name) {
        if (!ConfigManager.instance().getBuildPresets().containsKey(name)) return false;

        if (state == GameState.RUNNING || state == GameState.PAUSED) {
            ServerBroadcaster.error("&7There is already a round in progress!");
            ServerSoundPlayer.playForAll(SoundEvents.VILLAGER_NO, 1f, 1f);
            return true;
        }

        settings().equipment.buildPreset = name;
        ConfigManager.instance().saveSettings();
        EquipmentManager.instance().clearAll();
        MenuManager.instance().refreshMenu();
        announceSetting("Build-a-class preset", name);
        return true;
    }

    /** Display name of an equipment slot (preset slot name for build slots, fixed display otherwise) */
    public String slotName(EquipmentType type) {
        int index = type.equipmentIndex();
        if (index < 0) return type.display;

        List<BuildSlot> layout = getBuildLayout();
        if (index >= layout.size()) return type.display;
        return BuildSlot.names(layout).get(index);
    }

    /** Max selectable items for a build slot */
    public int slotMax(EquipmentType type) {
        int index = type.equipmentIndex();
        List<BuildSlot> layout = getBuildLayout();
        if (index < 0 || index >= layout.size()) return 1;
        return layout.get(index).max;
    }

    public void setEquipmentMode(EquipmentMode equipmentMode) {
        if (state != GameState.RUNNING && state != GameState.PAUSED) {
            settings().equipment.mode = equipmentMode;
            ConfigManager.instance().saveSettings();
            EquipmentManager.instance().clearAll();
            MenuManager.instance().refreshMenu();
            announceSetting("Equipment mode", equipmentMode.display);
        } else {
            ServerBroadcaster.error("&7There is already a round in progress!");
            ServerSoundPlayer.playForAll(SoundEvents.VILLAGER_NO, 1f, 1f);
        }
    }

    public boolean isKillOnlyLifeLoss() {
        return settings().game.killOnlyLifeLoss;
    }

    public void setKillOnlyLifeLoss(boolean killOnlyLifeLoss) {
        settings().game.killOnlyLifeLoss = killOnlyLifeLoss;
        ConfigManager.instance().saveSettings();
        syncToClients();
        announceSetting("Kill-only life loss", killOnlyLifeLoss ? "enabled" : "disabled");
    }

    public boolean isItemPickup() {
        return settings().world.itemPickup;
    }

    public void setItemPickup(boolean itemPickup) {
        settings().world.itemPickup = itemPickup;
        ConfigManager.instance().saveSettings();
        announceSetting("Item pickup", itemPickup ? "enabled" : "disabled");
    }

    public boolean isItemCleanup() {
        return settings().world.itemCleanup;
    }

    public void setItemCleanup(boolean itemCleanup) {
        settings().world.itemCleanup = itemCleanup;
        itemCleanupSec = 0;
        ConfigManager.instance().saveSettings();
        announceSetting("Automatic item cleanup", itemCleanup ? "enabled" : "disabled");
    }

    /** Silently removes dropped items and falling blocks in every loaded level */
    public void clearDroppedItems() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        for (ServerLevel level : server.getAllLevels()) {
            List<Entity> toRemove = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof ItemEntity || entity instanceof FallingBlockEntity) {
                    toRemove.add(entity);
                }
            }
            toRemove.forEach(Entity::discard);
        }
    }

    public long getRoundDurationSec() {
        return roundDurationSec;
    }

    private void switchTeamTo(UUID uuid, Team targetTeam) {
        teams.forEach((team, uuids) -> uuids.remove(uuid));
        teams.get(targetTeam).add(uuid);
    }

    private Team getPlayerTeam(UUID uuid) {
        return teams.entrySet().stream()
            .filter(e -> e.getValue().contains(uuid))
            .findFirst()
            .map(Map.Entry::getKey)
            .orElseGet(() -> {
                teams.get(Team.NONE).add(uuid);
                return Team.NONE;
            });
    }

    private void checkRoundEndConditions() {
        GameMode mode = getGameMode();
        GameMode.Variant variant = getGameModeVariant();

        if (variant == GameMode.Variant.LIVES) {
            if (mode == GameMode.FFA) {
                long playersAlive = playerStats.values().stream()
                    .filter(p -> p.getLives() > 0)
                    .count();

                if (playersAlive <= 1)
                    endRound();
            } else {
                Set<Team> aliveTeams = playerStats.entrySet().stream()
                    .filter(e -> e.getValue().getLives() > 0)
                    .map(Map.Entry::getKey)
                    .map(this::getPlayerTeam)
                    .collect(Collectors.toSet());

                if (aliveTeams.size() <= 1)
                    endRound();
            }
        } else if (variant == GameMode.Variant.KILLS) {
            if (mode == GameMode.FFA) {
                if (playerStats.values().stream().anyMatch(p -> p.getKills() >= getKillTarget()))
                    endRound();
            } else {
                if (getTeamKills().values().stream().anyMatch(k -> k >= getKillTarget()))
                    endRound();
            }
        }
    }

    private Set<UUID> determineWinner() {
        if (getGameMode() == GameMode.FFA) {
            PlayerStats topPlayer = pickFfaWinner();

            if (topPlayer != null) {
                ServerBroadcaster.message(String.format("&6&lWinner: &f%s &7(%s kills)", topPlayer.getUsername(), topPlayer.getKills()));
                printGameScoreboard();
            } else {
                ServerBroadcaster.message("&c&lNobody won lmao");
                ServerBroadcaster.message("&7yall suck");
                return Collections.emptySet();
            }

            return playerStats.entrySet().stream()
                .filter(e -> e.getValue() == topPlayer)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
        } else {
            Team topTeam = pickTeamWinner();

            ServerBroadcaster.message(String.format("&6&lWinning team: %s%s Team", topTeam.color, topTeam.display));
            printTeams();

            return topTeam == Team.NONE ? Collections.emptySet() : new HashSet<>(teams.get(topTeam));
        }
    }

    private void snapshotLoadouts() {
        roundLoadouts.clear();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        boolean kits = getEquipmentMode() == EquipmentMode.KITS;
        String mode = getGameMode().display;

        // online players only: playerStats keeps everyone who joined since the server started
        server.getPlayerList().getPlayers().forEach(player -> {
            UUID uuid = player.getUUID();
            List<StatsDatabase.Selection> selections = new ArrayList<>();
            selections.add(new StatsDatabase.Selection(UsageCategory.GAME_MODE, mode));

            EquipmentManager.PlayerEquipment equipment = EquipmentManager.instance().getEquipment(uuid);
            if (equipment != null) {
                if (kits && equipment.getKit() != null)
                    selections.add(new StatsDatabase.Selection(UsageCategory.KIT, equipment.getKit().getName()));

                equipment.getAll().forEach((type, entry) -> {
                    boolean usedInMode = !kits || type == EquipmentType.MAIN_WEAPON
                        || type == EquipmentType.SECONDARY_WEAPON || type == EquipmentType.KIT_GADGET;
                    if (!usedInMode) return;

                    selections.add(new StatsDatabase.Selection(UsageCategory.of(type), entry.getName()));
                });

                if (!kits) {
                    equipment.getAllPicks().values().forEach(picks -> picks.forEach(pick ->
                        selections.add(new StatsDatabase.Selection(UsageCategory.EQUIPMENT, pick.item.getName()))
                    ));
                }

                equipment.getAttachments().forEach(attachment ->
                    selections.add(new StatsDatabase.Selection(UsageCategory.ATTACHMENT, attachment.getName()))
                );
            }

            roundLoadouts.put(uuid, selections);
        });
    }

    private void recordRound(Set<UUID> winners, int durationSec) {
        UUID mvp = playerStats.entrySet().stream()
            .filter(e -> e.getValue().getKills() > 0)
            .min(Map.Entry.comparingByValue(PlayerStats.RANKING))
            .map(Map.Entry::getKey)
            .orElse(null);

        List<StatsDatabase.RoundResult> results = new ArrayList<>();
        playerStats.forEach((uuid, stats) -> {
            // players who joined mid-round only count if they actually fought
            if (!roundLoadouts.containsKey(uuid) && stats.getKills() + stats.getDeaths() == 0) return;

            results.add(new StatsDatabase.RoundResult(
                uuid, stats.getUsername(), stats.getKills(), stats.getDeaths(), stats.getBestStreak(),
                winners.contains(uuid), uuid.equals(mvp), durationSec,
                roundLoadouts.getOrDefault(uuid, Collections.emptyList())
            ));
        });

        roundLoadouts.clear();
        StatsDatabase.instance().recordRound(results);
    }

    private PlayerStats pickFfaWinner() {
        if (getGameModeVariant() == GameMode.Variant.LIVES) {
            Optional<PlayerStats> survivor = playerStats.values().stream()
                .filter(p -> p.getLives() > 0)
                .min(PlayerStats.RANKING);

            if (survivor.isPresent())
                return survivor.get();
        }

        return playerStats.values().stream().min(PlayerStats.RANKING).orElse(null);
    }

    private Team pickTeamWinner() {
        if (getGameModeVariant() == GameMode.Variant.LIVES) {
            Set<Team> aliveTeams = playerStats.entrySet().stream()
                .filter(e -> e.getValue().getLives() > 0)
                .map(Map.Entry::getKey)
                .map(this::getPlayerTeam)
                .collect(Collectors.toSet());

            if (aliveTeams.size() == 1)
                return aliveTeams.iterator().next();
        }

        return getTeamKills().entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(Team.NONE);
    }

    private Map<Team, Integer> getTeamKills() {
        Map<Team, Integer> teamKills = new EnumMap<>(Team.class);
        playerStats.forEach((uuid, stats) ->
            teamKills.merge(getPlayerTeam(uuid), stats.getKills(), Integer::sum)
        );

        return teamKills;
    }
}
