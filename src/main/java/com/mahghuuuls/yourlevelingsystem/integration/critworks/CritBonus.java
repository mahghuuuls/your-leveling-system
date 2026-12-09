package com.mahghuuuls.yourlevelingsystem.integration.critworks;

/**
 * The four Critworks bonus stats this mod can map: stat ID, English name, and whether the bonus
 * changes the crit chance or the damage multiplier. The one owner of that table; the matching
 * Critworks type is in {@link CritworksAttributes}. Plain Java, so it can be tested without Critworks.
 */
public enum CritBonus {
    INCREASED_CHANCE("critworks:increased_chance", "Increased Crit Chance", true),
    ADDITIONAL_CHANCE("critworks:additional_chance", "Additional Crit Chance", true),
    INCREASED_DAMAGE("critworks:increased_damage", "Increased Crit Damage", false),
    ADDITIONAL_DAMAGE("critworks:additional_damage", "Additional Crit Damage", false);

    private final String id;
    private final String displayName;
    private final boolean chance;

    CritBonus(String id, String displayName, boolean chance) {
        this.id = id;
        this.displayName = displayName;
        this.chance = chance;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    /** True for a chance bonus, false for a damage multiplier bonus. */
    public boolean chance() {
        return chance;
    }
}
