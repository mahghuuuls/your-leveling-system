package com.mahghuuuls.yourlevelingsystem.api.stat;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * This mod's contributions to every spendable stat, now and with the altar's staged build, for one
 * {@link Stat#preview} call. A stat whose value depends on several of this mod's stats (for example
 * a flat and a percent stat of the same value) reads the others here. Immutable.
 */
public final class PreviewTotals {

    private final String statId;
    private final Map<String, Double> current;
    private final Map<String, Double> proposed;

    private PreviewTotals(String statId, Map<String, Double> current, Map<String, Double> proposed) {
        this.statId = statId;
        this.current = Collections.unmodifiableMap(new LinkedHashMap<String, Double>(current));
        this.proposed = Collections.unmodifiableMap(new LinkedHashMap<String, Double>(proposed));
    }

    /**
     * @param statId   the stat being previewed
     * @param current  stat ID to this mod's contribution now
     * @param proposed stat ID to this mod's contribution with the staged build
     */
    public static PreviewTotals of(String statId, Map<String, Double> current, Map<String, Double> proposed) {
        return new PreviewTotals(statId, current, proposed);
    }

    /** This mod's contribution to the previewed stat now. */
    public double currentTotal() {
        return current(statId);
    }

    /** This mod's contribution to the previewed stat with the staged build. */
    public double proposedTotal() {
        return proposed(statId);
    }

    /** This mod's contribution to {@code id} now; 0 for a stat with none. */
    public double current(String id) {
        Double value = current.get(id);
        return value == null ? 0 : value;
    }

    /** This mod's contribution to {@code id} with the staged build; 0 for a stat with none. */
    public double proposed(String id) {
        Double value = proposed.get(id);
        return value == null ? 0 : value;
    }
}
