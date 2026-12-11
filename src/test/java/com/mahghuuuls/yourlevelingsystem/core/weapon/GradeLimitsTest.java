package com.mahghuuuls.yourlevelingsystem.core.weapon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Scaling grades from weights, and the limits a pack may write. */
class GradeLimitsTest {

    private static final GradeLimits DEFAULTS = GradeLimits.defaults();

    @Test
    void defaultLimitsGiveStrengthOneBAndDexterityHalfD() {
        assertEquals(ScalingGrade.B, DEFAULTS.grade(1.0));
        assertEquals(ScalingGrade.D, DEFAULTS.grade(0.5));
    }

    @Test
    void eachLimitIsTheSmallestWeightOfItsGrade() {
        assertEquals(ScalingGrade.S, DEFAULTS.grade(1.5));
        assertEquals(ScalingGrade.A, DEFAULTS.grade(1.4999));
        assertEquals(ScalingGrade.A, DEFAULTS.grade(1.2));
        assertEquals(ScalingGrade.B, DEFAULTS.grade(0.9));
        assertEquals(ScalingGrade.C, DEFAULTS.grade(0.6));
        assertEquals(ScalingGrade.D, DEFAULTS.grade(0.3));
        assertEquals(ScalingGrade.E, DEFAULTS.grade(0.2999));
        assertEquals(ScalingGrade.E, DEFAULTS.grade(0));
        assertEquals(ScalingGrade.S, DEFAULTS.grade(40));
    }

    @Test
    void theLettersMayComeInAnyOrderAndAnyCase() {
        GradeLimits limits = GradeLimits.parse(" d:0.1,c:0.2 , B:0.3, a:0.4, S:0.5 ");
        assertEquals(ScalingGrade.S, limits.grade(0.5));
        assertEquals(ScalingGrade.D, limits.grade(0.1));
        assertEquals(0.3, limits.limit(ScalingGrade.B), 1e-9);
    }

    @Test
    void theLimitsGoOutAndBackInTheSameOrder() {
        GradeLimits limits = GradeLimits.parse("S:2, A:1.5, B:1, C:0.5, D:0.25");
        assertEquals(limits.toString(), GradeLimits.of(limits.values()).toString());
        assertEquals(1.5, limits.limit(ScalingGrade.A), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> GradeLimits.of(new double[] {1, 0.5}));
    }

    @Test
    void badLimitsAreRefusedWithTheReason() {
        assertReason("", "empty");
        assertReason("S:1.5, A:1.2, B:0.9, C:0.6", "no D limit");
        assertReason("S:1.5, A:1.2, B:0.9, C:0.6, D:0.3, S:2", "S twice");
        assertReason("S:1.5, A:1.2, B:0.9, C:0.6, E:0.3", "'E' is not one of S, A, B, C, D");
        assertReason("S:1.5, A:1.2, B:0.9, C:0.6, D:low", "'low' of D is not a number");
        assertReason("S:1.5, A:1.2, B:0.9, C:0.6, D0.3", "'D0.3' is not grade:weight");
        assertReason("S:1.5, A:1.2, B:0.9, C:0.6, D:0", "D limit 0.0 is not a number above 0");
        assertReason("S:1.5, A:1.2, B:1.2, C:0.6, D:0.3", "B limit 1.2 is not below the A limit 1.2");
        assertReason("S:NaN, A:1.2, B:0.9, C:0.6, D:0.3", "S limit NaN is not a number above 0");
        assertThrows(IllegalArgumentException.class, () -> DEFAULTS.limit(ScalingGrade.E));
    }

    private static void assertReason(String text, String reason) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> GradeLimits.parse(text), text);
        assertTrue(error.getMessage().contains(reason), text + ": " + error.getMessage());
    }
}
