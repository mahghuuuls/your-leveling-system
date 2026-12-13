package com.mahghuuuls.yourlevelingsystem.config;

import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.build.AttributeIcon;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import com.mahghuuuls.yourlevelingsystem.core.rules.Defaults;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.core.stat.StatIds;
import com.mahghuuuls.yourlevelingsystem.core.stat.StatMapping;
import com.mahghuuuls.yourlevelingsystem.core.weapon.GradeLimits;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponBonusCurve;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRuleIndex;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRules;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * The single parser of the server settings. Every invalid value is reported with one warning that
 * names it and its default applies instead; an invalid line of a list is skipped.
 */
public final class RuleSetLoader {

    static final int MAX_LEVEL_LIMIT = 10000;
    static final int POINTS_LIMIT = 10000;
    static final int ATTRIBUTE_ID_MAX_LENGTH = 64;
    static final double RESPEC_MINUTES_LIMIT = 1000000;
    private static final Pattern ATTRIBUTE_ID = Pattern.compile("[a-z0-9_]+");
    /** Characters of item registry names, plus {@code *} for patterns. */
    private static final Pattern ITEM_MATCHER = Pattern.compile("[a-z0-9_.\\-/:*]+");
    private static final String RULE_SYNTAX = "item_id_or_pattern = attribute_id:weight, ... | requires attribute_id:points, ...";
    private static final String REQUIRES = "requires";
    private static final String MAPPING_SYNTAX = "attribute_id = stat_id : amount per point";

    private RuleSetLoader() {
    }

    /**
     * Reads the settings loaded from the config file. Call once per server start.
     *
     * @param itemKnown whether an item ID (lower case, {@code namespace:path}) is registered
     */
    public static RuleSet loadServerSettings(Predicate<String> itemKnown, Consumer<String> warnings) {
        return load(YlsConfig.progression, YlsConfig.attributes, YlsConfig.mappings, YlsConfig.weapons, YlsConfig.respec,
                YlsConfig.debug, itemKnown, warnings);
    }

    static RuleSet load(YlsConfig.Progression progression, YlsConfig.Attributes attributes, YlsConfig.Weapons weapons,
            YlsConfig.Debug debug, Consumer<String> warnings) {
        return load(progression, attributes, new YlsConfig.Mappings(), weapons, debug, warnings);
    }

    static RuleSet load(YlsConfig.Progression progression, YlsConfig.Attributes attributes, YlsConfig.Mappings mappings,
            YlsConfig.Weapons weapons, YlsConfig.Debug debug, Consumer<String> warnings) {
        return load(progression, attributes, mappings, weapons, new YlsConfig.Respec(), debug, warnings);
    }

    static RuleSet load(YlsConfig.Progression progression, YlsConfig.Attributes attributes, YlsConfig.Mappings mappings,
            YlsConfig.Weapons weapons, YlsConfig.Respec respec, YlsConfig.Debug debug, Consumer<String> warnings) {
        return load(progression, attributes, mappings, weapons, respec, debug, id -> true, warnings);
    }

