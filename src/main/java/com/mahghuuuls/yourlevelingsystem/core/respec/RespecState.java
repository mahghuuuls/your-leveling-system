package com.mahghuuuls.yourlevelingsystem.core.respec;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;

/**
 * One player's respec timers as absolute server-clock ticks, and the build undo returns to.
 * Immutable. Nothing ticks: every question is answered by comparing the stored ends with the
 * server clock ({@code now}), so time counts while the player is offline and stops while the
 * server is off.
 *
 * <p>A respec applied with no trial running starts a trial and stores the cooldown end that follows
 * it, so a trial that runs out needs no work. A further respec during the trial keeps its end and
 * its undo target, so one trial covers every change made in it. Undo ends the trial and starts the cooldown at once.
 */
public final class RespecState {

    /** No trial, no cooldown. */
    public static final RespecState NONE = new RespecState(0, null, 0);

    /** What the player may do now. */
    public enum Phase {
        /** No timer runs: a respec is allowed and undo is not. */
        NONE,
        /** A trial runs: undo and further respecs are allowed. */
        TRIAL,
        /** A cooldown runs: no reset or preset load; spending new points is still allowed. */
        COOLDOWN
    }

    private final long trialEnd;
    private final Allocation undo;
    private final long cooldownEnd;

    /**
     * @param trialEnd    server tick at which the trial ends
     * @param undo        the build undo restores, or null when there is no trial to undo
     * @param cooldownEnd server tick at which the cooldown ends
     */
    public RespecState(long trialEnd, Allocation undo, long cooldownEnd) {
        this.trialEnd = trialEnd;
        this.undo = undo;
        this.cooldownEnd = cooldownEnd;
    }

    public long trialEnd() {
        return trialEnd;
    }

    /** The build undo restores, or null when there is none. */
    public Allocation undo() {
        return undo;
    }

    public long cooldownEnd() {
        return cooldownEnd;
    }

    public Phase phase(long now) {
        if (undo != null && now < trialEnd) {
            return Phase.TRIAL;
        }
        if (now < cooldownEnd) {
            return Phase.COOLDOWN;
        }
        return Phase.NONE;
    }

    /** True when the phase at {@code now} differs from the one a tick before: a trial or cooldown has just ended. */
    public boolean phaseChangesAt(long now) {
        return now > 0 && phase(now) != phase(now - 1);
    }

    /** True when a reset or preset load may be applied now: always, except during a cooldown. */
    public boolean respecAllowed(long now) {
        return phase(now) != Phase.COOLDOWN;
    }

    public boolean undoAllowed(long now) {
        return phase(now) == Phase.TRIAL;
    }

    /** Ticks until the trial ends; 0 when no trial runs. */
    public long trialTicksLeft(long now) {
        return phase(now) == Phase.TRIAL ? trialEnd - now : 0;
    }

    /** Ticks until the cooldown ends; 0 when no cooldown runs (also during a trial). */
    public long cooldownTicksLeft(long now) {
        return phase(now) == Phase.COOLDOWN ? cooldownEnd - now : 0;
    }

    /**
     * The state after a respec is applied at {@code now}. With no trial running, a trial of
     * {@code trialTicks} starts with {@code before} as its undo target, followed by a cooldown of
     * {@code cooldownTicks}; a trial of 0 ticks starts the cooldown at once and offers no undo.
     * During a trial nothing changes: the trial keeps its end and its undo target, so undo returns
     * the build from before the first respec of the trial.
     *
     * @throws IllegalStateException during a cooldown, where a respec is not allowed
     */
    public RespecState afterRespec(Allocation before, long now, long trialTicks, long cooldownTicks) {
        Phase phase = phase(now);
        if (phase == Phase.COOLDOWN) {
            throw new IllegalStateException("respec during a cooldown");
        }
        if (phase == Phase.TRIAL) {
            return this;
        }
        long end = plus(now, trialTicks);
        return new RespecState(end, trialTicks > 0 ? before : null, plus(end, cooldownTicks));
    }

    /**
     * The state after undo at {@code now}: the trial ends and a cooldown of {@code cooldownTicks}
     * starts.
     *
     * @throws IllegalStateException when no trial runs
     */
    public RespecState afterUndo(long now, long cooldownTicks) {
        if (!undoAllowed(now)) {
            throw new IllegalStateException("undo with no trial");
        }
        return new RespecState(0, null, plus(now, cooldownTicks));
    }

    /** {@link #NONE} once every timer has ended, so finished timers are not kept; otherwise this state. */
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
        if (!(other instanceof RespecState)) {
            return false;
        }
        RespecState that = (RespecState) other;
        return trialEnd == that.trialEnd && cooldownEnd == that.cooldownEnd
                && (undo == null ? that.undo == null : undo.equals(that.undo));
    }

    @Override
    public int hashCode() {
        return (int) (trialEnd * 31 + cooldownEnd) * 31 + (undo == null ? 0 : undo.hashCode());
    }

    @Override
    public String toString() {
        return "trialEnd=" + trialEnd + " undo=" + undo + " cooldownEnd=" + cooldownEnd;
    }
}
