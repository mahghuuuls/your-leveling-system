package com.mahghuuuls.yourlevelingsystem.core.stat;

/**
 * One mapping line: each applied point in an attribute adds {@code perPoint} to a stat. Immutable.
 * It keeps the line as the pack wrote it, so later warnings can quote it.
 */
public final class StatMapping {

    private final String attributeId;
    private final String statId;
    private final double perPoint;
    private final String line;

    public StatMapping(String attributeId, String statId, double perPoint) {
        this(attributeId, statId, perPoint, attributeId + " = " + statId + " : " + perPoint);
    }

    /** @param line the config line, trimmed */
    public StatMapping(String attributeId, String statId, double perPoint, String line) {
        this.attributeId = attributeId;
        this.statId = statId;
        this.perPoint = perPoint;
        this.line = line;
    }

    public String attributeId() {
        return attributeId;
    }

    public String statId() {
        return statId;
    }

    /** The stat's own unit per applied point; never 0, may be negative. */
    public double perPoint() {
        return perPoint;
    }

    /** The config line as the pack wrote it, trimmed. */
    public String line() {
        return line;
    }

    @Override
    public String toString() {
        return line;
    }
}
