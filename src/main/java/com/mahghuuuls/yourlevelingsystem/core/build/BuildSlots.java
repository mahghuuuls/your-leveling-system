package com.mahghuuuls.yourlevelingsystem.core.build;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * A player's three unnamed build slots and which one is selected. The selected slot's build is the
 * applied build; the other slots keep the build saved when each was last applied. A slot never
 * used holds no points. Immutable.
 */
public final class BuildSlots {

    /** How many slots every player has. */
    public static final int COUNT = 3;

    private static final BuildSlots EMPTY = new BuildSlots(
            Collections.unmodifiableList(Arrays.asList(Allocation.empty(), Allocation.empty(), Allocation.empty())), 0);

    private final List<Allocation> slots;
    private final int selected;

    private BuildSlots(List<Allocation> slots, int selected) {
        this.slots = slots;
        this.selected = selected;
    }

    /** Slot 0 selected and every slot empty: a new player's slots. */
    public static BuildSlots empty() {
        return EMPTY;
    }

    /**
     * @param slots    exactly {@link #COUNT} builds, slot 0 first
     * @param selected the selected slot, 0 to {@code COUNT - 1}
     */
    public static BuildSlots of(List<Allocation> slots, int selected) {
        if (slots.size() != COUNT) {
            throw new IllegalArgumentException("expected " + COUNT + " slots, got " + slots.size());
        }
        if (!isSlot(selected)) {
            throw new IllegalArgumentException("no slot " + selected);
        }
        for (Allocation slot : slots) {
            if (slot == null) {
                throw new IllegalArgumentException("a slot is null");
            }
        }
        return new BuildSlots(Collections.unmodifiableList(new ArrayList<Allocation>(slots)), selected);
    }

    public static boolean isSlot(int index) {
        return index >= 0 && index < COUNT;
    }

    public int selected() {
        return selected;
    }

    /** The applied build: the selected slot's build. */
    public Allocation applied() {
        return slots.get(selected);
    }

    public Allocation slot(int index) {
        return slots.get(index);
    }

    /** Every slot, slot 0 first. Read-only. */
    public List<Allocation> asList() {
        return slots;
    }

    /** These slots with {@code build} saved into slot {@code index}, which becomes the selected slot. */
    public BuildSlots withApplied(int index, Allocation build) {
        List<Allocation> copy = new ArrayList<Allocation>(slots);
        copy.set(index, build);
        return of(copy, index);
    }

    /** These slots with slot {@code index} holding {@code build}; the selection does not change. */
    public BuildSlots withSlot(int index, Allocation build) {
        List<Allocation> copy = new ArrayList<Allocation>(slots);
        copy.set(index, build);
        return of(copy, selected);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof BuildSlots && selected == ((BuildSlots) other).selected && slots.equals(((BuildSlots) other).slots);
    }

    @Override
    public int hashCode() {
        return slots.hashCode() * 31 + selected;
    }

    @Override
    public String toString() {
        return "slots" + slots + " selected=" + selected;
    }
}
