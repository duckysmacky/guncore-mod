package io.github.duckysmacky.guncore.server.commands;

import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.commands.framework.Args;
import io.github.duckysmacky.guncore.server.commands.framework.CommandFailureException;
import io.github.duckysmacky.guncore.server.commands.framework.CommandNode;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.kits.KitGiver;
import io.github.duckysmacky.guncore.server.kits.KitManager;
import io.github.duckysmacky.guncore.server.kits.data.Kit;
import net.minecraft.server.level.ServerPlayer;

final class KitSubcommands {
    private KitSubcommands() {}

    static void register(CommandNode root) {
        root.subcommand(CommandNode.literal("kits")
            .category("Admin")
            .requireOp(true)
            .description("Manage server kits saved in kits.json")
            .subcommand(CommandNode.literal("save")
                .playerOnly(true)
                .description("Saves your inventory as a kit, replacing any kit with the same id")
                .detail("Captures main inventory, armor, and offhand. Empty slots are skipped.")
                .arg(Args.string("id", () -> KitManager.instance().getIds()).describe("Kit ID to create or overwrite"))
                .executes(ctx -> {
                    KitManager kits = KitManager.instance();
                    String id = ctx.get("id");
                    ServerPlayer player = ctx.requirePlayer();

                    boolean exists = kits.find(id).isPresent();
                    kits.put(KitGiver.capture(id, player));
                    ctx.reply(TextUtils.translateColorCodes(String.format(
                        "&a%s kit '%s' from your inventory", exists ? "Updated" : "Created", id
                    )));
                })
            )
            .subcommand(CommandNode.literal("list")
                .description("Lists all defined kit IDs")
                .executes(ctx -> {
                    KitManager kits = KitManager.instance();
                    if (kits.getIds().isEmpty()) {
                        ctx.reply(TextUtils.translateColorCodes("&7No kits defined"));
                    } else {
                        ctx.reply(TextUtils.translateColorCodes(String.format(
                            "&aKits (%d): &f%s", kits.getIds().size(), String.join("&7, &f", kits.getIds())
                        )));
                    }
                })
            )
            .subcommand(CommandNode.literal("give")
                .description("Gives a kit to you or another player")
                .arg(Args.string("id", () -> KitManager.instance().getIds()).describe("Kit ID to give"))
                .optionalArg(Args.onlinePlayer("player").describe("Target player (defaults to yourself)"))
                .executes(ctx -> {
                    String id = ctx.get("id");
                    Kit kit = KitManager.instance().find(id)
                        .orElseThrow(() -> new CommandFailureException("Unknown kit '" + id + "'"));

                    ServerPlayer player = ctx.<ServerPlayer>getOptional("player").orElse(null);
                    if (player == null) {
                        player = ctx.requirePlayer();
                    }

                    KitGiver.give(player, kit);
                    EquipmentController.syncInventory(player);
                    ctx.reply(TextUtils.translateColorCodes(String.format(
                        "&aGave kit '%s' to %s", id, player.getScoreboardName()
                    )));
                })
            )
            .subcommand(CommandNode.literal("delete")
                .description("Deletes a kit from kits.json")
                .arg(Args.string("id", () -> KitManager.instance().getIds()).describe("Kit ID to delete"))
                .executes(ctx -> {
                    String id = ctx.get("id");
                    if (!KitManager.instance().delete(id)) {
                        throw new CommandFailureException("Unknown kit '" + id + "'");
                    }
                    ctx.reply(TextUtils.translateColorCodes(String.format("&aDeleted kit '%s'", id)));
                })
            )
        );
    }
}
