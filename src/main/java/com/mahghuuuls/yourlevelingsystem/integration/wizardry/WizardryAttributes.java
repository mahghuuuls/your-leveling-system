package com.mahghuuuls.yourlevelingsystem.integration.wizardry;

import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/**
 * The spell stats of WizardryUtils and Wizardry Stat Bridge. Both mods add them as player
 * attributes and count operation 0 modifiers, so each sets a plain attribute modifier. The WizardryUtils
 * stats have base 100, the Wizardry Stat Bridge haste stats base 0. Each mod's preview is its own wrapper.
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

    /**
     * The WizardryUtils stats, previewed as spell multipliers.
     *
     * @param attributeStat the attribute stat of a spec: it sets this mod's modifier
     */
    public static List<Stat> wizardryUtilsStats(Function<AttributeStatSpec, Stat> attributeStat) {
        List<Stat> stats = new ArrayList<Stat>();
        for (AttributeStatSpec spec : wizardryUtils()) {
            stats.add(new SpellMultiplierStat(attributeStat.apply(spec)));
        }
        return stats;
    }

    /**
     * The Wizardry Stat Bridge haste stats, previewed as cooldown and charge-up time multipliers.
     *
     * @param attributeStat the attribute stat of a spec: it sets this mod's modifier
     * @param modifierIds   the UUID of this mod's modifier for a stat ID
     */
    public static List<Stat> wizardryStatBridgeStats(Function<AttributeStatSpec, Stat> attributeStat, Function<String, UUID> modifierIds) {
        List<Stat> stats = new ArrayList<Stat>();
        List<AttributeStatSpec> specs = wizardryStatBridge();
        AttributeStatSpec general = specs.get(0);
        for (AttributeStatSpec spec : specs) {
            stats.add(new HasteStat(attributeStat.apply(spec), spec, general, modifierIds));
        }
        return stats;
    }

    /** Spell potency, duration, range and blast, for all spells and for each element. */
    static List<AttributeStatSpec> wizardryUtils() {
        List<AttributeStatSpec> specs = new ArrayList<AttributeStatSpec>();
        for (String[] stat : UTILS_STATS) {
            specs.add(new AttributeStatSpec("wizardryutils:spell_" + stat[0], "Spell " + stat[1],
                    "wizardryutils.Spell" + stat[1]));
        }
        for (String[] element : ELEMENTS) {
            for (String[] stat : UTILS_STATS) {
                specs.add(new AttributeStatSpec("wizardryutils:" + element[0] + "_spell_" + stat[0],
                        element[1] + " Spell " + stat[1], "wizardryutils." + element[1] + "Spell" + stat[1]));
            }
        }
        return specs;
    }

    /** Spell haste (cooldown and charge-up), for all spells first, then for each element. */
    static List<AttributeStatSpec> wizardryStatBridge() {
        List<AttributeStatSpec> specs = new ArrayList<AttributeStatSpec>();
        specs.add(new AttributeStatSpec("wizardrystatbridge:spell_haste", "Spell Haste", "wizardrystatbridge.SpellHaste"));
        for (String[] element : ELEMENTS) {
            specs.add(new AttributeStatSpec("wizardrystatbridge:" + element[0] + "_spell_haste",
                    element[1] + " Spell Haste", "wizardrystatbridge." + element[1] + "SpellHaste"));
        }
        return specs;
    }
}
