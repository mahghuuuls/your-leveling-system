package com.mahghuuuls.yourlevelingsystem.server.progression;

import java.util.UUID;

/** A request to add custom XP: an amount, an optional player and an optional grant key. */
public final class GrantRequest {

    private final UUID player;
    private final long amount;
    private final String key;

    private GrantRequest(UUID player, long amount, String key) {
        this.player = player;
        this.amount = amount;
        String trimmed = key == null ? "" : key.trim();
        this.key = trimmed.isEmpty() ? null : trimmed;
    }

    /** A grant that names no player. It needs shared progression to be on. */
    public static GrantRequest unnamed(long amount, String key) {
        return new GrantRequest(null, amount, key);
    }

    /** A grant for one player. With shared progression on it goes to the shared pool. */
    public static GrantRequest forPlayer(UUID player, long amount, String key) {
        if (player == null) {
            throw new IllegalArgumentException("player");
        }
        return new GrantRequest(player, amount, key);
    }

    /** The named player, or null. */
    public UUID player() {
        return player;
    }

    public long amount() {
        return amount;
    }

    /** The grant key, or null when the grant always counts. */
    public String key() {
        return key;
    }
}
