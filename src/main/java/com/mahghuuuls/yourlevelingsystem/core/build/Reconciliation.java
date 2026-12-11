package com.mahghuuuls.yourlevelingsystem.core.build;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * What a config change does to one saved build (the applied build, or another build slot with an
 * unlimited budget so that only removed attributes are dropped). Points in attributes that are no longer
 * configured become unspent. When the rest still needs more points than the budget, the whole
 * build becomes unspent and the player is told. Immutable.
 */
public final class Reconciliation {

    private final Allocation before;
    private final Allocation after;
    private final Map<String, Integer> removed;
    private final boolean reset;

    private Reconciliation(Allocation before, Allocation after, Map<String, Integer> removed, boolean reset) {
        this.before = before;
        this.after = after;
        this.removed = removed;
        this.reset = reset;
    }

    /**
     * @param applied          the build saved before the change
     * @param knownAttributeIds the attributes configured now
     * @param budget           the player's point budget now
     */
    public static Reconciliation of(Allocation applied, Set<String> knownAttributeIds, int budget) {
        Map<String, Integer> kept = new LinkedHashMap<String, Integer>();
        Map<String, Integer> removed = new LinkedHashMap<String, Integer>();
        for (Map.Entry<String, Integer> entry : applied.asMap().entrySet()) {
            (knownAttributeIds.contains(entry.getKey()) ? kept : removed).put(entry.getKey(), entry.getValue());
        }
        Allocation after = Allocation.of(kept);
        boolean reset = after.total() > budget;
        return new Reconciliation(applied, reset ? Allocation.empty() : after,
                Collections.unmodifiableMap(removed), reset);
    }

    public Allocation before() {
        return before;
    }

    /** The build to save. */
    public Allocation after() {
        return after;
    }

    /** Attribute ID to points, for each attribute that is no longer configured. Read-only. */
    public Map<String, Integer> removed() {
        return removed;
    }

    /** True when the build was over the budget, so every point is now unspent. */
    public boolean reset() {
        return reset;
    }

    public boolean changed() {
        return !after.equals(before);
    }
}
