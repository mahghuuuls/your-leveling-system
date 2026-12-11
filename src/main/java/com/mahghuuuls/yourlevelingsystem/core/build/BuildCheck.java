package com.mahghuuuls.yourlevelingsystem.core.build;

/**
 * The outcome of a staging step or of the check before Apply. Every value except {@link #OK} means
 * nothing changed. The order of the values is part of the network protocol: append only once released (before the first release, values were removed with the respec trial and presets).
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
    /** A respec during a cooldown. */
    COOLDOWN,
    /** There is no build slot with that number. */
    NO_SUCH_SLOT
}
