package com.mahghuuuls.yourlevelingsystem.integration.jawms;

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

    /** JAWMS's maximum mana: the value rounded down, at least 1, at most {@link Integer#MAX_VALUE}. */
    public static int maximumMana(double value) {
        if (value >= Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return Math.max(1, (int) Math.floor(value));
    }
}
