package com.mahghuuuls.yourlevelingsystem.integration.jawms;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The JAWMS stats and how this mod's totals become one JAWMS contribution. Plain Java: no JAWMS
 * class is named here, so it can be tested without JAWMS.
 */
public final class ManaStats {

    public static final int MAX_MANA = 0;
    public static final int MAX_MANA_PERCENT = 1;
    public static final int REGENERATION = 2;
    public static final int REGENERATION_PERCENT = 3;
    public static final int SPELL_EFFICIENCY = 4;
    /** The element efficiency stats follow, one per {@link #ELEMENTS} entry. */
    public static final int FIRST_ELEMENT_EFFICIENCY = 5;

    /** Wizardry element names, as its {@code Element} constants and the stat IDs spell them. */
    public static final List<String> ELEMENTS = Collections.unmodifiableList(Arrays.asList(
            "fire", "ice", "lightning", "necromancy", "earth", "sorcery", "healing"));

    public static final int COUNT = FIRST_ELEMENT_EFFICIENCY + 7;

    private ManaStats() {
    }

    /** Stat IDs in index order. */
    public static List<String> ids() {
        List<String> ids = new ArrayList<String>(Arrays.asList("jawms:max_mana", "jawms:max_mana_percent",
                "jawms:mana_regeneration", "jawms:mana_regeneration_percent", "jawms:spell_efficiency"));
        for (String element : ELEMENTS) {
            ids.add("jawms:" + element + "_spell_efficiency");
        }
        return ids;
    }

    /** English names in index order. */
    public static List<String> displayNames() {
        List<String> names = new ArrayList<String>(Arrays.asList("Maximum Mana", "Maximum Mana %",
                "Mana Regeneration", "Mana Regeneration %", "Spell Efficiency"));
        for (String element : ELEMENTS) {
            names.add(Character.toUpperCase(element.charAt(0)) + element.substring(1) + " Spell Efficiency");
        }
        return names;
    }

    /** Flat maximum mana is a whole number in JAWMS: the total is rounded to the nearest one. */
    public static int flatMaximum(double[] totals) {
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, Math.round(totals[MAX_MANA])));
    }

    /**
     * JAWMS takes a percentage increase and a separate percentage reduction, both not negative. A
     * positive total is an increase; a negative total is a reduction of at most 100%.
     */
    public static double increase(double total) {
        return total > 0 ? total : 0;
    }

    public static double reduction(double total) {
        return total < 0 ? Math.min(100, -total) : 0;
    }

    /** Spell efficiency points cannot be negative in JAWMS; a negative total counts as 0. */
    public static double efficiency(double total) {
        return Math.max(0, total);
    }
}
