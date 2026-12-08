package com.mahghuuuls.yourlevelingsystem.integration.jawms;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JawmsGuardTest {

    @Test
    void callsRunWhileNothingFailed() {
        List<String> warnings = new ArrayList<String>();
        JawmsGuard guard = new JawmsGuard(warnings::add);
        int[] calls = {0};
        guard.run("a call", () -> calls[0]++);
        guard.run("a call", () -> calls[0]++);
        assertEquals(2, calls[0]);
        assertFalse(guard.off());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void aMissingMethodTurnsTheHandlersOffWithOneWarning() {
        List<String> warnings = new ArrayList<String>();
        JawmsGuard guard = new JawmsGuard(warnings::add);
        guard.run("the mana readiness", () -> {
            throw new NoSuchMethodError("ManaReadinessProvider.getGeneration");
        });
        int[] calls = {0};
        guard.run("the mana readiness", () -> calls[0]++);
        guard.run("the debug mana line", () -> {
            throw new IllegalStateException("again");
        });
        assertTrue(guard.off());
        assertEquals(0, calls[0]);
        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("the mana readiness failed with java.lang.NoSuchMethodError"));
    }

    @Test
    void aRuntimeFailureAlsoTurnsThemOff() {
        List<String> warnings = new ArrayList<String>();
        JawmsGuard guard = new JawmsGuard(warnings::add);
        guard.run("the debug profile line", () -> {
            throw new IllegalArgumentException("bad");
        });
        assertTrue(guard.off());
        assertEquals(1, warnings.size());
    }
}
