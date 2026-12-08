package com.mahghuuuls.yourlevelingsystem.core.stat;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A player's leveling contribution to each stat, from their applied build and the mappings. */
public final class ContributionTotals {

    private ContributionTotals() {
    }

    /**
     * The contribution to every stat in {@code statIds}: the sum over the mappings to that stat of
     * applied points times the amount per point. A stat the build does not reach gets 0, so every
     * stat receives a value and a removed contribution is cleared. Mappings to other stats are
     * ignored.
     */
    public static Map<String, Double> of(Allocation applied, List<StatMapping> mappings, Collection<String> statIds) {
        Map<String, Double> totals = new LinkedHashMap<String, Double>();
        for (String statId : statIds) {
            totals.put(statId, 0.0);
        }
        for (StatMapping mapping : mappings) {
            Double sum = totals.get(mapping.statId());
            int points = applied.points(mapping.attributeId());
            if (sum != null && points > 0) {
                totals.put(mapping.statId(), sum + points * mapping.perPoint());
            }
        }
        return totals;
    }
}
