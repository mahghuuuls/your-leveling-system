package com.mahghuuuls.yourlevelingsystem.api;

import java.util.UUID;

/**
 * A request to add custom XP: a positive amount, an optional receiving player and an optional
 * grant key. Pass it to {@link YourLevelingSystemApi#grant(GrantRequest)}.
 *
 * <p>Where the XP goes depends on the server's {@code shared_progression} setting. With it on,
 * every grant goes to the shared pool, also when it names a player. With it off, a grant must name
 * a player who has joined this world since Your Leveling System was installed, and goes to that
 * player's own pool; a grant that names no player, or a player who never joined, is refused.
 *
 * <p>A grant key makes a grant count only once for its pool: once for the shared pool, or once
 * per player with shared progression off. Later grants with the same key are reported as repeats
 * and change nothing. Keys are kept across restarts. A blank key is the same as no key.
 */
public final class GrantRequest {

    private final UUID player;
    private final long amount;
    private final String key;

    private GrantRequest(UUID player, long amount, String key) {
        this.player = player;
        this.amount = amount;
        String trimmed = key == null ? "" : key.trim();
        this.key = trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * A grant that names no player. It counts only with shared progression on.
     *
     * @param amount the XP to add; a value below 1 is refused when the grant runs
     * @param key the grant key, or null for a grant that always counts
     */
    public static GrantRequest unnamed(long amount, String key) {
        return new GrantRequest(null, amount, key);
    }

    /**
     * A grant for one player, online or offline. With shared progression off the player must have
     * joined this world since Your Leveling System was installed, or the grant is refused. With
     * shared progression on it goes to the shared pool.
     *
     * @param player the receiving player's UUID
     * @param amount the XP to add; a value below 1 is refused when the grant runs
     * @param key the grant key, or null for a grant that always counts
     * @throws IllegalArgumentException when {@code player} is null
     */
    public static GrantRequest forPlayer(UUID player, long amount, String key) {
        if (player == null) {
            throw new IllegalArgumentException("player");
        }
        return new GrantRequest(player, amount, key);
    }

    /** The named player, or null. */
    public UUID player() {
        return player;
    }

    public long amount() {
        return amount;
    }

    /** The trimmed grant key, or null when the grant always counts. */
    public String key() {
        return key;
    }
}
