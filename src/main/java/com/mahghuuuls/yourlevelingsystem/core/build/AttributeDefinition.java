package com.mahghuuuls.yourlevelingsystem.core.build;

/** One pack-defined attribute: a place to spend points. */
public final class AttributeDefinition {

    private final String id;
    private final String displayName;
    private final String description;
    private final String icon;

    /**
     * @param description the optional description, or an empty string
     */
    public AttributeDefinition(String id, String displayName, String description) {
        this(id, displayName, description, "");
    }

    /**
     * @param description the optional description, or an empty string
     * @param icon        the optional icon: an item ID with an optional {@code @metadata}, or a
     *                    texture resource location ending in {@code .png}; an empty string for none
     */
    public AttributeDefinition(String id, String displayName, String description, String icon) {
        this.id = id;
        this.displayName = displayName;
        this.description = description == null ? "" : description;
        this.icon = icon == null ? "" : icon;
    }

    /** This attribute with {@code icon} as its icon. */
    public AttributeDefinition withIcon(String icon) {
        return new AttributeDefinition(id, displayName, description, icon);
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

    /** Empty when the pack gave none; see {@link #AttributeDefinition(String, String, String, String)}. */
    public String icon() {
        return icon;
    }
}
