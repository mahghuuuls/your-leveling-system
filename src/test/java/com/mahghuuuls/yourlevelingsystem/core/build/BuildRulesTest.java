package com.mahghuuuls.yourlevelingsystem.core.build;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BuildRulesTest {

    private static final Set<String> KNOWN = new HashSet<String>(Arrays.asList("strength", "luck"));

    private static Allocation build(Object... idsAndPoints) {
        Map<String, Integer> points = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < idsAndPoints.length; i += 2) {
            points.put((String) idsAndPoints[i], (Integer) idsAndPoints[i + 1]);
        }
        return Allocation.of(points);
    }

    @Test
    void addingPointsWithinTheBudgetPasses() {
        assertEquals(BuildCheck.OK, BuildRules.checkSpend(build("luck", 1), build("luck", 1, "strength", 2), KNOWN, 3));
    }

    @Test
    void buildOverTheBudgetIsRefused() {
        assertEquals(BuildCheck.OVER_BUDGET, BuildRules.checkSpend(build(), build("strength", 4), KNOWN, 3));
    }

    @Test
    void buildThatTakesBackAppliedPointsIsRefused() {
        assertEquals(BuildCheck.REMOVES_APPLIED_POINTS, BuildRules.checkSpend(build("luck", 2), build("luck", 1, "strength", 1), KNOWN, 5));
        assertEquals(BuildCheck.REMOVES_APPLIED_POINTS, BuildRules.checkSpend(build("luck", 2), build("strength", 2), KNOWN, 5));
    }

    @Test
    void pointsAddedToAnUnknownAttributeAreRefused() {
        assertEquals(BuildCheck.UNKNOWN_ATTRIBUTE, BuildRules.checkSpend(build(), build("mana", 1), KNOWN, 5));
    }

    @Test
    void appliedPointsInARemovedAttributeAreKeptAndCount() {
        // "old" is no longer configured; the build keeps it unchanged and adds to a known attribute.
        assertEquals(BuildCheck.OK, BuildRules.checkSpend(build("old", 2), build("old", 2, "luck", 1), KNOWN, 3));
        assertEquals(BuildCheck.OVER_BUDGET, BuildRules.checkSpend(build("old", 2), build("old", 2, "luck", 2), KNOWN, 3));
    }

    @Test
    void unspentIsTheBudgetLessSpentPointsAndNeverNegative() {
        assertEquals(2, BuildRules.unspent(5, 3));
        assertEquals(0, BuildRules.unspent(3, 3));
        assertEquals(0, BuildRules.unspent(2, 3));
    }

    @Test
    void sameBuildHasNothingToApply() {
        assertEquals(BuildCheck.NOTHING_TO_APPLY, BuildRules.checkSpend(build("luck", 1), build("luck", 1), KNOWN, 3));
    }
    @Test
    void aRespecMayTakeBackAppliedPoints() {
        assertEquals(BuildCheck.OK, BuildRules.checkRespec(build("strength", 5), Allocation.empty(), KNOWN, 5));
        assertEquals(BuildCheck.OK, BuildRules.checkRespec(build("strength", 5), build("luck", 3), KNOWN, 8));
    }

    @Test
    void aRespecOverTheBudgetIsRefused() {
        assertEquals(BuildCheck.OVER_BUDGET, BuildRules.checkRespec(build("strength", 5), build("luck", 9), KNOWN, 8));
    }

    @Test
    void aRespecUsingARemovedAttributeIsRefused() {
        assertEquals(BuildCheck.UNKNOWN_ATTRIBUTE, BuildRules.checkRespec(build("strength", 5), build("dexterity", 2), KNOWN, 8));
    }

    @Test
    void aRespecToTheAppliedBuildHasNothingToApply() {
        assertEquals(BuildCheck.NOTHING_TO_APPLY, BuildRules.checkRespec(Allocation.empty(), Allocation.empty(), KNOWN, 8));
    }

    @Test
    void aPresetFitsWhenItsAttributesAreKnownAndItIsWithinTheBudget() {
        assertEquals(BuildCheck.OK, BuildRules.checkFit(build("luck", 5), KNOWN, 8));
        assertEquals(BuildCheck.OK, BuildRules.checkFit(build("luck", 8), KNOWN, 8));
        assertEquals(BuildCheck.OVER_BUDGET, BuildRules.checkFit(build("luck", 9), KNOWN, 8));
        assertEquals(BuildCheck.UNKNOWN_ATTRIBUTE, BuildRules.checkFit(build("luck", 1, "dexterity", 1), KNOWN, 8));
    }
}
