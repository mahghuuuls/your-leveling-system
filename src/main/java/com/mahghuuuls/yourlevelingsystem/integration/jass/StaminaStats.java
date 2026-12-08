package com.mahghuuuls.yourlevelingsystem.integration.jass;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The JASS stats, the JASS API versions this build can use, and the unit change for percentages.
 * Plain Java: no JASS class is named here, so it can be tested without JASS.
 */
public final class StaminaStats {

    public static final int MAX_STAMINA = 0;
    public static final int MAX_STAMINA_PERCENT = 1;
    public static final int REGENERATION = 2;
    public static final int REGENERATION_PERCENT = 3;
    public static final int COUNT = 4;

    public static final List<String> IDS = Collections.unmodifiableList(Arrays.asList(
            "jass:max_stamina", "jass:max_stamina_percent", "jass:stamina_regeneration", "jass:stamina_regeneration_percent"));
    public static final List<String> DISPLAY_NAMES = Collections.unmodifiableList(Arrays.asList(
            "Maximum Stamina", "Maximum Stamina %", "Stamina Regeneration", "Stamina Regeneration %"));

    private StaminaStats() {
    }

    /** JASS takes a percentage as a fraction: 10 (%) is 0.1. Negative totals lower the value. */
    public static double fraction(double percent) {
        return percent / 100.0;
    }

    /**
     * True for JASS API 1.x. This build calls only the contextual provider, the cache refresh and
     * the contribution builder, which API 1.0 already has.
     */
    public static boolean supportedApi(String version) {
        return version != null && (version.equals("1") || version.startsWith("1."));
    }
}
