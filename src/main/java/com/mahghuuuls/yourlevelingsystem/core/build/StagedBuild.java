package com.mahghuuuls.yourlevelingsystem.core.build;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Edits made at the altar but not applied: a base allocation plus added points. The base is the
 * applied build, an empty build (a staged reset) or a preset's points (a staged preset load); a
 * reset or preset base makes the staged build a respec. Staging changes nothing live and starts
 * no timer. One instance belongs to one open altar screen and is discarded when the screen closes.
 */
public final class StagedBuild {

    /** What the staged build starts from. The order is part of the network protocol: append only once released (before the first release, values were removed with the respec trial). */
    public enum BaseKind {
        APPLIED,
        RESET,
        PRESET
    }

    private Allocation base;
    private BaseKind baseKind = BaseKind.APPLIED;
    private String presetName = "";
    private final Map<String, Integer> added = new LinkedHashMap<String, Integer>();
    private int addedTotal;

    public StagedBuild(Allocation base) {
        this.base = base;
    }

    public Allocation base() {
        return base;
    }

    public BaseKind baseKind() {
        return baseKind;
    }

    /** True when Apply would replace the applied build (a reset or a preset load). */
    public boolean isRespec() {
        return baseKind != BaseKind.APPLIED;
    }

    /** The name of the staged preset; empty unless the base is a preset. */
    public String presetName() {
        return presetName;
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

    /** Drops every staged change and starts again from the applied build {@code applied}. */
    public void restart(Allocation applied) {
        rebase(applied, BaseKind.APPLIED, "");
    }

    /** Stages a reset: every point becomes unspent. Staged points are dropped. */
    public void stageReset() {
        rebase(Allocation.empty(), BaseKind.RESET, "");
    }

    /**
     * Stages loading a preset: its points replace the build. Staged points are dropped. A preset
     * that does not fit can be staged, so the altar can show why; Apply refuses it.
     */
    public void stagePreset(Preset preset) {
        rebase(preset.points(), BaseKind.PRESET, preset.name());
    }

    private void rebase(Allocation newBase, BaseKind kind, String name) {
        base = newBase;
        baseKind = kind;
        presetName = name;
        added.clear();
        addedTotal = 0;
    }
}
