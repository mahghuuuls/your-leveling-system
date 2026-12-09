package com.mahghuuuls.yourlevelingsystem.core.respec;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RespecStateTest {

    private static final long TRIAL = 12000;
    private static final long COOLDOWN = 36000;
    private static final Allocation STRENGTH = Allocation.of(Collections.singletonMap("strength", 5));
    private static final Allocation DEXTERITY = Allocation.of(Collections.singletonMap("dexterity", 5));

    @Test
    void thePhaseChangesExactlyWhenTheTrialAndTheCooldownEnd() {
        RespecState state = RespecState.NONE.afterRespec(STRENGTH, 1000, TRIAL, COOLDOWN);
        assertFalse(state.phaseChangesAt(1000 + TRIAL - 1));
        assertTrue(state.phaseChangesAt(1000 + TRIAL));
        assertFalse(state.phaseChangesAt(1000 + TRIAL + 1));
        assertTrue(state.phaseChangesAt(1000 + TRIAL + COOLDOWN));
        assertFalse(state.phaseChangesAt(1000 + TRIAL + COOLDOWN + 1));
        assertFalse(RespecState.NONE.phaseChangesAt(0));
        assertFalse(RespecState.NONE.phaseChangesAt(500));
    }

    @Test
    void withNoTimersARespecIsAllowedAndUndoIsNot() {
        assertEquals(RespecState.Phase.NONE, RespecState.NONE.phase(500));
        assertTrue(RespecState.NONE.respecAllowed(500));
        assertFalse(RespecState.NONE.undoAllowed(500));
        assertEquals(0, RespecState.NONE.trialTicksLeft(500));
        assertEquals(0, RespecState.NONE.cooldownTicksLeft(500));
    }

    @Test
    void aRespecStartsATrialWithTheFullLengthAndTheOldBuildAsUndoTarget() {
        RespecState state = RespecState.NONE.afterRespec(STRENGTH, 1000, TRIAL, COOLDOWN);
        assertEquals(RespecState.Phase.TRIAL, state.phase(1000));
        assertEquals(TRIAL, state.trialTicksLeft(1000));
        assertEquals(STRENGTH, state.undo());
        assertTrue(state.undoAllowed(1000));
        assertEquals(0, state.cooldownTicksLeft(1000));
    }

    @Test
    void timeLeftCountsServerTicksWhateverHappensInBetween() {
        RespecState state = RespecState.NONE.afterRespec(STRENGTH, 1000, TRIAL, COOLDOWN);
        // 3 minutes later, for example while the player was offline on a running server.
        assertEquals(TRIAL - 3600, state.trialTicksLeft(1000 + 3600));
    }

    @Test
    void aSecondRespecDuringTheTrialKeepsItsEndAndItsUndoTarget() {
        RespecState first = RespecState.NONE.afterRespec(STRENGTH, 1000, TRIAL, COOLDOWN);
        RespecState second = first.afterRespec(DEXTERITY, 5000, TRIAL, COOLDOWN);
        assertSame(first, second);
        assertEquals(TRIAL - 4000, second.trialTicksLeft(5000));
        assertEquals(STRENGTH, second.undo());
    }

    @Test
    void undoEndsTheTrialAndStartsTheCooldownAtOnce() {
        RespecState trial = RespecState.NONE.afterRespec(STRENGTH, 1000, TRIAL, COOLDOWN);
        RespecState after = trial.afterUndo(2000, COOLDOWN);
        assertEquals(RespecState.Phase.COOLDOWN, after.phase(2000));
        assertEquals(COOLDOWN, after.cooldownTicksLeft(2000));
        assertFalse(after.respecAllowed(2000));
        assertFalse(after.undoAllowed(2000));
        assertNull(after.undo());
    }

    @Test
    void aTrialThatRunsOutKeepsTheBuildAndTheCooldownFollowsWithNoUndo() {
        RespecState state = RespecState.NONE.afterRespec(STRENGTH, 1000, TRIAL, COOLDOWN);
        long end = 1000 + TRIAL;
        assertEquals(RespecState.Phase.TRIAL, state.phase(end - 1));
        assertEquals(RespecState.Phase.COOLDOWN, state.phase(end));
        assertFalse(state.undoAllowed(end));
        assertEquals(COOLDOWN, state.cooldownTicksLeft(end));
        assertFalse(state.respecAllowed(end));
    }

    @Test
    void theCooldownEndsAndEverythingIsAllowedAgain() {
        RespecState state = RespecState.NONE.afterRespec(STRENGTH, 1000, TRIAL, COOLDOWN);
        long cooldownEnd = 1000 + TRIAL + COOLDOWN;
        assertEquals(RespecState.Phase.COOLDOWN, state.phase(cooldownEnd - 1));
        assertEquals(RespecState.Phase.NONE, state.phase(cooldownEnd));
        assertTrue(state.respecAllowed(cooldownEnd));
        assertSame(RespecState.NONE, state.settled(cooldownEnd));
        assertSame(state, state.settled(cooldownEnd - 1));
    }

    @Test
    void aRespecDuringACooldownIsAnError() {
        RespecState cooldown = RespecState.NONE.afterRespec(STRENGTH, 1000, TRIAL, COOLDOWN).afterUndo(2000, COOLDOWN);
        assertThrows(IllegalStateException.class, () -> cooldown.afterRespec(DEXTERITY, 2001, TRIAL, COOLDOWN));
    }

    @Test
    void undoWithoutATrialIsAnError() {
        assertThrows(IllegalStateException.class, () -> RespecState.NONE.afterUndo(10, COOLDOWN));
    }

    @Test
    void aZeroLengthTrialOffersNoUndoAndStartsTheCooldownAtOnce() {
        RespecState state = RespecState.NONE.afterRespec(STRENGTH, 1000, 0, COOLDOWN);
        assertNull(state.undo());
        assertEquals(RespecState.Phase.COOLDOWN, state.phase(1000));
        assertEquals(COOLDOWN, state.cooldownTicksLeft(1000));
    }

    @Test
    void zeroTrialAndZeroCooldownLeaveNoTimer() {
        RespecState state = RespecState.NONE.afterRespec(STRENGTH, 1000, 0, 0);
        assertEquals(RespecState.Phase.NONE, state.phase(1000));
        assertTrue(state.respecAllowed(1000));
    }

    @Test
    void endsNearTheLargestClockValueStopThereInsteadOfWrapping() {
        RespecState state = RespecState.NONE.afterRespec(STRENGTH, Long.MAX_VALUE - 10, TRIAL, COOLDOWN);
        assertEquals(Long.MAX_VALUE, state.trialEnd());
        assertEquals(Long.MAX_VALUE, state.cooldownEnd());
        assertEquals(RespecState.Phase.TRIAL, state.phase(Long.MAX_VALUE - 10));
    }
}
