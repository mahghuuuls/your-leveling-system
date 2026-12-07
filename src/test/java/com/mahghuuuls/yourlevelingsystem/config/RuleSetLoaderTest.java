package com.mahghuuuls.yourlevelingsystem.config;

import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleSetLoaderTest {

    private final List<String> warnings = new ArrayList<String>();

    private RuleSet load(YlsConfig.Progression progression, YlsConfig.Debug debug) {
        return RuleSetLoader.load(progression, new YlsConfig.Attributes(), debug, warnings::add);
    }

    @Test
    void shippedConfigGivesTheDocumentedCurveWithoutWarnings() {
        RuleSet rules = load(new YlsConfig.Progression(), new YlsConfig.Debug());
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals(50, rules.progression().maxLevel());
        assertEquals(63700, rules.progression().totalXpToReach(50));
        assertEquals(0, rules.progression().progress(0).budget());
        assertTrue(rules.sharedProgression());
        assertFalse(rules.debugViewEnabled());
        assertTrue(rules.attributes().isEmpty());
    }

    @Test
    void invalidMaxLevelWarnsOnceAndUsesTheDefault() {
        YlsConfig.Progression progression = new YlsConfig.Progression();
        progression.max_level = "0";
        RuleSet rules = load(progression, new YlsConfig.Debug());
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("progression.max_level = 0"), warnings.get(0));
        assertEquals(50, rules.progression().maxLevel());
    }

    @Test
    void invalidPowerWarnsOnceAndUsesTheDefault() {
        YlsConfig.Progression progression = new YlsConfig.Progression();
        progression.xp_curve_power = "-1";
        RuleSet rules = load(progression, new YlsConfig.Debug());
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("progression.xp_curve_power"), warnings.get(0));
        assertEquals(63700, rules.progression().totalXpToReach(50));
    }

    @Test
    void negativePointsWarnAndUseTheDefaults() {
        YlsConfig.Progression progression = new YlsConfig.Progression();
        progression.points_per_level = "-1";
        progression.starting_points = "10001";
        RuleSet rules = load(progression, new YlsConfig.Debug());
        assertEquals(2, warnings.size(), warnings.toString());
        assertEquals(3, rules.progression().progress(450).budget());
    }

    @Test
    void validValuesApply() {
        YlsConfig.Progression progression = new YlsConfig.Progression();
        progression.max_level = "51";
        progression.starting_points = "2";
        progression.shared_progression = "false";
        YlsConfig.Debug debug = new YlsConfig.Debug();
        debug.debug_view_enabled = " TRUE ";
        RuleSet rules = load(progression, debug);
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals(51, rules.progression().maxLevel());
        assertEquals(2, rules.progression().progress(0).budget());
        assertFalse(rules.sharedProgression());
        assertTrue(rules.debugViewEnabled());
    }

    @Test
    void explicitListReplacesTheCurveAndWarnsWhenShort() {
        YlsConfig.Progression progression = new YlsConfig.Progression();
        progression.xp_per_level = new String[] {"10", " 20 ", "", "30"};
        RuleSet rules = load(progression, new YlsConfig.Debug());
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("highest reachable level is 4"), warnings.get(0));
        assertEquals(2, rules.progression().progress(10).level());
        assertEquals(4, rules.progression().progress(60).level());
    }

    @Test
    void invalidExplicitEntryIsSkippedAndTheOthersStillApply() {
        YlsConfig.Progression progression = new YlsConfig.Progression();
        progression.xp_per_level = new String[] {"10", "abc", "0", "30"};
        RuleSet rules = load(progression, new YlsConfig.Debug());
        assertEquals(3, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("'abc'") && warnings.get(0).contains("move up one level"), warnings.get(0));
        assertTrue(warnings.get(1).contains("'0'"), warnings.get(1));
        assertTrue(warnings.get(2).contains("highest reachable level is 3"), warnings.get(2));
        assertEquals(2, rules.progression().progress(10).level());
        assertEquals(3, rules.progression().progress(40).level());
    }

    @Test
    void explicitListWithoutValidEntriesFallsBackToTheCurve() {
        YlsConfig.Progression progression = new YlsConfig.Progression();
        progression.xp_per_level = new String[] {"abc"};
        RuleSet rules = load(progression, new YlsConfig.Debug());
        assertEquals(1, warnings.size(), warnings.toString());
        assertEquals(63700, rules.progression().totalXpToReach(50));
    }

    @Test
    void textThatIsNotANumberWarnsAndUsesTheDefault() {
        YlsConfig.Progression progression = new YlsConfig.Progression();
        progression.max_level = "abc";
        progression.xp_curve_power = "one";
        progression.xp_curve_growth = "2.5";
        RuleSet rules = load(progression, new YlsConfig.Debug());
        assertEquals(3, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("progression.max_level = abc"), warnings.get(0));
        assertTrue(warnings.get(1).contains("progression.xp_curve_growth = 2.5"), warnings.get(1));
        assertTrue(warnings.get(2).contains("progression.xp_curve_power = one"), warnings.get(2));
        assertEquals(50, rules.progression().maxLevel());
        assertEquals(63700, rules.progression().totalXpToReach(50));
    }

    @Test
    void onOffTextThatIsNotTrueOrFalseWarnsAndUsesTheDefault() {
        YlsConfig.Progression progression = new YlsConfig.Progression();
        progression.shared_progression = "treu";
        YlsConfig.Debug debug = new YlsConfig.Debug();
        debug.debug_view_enabled = "yes";
        RuleSet rules = load(progression, debug);
        assertEquals(2, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("progression.shared_progression = treu"), warnings.get(0));
        assertTrue(warnings.get(1).contains("debug.debug_view_enabled = yes"), warnings.get(1));
        assertTrue(rules.sharedProgression());
        assertFalse(rules.debugViewEnabled());
    }

    private RuleSet loadAttributes(String... lines) {
        YlsConfig.Attributes attributes = new YlsConfig.Attributes();
        attributes.attributes = lines;
        return RuleSetLoader.load(new YlsConfig.Progression(), attributes, new YlsConfig.Debug(), warnings::add);
    }

    @Test
    void attributeLinesKeepTheirOrderNameAndDescription() {
        RuleSet rules = loadAttributes("luck | Luck", " intellect|Intellect | Raises spell power | and range ", "");
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals(2, rules.attributes().size());
        AttributeDefinition luck = rules.attributes().get(0);
        AttributeDefinition intellect = rules.attributes().get(1);
        assertEquals("luck", luck.id());
        assertEquals("Luck", luck.displayName());
        assertEquals("", luck.description());
        assertEquals("intellect", intellect.id());
        assertEquals("Raises spell power | and range", intellect.description());
        assertEquals(2, rules.attributeIds().size());
        assertTrue(rules.attributeIds().contains("intellect"));
    }

    @Test
    void malformedAttributeLineIsSkippedWithOneWarningAndTheOthersLoad() {
        RuleSet rules = loadAttributes("luck | Luck", "Bad Id | Bad", "nameless", "luck | Luck again", "strength | Strength");
        assertEquals(3, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("'Bad Id | Bad'") && warnings.get(0).contains("lower case"), warnings.get(0));
        assertTrue(warnings.get(1).contains("'nameless'") && warnings.get(1).contains("no display name"), warnings.get(1));
        assertTrue(warnings.get(2).contains("'luck | Luck again'") && warnings.get(2).contains("already used"), warnings.get(2));
        assertEquals(2, rules.attributes().size());
        assertEquals("luck", rules.attributes().get(0).id());
        assertEquals("Luck", rules.attributes().get(0).displayName());
        assertEquals("strength", rules.attributes().get(1).id());
    }

    @Test
    void attributeIdLongerThanTheLimitIsSkipped() {
        StringBuilder id = new StringBuilder();
        for (int i = 0; i <= RuleSetLoader.ATTRIBUTE_ID_MAX_LENGTH; i++) {
            id.append('a');
        }
        RuleSet rules = loadAttributes(id + " | Long");
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(rules.attributes().isEmpty());
    }
}
