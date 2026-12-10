package com.mahghuuuls.yourlevelingsystem.core.respec;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RespecStateTest {

    private static final long COOLDOWN = 36000;

    @Test
    void withNoCooldownARespecIsAllowed() {
        assertEquals(RespecState.Phase.NONE, RespecState.NONE.phase(500));
        assertTrue(RespecState.NONE.respecAllowed(500));
        assertEquals(0, RespecState.NONE.cooldownTicksLeft(500));
    }

    @Test
    void anAppliedRespecStartsTheCooldownAtOnceWithTheFullLength() {
        RespecState state = RespecState.NONE.afterRespec(1000, COOLDOWN);
        assertEquals(RespecState.Phase.COOLDOWN, state.phase(1000));
        assertEquals(COOLDOWN, state.cooldownTicksLeft(1000));
        assertFalse(state.respecAllowed(1000));
    }

    @Test
    void timeLeftCountsServerTicksWhateverHappensInBetween() {
        RespecState state = RespecState.NONE.afterRespec(1000, COOLDOWN);
        // 3 minutes later, for example while the player was offline on a running server.
        assertEquals(COOLDOWN - 3600, state.cooldownTicksLeft(1000 + 3600));
    }

    @Test
    void thePhaseChangesExactlyWhenTheCooldownEnds() {
        RespecState state = RespecState.NONE.afterRespec(1000, COOLDOWN);
        assertFalse(state.phaseChangesAt(1000 + COOLDOWN - 1));
        assertTrue(state.phaseChangesAt(1000 + COOLDOWN));
        assertFalse(state.phaseChangesAt(1000 + COOLDOWN + 1));
        assertFalse(RespecState.NONE.phaseChangesAt(0));
        assertFalse(RespecState.NONE.phaseChangesAt(500));
    }

    @Test
    void theCooldownEndsAndARespecIsAllowedAgain() {
        RespecState state = RespecState.NONE.afterRespec(1000, COOLDOWN);
        long end = 1000 + COOLDOWN;
        assertEquals(RespecState.Phase.COOLDOWN, state.phase(end - 1));
        assertEquals(RespecState.Phase.NONE, state.phase(end));
        assertTrue(state.respecAllowed(end));
        assertSame(RespecState.NONE, state.settled(end));
        assertSame(state, state.settled(end - 1));
    }

    @Test
    void aRespecDuringACooldownIsAnError() {
        RespecState cooldown = RespecState.NONE.afterRespec(1000, COOLDOWN);
        assertThrows(IllegalStateException.class, () -> cooldown.afterRespec(2000, COOLDOWN));
    }

    @Test
    void aZeroCooldownLeavesNoTimer() {
        RespecState state = RespecState.NONE.afterRespec(1000, 0);
        assertSame(RespecState.NONE, state);
        assertTrue(state.respecAllowed(1000));
    }

    @Test
    void endsNearTheLargestClockValueStopThereInsteadOfWrapping() {
        RespecState state = RespecState.NONE.afterRespec(Long.MAX_VALUE - 10, COOLDOWN);
        assertEquals(Long.MAX_VALUE, state.cooldownEnd());
        assertEquals(RespecState.Phase.COOLDOWN, state.phase(Long.MAX_VALUE - 10));
    }
}
