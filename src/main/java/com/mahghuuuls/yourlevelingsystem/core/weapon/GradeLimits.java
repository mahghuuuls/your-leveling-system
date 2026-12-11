package com.mahghuuuls.yourlevelingsystem.core.weapon;

import com.mahghuuuls.yourlevelingsystem.core.rules.Defaults;

import java.util.Locale;

/**
 * The smallest weight for each scaling grade S to D; a weight below the D limit is E. The limits
 * fall strictly from S to D and are above 0. Immutable.
 */
public final class GradeLimits {

    /** The graded letters that have a limit, highest first; E has none. */
    private static final ScalingGrade[] LIMITED = {ScalingGrade.S, ScalingGrade.A, ScalingGrade.B, ScalingGrade.C, ScalingGrade.D};

    private final double[] limits;

    private GradeLimits(double[] limits) {
        this.limits = limits;
    }

    /** The default limits, {@link Defaults#WEAPON_GRADE_LIMITS}. */
    public static GradeLimits defaults() {
        return parse(Defaults.WEAPON_GRADE_LIMITS);
    }

    /**
     * Limits from S to D, in that order and all above 0, falling strictly.
     *
     * @throws IllegalArgumentException when they are not
     */
    public static GradeLimits of(double s, double a, double b, double c, double d) {
        double[] values = {s, a, b, c, d};
        for (int i = 0; i < values.length; i++) {
            if (Double.isNaN(values[i]) || Double.isInfinite(values[i]) || values[i] <= 0) {
                throw new IllegalArgumentException("the " + LIMITED[i] + " limit " + values[i] + " is not a number above 0");
            }
            if (i > 0 && values[i] >= values[i - 1]) {
                throw new IllegalArgumentException("the " + LIMITED[i] + " limit " + format(values[i]) + " is not below the "
                        + LIMITED[i - 1] + " limit " + format(values[i - 1]));
            }
        }
        return new GradeLimits(values);
    }

    /**
     * The five limits of S to D in that order, as {@link #values()} gives them.
     *
     * @throws IllegalArgumentException when there are not five, or {@link #of(double, double, double, double, double)} refuses them
     */
    public static GradeLimits of(double[] values) {
        if (values.length != LIMITED.length) {
            throw new IllegalArgumentException(values.length + " limits instead of " + LIMITED.length);
        }
        return of(values[0], values[1], values[2], values[3], values[4]);
    }

    /** The limits of S to D, in that order. */
    public double[] values() {
        return limits.clone();
    }

    /**
     * Reads {@code S:1.5, A:1.2, B:0.9, C:0.6, D:0.3}: each of S, A, B, C and D once, in any order.
     *
     * @throws IllegalArgumentException with the reason, when the text is not valid
     */
    public static GradeLimits parse(String text) {
        double[] values = new double[LIMITED.length];
        boolean[] seen = new boolean[LIMITED.length];
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("it is empty");
        }
        for (String part : trimmed.split(",", -1)) {
            String entry = part.trim();
            int colon = entry.indexOf(':');
            if (colon < 0) {
                throw new IllegalArgumentException("'" + entry + "' is not grade:weight");
            }
            String letter = entry.substring(0, colon).trim().toUpperCase(Locale.ROOT);
            int index = -1;
            for (int i = 0; i < LIMITED.length; i++) {
                if (LIMITED[i].name().equals(letter)) {
                    index = i;
                }
            }
            if (index < 0) {
                throw new IllegalArgumentException("'" + letter + "' is not one of S, A, B, C, D");
            }
            if (seen[index]) {
                throw new IllegalArgumentException("it gives " + letter + " twice");
            }
            try {
                values[index] = Double.parseDouble(entry.substring(colon + 1).trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("'" + entry.substring(colon + 1).trim() + "' of " + letter + " is not a number");
            }
            seen[index] = true;
        }
        for (int i = 0; i < LIMITED.length; i++) {
            if (!seen[i]) {
                throw new IllegalArgumentException("it has no " + LIMITED[i] + " limit");
            }
        }
        return of(values[0], values[1], values[2], values[3], values[4]);
    }

    /** The grade of {@code weight}: the highest grade whose limit it reaches; E below the D limit. */
    public ScalingGrade grade(double weight) {
        for (int i = 0; i < limits.length; i++) {
            if (weight >= limits[i]) {
                return LIMITED[i];
            }
        }
        return ScalingGrade.E;
    }

    /** The limit of S, A, B, C or D. */
    public double limit(ScalingGrade grade) {
        for (int i = 0; i < LIMITED.length; i++) {
            if (LIMITED[i] == grade) {
                return limits[i];
            }
        }
        throw new IllegalArgumentException(grade + " has no limit");
    }

    private static String format(double value) {
        return String.valueOf(value);
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < limits.length; i++) {
            text.append(i == 0 ? "" : ", ").append(LIMITED[i]).append(':').append(limits[i]);
        }
        return text.toString();
    }
}
