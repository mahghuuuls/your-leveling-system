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

    public RuleSet(ProgressionRules progression, boolean sharedProgression, boolean debugViewEnabled,
            List<AttributeDefinition> attributes, WeaponRules weapons) {
        this(progression, sharedProgression, debugViewEnabled, attributes, weapons, Collections.<StatMapping>emptyList());
    }

    public RuleSet(ProgressionRules progression, boolean sharedProgression, boolean debugViewEnabled,
            List<AttributeDefinition> attributes, WeaponRules weapons, List<StatMapping> mappings) {
        this(progression, sharedProgression, debugViewEnabled, attributes, weapons, mappings,
                Defaults.VANILLA_XP_MIRROR_ENABLED, Defaults.VANILLA_XP_MIRROR_RATE);
    }

    public RuleSet(ProgressionRules progression, boolean sharedProgression, boolean debugViewEnabled,
            List<AttributeDefinition> attributes, WeaponRules weapons, List<StatMapping> mappings,
            boolean vanillaXpMirrorEnabled, double vanillaXpMirrorRate) {
        this.progression = progression;
        this.sharedProgression = sharedProgression;
        this.debugViewEnabled = debugViewEnabled;
        this.attributes = Collections.unmodifiableList(new ArrayList<AttributeDefinition>(attributes));
        Set<String> ids = new LinkedHashSet<String>();
        for (AttributeDefinition attribute : attributes) {
            ids.add(attribute.id());
        }
        this.attributeIds = Collections.unmodifiableSet(ids);
        this.weapons = weapons;
        this.mappings = Collections.unmodifiableList(new ArrayList<StatMapping>(mappings));
        this.vanillaXpMirrorEnabled = vanillaXpMirrorEnabled;
        this.vanillaXpMirrorRate = vanillaXpMirrorRate;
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
}
