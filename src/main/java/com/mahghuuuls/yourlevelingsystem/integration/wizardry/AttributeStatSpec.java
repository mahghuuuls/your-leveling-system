package com.mahghuuuls.yourlevelingsystem.integration.wizardry;

/** A stat that is an entity attribute of the player, by the attribute's registered name. */
public final class AttributeStatSpec {

    private final String id;
    private final String displayName;
    private final String attributeName;
    private final Reading reading;

    /** How the owning mod counts the attribute, for the altar preview. */
    public enum Reading {
        /** Minecraft's attribute value divided by 100: a multiplier where the base of 100 is 1.0. */
        PERCENT_MULTIPLIER,
        /** The base plus the operation 0 modifiers only. */
        OPERATION_ZERO_SUM
    }

    AttributeStatSpec(String id, String displayName, String attributeName, Reading reading) {
        this.id = id;
        this.displayName = displayName;
        this.attributeName = attributeName;
        this.reading = reading;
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

    /** How the owning mod counts the attribute, for the altar preview. */
    public Reading reading() {
        return reading;
    }
}