    static RuleSet load(YlsConfig.Progression progression, YlsConfig.Attributes attributes, YlsConfig.Mappings mappings,
            YlsConfig.Weapons weapons, YlsConfig.Respec respec, YlsConfig.Debug debug,
            Predicate<String> itemKnown, Consumer<String> warnings) {
        boolean example = onOff("debug.example_config_enabled", debug.example_config_enabled, Defaults.EXAMPLE_CONFIG_ENABLED, warnings);
        if (example) {
            progression = ExampleConfig.progression(progression);
            attributes = ExampleConfig.attributes();
            mappings = ExampleConfig.mappings();
            weapons = ExampleConfig.weapons(weapons);
        }
        ProgressionRules progressionRules = loadProgression(progression, warnings);
        boolean shared = onOff("progression.shared_progression", progression.shared_progression, Defaults.SHARED_PROGRESSION, warnings);
        boolean mirrorEnabled = onOff("progression.vanilla_xp_mirror_enabled", progression.vanilla_xp_mirror_enabled,
                Defaults.VANILLA_XP_MIRROR_ENABLED, warnings);
        double mirrorRate = nonNegativeNumber("progression.vanilla_xp_mirror_rate", progression.vanilla_xp_mirror_rate,
                Defaults.VANILLA_XP_MIRROR_RATE, warnings);
        List<AttributeDefinition> attributeList = parseAttributes(attributes.attributes, warnings);
        Set<String> attributeIds = new HashSet<String>();
        for (AttributeDefinition attribute : attributeList) {
            attributeIds.add(attribute.id());
        }
        attributeList = withIcons(attributeList, parseIcons(attributes.attribute_icons, attributeIds, itemKnown, warnings));
        attributeList = withShortNames(attributeList, parseShortNames(attributes.attribute_short_names, attributeIds, warnings));
        WeaponRules weaponRules = new WeaponRules(loadWeaponCurve(weapons, warnings),
                new WeaponRuleIndex(parseWeaponRules(weapons.weapon_rules, attributeIds, warnings)),
                nonNegativeNumber("weapons.weapon_requirement_penalty", weapons.weapon_requirement_penalty,
                        Defaults.WEAPON_REQUIREMENT_PENALTY, warnings),
                loadGradeLimits(weapons.weapon_grade_limits, warnings));
        List<StatMapping> mappingList = parseMappings(mappings.mappings, attributeIds, warnings);
        boolean debugView = onOff("debug.debug_view_enabled", debug.debug_view_enabled, Defaults.DEBUG_VIEW_ENABLED, warnings);
        long cooldownTicks = minutesToTicks(boundedNumber("respec.respec_cooldown", respec.respec_cooldown, RESPEC_MINUTES_LIMIT,
                Defaults.RESPEC_COOLDOWN, warnings));
        boolean buildSlots = onOff("respec.build_slots_enabled", respec.build_slots_enabled, Defaults.BUILD_SLOTS_ENABLED, warnings);
        return RuleSet.builder(progressionRules).sharedProgression(shared).debugView(debugView).attributes(attributeList)
                .weapons(weaponRules).mappings(mappingList).vanillaXpMirror(mirrorEnabled, mirrorRate)
                .respec(cooldownTicks).buildSlots(buildSlots).exampleConfig(example).build();
    }

    /** Whole server ticks in {@code minutes}, rounded to the nearest tick. */
    static long minutesToTicks(double minutes) {
        return Math.round(minutes * RuleSet.TICKS_PER_MINUTE);
    }

    private static ProgressionRules loadProgression(YlsConfig.Progression config, Consumer<String> warnings) {
        int maxLevel = wholeNumber("progression.max_level", config.max_level, 1, MAX_LEVEL_LIMIT, Defaults.MAX_LEVEL, warnings);
        int startingPoints = wholeNumber("progression.starting_points", config.starting_points, 0, POINTS_LIMIT, Defaults.STARTING_POINTS, warnings);
        int pointsPerLevel = wholeNumber("progression.points_per_level", config.points_per_level, 0, POINTS_LIMIT, Defaults.POINTS_PER_LEVEL, warnings);

        long[] explicitList = parseExplicitList(config.xp_per_level, warnings);
        if (explicitList != null) {
            if (explicitList.length + 1 < maxLevel) {
                warnings.accept("Config progression.xp_per_level has " + explicitList.length
                        + " valid entries, so the highest reachable level is " + (explicitList.length + 1)
                        + " (max_level is " + maxLevel + ").");
            }
            return ProgressionRules.explicit(explicitList, maxLevel, startingPoints, pointsPerLevel);
        }

        int base = wholeNumber("progression.xp_curve_base", config.xp_curve_base, 1, Integer.MAX_VALUE, Defaults.XP_CURVE_BASE, warnings);
        int growth = wholeNumber("progression.xp_curve_growth", config.xp_curve_growth, 0, Integer.MAX_VALUE, Defaults.XP_CURVE_GROWTH, warnings);
        double power = nonNegativeNumber("progression.xp_curve_power", config.xp_curve_power, Defaults.XP_CURVE_POWER, warnings);
        return ProgressionRules.formula(base, growth, power, maxLevel, startingPoints, pointsPerLevel);
    }

    /** Returns null when the list has no valid entry. */
    private static long[] parseExplicitList(String[] lines, Consumer<String> warnings) {
        List<Long> values = new ArrayList<Long>();
        for (String line : lines) {
            String entry = line == null ? "" : line.trim();
            if (entry.isEmpty()) {
                continue;
            }
            long value;
            try {
                value = Long.parseLong(entry);
            } catch (NumberFormatException e) {
                value = 0;
            }
            if (value < 1) {
                warnings.accept("Config progression.xp_per_level entry '" + entry
                        + "' is not a whole number of at least 1; it is skipped, so the entries after it move up one level.");
                continue;
            }
            values.add(value);
        }
        if (values.isEmpty()) {
            return null;
        }
        long[] result = new long[values.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = values.get(i);
        }
        return result;
    }

