package com.mahghuuuls.yourlevelingsystem.client;

/**
 * The respec status the altar and the sheet show from the counted-down cooldown: a cooldown, or
 * available. The server sends a new timer when the cooldown ends.
 */
final class RespecStatus {

    enum Kind { COOLDOWN, AVAILABLE }

    final Kind kind;
    /** Ticks left of the cooldown; 0 for {@link Kind#AVAILABLE}. */
    final long ticks;

    private RespecStatus(Kind kind, long ticks) {
        this.kind = kind;
        this.ticks = ticks;
    }

    static RespecStatus of(long cooldownTicksLeft) {
        if (cooldownTicksLeft > 0) {
            return new RespecStatus(Kind.COOLDOWN, cooldownTicksLeft);
        }
        return new RespecStatus(Kind.AVAILABLE, 0);
    }
}
