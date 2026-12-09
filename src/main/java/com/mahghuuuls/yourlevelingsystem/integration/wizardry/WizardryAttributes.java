package com.mahghuuuls.yourlevelingsystem.integration.wizardry;

import java.util.ArrayList;
import java.util.List;

/**
 * The spell stats of WizardryUtils and Wizardry Stat Bridge. Both mods add them as player
 * attributes and count operation 0 modifiers, so these are plain attribute stats. The WizardryUtils
 * stats have base 100, the Wizardry Stat Bridge haste stats base 0.
 */
public final class WizardryAttributes {

    /** Stat ID part and attribute name part of each element, in Electroblob's Wizardry order. */
    private static final String[][] ELEMENTS = {
            {"fire", "Fire"}, {"ice", "Ice"}, {"lightning", "Lightning"}, {"necromancy", "Necromancy"},
            {"earth", "Earth"}, {"sorcery", "Sorcery"}, {"healing", "Healing"}};

    /** WizardryUtils stats: ID part, attribute name part and display name part. */
    private static final String[][] UTILS_STATS = {
            {"potency", "Potency"}, {"duration", "Duration"}, {"range", "Range"}, {"blast", "Blast"}};

    private WizardryAttributes() {
    }

    /** Spell potency, duration, range and blast, for all spells and for each element. */
    public static List<AttributeStatSpec> wizardryUtils() {
        List<AttributeStatSpec> specs = new ArrayList<AttributeStatSpec>();
        for (String[] stat : UTILS_STATS) {
            specs.add(new AttributeStatSpec("wizardryutils:spell_" + stat[0], "Spell " + stat[1],
                    "wizardryutils.Spell" + stat[1], AttributeStatSpec.Reading.PERCENT_MULTIPLIER));
        }
        for (String[] element : ELEMENTS) {
            for (String[] stat : UTILS_STATS) {
                specs.add(new AttributeStatSpec("wizardryutils:" + element[0] + "_spell_" + stat[0],
                        element[1] + " Spell " + stat[1], "wizardryutils." + element[1] + "Spell" + stat[1], AttributeStatSpec.Reading.PERCENT_MULTIPLIER));
            }
        }
        return specs;
    }

    /** Spell haste (cooldown), for all spells and for each element. */
    public static List<AttributeStatSpec> wizardryStatBridge() {
        List<AttributeStatSpec> specs = new ArrayList<AttributeStatSpec>();
        specs.add(new AttributeStatSpec("wizardrystatbridge:spell_haste", "Spell Haste", "wizardrystatbridge.SpellHaste", AttributeStatSpec.Reading.OPERATION_ZERO_SUM));
        for (String[] element : ELEMENTS) {
            specs.add(new AttributeStatSpec("wizardrystatbridge:" + element[0] + "_spell_haste",
                    element[1] + " Spell Haste", "wizardrystatbridge." + element[1] + "SpellHaste", AttributeStatSpec.Reading.OPERATION_ZERO_SUM));
        }
        return specs;
    }
}