    /** Lines {@code id | Display Name | optional description}; a bad line is skipped with a warning that quotes it. */
    private static List<AttributeDefinition> parseAttributes(String[] lines, Consumer<String> warnings) {
        List<AttributeDefinition> result = new ArrayList<AttributeDefinition>();
        Set<String> seen = new HashSet<String>();
        for (String line : lines) {
            String text = line == null ? "" : line.trim();
            if (text.isEmpty()) {
                continue;
            }
            String[] parts = text.split("\\|", 3);
            String id = parts[0].trim();
            String name = parts.length > 1 ? parts[1].trim() : "";
            String description = parts.length > 2 ? parts[2].trim() : "";
            String problem = null;
            if (!ATTRIBUTE_ID.matcher(id).matches() || id.length() > ATTRIBUTE_ID_MAX_LENGTH) {
                problem = "the id '" + id + "' is not 1 to " + ATTRIBUTE_ID_MAX_LENGTH + " lower case letters, digits or _";
            } else if (name.isEmpty()) {
                problem = "it has no display name (write id | Display Name)";
            } else if (!seen.add(id)) {
                problem = "the id '" + id + "' is already used by an earlier line";
            }
            if (problem != null) {
                warnings.accept("Config attributes.attributes line '" + text + "' is skipped: " + problem + ".");
                continue;
            }
            result.add(new AttributeDefinition(id, name, description));
        }
        return result;
    }

    /**
     * Lines {@code attribute_id = icon}; a bad line is skipped with a warning that quotes it. An item
     * icon must be registered ({@code itemKnown}); a texture cannot be checked on the server, so the
     * client skips a texture it cannot load.
     */
    static Map<String, String> parseIcons(String[] lines, Set<String> attributeIds, Predicate<String> itemKnown,
            Consumer<String> warnings) {
        Map<String, String> icons = new LinkedHashMap<String, String>();
        for (String line : lines) {
            String text = line == null ? "" : line.trim();
            if (text.isEmpty()) {
                continue;
            }
            int equals = text.indexOf('=');
            String id = equals < 0 ? "" : text.substring(0, equals).trim();
            AttributeIcon icon = equals < 0 ? null : AttributeIcon.parse(text.substring(equals + 1));
            String problem = null;
            if (equals < 0) {
                problem = "it has no = (write attribute_id = icon)";
            } else if (!attributeIds.contains(id)) {
                problem = "no attribute has the id '" + id + "'";
            } else if (icons.containsKey(id)) {
                problem = "'" + id + "' already has an icon from an earlier line";
            } else if (icon == null) {
                problem = "'" + text.substring(equals + 1).trim() + "' is not an item ID (namespace:item, optional @metadata from 0 to 32767) or a texture ending in .png";
            } else if (icon.kind() == AttributeIcon.Kind.ITEM && !itemKnown.test(icon.location())) {
                problem = "no item '" + icon.location() + "' is registered";
            }
            if (problem != null) {
                warnings.accept("Config attributes.attribute_icons line '" + text + "' is skipped: " + problem + ".");
                continue;
            }
            icons.put(id, icon.text());
        }
        return icons;
    }

    /**
     * Lines {@code attribute_id = Short}; a bad line is skipped with a warning that quotes it.
     */
    static Map<String, String> parseShortNames(String[] lines, Set<String> attributeIds, Consumer<String> warnings) {
        Map<String, String> names = new LinkedHashMap<String, String>();
        for (String line : lines) {
            String text = trimmed(line);
            if (text.isEmpty()) {
                continue;
            }
            int equals = text.indexOf('=');
            String id = equals < 0 ? "" : text.substring(0, equals).trim();
            String name = equals < 0 ? "" : text.substring(equals + 1).trim();
            String problem = null;
            if (equals < 0) {
                problem = "it has no = (write attribute_id = Short)";
            } else if (!attributeIds.contains(id)) {
                problem = "'" + id + "' is not in attributes.attributes";
            } else if (names.containsKey(id)) {
                problem = "'" + id + "' already has a short name from an earlier line";
            } else if (name.isEmpty()) {
                problem = "it has no short name after =";
            }
            if (problem != null) {
                warnings.accept("Config attributes.attribute_short_names line '" + text + "' is skipped: " + problem + ".");
                continue;
            }
            names.put(id, name);
        }
        return names;
    }

