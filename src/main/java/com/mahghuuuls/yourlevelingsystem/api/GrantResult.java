package com.mahghuuuls.yourlevelingsystem.api;

import java.util.UUID;

/**
 * What a grant did, with the destination pool's level and XP afterwards. The command and the Java
 * API get the same result. Your Leveling System makes results; other mods only read them.
 */
public interface GrantResult {

    enum Outcome {
        /** The XP was added. */
        COUNTED,
        /** The grant key was already used for this pool; nothing changed. */
        IGNORED_REPEAT,
        /** The request was invalid; nothing changed. {@link GrantResult#refusalReason()} says why. */
        REFUSED
    }

    Outcome outcome();

    /** The request this result answers. */
    GrantRequest request();

    /** True when the destination was the shared pool. */
    boolean sharedPool();

    /** The player whose own pool was the destination, or null for the shared pool or a refusal. */
    UUID destinationPlayer();

    /**
     * XP added; 0 unless counted. It is less than the requested amount only when the pool reached
     * its upper limit ({@code Long.MAX_VALUE}).
     */
    long counted();

    /** The destination pool's total XP after the grant; 0 when refused. */
    long totalXp();

    /** The destination pool's level after the grant; 0 when refused. */
    int level();

    /** Why the grant was refused, or null. */
    String refusalReason();
}
