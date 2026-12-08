package com.mahghuuuls.yourlevelingsystem.server.progression;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The baseline and delta rule of the vanilla XP mirror, with plain vanilla XP totals. */
class VanillaXpBaselineTest {

    @Test
    void xpHeldAtLoginGivesNothingAndOnlyTheRiseCounts() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(300);
        assertEquals(0, baseline.observe(300, 1.0));
        assertEquals(10, baseline.observe(310, 1.0));
        assertEquals(0, baseline.observe(310, 1.0));
    }

    @Test
    void eachPointCountsOnceOverManyTicks() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        long granted = 0;
        for (int total = 1; total <= 10; total++) {
            granted += baseline.observe(total, 1.0);
            granted += baseline.observe(total, 1.0);
        }
        assertEquals(10, granted);
    }

    @Test
    void aLowerTotalOnlyMovesTheBaselineDown() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(500);
        // Death: the new player entity starts at 0.
        assertEquals(0, baseline.observe(0, 1.0));
        assertEquals(0, baseline.total());
        // Points earned after the loss count from the lower value, not from 500.
        assertEquals(7, baseline.observe(7, 1.0));
    }

    @Test
    void theRateScalesTheGrant() {
        assertEquals(25, new VanillaXpBaseline(0).observe(10, 2.5));
        assertEquals(0, new VanillaXpBaseline(0).observe(10, 0.0));
    }

    @Test
    void fractionsAddUpAcrossRises() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        long granted = 0;
        for (int total = 1; total <= 10; total++) {
            granted += baseline.observe(total, 0.1);
        }
        assertEquals(1, granted);
        assertEquals(1, baseline.observe(13, 0.5));
        assertEquals(1, baseline.observe(14, 0.5));
    }

    @Test
    void aHugeRateSaturatesTheGrantInsteadOfOverflowing() {
        assertEquals(Long.MAX_VALUE, new VanillaXpBaseline(0).observe(Integer.MAX_VALUE, 1e300));
    }

    @Test
    void recollectedDeathOrbsGiveNothing() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(117);
        baseline.restartAt(0);
        // The orbs come back one by one, one of them on the new entity's first tick.
        baseline.pickedUpDeathDrop(37);
        assertEquals(0, baseline.observe(37, 1.0));
        baseline.pickedUpDeathDrop(17);
        assertEquals(0, baseline.observe(54, 1.0));
        baseline.pickedUpDeathDrop(1);
        assertEquals(0, baseline.observe(55, 1.0));
        // Points earned after that count again.
        assertEquals(4, baseline.observe(59, 1.0));
    }

    @Test
    void anOrbPickedUpAfterThePlayersCheckIsTakenOffAtTheNextCheck() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        assertEquals(0, baseline.observe(0, 1.0));
        baseline.pickedUpDeathDrop(7);
        assertEquals(0, baseline.observe(7, 1.0));
    }

    @Test
    void recollectedPointsEndAtTheNextCheckAndDoNotSwallowLaterXp() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        // Mending took the orb's points: the total did not rise.
        baseline.pickedUpDeathDrop(7);
        assertEquals(0, baseline.observe(0, 1.0));
        assertEquals(7, baseline.observe(7, 1.0));
    }

    @Test
    void onlyThePartOfARiseAboveTheRecollectedPointsCounts() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        baseline.pickedUpDeathDrop(7);
        assertEquals(3, baseline.observe(10, 1.0));
    }

    @Test
    void theLevelOneDeathLoopGivesNothingAfterTheFirstEarning() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        long granted = baseline.observe(7, 1.0);
        for (int death = 1; death <= 5; death++) {
            baseline.restartAt(0);
            baseline.pickedUpDeathDrop(7);
            granted += baseline.observe(7, 1.0);
        }
        assertEquals(7, granted);
    }

    @Test
    void aNegativeOrZeroPickupHoldsNothing() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        baseline.pickedUpDeathDrop(-5);
        baseline.pickedUpDeathDrop(0);
        assertEquals(5, baseline.observe(5, 1.0));
    }
}
