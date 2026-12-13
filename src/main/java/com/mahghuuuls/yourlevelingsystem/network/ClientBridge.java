package com.mahghuuuls.yourlevelingsystem.network;

import net.minecraft.tileentity.TileEntity;

/**
 * How server data reaches client code without common code importing client classes. The client
 * implementation is installed on the physical client; on a dedicated server {@link None} is
 * installed and does nothing. Methods run on the client thread.
 */
public interface ClientBridge {

    void onPlayerState(PlayerStateMessage message);

    void onAltarView(AltarViewMessage message);

    void onRulesSync(RulesSyncMessage message);

    /**
     * Pre-initialization on the physical client: client event handlers, and the renderer of the
     * altar's tile entity class {@code altar}. Nothing on a dedicated server.
     */
    void registerClient(Class<? extends TileEntity> altar);

    /**
     * The client screen for an altar the server opened, or null where there is no client. Typed
     * as {@code Object} because the screen class is client-only.
     */
    Object createAltarScreen();

    /** The dedicated server's bridge. Client-bound messages and screens never arrive there. */
    final class None implements ClientBridge {

        @Override
        public void onPlayerState(PlayerStateMessage message) {
        }

        @Override
        public void onAltarView(AltarViewMessage message) {
        }

        @Override
        public void onRulesSync(RulesSyncMessage message) {
        }

        @Override
        public void registerClient(Class<? extends TileEntity> altar) {
        }

        @Override
        public Object createAltarScreen() {
            return null;
        }
    }
}
