package com.mahghuuuls.yourlevelingsystem.server.progression;

/**
 * One online player's remembered vanilla XP total, and the part of a custom XP point that the rate
 * has made but not yet granted. Only a rise of the total is new experience: a lower total (death,
 * {@code /xp} with a negative amount) only moves the remembered value down. Spending levels at an
 * enchanting table or an anvil does not change the vanilla total, so it is never seen here.
 */
final class VanillaXpBaseline {

    /** Absorbs the rounding of sums such as 0.1 + 0.1 + ... so ten tenths make one point. */
    private static final double ROUNDING_TOLERANCE = 1e-9;

    private int total;
    private double fraction;

    /** @param total the vanilla XP total when the player logged in; nothing earned before counts */
    VanillaXpBaseline(int total) {
        this.total = total;
    }

    /**
     * Remembers the new total and returns the custom XP to grant for it.
     *
     * @return 0 when the total did not rise
     */
    long observe(int newTotal, double rate) {
        if (newTotal <= total) {
            total = newTotal;
            return 0;
        }
        long gained = (long) newTotal - total;
        total = newTotal;
        double exact = gained * rate + fraction;
        long whole = (long) Math.floor(exact + ROUNDING_TOLERANCE);
        if (whole == Long.MAX_VALUE) {
            fraction = 0;
        } else {
            fraction = Math.max(0, exact - whole);
        }
        return whole;
    }

    int total() {
        return total;
    }
}
