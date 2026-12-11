package com.mahghuuuls.yourlevelingsystem.integration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Reads the pack's attribute stat declarations, {@code short_name = attribute name[, display name]},
 * into stats with the ID {@code attribute:<short_name>}. Plain Java.
 */
public final class AttributeStatDeclarations {

    /** The provider part of every declared stat's ID. */
    public static final String PROVIDER = "attribute";

    private static final Pattern SHORT_NAME = Pattern.compile("[a-z0-9_]+");

    private AttributeStatDeclarations() {
    }

    /** One declared stat. */
    public static final class Declaration {

        private final String id;
        private final String attributeName;
        private final String displayName;

        Declaration(String id, String attributeName, String displayName) {
            this.id = id;
            this.attributeName = attributeName;
            this.displayName = displayName;
        }

        public String id() {
            return id;
        }

        public String attributeName() {
            return attributeName;
        }

        public String displayName() {
            return displayName;
        }
    }

    /**
     * The valid declarations of {@code lines}, in order. Every other line except a blank one warns
     * once and is skipped.
     *
     * @param covered the attributes built-in stats already use, by {@link #key}, each with that stat's ID
     */
    public static List<Declaration> parse(String[] lines, Map<String, String> covered, Consumer<String> warnings) {
        List<Declaration> declarations = new ArrayList<Declaration>();
        Set<String> ids = new HashSet<String>();
        Map<String, String> attributes = new HashMap<String, String>();
        for (String line : lines) {
            if (line == null || line.trim().isEmpty()) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq < 0) {
                skip(warnings, line, "it is not short_name = attribute name");
                continue;
            }
            String shortName = line.substring(0, eq).trim();
            String rest = line.substring(eq + 1);
            int comma = rest.indexOf(',');
            String attribute = (comma < 0 ? rest : rest.substring(0, comma)).trim();
            String name = comma < 0 ? "" : rest.substring(comma + 1).trim();
            String id = PROVIDER + ":" + shortName;
            if (!SHORT_NAME.matcher(shortName).matches()) {
                skip(warnings, line, "the short name '" + shortName + "' is not lower case letters, digits and _");
            } else if (attribute.isEmpty() || attribute.contains(" ")) {
                skip(warnings, line, "the attribute name '" + attribute + "' is empty or has a space");
            } else if (ids.contains(id)) {
                skip(warnings, line, "the short name '" + shortName + "' is already declared");
            } else if (attributes.containsKey(key(attribute))) {
                skip(warnings, line, "the attribute " + attribute + " is already declared as " + attributes.get(key(attribute)));
            } else if (covered.containsKey(key(attribute))) {
                skip(warnings, line, "the attribute " + attribute + " is already the built-in stat " + covered.get(key(attribute)) + "; map to that stat");
            } else {
                ids.add(id);
                attributes.put(key(attribute), id);
                declarations.add(new Declaration(id, attribute, name.isEmpty() ? attribute : name));
            }
        }
        return Collections.unmodifiableList(declarations);
    }

    /** Minecraft finds attributes by name in any case, so names are compared by this key. */
    public static String key(String attributeName) {
        return attributeName.toLowerCase(Locale.ROOT);
    }

    private static void skip(Consumer<String> warnings, String line, String reason) {
        warnings.accept("Config mappings.attribute_stats line '" + line.trim() + "' is skipped: " + reason + ".");
    }
}
