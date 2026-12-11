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

    /**
     * The stat's value now and after the altar's staged build is applied, for the altar's preview.
     * It must change nothing: no value, cache or event. Called on the logical server thread. The
     * default gives this mod's contribution only, labelled so; override it when the stat's whole
     * value can be predicted. A preview that throws falls back to the contribution only, with one
     * warning per stat; a {@link StatUnavailableException} falls back without a warning, because
     * {@link #apply} warns when it turns the stat off.
     *
     * @param totals this mod's contributions now and with the staged build, for this stat and the others
     */
    default StatPreview preview(EntityPlayerMP player, PreviewTotals totals) {
        return StatPreview.of(PreviewMode.CONTRIBUTION_ONLY, totals.currentTotal(), totals.proposedTotal());
    }

    /**
     * True when a higher preview value ({@link StatPreview#live()} and {@link StatPreview#proposed()})
     * is better for the player, so the altar shows a rise in green; false for a cost or a delay, where
     * a fall is shown in green. The default is true. A line that falls back to this mod's contribution
     * gets no direction colour, because the contribution can be in other units.
     */
    default boolean higherIsBetter() {
        return true;
    }
}