    private static List<AttributeDefinition> withShortNames(List<AttributeDefinition> attributes, Map<String, String> names) {
        List<AttributeDefinition> result = new ArrayList<AttributeDefinition>();
        for (AttributeDefinition attribute : attributes) {
            String name = names.get(attribute.id());
            result.add(name == null ? attribute : attribute.withShortName(name));
        }
        return result;
    }

    /** {@code weapons.weapon_grade_limits}; an invalid value warns and gives the defaults. */
    static GradeLimits loadGradeLimits(String text, Consumer<String> warnings) {
        try {
            return GradeLimits.parse(text);
        } catch (IllegalArgumentException e) {
            warnings.accept(invalid("weapons.weapon_grade_limits", text, "grade:weight for S, A, B, C and D, falling ("
                    + e.getMessage() + ")", Defaults.WEAPON_GRADE_LIMITS));
            return GradeLimits.defaults();
        }
    }

    private static List<AttributeDefinition> withIcons(List<AttributeDefinition> attributes, Map<String, String> icons) {
        List<AttributeDefinition> result = new ArrayList<AttributeDefinition>(attributes.size());
        for (AttributeDefinition attribute : attributes) {
            String icon = icons.get(attribute.id());
            result.add(icon == null ? attribute : attribute.withIcon(icon));
        }
        return result;
    }

    /**
     * Lines {@code attribute_id = stat_id : amount per point} in list order; a bad line is skipped
     * with a warning that quotes it. Whether the stat exists is checked at server start, against
     * the registered stats.
     */
    private static List<StatMapping> parseMappings(String[] lines, Set<String> attributeIds, Consumer<String> warnings) {
        List<StatMapping> result = new ArrayList<StatMapping>();
        Set<String> seen = new HashSet<String>();
        for (String line : lines) {
            String text = trimmed(line);
            if (text.isEmpty()) {
                continue;
            }
            int equals = text.indexOf('=');
            int colon = text.lastIndexOf(':');
            String problem = null;
            String attribute = "";
            String stat = "";
            double perPoint = Double.NaN;
            if (equals < 0 || colon < equals || text.indexOf(':', equals) == colon) {
                problem = "it is not " + MAPPING_SYNTAX;
            } else {
                attribute = text.substring(0, equals).trim();
                stat = text.substring(equals + 1, colon).trim().toLowerCase(Locale.ROOT);
                String amount = text.substring(colon + 1).trim();
                try {
                    perPoint = Double.parseDouble(amount);
                } catch (NumberFormatException e) {
                    perPoint = Double.NaN;
                }
                if (!attributeIds.contains(attribute)) {
                    problem = "the attribute '" + attribute + "' is not in attributes.attributes";
                } else if (!StatIds.isValid(stat)) {
                    problem = "'" + stat + "' is not a stat ID like critworks:additional_chance";
                } else if (Double.isNaN(perPoint) || Double.isInfinite(perPoint) || perPoint == 0) {
                    problem = "the amount '" + amount + "' is not a number other than 0";
                } else if (!seen.add(attribute + "=" + stat)) {
                    problem = "an earlier line already maps " + attribute + " to " + stat;
                }
            }
            if (problem != null) {
                warnings.accept("Config mappings.mappings line '" + text + "' is skipped: " + problem + ".");
                continue;
            }
            result.add(new StatMapping(attribute, stat, perPoint, text));
        }
        return result;
    }

    private static WeaponBonusCurve loadWeaponCurve(YlsConfig.Weapons config, Consumer<String> warnings) {
        return new WeaponBonusCurve(
                nonNegativeNumber("weapons.weapon_bonus_per_weighted_point", config.weapon_bonus_per_weighted_point,
                        Defaults.WEAPON_BONUS_PER_WEIGHTED_POINT, warnings),
                onOff("weapons.weapon_soft_cap_enabled", config.weapon_soft_cap_enabled, Defaults.WEAPON_SOFT_CAP_ENABLED, warnings),
                nonNegativeNumber("weapons.weapon_soft_cap_threshold", config.weapon_soft_cap_threshold,
                        Defaults.WEAPON_SOFT_CAP_THRESHOLD, warnings),
                nonNegativeNumber("weapons.weapon_bonus_after_soft_cap", config.weapon_bonus_after_soft_cap,
                        Defaults.WEAPON_BONUS_AFTER_SOFT_CAP, warnings));
    }

