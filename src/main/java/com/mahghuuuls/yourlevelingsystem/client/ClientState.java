package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.Tags;
import com.mahghuuuls.yourlevelingsystem.network.AltarViewMessage;
import com.mahghuuuls.yourlevelingsystem.network.ClientBridge;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The client's copy of the state the server sends. It displays it and never decides a rule outcome.
 * Installed as the client's {@link ClientBridge}.
 */
public final class ClientState implements ClientBridge {

    private static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    private static PlayerStateMessage playerState;
    private static AltarViewMessage altarView;

    /** The latest player state from the server, or null before the first one arrives. */
    public static PlayerStateMessage playerState() {
        return playerState;
    }

    /** The latest view of the open altar screen, or null when none has arrived since it opened. */
    public static AltarViewMessage altarView() {
        return altarView;
    }

    static void clearAltarView() {
        altarView = null;
    }

    @Override
    public void onAltarView(AltarViewMessage message) {
        altarView = message;
        LOGGER.debug("Altar view received: event={} result={} level={} budget={} unspent={} rows={}",
                message.event(), message.result(), message.level(), message.budget(), message.unspent(), message.rows().size());
    }

    @Override
    public Object createAltarScreen() {
        return new AltarScreen();
    }

    @Override
    public void onPlayerState(PlayerStateMessage message) {
        playerState = message;
        LOGGER.debug("Player state received: level={} xp={} budget={} unspent={} applied={} atCap={} xpIntoLevel={} xpForNextLevel={}",
                message.level(), message.totalXp(), message.budget(), message.unspent(), message.applied(), message.atCap(),
                message.xpIntoLevel(), message.xpForNextLevel());
    }
}
