package com.mahghuuuls.yourlevelingsystem.network;

import com.mahghuuuls.yourlevelingsystem.Tags;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/** The mod's network channel and its message registrations. */
public final class YlsNetwork {

    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(Tags.MOD_ID);

    @SidedProxy(
            clientSide = "com.mahghuuuls.yourlevelingsystem.client.ClientState",
            serverSide = "com.mahghuuuls.yourlevelingsystem.network.ClientBridge$None")
    public static ClientBridge clientBridge;

    private YlsNetwork() {
    }

    /** Discriminators are part of the protocol: append only once released (before the first release, values were removed with the respec trial). */
    public static final int PLAYER_STATE = 0;
    public static final int ALTAR_VIEW = 1;
    public static final int ALTAR_EDIT = 2;
    public static final int ALTAR_APPLY = 3;
    public static final int ALTAR_ACTION = 4;
    public static final int STAT_SNAPSHOT = 5;
    public static final int SHEET_OPEN = 6;
    public static final int FAVORITE_TOGGLE = 7;
    public static final int RULES_SYNC = 8;

    /**
     * Call once during pre-initialization. Registers the client-bound messages; the root mod class
     * registers each server-bound message with its handler from the package that owns the action.
     */
    public static void registerMessages() {
        CHANNEL.registerMessage(PlayerStateMessage.Handler.class, PlayerStateMessage.class, PLAYER_STATE, Side.CLIENT);
        CHANNEL.registerMessage(AltarViewMessage.Handler.class, AltarViewMessage.class, ALTAR_VIEW, Side.CLIENT);
        CHANNEL.registerMessage(StatSnapshotMessage.Handler.class, StatSnapshotMessage.class, STAT_SNAPSHOT, Side.CLIENT);
        CHANNEL.registerMessage(RulesSyncMessage.Handler.class, RulesSyncMessage.class, RULES_SYNC, Side.CLIENT);
    }
}