    /**
     * Lines {@code item_id_or_pattern = attribute_id:weight, ... | requires attribute_id:points, ...}
     * in list order; the weights or the requirements part may be left out, not both. A bad line is
     * skipped with a warning that quotes it. Item IDs and patterns are compared in lower case, as
     * registry names are.
     */
    private static List<WeaponRule> parseWeaponRules(String[] lines, Set<String> attributeIds, Consumer<String> warnings) {
        List<WeaponRule> result = new ArrayList<WeaponRule>();
        Set<String> seen = new HashSet<String>();
        for (String line : lines) {
            String text = trimmed(line);
            if (text.isEmpty()) {
                continue;
            }
            int equals = text.indexOf('=');
            String problem;
            String matcher = null;
            Map<String, Double> weights = new LinkedHashMap<String, Double>();
            Map<String, Integer> requirements = new LinkedHashMap<String, Integer>();
            if (equals < 0) {
                problem = "it has no = (write " + RULE_SYNTAX + ")";
            } else {
                matcher = text.substring(0, equals).trim().toLowerCase(Locale.ROOT);
                problem = matcherProblem(matcher);
                if (problem == null && seen.contains(matcher)) {
                    problem = "'" + matcher + "' is already used by an earlier line";
                }
                if (problem == null) {
                    problem = parseRuleBody(text.substring(equals + 1), attributeIds, weights, requirements);
                }
            }
            if (problem != null) {
                warnings.accept("Config weapons.weapon_rules line '" + text + "' is skipped: " + problem + ".");
                continue;
            }
            seen.add(matcher);
            result.add(new WeaponRule(matcher, weights, requirements));
        }
        return result;
    }

    /** Null when {@code matcher} is an item ID ({@code namespace:path}) or a pattern with {@code *}. */
    private static String matcherProblem(String matcher) {
        if (matcher.isEmpty()) {
            return "it has no item ID or pattern before =";
        }
        if (!ITEM_MATCHER.matcher(matcher).matches()) {
            return "'" + matcher + "' is not an item ID or pattern (allowed: lower case letters, digits, _ - . / : and *)";
        }
        int colon = matcher.indexOf(':');
        if (colon != matcher.lastIndexOf(':')) {
            return "'" + matcher + "' has more than one :";
        }
        boolean pattern = matcher.indexOf('*') >= 0;
        if (!pattern && (colon <= 0 || colon == matcher.length() - 1)) {
            return "'" + matcher + "' is not an item ID like minecraft:iron_sword and has no *";
        }
        return null;
    }

    /**
     * Fills {@code weights} and {@code requirements} from
     * {@code attribute_id:weight, ... | requires attribute_id:points, ...}; returns the problem or null.
     */
    private static String parseRuleBody(String text, Set<String> attributeIds, Map<String, Double> weights,
            Map<String, Integer> requirements) {
        int bar = text.indexOf('|');
        String weightText = bar < 0 ? text : text.substring(0, bar);
        if (bar >= 0) {
            if (text.indexOf('|', bar + 1) >= 0) {
                return "it has more than one |";
            }
            String requiresText = text.substring(bar + 1).trim();
            if (!requiresText.startsWith(REQUIRES + " ") && !requiresText.equals(REQUIRES)) {
                return "the part after | does not start with '" + REQUIRES + "' (write " + RULE_SYNTAX + ")";
            }
            String problem = parseRequirements(requiresText.substring(REQUIRES.length()), attributeIds, requirements);
            if (problem != null) {
                return problem;
            }
        }
        if (weightText.trim().isEmpty()) {
            return bar < 0 ? "it has no attribute weights after = (write " + RULE_SYNTAX + ")" : null;
        }
        return parseWeights(weightText, attributeIds, weights);
    }

    /** Fills {@code requirements} from {@code attribute_id:points, ...}; returns the problem or null. */
    private static String parseRequirements(String text, Set<String> attributeIds, Map<String, Integer> requirements) {
        if (text.trim().isEmpty()) {
            return "it has no requirements after '" + REQUIRES + "'";
        }
        for (String part : text.split(",", -1)) {
            String entry = part.trim();
            int colon = entry.lastIndexOf(':');
            if (colon < 0) {
                return "the requirement '" + entry + "' is not attribute_id:points";
            }
            String id = entry.substring(0, colon).trim();
            String pointsText = entry.substring(colon + 1).trim();
            if (!attributeIds.contains(id)) {
                return "the required attribute '" + id + "' is not in attributes.attributes";
            }
            int points;
            try {
                points = Integer.parseInt(pointsText);
            } catch (NumberFormatException e) {
                points = 0;
            }
            if (points < 1) {
                return "the required points '" + pointsText + "' of " + id + " are not a whole number of at least 1";
            }
            if (requirements.put(id, points) != null) {
                return "it requires the attribute " + id + " twice";
            }
        }
        return null;
    }

