package com.mahghuuuls.yourlevelingsystem.api.stat;

import java.util.Objects;

/**
 * A stat's value now and with a staged build, in the stat's own unit. Immutable. Build one in
 * {@link Stat#preview}.
 */
public final class StatPreview {

    private final PreviewMode mode;
    private final double live;
    private final double proposed;
    private final String valueName;

    private StatPreview(PreviewMode mode, double live, double proposed, String valueName) {
        this.mode = Objects.requireNonNull(mode, "mode");
        if (Double.isNaN(live) || Double.isInfinite(live) || Double.isNaN(proposed) || Double.isInfinite(proposed)) {
            throw new IllegalArgumentException("preview values must be finite: " + live + ", " + proposed);
        }
        this.live = live;
        this.proposed = proposed;
        this.valueName = Objects.requireNonNull(valueName, "valueName");
    }

    /**
     * @param live     the value now
     * @param proposed the value after the staged build is applied
     * @throws IllegalArgumentException when a value is not a finite number
     */
    public static StatPreview of(PreviewMode mode, double live, double proposed) {
        return new StatPreview(mode, live, proposed, "");
    }

    /**
     * The same preview, saying which value it shows when that is not the stat itself: for example
     * "Crit chance %" for a stat that raises crit chance. The client shows {@code name} translated
     * when it is a translation key the client knows, else as it is.
     */
    public StatPreview withValueName(String name) {
        return new StatPreview(mode, live, proposed, name);
    }

    public PreviewMode mode() {
        return mode;
    }

    public double live() {
        return live;
    }

    public double proposed() {
        return proposed;
    }

    /** The value shown, in English, when it is not the stat itself; empty otherwise. */
    public String valueName() {
        return valueName;
    }

    public double difference() {
        return proposed - live;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof StatPreview)) {
            return false;
        }
        StatPreview that = (StatPreview) other;
        return mode == that.mode && Double.compare(live, that.live) == 0 && Double.compare(proposed, that.proposed) == 0
                && valueName.equals(that.valueName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mode, live, proposed, valueName);
    }

    @Override
    public String toString() {
        return mode + (valueName.isEmpty() ? "" : " " + valueName) + " " + live + " -> " + proposed;
    }
}
