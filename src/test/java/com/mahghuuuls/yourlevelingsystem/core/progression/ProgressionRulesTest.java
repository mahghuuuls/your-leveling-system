package com.mahghuuuls.yourlevelingsystem.core.progression;

import com.mahghuuuls.yourlevelingsystem.core.rules.Defaults;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgressionRulesTest {

    private static ProgressionRules defaults(int maxLevel) {
        return ProgressionRules.formula(Defaults.XP_CURVE_BASE, Defaults.XP_CURVE_GROWTH, Defaults.XP_CURVE_POWER,
                maxLevel, Defaults.STARTING_POINTS, Defaults.POINTS_PER_LEVEL);
    }

    @Test
    void defaultCurveLevels() {
        ProgressionRules rules = defaults(Defaults.MAX_LEVEL);
        assertEquals(1, rules.progress(0).level());
        assertEquals(1, rules.progress(99).level());
        assertEquals(2, rules.progress(100).level());
        assertEquals(2, rules.progress(249).level());
        assertEquals(3, rules.progress(250).level());
        assertEquals(49, rules.progress(63699).level());
        LevelProgress cap = rules.progress(63700);
        assertEquals(50, cap.level());
        assertTrue(cap.atCap());
        assertEquals(63700, rules.totalXpToReach(50));
        assertFalse(rules.progress(63699).atCap());
    }

    @Test
    void progressWithinLevel() {
        LevelProgress progress = defaults(Defaults.MAX_LEVEL).progress(300);
        assertEquals(3, progress.level());
        assertEquals(50, progress.xpIntoLevel());
        assertEquals(200, progress.xpForNextLevel());
    }

    @Test
    void explicitListReplacesTheFormula() {
        ProgressionRules rules = ProgressionRules.explicit(new long[] {10, 20, 30}, 50, 0, 1);
        assertEquals(1, rules.progress(9).level());
        assertEquals(2, rules.progress(10).level());
        assertEquals(2, rules.progress(29).level());
        assertEquals(3, rules.progress(30).level());
        assertEquals(4, rules.progress(60).level());
        assertTrue(rules.progress(60).atCap());
        assertEquals(4, rules.maxLevel());
    }

    @Test
    void explicitListLongerThanTheCapStopsAtTheCap() {
        ProgressionRules rules = ProgressionRules.explicit(new long[] {10, 20, 30}, 2, 0, 1);
        assertEquals(2, rules.maxLevel());
        assertEquals(2, rules.progress(1000).level());
    }

    @Test
    void budgetFollowsTheLevel() {
        ProgressionRules rules = defaults(Defaults.MAX_LEVEL);
        assertEquals(0, rules.progress(0).budget());
        // 100 + 150 + 200 = 450 XP reaches level 4.
        assertEquals(4, rules.progress(450).level());
        assertEquals(3, rules.progress(450).budget());

        ProgressionRules startingTwo = ProgressionRules.formula(100, 50, 1.0, 50, 2, 1);
        assertEquals(2, startingTwo.progress(0).budget());
    }

    @Test
    void xpAboveTheCapIsKeptAndCountsWhenTheCapRises() {
        LevelProgress atFifty = defaults(50).progress(63700 + 1000);
        assertEquals(50, atFifty.level());
        assertEquals(64700, atFifty.totalXp());
        assertEquals(1000, atFifty.xpIntoLevel());
        assertEquals(49, atFifty.budget());

        ProgressionRules raised = defaults(51);
        LevelProgress afterRaise = raised.progress(64700);
        assertEquals(50, afterRaise.level());
        assertEquals(1000, afterRaise.xpIntoLevel());
        assertEquals(2550, afterRaise.xpForNextLevel());
        assertEquals(51, raised.progress(66250).level());
        assertEquals(50, raised.progress(66249).level());
    }

    @Test
    void fractionalPowerRoundsEachStep() {
        // Step from level 3: 100 + 10 x 2^1.5 = 128.28, rounded to 128.
        ProgressionRules rules = ProgressionRules.formula(100, 10, 1.5, 10, 0, 1);
        assertEquals(100 + 110 + 128, rules.totalXpToReach(4));
    }

    @Test
    void veryLargeXpDoesNotOverflow() {
        ProgressionRules steep = ProgressionRules.formula(Integer.MAX_VALUE, Integer.MAX_VALUE, 10.0, 1000, 0, 1);
        assertEquals(Long.MAX_VALUE, steep.totalXpToReach(1000));
        assertTrue(steep.progress(Long.MAX_VALUE).atCap());
    }

    @Test
    void invalidValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> ProgressionRules.formula(0, 50, 1.0, 50, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> ProgressionRules.formula(100, 50, -1.0, 50, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> ProgressionRules.formula(100, 50, 1.0, 0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> ProgressionRules.explicit(new long[] {10, 0}, 50, 0, 1));
    }
}
