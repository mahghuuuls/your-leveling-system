package com.mahghuuuls.yourlevelingsystem.core.weapon;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.rules.Defaults;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Weighted points and the bonus curve, with the examples of the requirements. */
class WeaponBonusTest {

    private static final double EPSILON = 1e-9;
    private static final WeaponRules DEFAULTS = WeaponRules.none();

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
    void defaultsWithStrength10AndWeight1GiveTwentyPercent() {
        assertEquals(20.0, DEFAULTS.bonusPercent(rule("strength", 1.0), build("strength", 10)), EPSILON);
    }

    @Test
    void twoWeightedAttributesGiveFifteenWeightedPointsAndThirtyPercent() {
        WeaponRule rule = rule("strength", 1.0, "dexterity", 0.5);
        Allocation applied = build("strength", 10, "dexterity", 10);
        assertEquals(15.0, rule.weightedPoints(applied), EPSILON);
        assertEquals(30.0, DEFAULTS.bonusPercent(rule, applied), EPSILON);
    }

    @Test
    void softCapGivesTheLowerPercentOnlyAboveTheThreshold() {
        WeaponBonusCurve capped = new WeaponBonusCurve(Defaults.WEAPON_BONUS_PER_WEIGHTED_POINT, true,
                Defaults.WEAPON_SOFT_CAP_THRESHOLD, Defaults.WEAPON_BONUS_AFTER_SOFT_CAP);
        assertEquals(50.0, capped.bonusPercent(30.0), EPSILON);
        assertEquals(40.0, capped.bonusPercent(20.0), EPSILON);
        assertEquals(20.0, capped.bonusPercent(10.0), EPSILON);
        assertEquals(60.0, WeaponBonusCurve.defaults().bonusPercent(30.0), EPSILON);
    }

    @Test
    void pointsInAttributesTheRuleDoesNotNameCountForNothing() {
        WeaponRule rule = rule("strength", 1.0);
        assertEquals(0.0, DEFAULTS.bonusPercent(rule, build("luck", 25)), EPSILON);
        assertEquals(0.0, DEFAULTS.bonusPercent(rule, Allocation.empty()), EPSILON);
    }

    private static WeaponRule requiring(String id, int points) {
        Map<String, Double> weights = new LinkedHashMap<String, Double>();
        weights.put("strength", 1.0);
        Map<String, Integer> requirements = new LinkedHashMap<String, Integer>();
        requirements.put(id, points);
        return new WeaponRule("minecraft:iron_sword", weights, requirements);
    }

    @Test
    void aMissedRequirementGivesThePenaltyAndNoBonus() {
        HitScaling hit = DEFAULTS.hit(requiring("strength", 5), build("strength", 4));
        assertTrue(hit.penalized());
        assertEquals(0.5, hit.multiplier(), EPSILON);
        assertEquals(0.0, hit.bonusPercent(), EPSILON);
        assertEquals(5.0, 10 * hit.multiplier(), EPSILON, "a 10 damage hit deals 5 before armor");
        assertEquals("strength 4<5", requiring("strength", 5).missedRequirements(build("strength", 4)));
    }

    @Test
    void aMetRequirementGivesTheNormalBonus() {
        HitScaling hit = DEFAULTS.hit(requiring("strength", 5), build("strength", 5));
        assertFalse(hit.penalized());
        assertEquals(10.0, hit.bonusPercent(), EPSILON);
        assertEquals(1.1, hit.multiplier(), EPSILON);
        assertEquals("", requiring("strength", 5).missedRequirements(build("strength", 5)));
    }

    @Test
    void eachRequirementIsMetAtExactlyItsPoints() {
        WeaponRule rule = requiring("strength", 5);
        assertFalse(rule.meets("strength", build("strength", 4)));
        assertTrue(rule.meets("strength", build("strength", 5)));
        assertTrue(rule.meets("dexterity", build()), "an attribute the rule does not require is met");
    }

    @Test
    void thePenaltyComesFromTheRules() {
        WeaponRules quarter = new WeaponRules(WeaponBonusCurve.defaults(), WeaponRuleIndex.empty(), 0.25, GradeLimits.defaults());
        assertEquals(0.25, quarter.hit(requiring("luck", 1), build("strength", 30)).multiplier(), EPSILON);
    }

    @Test
    void aRuleWithoutRequirementsAndNoPointsChangesNothing() {
        HitScaling hit = DEFAULTS.hit(rule("strength", 1.0), build());
        assertFalse(hit.penalized());
        assertFalse(hit.changesDamage());
    }

    @Test
    void otherWeightsKeepTheMatcherAndRequirements() {
        Map<String, Double> other = new LinkedHashMap<String, Double>();
        other.put("strength", 1.5);
        WeaponRule scaled = requiring("strength", 5).withWeights(other);
        assertEquals("minecraft:iron_sword", scaled.matcher());
        assertEquals("{strength=5}", scaled.requirements().toString());
        assertEquals(15.0, scaled.weightedPoints(build("strength", 10)), EPSILON);
    }
}
