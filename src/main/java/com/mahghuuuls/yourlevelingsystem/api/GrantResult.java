package com.mahghuuuls.yourlevelingsystem.api;

import java.util.UUID;

/**
 * What a grant did, with the destination pool's level and XP afterwards. The command and the Java
 * API return the same result. Your Leveling System makes results; other mods only read them.
 */
public final class GrantResult {

    public enum Outcome {
        /** The XP was added. */
        COUNTED,
        /** The grant key was already used for this pool; nothing changed. */
        IGNORED_REPEAT,
        /** The request was invalid; nothing changed. {@link #refusalReason()} says why. */
        REFUSED
    }

    private final Outcome outcome;
    private final GrantRequest request;
    private final boolean sharedPool;
    private final long counted;
    private final long totalXp;
    private final int level;
    private final String refusalReason;

    private GrantResult(Outcome outcome, GrantRequest request, boolean sharedPool, long counted,
                        long totalXp, int level, String refusalReason) {
        this.outcome = outcome;
        this.request = request;
        this.sharedPool = sharedPool;
        this.counted = counted;
        this.totalXp = totalXp;
        this.level = level;
        this.refusalReason = refusalReason;
    }

    /** For Your Leveling System's grant service only. */
    public static GrantResult counted(GrantRequest request, boolean sharedPool, long counted, long totalXp, int level) {
        return new GrantResult(Outcome.COUNTED, request, sharedPool, counted, totalXp, level, null);
    }

    /** For Your Leveling System's grant service only. */
    public static GrantResult ignoredRepeat(GrantRequest request, boolean sharedPool, long totalXp, int level) {
        return new GrantResult(Outcome.IGNORED_REPEAT, request, sharedPool, 0, totalXp, level, null);
    }

    /** For Your Leveling System's grant service only. */
    public static GrantResult refused(GrantRequest request, String reason) {
        return new GrantResult(Outcome.REFUSED, request, false, 0, 0, 0, reason);
    }

    public Outcome outcome() {
        return outcome;
    }

    /** The request this result answers. */
    public GrantRequest request() {
        return request;
    }

    /** True when the destination was the shared pool. */
    public boolean sharedPool() {
        return sharedPool;
    }

    /** The player whose own pool was the destination, or null for the shared pool or a refusal. */
    public UUID destinationPlayer() {
        return outcome == Outcome.REFUSED || sharedPool ? null : request.player();
    }

    /**
     * XP added; 0 unless counted. It is less than the requested amount only when the pool reached
     * its upper limit ({@code Long.MAX_VALUE}).
     */
    public long counted() {
        return counted;
    }

    /** The destination pool's total XP after the grant; 0 when refused. */
    public long totalXp() {
        return totalXp;
    }

    /** The destination pool's level after the grant; 0 when refused. */
    public int level() {
        return level;
    }

    /** Why the grant was refused, or null. */
    public String refusalReason() {
        return refusalReason;
    }
}
