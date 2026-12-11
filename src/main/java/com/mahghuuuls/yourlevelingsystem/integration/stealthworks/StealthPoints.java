package com.mahghuuuls.yourlevelingsystem.integration.stealthworks;

/**
 * The Stealthworks stat's ID, its rounding to whole stealth points (halves up) and which answers to a
 * contribution count as refused. Plain Java.
 */
public final class StealthPoints {

    /** The stat ID packs map attributes to. */
    public static final String STAT_ID = "stealthworks:stealth_points";

    private StealthPoints() {
    }

    /**
     * True when Stealthworks' answer to a contribution is not a refusal: it was applied, there was
     * nothing to remove, or the player is dead (Stealthworks takes no contribution then; the respawn
     * refresh sets it). {@code outcome} is the name of the {@code StealthworksApi.Outcome}: a name,
     * not the enum, so this check runs in unit tests, which do not have Stealthworks. An answer
     * Stealthworks adds or renames counts as a refusal, which turns the stat off with a warning.
     */
    public static boolean accepted(String outcome, boolean alive) {
        return "APPLIED".equals(outcome) || "NO_ACTIVE_CONTRIBUTION".equals(outcome)
                || ("INVALID_CONTEXT".equals(outcome) && !alive);
    }

    /** The whole points for a stat total, limited to the range of an int. */
    public static int of(double total) {
        long rounded = Math.round(total);
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, rounded));
    }
}
