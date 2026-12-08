package com.mahghuuuls.yourlevelingsystem.core.weapon;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;

/** The pack's weapon rules and the bonus curve they share. */
public final class WeaponRules {

    private final WeaponBonusCurve curve;
    private final WeaponRuleIndex index;

    public WeaponRules(WeaponBonusCurve curve, WeaponRuleIndex index) {
        this.curve = curve;
        this.index = index;
    }

    /** The default curve and no rules, so no weapon gets a bonus. */
    public static WeaponRules none() {
        return new WeaponRules(WeaponBonusCurve.defaults(), WeaponRuleIndex.empty());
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
