package com.mahghuuuls.yourlevelingsystem.core.respec;

/**
 * One player's respec cooldown as an absolute server-clock tick. Immutable. Nothing ticks: every
 * question is answered by comparing the stored end with the server clock ({@code now}), so time
 * counts while the player is offline and stops while the server is off.
 *
 * <p>Applying a respec (a reset or a preset load) starts the cooldown; during it no further respec
 * is allowed, and spending new points still is.
 */
public final class RespecState {

    /** No cooldown. */
    public static final RespecState NONE = new RespecState(0);

    /** What the player may do now. */
    public enum Phase {
        /** No cooldown: a respec is allowed. */
        NONE,
        /** A cooldown runs: no reset or preset load; spending new points is still allowed. */
        COOLDOWN
    }

    private final long cooldownEnd;

    /** @param cooldownEnd server tick at which the cooldown ends */
    public RespecState(long cooldownEnd) {
        this.cooldownEnd = cooldownEnd;
    }

    public long cooldownEnd() {
        return cooldownEnd;
    }

    public Phase phase(long now) {
        return now < cooldownEnd ? Phase.COOLDOWN : Phase.NONE;
    }

    /** True when the phase at {@code now} differs from the one a tick before: the cooldown has just ended. */
    public boolean phaseChangesAt(long now) {
        return now > 0 && phase(now) != phase(now - 1);
    }

    /** True when a reset or preset load may be applied now: always, except during a cooldown. */
    public boolean respecAllowed(long now) {
        return phase(now) != Phase.COOLDOWN;
    }

    /** Ticks until the cooldown ends; 0 when no cooldown runs. */
    public long cooldownTicksLeft(long now) {
        return phase(now) == Phase.COOLDOWN ? cooldownEnd - now : 0;
    }

    /**
     * The state after a respec is applied at {@code now}: a cooldown of {@code cooldownTicks}
     * starts; with 0 ticks there is none.
     *
     * @throws IllegalStateException during a cooldown, where a respec is not allowed
     */
    public RespecState afterRespec(long now, long cooldownTicks) {
        if (!respecAllowed(now)) {
            throw new IllegalStateException("respec during a cooldown");
        }
        return cooldownTicks > 0 ? new RespecState(plus(now, cooldownTicks)) : NONE;
    }

    /** {@link #NONE} once the cooldown has ended, so a finished timer is not kept; otherwise this state. */
    public RespecState settled(long now) {
        return phase(now) == Phase.NONE ? NONE : this;
    }

    /** {@code a + b} for ticks, stopping at the largest value instead of wrapping. */
    static long plus(long a, long b) {
        long sum = a + b;
        return ((a ^ sum) & (b ^ sum)) < 0 ? Long.MAX_VALUE : sum;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RespecState && cooldownEnd == ((RespecState) other).cooldownEnd;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(cooldownEnd);
    }

    @Override
    public String toString() {
        return "cooldownEnd=" + cooldownEnd;
    }
}
