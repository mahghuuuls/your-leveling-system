package com.mahghuuuls.yourlevelingsystem.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RespecStatusTest {

    @Test
    void aTrialShowsFirstThenACooldownThenAvailable() {
        assertEquals(RespecStatus.Kind.TRIAL, RespecStatus.of(200, 0).kind);
        assertEquals(200, RespecStatus.of(200, 0).ticks);
        assertEquals(RespecStatus.Kind.COOLDOWN, RespecStatus.of(0, 600).kind);
        assertEquals(600, RespecStatus.of(0, 600).ticks);
        assertEquals(RespecStatus.Kind.AVAILABLE, RespecStatus.of(0, 0).kind);
        assertEquals(RespecStatus.Kind.TRIAL, RespecStatus.of(200, 600).kind);
    }
}
