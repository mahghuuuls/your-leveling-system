package com.mahghuuuls.yourlevelingsystem.api.stat;

/**
 * What the numbers of a {@link StatPreview} mean, so the altar can label them. The order is part of
 * the network protocol: new modes are added at the end.
 */
public enum PreviewMode {

    /** The stat's whole value, with every source included. */
    EXACT_TOTAL,

    /** Only this mod's contribution: the stat's whole value cannot be predicted. */
    CONTRIBUTION_ONLY,

    /** The value of an entity attribute that other mods use as a multiplier, not a final value. */
    ATTRIBUTE_MULTIPLIER,

    /** The stat's whole value for the item the player holds now; another item gives other values. */
    WITH_CURRENT_WEAPON
}
