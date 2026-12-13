package com.mahghuuuls.yourlevelingsystem.config;

import com.mahghuuuls.yourlevelingsystem.Tags;
import com.mahghuuuls.yourlevelingsystem.core.rules.Defaults;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * The mod's configuration file, {@code config/yourlevelingsystem.cfg}. Only {@link RuleSetLoader}
 * reads the server settings, once per server start.
 *
 * <p>Number and on/off settings are text fields on purpose: Forge replaces a typed value it cannot
 * read with the default and says nothing, so the loader reads the text itself and warns.
 */
@Config(modid = Tags.MOD_ID, name = Tags.MOD_ID, category = "")
public final class YlsConfig {

    @Config.Name("progression")
    @Config.Comment("Custom XP curve, level cap and points. Changes apply at the next server or world start.")
    public static final Progression progression = new Progression();

    @Config.Name("attributes")
    @Config.Comment("The attributes players spend points on at the altar. Changes apply at the next server or world start.")
    public static final Attributes attributes = new Attributes();

    @Config.Name("mappings")
    @Config.Comment("How applied points change other mods' stats. Changes apply at the next server or world start.")
    public static final Mappings mappings = new Mappings();

    @Config.Name("weapons")
    @Config.Comment("Weapon damage bonus from applied points: the bonus curve and the weapon rules. Changes apply at the next server or world start.")
    public static final Weapons weapons = new Weapons();

    @Config.Name("respec")
    @Config.Comment("Resets, build slots and the cooldown after a respec. Times count server running time. Changes apply at the next server or world start.")
    public static final Respec respec = new Respec();

    @Config.Name("client")
    @Config.Comment("This player's own display settings. Not sent to the server. A change made in the in-game config screen applies at once; an edit to this file applies at the next game start.")
    public static final Client client = new Client();

    @Config.Name("debug")
    @Config.Comment("Diagnostics for pack authors. Changes apply at the next server or world start.")
    public static final Debug debug = new Debug();

    private YlsConfig() {
    }

    public static final class Progression {

        @Config.Comment("XP needed from level 1 to level 2. A whole number of at least 1.")
        @Config.RequiresWorldRestart
        public String xp_curve_base = String.valueOf(Defaults.XP_CURVE_BASE);

        @Config.Comment("XP added to each further level step. XP from level L to L+1 is base + growth x (L-1)^power. A whole number of at least 0.")
        @Config.RequiresWorldRestart
        public String xp_curve_growth = String.valueOf(Defaults.XP_CURVE_GROWTH);

        @Config.Comment("Exponent of the curve, a number of at least 0. 1 = linear growth, 1.5 = steeper.")
        @Config.RequiresWorldRestart
        public String xp_curve_power = String.valueOf(Defaults.XP_CURVE_POWER);

        @Config.Comment({
                "Optional explicit XP per level, one whole number per line: XP from level 1 to 2, then 2 to 3, and so on.",
                "When set, it replaces the curve. Levels past the end of the list cannot be reached. A line that is not a whole number of at least 1 is skipped with a warning."})
        @Config.RequiresWorldRestart
        public String[] xp_per_level = new String[0];

        @Config.Comment("Highest level. XP above it is kept and counts if you raise it later. A whole number from 1 to 10000.")
        @Config.RequiresWorldRestart
        public String max_level = String.valueOf(Defaults.MAX_LEVEL);

        @Config.Comment("Points given for each level above 1. A whole number from 0 to 10000.")
        @Config.RequiresWorldRestart
        public String points_per_level = String.valueOf(Defaults.POINTS_PER_LEVEL);

        @Config.Comment("Points every player has at level 1. A whole number from 0 to 10000.")
        @Config.RequiresWorldRestart
        public String starting_points = String.valueOf(Defaults.STARTING_POINTS);

        @Config.Comment("true: the whole server shares one level. false: each player has their own level and grants name a player.")
        @Config.RequiresWorldRestart
        public String shared_progression = String.valueOf(Defaults.SHARED_PROGRESSION);

