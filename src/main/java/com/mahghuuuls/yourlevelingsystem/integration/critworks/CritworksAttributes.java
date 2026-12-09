package com.mahghuuuls.yourlevelingsystem.integration.critworks;

import com.mahghuuuls.critworks.api.CritStat;

/**
 * Each {@link CritBonus} as Critworks names it. Critworks counts every operation 0 modifier on these
 * player attributes, so each is a plain attribute stat. Load this class only when Critworks is installed.
 */
public final class CritworksAttributes {

    private CritworksAttributes() {
    }

    /** The Critworks stat of a bonus. */
    public static CritStat critStat(CritBonus bonus) {
        switch (bonus) {
            case INCREASED_CHANCE:
                return CritStat.INCREASED_CHANCE;
            case ADDITIONAL_CHANCE:
                return CritStat.ADDITIONAL_CHANCE;
            case INCREASED_DAMAGE:
                return CritStat.INCREASED_DAMAGE;
            case ADDITIONAL_DAMAGE:
                return CritStat.ADDITIONAL_DAMAGE;
            default:
                throw new IllegalArgumentException("unknown bonus " + bonus);
        }
    }

    /** The bonus of a Critworks stat, or null for a stat this mod does not map. */
    public static CritBonus bonusOf(CritStat stat) {
        for (CritBonus bonus : CritBonus.values()) {
            if (critStat(bonus) == stat) {
                return bonus;
            }
        }
        return null;
    }

    /** The player attribute Critworks reads for a bonus. */
    public static String attributeName(CritBonus bonus) {
        return critStat(bonus).getAttributeName();
    }
}
