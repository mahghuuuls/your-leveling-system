package com.mahghuuuls.yourlevelingsystem.core.rules;

import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;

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

    public RuleSet(ProgressionRules progression, boolean sharedProgression, boolean debugViewEnabled,
            List<AttributeDefinition> attributes) {
        this.progression = progression;
        this.sharedProgression = sharedProgression;
        this.debugViewEnabled = debugViewEnabled;
        this.attributes = Collections.unmodifiableList(new ArrayList<AttributeDefinition>(attributes));
        Set<String> ids = new LinkedHashSet<String>();
        for (AttributeDefinition attribute : attributes) {
            ids.add(attribute.id());
        }
        this.attributeIds = Collections.unmodifiableSet(ids);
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
}
