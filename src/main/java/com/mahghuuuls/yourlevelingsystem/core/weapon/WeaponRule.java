package com.mahghuuuls.yourlevelingsystem.core.weapon;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One weapon rule: an exact item ID or an ID pattern with {@code *}, and the attribute weights
 * that give the weapon's weighted points. Immutable.
 */
public final class WeaponRule {

    private final String matcher;
    private final String[] attributeIds;
    private final double[] weights;

    /**
     * @param matcher the item ID or pattern as written, in lower case
     * @param weights attribute ID to weight, in the written order
     */
    public WeaponRule(String matcher, Map<String, Double> weights) {
        this.matcher = matcher;
        this.attributeIds = new String[weights.size()];
        this.weights = new double[weights.size()];
        int i = 0;
        for (Map.Entry<String, Double> entry : weights.entrySet()) {
            attributeIds[i] = entry.getKey();
            this.weights[i] = entry.getValue();
            i++;
        }
    }

    /** The item ID or pattern as written. */
    public String matcher() {
        return matcher;
    }

    /** True when the matcher has a {@code *}. */
    public boolean isPattern() {
        return matcher.indexOf('*') >= 0;
    }

    /** Attribute ID to weight, in the written order. A new read-only map. */
    public Map<String, Double> weights() {
        Map<String, Double> result = new LinkedHashMap<String, Double>();
        for (int i = 0; i < attributeIds.length; i++) {
            result.put(attributeIds[i], weights[i]);
        }
        return Collections.unmodifiableMap(result);
    }

    /** The weight of {@code attributeId} in this rule; 0 when the rule does not name it. */
    public double weight(String attributeId) {
        for (int i = 0; i < attributeIds.length; i++) {
            if (attributeIds[i].equals(attributeId)) {
                return weights[i];
            }
        }
        return 0;
    }

    /** The sum of (applied points in each weighted attribute x its weight). Builds no objects. */
    public double weightedPoints(Allocation applied) {
        double sum = 0;
        for (int i = 0; i < attributeIds.length; i++) {
            sum += applied.points(attributeIds[i]) * weights[i];
        }
        return sum;
    }

    @Override
    public String toString() {
        return matcher;
    }
}
