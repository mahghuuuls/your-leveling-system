package com.mahghuuuls.yourlevelingsystem.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RespecStatusTest {

    @Test
    void aTrialShowsFirstThenACooldownThenAvailable() {
        assertEquals(RespecStatus.Kind.TRIAL, RespecStatus.of(200, 0).kind);
        assertEquals(200, RespecStatus.of(200, 0).ticks);
        assertEquals(RespecStatus.Kind.COOLDOWN, RespecStatus.of(0, 600).kind);
        assertEquals(600, RespecStatus.of(0, 600).ticks);
        assertEquals(RespecStatus.Kind.AVAILABLE, RespecStatus.of(0, 0).kind);
    }

    @Test
    void aTrialCountedDownToZeroHasEndedButNoTrialNeverEnds() {
        assertTrue(RespecStatus.trialEnded(6000, 0));
        assertFalse(RespecStatus.trialEnded(6000, 1));
        assertFalse(RespecStatus.trialEnded(0, 0));
    }
}
