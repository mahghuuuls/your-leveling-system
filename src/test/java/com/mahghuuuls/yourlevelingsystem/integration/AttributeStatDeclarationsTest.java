package com.mahghuuuls.yourlevelingsystem.integration;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pack's attribute stat declarations: IDs, names, and the lines that are skipped. */
class AttributeStatDeclarationsTest {

    private static final Map<String, String> COVERED =
            Collections.singletonMap("backstabworks.backstabdamage", "backstabworks:backstab_damage");

    @Test
    void aDeclarationGivesAnAttributeIdAndItsNameOrTheAttributeName() {
        List<String> warnings = new ArrayList<String>();
        List<AttributeStatDeclarations.Declaration> declared = AttributeStatDeclarations.parse(new String[] {
                "max_health = generic.maxHealth, Max Health", " speed=generic.movementSpeed ", ""}, COVERED, warnings::add);
        assertEquals(2, declared.size());
        assertEquals("attribute:max_health", declared.get(0).id());
        assertEquals("generic.maxHealth", declared.get(0).attributeName());
        assertEquals("Max Health", declared.get(0).displayName());
        assertEquals("attribute:speed", declared.get(1).id());
        assertEquals("generic.movementSpeed", declared.get(1).displayName());
        assertTrue(warnings.isEmpty(), warnings.toString());
    }

    @Test
    void badRepeatedAndCoveredLinesWarnOnceEachAndAreSkipped() {
        List<String> warnings = new ArrayList<String>();
        List<AttributeStatDeclarations.Declaration> declared = AttributeStatDeclarations.parse(new String[] {
                "no equals sign",
                "Max_Health = generic.maxHealth",
                "health = ",
                "health = generic max health",
                "health = generic.maxHealth",
                "health = generic.armor",
                "health_again = generic.maxHealth",
                "health_case = GENERIC.MAXHEALTH",
                "backstab = backstabworks.backstabDamage",
                "backstab_case = backstabworks.BackstabDamage"}, COVERED, warnings::add);
        assertEquals(1, declared.size());
        assertEquals("attribute:health", declared.get(0).id());
        assertEquals(9, warnings.size(), warnings.toString());
        assertTrue(warnings.get(7).contains("backstabworks:backstab_damage"), warnings.get(7));
        assertTrue(warnings.get(8).contains("backstabworks:backstab_damage"), warnings.get(8));
        for (String warning : warnings) {
            assertTrue(warning.startsWith("Config mappings.attribute_stats line '"), warning);
        }
    }
}
