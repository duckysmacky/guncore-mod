package io.github.duckysmacky.guncore.server.commands;

import io.github.duckysmacky.guncore.common.util.TextUtils;
import io.github.duckysmacky.guncore.server.game.EquipmentController;
import io.github.duckysmacky.guncore.server.kits.KitGiver;
import io.github.duckysmacky.guncore.server.kits.KitManager;
import io.github.duckysmacky.guncore.server.kits.data.Kit;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;

import java.util.Collections;
import java.util.List;

/** {@code /guncore kits <save|list|give|delete>} */
final class KitsSubcommand {
    static final String USAGE = "/guncore kits <save <id>|list|give <id> [player]|delete <id>>";
    private static final String[] ACTIONS = {"save", "list", "give", "delete"};

    private KitsSubcommand() {}

    /** {@code args}: kits <action> ... */
    static void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length < 2) throw new CommandException(USAGE);

        KitManager kits = KitManager.instance();
        String action = args[1].toLowerCase();

        if (action.equals("list")) {
            if (kits.getIds().isEmpty()) {
                send(sender, "&7No kits defined");
            } else {
                send(sender, String.format("&aKits (%d): &f%s", kits.getIds().size(), String.join("&7, &f", kits.getIds())));
            }
            return;
        }

        if (args.length < 3) throw new CommandException(USAGE);
        String id = args[2];

        switch (action) {
            case "save": {
                EntityPlayerMP player = CommandBase.getCommandSenderAsPlayer(sender);
                boolean exists = kits.find(id).isPresent();
                kits.put(KitGiver.capture(id, player));
                send(sender, String.format("&a%s kit '%s' from your inventory", exists ? "Updated" : "Created", id));
                break;
            }
            case "give": {
                Kit kit = kits.find(id).orElseThrow(() -> new CommandException("Unknown kit '" + id + "'"));
                EntityPlayerMP player = args.length > 3
                    ? CommandBase.getPlayer(server, sender, args[3])
                    : CommandBase.getCommandSenderAsPlayer(sender);

                KitGiver.give(player, kit);
                EquipmentController.syncInventory(player);
                send(sender, String.format("&aGave kit '%s' to %s", id, player.getName()));
                break;
            }
            case "delete":
                if (!kits.delete(id)) throw new CommandException("Unknown kit '" + id + "'");
                send(sender, String.format("&aDeleted kit '%s'", id));
                break;
            default:
                throw new CommandException(USAGE);
        }
    }

    /** {@code args}: kits <action> ... */
    static List<String> getTabCompletions(MinecraftServer server, String[] args) {
        if (args.length == 2) return CommandBase.getListOfStringsMatchingLastWord(args, ACTIONS);

        String action = args[1].toLowerCase();
        if (args.length == 3 && !action.equals("list"))
            return CommandBase.getListOfStringsMatchingLastWord(args, KitManager.instance().getIds());
        if (args.length == 4 && action.equals("give"))
            return CommandBase.getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames());

        return Collections.emptyList();
    }

    private static void send(ICommandSender sender, String message) {
        sender.sendMessage(new TextComponentString(TextUtils.translateColorCodes(message)));
    }
}
