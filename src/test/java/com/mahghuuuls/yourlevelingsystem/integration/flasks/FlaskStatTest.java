package com.mahghuuuls.yourlevelingsystem.integration.flasks;

import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import com.mahghuuuls.yourlevelingsystem.integration.backstabworks.BackstabworksStats;
import com.mahghuuuls.yourlevelingsystem.integration.stealthworks.StealthPoints;
import net.minecraft.entity.player.EntityPlayerMP;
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
    void thePreviewAsksTheAttributeForAmountsInItsOwnUnitAndShowsItsAnswer() {
        Attribute attribute = new Attribute(StatPreview.of(PreviewMode.EXACT_TOTAL, 1.1, 1.25));
        FlaskStat stat = new FlaskStat(HEALING, attribute);
        PreviewTotals totals = PreviewTotals.of(HEALING.id(), Collections.singletonMap(HEALING.id(), 10.0),
                Collections.singletonMap(HEALING.id(), 25.0));
        StatPreview shown = stat.preview(null, totals);
        assertEquals(0.10, attribute.asked.currentTotal(), 1e-12);
        assertEquals(0.25, attribute.asked.proposedTotal(), 1e-12);
        assertEquals(10.0, shown.live(), 1e-9);
        assertEquals(25.0, shown.proposed(), 1e-9);
        assertEquals(FlaskStat.PERCENT_VALUE_NAME, shown.valueName());
    }

    @Test
    void applyGivesTheAttributeTheAmountInItsOwnUnitAndTheStatKeepsItsIdAndName() {
        Attribute attribute = new Attribute(null);
        FlaskStat stat = new FlaskStat(CHARGES, attribute);
        stat.apply(null, 1.5);
        assertEquals(2.0, attribute.applied, 0);
        assertEquals("everfillingflasks:max_charges", stat.id());
        assertEquals("Flask Max Charges", stat.displayName());
    }

    @Test
    void theStatIdsPacksMapToNeverChange() {
        String[] ids = {"everfillingflasks:healing", "everfillingflasks:drink_speed", "everfillingflasks:hit_threshold",
                "everfillingflasks:recharge_speed", "everfillingflasks:max_charges"};
        for (int i = 0; i < ids.length; i++) {
            assertEquals(ids[i], FlaskStats.SPECS.get(i).id());
        }
        assertEquals("backstabworks:backstab_damage", BackstabworksStats.BACKSTAB_DAMAGE_ID);
        assertEquals("backstabworks.backstabDamage", BackstabworksStats.BACKSTAB_DAMAGE_ATTRIBUTE);
        assertEquals("stealthworks:stealth_points", StealthPoints.STAT_ID);
    }

    /** An attribute stat that records what it was given. */
    private static final class Attribute implements Stat {

        private final StatPreview answer;
        private PreviewTotals asked;
        private double applied = Double.NaN;

        Attribute(StatPreview answer) {
            this.answer = answer;
        }

        @Override
        public String id() {
            return CHARGES.id();
        }

        @Override
        public String displayName() {
            return CHARGES.displayName();
        }

        @Override
        public StatKind kind() {
            return StatKind.SPENDABLE;
        }

        @Override
        public void apply(EntityPlayerMP player, double total) {
            applied = total;
        }

        @Override
        public StatPreview preview(EntityPlayerMP player, PreviewTotals totals) {
            asked = totals;
            return answer;
        }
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
