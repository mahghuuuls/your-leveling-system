package com.mahghuuuls.yourlevelingsystem.core.weapon;

import com.mahghuuuls.yourlevelingsystem.core.rules.Defaults;

/**
 * The pack-wide weapon bonus curve: a percent per weighted point and, with the soft cap on, a
 * different percent for each weighted point above the threshold. Rules set only weights.
 */
public final class WeaponBonusCurve {

    private final double bonusPerWeightedPoint;
    private final boolean softCapEnabled;
    private final double softCapThreshold;
    private final double bonusAfterSoftCap;

    /** All numbers are at least 0. */
    public WeaponBonusCurve(double bonusPerWeightedPoint, boolean softCapEnabled, double softCapThreshold,
            double bonusAfterSoftCap) {
        this.bonusPerWeightedPoint = bonusPerWeightedPoint;
        this.softCapEnabled = softCapEnabled;
        this.softCapThreshold = softCapThreshold;
        this.bonusAfterSoftCap = bonusAfterSoftCap;
    }

    public static WeaponBonusCurve defaults() {
        return new WeaponBonusCurve(Defaults.WEAPON_BONUS_PER_WEIGHTED_POINT, Defaults.WEAPON_SOFT_CAP_ENABLED,
                Defaults.WEAPON_SOFT_CAP_THRESHOLD, Defaults.WEAPON_BONUS_AFTER_SOFT_CAP);
    }

    /** Damage bonus in percent for {@code weightedPoints}; 0 for 0 or fewer points. */
    public double bonusPercent(double weightedPoints) {
        if (weightedPoints <= 0) {
            return 0;
        }
        if (softCapEnabled && weightedPoints > softCapThreshold) {
            return softCapThreshold * bonusPerWeightedPoint + (weightedPoints - softCapThreshold) * bonusAfterSoftCap;
        }
        return weightedPoints * bonusPerWeightedPoint;
    }

    public double bonusPerWeightedPoint() {
        return bonusPerWeightedPoint;
    }

    public boolean softCapEnabled() {
        return softCapEnabled;
    }

    public double softCapThreshold() {
        return softCapThreshold;
    }

    public double bonusAfterSoftCap() {
        return bonusAfterSoftCap;
    }
}
