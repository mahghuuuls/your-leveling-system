package com.mahghuuuls.yourlevelingsystem.server.progression;

import com.mahghuuuls.yourlevelingsystem.core.progression.LevelProgress;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

/** Sends each player the level, XP and budget of the pool they see. */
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
        YlsNetwork.CHANNEL.sendTo(new PlayerStateMessage(progress), player);
        debug.log("player state sent player=%s level=%d xp=%d budget=%d atCap=%s xpIntoLevel=%d xpForNextLevel=%d",
                player.getName(), progress.level(), progress.totalXp(), progress.budget(), progress.atCap(),
                progress.xpIntoLevel(), progress.xpForNextLevel());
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
