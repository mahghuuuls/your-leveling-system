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
    void aHugeRateGivesTheLargestGrantWithoutOverflow() {
        VanillaXpBaseline baseline = new VanillaXpBaseline(0);
        assertEquals(Long.MAX_VALUE, baseline.observe(Integer.MAX_VALUE, 1e300));
        assertEquals(0, baseline.observe(Integer.MAX_VALUE, 1e300));
    }
}
