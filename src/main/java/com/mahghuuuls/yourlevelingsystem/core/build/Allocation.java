package com.mahghuuuls.yourlevelingsystem.core.build;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Points per attribute ID. Immutable. Only attributes with at least one point are kept, so two
 * allocations with the same points are equal.
 */
public final class Allocation {

    private static final Allocation EMPTY = new Allocation(Collections.<String, Integer>emptyMap());

    private final Map<String, Integer> points;
    private final int total;

    private Allocation(Map<String, Integer> points) {
        this.points = points;
        int sum = 0;
        for (int value : points.values()) {
            sum = Math.addExact(sum, value);
        }
        this.total = sum;
    }

    public static Allocation empty() {
        return EMPTY;
    }

    /**
     * @throws IllegalArgumentException when a value is negative
     */
    public static Allocation of(Map<String, Integer> points) {
        Map<String, Integer> copy = new LinkedHashMap<String, Integer>();
        for (Map.Entry<String, Integer> entry : points.entrySet()) {
            int value = entry.getValue();
            if (value < 0) {
                throw new IllegalArgumentException("negative points for " + entry.getKey() + ": " + value);
            }
            if (value > 0) {
                copy.put(entry.getKey(), value);
            }
        }
        return copy.isEmpty() ? EMPTY : new Allocation(Collections.unmodifiableMap(copy));
    }

    /** Points in {@code attributeId}; 0 when it has none. */
    public int points(String attributeId) {
        Integer value = points.get(attributeId);
        return value == null ? 0 : value;
    }

    /** All points in this allocation. */
    public int total() {
        return total;
    }

    /** Attribute ID to points, without zero entries. Read-only. */
    public Map<String, Integer> asMap() {
        return points;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Allocation && points.equals(((Allocation) other).points);
    }

    @Override
    public int hashCode() {
        return points.hashCode();
    }

    @Override
    public String toString() {
        return points.toString();
    }
}