        @Config.Comment({
                "true: vanilla XP points a player newly earns (orbs, advancements, /xp points) also grant custom XP to that player, or to the shared level.",
                "Vanilla XP is not changed. Spending vanilla XP (enchanting, anvils) and losing it (death) grant nothing.",
                "The orbs a player drops at death are marked: picking them up gives vanilla XP but no custom XP, to any player, also after a restart.",
                "Levels given directly (/xp <n>L, or a mod that adds levels instead of points) are not XP points and grant nothing."})
        @Config.RequiresWorldRestart
        public String vanilla_xp_mirror_enabled = String.valueOf(Defaults.VANILLA_XP_MIRROR_ENABLED);

        @Config.Comment("Custom XP granted for each vanilla XP point when vanilla_xp_mirror_enabled is true. A number of at least 0. Fractions add up while the player stays online.")
        @Config.RequiresWorldRestart
        public String vanilla_xp_mirror_rate = String.valueOf(Defaults.VANILLA_XP_MIRROR_RATE);
    }

    public static final class Attributes {

        @Config.Comment({
                "One attribute per line, in the order the altar lists them: id | Display Name | optional description",
                "The id is 1 to 64 lower case letters, digits and _ (for example strength). It is saved with each player's points, so keep it when you rename the display name.",
                "Example: strength | Strength | Raises melee damage",
                "A line with a bad id, no display name or a repeated id is skipped with a warning."})
        @Config.RequiresWorldRestart
        public String[] attributes = new String[0];

        @Config.Comment({
                "Optional icons, one per line: attribute_id = icon. The altar shows the icon left of the attribute's name.",
                "The icon is an item ID, from any mod, with an optional @metadata (minecraft:iron_sword, minecraft:dye@4),",
                "or a texture resource location ending in .png, for example from a resource pack (mypack:textures/icons/strength.png). Icons are drawn one line of text high (8 GUI pixels); a 16x16 texture looks sharpest.",
                "An unknown attribute, an item that is not registered or a bad line is skipped with a warning in the server log; that attribute shows its name alone.",
                "A texture that does not load, or an item with no model (such as unknown metadata), is skipped with a warning in the client log."})
        @Config.RequiresWorldRestart
        public String[] attribute_icons = new String[0];

        @Config.Comment({
                "Optional short names, one per line: attribute_id = Short. A weapon's hover lists the attributes it scales with by short name, for example Str B.",
                "An attribute with no short name shows its display name. An unknown attribute or a bad line is skipped with a warning in the server log."})
        @Config.RequiresWorldRestart
        public String[] attribute_short_names = new String[0];
    }

    public static final class Mappings {

        @Config.Comment({
                "One mapping per line: attribute_id = stat_id : amount per point",
                "Example: intellect = critworks:additional_chance : 1 adds 1 to the Critworks additional crit chance for each point in intellect.",
                "The amount is in the stat's own unit, a number other than 0; it may be negative. An attribute may map to several stats and several attributes to one stat; a player's contribution to a stat is the sum over their applied points.",
                "Built-in stats: critworks:increased_chance, critworks:additional_chance, critworks:increased_damage, critworks:additional_damage (Critworks);",
                "wizardryutils:spell_potency, spell_duration, spell_range, spell_blast and the element forms such as wizardryutils:fire_spell_potency (WizardryUtils);",
                "wizardrystatbridge:spell_haste and the element forms such as wizardrystatbridge:fire_spell_haste (Wizardry Stat Bridge);",
                "jawms:max_mana (whole mana, rounded), jawms:max_mana_percent, jawms:mana_regeneration (mana per second), jawms:mana_regeneration_percent, jawms:spell_efficiency and the element forms such as jawms:fire_spell_efficiency (points, not below 0) (JAWMS);",
                "jass:max_stamina, jass:max_stamina_percent, jass:stamina_regeneration, jass:stamina_regeneration_percent (JASS);",
                "backstabworks:backstab_damage (percent points of backstab damage) (Backstabworks);",
                "everfillingflasks:healing, everfillingflasks:drink_speed, everfillingflasks:hit_threshold, everfillingflasks:recharge_speed (percent of the flask's base), everfillingflasks:max_charges (whole charges, rounded) (Everfilling Flasks);",
                "stealthworks:stealth_points (whole stealth points, rounded) (Stealthworks).",
                "Elements in the element forms above: fire, ice, lightning, necromancy, earth, sorcery, healing.",
                "A JAWMS percent total below 0 is a reduction of at most 100%; a JASS percent total below 0 lowers the value directly.",
                "Other mods can add stats through the Your Leveling System API. A line naming an unknown attribute or stat, a stat of a mod that is not installed, or a display-only stat is skipped with a warning."})
        @Config.RequiresWorldRestart
        public String[] mappings = new String[0];

