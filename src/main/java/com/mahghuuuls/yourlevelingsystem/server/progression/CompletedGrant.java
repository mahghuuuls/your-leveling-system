package com.mahghuuuls.yourlevelingsystem.server.progression;

import com.mahghuuuls.yourlevelingsystem.api.GrantRequest;
import com.mahghuuuls.yourlevelingsystem.api.GrantResult;

import java.util.UUID;

/** The grant service's {@link GrantResult}. */
final class CompletedGrant implements GrantResult {

    private final Outcome outcome;
    private final GrantRequest request;
    private final boolean sharedPool;
    private final long counted;
    private final long totalXp;
    private final int level;
    private final String refusalReason;

    private CompletedGrant(Outcome outcome, GrantRequest request, boolean sharedPool, long counted,
                           long totalXp, int level, String refusalReason) {
        this.outcome = outcome;
        this.request = request;
        this.sharedPool = sharedPool;
        this.counted = counted;
        this.totalXp = totalXp;
        this.level = level;
        this.refusalReason = refusalReason;
    }

    static GrantResult counted(GrantRequest request, boolean sharedPool, long counted, long totalXp, int level) {
        return new CompletedGrant(Outcome.COUNTED, request, sharedPool, counted, totalXp, level, null);
    }

    static GrantResult ignoredRepeat(GrantRequest request, boolean sharedPool, long totalXp, int level) {
        return new CompletedGrant(Outcome.IGNORED_REPEAT, request, sharedPool, 0, totalXp, level, null);
    }

    static GrantResult refused(GrantRequest request, String reason) {
        return new CompletedGrant(Outcome.REFUSED, request, false, 0, 0, 0, reason);
    }

    @Override
    public Outcome outcome() {
        return outcome;
    }

    @Override
    public GrantRequest request() {
        return request;
    }

    @Override
    public boolean sharedPool() {
        return sharedPool;
    }

    @Override
    public UUID destinationPlayer() {
        return outcome == Outcome.REFUSED || sharedPool ? null : request.player();
    }

    @Override
    public long counted() {
        return counted;
    }

    @Override
    public long totalXp() {
        return totalXp;
    }

    @Override
    public int level() {
        return level;
    }

    @Override
    public String refusalReason() {
        return refusalReason;
    }
}
