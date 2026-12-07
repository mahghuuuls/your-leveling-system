package com.mahghuuuls.yourlevelingsystem.server.data;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;

import java.util.UUID;

/** Everything the mod saves for one player, keyed by the player's UUID. */
public final class PlayerRecord {

    private final UUID uuid;
    private final ProgressionPool pool = new ProgressionPool();
    private Allocation applied = Allocation.empty();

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

    /** The player's live build. Change it through {@link YlsSavedData#setApplied}. */
    public Allocation applied() {
        return applied;
    }

    void applied(Allocation allocation) {
        this.applied = allocation;
    }
}
