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
    }

    public static final class Attributes {

        @Config.Comment({
                "One attribute per line, in the order the altar lists them: id | Display Name | optional description",
                "The id is 1 to 64 lower case letters, digits and _ (for example strength). It is saved with each player's points, so keep it when you rename the display name.",
                "Example: strength | Strength | Raises melee damage",
                "A line with a bad id, no display name or a repeated id is skipped with a warning."})
        @Config.RequiresWorldRestart
        public String[] attributes = new String[0];
    }

    public static final class Debug {

        @Config.Comment("true: writes a server log line for each grant, each level update sent to a player and each build applied at the altar. Leave false in normal play.")
        @Config.RequiresWorldRestart
        public String debug_view_enabled = String.valueOf(Defaults.DEBUG_VIEW_ENABLED);
    }

    /** Saves edits made in the in-game config screen; they apply at the next world start. */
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
