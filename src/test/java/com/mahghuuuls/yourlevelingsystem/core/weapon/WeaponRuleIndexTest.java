package com.mahghuuuls.yourlevelingsystem.core.weapon;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeaponRuleIndexTest {

    private static WeaponRule rule(String matcher) {
        return new WeaponRule(matcher, Collections.singletonMap("strength", 1.0));
    }

    @Test
    void exactIdBeatsAPatternEvenWhenThePatternComesFirst() {
        WeaponRule pattern = rule("spartanweaponry:longbow_*");
        WeaponRule exact = rule("spartanweaponry:longbow_iron");
        WeaponRuleIndex index = new WeaponRuleIndex(Arrays.asList(pattern, exact));
        assertSame(exact, index.resolve("spartanweaponry:longbow_iron"));
        assertSame(pattern, index.resolve("spartanweaponry:longbow_wood"));
        assertSame(pattern, index.resolve("spartanweaponry:longbow_diamond"));
    }

    @Test
    void firstMatchingPatternWins() {
        WeaponRule daggers = rule("spartan*:dagger_*");
        WeaponRule everything = rule("spartanweaponry:*");
        assertSame(daggers, new WeaponRuleIndex(Arrays.asList(daggers, everything)).resolve("spartanweaponry:dagger_iron"));
        assertSame(everything, new WeaponRuleIndex(Arrays.asList(everything, daggers)).resolve("spartanweaponry:dagger_iron"));
    }

    @Test
    void itemWithoutAMatchingRuleHasNone() {
        WeaponRuleIndex index = new WeaponRuleIndex(Arrays.asList(rule("minecraft:iron_sword"), rule("spartan*:dagger_*")));
        assertNull(index.resolve("minecraft:stone_sword"));
        assertNull(WeaponRuleIndex.empty().resolve("minecraft:iron_sword"));
    }

    @Test
    void onlyTheStarIsAWildcard() {
        WeaponRule dotted = rule("mod:a.b*");
        WeaponRuleIndex index = new WeaponRuleIndex(Collections.singletonList(dotted));
        assertSame(dotted, index.resolve("mod:a.b"));
        assertSame(dotted, index.resolve("mod:a.b_long"));
        assertNull(index.resolve("mod:axb"));
        WeaponRule all = rule("*");
        assertSame(all, new WeaponRuleIndex(Collections.singletonList(all)).resolve("minecraft:stick"));
        WeaponRule swords = rule("*:*sword*");
        assertSame(swords, new WeaponRuleIndex(Collections.singletonList(swords)).resolve("spartanfire:greatsword_dragonbone"));
    }

    @Test
    void repeatedExactIdKeepsTheFirstRule() {
        WeaponRule first = rule("minecraft:iron_sword");
        WeaponRuleIndex index = new WeaponRuleIndex(Arrays.asList(first, rule("minecraft:iron_sword")));
        assertSame(first, index.resolve("minecraft:iron_sword"));
    }

    /** One pattern per Spartan weapon family, written as a pack author would; two exact IDs. */
    private static final String[] FAMILIES = {
        "dagger", "parrying", "longsword", "katana", "saber", "rapier", "greatsword", "hammer", "warhammer",
        "spear", "halberd", "pike", "lance", "longbow", "crossbow", "throwing", "javelin", "boomerang",
        "battleaxe", "mace", "glaive", "staff", "scythe", "club", "caestus"};

    @Test
    void everySpartanWeaponInTestPackResolvesToOneRuleAndNoAmmoOrPartDoes() throws IOException {
        List<WeaponRule> rules = new ArrayList<WeaponRule>();
        rules.add(rule("spartanweaponry:staff"));
        rules.add(rule("spartanweaponry:caestus"));
        for (String family : FAMILIES) {
            rules.add(rule("spartan*:" + family + "_*"));
        }
        WeaponRuleIndex index = new WeaponRuleIndex(rules);

        List<String> ids = spartanItemIds();
        assertEquals(554, ids.size());
        List<String> unmatched = new ArrayList<String>();
        int matched = 0;
        for (String id : ids) {
            if (index.resolve(id) == null) {
                unmatched.add(id);
            } else {
                matched++;
            }
        }
        assertEquals(528, matched, "unmatched: " + unmatched);
        for (String id : unmatched) {
            String path = id.substring(id.indexOf(':') + 1);
            boolean notAWeapon = path.startsWith("arrow_") || path.startsWith("bolt") || path.startsWith("quiver_")
                    || path.startsWith("shield_") || path.equals("material") || path.equals("dynamite")
                    || path.contains("handle") || path.contains("pole");
            assertTrue(notAWeapon, id + " has no rule but is not ammo, a quiver, a shield or a part");
        }
    }

    private static List<String> spartanItemIds() throws IOException {
        InputStream in = WeaponRuleIndexTest.class.getResourceAsStream("/spartan-item-ids.txt");
        assertNotNull(in, "spartan-item-ids.txt missing from test resources");
        List<String> ids = new ArrayList<String>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String id = line.trim();
                if (!id.isEmpty() && !id.startsWith("#")) {
                    ids.add(id);
                }
            }
        }
        return ids;
    }
}
