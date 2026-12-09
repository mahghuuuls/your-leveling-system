package com.mahghuuuls.yourlevelingsystem.integration.critworks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Critworks' crit formula, with the examples of its API documentation. */
class CritPreviewTest {

    @Test
    void chanceScalesTheBaseThenAddsAndStaysBetweenZeroAndHundred() {
        assertEquals(5 * 1.5 + 2, CritPreview.chance(5, 50, 2), 1e-9);
        assertEquals(100, CritPreview.chance(80, 50, 10), 1e-9);
        assertEquals(0, CritPreview.chance(5, 0, -10), 1e-9);
    }

    @Test
    void multiplierScalesTheBonusAboveOneThenAddsAndStaysBetweenOneAndTheCap() {
        assertEquals(1 + 0.5 * 1.2 + 0.1, CritPreview.multiplier(1.5, 20, 0.1, 10), 1e-9);
        assertEquals(3, CritPreview.multiplier(2.5, 100, 0, 3), 1e-9);
        assertEquals(1, CritPreview.multiplier(1.5, 0, -2, 10), 1e-9);
    }
}
