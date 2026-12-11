package com.mahghuuuls.yourlevelingsystem.core.weapon;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.rules.Defaults;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The weapon bonus split by attribute, and the next point's gain and tier (REQ-043, REQ-046). */
class WeaponGainTest {

    private static final double EPSILON = 1e-9;
    private static final WeaponRules DEFAULTS = WeaponRules.none();
    private static final WeaponRules SOFT_CAP = new WeaponRules(new WeaponBonusCurve(
            Defaults.WEAPON_BONUS_PER_WEIGHTED_POINT, true, Defaults.WEAPON_SOFT_CAP_THRESHOLD,
            Defaults.WEAPON_BONUS_AFTER_SOFT_CAP), WeaponRuleIndex.empty(), Defaults.WEAPON_REQUIREMENT_PENALTY);

    private static Allocation build(Object... idsAndPoints) {
        Map<String, Integer> points = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < idsAndPoints.length; i += 2) {
            points.put((String) idsAndPoints[i], (Integer) idsAndPoints[i + 1]);
        }
        return Allocation.of(points);
    }

    private static WeaponRule rule(Object... idsAndWeights) {
        Map<String, Double> weights = new LinkedHashMap<String, Double>();
        for (int i = 0; i < idsAndWeights.length; i += 2) {
            weights.put((String) idsAndWeights[i], (Double) idsAndWeights[i + 1]);
        }
        return new WeaponRule("minecraft:iron_sword", weights);
    }

    @Test
    void strengthAndDexterityTenWithWeightsOneAndHalfGiveTwentyTenAndThirty() {
        WeaponRule rule = rule("strength", 1.0, "dexterity", 0.5);
        Allocation applied = build("strength", 10, "dexterity", 10);
        Map<String, Double> shares = DEFAULTS.shares(rule, applied);
        assertEquals(20.0, shares.get("strength"), EPSILON);
        assertEquals(10.0, shares.get("dexterity"), EPSILON);
        assertEquals(30.0, DEFAULTS.bonusPercent(rule, applied), EPSILON);
        assertEquals("[strength, dexterity]", shares.keySet().toString());
    }

    @Test
    void sharesAddUpToTheTotalAboveTheSoftCapAndAreZeroWithNoPoints() {
        WeaponRule rule = rule("strength", 1.0, "dexterity", 0.5);
        Allocation applied = build("strength", 20, "dexterity", 10);
        Map<String, Double> shares = SOFT_CAP.shares(rule, applied);
        // 25 weighted points: 20 x 2% + 5 x 1% = 45%, split 20:5.
        assertEquals(45.0, shares.get("strength") + shares.get("dexterity"), EPSILON);
        assertEquals(36.0, shares.get("strength"), EPSILON);
        Map<String, Double> none = SOFT_CAP.shares(rule, build());
        assertEquals(0.0, none.get("strength"), EPSILON);
        assertEquals(0.0, none.get("dexterity"), EPSILON);
    }

    @Test
    void aPointPastTheSoftCapIsReducedAndOneBelowItIsFull() {
        WeaponRule rule = rule("strength", 1.0);
        NextPointGain past = SOFT_CAP.nextPoint(rule, build("strength", 20), "strength");
        assertEquals(1.0, past.percent(), EPSILON);
        assertEquals(GainTier.REDUCED, past.tier());
        NextPointGain below = SOFT_CAP.nextPoint(rule, build("strength", 19), "strength");
        assertEquals(2.0, below.percent(), EPSILON);
        assertEquals(GainTier.FULL, below.tier());
    }

    @Test
    void aPointThatCrossesTheThresholdIsReducedAndGainsTheMixedAmount() {
        WeaponRule rule = rule("dexterity", 1.5);
        // 13 points x 1.5 = 19.5 weighted; one more reaches 21.0: 0.5 at 2% and 1.0 at 1% = +2%.
        NextPointGain crossing = SOFT_CAP.nextPoint(rule, build("dexterity", 13), "dexterity");
        assertEquals(2.0, crossing.percent(), EPSILON);
        assertEquals(GainTier.REDUCED, crossing.tier());
        // A point that ends exactly at the threshold is still full; one starting there is reduced.
        WeaponRule half = rule("dexterity", 0.5);
        assertEquals(GainTier.FULL, SOFT_CAP.nextPoint(half, build("dexterity", 39), "dexterity").tier());
        NextPointGain fromThreshold = SOFT_CAP.nextPoint(half, build("dexterity", 40), "dexterity");
        assertEquals(0.5, fromThreshold.percent(), EPSILON);
        assertEquals(GainTier.REDUCED, fromThreshold.tier());
    }

    @Test
    void withTheSoftCapOffOrAHigherRateAboveItEveryPointIsFull() {
        WeaponRule rule = rule("strength", 1.0);
        NextPointGain off = DEFAULTS.nextPoint(rule, build("strength", 30), "strength");
        assertEquals(2.0, off.percent(), EPSILON);
        assertEquals(GainTier.FULL, off.tier());
        WeaponRules higherAbove = new WeaponRules(new WeaponBonusCurve(2.0, true, 20.0, 3.0), WeaponRuleIndex.empty(), 0.5);
        NextPointGain higher = higherAbove.nextPoint(rule, build("strength", 30), "strength");
        assertEquals(3.0, higher.percent(), EPSILON);
        assertEquals(GainTier.FULL, higher.tier());
    }

    @Test
    void anAttributeTheRuleDoesNotNameHasNoGain() {
        assertNull(SOFT_CAP.nextPoint(rule("strength", 1.0), build("strength", 20), "dexterity"));
        assertEquals(0.0, rule("strength", 1.0).weight("dexterity"), EPSILON);
    }
}
