package com.mahghuuuls.yourlevelingsystem.server.progression;

/**
 * One online player's remembered vanilla XP total, the part of a custom XP point that the rate has
 * made but not yet granted, and the points of death drop orbs picked up since the last check.
 *
 * <p>Only a rise of the total is new experience. A lower total (death, {@code /xp -<n>L} below level
 * 0, another mod) only moves the remembered value down. Spending levels at an enchanting table or
 * an anvil does not change the vanilla total, so it is never seen here.
 *
 * <p>The XP in a death drop orb was credited when it was first earned. The points of such an orb
 * picked up are held until the next check, where they are taken off the rise; then they are gone.
 */
final class VanillaXpBaseline {

    /** Absorbs the rounding of sums such as 0.1 + 0.1 + ... so ten tenths make one point. */
    private static final double ROUNDING_TOLERANCE = 1e-9;

    private int total;
    private double fraction;
    private long recollected;

    /** @param total the vanilla XP total when the player logged in; nothing earned before counts */
    VanillaXpBaseline(int total) {
        this.total = total;
    }

    /**
     * Remembers the new total and returns the custom XP to grant for it. Called once at the end of
     * each of the player's server ticks; the recollected points held since the last call end here.
     *
     * @return 0 when the total did not rise, or the rise was only recollected death drop points
     */
    long observe(int newTotal, double rate) {
        long held = recollected;
        recollected = 0;
        if (newTotal <= total) {
            total = newTotal;
            return 0;
        }
        long gained = (long) newTotal - total - Math.min(held, (long) newTotal - total);
        total = newTotal;
        if (gained == 0) {
            return 0;
        }
        double exact = gained * rate + fraction;
        long whole = (long) Math.floor(exact + ROUNDING_TOLERANCE);
        fraction = Math.max(0, exact - whole);
        return whole;
    }

    /** The player was replaced by a new entity (respawn, End return); its total is where counting restarts. */
    void restartAt(int newTotal) {
        total = newTotal;
    }

    /** The player picked up a death drop orb holding this many points. */
    void pickedUpDeathDrop(int points) {
        if (points > 0) {
            recollected += points;
        }
    }

    int total() {
        return total;
    }
}
