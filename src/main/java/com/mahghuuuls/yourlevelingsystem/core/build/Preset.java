package com.mahghuuuls.yourlevelingsystem.core.build;

/** A named copy of a build: only the spent points per attribute. Immutable. */
public final class Preset {

    private final String name;
    private final Allocation points;

    public Preset(String name, Allocation points) {
        this.name = name;
        this.points = points;
    }

    public String name() {
        return name;
    }

    public Allocation points() {
        return points;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Preset && name.equals(((Preset) other).name) && points.equals(((Preset) other).points);
    }

    @Override
    public int hashCode() {
        return name.hashCode() * 31 + points.hashCode();
    }

    @Override
    public String toString() {
        return name + "=" + points;
    }
}
