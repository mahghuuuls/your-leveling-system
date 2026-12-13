package com.mahghuuuls.yourlevelingsystem.client;

import java.util.Locale;

import net.minecraft.util.text.TextFormatting;

/** Numbers and colours of the altar's stat preview and the weapon hover. Plain Java, so it can be tested without a game. */
final class PreviewText {

    static final int GAIN = 0x55FF55;
    static final int LOSS = 0xFF5555;
    static final int SAME = 0xA0A0A0;

    private PreviewText() {
    }

    /** At most two decimals, with no trailing zeros: 12, 12.5, 0.25. */
    static String number(double value) {
        String text = String.format(Locale.ROOT, "%.2f", value);
        text = text.replaceAll("0+$", "").replaceAll("\\.$", "");
        return "-0".equals(text) ? "0" : text;
    }

    /** A weapon weight with at least one decimal and at most two: 1.0, 0.5, 0.75. */
    static String weight(double value) {
        String text = number(value);
        return text.contains(".") ? text : text + ".0";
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


    /** A weapon's value now: red when a requirement is missed (the penalty), otherwise white. */
    static TextFormatting weaponNowColor(boolean penalized) {
        return penalized ? TextFormatting.RED : TextFormatting.WHITE;
    }

    /** A weapon's value after Apply: red for the penalty, otherwise green or red by direction. */
    static TextFormatting weaponAfterColor(boolean penalized, double difference) {
        return penalized ? TextFormatting.RED
                : difference > 0 ? TextFormatting.GREEN : difference < 0 ? TextFormatting.RED : TextFormatting.WHITE;
    }

    /** Whether a weapon line shows "now → after": the value or the penalty state changes. */
    static boolean weaponChanges(boolean penalizedNow, boolean penalizedAfter, double difference) {
        return difference != 0 || penalizedNow != penalizedAfter;
    }
}
