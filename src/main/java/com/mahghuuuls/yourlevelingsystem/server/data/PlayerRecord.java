package com.mahghuuuls.yourlevelingsystem.server.data;

import java.util.UUID;

/** Everything the mod saves for one player, keyed by the player's UUID. */
public final class PlayerRecord {

    private final UUID uuid;
    private final ProgressionPool pool = new ProgressionPool();

    PlayerRecord(UUID uuid) {
        this.uuid = uuid;
    }

    public UUID uuid() {
        return uuid;
    }

    /** The player's own pool, live when shared progression is off. */
    public ProgressionPool pool() {
        return pool;
    }
}
