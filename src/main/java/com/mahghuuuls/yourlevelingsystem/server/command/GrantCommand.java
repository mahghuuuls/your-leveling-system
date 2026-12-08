package com.mahghuuuls.yourlevelingsystem.server.command;

import com.mahghuuuls.yourlevelingsystem.api.GrantRequest;
import com.mahghuuuls.yourlevelingsystem.api.GrantResult;
import com.mahghuuuls.yourlevelingsystem.server.data.PlayerRecord;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.progression.GrantService;
import com.mahghuuuls.yourlevelingsystem.server.progression.GrantSource;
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
import java.util.UUID;

/**
 * {@code /yls grant <amount> [player] [key=<grant key>]}: parses the arguments, finds the named
 * player, asks {@link GrantService} and reports the result. Every grant rule lives in the service;
 * the command only turns a name into a UUID.
 */
final class GrantCommand extends CommandBase {

    static final String USAGE = "/yls grant <amount> [player] [key=<grant key>]";
    private static final String KEY_PREFIX = "key=";

    private final GrantService grants;
    private final YlsSavedData data;

    GrantCommand(GrantService grants, YlsSavedData data) {
        this.grants = grants;
        this.data = data;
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
        Arguments parsed = Arguments.parse(args);
        GameProfile player = parsed.player == null ? null : findPlayer(server, sender, parsed.player);
        GrantRequest request = player == null ? GrantRequest.unnamed(parsed.amount, parsed.key)
                : GrantRequest.forPlayer(player.getId(), parsed.amount, parsed.key);
        GrantResult result = grants.grant(request, GrantSource.COMMAND);
        if (result.outcome() == GrantResult.Outcome.REFUSED) {
            throw new CommandException(result.refusalReason());
        }
        String destination = result.sharedPool() ? "the shared pool" : "player " + player.getName();
        String state = " " + capitalize(destination) + ": level " + result.level() + ", " + result.totalXp() + " XP.";
        if (result.outcome() == GrantResult.Outcome.COUNTED) {
            String keyText = parsed.key == null ? "" : " (grant key " + result.request().key() + ")";
            sender.sendMessage(new TextComponentString(
                    "Granted " + result.counted() + " XP to " + destination + keyText + "." + state));
        } else {
            sender.sendMessage(new TextComponentString("Ignored: grant key " + result.request().key()
                    + " was already used for " + destination + "." + state));
        }
    }

    /** The command's arguments: {@code <amount> [player] [key=<grant key>]}, the key always last. */
    static final class Arguments {

        final long amount;
        /** A name, a selector or a UUID; null when no player is named. */
        final String player;
        /** The raw grant key, or null. */
        final String key;

        private Arguments(long amount, String player, String key) {
            this.amount = amount;
            this.player = player;
            this.key = key;
        }

        static Arguments parse(String[] args) throws CommandException {
            if (args.length < 1 || args.length > 3) {
                throw new WrongUsageException(USAGE);
            }
            long amount = parseLong(args[0]);
            String player = null;
            String key = null;
            for (int i = 1; i < args.length; i++) {
                if (args[i].startsWith(KEY_PREFIX)) {
                    if (i != args.length - 1 || args[i].length() == KEY_PREFIX.length()) {
                        throw new WrongUsageException(USAGE);
                    }
                    key = args[i].substring(KEY_PREFIX.length());
                } else if (i == 1) {
                    player = args[i];
                } else {
                    throw new WrongUsageException(USAGE);
                }
            }
            return new Arguments(amount, player, key);
        }
    }

    /** The player argument may be a selector, which the command handler expands for several players. */
    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 1;
    }

    /**
     * A selector such as {@code @p}, an online player's name, a UUID (a selector that matched
     * several entities arrives as one UUID per entity), or the name of an offline player who has
     * joined this world. A UUID of a loaded entity that is not a player, such as one an {@code @e}
     * selector matched, is refused; any other UUID goes to the grant rules as given, the same as
     * through the Java API.
     * An offline name is matched against this mod's player records by the name the server's user
     * cache holds for each record's UUID; nothing is looked up on the network, so a name that
     * matches no record, or more than one, is refused instead of guessed.
     */
    private GameProfile findPlayer(MinecraftServer server, ICommandSender sender, String target) throws CommandException {
        if (target.startsWith("@")) {
            return getPlayer(server, sender, target).getGameProfile();
        }
        EntityPlayerMP online = server.getPlayerList().getPlayerByUsername(target);
        if (online != null) {
            return online.getGameProfile();
        }
        UUID uuid = parseUuid(target);
        if (uuid != null) {
            online = server.getPlayerList().getPlayerByUUID(uuid);
            if (online != null) {
                return online.getGameProfile();
            }
            if (server.getEntityFromUuid(uuid) != null) {
                throw new CommandException("Not a player: " + target + " is another kind of entity.");
            }
            GameProfile cached = server.getPlayerProfileCache().getProfileByUUID(uuid);
            return cached != null ? cached : new GameProfile(uuid, target);
        }
        GameProfile found = null;
        for (PlayerRecord record : data.players()) {
            GameProfile cached = server.getPlayerProfileCache().getProfileByUUID(record.uuid());
            if (cached != null && target.equalsIgnoreCase(cached.getName())) {
                if (found != null) {
                    throw new CommandException("More than one player who joined this world was called " + target
                            + "; name the player by UUID.");
                }
                found = cached;
            }
        }
        if (found == null) {
            throw new CommandException("Unknown player " + target
                    + ": no player who joined this world is known by that name; an offline player can also be named by UUID.");
        }
        return found;
    }

    /** The UUID {@code text} spells, or null; player names never contain a hyphen. */
    private static UUID parseUuid(String text) {
        if (text.indexOf('-') < 0) {
            return null;
        }
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            return null;
        }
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
