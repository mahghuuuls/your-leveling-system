package com.mahghuuuls.yourlevelingsystem.core.weapon;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.rules.Defaults;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** The pack's weapon rules, the bonus curve they share and the penalty for an unmet requirement. */
public final class WeaponRules {

    private final WeaponBonusCurve curve;
    private final WeaponRuleIndex index;
    private final double requirementPenalty;

    /** Rules with the default requirement penalty. */
    public WeaponRules(WeaponBonusCurve curve, WeaponRuleIndex index) {
        this(curve, index, Defaults.WEAPON_REQUIREMENT_PENALTY);
    }

    /** @param requirementPenalty the damage multiplier of a hit with an unmet requirement, at least 0 */
    public WeaponRules(WeaponBonusCurve curve, WeaponRuleIndex index, double requirementPenalty) {
        this.curve = curve;
        this.index = index;
        this.requirementPenalty = requirementPenalty;
    }

    /** The default curve and no rules, so no weapon gets a bonus. */
    public static WeaponRules none() {
        return new WeaponRules(WeaponBonusCurve.defaults(), WeaponRuleIndex.empty());
    }

    /** The damage multiplier of a hit with an unmet requirement. */
    public double requirementPenalty() {
        return requirementPenalty;
    }

    /**
     * What a weapon with {@code rule} does to a hit by a player with the {@code applied} build: the
     * requirement penalty and no bonus when a requirement is missed, else the bonus.
     */
    public HitScaling hit(WeaponRule rule, Allocation applied) {
        if (!rule.meetsRequirements(applied)) {
            return HitScaling.penalty(requirementPenalty);
        }
        return HitScaling.bonus(bonusPercent(rule, applied));
    }

    public WeaponBonusCurve curve() {
        return curve;
    }

    public WeaponRuleIndex index() {
        return index;
    }

    /** Damage bonus in percent of a weapon with {@code rule} for a player with the {@code applied} build. */
    public double bonusPercent(WeaponRule rule, Allocation applied) {
        return curve.bonusPercent(rule.weightedPoints(applied));
    }

    /**
     * The bonus of a weapon with {@code rule} split by attribute, in the rule's order. Each
     * attribute gets the share of the total that its weighted points have, so the parts add up to
     * {@link #bonusPercent} also above the soft cap. An attribute with no points has 0.
     */
    public Map<String, Double> shares(WeaponRule rule, Allocation build) {
        double weighted = rule.weightedPoints(build);
        double total = curve.bonusPercent(weighted);
        Map<String, Double> result = new LinkedHashMap<String, Double>();
        for (Map.Entry<String, Double> entry : rule.weights().entrySet()) {
            double own = build.points(entry.getKey()) * entry.getValue();
            result.put(entry.getKey(), weighted > 0 ? total * own / weighted : 0.0);
        }
        return Collections.unmodifiableMap(result);
    }

    /**
     * The bonus one more point in {@code attributeId} adds to a weapon with {@code rule}, starting
     * from {@code build}, and its tier; null when the rule does not name the attribute.
     */
    public NextPointGain nextPoint(WeaponRule rule, Allocation build, String attributeId) {
        double weight = rule.weight(attributeId);
        if (weight <= 0) {
            return null;
        }
        double from = rule.weightedPoints(build);
        double to = from + weight;
        return new NextPointGain(curve.bonusPercent(to) - curve.bonusPercent(from), curve.tier(from, to));
    }
}
