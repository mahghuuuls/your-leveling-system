package com.mahghuuuls.yourlevelingsystem.core.weapon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Finds the weapon rule of an item ID. An exact ID rule beats every pattern; among patterns, the
 * first match in list order wins. A pattern lookup scans the patterns, so callers cache the result
 * per item.
 */
public final class WeaponRuleIndex {

    private static final WeaponRuleIndex EMPTY = new WeaponRuleIndex(Collections.<WeaponRule>emptyList());

    private final List<WeaponRule> rules;
    private final Map<String, WeaponRule> exact = new HashMap<String, WeaponRule>();
    private final List<WeaponRule> patterns = new ArrayList<WeaponRule>();
    private final List<Pattern> compiled = new ArrayList<Pattern>();

    /** {@code rules} in list order. For a repeated exact ID the first rule is kept. */
    public WeaponRuleIndex(List<WeaponRule> rules) {
        this.rules = Collections.unmodifiableList(new ArrayList<WeaponRule>(rules));
        for (WeaponRule rule : rules) {
            if (rule.isPattern()) {
                patterns.add(rule);
                compiled.add(compile(rule.matcher()));
            } else if (!exact.containsKey(rule.matcher())) {
                exact.put(rule.matcher(), rule);
            }
        }
    }

    public static WeaponRuleIndex empty() {
        return EMPTY;
    }

    /** The rule of {@code itemId}, or null when no rule matches. */
    public WeaponRule resolve(String itemId) {
        WeaponRule rule = exact.get(itemId);
        if (rule != null) {
            return rule;
        }
        for (int i = 0; i < patterns.size(); i++) {
            if (compiled.get(i).matcher(itemId).matches()) {
                return patterns.get(i);
            }
        }
        return null;
    }

    /** All rules in list order. */
    public List<WeaponRule> rules() {
        return rules;
    }

    public int size() {
        return rules.size();
    }

    /** Each {@code *} matches any text, also none; every other character matches only itself. */
    static Pattern compile(String pattern) {
        StringBuilder regex = new StringBuilder();
        int start = 0;
        int star;
        while ((star = pattern.indexOf('*', start)) >= 0) {
            if (star > start) {
                regex.append(Pattern.quote(pattern.substring(start, star)));
            }
            regex.append(".*");
            start = star + 1;
        }
        if (start < pattern.length()) {
            regex.append(Pattern.quote(pattern.substring(start)));
        }
        return Pattern.compile(regex.toString(), Pattern.DOTALL);
    }
}
