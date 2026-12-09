package com.mahghuuuls.yourlevelingsystem.server.progression;

import com.mahghuuuls.yourlevelingsystem.api.GrantResult;
import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.progression.LevelProgress;
import com.mahghuuuls.yourlevelingsystem.core.respec.RespecState;
import com.mahghuuuls.yourlevelingsystem.server.data.PlayerRecord;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import java.util.UUID;

/** Sends each player the level, XP and budget of the pool they see, and their applied build. */
public final class PlayerStateSync {

    private final MinecraftServer server;
    private final RuleSet rules;
    private final YlsSavedData data;
    private final DebugLog debug;

    public PlayerStateSync(MinecraftServer server, RuleSet rules, YlsSavedData data, DebugLog debug) {
        this.server = server;
        this.rules = rules;
        this.data = data;
        this.debug = debug;
    }

    public void sendTo(EntityPlayerMP player) {
        long xp = data.livePool(rules.sharedProgression(), player.getUniqueID()).xp();
        LevelProgress progress = rules.progression().progress(xp);
        PlayerRecord record = data.player(player.getUniqueID());
        Allocation applied = record.applied();
        RespecState respec = record.respec();
        long now = data.serverClock();
        PlayerStateMessage message = new PlayerStateMessage(progress, applied, record.presets(), record.favorites(), respec.trialTicksLeft(now),
                respec.cooldownTicksLeft(now));
        YlsNetwork.CHANNEL.sendTo(message, player);
        debug.log("player state sent player=%s level=%d xp=%d budget=%d unspent=%d applied=%s atCap=%s xpIntoLevel=%d xpForNextLevel=%d presets=%d favorites=%s trialLeft=%d cooldownLeft=%d",
                player.getName(), progress.level(), progress.totalXp(), progress.budget(), message.unspent(), applied,
                progress.atCap(), progress.xpIntoLevel(), progress.xpForNextLevel(), record.presets().size(), record.favorites(),
                message.trialTicksLeft(), message.cooldownTicksLeft());
    }

    /** After a committed build: the player, if online. */
    public void afterBuildApplied(UUID playerId) {
        EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(playerId);
        if (player != null) {
            sendTo(player);
        }
    }

    /** After a preset or favorite change: the player, if online, so the presets and favorites are current. */
    public void afterRecordChanged(UUID playerId) {
        afterBuildApplied(playerId);
    }

    /**
     * Each server tick: every online player whose trial or cooldown ends at {@code now}, so the
     * respec time left the client counts down is replaced by the next phase's.
     */
    public void afterRespecPhaseChanges(long now) {
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            if (data.player(player.getUniqueID()).respec().phaseChangesAt(now)) {
                sendTo(player);
            }
        }
    }

    /** After a counted grant: every online player for the shared pool, otherwise the receiver if online. */
    public void afterGrant(GrantResult result) {
        if (result.sharedPool()) {
            for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                sendTo(player);
            }
            return;
        }
        EntityPlayerMP receiver = server.getPlayerList().getPlayerByUUID(result.destinationPlayer());
        if (receiver != null) {
            sendTo(receiver);
        }
    }
}
