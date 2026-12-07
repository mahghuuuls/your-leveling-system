package com.mahghuuuls.yourlevelingsystem.core.build;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StagedBuildTest {

    private static final Set<String> KNOWN = new HashSet<String>(Arrays.asList("strength", "luck"));

    private static Allocation allocation(String id, int points) {
        return Allocation.of(Collections.singletonMap(id, points));
    }

    @Test
    void stagingThreePointsWithThreeUnspentUsesThemAll() {
        StagedBuild staged = new StagedBuild(Allocation.empty());
        for (int i = 0; i < 3; i++) {
            assertEquals(BuildCheck.OK, staged.add("strength", KNOWN, 3));
        }
        assertEquals(allocation("strength", 3), staged.result());
        assertEquals(3, staged.resultTotal());
        assertEquals(BuildCheck.OVER_BUDGET, staged.add("luck", KNOWN, 3));
        assertEquals(allocation("strength", 3), staged.result());
    }

    @Test
    void noPointCanBeStagedWithZeroUnspent() {
        StagedBuild staged = new StagedBuild(allocation("luck", 2));
        assertEquals(BuildCheck.OVER_BUDGET, staged.add("strength", KNOWN, 2));
        assertTrue(staged.isEmpty());
        assertSame(staged.base(), staged.result());
    }

    @Test
    void unknownAttributeIsNotStaged() {
        StagedBuild staged = new StagedBuild(Allocation.empty());
        assertEquals(BuildCheck.UNKNOWN_ATTRIBUTE, staged.add("mana", KNOWN, 5));
        assertTrue(staged.isEmpty());
    }

    @Test
    void removeTakesBackStagedPointsButNeverAppliedOnes() {
        StagedBuild staged = new StagedBuild(allocation("strength", 2));
        assertEquals(BuildCheck.OK, staged.add("strength", KNOWN, 5));
        assertEquals(BuildCheck.OK, staged.remove("strength"));
        assertEquals(BuildCheck.REMOVES_APPLIED_POINTS, staged.remove("strength"));
        assertEquals(allocation("strength", 2), staged.result());
        assertTrue(staged.isEmpty());
    }

    @Test
    void resultAddsStagedPointsToTheBaseAndLeavesTheBaseUnchanged() {
        Allocation base = allocation("strength", 2);
        StagedBuild staged = new StagedBuild(base);
        staged.add("strength", KNOWN, 10);
        staged.add("luck", KNOWN, 10);
        Map<String, Integer> result = staged.result().asMap();
        assertEquals(Integer.valueOf(3), result.get("strength"));
        assertEquals(Integer.valueOf(1), result.get("luck"));
        assertEquals(allocation("strength", 2), base);
        assertEquals(1, staged.added("luck"));
    }

    @Test
    void resetDropsStagedPointsAndTakesTheNewBase() {
        StagedBuild staged = new StagedBuild(Allocation.empty());
        staged.add("luck", KNOWN, 4);
        staged.reset(allocation("luck", 1));
        assertTrue(staged.isEmpty());
        assertEquals(allocation("luck", 1), staged.result());
        assertEquals(0, staged.added("luck"));
    }

    @Test
    void allocationIgnoresZeroEntriesAndRefusesNegativeOnes() {
        assertEquals(Allocation.empty(), allocation("luck", 0));
        assertThrows(IllegalArgumentException.class, () -> allocation("luck", -1));
    }
}
