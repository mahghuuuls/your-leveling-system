package com.mahghuuuls.yourlevelingsystem.api.stat;

/** Whether a pack can map attributes to a stat. */
public enum StatKind {

    /** A mapping target: players change it by spending points. */
    SPENDABLE,

    /** Shown only; a mapping to it is a config error. */
    DISPLAY_ONLY
}
