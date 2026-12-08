package com.mahghuuuls.yourlevelingsystem.integration.critworks;

import com.mahghuuuls.critworks.api.CritStat;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The four Critworks bonus stats. Critworks counts every operation 0 modifier on these player
 * attributes, so each is a plain attribute stat. Load this class only when Critworks is installed.
 */
public final class CritworksAttributes {

    private CritworksAttributes() {
    }

    /** Stat ID to the Critworks attribute name, in Critworks' order. */
    public static Map<String, String> attributeNames() {
        Map<String, String> names = new LinkedHashMap<String, String>();
        names.put("critworks:increased_chance", CritStat.INCREASED_CHANCE.getAttributeName());
        names.put("critworks:additional_chance", CritStat.ADDITIONAL_CHANCE.getAttributeName());
        names.put("critworks:increased_damage", CritStat.INCREASED_DAMAGE.getAttributeName());
        names.put("critworks:additional_damage", CritStat.ADDITIONAL_DAMAGE.getAttributeName());
        return names;
    }

    /** The English name of a stat from {@link #attributeNames}. */
    public static String displayName(String statId) {
        switch (statId) {
            case "critworks:increased_chance":
                return "Increased Crit Chance";
            case "critworks:additional_chance":
                return "Additional Crit Chance";
            case "critworks:increased_damage":
                return "Increased Crit Damage";
            case "critworks:additional_damage":
                return "Additional Crit Damage";
            default:
                throw new IllegalArgumentException("not a Critworks stat: " + statId);
        }
    }
}
