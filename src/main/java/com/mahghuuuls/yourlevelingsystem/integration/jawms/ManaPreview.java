package com.mahghuuuls.yourlevelingsystem.integration.jawms;

import java.util.ArrayList;
import java.util.List;

/**
 * JAWMS's arithmetic for one profile value, as its documentation and {@code ManaProfileResolver}
 * give it, so the altar can predict maximum mana and regeneration with this mod's contribution
 * replaced. Plain Java: no JAWMS class is named here, so it can be tested without JAWMS.
 */
public final class ManaPreview {

    private ManaPreview() {
    }

    /** One contribution's part of a profile value. */
    public static final class Terms {

        final double flat;
        final double increase;
        final double reduction;

        /**
         * @param flat      added before percentages
         * @param increase  percent; increases of all contributions add up
         * @param reduction percent, 0 to 100; each contribution's reduction multiplies on its own
         */
        public Terms(double flat, double increase, double reduction) {
            this.flat = flat;
            this.increase = increase;
            this.reduction = reduction;
        }
    }

    /**
     * {@code max(0, base + sum of flat) * (1 + sum of increases / 100) * product of (1 - reduction / 100)},
     * and 0 when the subtotal or the reduction factor is 0.
     */
    public static double value(double base, List<Terms> contributions) {
        double flat = 0;
        double increase = 0;
        double reductionFactor = 1;
        for (Terms terms : contributions) {
            flat += terms.flat;
            increase += terms.increase;
            reductionFactor *= 1 - terms.reduction / 100.0;
        }
        double subtotal = Math.max(0, base + flat);
        if (subtotal == 0 || reductionFactor == 0) {
            return 0;
        }
        return subtotal * (1 + increase / 100.0) * reductionFactor;
    }

    /**
     * One record of a JAWMS profile, in JAWMS's order: this mod's or another source's, and whether
     * JAWMS counts it in the profile.
     *
     * @param <C> the contribution type
     */
    public static final class Source<C> {

        final boolean ours;
        final boolean counts;
        final C contribution;

        /**
         * @param ours         true for this mod's record
         * @param counts       true when JAWMS counts the record: an applied record, or for this mod's
         *                     also an empty one (all-zero totals), since the staged totals replace it
         * @param contribution the record's accepted contribution; null when there is none
         */
        public Source(boolean ours, boolean counts, C contribution) {
            this.ours = ours;
            this.counts = counts;
            this.contribution = contribution;
        }
    }

    /**
     * Whether a JAWMS record takes part in the preview: one JAWMS applied, or this mod's own record
     * when it is empty now (staged points can fill it).
     */
    public static boolean counts(boolean own, boolean applied, boolean empty) {
        return applied || own && empty;
    }

    /** The start of JAWMS 1.5.0's message when no profile has been accepted yet ({@code ManaService.explainAcceptedProfile}). */
    static final String NO_PROFILE_YET = "No authoritative JAWMS mana-profile evaluation has been accepted yet";

    /** True for JAWMS's refusal before any profile is accepted, a normal state just after joining. */
    public static boolean isNoProfileYet(String message) {
        return message != null && message.startsWith(NO_PROFILE_YET);
    }

    /**
     * The contributions of a profile with this mod's replaced by {@code ours}, in JAWMS's order:
     * this mod's record is replaced where it stands, it is left out when JAWMS does not count it
     * (a server that turned the provider off), and it is added last when the profile has no record
     * of it yet. Records JAWMS does not count are left out.
     */
    public static <C> List<C> replaced(List<Source<C>> sources, C ours) {
        List<C> counted = new ArrayList<C>();
        boolean seen = false;
        for (Source<C> source : sources) {
            if (source.ours) {
                seen = true;
                if (source.counts) {
                    counted.add(ours);
                }
            } else if (source.counts && source.contribution != null) {
                counted.add(source.contribution);
            }
        }
        if (!seen) {
            counted.add(ours);
        }
        return counted;
    }

    /** JAWMS's maximum mana: the value rounded down, at least 1, at most {@link Integer#MAX_VALUE}. */
    public static int maximumMana(double value) {
        if (value >= Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return Math.max(1, (int) Math.floor(value));
    }
}
