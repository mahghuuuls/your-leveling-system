package com.mahghuuuls.yourlevelingsystem.core.build;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Edits made at the altar but not applied: a base allocation (the applied build) plus added
 * points. Staging changes nothing live. One instance belongs to one open altar screen and is
 * discarded when the screen closes.
 */
public final class StagedBuild {

    private Allocation base;
    private final Map<String, Integer> added = new LinkedHashMap<String, Integer>();
    private int addedTotal;

    public StagedBuild(Allocation base) {
        this.base = base;
    }

    public Allocation base() {
        return base;
    }

    /** Points staged on top of the base in {@code attributeId}. */
    public int added(String attributeId) {
        Integer value = added.get(attributeId);
        return value == null ? 0 : value;
    }

    public boolean isEmpty() {
        return addedTotal == 0;
    }

    /** The build Apply would commit. */
    public Allocation result() {
        if (added.isEmpty()) {
            return base;
        }
        Map<String, Integer> points = new LinkedHashMap<String, Integer>(base.asMap());
        for (Map.Entry<String, Integer> entry : added.entrySet()) {
            points.put(entry.getKey(), base.points(entry.getKey()) + entry.getValue());
        }
        return Allocation.of(points);
    }

    /** Total points the result would use. */
    public int resultTotal() {
        return base.total() + addedTotal;
    }

    /** Stages one more point in {@code attributeId}, when it is known and the budget has room. */
    public BuildCheck add(String attributeId, Set<String> knownAttributeIds, int budget) {
        if (!knownAttributeIds.contains(attributeId)) {
            return BuildCheck.UNKNOWN_ATTRIBUTE;
        }
        if (resultTotal() >= budget) {
            return BuildCheck.OVER_BUDGET;
        }
        added.put(attributeId, added(attributeId) + 1);
        addedTotal++;
        return BuildCheck.OK;
    }

    /** Takes back one staged point. Applied points cannot be taken back here. */
    public BuildCheck remove(String attributeId) {
        int current = added(attributeId);
        if (current == 0) {
            return BuildCheck.REMOVES_APPLIED_POINTS;
        }
        if (current == 1) {
            added.remove(attributeId);
        } else {
            added.put(attributeId, current - 1);
        }
        addedTotal--;
        return BuildCheck.OK;
    }

    /** Drops every staged point and starts again from {@code newBase}. */
    public void reset(Allocation newBase) {
        base = newBase;
        added.clear();
        addedTotal = 0;
    }
}
