package com.mahghuuuls.yourlevelingsystem.server.stat;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnapshotThrottleTest {

    private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID SAM = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    @Test
    void aRequestInsideTheWindowIsAnsweredWhenTheWindowEndsAndOnlyOnce() {
        SnapshotThrottle throttle = new SnapshotThrottle(10);
        assertTrue(throttle.request(ALEX, 100));
        assertFalse(throttle.request(ALEX, 103));
        assertFalse(throttle.request(ALEX, 105));
        assertEquals(Collections.emptyList(), throttle.due(109));
        assertEquals(Arrays.asList(ALEX), throttle.due(110));
        assertEquals(Collections.emptyList(), throttle.due(130));
    }

    @Test
    void eachPlayerHasTheirOwnWindowAndALateRequestIsAnsweredAtOnce() {
        SnapshotThrottle throttle = new SnapshotThrottle(10);
        assertTrue(throttle.request(ALEX, 100));
        assertTrue(throttle.request(SAM, 101));
        assertTrue(throttle.request(ALEX, 110));
        assertTrue(throttle.request(ALEX, 50), "a clock behind the last answer starts a new window");
    }

    @Test
    void entriesAreDroppedAfterTheWindowAndAtLogout() {
        SnapshotThrottle throttle = new SnapshotThrottle(10);
        throttle.request(ALEX, 100);
        throttle.request(SAM, 100);
        throttle.request(SAM, 102);
        throttle.forget(SAM);
        assertEquals(Collections.emptyList(), throttle.due(120));
        assertEquals(0, throttle.tracked());
    }
}
