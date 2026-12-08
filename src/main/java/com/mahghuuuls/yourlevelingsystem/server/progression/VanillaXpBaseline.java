package com.mahghuuuls.yourlevelingsystem.server.progression;

/**
 * One online player's remembered vanilla XP total, the part of a custom XP point that the rate has
 * made but not yet granted, and the death drop allowance.
 *
 * <p>Only a rise of the total is new experience. A lower total (death, {@code /xp -<n>L} below level
 * 0, another mod) only moves the remembered value down. Spending levels at an enchanting table or
 * an anvil does not change the vanilla total, so it is never seen here.
 *
 * <p>The XP a player drops at death was credited when it was first earned. It becomes an allowance:
 * later rises use it up before anything is granted, so picking the orbs up again gives nothing. The
 * allowance ends when the orbs would have despawned.
 */
final class VanillaXpBaseline {

    /** Absorbs the rounding of sums such as 0.1 + 0.1 + ... so ten tenths make one point. */
    private static final double ROUNDING_TOLERANCE = 1e-9;

    private int total;
    private double fraction;
    private long allowance;
    private long allowanceEndTick;

    /** @param total the vanilla XP total when the player logged in; nothing earned before counts */
    VanillaXpBaseline(int total) {
        this.total = total;
    }

    /**
     * Remembers the new total and returns the custom XP to grant for it.
     *
     * @param tick the server tick now, to end the death drop allowance
     * @return 0 when the total did not rise, or the rise only used up the allowance
     */
    long observe(int newTotal, double rate, long tick) {
        if (newTotal <= total) {
            total = newTotal;
            return 0;
        }
        long gained = (long) newTotal - total;
        total = newTotal;
        if (allowance > 0) {
            if (tick >= allowanceEndTick) {
                allowance = 0;
            } else {
                long used = Math.min(allowance, gained);
                allowance -= used;
                gained -= used;
                if (gained == 0) {
                    return 0;
                }
            }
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

    /**
     * Records vanilla XP the player dropped at death.
     *
     * @param endTick the server tick from which the allowance no longer applies
     */
    void addDeathDrop(int points, long endTick) {
        if (points > 0) {
            allowance += points;
            allowanceEndTick = endTick;
        }
    }

    int total() {
        return total;
    }

    long allowance() {
        return allowance;
    }
}
