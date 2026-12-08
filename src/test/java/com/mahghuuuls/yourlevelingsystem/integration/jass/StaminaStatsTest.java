package com.mahghuuuls.yourlevelingsystem.integration.jass;

import com.mahghuuuls.yourlevelingsystem.core.stat.StatIds;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The JASS stat list, the percent unit, the API check, and the per-player totals, without JASS. */
class StaminaStatsTest {

    @Test
    void fourStatsWithValidUniqueIdsAndANameEach() {
        assertEquals(StaminaStats.COUNT, StaminaStats.IDS.size());
        assertEquals(StaminaStats.COUNT, StaminaStats.DISPLAY_NAMES.size());
        assertEquals(StaminaStats.COUNT, new HashSet<String>(StaminaStats.IDS).size());
        for (String id : StaminaStats.IDS) {
            assertTrue(StatIds.isValid(id), id);
            assertEquals("jass", StatIds.provider(id));
        }
        assertEquals("jass:max_stamina", StaminaStats.IDS.get(StaminaStats.MAX_STAMINA));
        assertEquals("jass:stamina_regeneration_percent", StaminaStats.IDS.get(StaminaStats.REGENERATION_PERCENT));
    }

    @Test
    void percentBecomesTheFractionJassUses() {
        assertEquals(0.1, StaminaStats.fraction(10.0), 1e-12);
        assertEquals(-0.25, StaminaStats.fraction(-25.0), 1e-12);
        assertEquals(0.0, StaminaStats.fraction(0.0));
    }

    @Test
    void onlyApiOneIsUsed() {
        assertTrue(StaminaStats.supportedApi("1.2"));
        assertTrue(StaminaStats.supportedApi("1.0"));
        assertTrue(StaminaStats.supportedApi("1"));
        assertFalse(StaminaStats.supportedApi("2.0"));
        assertFalse(StaminaStats.supportedApi("10.1"));
        assertFalse(StaminaStats.supportedApi(""));
        assertFalse(StaminaStats.supportedApi(null));
    }

    @Test
    void totalsReportOnlyRealChanges() {
        PlayerTotals totals = new PlayerTotals(StaminaStats.COUNT);
        UUID alex = new UUID(1L, 2L);
        assertTrue(totals.set(alex, StaminaStats.MAX_STAMINA, 15.0));
        assertFalse(totals.set(alex, StaminaStats.MAX_STAMINA, 15.0));
        assertTrue(totals.set(alex, StaminaStats.MAX_STAMINA, 0.0));
        totals.forget(alex);
        assertFalse(totals.known(alex));
    }
}
