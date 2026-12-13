package com.mahghuuuls.yourlevelingsystem.config;

/**
 * The built-in example that replaces the pack's lists when {@code example_config_enabled} is on.
 * It is written as config text, so it goes through the same parser and checks as a pack's own
 * config. Vanilla items only; no other mod is needed.
 */
final class ExampleConfig {

    private ExampleConfig() {
    }

    /**
     * A short curve: levels 1 to 10, one point for each level after the first (9 in all). The
     * shared or individual pool and the vanilla XP mirror stay the pack's.
     */
    static YlsConfig.Progression progression(YlsConfig.Progression pack) {
        YlsConfig.Progression example = new YlsConfig.Progression();
        example.xp_curve_base = "100";
        example.xp_curve_growth = "50";
        example.xp_curve_power = "1.0";
        example.max_level = "10";
        example.points_per_level = "1";
        example.starting_points = "0";
        example.shared_progression = pack.shared_progression;
        example.vanilla_xp_mirror_enabled = pack.vanilla_xp_mirror_enabled;
        example.vanilla_xp_mirror_rate = pack.vanilla_xp_mirror_rate;
        return example;
    }

    static YlsConfig.Attributes attributes() {
        YlsConfig.Attributes example = new YlsConfig.Attributes();
        example.attributes = new String[] {
                "strength | Strength | Raises the damage of swords.",
                "dexterity | Dexterity | Raises the damage of bows, and of swords a little." };
        example.attribute_icons = new String[] { "strength = minecraft:iron_sword", "dexterity = minecraft:bow" };
        example.attribute_short_names = new String[] { "strength = Str", "dexterity = Dex" };
        return example;
    }

    /** No stat mappings: the example uses weapons only, so it needs no other mod. */
    static YlsConfig.Mappings mappings() {
        return new YlsConfig.Mappings();
    }

    /**
     * Every vanilla sword and the bow; 5% per weighted point, and the soft cap on above 5 weighted
     * points, so 9 points in one attribute reach it. The requirement penalty and the grade limits
     * stay the pack's.
     */
    static YlsConfig.Weapons weapons(YlsConfig.Weapons pack) {
        YlsConfig.Weapons example = new YlsConfig.Weapons();
        example.weapon_requirement_penalty = pack.weapon_requirement_penalty;
        example.weapon_grade_limits = pack.weapon_grade_limits;
        example.weapon_bonus_per_weighted_point = "5.0";
        example.weapon_soft_cap_enabled = "true";
        example.weapon_soft_cap_threshold = "5.0";
        example.weapon_bonus_after_soft_cap = "2.0";
        example.weapon_rules = new String[] {
                "minecraft:*_sword = strength:1.0, dexterity:0.5",
                "minecraft:bow = dexterity:1.0" };
        return example;
    }
}