        @Config.Comment({
                "Stats from player attributes, with no code: one per line, short_name = attribute name, optional display name",
                "Example: max_health = generic.maxHealth, Max Health makes the stat attribute:max_health; map to it as vitality = attribute:max_health : 2.",
                "Any mod's player attribute works, by its registered name. This mod adds its own one modifier (add, in the attribute's own unit) and never touches others.",
                "The short name is lower case letters, digits and _. A bad line, a repeated short name or attribute, or an attribute a built-in stat already covers is skipped with a warning.",
                "A player without the attribute turns only that stat off, with one warning. Read at game start: a change needs a game restart."})
        @Config.RequiresMcRestart
        public String[] attribute_stats = new String[0];
    }

    public static final class Weapons {

        @Config.Comment({
                "Damage bonus in percent for each weighted point of a weapon. A number of at least 0.",
                "Weighted points are the applied points in each attribute of the weapon's rule times that attribute's weight."})
        @Config.RequiresWorldRestart
        public String weapon_bonus_per_weighted_point = String.valueOf(Defaults.WEAPON_BONUS_PER_WEIGHTED_POINT);

        @Config.Comment("true: weighted points above weapon_soft_cap_threshold give weapon_bonus_after_soft_cap percent each.")
        @Config.RequiresWorldRestart
        public String weapon_soft_cap_enabled = String.valueOf(Defaults.WEAPON_SOFT_CAP_ENABLED);

        @Config.Comment("Weighted points where the soft cap starts. A number of at least 0.")
        @Config.RequiresWorldRestart
        public String weapon_soft_cap_threshold = String.valueOf(Defaults.WEAPON_SOFT_CAP_THRESHOLD);

        @Config.Comment("Damage bonus in percent for each weighted point above the soft cap threshold. A number of at least 0.")
        @Config.RequiresWorldRestart
        public String weapon_bonus_after_soft_cap = String.valueOf(Defaults.WEAPON_BONUS_AFTER_SOFT_CAP);

        @Config.Comment({
                "A hit by a weapon whose requirement the player misses deals its damage times this number and gets no attribute bonus.",
                "A number of at least 0: 0.5 halves the damage, 1 leaves it unchanged."})
        @Config.RequiresWorldRestart
        public String weapon_requirement_penalty = String.valueOf(Defaults.WEAPON_REQUIREMENT_PENALTY);

        @Config.Comment({
                "The smallest weight for each scaling grade a weapon's hover shows: grade:weight for S, A, B, C and D, each once, falling from S to D.",
                "A weight below the D limit is E. Numbers above 0."})
        @Config.RequiresWorldRestart
        public String weapon_grade_limits = Defaults.WEAPON_GRADE_LIMITS;

