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

    /** Call once during pre-initialization. Discriminators are part of the protocol: append only. */
    public static void registerMessages() {
        CHANNEL.registerMessage(PlayerStateMessage.Handler.class, PlayerStateMessage.class, 0, Side.CLIENT);
    }
}
