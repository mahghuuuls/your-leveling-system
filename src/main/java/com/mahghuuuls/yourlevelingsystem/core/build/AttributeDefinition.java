package com.mahghuuuls.yourlevelingsystem.core.build;

/** One pack-defined attribute: a place to spend points. */
public final class AttributeDefinition {

    private final String id;
    private final String displayName;
    private final String description;

    /**
     * @param description the optional description, or an empty string
     */
    public AttributeDefinition(String id, String displayName, String description) {
        this.id = id;
        this.displayName = displayName;
        this.description = description == null ? "" : description;
    }

    /** Lower snake case; stored in saved data, so a removed attribute is detectable. */
    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    /** Empty when the pack gave none. */
    public String description() {
        return description;
    }
}
