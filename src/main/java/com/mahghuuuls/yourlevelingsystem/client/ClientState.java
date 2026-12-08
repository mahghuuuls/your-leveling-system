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
    private static long altarViewMillis;

    /** The latest player state from the server, or null before the first one arrives. */
    public static PlayerStateMessage playerState() {
        return playerState;
    }

    /** The latest view of the open altar screen, or null when none has arrived since it opened. */
    public static AltarViewMessage altarView() {
        return altarView;
    }

    /**
     * A timer from the last altar view, counted down by the time since it arrived, for display only;
     * the server decides when a timer has ended. At least 0.
     */
    static long ticksLeft(long ticksAtView) {
        long elapsedTicks = (System.currentTimeMillis() - altarViewMillis) / 50;
        return Math.max(0, ticksAtView - elapsedTicks);
    }

    static void clearAltarView() {
        altarView = null;
    }

    @Override
    public void onAltarView(AltarViewMessage message) {
        altarView = message;
        altarViewMillis = System.currentTimeMillis();
        LOGGER.debug("Altar view received: event={} result={} level={} budget={} unspent={} rows={} base={} preset='{}' presets={}/{} trialLeft={} cooldownLeft={}",
                message.event(), message.result(), message.level(), message.budget(), message.unspent(), message.rows().size(),
                message.baseKind(), message.presetName(), message.presets().size(), message.maxPresets(),
                message.trialTicksLeft(), message.cooldownTicksLeft());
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
