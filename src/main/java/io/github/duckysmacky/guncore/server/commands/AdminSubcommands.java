package io.github.duckysmacky.guncore.server.commands;

import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.LocationCatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.entries.LocationEntry;
import io.github.duckysmacky.guncore.common.config.catalog.entries.LocationEntry.LocationCoordinates;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.commands.framework.Args;
import io.github.duckysmacky.guncore.server.commands.framework.CommandFailureException;
import io.github.duckysmacky.guncore.server.commands.framework.CommandNode;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.menu.MenuManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Collections;

final class AdminSubcommands {
    private static final String CATEGORY = "Admin";

    private AdminSubcommands() {}

    static void register(CommandNode root) {
        root.subcommand(CommandNode.literal("location")
            .category(CATEGORY)
            .requireOp(true)
            .description("Manage catalog locations under catalog/locations/")
            .subcommand(CommandNode.literal("add")
                .description("Adds a catalog location and refreshes menus")
                .detail("Rewrites that map's JSON file on save, dropping unknown keys.")
                .arg(Args.string("map", () -> ConfigManager.instance().getLocationCatalogManager().getCatalogIds())
                    .describe("Map catalog ID from catalog/locations.json"))
                .arg(Args.quotedString("name").describe("Location name (wrap spaces in \"quotes\")"))
                .optionalArg(Args.blockPos("pos").describe("Coordinates (defaults to your position; ~ works)"))
                .executes(ctx -> {
                    String map = ctx.get("map");
                    String name = ctx.get("name");

                    LocationCatalogManager locationManager = ConfigManager.instance().getLocationCatalogManager();
                    CatalogManifestEntry manifest = locationManager.getManifest(map);
                    if (manifest == null) {
                        if (locationManager.isDisabled(map)) throw new CommandFailureException("Map '" + map + "' is disabled");
                        throw new CommandFailureException("Unknown map '" + map + "'");
                    }

                    boolean duplicate = locationManager.getCatalog(manifest.getCatalog()).stream()
                        .anyMatch(loc -> loc.getName().equalsIgnoreCase(name));
                    if (duplicate) {
                        throw new CommandFailureException("A location named '" + name + "' already exists on map '" + manifest.getCatalog() + "'");
                    }

                    BlockPos pos = ctx.<BlockPos>getOptional("pos").orElse(null);
                    if (pos == null) {
                        if (ctx.isPlayer()) {
                            pos = ctx.requirePlayer().blockPosition();
                        } else {
                            throw new CommandFailureException("Coordinates are required when not run by a player: /guncore location add <map> <name> <x> <y> <z>");
                        }
                    }

                    LocationEntry entry = new LocationEntry(
                        true, name, new LocationCoordinates(pos.getX(), pos.getY(), pos.getZ()), Collections.emptyList()
                    );
                    locationManager.appendEntry(manifest.getCatalog(), entry);
                    MenuManager.instance().refreshMenu();

                    ctx.reply(TextUtils.translateColorCodes(String.format(
                        "&aAdded location '%s' on map '%s' at (%d, %d, %d)",
                        name, manifest.getCatalog(), pos.getX(), pos.getY(), pos.getZ()
                    )));
                })
            )
        );

        root.subcommand(CommandNode.literal("config_reload")
            .category(CATEGORY)
            .requireOp(true)
            .description("Reloads configs and kits from disk and refreshes every player's menu")
            .executes(ctx -> {
                ConfigManager.instance().load();
                GameManager.applyWorldSettings(ctx.getServer());
                MenuManager.instance().refreshMenu();
                ctx.reply(TextUtils.translateColorCodes("&aGuncore config reloaded"));
            })
        );

        root.subcommand(CommandNode.literal("getitemnbt")
            .category(CATEGORY)
            .requireOp(true)
            .playerOnly(true)
            .description("Prints the held item's ID and SNBT for use as nbtData")
            .executes(ctx -> {
                ServerPlayer player = ctx.requirePlayer();
                ItemStack stack = player.getMainHandItem();
                if (stack.isEmpty()) throw new CommandFailureException("Not holding an item");

                CompoundTag tag = stack.getTag();
                String snbt = tag == null ? "none" : tag.toString();
                ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
                int count = stack.getCount();

                MutableComponent nbtLine = Component.literal(TextUtils.translateColorCodes("&aNBT: &f" + snbt));
                if (tag != null) {
                    nbtLine.withStyle(style -> style
                        .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, snbt))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to copy NBT")))
                    );
                }

                ctx.reply(Component.literal(TextUtils.translateColorCodes(
                    String.format("&aItem: &f%s &aCount: &f%d", id, count)
                )));
                ctx.reply(nbtLine);
                GuncoreMod.LOGGER.info(
                    "[getitemnbt] {}: Item: {} Count: {} NBT: {}",
                    player.getScoreboardName(), id, count, snbt
                );
            })
        );
    }
}
