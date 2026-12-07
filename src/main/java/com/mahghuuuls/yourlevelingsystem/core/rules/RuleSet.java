package com.mahghuuuls.yourlevelingsystem.core.rules;

import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;

/**
 * The validated server settings of one server session. Built once when the server starts; a
 * running server never re-reads its configuration.
 */
public final class RuleSet {

    private final ProgressionRules progression;
    private final boolean sharedProgression;
    private final boolean debugViewEnabled;

    public RuleSet(ProgressionRules progression, boolean sharedProgression, boolean debugViewEnabled) {
        this.progression = progression;
        this.sharedProgression = sharedProgression;
        this.debugViewEnabled = debugViewEnabled;
    }

    public ProgressionRules progression() {
        return progression;
    }

    /** True when the server has one progression pool for every player. */
    public boolean sharedProgression() {
        return sharedProgression;
    }

    public boolean debugViewEnabled() {
        return debugViewEnabled;
    }
}
