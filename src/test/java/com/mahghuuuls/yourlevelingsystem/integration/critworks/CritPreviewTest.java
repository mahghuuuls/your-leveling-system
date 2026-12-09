package com.mahghuuuls.yourlevelingsystem.integration.critworks;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Critworks' crit formula, with the examples of its API documentation. */
class CritPreviewTest {

    @Test
    void chanceScalesTheBaseThenAddsAndStaysBetweenZeroAndHundred() {
        assertEquals(5 * 1.5 + 2, CritPreview.chance(5, 50, 2), 1e-9);
        assertEquals(100, CritPreview.chance(80, 50, 10), 1e-9);
        assertEquals(0, CritPreview.chance(5, 0, -10), 1e-9);
    }

    @Test
    void multiplierScalesTheBonusAboveOneThenAddsAndStaysBetweenOneAndTheCap() {
        assertEquals(1 + 0.5 * 1.2 + 0.1, CritPreview.multiplier(1.5, 20, 0.1, 10), 1e-9);
        assertEquals(3, CritPreview.multiplier(2.5, 100, 0, 3), 1e-9);
        assertEquals(1, CritPreview.multiplier(1.5, 0, -2, 10), 1e-9);
    }

    @Test
    void thisModsShareIsReplacedAndOtherSourcesStay() {
        Map<CritBonus, Double> counted = amounts(15, 2, 0, 0.1);   // ours: 10, 0, 0, 0.1; another source: 5, 2
        Map<CritBonus, Double> oursNow = amounts(10, 0, 0, 0.1);
        Map<CritBonus, Double> proposed = amounts(20, 1, 0, 0);
        EnumMap<CritBonus, Double> totals = CritPreview.replaced(counted, oursNow, proposed);
        assertEquals(25, totals.get(CritBonus.INCREASED_CHANCE), 1e-9);
        assertEquals(3, totals.get(CritBonus.ADDITIONAL_CHANCE), 1e-9);
        assertEquals(0, totals.get(CritBonus.ADDITIONAL_DAMAGE), 1e-9);
    }

    @Test
    void aBonusMissingFromAMapCountsAsZero() {
        Map<CritBonus, Double> counted = new EnumMap<CritBonus, Double>(CritBonus.class);
        counted.put(CritBonus.INCREASED_DAMAGE, 50.0);
        EnumMap<CritBonus, Double> totals = CritPreview.replaced(counted, new EnumMap<CritBonus, Double>(CritBonus.class),
                Collections.singletonMap(CritBonus.ADDITIONAL_DAMAGE, 0.2));
        assertEquals(50, totals.get(CritBonus.INCREASED_DAMAGE), 1e-9);
        assertEquals(0.2, totals.get(CritBonus.ADDITIONAL_DAMAGE), 1e-9);
        assertEquals(0, totals.get(CritBonus.INCREASED_CHANCE), 1e-9);
    }

    @Test
    void aChanceBonusShowsTheChanceAndADamageBonusTheMultiplier() {
        Map<CritBonus, Double> totals = amounts(10, 1, 20, 0.1);
        double chance = 20 * 1.1 + 1;
        double damage = 1 + 0.5 * 1.2 + 0.1;
        assertEquals(chance, CritPreview.finalValue(CritBonus.INCREASED_CHANCE, 20, 1.5, Double.POSITIVE_INFINITY, totals), 1e-9);
        assertEquals(chance, CritPreview.finalValue(CritBonus.ADDITIONAL_CHANCE, 20, 1.5, Double.POSITIVE_INFINITY, totals), 1e-9);
        assertEquals(damage, CritPreview.finalValue(CritBonus.INCREASED_DAMAGE, 20, 1.5, Double.POSITIVE_INFINITY, totals), 1e-9);
        assertEquals(1.6, CritPreview.finalValue(CritBonus.ADDITIONAL_DAMAGE, 20, 1.5, 1.6, totals), 1e-9);
    }

    @Test
    void everyBonusHasAUniqueCritworksStatId() {
        java.util.Set<String> ids = new java.util.HashSet<String>();
        for (CritBonus bonus : CritBonus.values()) {
            assertTrue(bonus.id().startsWith("critworks:"), bonus.id());
            assertTrue(ids.add(bonus.id()), bonus.id());
        }
    }

    private static Map<CritBonus, Double> amounts(double increasedChance, double additionalChance, double increasedDamage,
            double additionalDamage) {
        Map<CritBonus, Double> amounts = new EnumMap<CritBonus, Double>(CritBonus.class);
        amounts.put(CritBonus.INCREASED_CHANCE, increasedChance);
        amounts.put(CritBonus.ADDITIONAL_CHANCE, additionalChance);
        amounts.put(CritBonus.INCREASED_DAMAGE, increasedDamage);
        amounts.put(CritBonus.ADDITIONAL_DAMAGE, additionalDamage);
        return amounts;
    }
}
