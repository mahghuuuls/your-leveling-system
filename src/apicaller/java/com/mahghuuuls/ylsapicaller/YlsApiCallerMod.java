package com.mahghuuuls.ylsapicaller;

import com.mahghuuuls.yourlevelingsystem.api.GrantRequest;
import com.mahghuuuls.yourlevelingsystem.api.GrantResult;
import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import com.mahghuuuls.yourlevelingsystem.api.weapon.WeaponScalingEvent;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Development-only test mod. It calls the Your Leveling System grant API the way another mod would
 * and writes each result to the log. It joins development runs only with
 * {@code -Pyls_api_caller=true} and is never shipped.
 *
 * <p>{@code /ylsapicaller grant <player|-> <amount> [key]} grants on the server thread; the player
 * is an online player's name or a UUID, and {@code -} names no player. {@code /ylsapicaller offthread <player|-> <amount> [key]} makes the same call
 * from another thread, which the API must refuse.
 *
 * <p>It also registers {@code ylsapicaller:spell_cooldown}, a test stat where lower is better: a
 * cooldown of 100 seconds plus this mod's contribution, so a negative mapping lowers a cost.
 *
 * <p>Its weapon scaling listener runs on both sides: a stack with the NBT tag
 * {@code ylsTestScaling:1b} gets 0.5 more Strength weight, and a stack with
 * {@code ylsTestScalingThrow:1b} makes the listener throw.
 */
@Mod(modid = "ylsapicaller", name = "YLS API caller (development only)", version = "1.0.0",
        dependencies = "required-after:yourlevelingsystem", acceptableRemoteVersions = "*")
public class YlsApiCallerMod {

    private static final Logger LOGGER = LogManager.getLogger("YLS API caller");

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        YourLevelingSystemApi.registerStat(new CooldownStat());
        MinecraftForge.EVENT_BUS.register(new ScalingListener());
    }

    /** The test weapon scaling listener; see the class comment. */
    public static final class ScalingListener {

        @SubscribeEvent
        public void onWeaponScaling(WeaponScalingEvent event) {
            NBTTagCompound tag = event.getStack().getTagCompound();
            if (tag == null) {
                return;
            }
            if (tag.getBoolean("ylsTestScalingThrow")) {
                throw new IllegalStateException("test listener failure (ylsTestScalingThrow)");
            }
            if (tag.getBoolean("ylsTestScaling")) {
                event.weights().merge("strength", 0.5, Double::sum);
            }
        }
    }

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
                    : GrantRequest.forPlayer(find(server, player), amount, key);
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

        /** An online player's name, or any UUID, so the API's own checks decide about offline players. */
        private static UUID find(MinecraftServer server, String target) throws CommandException {
            EntityPlayerMP online = server.getPlayerList().getPlayerByUsername(target);
            if (online != null) {
                return online.getUniqueID();
            }
            try {
                return UUID.fromString(target);
            } catch (IllegalArgumentException e) {
                throw new CommandException("not an online player or a UUID: " + target);
            }
        }
    }

    /** A cost another mod might own: lower is better. It only remembers and logs its totals. */
    private static final class CooldownStat implements Stat {

        private static final double BASE_SECONDS = 100;
        private final Map<UUID, Double> totals = new HashMap<UUID, Double>();

        @Override
        public String id() {
            return "ylsapicaller:spell_cooldown";
        }

        @Override
        public String displayName() {
            return "Test Spell Cooldown";
        }

        @Override
        public StatKind kind() {
            return StatKind.SPENDABLE;
        }

        @Override
        public void apply(EntityPlayerMP player, double total) {
            totals.put(player.getUniqueID(), total);
            LOGGER.info("API caller: cooldown stat player=" + player.getName() + " seconds=" + (BASE_SECONDS + total));
        }

        @Override
        public StatPreview preview(EntityPlayerMP player, PreviewTotals previewTotals) {
            return StatPreview.of(PreviewMode.EXACT_TOTAL, BASE_SECONDS + previewTotals.currentTotal(),
                    BASE_SECONDS + previewTotals.proposedTotal()).withValueName("Cooldown seconds");
        }

        @Override
        public boolean higherIsBetter() {
            return false;
        }
    }
}
