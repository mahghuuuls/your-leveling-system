package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.Tags;
import com.mahghuuuls.yourlevelingsystem.network.AltarViewMessage;
import com.mahghuuuls.yourlevelingsystem.network.ClientBridge;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import com.mahghuuuls.yourlevelingsystem.network.StatSnapshotMessage;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The client's copy of the state the server sends. It displays it and never decides a rule outcome.
 * Installed as the client's {@link ClientBridge}.
 */
public final class ClientState implements ClientBridge {

    private static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    /** Opens the character sheet; K by default, changeable in Controls. */
    static final KeyBinding SHEET_KEY = new KeyBinding("key.yourlevelingsystem.sheet", Keyboard.KEY_K, "key.categories.yourlevelingsystem");

    private static PlayerStateMessage playerState;
    private static long playerStateMillis;
    private static StatSnapshotMessage statSnapshot;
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

    /** The latest stat snapshot for the open sheet, or null when none has arrived since it opened. */
    static StatSnapshotMessage statSnapshot() {
        return statSnapshot;
    }

    static void clearStatSnapshot() {
        statSnapshot = null;
    }

    /** Like {@link #ticksLeft}, for a timer of the last player state. */
    static long playerStateTicksLeft(long ticksAtState) {
        long elapsedTicks = (System.currentTimeMillis() - playerStateMillis) / 50;
        return Math.max(0, ticksAtState - elapsedTicks);
    }

    @Override
    public void onStatSnapshot(StatSnapshotMessage message) {
        statSnapshot = message;
        LOGGER.debug("Stat snapshot received: attributes={} stats={}", message.attributes().size(), message.stats().size());
    }

    @Override
    public void registerClient() {
        ClientRegistry.registerKeyBinding(SHEET_KEY);
        MinecraftForge.EVENT_BUS.register(new SheetKeyHandler());
        MinecraftForge.EVENT_BUS.register(new UnspentPointsHud());
        MinecraftForge.EVENT_BUS.register(this);
    }

    /** Leaving a world or server: forget its state, so the next one shows nothing until its own arrives. */
    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            playerState = null;
            statSnapshot = null;
            altarView = null;
            LOGGER.debug("Server state cleared at disconnect");
        });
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
        playerStateMillis = System.currentTimeMillis();
        LOGGER.debug("Player state received: level={} xp={} budget={} unspent={} applied={} atCap={} xpIntoLevel={} xpForNextLevel={}",
                message.level(), message.totalXp(), message.budget(), message.unspent(), message.applied(), message.atCap(),
                message.xpIntoLevel(), message.xpForNextLevel());
        LOGGER.debug("Player favorites received: {}", message.favorites());
    }
}
