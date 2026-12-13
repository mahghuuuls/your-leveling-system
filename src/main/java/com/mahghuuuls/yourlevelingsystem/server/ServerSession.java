package com.mahghuuuls.yourlevelingsystem.server;

import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.core.stat.StatMapping;
import com.mahghuuuls.yourlevelingsystem.network.RulesSyncMessage;
import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import com.mahghuuuls.yourlevelingsystem.server.build.BuildService;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import com.mahghuuuls.yourlevelingsystem.server.progression.GrantService;
import com.mahghuuuls.yourlevelingsystem.server.progression.PlayerStateSync;
import com.mahghuuuls.yourlevelingsystem.server.progression.VanillaXpMirror;
import com.mahghuuuls.yourlevelingsystem.server.stat.ContributionService;
import com.mahghuuuls.yourlevelingsystem.server.stat.HealthCarry;
import com.mahghuuuls.yourlevelingsystem.server.stat.PreviewService;
import com.mahghuuuls.yourlevelingsystem.server.stat.StatRegistry;
import com.mojang.authlib.GameProfile;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.UUID;

/**
 * The server-side services of one running server, from server start to server stop. It builds
 * them in order and owns their per-server event handlers, which it registers at start and removes
 * at stop.
 */
public final class ServerSession {

    private final YlsSavedData data;
    private final DebugLog debug;
    private final PlayerStateSync sync;
    private final GrantService grants;
    private final BuildService builds;
    private final ContributionService contributions;
    private final PreviewService previews;
    private final RulesSyncMessage rulesSync;
    /** Null when the vanilla XP mirror is off, so it costs nothing. */
    private final VanillaXpMirror mirror;

    private ServerSession(YlsSavedData data, DebugLog debug, PlayerStateSync sync, GrantService grants, BuildService builds,
            ContributionService contributions, PreviewService previews, VanillaXpMirror mirror,
            RulesSyncMessage rulesSync) {
        this.data = data;
        this.previews = previews;
        this.rulesSync = rulesSync;
        this.mirror = mirror;
        this.contributions = contributions;
        this.debug = debug;
        this.sync = sync;
        this.grants = grants;
        this.builds = builds;
    }

    /** Call at server start, after the worlds are loaded. */
    public static ServerSession start(MinecraftServer server, RuleSet rules, StatRegistry stats, Logger logger) {
        YlsSavedData data = YlsSavedData.get(server);
        DebugLog debug = new DebugLog(rules.debugViewEnabled(), logger::info);
        PlayerStateSync sync = new PlayerStateSync(server, rules, data, debug);
        GrantService grants = new GrantService(rules, data, debug, sync::afterGrant);
        List<StatMapping> mappings = stats.activeMappings(rules.mappings(), logger::warn);
        ContributionService contributions = new ContributionService(data, mappings, stats.spendable(), debug, logger::warn);
        PreviewService previews = new PreviewService(mappings, stats.spendable(), contributions::disabled, debug, logger::warn);
        BuildService builds = new BuildService(rules, data, debug, uuid -> {
            EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(uuid);
            if (player != null) {
                contributions.refresh(player, "build");
            }
            sync.afterBuildApplied(uuid);
        });

        ProgressionRules progression = rules.progression();
        logger.info("Rules loaded: max level {} ({} total XP), shared progression {}, debug view {}, vanilla XP mirror {}",
                progression.maxLevel(), progression.totalXpToReach(progression.maxLevel()),
                rules.sharedProgression() ? "on" : "off", rules.debugViewEnabled() ? "on" : "off",
                rules.vanillaXpMirrorEnabled() ? "on (rate " + rules.vanillaXpMirrorRate() + ")" : "off");
        if (rules.exampleConfigEnabled()) {
            logger.info("Example config on: the built-in example attributes, XP curve and weapon rules are in use in place of the pack's; turn debug.example_config_enabled off for a real pack.");
        }
        logger.info("Attributes loaded: {}", rules.attributes().size());
        logger.info("Weapon rules loaded: {}", rules.weapons().index().size());
        logger.info("Stats registered: {} ({} spendable); stat mappings active: {} of {}", stats.all().size(),
                stats.spendable().size(), mappings.size(), rules.mappings().size());

        int reconciled = builds.reconcileAll(uuid -> {
            GameProfile profile = server.getPlayerProfileCache().getProfileByUUID(uuid);
            return profile == null ? null : profile.getName();
        }, logger::warn);
        if (reconciled > 0) {
            logger.warn("Builds changed by the current config: {}", reconciled);
        }

        VanillaXpMirror mirror = rules.vanillaXpMirrorEnabled() ? new VanillaXpMirror(grants, rules.vanillaXpMirrorRate(), debug) : null;
        ServerSession session = new ServerSession(data, debug, sync, grants, builds, contributions, previews, mirror,
                new RulesSyncMessage(rules));
        MinecraftForge.EVENT_BUS.register(session);
        if (mirror != null) {
            MinecraftForge.EVENT_BUS.register(mirror);
        }
        return session;
    }

