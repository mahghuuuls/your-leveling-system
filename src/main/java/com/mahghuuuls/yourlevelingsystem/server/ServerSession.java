package com.mahghuuuls.yourlevelingsystem.server;

import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.server.build.BuildService;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import com.mahghuuuls.yourlevelingsystem.server.progression.GrantService;
import com.mahghuuuls.yourlevelingsystem.server.progression.PlayerStateSync;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.Logger;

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

    private ServerSession(YlsSavedData data, DebugLog debug, PlayerStateSync sync, GrantService grants, BuildService builds) {
        this.data = data;
        this.debug = debug;
        this.sync = sync;
        this.grants = grants;
        this.builds = builds;
    }

    /** Call at server start, after the worlds are loaded. */
    public static ServerSession start(MinecraftServer server, RuleSet rules, Logger logger) {
        YlsSavedData data = YlsSavedData.get(server);
        DebugLog debug = new DebugLog(rules.debugViewEnabled(), logger::info);
        PlayerStateSync sync = new PlayerStateSync(server, rules, data, debug);
        GrantService grants = new GrantService(rules, data, debug, sync::afterGrant);
        BuildService builds = new BuildService(rules, data, debug, sync::afterBuildApplied);

        ProgressionRules progression = rules.progression();
        logger.info("Rules loaded: max level {} ({} total XP), shared progression {}, debug view {}",
                progression.maxLevel(), progression.totalXpToReach(progression.maxLevel()),
                rules.sharedProgression() ? "on" : "off", rules.debugViewEnabled() ? "on" : "off");
        logger.info("Attributes loaded: {}", rules.attributes().size());
        logger.info("Weapon rules loaded: {}", rules.weapons().index().size());

        ServerSession session = new ServerSession(data, debug, sync, grants, builds);
        MinecraftForge.EVENT_BUS.register(session);
        return session;
    }

    public void stop() {
        MinecraftForge.EVENT_BUS.unregister(this);
    }

    public BuildService builds() {
        return builds;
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
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            sync.sendTo((EntityPlayerMP) event.player);
        }
    }
}
