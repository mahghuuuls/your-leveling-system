package com.mahghuuuls.yourlevelingsystem.integration.stealthworks;

/** Stealthworks counts whole stealth points: a total is rounded, halves up. Plain Java. */
public final class StealthPoints {

    /** The stat ID packs map attributes to. */
    public static final String STAT_ID = "stealthworks:stealth_points";

    private StealthPoints() {
    }

    /** The whole points for a stat total, limited to the range of an int. */
    public static int of(double total) {
        long rounded = Math.round(total);
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, rounded));
    }
}
