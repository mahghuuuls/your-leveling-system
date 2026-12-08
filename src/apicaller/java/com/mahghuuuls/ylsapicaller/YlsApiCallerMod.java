package com.mahghuuuls.ylsapicaller;

import com.mahghuuuls.yourlevelingsystem.api.GrantRequest;
import com.mahghuuuls.yourlevelingsystem.api.GrantResult;
import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mojang.authlib.GameProfile;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Arrays;
import java.util.Locale;

/**
 * Development-only test mod. It calls the Your Leveling System grant API the way another mod would
 * and writes each result to the log. It joins development runs only with
 * {@code -Pyls_api_caller=true} and is never shipped.
 *
 * <p>{@code /ylsapicaller grant <player|-> <amount> [key]} grants on the server thread ({@code -}
 * names no player). {@code /ylsapicaller offthread <player|-> <amount> [key]} makes the same call
 * from another thread, which the API must refuse.
 */
@Mod(modid = "ylsapicaller", name = "YLS API caller (development only)", version = "1.0.0",
        dependencies = "required-after:yourlevelingsystem", acceptableRemoteVersions = "*")
public class YlsApiCallerMod {

    private static final Logger LOGGER = LogManager.getLogger("YLS API caller");

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CallerCommand());
    }

    private static final class CallerCommand extends CommandBase {

        private static final String USAGE = "/ylsapicaller <grant|offthread> <player|-> <amount> [key]";

        @Override
        public String getName() {
            return "ylsapicaller";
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
            if (args.length < 3 || args.length > 4) {
                throw new WrongUsageException(USAGE);
            }
            String player = args[1];
            long amount = parseLong(args[2]);
            String key = args.length == 4 ? args[3] : null;
            GrantRequest request = player.equals("-") ? GrantRequest.unnamed(amount, key)
                    : GrantRequest.forPlayer(find(server, player).getId(), amount, key);
            String call = "player=" + player + " amount=" + amount + " key=" + (key == null ? "none" : key);
            if (args[0].equals("grant")) {
                GrantResult result = YourLevelingSystemApi.grant(request);
                String line = "API caller: grant " + call + " outcome=" + result.outcome() + " shared=" + result.sharedPool()
                        + " destination=" + result.destinationPlayer() + " counted=" + result.counted()
                        + " level=" + result.level() + " xp=" + result.totalXp() + " reason=" + result.refusalReason();
                LOGGER.info(line);
                sender.sendMessage(new TextComponentString(line));
            } else if (args[0].equals("offthread")) {
                Thread thread = new Thread(() -> {
                    try {
                        GrantResult result = YourLevelingSystemApi.grant(request);
                        LOGGER.info("API caller: offthread " + call + " was not refused: outcome=" + result.outcome());
                    } catch (IllegalStateException e) {
                        LOGGER.info("API caller: offthread " + call + " refused: " + e.getMessage());
                    }
                }, "YLS API caller test thread");
                thread.start();
                try {
                    thread.join(5000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            } else {
                throw new WrongUsageException(USAGE);
            }
        }

        private static GameProfile find(MinecraftServer server, String name) throws CommandException {
            EntityPlayerMP online = server.getPlayerList().getPlayerByUsername(name);
            if (online != null) {
                return online.getGameProfile();
            }
            String lowerCase = name.toLowerCase(Locale.ROOT);
            if (Arrays.asList(server.getPlayerProfileCache().getUsernames()).contains(lowerCase)) {
                GameProfile cached = server.getPlayerProfileCache().getGameProfileForUsername(lowerCase);
                if (cached != null) {
                    return cached;
                }
            }
            throw new CommandException("unknown player " + name);
        }
    }
}
