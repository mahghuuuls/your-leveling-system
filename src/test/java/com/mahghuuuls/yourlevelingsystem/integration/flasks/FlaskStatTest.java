package com.mahghuuuls.yourlevelingsystem.integration.flasks;

import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit changes between this mod's stat totals and the Everfilling Flasks attributes. */
class FlaskStatTest {

    private static final FlaskStats.Spec HEALING = FlaskStats.SPECS.get(0);
    private static final FlaskStats.Spec CHARGES = FlaskStats.SPECS.get(4);

    @Test
    void theFiveStatsNameTheFlaskAttributesAndOnlyMaxChargesIsWhole() {
        assertEquals(5, FlaskStats.SPECS.size());
        String[] attributes = {"healing", "drinkSpeed", "hitThreshold", "rechargeSpeed", "maxCharges"};
        for (int i = 0; i < attributes.length; i++) {
            assertEquals("everfillingflasks." + attributes[i], FlaskStats.SPECS.get(i).attributeName());
            assertTrue(FlaskStats.SPECS.get(i).id().startsWith("everfillingflasks:"));
            assertEquals(i == 4, FlaskStats.SPECS.get(i).whole());
        }
    }

    @Test
    void aPercentTotalIsAFractionOfTheBaseAndChargesRoundHalfUp() {
        assertEquals(0.05, FlaskStats.amount(HEALING, 5), 1e-12);
        assertEquals(-0.2, FlaskStats.amount(HEALING, -20), 1e-12);
        assertEquals(2.0, FlaskStats.amount(CHARGES, 1.5), 0);
        assertEquals(1.0, FlaskStats.amount(CHARGES, 1.49), 0);
        assertEquals(-1.0, FlaskStats.amount(CHARGES, -1.5), 0);
    }

    @Test
    void thePreviewAsksTheAttributeForAmountsInItsOwnUnit() {
        FlaskStat stat = new FlaskStat(HEALING, null);
        PreviewTotals totals = PreviewTotals.of(HEALING.id(), Collections.singletonMap(HEALING.id(), 10.0),
                Collections.singletonMap(HEALING.id(), 25.0));
        PreviewTotals amounts = stat.amounts(totals);
        assertEquals(0.10, amounts.currentTotal(), 1e-12);
        assertEquals(0.25, amounts.proposedTotal(), 1e-12);
    }

    @Test
    void aPercentStatShowsItsChangeFromBaseAndChargesShowWhole() {
        StatPreview percent = FlaskStat.shown(HEALING, StatPreview.of(PreviewMode.EXACT_TOTAL, 1.1, 1.25));
        assertEquals(PreviewMode.EXACT_TOTAL, percent.mode());
        assertEquals(10.0, percent.live(), 1e-9);
        assertEquals(25.0, percent.proposed(), 1e-9);
        assertEquals(FlaskStat.PERCENT_VALUE_NAME, percent.valueName());
        StatPreview charges = FlaskStat.shown(CHARGES, StatPreview.of(PreviewMode.EXACT_TOTAL, 0.4, 2.6));
        assertEquals(0.0, charges.live(), 0);
        assertEquals(3.0, charges.proposed(), 0);
        assertFalse(charges.valueName().length() > 0);
    }
}
