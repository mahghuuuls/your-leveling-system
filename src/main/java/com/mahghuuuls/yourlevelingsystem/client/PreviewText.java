package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.core.weapon.GainTier;

import java.util.Locale;

/** Numbers and colours of the altar's stat preview. Plain Java, so it can be tested without a game. */
final class PreviewText {

    static final int GAIN = 0x55FF55;
    static final int LOSS = 0xFF5555;
    static final int SAME = 0xA0A0A0;
    static final int REDUCED = 0xFFFF55;

    private PreviewText() {
    }

    /** At most two decimals, with no trailing zeros: 12, 12.5, 0.25. */
    static String number(double value) {
        String text = String.format(Locale.ROOT, "%.2f", value);
        text = text.replaceAll("0+$", "").replaceAll("\\.$", "");
        return "-0".equals(text) ? "0" : text;
    }

    /** {@link #number} with a + before a rise, so the difference reads as text, not only as a colour. */
    static String signed(double value) {
        String text = number(value);
        return value > 0 && !"0".equals(text) ? "+" + text : text;
    }

    /**
     * Green for a change the player gains from, red for a loss: a rise is a gain when higher is
     * better, a fall is a gain for a cost or a delay.
     */
    /**
     * The colour of a preview's values. A fallback line shows this mod's contribution, which can be in
     * other units than the stat's value (haste points for a time multiplier), so it has no direction colour.
     */
    static int valueColor(double difference, boolean higherIsBetter, boolean fallback) {
        return fallback ? SAME : directionColor(difference, higherIsBetter);
    }

    static int directionColor(double difference, boolean higherIsBetter) {
        if (difference == 0) {
            return SAME;
        }
        return (difference > 0) == higherIsBetter ? GAIN : LOSS;
    }

    /**
     * The colour of a weapon's next-point gain: green when full, yellow when reduced; grey when the
     * server turned tier colours off. The tier's word is always in the text.
     */
    static int tierColor(GainTier tier, boolean colorsEnabled) {
        if (!colorsEnabled) {
            return SAME;
        }
        return tier == GainTier.REDUCED ? REDUCED : GAIN;
    }
}
