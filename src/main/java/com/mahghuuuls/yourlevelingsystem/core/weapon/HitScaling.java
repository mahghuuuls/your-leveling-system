package com.mahghuuuls.yourlevelingsystem.core.weapon;

/**
 * What a weapon does to one hit: the damage multiplier, the attribute bonus in percent, and
 * whether an unmet requirement replaced the bonus with the requirement penalty. Immutable.
 */
public final class HitScaling {

    private final double multiplier;
    private final double bonusPercent;
    private final boolean penalized;

    private HitScaling(double multiplier, double bonusPercent, boolean penalized) {
        this.multiplier = multiplier;
        this.bonusPercent = bonusPercent;
        this.penalized = penalized;
    }

    /** A hit with the requirements met and {@code percent} attribute bonus. */
    public static HitScaling bonus(double percent) {
        return new HitScaling(1 + percent / 100, percent, false);
    }

    /** A hit with a missed requirement: no bonus, damage times {@code penalty}. */
    public static HitScaling penalty(double penalty) {
        return new HitScaling(penalty, 0, true);
    }

    /** The factor the hit's damage is multiplied by. */
    public double multiplier() {
        return multiplier;
    }

    /** The attribute bonus in percent; 0 when penalized. */
    public double bonusPercent() {
        return bonusPercent;
    }

    /** True when the player misses a requirement of the weapon. */
    public boolean penalized() {
        return penalized;
    }

    /** True when the hit's damage changes. */
    public boolean changesDamage() {
        return multiplier != 1.0;
    }
}
