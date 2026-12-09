package com.mahghuuuls.yourlevelingsystem.core.build;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReconciliationTest {

    private static final Set<String> STRENGTH_ONLY = Collections.singleton("strength");
    private static final Set<String> BOTH = new HashSet<String>(Arrays.asList("strength", "luck"));

    private static Allocation build(Object... idsAndPoints) {
        Map<String, Integer> points = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < idsAndPoints.length; i += 2) {
            points.put((String) idsAndPoints[i], (Integer) idsAndPoints[i + 1]);
        }
        return Allocation.of(points);
    }

    @Test
    void aBuildThatStillFitsIsUnchanged() {
        Reconciliation result = Reconciliation.of(build("strength", 2, "luck", 3), BOTH, 5);
        assertFalse(result.changed());
        assertEquals(build("strength", 2, "luck", 3), result.after());
        assertTrue(result.removed().isEmpty());
        assertFalse(result.reset());
    }

    @Test
    void pointsInARemovedAttributeBecomeUnspentAndTheRestIsKept() {
        Reconciliation result = Reconciliation.of(build("strength", 2, "luck", 3), STRENGTH_ONLY, 5);
        assertTrue(result.changed());
        assertEquals(build("strength", 2), result.after());
        assertEquals(Collections.singletonMap("luck", 3), result.removed());
        assertFalse(result.reset());
    }

    @Test
    void aBuildOverTheBudgetBecomesFullyUnspent() {
        Reconciliation result = Reconciliation.of(build("strength", 4, "luck", 1), BOTH, 4);
        assertEquals(Allocation.empty(), result.after());
        assertTrue(result.removed().isEmpty());
        assertTrue(result.reset());
    }

    @Test
    void aBuildExactlyAtTheBudgetIsKept() {
        assertFalse(Reconciliation.of(build("strength", 4), BOTH, 4).changed());
    }

    @Test
    void theBudgetIsCheckedAfterRemovedAttributesAreRefunded() {
        // 6 points with a budget of 4: luck's 3 come back first, and the 3 left fit.
        Reconciliation fits = Reconciliation.of(build("strength", 3, "luck", 3), STRENGTH_ONLY, 4);
        assertEquals(build("strength", 3), fits.after());
        assertFalse(fits.reset());
        // 5 left over a budget of 4: the whole build is reset, and the removed points are still reported.
        Reconciliation over = Reconciliation.of(build("strength", 5, "luck", 1), STRENGTH_ONLY, 4);
        assertEquals(Allocation.empty(), over.after());
        assertEquals(Collections.singletonMap("luck", 1), over.removed());
        assertTrue(over.reset());
    }
}
