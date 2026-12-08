package com.mahghuuuls.yourlevelingsystem.server.progression;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The baseline and delta rule of the vanilla XP mirror, with plain vanilla XP totals. */
class VanillaXpBaselineTest {

    @Test
    void xpHeldAtLoginGivesNothingAndOnlyTheRiseCounts() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(300);
        assertEquals(0, baseline.observe(300, 1.0, 0));
        assertEquals(10, baseline.observe(310, 1.0, 0));
        assertEquals(0, baseline.observe(310, 1.0, 0));
    }

    @Test
    void eachPointCountsOnceOverManyTicks() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        long granted = 0;
        for (int total = 1; total <= 10; total++) {
            granted += baseline.observe(total, 1.0, 0);
            granted += baseline.observe(total, 1.0, 0);
        }
        assertEquals(10, granted);
    }

    @Test
    void aLowerTotalOnlyMovesTheBaselineDown() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(500);
        // Death: the new player entity starts at 0.
        assertEquals(0, baseline.observe(0, 1.0, 0));
        assertEquals(0, baseline.total());
        // Points earned after the loss count from the lower value, not from 500.
        assertEquals(7, baseline.observe(7, 1.0, 0));
    }

    @Test
    void theRateScalesTheGrant() {
        assertEquals(25, new VanillaXpBaseline(0).observe(10, 2.5, 0));
        assertEquals(0, new VanillaXpBaseline(0).observe(10, 0.0, 0));
    }

    @Test
    void fractionsAddUpAcrossRises() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        long granted = 0;
        for (int total = 1; total <= 10; total++) {
            granted += baseline.observe(total, 0.1, 0);
        }
        assertEquals(1, granted);
        assertEquals(1, baseline.observe(13, 0.5, 0));
        assertEquals(1, baseline.observe(14, 0.5, 0));
    }

    @Test
    void aHugeRateSaturatesTheGrantInsteadOfOverflowing() {
        assertEquals(Long.MAX_VALUE, new VanillaXpBaseline(0).observe(Integer.MAX_VALUE, 1e300, 0));
    }

    @Test
    void recollectedDeathOrbsGiveNothing() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(117);
        baseline.addDeathDrop(56, 6000);
        baseline.restartAt(0);
        // The orbs come back in parts, one of them on the new entity's first tick.
        assertEquals(0, baseline.observe(37, 1.0, 10));
        assertEquals(0, baseline.observe(54, 1.0, 20));
        assertEquals(0, baseline.observe(56, 1.0, 30));
        assertEquals(0, baseline.allowance());
        // Points earned after that count again.
        assertEquals(4, baseline.observe(60, 1.0, 40));
    }

    @Test
    void onlyThePartOfARiseAboveTheAllowanceCounts() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        baseline.addDeathDrop(7, 6000);
        assertEquals(3, baseline.observe(10, 1.0, 10));
        assertEquals(0, baseline.allowance());
    }

    @Test
    void theAllowanceEndsWhenTheOrbsWouldHaveDespawned() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        baseline.addDeathDrop(100, 6000);
        assertEquals(10, baseline.observe(10, 1.0, 6000));
        assertEquals(0, baseline.allowance());
    }

    @Test
    void theLevelOneDeathLoopGivesNothingAfterTheFirstEarning() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        long granted = baseline.observe(7, 1.0, 0);
        for (int death = 1; death <= 5; death++) {
            baseline.addDeathDrop(7, death * 100 + 6000);
            baseline.restartAt(0);
            granted += baseline.observe(7, 1.0, death * 100 + 50);
        }
        assertEquals(7, granted);
    }

    @Test
    void anEmptyDropAddsNoAllowance() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        baseline.addDeathDrop(0, 6000);
        assertEquals(5, baseline.observe(5, 1.0, 10));
    }
}
