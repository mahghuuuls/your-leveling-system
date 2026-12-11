package com.mahghuuuls.yourlevelingsystem.core.build;

import java.util.Map;
import java.util.Set;

/** The rules a build must meet before Apply. The server calls this; the client never decides. */
public final class BuildRules {

    private BuildRules() {
    }

    /** Points the player can still spend: the budget less the applied or staged points, never below 0. */
    public static int unspent(int budget, int spentPoints) {
        return Math.max(0, budget - spentPoints);
    }

    /**
     * Checks a spend-only build: {@code proposed} may only add points to {@code applied}, only to
     * known attributes, and may not use more than {@code budget} points in all.
     *
     * <p>Points the applied build already holds in an attribute that is no longer configured are
     * kept and still count toward the budget; reconciling them is a separate step.
     */
    public static BuildCheck checkSpend(Allocation applied, Allocation proposed, Set<String> knownAttributeIds, int budget) {
        if (proposed.equals(applied)) {
            return BuildCheck.NOTHING_TO_APPLY;
        }
        for (Map.Entry<String, Integer> entry : applied.asMap().entrySet()) {
            if (proposed.points(entry.getKey()) < entry.getValue()) {
                return BuildCheck.REMOVES_APPLIED_POINTS;
            }
        }
        for (Map.Entry<String, Integer> entry : proposed.asMap().entrySet()) {
            if (entry.getValue() > applied.points(entry.getKey()) && !knownAttributeIds.contains(entry.getKey())) {
                return BuildCheck.UNKNOWN_ATTRIBUTE;
            }
        }
        if (proposed.total() > budget) {
            return BuildCheck.OVER_BUDGET;
        }
        return BuildCheck.OK;
    }

    /** True when {@code proposed} has fewer points than {@code applied} in any attribute: applying it is a respec. */
    public static boolean lowersAny(Allocation applied, Allocation proposed) {
        for (Map.Entry<String, Integer> entry : applied.asMap().entrySet()) {
            if (proposed.points(entry.getKey()) < entry.getValue()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks a respec build (a reset or a slot switch that takes points back, plus any points added on top): it replaces
     * the applied build, so it may take points back, but every attribute it uses must be known and
     * it may not use more than {@code budget} points. Timers are checked separately.
     */
    public static BuildCheck checkRespec(Allocation applied, Allocation proposed, Set<String> knownAttributeIds, int budget) {
        if (proposed.equals(applied)) {
            return BuildCheck.NOTHING_TO_APPLY;
        }
        return checkFit(proposed, knownAttributeIds, budget);
    }

    /**
     * Whether a build slot can be applied now: every attribute it uses is known
     * ({@link BuildCheck#UNKNOWN_ATTRIBUTE} otherwise) and it fits the budget
     * ({@link BuildCheck#OVER_BUDGET} otherwise).
     */
    public static BuildCheck checkFit(Allocation points, Set<String> knownAttributeIds, int budget) {
        for (String id : points.asMap().keySet()) {
            if (!knownAttributeIds.contains(id)) {
                return BuildCheck.UNKNOWN_ATTRIBUTE;
            }
        }
        if (points.total() > budget) {
            return BuildCheck.OVER_BUDGET;
        }
        return BuildCheck.OK;
    }
}
