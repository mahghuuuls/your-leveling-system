package com.mahghuuuls.yourlevelingsystem.integration.wizardry;

/** A stat that is an entity attribute of the player, by the attribute's registered name. */
public final class AttributeStatSpec {

    private final String id;
    private final String displayName;
    private final String attributeName;

    AttributeStatSpec(String id, String displayName, String attributeName) {
        this.id = id;
        this.displayName = displayName;
        this.attributeName = attributeName;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public String attributeName() {
        return attributeName;
    }
}
