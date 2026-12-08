package com.mahghuuuls.yourlevelingsystem.api.stat;

import net.minecraft.entity.player.EntityPlayerMP;

/**
 * A stat another mod owns that Your Leveling System can change: a mapping target, or a value shown
 * only. Register it with {@link com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi#registerStat}.
 * Registration alone changes nothing: a stat receives a value only when the pack maps an attribute
 * to it.
 *
 * <p>Your Leveling System sets, never adds. At every refresh (build applied, login, respawn,
 * dimension change) it calls {@link #apply} with this mod's whole contribution for that player,
 * 0 included. The stat replaces its previous contribution with the new one and leaves every other
 * source of the stat alone. So calling it twice with the same total changes nothing.
 */
public interface Stat {

    /**
     * {@code provider:stat}, lower case letters, digits and _ in each part, for example
     * {@code mymod:max_rage}. Pack authors write it in mapping lines. It must not change between
     * versions.
     */
    String id();

    /** The name players read, in English. */
    String displayName();

    StatKind kind();

    /**
     * Makes this mod's contribution to the stat of {@code player} equal to {@code total}, in the
     * stat's own unit; 0 means no contribution. Called on the logical server thread, only for
     * {@link StatKind#SPENDABLE} stats. A stat that throws is turned off for the rest of the
     * session with one warning.
     */
    void apply(EntityPlayerMP player, double total);
}
