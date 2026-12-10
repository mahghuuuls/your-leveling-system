package com.mahghuuuls.yourlevelingsystem.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RespecStatusTest {

    @Test
    void aCooldownShowsItsTimeOtherwiseARespecIsAvailable() {
        assertEquals(RespecStatus.Kind.COOLDOWN, RespecStatus.of(600).kind);
        assertEquals(600, RespecStatus.of(600).ticks);
        assertEquals(RespecStatus.Kind.AVAILABLE, RespecStatus.of(0).kind);
        assertEquals(0, RespecStatus.of(0).ticks);
    }
}
