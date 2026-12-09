package com.mahghuuuls.yourlevelingsystem.core.weapon;

/** How much of a point's weapon gain the player gets: all of it, or less because of the soft cap. */
public enum GainTier {
    /** The point gains the full percent per weighted point. */
    FULL,
    /** Some or all of the point's weighted points are above the soft cap threshold and gain less. */
    REDUCED
}
