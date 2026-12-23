package io.github.duckysmacky.guncore.server.commands;

import io.github.duckysmacky.guncore.GuncoreMod;
import io.github.duckysmacky.guncore.common.config.ConfigManager;
import io.github.duckysmacky.guncore.common.config.catalog.LocationCatalogManager;
import io.github.duckysmacky.guncore.common.config.catalog.locations.LocationEntry;
import io.github.duckysmacky.guncore.common.config.catalog.locations.LocationEntry.LocationCoordinates;
import io.github.duckysmacky.guncore.common.config.registry.CatalogManifestEntry;
import io.github.duckysmacky.guncore.common.network.PacketHandler;
import io.github.duckysmacky.guncore.common.network.packets.RefreshMenuPacket;
import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.commands.framework.Args;
import io.github.duckysmacky.guncore.server.commands.framework.CommandNode;
import io.github.duckysmacky.guncore.server.game.GameManager;
import io.github.duckysmacky.guncore.server.kits.KitManager;
import net.minecraft.command.CommandException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.event.ClickEvent;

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
                .arg(Args.string("name").describe("Location name (wrap spaces in \"quotes\")"))
                .optionalArg(Args.blockPos("pos").describe("Coordinates (defaults to your position; ~ works)"))
                .executes(ctx -> {
                    String map = ctx.get("map");
                    String name = ctx.get("name");

                    LocationCatalogManager locationManager = ConfigManager.instance().getLocationCatalogManager();
                    CatalogManifestEntry manifest = locationManager.getManifest(map);
                    if (manifest == null) {
                        if (locationManager.isDisabled(map)) throw new CommandException("Map '" + map + "' is disabled");
                        throw new CommandException("Unknown map '" + map + "'");
                    }
                    if (locationManager.findEntry(manifest.getCatalog(), name).isPresent()) {
                        throw new CommandException("A location named '" + name + "' already exists on map '" + manifest.getCatalog() + "'");
                    }

                    BlockPos pos = ctx.<BlockPos>getOptional("pos").orElse(null);
                    if (pos == null) {
                        if (ctx.isPlayer()) {
                            pos = ctx.getSender().getPosition();
                        } else {
                            throw new CommandException("Coordinates are required when not run by a player: /guncore location add <map> <name> <x> <y> <z>");
                        }
                    }

                    LocationEntry entry = new LocationEntry(
                        true, name, new LocationCoordinates(pos.getX(), pos.getY(), pos.getZ()), Collections.emptyList()
                    );
                    locationManager.appendEntry(manifest.getCatalog(), entry);
                    PacketHandler.instance().sendToAll(new RefreshMenuPacket());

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
                KitManager.instance().load();
                GameManager.applyWorldSettings(ctx.getServer());
                GameManager.instance().syncToClients();
                PacketHandler.instance().sendToAll(new RefreshMenuPacket());
                ctx.reply(TextUtils.translateColorCodes("&aGuncore config reloaded"));
            })
        );

        root.subcommand(CommandNode.literal("getitemnbt")
            .category(CATEGORY)
            .requireOp(true)
            .playerOnly(true)
            .description("Prints the held item's ID, damage, and SNBT for use as nbtData")
            .executes(ctx -> {
                EntityPlayerMP player = ctx.requirePlayer();
                ItemStack stack = player.getHeldItemMainhand();
                if (stack.isEmpty()) throw new CommandException("Not holding an item");

                NBTTagCompound tag = stack.getTagCompound();
                String snbt = tag == null ? "none" : tag.toString();
                Object id = stack.getItem().getRegistryName();
                int damage = stack.getMetadata();
                int count = stack.getCount();

                TextComponentString nbtLine = new TextComponentString("§aNBT: §f" + snbt);
                if (tag != null) {
                    nbtLine.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, snbt));
                }

                ctx.reply(new TextComponentString(
                    String.format("§aItem: §f%s §aDamage: §f%d §aCount: §f%d", id, damage, count)
                ));
                ctx.reply(nbtLine);
                GuncoreMod.LOGGER.info(
                    "[getitemnbt] {}: Item: {} Damage: {} Count: {} NBT: {}",
                    player.getName(), id, damage, count, snbt
                );
            })
        );
    }
}
