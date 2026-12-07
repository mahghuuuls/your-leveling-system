package com.mahghuuuls.yourlevelingsystem.server.command;

import com.mahghuuuls.yourlevelingsystem.server.progression.GrantRequest;
import com.mahghuuuls.yourlevelingsystem.server.progression.GrantResult;
import com.mahghuuuls.yourlevelingsystem.server.progression.GrantService;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;

/**
 * {@code /yls grant <amount> [key=<grant key>]}: parses the arguments, asks {@link GrantService}
 * and reports the result. Every grant rule lives in the service.
 */
final class GrantCommand extends CommandBase {

    static final String USAGE = "/yls grant <amount> [key=<grant key>]";
    private static final String KEY_PREFIX = "key=";

    private final GrantService grants;

    GrantCommand(GrantService grants) {
        this.grants = grants;
    }

    @Override
    public String getName() {
        return "grant";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return USAGE;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length < 1 || args.length > 2) {
            throw new WrongUsageException(getUsage(sender));
        }
        long amount = parseLong(args[0]);
        String key = null;
        if (args.length == 2) {
            if (!args[1].startsWith(KEY_PREFIX) || args[1].length() == KEY_PREFIX.length()) {
                throw new WrongUsageException(getUsage(sender));
            }
            key = args[1].substring(KEY_PREFIX.length());
        }

        GrantResult result = grants.grant(GrantRequest.unnamed(amount, key));
        if (result.outcome() == GrantResult.Outcome.REFUSED) {
            throw new CommandException(result.refusalReason());
        }
        String destination = result.sharedPool() ? "the shared pool" : "player " + result.destinationPlayer();
        String state = " " + capitalize(destination) + ": level " + result.level() + ", " + result.totalXp() + " XP.";
        if (result.outcome() == GrantResult.Outcome.COUNTED) {
            String keyText = key == null ? "" : " (grant key " + result.request().key() + ")";
            sender.sendMessage(new TextComponentString(
                    "Granted " + result.counted() + " XP to " + destination + keyText + "." + state));
        } else {
            sender.sendMessage(new TextComponentString("Ignored: grant key " + result.request().key()
                    + " was already used for " + destination + "." + state));
        }
    }

    private static String capitalize(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
