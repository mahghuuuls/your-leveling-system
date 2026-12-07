package com.mahghuuuls.yourlevelingsystem.network;

/**
 * How client-bound messages reach client code without common code importing client classes.
 * The client implementation is installed on the physical client; on a dedicated server
 * {@link None} is installed and does nothing. Methods run on the client thread.
 */
public interface ClientBridge {

    void onPlayerState(PlayerStateMessage message);

    /** The dedicated server's bridge. Client-bound messages never arrive there. */
    final class None implements ClientBridge {

        @Override
        public void onPlayerState(PlayerStateMessage message) {
        }
    }
}
