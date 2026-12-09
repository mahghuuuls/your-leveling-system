package com.mahghuuuls.yourlevelingsystem.server.data;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.Favorites;
import com.mahghuuuls.yourlevelingsystem.core.build.PresetList;
import com.mahghuuuls.yourlevelingsystem.core.respec.RespecState;

import java.util.UUID;

/** Everything the mod saves for one player, keyed by the player's UUID. */
public final class PlayerRecord {

    private final UUID uuid;
    private final ProgressionPool pool = new ProgressionPool();
    private Allocation applied = Allocation.empty();
    private PresetList presets = PresetList.empty();
    private Favorites favorites = Favorites.none();
    private RespecState respec = RespecState.NONE;
    private boolean resetNoticePending;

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

    /** The player's saved presets. Change them through {@link YlsSavedData#setPresets}. */
    public PresetList presets() {
        return presets;
    }

    void presets(PresetList list) {
        this.presets = list;
    }

    /** The stats the player pinned to the sheet's Overview. Change them through {@link YlsSavedData#setFavorites}. */
    public Favorites favorites() {
        return favorites;
    }

    void favorites(Favorites list) {
        this.favorites = list;
    }

    /** The player's trial, undo target and cooldown. Change them through {@link YlsSavedData#setRespec}. */
    public RespecState respec() {
        return respec;
    }

    void respec(RespecState state) {
        this.respec = state;
    }

    /**
     * True when a config change reset the whole build and the player has not been told yet.
     * Change it through {@link YlsSavedData#setResetNotice}.
     */
    public boolean resetNoticePending() {
        return resetNoticePending;
    }

    void resetNoticePending(boolean pending) {
        this.resetNoticePending = pending;
    }
}