    public void stop() {
        MinecraftForge.EVENT_BUS.unregister(this);
        if (mirror != null) {
            MinecraftForge.EVENT_BUS.unregister(mirror);
        }
    }

    public BuildService builds() {
        return builds;
    }

    public PreviewService previews() {
        return previews;
    }

    public GrantService grants() {
        return grants;
    }

    public YlsSavedData data() {
        return data;
    }

    public DebugLog debug() {
        return debug;
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            data.advanceClock();
            sync.afterRespecPhaseChanges(data.serverClock());
        }
    }

    /**
     * Records the join first: individual-mode grants may name only players who joined. Highest
     * priority: providers that build a player's state in their own login handler, such as
     * JASS filling the stamina pool to the maximum, read this mod's contribution already set.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            data.recordJoin(event.player.getUniqueID());
            if (builds.takeResetNotice(event.player.getUniqueID())) {
                TextComponentTranslation notice = new TextComponentTranslation("chat.yourlevelingsystem.build_reset");
                notice.getStyle().setColor(TextFormatting.YELLOW);
                event.player.sendMessage(notice);
            }
            contributions.refresh((EntityPlayerMP) event.player, "login");
            HealthCarry.afterRefresh(event.player, false);
            // The rules first, so the client can show the weapon lines as soon as the state arrives.
            YlsNetwork.CHANNEL.sendTo(rulesSync, (EntityPlayerMP) event.player);
            debug.log("rules sync sent player=%s weaponRules=%d attributes=%d shortNames=%d gradeLimits=%s penalty=%s", event.player.getName(),
                    rulesSync.weapons().index().size(), rulesSync.attributeNames().size(), rulesSync.attributeShortNames().size(),
                    rulesSync.weapons().gradeLimits(), rulesSync.weapons().requirementPenalty());
            sync.sendTo((EntityPlayerMP) event.player);
        }
    }

    /** Death and the return from the End make a new player entity, which has none of the contributions. */
    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            contributions.refresh((EntityPlayerMP) event.player, event.isEndConquered() ? "end-return" : "respawn");
            HealthCarry.afterRefresh(event.player, !event.isEndConquered());
        }
    }

    /** The return from the End copies the health before the contributions are back; a death keeps nothing. */
    @SubscribeEvent
    public void onPlayerClone(net.minecraftforge.event.entity.player.PlayerEvent.Clone event) {
        if (!event.isWasDeath() && !event.getEntityPlayer().world.isRemote) {
            HealthCarry.remember(event.getEntityPlayer(), event.getOriginal().getHealth());
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            contributions.refresh((EntityPlayerMP) event.player, "dimension");
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID player = event.player.getUniqueID();
        // Logout runs before the player is saved, so the health is saved with it.
        HealthCarry.remember(event.player, event.player.getHealth());
        contributions.forget(player);
    }
}
