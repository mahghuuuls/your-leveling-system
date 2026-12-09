package com.mahghuuuls.yourlevelingsystem.client;

/**
 * The respec status the altar and the sheet show from two counted-down timers: a trial (undo
 * available), a cooldown, or neither. The server sends no cooldown during a trial, so a trial
 * that has just ended tells the sheet to ask for a fresh state.
 */
final class RespecStatus {

    enum Kind { TRIAL, COOLDOWN, AVAILABLE }

    final Kind kind;
    /** Ticks left of the shown timer; 0 for {@link Kind#AVAILABLE}. */
    final long ticks;

    private RespecStatus(Kind kind, long ticks) {
        this.kind = kind;
        this.ticks = ticks;
    }

    static RespecStatus of(long trialTicksLeft, long cooldownTicksLeft) {
        if (trialTicksLeft > 0) {
            return new RespecStatus(Kind.TRIAL, trialTicksLeft);
        }
        if (cooldownTicksLeft > 0) {
            return new RespecStatus(Kind.COOLDOWN, cooldownTicksLeft);
        }
        return new RespecStatus(Kind.AVAILABLE, 0);
    }

    /** True when the state had a trial that the counted-down timer shows as ended. */
    static boolean trialEnded(long trialTicksAtState, long trialTicksLeftNow) {
        return trialTicksAtState > 0 && trialTicksLeftNow == 0;
    }
}
