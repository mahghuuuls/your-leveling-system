package com.mahghuuuls.yourlevelingsystem.integration.stealthworks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Stealth points are whole: totals round half up and stay in the int range. */
class StealthPointsTest {

    @Test
    void totalsRoundHalfUp() {
        assertEquals(3, StealthPoints.of(2.5));
        assertEquals(2, StealthPoints.of(2.49));
        assertEquals(-2, StealthPoints.of(-2.5));
        assertEquals(0, StealthPoints.of(0.4));
    }

    @Test
    void hugeTotalsStayInTheIntRange() {
        assertEquals(Integer.MAX_VALUE, StealthPoints.of(1e12));
        assertEquals(Integer.MIN_VALUE, StealthPoints.of(-1e12));
    }

    @Test
    void onlyADeadPlayersInvalidContextIsNotARefusal() {
        assertTrue(StealthPoints.accepted("APPLIED", true));
        assertTrue(StealthPoints.accepted("NO_ACTIVE_CONTRIBUTION", true));
        assertTrue(StealthPoints.accepted("INVALID_CONTEXT", false));
        assertFalse(StealthPoints.accepted("INVALID_CONTEXT", true));
        assertFalse(StealthPoints.accepted("INVALID_OPTIONS", false));
    }
}
