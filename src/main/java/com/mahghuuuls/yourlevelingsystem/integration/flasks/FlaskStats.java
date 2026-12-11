package com.mahghuuuls.yourlevelingsystem.integration.flasks;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The Everfilling Flasks stats this mod sets, and their unit changes. Flasks adds them as player
 * attributes: the four percentage stats start at 1.0, a multiplier, so +5 percent is an operation 0
 * amount of 0.05; max charges starts at 0 and counts whole charges. Effect power is left out: the
 * built-in flasks ignore it. Plain Java: no Flasks class is named here.
 */
public final class FlaskStats {

    /** Stat ID, display name, attribute name, and whether the stat counts whole charges. */
    public static final class Spec {

        private final String id;
        private final String displayName;
        private final String attributeName;
        private final boolean whole;

        Spec(String id, String displayName, String attributeName, boolean whole) {
            this.id = id;
            this.displayName = displayName;
            this.attributeName = attributeName;
            this.whole = whole;
        }

        public String id() {
            return id;
        }

        public String displayName() {
            return displayName;
        }

        public String attributeName() {
            return attributeName;
        }

        /** True for max charges, a whole number; false for a percentage stat. */
        public boolean whole() {
            return whole;
        }
    }

    public static final List<Spec> SPECS = Collections.unmodifiableList(Arrays.asList(
            new Spec("everfillingflasks:healing", "Flask Healing %", "everfillingflasks.healing", false),
            new Spec("everfillingflasks:drink_speed", "Flask Drink Speed %", "everfillingflasks.drinkSpeed", false),
            new Spec("everfillingflasks:hit_threshold", "Flask Damage Threshold %", "everfillingflasks.hitThreshold", false),
            new Spec("everfillingflasks:recharge_speed", "Flask Recharge Speed %", "everfillingflasks.rechargeSpeed", false),
            new Spec("everfillingflasks:max_charges", "Flask Max Charges", "everfillingflasks.maxCharges", true)));

    /** The value a percentage stat starts at: 1.0 is +0 percent. */
    static final double PERCENT_BASE = 1.0;

    private FlaskStats() {
    }

    /**
     * The modifier amount for a stat total: a percentage total of 5 is 0.05; a charges total is
     * rounded to the nearest whole charge, halves up.
     */
    public static double amount(Spec spec, double total) {
        return spec.whole() ? Math.round(total) : total / 100.0;
    }

    /** A percentage attribute's value as the percent change from its base: 1.05 is +5. */
    public static double percentChange(double value) {
        return (value - PERCENT_BASE) * 100.0;
    }
}
