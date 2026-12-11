package com.mahghuuuls.yourlevelingsystem.core.weapon;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.rules.Defaults;

/**
 * The pack's weapon rules, the bonus curve they share, the penalty for an unmet requirement and the
 * limits of the scaling grades.
 */
public final class WeaponRules {

    private final WeaponBonusCurve curve;
    private final WeaponRuleIndex index;
    private final double requirementPenalty;
    private final GradeLimits gradeLimits;

    /**
     * @param requirementPenalty the damage multiplier of a hit with an unmet requirement, at least 0
     * @param gradeLimits        the smallest weight of each scaling grade
     */
    public WeaponRules(WeaponBonusCurve curve, WeaponRuleIndex index, double requirementPenalty, GradeLimits gradeLimits) {
        this.curve = curve;
        this.index = index;
        this.requirementPenalty = requirementPenalty;
        this.gradeLimits = gradeLimits;
    }

    /** The default curve, penalty and grade limits and no rules, so no weapon gets a bonus. */
    public static WeaponRules none() {
        return new WeaponRules(WeaponBonusCurve.defaults(), WeaponRuleIndex.empty(), Defaults.WEAPON_REQUIREMENT_PENALTY,
                GradeLimits.defaults());
    }

    /** The smallest weight of each scaling grade. */
    public GradeLimits gradeLimits() {
        return gradeLimits;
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
}
