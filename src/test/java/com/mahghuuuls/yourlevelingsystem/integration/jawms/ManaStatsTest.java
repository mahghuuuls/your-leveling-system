package com.mahghuuuls.yourlevelingsystem.integration.jawms;

import com.mahghuuuls.yourlevelingsystem.core.stat.StatIds;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The JAWMS stat list, the unit rules, and the per-player totals, without JAWMS. */
class ManaStatsTest {

    @Test
    void twelveStatsWithValidUniqueIdsAndANameEach() {
        List<String> ids = ManaStats.ids();
        assertEquals(ManaStats.COUNT, ids.size());
        assertEquals(12, ids.size());
        assertEquals(ids.size(), new HashSet<String>(ids).size());
        for (String id : ids) {
            assertTrue(StatIds.isValid(id), id);
            assertEquals("jawms", StatIds.provider(id));
        }
        assertEquals("jawms:max_mana", ids.get(ManaStats.MAX_MANA));
        assertEquals("jawms:max_mana_percent", ids.get(ManaStats.MAX_MANA_PERCENT));
        assertEquals("jawms:mana_regeneration", ids.get(ManaStats.REGENERATION));
        assertEquals("jawms:mana_regeneration_percent", ids.get(ManaStats.REGENERATION_PERCENT));
        assertEquals("jawms:spell_efficiency", ids.get(ManaStats.SPELL_EFFICIENCY));
        assertEquals("jawms:fire_spell_efficiency", ids.get(ManaStats.FIRST_ELEMENT_EFFICIENCY));
        assertEquals("jawms:healing_spell_efficiency", ids.get(ManaStats.COUNT - 1));
        assertEquals(ManaStats.COUNT, ManaStats.displayNames().size());
        assertEquals("Fire Spell Efficiency", ManaStats.displayNames().get(ManaStats.FIRST_ELEMENT_EFFICIENCY));
    }

    @Test
    void flatMaximumIsRoundedToAWholeNumber() {
        double[] totals = new double[ManaStats.COUNT];
        totals[ManaStats.MAX_MANA] = 20.0;
        assertEquals(20, ManaStats.flatMaximum(totals));
        totals[ManaStats.MAX_MANA] = 7.5;
        assertEquals(8, ManaStats.flatMaximum(totals));
        totals[ManaStats.MAX_MANA] = -2.4;
        assertEquals(-2, ManaStats.flatMaximum(totals));
    }

    @Test
    void aPercentTotalIsAnIncreaseOrABoundedReductionAndEfficiencyIsNotNegative() {
        assertEquals(15.0, ManaStats.increase(15.0));
        assertEquals(0.0, ManaStats.reduction(15.0));
        assertEquals(0.0, ManaStats.increase(-15.0));
        assertEquals(15.0, ManaStats.reduction(-15.0));
        assertEquals(100.0, ManaStats.reduction(-150.0));
        assertEquals(0.0, ManaStats.increase(0.0) + ManaStats.reduction(0.0));
        assertEquals(3.0, ManaStats.efficiency(3.0));
        assertEquals(0.0, ManaStats.efficiency(-3.0));
    }

    @Test
    void totalsReportOnlyRealChangesAndAreForgottenAtLogout() {
        PlayerTotals totals = new PlayerTotals(ManaStats.COUNT);
        UUID alex = new UUID(1L, 2L);
        assertFalse(totals.known(alex));
        assertArrayEquals(new double[ManaStats.COUNT], totals.get(alex));
        assertTrue(totals.set(alex, ManaStats.MAX_MANA, 0.0), "the first set makes the player known");
        assertTrue(totals.known(alex));
        assertFalse(totals.set(alex, ManaStats.MAX_MANA, 0.0));
        assertTrue(totals.set(alex, ManaStats.MAX_MANA, 20.0));
        assertFalse(totals.set(alex, ManaStats.MAX_MANA, 20.0));
        double[] copy = totals.get(alex);
        copy[ManaStats.MAX_MANA] = 99.0;
        assertEquals(20.0, totals.get(alex)[ManaStats.MAX_MANA], "get returns a copy");
        totals.forget(alex);
        assertFalse(totals.known(alex));
        assertEquals(0.0, totals.get(alex)[ManaStats.MAX_MANA]);
    }
}
