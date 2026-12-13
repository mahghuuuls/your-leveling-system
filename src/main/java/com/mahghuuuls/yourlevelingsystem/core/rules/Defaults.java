package com.mahghuuuls.yourlevelingsystem.core.rules;

/**
 * Default values of every setting. Each field is named after its configuration key in upper case.
 * The documented default table is the authority for these values; a unit test compares this class
 * with a copy of that table, so a change here without a change there fails the build.
 */
public final class Defaults {

    // Progression
    public static final int XP_CURVE_BASE = 100;
    public static final int XP_CURVE_GROWTH = 50;
    public static final double XP_CURVE_POWER = 1.0;
    public static final int MAX_LEVEL = 50;
    public static final int POINTS_PER_LEVEL = 1;
    public static final int STARTING_POINTS = 0;
    public static final boolean SHARED_PROGRESSION = true;
    public static final boolean VANILLA_XP_MIRROR_ENABLED = false;
    public static final double VANILLA_XP_MIRROR_RATE = 1.0;

    // Respec (minutes of server running time)
    public static final int RESPEC_COOLDOWN = 30;

    // Weapons
    public static final double WEAPON_BONUS_PER_WEIGHTED_POINT = 2.0;
    public static final boolean WEAPON_SOFT_CAP_ENABLED = false;
    public static final double WEAPON_SOFT_CAP_THRESHOLD = 20.0;
    public static final double WEAPON_BONUS_AFTER_SOFT_CAP = 1.0;
    public static final double WEAPON_REQUIREMENT_PENALTY = 0.5;

    // Display, debug, example
    /** The smallest weight of each scaling grade; below the D limit is E. */
    public static final String WEAPON_GRADE_LIMITS = "S:1.5, A:1.2, B:0.9, C:0.6, D:0.3";
    public static final boolean WEAPON_SCALING_SHOW_WEIGHTS = false;
    public static final boolean UNSPENT_POINTS_HUD_ENABLED = true;
    public static final boolean DEBUG_VIEW_ENABLED = false;
    public static final boolean BUILD_SLOTS_ENABLED = true;
    public static final boolean EXAMPLE_CONFIG_ENABLED = false;

    private Defaults() {
    }
}
