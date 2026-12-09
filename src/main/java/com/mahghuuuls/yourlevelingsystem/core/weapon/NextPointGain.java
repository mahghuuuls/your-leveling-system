package com.mahghuuuls.yourlevelingsystem.core.weapon;

/** The weapon bonus one more point in an attribute adds, and its gain tier. Immutable. */
public final class NextPointGain {

    private final double percent;
    private final GainTier tier;

    public NextPointGain(double percent, GainTier tier) {
        this.percent = percent;
        this.tier = tier;
    }

    /** Percent points of weapon bonus the next point adds; at least 0. */
    public double percent() {
        return percent;
    }

    public GainTier tier() {
        return tier;
    }

    @Override
    public String toString() {
        return percent + "% " + tier;
    }
}