        @Config.Comment({
                "One weapon rule per line: item_id_or_pattern = attribute_id:weight, attribute_id:weight | requires attribute_id:points, attribute_id:points",
                "Examples: minecraft:iron_sword = strength:1.0, dexterity:0.5",
                "          minecraft:iron_sword = strength:1.0 | requires strength:5",
                "          minecraft:diamond_sword = | requires strength:10",
                "A pattern uses * for any text, for example spartanweaponry:longsword_* or spartan*:dagger_*.",
                "An exact item ID beats every pattern. Among patterns, the first matching line wins, so write the narrow patterns first.",
                "Weights are numbers above 0 and name attributes from attributes.attributes. A weapon with no rule deals its normal damage.",
                "Requirements are whole numbers of at least 1: the applied points the weapon needs. A player who misses one still uses the weapon,",
                "but its hits deal weapon_requirement_penalty times their damage and get no attribute bonus. Staged points do not count."})
        @Config.RequiresWorldRestart
        public String[] weapon_rules = new String[0];
    }

    public static final class Respec {

        @Config.Comment({
                "Minutes of server running time after a respec is applied (a reset, or a switch to a build slot that takes points back) during which the player cannot apply another respec. Spending new points and switching to a slot that only adds points stay allowed.",
                "Time counts while the player is offline and stops while the server is off. A number from 0 to 1000000; fractions are allowed (0.5 = 30 seconds). 0: no cooldown.",
                "A change applies to respecs made after the next start; a running cooldown keeps its end."})
        @Config.RequiresWorldRestart
        public String respec_cooldown = String.valueOf(Defaults.RESPEC_COOLDOWN);

        @Config.Comment({
                "true: the altar shows three build tabs, and players can save and switch builds.",
                "false: no build tabs and no slot switch; players still spend, reset and apply points. The saved slots are kept, so turning this back on restores them."})
        @Config.RequiresWorldRestart
        public String build_slots_enabled = String.valueOf(Defaults.BUILD_SLOTS_ENABLED);
    }

    public static final class Client {

        @Config.Comment("true: a small sign at the top left of the screen shows your unspent points while you have any. false: the sign never shows.")
        public String unspent_points_hud_enabled = String.valueOf(Defaults.UNSPENT_POINTS_HUD_ENABLED);

        @Config.Comment("true: a weapon's hover shows the exact weight of each attribute it scales with (Str 1.0). false: it shows a grade from S (most) to E (least) instead (Str B).")
        public String weapon_scaling_show_weights = String.valueOf(Defaults.WEAPON_SCALING_SHOW_WEIGHTS);
    }

    public static final class Debug {

        @Config.Comment("true: writes a server log line for each grant, each level update sent to a player, each build applied at the altar, each melee or projectile hit with its weapon rule, weights, requirement state (none, met or missed), bonus and damage multiplier, and the multiplier each projectile takes at release, with a line when a release misses a requirement. Leave false in normal play.")
        @Config.RequiresWorldRestart
        public String debug_view_enabled = String.valueOf(Defaults.DEBUG_VIEW_ENABLED);

        @Config.Comment({
                "true: a small built-in example replaces your attributes (with their icons and short names), mappings, weapon rules, XP curve, max level,",
                "points per level, starting points, and weapon bonus and soft cap settings, so you can try the mod with vanilla items only:",
                "Strength and Dexterity, levels 1 to 10, every vanilla sword scales with Strength and a little Dexterity, the bow with Dexterity, and the weapon soft cap on.",
                "Everything else stays yours. The server log says when the example is in use.",
                "Use a test world: turning it on or off in a world with spent points makes points in attributes that are gone unspent again.",
                "Leave false in a real pack."})
        @Config.RequiresWorldRestart
        public String example_config_enabled = String.valueOf(Defaults.EXAMPLE_CONFIG_ENABLED);
    }

    /** Saves edits made in the in-game config screen: server settings apply at the next world start, client settings at once. */
    @Mod.EventBusSubscriber(modid = Tags.MOD_ID)
    public static final class ChangeHandler {

        private ChangeHandler() {
        }

        @SubscribeEvent
        public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (Tags.MOD_ID.equals(event.getModID())) {
                ConfigManager.sync(Tags.MOD_ID, Config.Type.INSTANCE);
            }
        }
    }
}
