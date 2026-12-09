package com.mahghuuuls.yourlevelingsystem.core.build;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The stats one player pinned to their character sheet's Overview, in the order they were pinned.
 * Immutable. Favorites never change the applied build or the presets. A favorite of a stat that is
 * no longer registered is kept, so it comes back when the stat does.
 */
public final class Favorites {

    /** The most favorites one player can have, so a client cannot grow the saved data without end. */
    public static final int MAX = 64;

    private static final Favorites NONE = new Favorites(Collections.<String>emptyList());

    private final List<String> statIds;

    private Favorites(List<String> statIds) {
        this.statIds = statIds;
    }

    public static Favorites none() {
        return NONE;
    }

    /** Favorites as saved: blanks and repeats are dropped, the first {@link #MAX} are kept. */
    public static Favorites of(List<String> statIds) {
        List<String> kept = new ArrayList<String>();
        for (String id : statIds) {
            if (id != null && !id.isEmpty() && !kept.contains(id) && kept.size() < MAX) {
                kept.add(id);
            }
        }
        return kept.isEmpty() ? NONE : new Favorites(Collections.unmodifiableList(kept));
    }

    public boolean contains(String statId) {
        return statIds.contains(statId);
    }

    /** The stat IDs in pinned order. Read-only. */
    public List<String> asList() {
        return statIds;
    }

    public int size() {
        return statIds.size();
    }

    /**
     * The favorites with {@code statId} removed when it is one, else added at the end. Adding needs
     * {@code available} (a stat the server can show) and room under {@link #MAX}; otherwise the same
     * favorites come back. Removing always works, so a favorite of a removed stat can be cleared.
     */
    public Favorites toggle(String statId, boolean available) {
        if (statIds.contains(statId)) {
            List<String> kept = new ArrayList<String>(statIds);
            kept.remove(statId);
            return of(kept);
        }
        if (!available || statIds.size() >= MAX || statId == null || statId.isEmpty()) {
            return this;
        }
        List<String> grown = new ArrayList<String>(statIds);
        grown.add(statId);
        return of(grown);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Favorites && ((Favorites) other).statIds.equals(statIds);
    }

    @Override
    public int hashCode() {
        return statIds.hashCode();
    }

    @Override
    public String toString() {
        return statIds.toString();
    }
}
