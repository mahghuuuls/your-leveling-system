package com.mahghuuuls.yourlevelingsystem.config;

import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponBonusCurve;
import com.mahghuuuls.yourlevelingsystem.core.weapon.ScalingGrade;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleSetLoaderTest {

    private final List<String> warnings = new ArrayList<String>();

    private RuleSet load(YlsConfig.Progression progression, YlsConfig.Debug debug) {
        return RuleSetLoader.load(progression, new YlsConfig.Attributes(), new YlsConfig.Weapons(), debug, warnings::add);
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
        assertEquals(0, rules.weapons().index().size());
        WeaponBonusCurve curve = rules.weapons().curve();
        assertEquals(2.0, curve.bonusPerWeightedPoint());
        assertFalse(curve.softCapEnabled());
        assertEquals(20.0, curve.softCapThreshold());
        assertEquals(1.0, curve.bonusAfterSoftCap());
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

    @Test
    void vanillaXpMirrorIsOffByDefaultWithRateOne() {
        RuleSet rules = load(new YlsConfig.Progression(), new YlsConfig.Debug());
        assertFalse(rules.vanillaXpMirrorEnabled());
        assertEquals(1.0, rules.vanillaXpMirrorRate());
    }

    @Test
    void vanillaXpMirrorValuesApply() {
        YlsConfig.Progression progression = new YlsConfig.Progression();
        progression.vanilla_xp_mirror_enabled = "true";
        progression.vanilla_xp_mirror_rate = " 0.5 ";
        RuleSet rules = load(progression, new YlsConfig.Debug());
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertTrue(rules.vanillaXpMirrorEnabled());
        assertEquals(0.5, rules.vanillaXpMirrorRate());
    }

    @Test
    void invalidVanillaXpMirrorValuesWarnAndUseTheDefaults() {
        YlsConfig.Progression progression = new YlsConfig.Progression();
        progression.vanilla_xp_mirror_enabled = "on";
        progression.vanilla_xp_mirror_rate = "-2";
        RuleSet rules = load(progression, new YlsConfig.Debug());
        assertEquals(2, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("progression.vanilla_xp_mirror_enabled = on"), warnings.get(0));
        assertTrue(warnings.get(1).contains("progression.vanilla_xp_mirror_rate = -2"), warnings.get(1));
        assertFalse(rules.vanillaXpMirrorEnabled());
        assertEquals(1.0, rules.vanillaXpMirrorRate());
    }

    private RuleSet loadRespec(YlsConfig.Respec respec) {
        return RuleSetLoader.load(new YlsConfig.Progression(), new YlsConfig.Attributes(), new YlsConfig.Mappings(),
                new YlsConfig.Weapons(), respec, new YlsConfig.Debug(), warnings::add);
    }

    @Test
    void theRespecCooldownDefaultsToThirtyMinutes() {
        RuleSet rules = loadRespec(new YlsConfig.Respec());
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals(36000, rules.cooldownTicks());
    }

    @Test
    void theCooldownAcceptsAFractionOfAMinute() {
        YlsConfig.Respec respec = new YlsConfig.Respec();
        respec.respec_cooldown = "0.5";
        RuleSet rules = loadRespec(respec);
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals(600, rules.cooldownTicks());
    }

    @Test
    void aZeroRespecCooldownMeansNoCooldown() {
        YlsConfig.Respec respec = new YlsConfig.Respec();
        respec.respec_cooldown = "0";
        RuleSet rules = loadRespec(respec);
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals(0, rules.cooldownTicks());
    }

    @Test
    void buildSlotsAreOnByDefaultAndCanBeTurnedOff() {
        assertTrue(loadRespec(new YlsConfig.Respec()).buildSlotsEnabled());
        YlsConfig.Respec respec = new YlsConfig.Respec();
        respec.build_slots_enabled = "false";
        RuleSet rules = loadRespec(respec);
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertFalse(rules.buildSlotsEnabled());
    }

    @Test
    void anInvalidBuildSlotsSettingWarnsAndKeepsSlotsOn() {
        YlsConfig.Respec respec = new YlsConfig.Respec();
        respec.build_slots_enabled = "maybe";
        RuleSet rules = loadRespec(respec);
        assertTrue(rules.buildSlotsEnabled());
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("respec.build_slots_enabled"), warnings.get(0));
    }

    @Test
    void anInvalidRespecCooldownWarnsAndUsesTheDefault() {
        YlsConfig.Respec respec = new YlsConfig.Respec();
        respec.respec_cooldown = "1000001";
        RuleSet rules = loadRespec(respec);
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("respec.respec_cooldown = 1000001"), warnings.get(0));
        assertEquals(36000, rules.cooldownTicks());
    }

    @Test
    void notANumberIsRefusedForRespecTimes() {
        YlsConfig.Respec respec = new YlsConfig.Respec();
        respec.respec_cooldown = "NaN";
        RuleSet rules = loadRespec(respec);
        assertEquals(1, warnings.size(), warnings.toString());
        assertEquals(36000, rules.cooldownTicks());
    }

    private RuleSet loadAttributes(String... lines) {
        YlsConfig.Attributes attributes = new YlsConfig.Attributes();
        attributes.attributes = lines;
        return RuleSetLoader.load(new YlsConfig.Progression(), attributes, new YlsConfig.Weapons(), new YlsConfig.Debug(), warnings::add);
    }

    private RuleSet loadIcons(String... iconLines) {
        YlsConfig.Attributes attributes = new YlsConfig.Attributes();
        attributes.attributes = new String[] {"strength | Strength", "luck | Luck", "vitality | Vitality"};
        attributes.attribute_icons = iconLines;
        return RuleSetLoader.load(new YlsConfig.Progression(), attributes, new YlsConfig.Mappings(), new YlsConfig.Weapons(),
                new YlsConfig.Respec(), new YlsConfig.Debug(),
                id -> id.equals("minecraft:iron_sword") || id.equals("minecraft:dye"), warnings::add);
    }

    @Test
    void iconsAttachToTheirAttributes() {
        RuleSet rules = loadIcons("strength = minecraft:iron_sword", " luck=Minecraft:dye@4 ", "vitality = minecraft:textures/items/apple.png", "");
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals("minecraft:iron_sword", rules.attributes().get(0).icon());
        assertEquals("minecraft:dye@4", rules.attributes().get(1).icon());
        assertEquals("minecraft:textures/items/apple.png", rules.attributes().get(2).icon());
    }

    @Test
    void badIconLinesAreSkippedWithOneWarningEach() {
        RuleSet rules = loadIcons("luck = nosuchmod:thing", "magic = minecraft:iron_sword", "strength minecraft:iron_sword",
                "strength = minecraft:dye@40000", "vitality = minecraft:iron_sword", "vitality = minecraft:dye");
        assertEquals(5, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("no item 'nosuchmod:thing' is registered"), warnings.get(0));
        assertTrue(warnings.get(1).contains("no attribute has the id 'magic'"), warnings.get(1));
        assertTrue(warnings.get(2).contains("it has no ="), warnings.get(2));
        assertTrue(warnings.get(3).contains("is not an item ID"), warnings.get(3));
        assertTrue(warnings.get(4).contains("'vitality' already has an icon"), warnings.get(4));
        assertEquals("", rules.attributes().get(0).icon());
        assertEquals("", rules.attributes().get(1).icon());
        assertEquals("minecraft:iron_sword", rules.attributes().get(2).icon());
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

    private RuleSet loadWeapons(YlsConfig.Weapons weapons) {
        YlsConfig.Attributes attributes = new YlsConfig.Attributes();
        attributes.attributes = new String[] {"strength | Strength", "luck | Luck"};
        return RuleSetLoader.load(new YlsConfig.Progression(), attributes, weapons, new YlsConfig.Debug(), warnings::add);
    }

    private RuleSet loadWeaponRules(String... lines) {
        YlsConfig.Weapons weapons = new YlsConfig.Weapons();
        weapons.weapon_rules = lines;
        return loadWeapons(weapons);
    }

    @Test
    void weaponRuleLinesKeepTheirOrderAndWeights() {
        RuleSet rules = loadWeaponRules(" Minecraft:Iron_Sword = strength:1.0 , luck:0.5", "", "spartan*:dagger_* = luck:2",
                "spartanfire:* = strength:3");
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals(3, rules.weapons().index().size());
        WeaponRule sword = rules.weapons().index().resolve("minecraft:iron_sword");
        assertEquals("minecraft:iron_sword", sword.matcher());
        assertEquals(Double.valueOf(1.0), sword.weights().get("strength"));
        assertEquals(Double.valueOf(0.5), sword.weights().get("luck"));
        assertEquals("spartan*:dagger_*", rules.weapons().index().resolve("spartanfire:dagger_dragonbone").matcher());
        assertEquals("spartanfire:*", rules.weapons().index().resolve("spartanfire:katana_dragonbone").matcher());
    }

    @Test
    void badWeaponRuleLinesAreSkippedWithOneWarningEachAndTheOthersWork() {
        RuleSet rules = loadWeaponRules(
                "minecraft:iron_sword = strength:1",
                "spartanweaponry:longbow_[iron] = strength:1",
                "a:b:c* = strength:1",
                "iron_axe = strength:1",
                "minecraft:diamond_sword strength:1",
                "minecraft:stone_sword = mana:1",
                "minecraft:golden_sword = strength:0",
                "minecraft:wooden_sword = strength:1, strength:2",
                "minecraft:iron_sword = luck:3",
                "minecraft:iron_axe =",
                "spartan*:dagger_* = luck:1");
        assertEquals(9, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("'spartanweaponry:longbow_[iron] = strength:1'")
                && warnings.get(0).contains("not an item ID or pattern"), warnings.get(0));
        assertTrue(warnings.get(1).contains("more than one :"), warnings.get(1));
        assertTrue(warnings.get(2).contains("'iron_axe' is not an item ID"), warnings.get(2));
        assertTrue(warnings.get(3).contains("has no ="), warnings.get(3));
        assertTrue(warnings.get(4).contains("'mana' is not in attributes.attributes"), warnings.get(4));
        assertTrue(warnings.get(5).contains("'0' of strength is not a number above 0"), warnings.get(5));
        assertTrue(warnings.get(6).contains("strength twice"), warnings.get(6));
        assertTrue(warnings.get(7).contains("already used by an earlier line"), warnings.get(7));
        assertTrue(warnings.get(8).contains("no attribute weights"), warnings.get(8));
        for (String warning : warnings) {
            assertTrue(warning.startsWith("Config weapons.weapon_rules line '"), warning);
        }
        assertEquals(2, rules.weapons().index().size());
        assertEquals(Double.valueOf(1.0), rules.weapons().index().resolve("minecraft:iron_sword").weights().get("strength"));
        assertNull(rules.weapons().index().resolve("minecraft:stone_sword"));
        assertEquals("spartan*:dagger_*", rules.weapons().index().resolve("spartanweaponry:dagger_iron").matcher());
    }

    @Test
    void weaponRulesReadRequirementsWithOrWithoutWeights() {
        RuleSet rules = loadWeaponRules("minecraft:iron_sword = strength:1.0 | requires strength:5, luck:2",
                "minecraft:diamond_sword = | requires strength:10", "minecraft:bow = luck:1");
        assertTrue(warnings.isEmpty(), warnings.toString());
        WeaponRule sword = rules.weapons().index().resolve("minecraft:iron_sword");
        assertEquals("{strength=1.0}", sword.weights().toString());
        assertEquals("{strength=5, luck=2}", sword.requirements().toString());
        WeaponRule diamond = rules.weapons().index().resolve("minecraft:diamond_sword");
        assertTrue(diamond.weights().isEmpty());
        assertEquals("{strength=10}", diamond.requirements().toString());
        assertTrue(rules.weapons().index().resolve("minecraft:bow").requirements().isEmpty());
        assertEquals(0.5, rules.weapons().requirementPenalty(), 1e-9);
    }

    @Test
    void badRequirementsSkipTheLineWithAWarning() {
        RuleSet rules = loadWeaponRules(
                "minecraft:iron_sword = strength:1 | strength:5",
                "minecraft:iron_axe = strength:1 | requires",
                "minecraft:stone_sword = | requires mana:3",
                "minecraft:golden_sword = | requires strength:0",
                "minecraft:wooden_sword = | requires strength:2.5",
                "minecraft:diamond_axe = | requires strength:1, strength:2",
                "minecraft:bow = | requires strength:1 | requires luck:1",
                "minecraft:stone_axe = |",
                "minecraft:golden_axe = luck:1 | requires strength:3");
        assertEquals(8, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("does not start with 'requires'"), warnings.get(0));
        assertTrue(warnings.get(1).contains("no requirements after 'requires'"), warnings.get(1));
        assertTrue(warnings.get(2).contains("required attribute 'mana' is not in attributes.attributes"), warnings.get(2));
        assertTrue(warnings.get(3).contains("'0' of strength are not a whole number of at least 1"), warnings.get(3));
        assertTrue(warnings.get(4).contains("'2.5' of strength are not a whole number of at least 1"), warnings.get(4));
        assertTrue(warnings.get(5).contains("requires the attribute strength twice"), warnings.get(5));
        assertTrue(warnings.get(6).contains("more than one |"), warnings.get(6));
        assertTrue(warnings.get(7).contains("does not start with 'requires'"), warnings.get(7));
        assertEquals(1, rules.weapons().index().size());
        assertEquals("{strength=3}", rules.weapons().index().resolve("minecraft:golden_axe").requirements().toString());
    }

    @Test
    void theRequirementPenaltyIsReadAndABadOneWarns() {
        YlsConfig.Weapons weapons = new YlsConfig.Weapons();
        weapons.weapon_requirement_penalty = "0.25";
        assertEquals(0.25, loadWeapons(weapons).weapons().requirementPenalty(), 1e-9);
        weapons.weapon_requirement_penalty = "-1";
        assertEquals(0.5, loadWeapons(weapons).weapons().requirementPenalty(), 1e-9);
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("weapons.weapon_requirement_penalty = -1"), warnings.get(0));
    }

    @Test
    void invalidWeaponCurveValuesWarnAndUseTheDefaults() {
        YlsConfig.Weapons weapons = new YlsConfig.Weapons();
        weapons.weapon_bonus_per_weighted_point = "-1";
        weapons.weapon_soft_cap_enabled = "on";
        weapons.weapon_soft_cap_threshold = "abc";
        weapons.weapon_bonus_after_soft_cap = "Infinity";
        WeaponBonusCurve curve = loadWeapons(weapons).weapons().curve();
        assertEquals(4, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("weapons.weapon_bonus_per_weighted_point = -1"), warnings.get(0));
        assertTrue(warnings.get(1).contains("weapons.weapon_soft_cap_enabled = on"), warnings.get(1));
        assertTrue(warnings.get(2).contains("weapons.weapon_soft_cap_threshold = abc"), warnings.get(2));
        assertTrue(warnings.get(3).contains("weapons.weapon_bonus_after_soft_cap = Infinity"), warnings.get(3));
        assertEquals(2.0, curve.bonusPerWeightedPoint());
        assertFalse(curve.softCapEnabled());
        assertEquals(20.0, curve.softCapThreshold());
        assertEquals(1.0, curve.bonusAfterSoftCap());
    }

    @Test
    void validWeaponCurveValuesApply() {
        YlsConfig.Weapons weapons = new YlsConfig.Weapons();
        weapons.weapon_bonus_per_weighted_point = "3";
        weapons.weapon_soft_cap_enabled = "true";
        weapons.weapon_soft_cap_threshold = "12.5";
        weapons.weapon_bonus_after_soft_cap = "0";
        WeaponBonusCurve curve = loadWeapons(weapons).weapons().curve();
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals(37.5, curve.bonusPercent(20.0));
    }

    private RuleSet loadMappings(String... lines) {
        YlsConfig.Attributes attributes = new YlsConfig.Attributes();
        attributes.attributes = new String[] {"intellect | Intellect", "luck | Luck"};
        YlsConfig.Mappings mappings = new YlsConfig.Mappings();
        mappings.mappings = lines;
        return RuleSetLoader.load(new YlsConfig.Progression(), attributes, mappings, new YlsConfig.Weapons(), new YlsConfig.Debug(), warnings::add);
    }

    @Test
    void shippedConfigHasNoMappings() {
        RuleSet rules = load(new YlsConfig.Progression(), new YlsConfig.Debug());
        assertTrue(rules.mappings().isEmpty());
        assertEquals(0, new YlsConfig.Mappings().mappings.length);
    }

    @Test
    void mappingLinesKeepTheirOrderAndAmounts() {
        RuleSet rules = loadMappings(" intellect = Critworks:Additional_Chance : 1 ", "luck=wizardryutils:spell_potency:-0.5", "", "intellect = mymod:max_rage : 2.5");
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals(3, rules.mappings().size());
        assertEquals("intellect", rules.mappings().get(0).attributeId());
        assertEquals("critworks:additional_chance", rules.mappings().get(0).statId());
        assertEquals(1.0, rules.mappings().get(0).perPoint());
        assertEquals(-0.5, rules.mappings().get(1).perPoint());
        assertEquals("mymod:max_rage", rules.mappings().get(2).statId());
    }

    @Test
    void badMappingLinesAreSkippedWithOneWarningEachAndTheOthersWork() {
        RuleSet rules = loadMappings(
                "intellect critworks:additional_chance 1",
                "strength = critworks:additional_chance : 1",
                "intellect = critworks additional chance : 1",
                "intellect = critworks:additional_chance : 0",
                "intellect = critworks:additional_chance : many",
                "intellect = critworks:additional_chance : NaN",
                "intellect = critworks:additional_chance",
                "luck = critworks:additional_chance : 1",
                "luck = critworks:additional_chance : 2");
        assertEquals(8, warnings.size(), warnings.toString());
        for (String warning : warnings) {
            assertTrue(warning.startsWith("Config mappings.mappings line '"), warning);
        }
        assertTrue(warnings.get(1).contains("the attribute 'strength' is not in attributes.attributes"), warnings.get(1));
        assertTrue(warnings.get(3).contains("the amount '0' is not a number other than 0"), warnings.get(3));
        assertTrue(warnings.get(7).contains("an earlier line already maps luck to critworks:additional_chance"), warnings.get(7));
        assertEquals(1, rules.mappings().size());
        assertEquals("luck = critworks:additional_chance : 1", rules.mappings().get(0).line());
        assertTrue(warnings.get(6).contains("it is not attribute_id = stat_id : amount per point"), warnings.get(6));
    }

    @Test
    void theHudSettingReadsTrueOrFalseAndAnInvalidValueWarnsAndGivesTheDefault() {
        YlsConfig.Client client = new YlsConfig.Client();
        assertTrue(RuleSetLoader.loadUnspentPointsHudEnabled(client, warnings::add));
        client.unspent_points_hud_enabled = " FALSE ";
        assertFalse(RuleSetLoader.loadUnspentPointsHudEnabled(client, warnings::add));
        assertTrue(warnings.isEmpty(), warnings.toString());
        client.unspent_points_hud_enabled = "off";
        assertTrue(RuleSetLoader.loadUnspentPointsHudEnabled(client, warnings::add));
        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("client.unspent_points_hud_enabled = off is invalid"), warnings.get(0));
    }

    @Test
    void theShowWeightsSettingIsOffByDefaultAndAnInvalidValueWarns() {
        YlsConfig.Client client = new YlsConfig.Client();
        assertFalse(RuleSetLoader.loadWeaponScalingShowWeights(client, warnings::add));
        client.weapon_scaling_show_weights = " TRUE ";
        assertTrue(RuleSetLoader.loadWeaponScalingShowWeights(client, warnings::add));
        assertTrue(warnings.isEmpty(), warnings.toString());
        client.weapon_scaling_show_weights = "yes";
        assertFalse(RuleSetLoader.loadWeaponScalingShowWeights(client, warnings::add));
        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("client.weapon_scaling_show_weights = yes is invalid"), warnings.get(0));
    }

    @Test
    void shortNamesAreReadAndBadLinesAreSkippedWithAWarning() {
        YlsConfig.Attributes attributes = new YlsConfig.Attributes();
        attributes.attributes = new String[] {"strength | Strength", "luck | Luck", "vitality | Vitality"};
        attributes.attribute_short_names = new String[] {"strength = Str", "", "luck Lck", "mana = Mna", "strength = St",
                "vitality =", "luck = Lck", "vitality = Vitality the Long"};
        RuleSet rules = RuleSetLoader.load(new YlsConfig.Progression(), attributes, new YlsConfig.Weapons(), new YlsConfig.Debug(),
                warnings::add);
        assertEquals(4, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("'luck Lck'") && warnings.get(0).contains("no ="), warnings.get(0));
        assertTrue(warnings.get(1).contains("'mana' is not in attributes.attributes"), warnings.get(1));
        assertTrue(warnings.get(2).contains("'strength' already has a short name"), warnings.get(2));
        assertTrue(warnings.get(3).contains("no short name after ="), warnings.get(3));
        assertEquals("Str", rules.attributes().get(0).shortName());
        assertEquals("Lck", rules.attributes().get(1).shortName());
        assertEquals("Vitality the Long", rules.attributes().get(2).shortName(), "a long name is kept");
    }

    @Test
    void gradeLimitsAreReadAndABadValueWarnsAndGivesTheDefaults() {
        YlsConfig.Weapons weapons = new YlsConfig.Weapons();
        assertEquals("S:1.5, A:1.2, B:0.9, C:0.6, D:0.3", loadWeapons(weapons).weapons().gradeLimits().toString());
        weapons.weapon_grade_limits = "d:0.1, C:0.2, B:0.3, A:0.4, S:0.5";
        assertEquals("S:0.5, A:0.4, B:0.3, C:0.2, D:0.1", loadWeapons(weapons).weapons().gradeLimits().toString());
        assertTrue(warnings.isEmpty(), warnings.toString());
        weapons.weapon_grade_limits = "S:1.5, A:1.6, B:0.9, C:0.6, D:0.3";
        assertEquals("S:1.5, A:1.2, B:0.9, C:0.6, D:0.3", loadWeapons(weapons).weapons().gradeLimits().toString());
        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("weapons.weapon_grade_limits = S:1.5, A:1.6") && warnings.get(0).contains("A limit 1.6 is not below the S limit 1.5"),
                warnings.get(0));
    }

    private RuleSet loadExample(String value, YlsConfig.Attributes packAttributes, YlsConfig.Weapons packWeapons) {
        YlsConfig.Debug debug = new YlsConfig.Debug();
        debug.example_config_enabled = value;
        YlsConfig.Progression progression = new YlsConfig.Progression();
        progression.shared_progression = "false";
        return RuleSetLoader.load(progression, packAttributes, new YlsConfig.Mappings(), packWeapons, new YlsConfig.Respec(), debug,
                id -> id.equals("minecraft:iron_sword") || id.equals("minecraft:bow"), warnings::add);
    }

    @Test
    void theExampleConfigLoadsWithNoWarnings() {
        RuleSet rules = loadExample("true", new YlsConfig.Attributes(), new YlsConfig.Weapons());
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertTrue(rules.exampleConfigEnabled());
        assertEquals(2, rules.attributes().size());
        assertEquals("minecraft:iron_sword", rules.attributes().get(0).icon());
        assertEquals(10, rules.progression().maxLevel());
        assertTrue(rules.weapons().curve().softCapEnabled());
        assertEquals("minecraft:*_sword", rules.weapons().index().resolve("minecraft:golden_sword").matcher());
        assertEquals(1.0, rules.weapons().index().resolve("minecraft:bow").weights().get("dexterity"), 0);
    }

    @Test
    void theExampleShipsItsDocumentedCurveAndWeaponNumbers() {
        RuleSet rules = loadExample("true", new YlsConfig.Attributes(), new YlsConfig.Weapons());
        assertEquals(100, rules.progression().totalXpToReach(2));
        assertEquals(2700, rules.progression().totalXpToReach(10));
        assertEquals(9, rules.progression().budgetAt(10), "one point for each level after the first");
        WeaponRule sword = rules.weapons().index().resolve("minecraft:iron_sword");
        assertEquals(1.0, sword.weights().get("strength"), 0);
        assertEquals(0.5, sword.weights().get("dexterity"), 0);
        WeaponBonusCurve curve = rules.weapons().curve();
        assertEquals(10.0, curve.bonusPercent(2), 1e-9);
        assertEquals(33.0, curve.bonusPercent(9), 1e-9, "9 points in one attribute reach the soft cap: 5 x 5% + 4 x 2%");
    }

    @Test
    void theExampleReplacesThePacksCurveAndMappingsButKeepsItsPoolMirrorPenaltyAndGrades() {
        YlsConfig.Debug debug = new YlsConfig.Debug();
        debug.example_config_enabled = "true";
        YlsConfig.Progression progression = new YlsConfig.Progression();
        progression.xp_per_level = new String[] {"7", "7"};
        progression.vanilla_xp_mirror_enabled = "true";
        progression.vanilla_xp_mirror_rate = "2.5";
        YlsConfig.Attributes attributes = new YlsConfig.Attributes();
        attributes.attributes = new String[] {"luck | Luck"};
        YlsConfig.Mappings mappings = new YlsConfig.Mappings();
        mappings.mappings = new String[] {"luck = critworks:additional_chance : 1"};
        YlsConfig.Weapons weapons = new YlsConfig.Weapons();
        weapons.weapon_requirement_penalty = "0.25";
        weapons.weapon_grade_limits = "S:2.0, A:1.6, B:1.2, C:0.8, D:0.4";
        RuleSet rules = RuleSetLoader.load(progression, attributes, mappings, weapons, new YlsConfig.Respec(), debug,
                id -> true, warnings::add);
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals(2700, rules.progression().totalXpToReach(10), "the pack's explicit XP list is replaced");
        assertTrue(rules.mappings().isEmpty());
        assertTrue(rules.vanillaXpMirrorEnabled());
        assertEquals(2.5, rules.vanillaXpMirrorRate(), 0);
        assertEquals(0.25, rules.weapons().requirementPenalty(), 0);
        assertEquals(ScalingGrade.A, rules.weapons().gradeLimits().grade(1.6));
    }

    @Test
    void theExampleReplacesThePacksListsButKeepsItsOtherSettings() {
        YlsConfig.Attributes pack = new YlsConfig.Attributes();
        pack.attributes = new String[] {"luck | Luck"};
        YlsConfig.Weapons packWeapons = new YlsConfig.Weapons();
        packWeapons.weapon_rules = new String[] {"minecraft:stick = luck:1"};
        RuleSet rules = loadExample("true", pack, packWeapons);
        assertFalse(rules.attributeIds().contains("luck"));
        assertNull(rules.weapons().index().resolve("minecraft:stick"));
        assertFalse(rules.sharedProgression(), "the pool setting stays the pack's");
    }

    @Test
    void withTheExampleOffThePacksOwnListsAreUsed() {
        YlsConfig.Attributes pack = new YlsConfig.Attributes();
        pack.attributes = new String[] {"luck | Luck"};
        RuleSet rules = loadExample("false", pack, new YlsConfig.Weapons());
        assertFalse(rules.exampleConfigEnabled());
        assertEquals(1, rules.attributes().size());
        assertEquals(0, rules.weapons().index().size());
    }

    @Test
    void aBadExampleValueWarnsAndLeavesTheExampleOff() {
        RuleSet rules = loadExample("maybe", new YlsConfig.Attributes(), new YlsConfig.Weapons());
        assertFalse(rules.exampleConfigEnabled());
        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("debug.example_config_enabled"), warnings.get(0));
    }
}
