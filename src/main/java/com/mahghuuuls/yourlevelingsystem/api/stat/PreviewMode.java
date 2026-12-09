package com.mahghuuuls.yourlevelingsystem.api.stat;

/**
 * What the numbers of a {@link StatPreview} mean, so the altar can label them. The altar view sends a
 * mode by its name, so a mode is never renamed or removed; new modes may be added.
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