    /** Fills {@code weights} from {@code attribute_id:weight, ...}; returns the problem or null. */
    private static String parseWeights(String text, Set<String> attributeIds, Map<String, Double> weights) {
        for (String part : text.split(",", -1)) {
            String entry = part.trim();
            int colon = entry.lastIndexOf(':');
            if (colon < 0) {
                return "the weight entry '" + entry + "' is not attribute_id:weight";
            }
            String id = entry.substring(0, colon).trim();
            String weightText = entry.substring(colon + 1).trim();
            if (!attributeIds.contains(id)) {
                return "the attribute '" + id + "' is not in attributes.attributes";
            }
            double weight;
            try {
                weight = Double.parseDouble(weightText);
            } catch (NumberFormatException e) {
                weight = Double.NaN;
            }
            if (!(weight > 0) || Double.isInfinite(weight)) {
                return "the weight '" + weightText + "' of " + id + " is not a number above 0";
            }
            if (weights.put(id, weight) != null) {
                return "it names the attribute " + id + " twice";
            }
        }
        return null;
    }

    private static int wholeNumber(String key, String text, int min, int max, int fallback, Consumer<String> warnings) {
        try {
            int value = Integer.parseInt(trimmed(text));
            if (value >= min && value <= max) {
                return value;
            }
        } catch (NumberFormatException e) {
            // reported below
        }
        String allowed = max == Integer.MAX_VALUE ? "a whole number of at least " + min : "a whole number from " + min + " to " + max;
        warnings.accept(invalid(key, text, allowed, String.valueOf(fallback)));
        return fallback;
    }

    private static double nonNegativeNumber(String key, String text, double fallback, Consumer<String> warnings) {
        try {
            double value = Double.parseDouble(trimmed(text));
            if (value >= 0 && !Double.isInfinite(value)) {
                return value;
            }
        } catch (NumberFormatException e) {
            // reported below
        }
        warnings.accept(invalid(key, text, "a number of at least 0", String.valueOf(fallback)));
        return fallback;
    }

    private static double boundedNumber(String key, String text, double max, double fallback, Consumer<String> warnings) {
        try {
            double value = Double.parseDouble(trimmed(text));
            if (value >= 0 && value <= max) {
                return value;
            }
        } catch (NumberFormatException e) {
            // reported below
        }
        warnings.accept(invalid(key, text, "a number from 0 to " + (long) max, String.valueOf(fallback)));
        return fallback;
    }

    /** This client's {@code client.weapon_scaling_show_weights}; an invalid value warns and gives the default. */
    public static boolean loadWeaponScalingShowWeights(YlsConfig.Client client, Consumer<String> warnings) {
        return onOff("client.weapon_scaling_show_weights", client.weapon_scaling_show_weights,
                Defaults.WEAPON_SCALING_SHOW_WEIGHTS, warnings);
    }

    /** This client's {@code client.unspent_points_hud_enabled}; an invalid value warns and gives the default. */
    public static boolean loadUnspentPointsHudEnabled(YlsConfig.Client client, Consumer<String> warnings) {
        return onOff("client.unspent_points_hud_enabled", client.unspent_points_hud_enabled,
                Defaults.UNSPENT_POINTS_HUD_ENABLED, warnings);
    }

    private static boolean onOff(String key, String text, boolean fallback, Consumer<String> warnings) {
        String value = trimmed(text).toLowerCase(Locale.ROOT);
        if (value.equals("true") || value.equals("false")) {
            return value.equals("true");
        }
        warnings.accept(invalid(key, text, "true or false", String.valueOf(fallback)));
        return fallback;
    }

    private static String trimmed(String text) {
        return text == null ? "" : text.trim();
    }

    private static String invalid(String key, String value, String allowed, String fallback) {
        return "Config " + key + " = " + value + " is invalid (allowed: " + allowed + "); the default " + fallback + " applies.";
    }
}
