package com.mahghuuuls.yourlevelingsystem.server.command;

import com.mahghuuuls.yourlevelingsystem.api.GrantRequest;
import com.mahghuuuls.yourlevelingsystem.api.GrantResult;
import com.mahghuuuls.yourlevelingsystem.server.progression.GrantService;
import com.mojang.authlib.GameProfile;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * {@code /yls grant <amount> [player] [key=<grant key>]}: parses the arguments, finds the named
 * player, asks {@link GrantService} and reports the result. Every grant rule lives in the service.
 */
final class GrantCommand extends CommandBase {

    static final String USAGE = "/yls grant <amount> [player] [key=<grant key>]";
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
        if (args.length < 1 || args.length > 3) {
            throw new WrongUsageException(getUsage(sender));
        }
        long amount = parseLong(args[0]);
        String playerName = null;
        String key = null;
        for (int i = 1; i < args.length; i++) {
            if (args[i].startsWith(KEY_PREFIX)) {
                if (key != null || i != args.length - 1 || args[i].length() == KEY_PREFIX.length()) {
                    throw new WrongUsageException(getUsage(sender));
                }
                key = args[i].substring(KEY_PREFIX.length());
            } else if (i == 1) {
                playerName = args[i];
            } else {
                throw new WrongUsageException(getUsage(sender));
            }
        }

        GameProfile player = playerName == null ? null : findPlayer(server, playerName);
        GrantRequest request = player == null ? GrantRequest.unnamed(amount, key)
                : GrantRequest.forPlayer(player.getId(), amount, key);
        GrantResult result = grants.grant(request);
        if (result.outcome() == GrantResult.Outcome.REFUSED) {
            throw new CommandException(result.refusalReason());
        }
        String destination = result.sharedPool() ? "the shared pool" : "player " + player.getName();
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

    /**
     * An online player, or a player the server has seen before (its user cache), so offline
     * players can receive grants. A name the server has never seen is refused instead of looked up.
     */
    private static GameProfile findPlayer(MinecraftServer server, String name) throws CommandException {
        EntityPlayerMP online = server.getPlayerList().getPlayerByUsername(name);
        if (online != null) {
            return online.getGameProfile();
        }
        String lowerCase = name.toLowerCase(Locale.ROOT);
        if (Arrays.asList(server.getPlayerProfileCache().getUsernames()).contains(lowerCase)) {
            GameProfile cached = server.getPlayerProfileCache().getGameProfileForUsername(lowerCase);
            if (cached != null && cached.getId() != null) {
                return cached;
            }
        }
        throw new CommandException("Unknown player " + name + ": the server has never seen a player with that name.");
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos targetPos) {
        if (args.length == 2) {
            List<String> options = new ArrayList<String>(Arrays.asList(server.getOnlinePlayerNames()));
            options.add(KEY_PREFIX);
            return getListOfStringsMatchingLastWord(args, options);
        }
        if (args.length == 3 && !args[1].startsWith(KEY_PREFIX)) {
            return getListOfStringsMatchingLastWord(args, KEY_PREFIX);
        }
        return Collections.emptyList();
    }

    private static String capitalize(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
