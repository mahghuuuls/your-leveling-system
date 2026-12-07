package com.mahghuuuls.yourlevelingsystem.config;

import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import com.mahghuuuls.yourlevelingsystem.core.rules.Defaults;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * The single parser of the server settings. Every invalid value is reported with one warning that
 * names it and its default applies instead; an invalid line of a list is skipped.
 */
public final class RuleSetLoader {

    static final int MAX_LEVEL_LIMIT = 10000;
    static final int POINTS_LIMIT = 10000;
    static final int ATTRIBUTE_ID_MAX_LENGTH = 64;
    private static final Pattern ATTRIBUTE_ID = Pattern.compile("[a-z0-9_]+");

    private RuleSetLoader() {
    }

    /** Reads the settings loaded from the config file. Call once per server start. */
    public static RuleSet loadServerSettings(Consumer<String> warnings) {
        return load(YlsConfig.progression, YlsConfig.attributes, YlsConfig.debug, warnings);
    }

    static RuleSet load(YlsConfig.Progression progression, YlsConfig.Attributes attributes, YlsConfig.Debug debug,
            Consumer<String> warnings) {
        return new RuleSet(
                loadProgression(progression, warnings),
                onOff("progression.shared_progression", progression.shared_progression, Defaults.SHARED_PROGRESSION, warnings),
                onOff("debug.debug_view_enabled", debug.debug_view_enabled, Defaults.DEBUG_VIEW_ENABLED, warnings),
                parseAttributes(attributes.attributes, warnings));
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
        double power = power(config.xp_curve_power, warnings);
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

    private static double power(String text, Consumer<String> warnings) {
        try {
            double value = Double.parseDouble(trimmed(text));
            if (value >= 0 && !Double.isInfinite(value)) {
                return value;
            }
        } catch (NumberFormatException e) {
            // reported below
        }
        warnings.accept(invalid("progression.xp_curve_power", text, "a number of at least 0", String.valueOf(Defaults.XP_CURVE_POWER)));
        return Defaults.XP_CURVE_POWER;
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
