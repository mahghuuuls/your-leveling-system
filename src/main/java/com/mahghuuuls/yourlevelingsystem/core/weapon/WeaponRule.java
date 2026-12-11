package com.mahghuuuls.yourlevelingsystem.core.weapon;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One weapon rule: an exact item ID or an ID pattern with {@code *}, the attribute weights that
 * give the weapon's weighted points, and the minimum applied points the weapon requires per
 * attribute. A rule may have weights, requirements or both. Immutable.
 */
public final class WeaponRule {

    private final String matcher;
    private final String[] attributeIds;
    private final double[] weights;
    private final Map<String, Integer> requirements;

    /** A rule with weights and no requirements. */
    public WeaponRule(String matcher, Map<String, Double> weights) {
        this(matcher, weights, Collections.<String, Integer>emptyMap());
    }

    /**
     * @param matcher      the item ID or pattern as written, in lower case
     * @param weights      attribute ID to weight, in the written order
     * @param requirements attribute ID to the minimum applied points, in the written order
     */
    public WeaponRule(String matcher, Map<String, Double> weights, Map<String, Integer> requirements) {
        this.matcher = matcher;
        this.attributeIds = new String[weights.size()];
        this.weights = new double[weights.size()];
        int i = 0;
        for (Map.Entry<String, Double> entry : weights.entrySet()) {
            attributeIds[i] = entry.getKey();
            this.weights[i] = entry.getValue();
            i++;
        }
        this.requirements = Collections.unmodifiableMap(new LinkedHashMap<String, Integer>(requirements));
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

    /** Attribute ID to the minimum applied points, in the written order. Read only. */
    public Map<String, Integer> requirements() {
        return requirements;
    }

    /** The same rule with other weights and the same matcher and requirements. */
    public WeaponRule withWeights(Map<String, Double> newWeights) {
        return new WeaponRule(matcher, newWeights, requirements);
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

    /** True when {@code applied} has at least the required points in every required attribute. */
    public boolean meetsRequirements(Allocation applied) {
        for (String attributeId : requirements.keySet()) {
            if (!meets(attributeId, applied)) {
                return false;
            }
        }
        return true;
    }

    /** True when {@code applied} meets this rule's requirement in {@code attributeId}; true when it has none. */
    public boolean meets(String attributeId, Allocation applied) {
        Integer need = requirements.get(attributeId);
        return need == null || applied.points(attributeId) >= need;
    }

    /** The requirements {@code applied} misses, as {@code attribute have<need}, for logs; empty when all are met. */
    public String missedRequirements(Allocation applied) {
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, Integer> entry : requirements.entrySet()) {
            int have = applied.points(entry.getKey());
            if (!meets(entry.getKey(), applied)) {
                text.append(text.length() == 0 ? "" : ", ").append(entry.getKey()).append(' ').append(have).append('<').append(entry.getValue());
            }
        }
        return text.toString();
    }

    @Override
    public String toString() {
        return matcher;
    }
}
