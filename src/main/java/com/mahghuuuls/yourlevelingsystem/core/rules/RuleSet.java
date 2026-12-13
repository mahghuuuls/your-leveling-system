package com.mahghuuuls.yourlevelingsystem.core.rules;

import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import com.mahghuuuls.yourlevelingsystem.core.stat.StatMapping;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The validated server settings of one server session. Built once when the server starts; a
 * running server never re-reads its configuration.
 */
public final class RuleSet {

    private final ProgressionRules progression;
    private final boolean sharedProgression;
    private final boolean debugViewEnabled;
    private final List<AttributeDefinition> attributes;
    private final Set<String> attributeIds;
    private final WeaponRules weapons;
    private final List<StatMapping> mappings;
    private final boolean vanillaXpMirrorEnabled;
    private final double vanillaXpMirrorRate;

    /** Server ticks in one minute of running time. */
    public static final long TICKS_PER_MINUTE = 1200;

    private final long cooldownTicks;
    private final boolean buildSlotsEnabled;
    private final boolean exampleConfigEnabled;

    private RuleSet(Builder builder) {
        this.progression = builder.progression;
        this.sharedProgression = builder.sharedProgression;
        this.debugViewEnabled = builder.debugViewEnabled;
        this.attributes = Collections.unmodifiableList(new ArrayList<AttributeDefinition>(builder.attributes));
        Set<String> ids = new LinkedHashSet<String>();
        for (AttributeDefinition attribute : builder.attributes) {
            ids.add(attribute.id());
        }
        this.attributeIds = Collections.unmodifiableSet(ids);
        this.weapons = builder.weapons;
        this.mappings = Collections.unmodifiableList(new ArrayList<StatMapping>(builder.mappings));
        this.vanillaXpMirrorEnabled = builder.vanillaXpMirrorEnabled;
        this.vanillaXpMirrorRate = builder.vanillaXpMirrorRate;
        this.cooldownTicks = builder.cooldownTicks;
        this.buildSlotsEnabled = builder.buildSlotsEnabled;
        this.exampleConfigEnabled = builder.exampleConfigEnabled;
    }

    /** Starts a rule set with {@code progression}; every other setting has its default until set. */
    public static Builder builder(ProgressionRules progression) {
        return new Builder(progression);
    }

    /** Collects the settings of a {@link RuleSet}. Each setting not given keeps its default. */
    public static final class Builder {

        private final ProgressionRules progression;
        private boolean sharedProgression = Defaults.SHARED_PROGRESSION;
        private boolean debugViewEnabled = Defaults.DEBUG_VIEW_ENABLED;
        private List<AttributeDefinition> attributes = Collections.emptyList();
        private WeaponRules weapons = WeaponRules.none();
        private List<StatMapping> mappings = Collections.emptyList();
        private boolean vanillaXpMirrorEnabled = Defaults.VANILLA_XP_MIRROR_ENABLED;
        private double vanillaXpMirrorRate = Defaults.VANILLA_XP_MIRROR_RATE;
        private long cooldownTicks = Defaults.RESPEC_COOLDOWN * TICKS_PER_MINUTE;
        private boolean buildSlotsEnabled = Defaults.BUILD_SLOTS_ENABLED;
        private boolean exampleConfigEnabled = Defaults.EXAMPLE_CONFIG_ENABLED;

        private Builder(ProgressionRules progression) {
            this.progression = progression;
        }

        public Builder sharedProgression(boolean value) {
            sharedProgression = value;
            return this;
        }

        public Builder debugView(boolean value) {
            debugViewEnabled = value;
            return this;
        }

        public Builder attributes(List<AttributeDefinition> value) {
            attributes = value;
            return this;
        }

        public Builder weapons(WeaponRules value) {
            weapons = value;
            return this;
        }

        public Builder mappings(List<StatMapping> value) {
            mappings = value;
            return this;
        }

        public Builder vanillaXpMirror(boolean enabled, double rate) {
            vanillaXpMirrorEnabled = enabled;
            vanillaXpMirrorRate = rate;
            return this;
        }

        /** @param enabled whether players have build slots to switch between */
        public Builder buildSlots(boolean enabled) {
            this.buildSlotsEnabled = enabled;
            return this;
        }

        /** @param enabled whether the built-in example replaced the pack's lists */
        public Builder exampleConfig(boolean enabled) {
            this.exampleConfigEnabled = enabled;
            return this;
        }

        /** @param cooldownTicks cooldown length in server ticks, at least 0 */
        public Builder respec(long cooldownTicks) {
            this.cooldownTicks = cooldownTicks;
            return this;
        }

        public RuleSet build() {
            return new RuleSet(this);
        }
    }

    public ProgressionRules progression() {
        return progression;
    }

    /** True when the server has one progression pool for every player. */
    public boolean sharedProgression() {
        return sharedProgression;
    }

    public boolean debugViewEnabled() {
        return debugViewEnabled;
    }

    /** The pack's attributes in config order, with unique IDs. */
    public List<AttributeDefinition> attributes() {
        return attributes;
    }

    public Set<String> attributeIds() {
        return attributeIds;
    }

    /** Weapon rules and the bonus curve; every rule names only configured attributes. */
    public WeaponRules weapons() {
        return weapons;
    }

    /**
     * Mapping lines in config order. Each names a configured attribute and a well-formed stat ID;
     * whether the stat exists is checked against the registered stats at server start.
     */
    public List<StatMapping> mappings() {
        return mappings;
    }

    /** True when newly earned vanilla XP points also grant custom XP. */
    public boolean vanillaXpMirrorEnabled() {
        return vanillaXpMirrorEnabled;
    }

    /** Custom XP per vanilla XP point, at least 0. */
    public double vanillaXpMirrorRate() {
        return vanillaXpMirrorRate;
    }

    /** Whether players have build slots to switch between; off: no slot switch, and the saved slots are kept. */
    public boolean buildSlotsEnabled() {
        return buildSlotsEnabled;
    }

    /** Whether the built-in example replaced the pack's lists, curve and weapon bonus settings. */
    public boolean exampleConfigEnabled() {
        return exampleConfigEnabled;
    }

    /** Cooldown length in server ticks; 0 means none. */
    public long cooldownTicks() {
        return cooldownTicks;
    }

}
