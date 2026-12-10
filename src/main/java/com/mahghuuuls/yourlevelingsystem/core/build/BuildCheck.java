package com.mahghuuuls.yourlevelingsystem.core.build;

/**
 * The outcome of a staging step or of the check before Apply. Every value except {@link #OK} means
 * nothing changed. The order of the values is part of the network protocol: append only once released (before the first release, values were removed with the respec trial).
 */
public enum BuildCheck {
    OK,
    /** The build would use more points than the player's current budget. */
    OVER_BUDGET,
    /** The attribute is not in the server's attribute list. */
    UNKNOWN_ATTRIBUTE,
    /** The build would take back applied points; only a respec may do that. */
    REMOVES_APPLIED_POINTS,
    /** The staged build is the applied build. */
    NOTHING_TO_APPLY,
    /** A reset or preset load during a cooldown. */
    COOLDOWN,
    /** The player already has the most presets the server allows. */
    PRESET_LIMIT,
    /** The preset name is empty, too long or has characters that cannot be used. */
    PRESET_NAME_INVALID,
    /** Another preset has that name. */
    PRESET_NAME_TAKEN,
    /** No preset has that name. */
    PRESET_NOT_FOUND
}
