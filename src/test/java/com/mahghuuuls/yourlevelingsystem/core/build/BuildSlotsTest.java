package com.mahghuuuls.yourlevelingsystem.core.build;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildSlotsTest {

    private static Allocation points(String id, int value) {
        return Allocation.of(Collections.singletonMap(id, value));
    }

    @Test
    void aNewPlayerHasThreeEmptySlotsWithTheFirstSelected() {
        BuildSlots slots = BuildSlots.empty();
        assertEquals(3, slots.asList().size());
        assertEquals(0, slots.selected());
        assertEquals(Allocation.empty(), slots.applied());
        for (Allocation slot : slots.asList()) {
            assertEquals(Allocation.empty(), slot);
        }
    }

    @Test
    void applyingSavesIntoTheSlotAndSelectsItAndKeepsTheOthers() {
        BuildSlots slots = BuildSlots.empty().withApplied(0, points("strength", 2)).withApplied(2, points("luck", 3));
        assertEquals(2, slots.selected());
        assertEquals(points("luck", 3), slots.applied());
        assertEquals(points("strength", 2), slots.slot(0));
        assertEquals(Allocation.empty(), slots.slot(1));
    }

    @Test
    void changingAnotherSlotKeepsTheSelection() {
        BuildSlots slots = BuildSlots.empty().withApplied(1, points("luck", 1)).withSlot(0, points("strength", 4));
        assertEquals(1, slots.selected());
        assertEquals(points("luck", 1), slots.applied());
        assertEquals(points("strength", 4), slots.slot(0));
    }

    @Test
    void theSlotsAreImmutable() {
        BuildSlots before = BuildSlots.empty();
        before.withApplied(1, points("luck", 1));
        assertEquals(BuildSlots.empty(), before);
        assertThrows(UnsupportedOperationException.class, () -> before.asList().set(0, points("luck", 1)));
    }

    @Test
    void onlyThreeSlotsAndAnExistingSelectionAreAccepted() {
        assertTrue(BuildSlots.isSlot(0));
        assertTrue(BuildSlots.isSlot(2));
        assertFalse(BuildSlots.isSlot(3));
        assertFalse(BuildSlots.isSlot(-1));
        assertThrows(IllegalArgumentException.class, () -> BuildSlots.of(Arrays.asList(Allocation.empty(), Allocation.empty()), 0));
        assertThrows(IllegalArgumentException.class,
                () -> BuildSlots.of(Arrays.asList(Allocation.empty(), Allocation.empty(), Allocation.empty()), 3));
        assertThrows(IllegalArgumentException.class,
                () -> BuildSlots.of(Arrays.asList(Allocation.empty(), null, Allocation.empty()), 0));
    }

    @Test
    void equalSlotsAreEqual() {
        BuildSlots a = BuildSlots.empty().withApplied(1, points("luck", 1));
        BuildSlots b = BuildSlots.of(Arrays.asList(Allocation.empty(), points("luck", 1), Allocation.empty()), 1);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
