package com.mahghuuuls.yourlevelingsystem.core.build;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Edits made at the altar but not applied: a base allocation plus added points, and the build slot
 * Apply saves into. The base is the applied build, an empty build (a staged reset) or another
 * slot's build (a staged slot switch). Apply is a respec when the result lowers any attribute
 * below its applied points ({@link BuildRules#lowersAny}). Staging changes nothing live and starts
 * no timer. One instance belongs to one open altar screen and is discarded when the screen closes.
 */
public final class StagedBuild {

    /** What the staged build starts from. The order is part of the network protocol: append only once released (before the first release, values were removed with the respec trial and presets). */
    public enum BaseKind {
        APPLIED,
        RESET,
        SLOT
    }

    private Allocation base;
    private BaseKind baseKind = BaseKind.APPLIED;
    private int slot;
    private final Map<String, Integer> added = new LinkedHashMap<String, Integer>();
    private int addedTotal;

    /**
     * @param applied      the applied build
     * @param selectedSlot the slot that holds it
     */
    public StagedBuild(Allocation applied, int selectedSlot) {
        this.base = applied;
        this.slot = selectedSlot;
    }

    public Allocation base() {
        return base;
    }

    public BaseKind baseKind() {
        return baseKind;
    }

    /** True when Apply would lower an attribute of {@code applied}: a respec. */
    public boolean isRespec(Allocation applied) {
        return BuildRules.lowersAny(applied, result());
    }

    /** The slot Apply saves into and selects. */
    public int slot() {
        return slot;
    }

    /** True when the player added points by hand on top of the base. */
    public boolean edited() {
        return addedTotal > 0;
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

    /** Drops every staged change and starts again from the applied build {@code applied} in {@code selectedSlot}. */
    public void restart(Allocation applied, int selectedSlot) {
        rebase(applied, BaseKind.APPLIED, selectedSlot);
    }

    /** Stages a reset in the staged slot: every point becomes unspent. Staged points are dropped. */
    public void stageReset() {
        rebase(Allocation.empty(), BaseKind.RESET, slot);
    }

    /**
     * Stages a switch to slot {@code index}: its saved build replaces the base. Staged points are
     * dropped. A slot that does not fit can be staged, so the altar can show why; Apply refuses it.
     */
    public void stageSlot(int index, Allocation saved) {
        rebase(saved, BaseKind.SLOT, index);
    }

    private void rebase(Allocation newBase, BaseKind kind, int newSlot) {
        base = newBase;
        baseKind = kind;
        slot = newSlot;
        added.clear();
        addedTotal = 0;
    }
}
